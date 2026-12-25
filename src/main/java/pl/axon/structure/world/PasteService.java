package pl.axon.structure.world;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.sign.Side;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Box;
import pl.axon.structure.core.Placement;
import pl.axon.structure.core.Rotation;
import pl.axon.structure.core.StructureInstance;
import pl.axon.structure.loot.AxonItemsBridge;
import pl.axon.structure.loot.CrateService;
import pl.axon.structure.protect.ProtectionService;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Stawia struktury w świecie partiami (żeby nie zamrozić serwera), dopasowując teren wokół,
 * i pamięta, jak cofnąć ręczne wklejenia.
 */
public final class PasteService {

    /**
     * @param blocksPerTick ile bloków stawiać na tick
     * @param smoothing     szerokość pasa terenu wokół struktury, który łagodnie przechodzi w jej poziom
     * @param maxFoundation maks. głębokość dosypywania gruntu pod strukturą
     * @param clearAbove    ile bloków ponad strukturą wycinać (drzewa, pagórki)
     */
    public record Settings(int blocksPerTick, int smoothing, int maxFoundation, int clearAbove) {
    }

    private record Op(int x, int y, int z, BlockData data) {
    }

    private record Snapshot(int x, int y, int z, BlockData data) {
    }

    private static final class PasteRecord {
        final String structureName;
        final World world;
        final List<Snapshot> snapshots = new ArrayList<>();
        final List<PropService.WorldProp> props = new ArrayList<>();
        String instanceId;
        Box footprint;
        int minY;
        int maxY;
        int cratesPlaced;

        PasteRecord(String structureName, World world) {
            this.structureName = structureName;
            this.world = world;
        }
    }

    private static final int HISTORY_SIZE = 5;

    private final JavaPlugin plugin;
    private final InstanceStore store;
    private final CrateService crates;
    private final ProtectionService protection;
    private final PropService props;
    private final Map<UUID, Deque<PasteRecord>> history = new HashMap<>();
    private final Map<String, BlockData> dataCache = new HashMap<>();
    private final List<Map<String, BlockData>> rotatedCache = List.of(new HashMap<>(), new HashMap<>(),
            new HashMap<>(), new HashMap<>());
    private Settings settings;
    private boolean busy;

    public PasteService(JavaPlugin plugin, InstanceStore store, CrateService crates, ProtectionService protection,
                        PropService props) {
        this.props = props;
        this.plugin = plugin;
        this.store = store;
        this.crates = crates;
        this.protection = protection;
    }

    public void configure(Settings settings) {
        this.settings = settings;
    }

    public Settings settings() {
        return settings;
    }

    public boolean isBusy() {
        return busy;
    }

    /**
     * Stawia strukturę.
     *
     * @param feedback   komu wysyłać komunikaty (może być null)
     * @param undoOwner  gracz, który może to cofnąć (null = bez historii, np. auto-generowanie)
     * @param automatic  czy struktura powstała z auto-generowania
     * @param onDone     wywoływane po postawieniu i wylosowaniu skrzyń (z null, gdy stawianie przerwał błąd)
     */
    public boolean paste(Blueprint bp, Placement placement, CommandSender feedback, UUID undoOwner,
                         boolean automatic, Consumer<StructureInstance> onDone) {
        World world = Bukkit.getWorld(placement.world());
        if (world == null || busy) {
            return false;
        }
        int baseY = placement.originY();
        if (baseY - settings.maxFoundation() < world.getMinHeight()
                || baseY + bp.height() + settings.clearAbove() > world.getMaxHeight()) {
            send(feedback, "§cZa mało miejsca w pionie na tej wysokości.");
            return false;
        }
        String plot = protection.plotConflict(world, Box.of(bp, placement));
        if (plot != null) {
            send(feedback, "§cZa blisko działki §e" + plot + "§c (wymagany odstęp: §e"
                    + protection.settings().plotDistance() + "§c kratek).");
            return false;
        }

        // Teren planujemy od razu (kolumny wokół obrysu), a bloki samej struktury dopiero w trakcie stawiania,
        // warstwa po warstwie w ramach limitu na tick, żeby duża struktura nie dawała skoku na jednym ticku.
        // Teren nie nachodzi na bryłę struktury (pas wygładzania jest poza obrysem, fundament pod, wycinka nad),
        // więc kolejność nie zmienia wyniku.
        Map<Long, Op> ops = new LinkedHashMap<>();
        planTerrain(world, bp, placement, ops);
        PasteRecord record = new PasteRecord(bp.name(), world);
        boolean furniture = props.replacesFurniture(bp);
        int steps = placement.steps();
        props.fromBlueprint(world, bp, placement, record.props);
        record.footprint = Box.of(bp, placement);
        record.minY = placement.originY();
        record.maxY = placement.originY() + bp.height();
        List<Op> list = new ArrayList<>(ops.values());
        int volume = bp.width() * bp.depth() * bp.height();
        int total = list.size() + volume;

        busy = true;
        send(feedback, "§7Stawiam §e" + bp.name() + "§7 (" + total + " bloków)...");

        new BukkitRunnable() {
            private int index;
            private int cell;

            /** Zwraca true, gdy blok naprawdę się zmienił. */
            private boolean set(int x, int y, int z, BlockData data) {
                Block block = world.getBlockAt(x, y, z);
                BlockData current = block.getBlockData();
                if (current.equals(data)) {
                    return false;
                }
                record.snapshots.add(new Snapshot(x, y, z, current));
                block.setBlockData(data, false);
                return true;
            }

            @Override
            public void run() {
                try {
                    int budget = settings.blocksPerTick();
                    for (; index < list.size() && budget > 0; index++, budget--) {
                        Op op = list.get(index);
                        set(op.x(), op.y(), op.z(), op.data());
                    }
                    int plane = bp.width() * bp.depth();
                    // Kratki, które już są takie jak w szablonie (np. kamień pod ziemią pod schronem jednostki),
                    // kosztują 1/8 zmiany: sprawdzenie jest dużo tańsze niż postawienie bloku.
                    int checks = 0;
                    for (; cell < volume && budget > 0; cell++) {
                        int y = cell / plane;
                        int rest = cell % plane;
                        int x = rest / bp.depth();
                        int z = rest % bp.depth();
                        int[] w = placement.toWorld(x, y, z);
                        BlockData data = rotated(bp.get(x, y, z), steps);
                        if (furniture && !farmWater(bp, data)) {
                            data = props.furniture(world, w[0], w[1], w[2], data, record.props);
                        }
                        if (set(w[0], w[1], w[2], data)) {
                            budget--;
                        } else if (++checks % 8 == 0) {
                            budget--;
                        }
                    }
                    if (index >= list.size() && cell >= volume) {
                        cancel();
                        StructureInstance instance = finish(bp, placement, record, automatic);
                        busy = false;
                        if (undoOwner != null) {
                            pushHistory(undoOwner, record);
                        }
                        int[] c = placement.center(bp);
                        send(feedback, "§aGotowe! §e" + bp.name() + "§a stoi na §f" + c[0] + " " + c[1] + " " + c[2]
                                + "§a, skrzynie: §f" + record.cratesPlaced + "/" + crates.crateSlots(bp)
                                + (undoOwner != null ? "§a. Cofnięcie: §e/struktury cofnij" : "§a."));
                        if (onDone != null) {
                            onDone.accept(instance);
                        }
                    }
                } catch (RuntimeException e) {
                    cancel();
                    busy = false;
                    if (undoOwner != null) {
                        pushHistory(undoOwner, record);
                    }
                    plugin.getLogger().log(Level.SEVERE, "Błąd podczas stawiania struktury", e);
                    send(feedback, "§cStawianie przerwane przez błąd (szczegóły w konsoli).");
                    if (onDone != null) {
                        onDone.accept(null);
                    }
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
        return true;
    }

    /** Stan bloku po obrocie; obrócone stany są zapamiętywane, bo struktura powtarza te same bloki tysiące razy. */
    private BlockData rotated(String state, int steps) {
        int s = ((steps % 4) + 4) % 4;
        return rotatedCache.get(s).computeIfAbsent(state, k -> resolve(Rotation.rotateState(k, s)));
    }

    /** Wynik {@link #registerPlaced}: instancja i ile skrzyń wylosowano. */
    public record Registered(StructureInstance instance, int crates) {
    }

    /**
     * Rejestruje strukturę, której bloki już stoją w świecie (np. wygenerowane przez generator chunków).
     * Nic nie stawia: łączy szyby i płoty z sąsiadami, pisze napisy, stawia modele, losuje skrzynie i zakłada
     * ochronę. Wątek serwera.
     */
    public Registered registerPlaced(Blueprint bp, Placement placement, String key, boolean automatic) {
        World world = Bukkit.getWorld(placement.world());
        if (world == null) {
            throw new IllegalArgumentException("Nie ma świata '" + placement.world() + "'");
        }
        // Szyby i płoty na krawędziach struktury łączą się z sąsiednimi chunkami, więc robimy to dopiero tutaj.
        for (Map.Entry<Blueprint.Pos, String> entry : bp.blocks().entrySet()) {
            if (mayConnect(entry.getValue())) {
                Blueprint.Pos p = entry.getKey();
                int[] w = placement.toWorld(p.x(), p.y(), p.z());
                connectAt(world, w[0], w[1], w[2]);
            }
        }
        for (Blueprint.SignSpec spec : bp.signs()) {
            writeSign(world, placement, spec);
        }
        List<PropService.WorldProp> modelList = new ArrayList<>();
        props.fromBlueprint(world, bp, placement, modelList);
        if (props.replacesFurniture(bp)) {
            // Generator chunków stawia meble jako zwykłe bloki (np. szkliwiona terakota, szulkery). Zamieniamy je
            // tak jak przy wklejaniu: bariera w miejscu bloku i model nad nią. Drzwi zostają bez modelu.
            int steps = placement.steps();
            List<PropService.WorldProp> found = new ArrayList<>();
            for (Map.Entry<Blueprint.Pos, String> entry : bp.blocks().entrySet()) {
                Blueprint.Pos p = entry.getKey();
                int[] w = placement.toWorld(p.x(), p.y(), p.z());
                found.clear();
                BlockData data = rotated(entry.getValue(), steps);
                BlockData placed = farmWater(bp, data) ? data : props.furniture(world, w[0], w[1], w[2], data, found);
                // Łóżko ma model tylko przy wezgłowiu, ale barierą staje się każda połowa. Gdyby nogi zostały
                // zwykłym łóżkiem, w świecie stałaby ucięta połowa łóżka z Minecrafta obok modelu.
                if (placed.getMaterial() != Material.BARRIER) {
                    continue;
                }
                Block block = world.getBlockAt(w[0], w[1], w[2]);
                if (block.getType() == data.getMaterial()) {
                    block.setBlockData(placed, false);
                    modelList.addAll(found);
                }
            }
        }
        props.spawn(modelList);
        registerStations(world, bp, placement, null);
        int[] center = placement.center(bp);
        String id = UUID.randomUUID().toString().substring(0, 8);
        StructureInstance instance = new StructureInstance(id, bp.id(), placement, center[0], center[2],
                automatic, System.currentTimeMillis());
        instance.footprint(Box.of(bp, placement));
        instance.externalKey(key);
        store.add(instance);
        protection.onPlaced(instance);
        int placed = crates.refresh(instance, true);
        store.save();
        return new Registered(instance, placed);
    }

    /**
     * Stawia od nowa modele mebli i rekwizytów w postawionej strukturze. Modele to encje (wyświetlacze
     * przedmiotów), więc np. {@code /killall all} z Essentials usuwa je razem z potworami, a w strukturze
     * zostają same bariery. Stare modele są najpierw zdejmowane, więc można to wołać wiele razy.
     * Mebel wraca tam, gdzie w świecie stoi bariera. Meble, które nadal są zwykłymi blokami (np. połowa
     * łóżka w nogach w strukturach z generatora chunków), zamieniają się teraz na barierę z modelem.
     *
     * <p>Działa tylko w chunkach wczytanych razem z encjami. Niewczytanych {@code /killall} i tak nie
     * dotyka, a ich modele leżą zapisane na dysku, więc nie stawiamy ich drugi raz.
     *
     * @return liczba postawionych modeli albo -1, gdy żaden chunk struktury nie jest wczytany
     */
    public int restoreProps(StructureInstance instance, Blueprint bp) {
        Placement placement = instance.placement();
        World world = Bukkit.getWorld(placement.world());
        if (world == null) {
            return -1;
        }
        Box box = Box.of(bp, placement);
        Set<Long> ready = new HashSet<>();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                if (world.isChunkLoaded(cx, cz) && world.getChunkAt(cx, cz).isEntitiesLoaded()) {
                    ready.add(chunkKey(cx, cz));
                }
            }
        }
        if (ready.isEmpty()) {
            return -1;
        }
        List<PropService.WorldProp> list = new ArrayList<>();
        props.fromBlueprint(world, bp, placement, list);
        if (props.replacesFurniture(bp)) {
            // struktury z generatora chunków mają drzwi bez modeli
            boolean pasted = instance.externalKey() == null;
            int steps = placement.steps();
            List<PropService.WorldProp> found = new ArrayList<>();
            for (Map.Entry<Blueprint.Pos, String> entry : bp.blocks().entrySet()) {
                Blueprint.Pos p = entry.getKey();
                int[] w = placement.toWorld(p.x(), p.y(), p.z());
                if (!ready.contains(chunkKey(w[0] >> 4, w[2] >> 4))) {
                    continue;
                }
                found.clear();
                BlockData data = rotated(entry.getValue(), steps);
                BlockData placed = farmWater(bp, data) ? data : props.furniture(world, w[0], w[1], w[2], data, found);
                boolean door = placed == data;
                if (door) {
                    if (pasted) {
                        list.addAll(found);
                    }
                    continue;
                }
                Block block = world.getBlockAt(w[0], w[1], w[2]);
                if (block.getType() == data.getMaterial()) {
                    block.setBlockData(placed, false); // mebel został zwykłym blokiem: bariera jak przy wklejaniu
                } else if (block.getType() != Material.BARRIER) {
                    continue; // ktoś go rozbił albo stoi tu coś innego
                }
                list.addAll(found);
            }
        }
        list.removeIf(prop -> !ready.contains(chunkKey(prop.center().getBlockX() >> 4, prop.center().getBlockZ() >> 4)));
        props.remove(world, box, placement.originY(), placement.originY() + bp.height(),
                location -> ready.contains(chunkKey(location.getBlockX() >> 4, location.getBlockZ() >> 4)));
        props.spawn(list);
        // Modele stanowisk AxonItems też giną od /killall; ponowna rejestracja jest idempotentna i stawia je od nowa.
        registerStations(world, bp, placement, ready);
        return list.size();
    }

    /**
     * Stanowiska AxonItems ze struktury (sekcja {@code stanowiska:}, np. recyklery) rejestrowane jako publiczne.
     * Kierunek frontu obraca się razem ze strukturą. {@code chunks} ogranicza do wczytanych chunków (null = wszystkie).
     *
     * @return liczba zarejestrowanych stanowisk
     */
    private int registerStations(World world, Blueprint bp, Placement placement, Set<Long> chunks) {
        int done = 0;
        for (Blueprint.StationSpec station : bp.stations()) {
            Blueprint.Pos p = station.pos();
            int[] w = placement.toWorld(p.x(), p.y(), p.z());
            if (chunks != null && !chunks.contains(chunkKey(w[0] >> 4, w[2] >> 4))) {
                continue;
            }
            if (AxonItemsBridge.registerStation(world.getName(), w[0], w[1], w[2], station.type(),
                    placement.rotateFacing(station.facing()))) {
                done++;
            }
        }
        return done;
    }

    private static long chunkKey(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xffffffffL);
    }

    private StructureInstance finish(Blueprint bp, Placement placement, PasteRecord record, boolean automatic) {
        World world = record.world;
        connectNeighbours(world, record);
        for (Blueprint.SignSpec spec : bp.signs()) {
            writeSign(world, placement, spec);
        }
        props.spawn(record.props);
        registerStations(world, bp, placement, null);
        int[] center = placement.center(bp);
        String id = UUID.randomUUID().toString().substring(0, 8);
        StructureInstance instance = new StructureInstance(id, bp.id(), placement, center[0], center[2],
                automatic, System.currentTimeMillis());
        instance.footprint(Box.of(bp, placement));
        record.instanceId = id;
        store.add(instance);
        protection.onPlaced(instance);
        record.cratesPlaced = crates.refresh(instance, true);
        store.save();
        return instance;
    }

    public boolean undo(UUID owner, CommandSender feedback) {
        Deque<PasteRecord> records = history.get(owner);
        if (records == null || records.isEmpty() || busy) {
            return false;
        }
        PasteRecord record = records.pop();
        busy = true;
        if (record.instanceId != null) {
            StructureInstance instance = store.get(record.instanceId);
            if (instance != null) {
                crates.clear(instance);
                protection.onRemoved(instance);
                store.remove(instance.id());
            }
        }
        if (!record.props.isEmpty()) {
            props.remove(record.world, record.footprint, record.minY, record.maxY);
        }
        List<Snapshot> snapshots = record.snapshots;
        send(feedback, "§7Cofam §e" + record.structureName + "§7 (" + snapshots.size() + " bloków)...");
        new BukkitRunnable() {
            private int index = snapshots.size() - 1;

            @Override
            public void run() {
                int end = Math.max(index - settings.blocksPerTick(), -1);
                for (; index > end; index--) {
                    Snapshot s = snapshots.get(index);
                    record.world.getBlockAt(s.x(), s.y(), s.z()).setBlockData(s.data(), false);
                }
                if (index < 0) {
                    cancel();
                    busy = false;
                    send(feedback, "§aCofnięto §e" + record.structureName + "§a.");
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
        return true;
    }

    private void pushHistory(UUID owner, PasteRecord record) {
        Deque<PasteRecord> records = history.computeIfAbsent(owner, k -> new ArrayDeque<>());
        records.push(record);
        while (records.size() > HISTORY_SIZE) {
            records.removeLast();
        }
    }

    // ------------------------------------------------------------------ dopasowanie terenu

    /**
     * Teren pod, nad i wokół struktury:
     * <ul>
     *     <li>pod strukturą dosypuje grunt aż do litej ziemi (żadnych dziur i jaskiń pod podłogą),</li>
     *     <li>nad strukturą wycina drzewa i pagórki,</li>
     *     <li>w pasie wokół struktury podnosi albo obniża teren liniowo od poziomu struktury do naturalnego,
     *     żeby nie było klifów ani rowów na krawędzi.</li>
     * </ul>
     */
    private void planTerrain(World world, Blueprint bp, Placement placement, Map<Long, Op> ops) {
        int bottomY = placement.originY();
        int baseY = bottomY + bp.ground();
        int topY = bottomY + bp.height();
        int margin = Math.max(0, settings.smoothing());
        BlockData air = resolve("minecraft:air");
        BlockData stone = resolve("minecraft:stone");

        for (int lx = -margin; lx < bp.width() + margin; lx++) {
            for (int lz = -margin; lz < bp.depth() + margin; lz++) {
                int[] w = placement.toWorld(lx, 0, lz);
                int x = w[0];
                int z = w[2];
                Terrain.Column column = Terrain.scan(world, x, z);
                BlockData top = resolve(column.top());
                BlockData under = resolve(column.under());
                int dx = lx < 0 ? -lx : Math.max(0, lx - (bp.width() - 1));
                int dz = lz < 0 ? -lz : Math.max(0, lz - (bp.depth() - 1));
                int distance = Math.max(dx, dz);

                if (distance == 0) {
                    // nad strukturą: wycinamy wszystko do clearAbove
                    for (int y = topY; y < topY + settings.clearAbove(); y++) {
                        if (!world.getBlockAt(x, y, z).getType().isAir()) {
                            put(ops, x, y, z, air);
                        }
                    }
                    // pod strukturą (albo pod jej podziemiem): fundament do litego gruntu
                    for (int depth = 1; depth <= settings.maxFoundation(); depth++) {
                        int y = bottomY - depth;
                        Material type = world.getBlockAt(x, y, z).getType();
                        if (Terrain.isGround(type)) {
                            break;
                        }
                        put(ops, x, y, z, depth <= 3 && bp.ground() == 0 ? under : stone);
                    }
                    continue;
                }

                // pas wygładzania: cel = poziom struktury przechodzący liniowo w naturalny teren
                int surface = column.surfaceY();
                int target = baseY + (int) Math.round((surface - baseY) * (distance / (double) (margin + 1)));
                if (surface < target) {
                    int from = Math.max(surface + 1, target - settings.maxFoundation());
                    for (int y = from; y <= target; y++) {
                        put(ops, x, y, z, y == target ? top : under);
                    }
                    if (!column.liquid() && surface >= from - 1) {
                        put(ops, x, surface, z, under);
                    }
                } else if (surface > target) {
                    for (int y = target + 1; y <= surface; y++) {
                        put(ops, x, y, z, air);
                    }
                    put(ops, x, target, z, top);
                }
                // drzewa i rośliny nad wyrównanym gruntem
                int ground = Math.min(surface, target);
                for (int y = ground + 1; y <= ground + settings.clearAbove(); y++) {
                    Material type = world.getBlockAt(x, y, z).getType();
                    if (type.isAir()) {
                        continue;
                    }
                    if (Terrain.isVegetation(type) || !type.isSolid()) {
                        if (!ops.containsKey(key(x, y, z)) && !Terrain.isLiquid(type)) {
                            put(ops, x, y, z, air);
                        }
                    }
                }
            }
        }
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | ((y + 2048) & 0xFFF);
    }

    private static void put(Map<Long, Op> ops, int x, int y, int z, BlockData data) {
        long k = key(x, y, z);
        ops.remove(k); // nowsza operacja trafia na koniec kolejki
        ops.put(k, new Op(x, y, z, data));
    }

    private BlockData resolve(Material material) {
        return resolve(material.getKey().toString());
    }

    private BlockData resolve(String state) {
        return dataCache.computeIfAbsent(state, s -> {
            try {
                return Bukkit.createBlockData(s);
            } catch (IllegalArgumentException e) {
                String fixed = pl.axon.structure.core.BlockStateRepair.repair(s, PasteService::parses);
                if (fixed != null) {
                    plugin.getLogger().warning("Błędny stan bloku w strukturze: " + s + ", stawiam " + fixed
                            + ". Popraw plik .axs.");
                    return Bukkit.createBlockData(fixed);
                }
                plugin.getLogger().warning("Nieprawidłowy stan bloku w strukturze: " + s);
                return Bukkit.createBlockData(Material.STONE);
            }
        });
    }

    private static boolean parses(String state) {
        try {
            Bukkit.createBlockData(state);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ łączenie szyb, płotów i murków

    private enum Family {PANE, FENCE, WALL}

    private static Family familyOf(Material material) {
        String name = material.name();
        if (name.endsWith("_PANE") || name.equals("IRON_BARS")) {
            return Family.PANE;
        }
        if (name.endsWith("_FENCE")) {
            return Family.FENCE;
        }
        if (name.endsWith("_WALL")) {
            return Family.WALL;
        }
        return null;
    }

    /** Bloki stawiane są bez fizyki, więc szyby, kraty, płoty i murki łączymy z sąsiadami ręcznie. */
    private void connectNeighbours(World world, PasteRecord record) {
        for (Snapshot snapshot : record.snapshots) {
            connectAt(world, snapshot.x(), snapshot.y(), snapshot.z());
        }
    }

    /** Ustawia połączenia jednego szyby, płotu albo murku z sąsiadami; inne bloki zostają bez zmian. */
    private void connectAt(World world, int x, int y, int z) {
        BlockFace[] sides = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};
        Block block = world.getBlockAt(x, y, z);
        Family family = familyOf(block.getType());
        if (family == null) {
            return;
        }
        StringBuilder state = new StringBuilder(block.getType().getKey().toString()).append('[');
        for (BlockFace face : sides) {
            Material type = block.getRelative(face).getType();
            boolean connect = type.isOccluding() || familyOf(type) == family;
            String side = face.name().toLowerCase(Locale.ROOT);
            if (family == Family.WALL) {
                state.append(side).append('=').append(connect ? "low" : "none").append(',');
            } else {
                state.append(side).append('=').append(connect).append(',');
            }
        }
        if (family == Family.WALL) {
            state.append("up=true,");
        }
        state.setCharAt(state.length() - 1, ']');
        block.setBlockData(resolve(state.toString()), false);
    }

    /** Pre-filtr po nazwie stanu; właściwe sprawdzenie robi {@link #familyOf}. */
    private static boolean mayConnect(String state) {
        int bracket = state.indexOf('[');
        String name = bracket < 0 ? state : state.substring(0, bracket);
        return name.endsWith("_pane") || name.endsWith("iron_bars") || name.endsWith("_fence") || name.endsWith("_wall");
    }

    @SuppressWarnings("deprecation")
    private void writeSign(World world, Placement placement, Blueprint.SignSpec spec) {
        Blueprint.Pos p = spec.pos();
        int[] w = placement.toWorld(p.x(), p.y(), p.z());
        BlockState state = world.getBlockAt(w[0], w[1], w[2]).getState();
        if (!(state instanceof Sign sign)) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            sign.getSide(Side.FRONT).setLine(i, spec.lines()[i]);
        }
        sign.setWaxed(true);
        sign.update(true, false);
    }

    private static void send(CommandSender sender, String message) {
        if (sender != null) {
            sender.sendMessage(message);
        }
    }

    /** W Agro-Pol pełne kotły to studnia, poidła i stanowisko gospodarza.
     * Furniture.sink używa poziomu 1 lub 2 i nadal dostaje model umywalki. */
    private static boolean farmWater(Blueprint bp, BlockData data) {
        return "gospodarstwo".equals(bp.id()) && data.getMaterial() == org.bukkit.Material.WATER_CAULDRON
                && data instanceof org.bukkit.block.data.Levelled water && water.getLevel() == 3;
    }
}
