package pl.axon.structure.loot;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.axon.structure.StructureLibrary;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Placement;
import pl.axon.structure.core.StructureInstance;
import pl.axon.structure.world.InstanceStore;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Losuje i odświeża skrzynie w postawionych strukturach. */
public final class CrateService {

    /** Znacznik wyświetlaczy z modelem skrzyni, żeby dało się je potem znaleźć i usunąć. */
    private static final String MODEL_TAG = "axs_model";

    /**
     * @param emptyLoot skrzynie stoją, ale są puste (loot jeszcze nieustalony); dotyczy też zrzutów i zabitych NPC
     */
    public record Settings(long intervalMillis, int playerBlockRadius, boolean replaceFull, boolean emptyLoot) {
    }

    private final JavaPlugin plugin;
    private final StructureLibrary library;
    private final InstanceStore store;
    private final Random random = new Random();
    private final Set<String> warnedPools = new HashSet<>();
    private final Set<Material> decorationTypes = new HashSet<>();
    private LootConfig loot;
    private Settings settings;
    private BukkitTask task;
    private String dropPool = "";
    private ContainerService containers;
    private Set<String> npcRotationOwners = Set.of();
    private java.util.function.Consumer<String> rotationListener = id -> {
    };

    /** Wywoływane po każdym Rzucie struktury (np. żeby kopalnia odnowiła rudy). */
    public void onRotation(java.util.function.Consumer<String> listener) {
        this.rotationListener = listener;
    }

    public CrateService(JavaPlugin plugin, StructureLibrary library, InstanceStore store) {
        this.plugin = plugin;
        this.library = library;
        this.store = store;
    }

    public void configure(LootConfig loot, Settings settings) {
        this.loot = loot;
        this.settings = settings;
        warnedPools.clear();
        decorationTypes.clear();
        for (CrateClass crate : loot.classes().values()) {
            if (!crate.decoration().isBlank()) {
                try {
                    decorationTypes.add(Bukkit.createBlockData(crate.decoration()).getMaterial());
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Zła dekoracja w klasie '" + crate.id() + "': " + crate.decoration());
                }
            }
        }
    }

    /** Pula oznaczająca miejsca zrzutów: tych punktów nie losujemy przy odświeżaniu, obsługuje je {@link AirdropService}. */
    public void dropPool(String pool) {
        this.dropPool = pool == null ? "" : pool;
    }

    public LootConfig loot() {
        return loot;
    }

    /** {@code loot.puste}: skrzynie, zrzuty i zabici NPC nic nie dają, tabele lootu czekają w configu na później. */
    public boolean emptyLoot() {
        return settings != null && settings.emptyLoot();
    }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L * 30, 20L * 30);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public void setNpcRotationOwners(Set<String> instanceIds) {
        npcRotationOwners = Set.copyOf(instanceIds);
    }

    /** Czas skrócony przy wielu graczach ({@code odnawianie-przy-graczach}). AxonNPC2 liczy nim czas do Rzutu. */
    public long scaledRespawn(long millis) {
        return RespawnScaling.scale(millis);
    }

    boolean usesNpcRotation(String instanceId) {
        return npcRotationOwners.contains(instanceId);
    }

    /** Wątek serwera. Zwraca początek nowego Rzutu albo 0, gdy nie można go wykonać. */
    public long refreshForNpcRotation(String id, long previousStart, long requestedStart) {
        StructureInstance instance = store.get(id);
        if (instance == null || !usesNpcRotation(id) || requestedStart <= previousStart) {
            return 0;
        }
        if (instance.lastNpcRotation > previousStart) {
            return instance.lastNpcRotation;
        }
        Blueprint blueprint = library.get(instance.structureId());
        World world = Bukkit.getWorld(instance.world());
        if (blueprint == null || world == null) {
            return 0;
        }
        loadCrateChunks(instance, blueprint, world);
        if (refresh(instance, true, true) < 0) {
            return 0;
        }
        instance.lastNpcRotation = requestedStart;
        store.save();
        return requestedStart;
    }

    private void loadCrateChunks(StructureInstance instance, Blueprint blueprint, World world) {
        Set<Long> loaded = new HashSet<>();
        for (Blueprint.SpawnPoint point : blueprint.spawnPoints()) {
            if (isMarker(point.pool())) continue;
            int[] position = instance.placement().toWorld(point.pos().x(), point.pos().y(), point.pos().z());
            int x = position[0] >> 4;
            int z = position[2] >> 4;
            long key = ((long) x << 32) | (z & 0xffffffffL);
            if (loaded.add(key) && !world.isChunkLoaded(x, z)) {
                world.getChunkAt(x, z);
            }
        }
    }

    /** Gracz w pobliżu wstrzymuje odnowienie najwyżej tyle (jak w strukturach z NPC), żeby nie blokował go na zawsze. */
    static final long MAX_BLOCKED_MILLIS = 10 * 60_000L;

    private void tick() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (StructureInstance instance : store.all()) {
            if (usesNpcRotation(instance.id())) continue;
            boolean farm = instance.farmCycle();
            if (farm && instance.renewalDue == 0) continue;
            long due = farm ? instance.renewalDue
                    : instance.lastRefresh() + RespawnScaling.scale(settings.intervalMillis());
            if (now < due) {
                continue;
            }
            World world = Bukkit.getWorld(instance.world());
            if (world == null || (!farm && !world.isChunkLoaded(instance.centerX() >> 4, instance.centerZ() >> 4))) {
                continue;
            }
            if (now - due < MAX_BLOCKED_MILLIS && playerNearby(world, instance)) {
                continue;
            }
            if (farm) {
                Blueprint bp = library.get(instance.structureId());
                if (bp == null) continue;
                // A cycle is rare and shared by all slots, including those across a chunk border.
                for (Blueprint.SpawnPoint point : bp.spawnPoints()) {
                    if (isMarker(point.pool())) continue;
                    int[] at = instance.placement().toWorld(point.pos().x(), point.pos().y(), point.pos().z());
                    world.getChunkAt(at[0] >> 4, at[2] >> 4);
                }
            }
            if (refresh(instance, farm, true) >= 0) {
                if (farm) {
                    if (!instance.farmNames.isEmpty()) instance.previousFarmNames = instance.farmNames;
                    instance.farmNames = List.of();
                    instance.nameRequest = 0;
                    instance.residentsPresent = null;
                    instance.renewalDue = 0;
                }
                changed = true;
            }
        }
        if (changed) {
            store.save();
        }
    }

    /** Czy w tym bloku albo tuż pod nim struktura ma punkt skrzyni, NPC, ramki czy żyły (NPC ma dwie kratki). */
    public boolean hasSpot(org.bukkit.block.Block block) {
        for (StructureInstance owner : store.inWorld(block.getWorld().getName())) {
            Blueprint bp = library.get(owner.structureId());
            if (bp == null || !pl.axon.structure.core.Box.of(bp, owner.placement()).contains(block.getX(), block.getZ())) continue;
            for (Blueprint.SpawnPoint point : bp.spawnPoints()) {
                int[] at = owner.placement().toWorld(point.pos().x(), point.pos().y(), point.pos().z());
                if (at[0] == block.getX() && at[2] == block.getZ()
                        && (at[1] == block.getY() || at[1] + 1 == block.getY())) return true;
            }
        }
        return false;
    }

    /** Czy znacznik puli może dać otwierany pojemnik. */
    public boolean hasOpenableCrates(String poolId) {
        if (isMarker(poolId)) return false;
        CratePool pool = loot.pool(poolId);
        if (pool == null) return false;
        return pool.weights().keySet().stream().map(loot::crateClass)
                .anyMatch(crate -> crate != null && crate.kind() != CrateClass.Kind.FRAME);
    }

    StructureInstance trackedContainerAt(Location at) {
        if (at == null || at.getWorld() == null) return null;
        for (StructureInstance owner : store.inWorld(at.getWorld().getName())) {
            if (!owner.farmCycle() && !usesNpcRotation(owner.id())) continue;
            Blueprint bp = library.get(owner.structureId());
            if (bp == null || !pl.axon.structure.core.Box.of(bp, owner.placement()).contains(at.getBlockX(), at.getBlockZ())) continue;
            for (Blueprint.SpawnPoint point : bp.spawnPoints()) {
                if (isMarker(point.pool()) || point.kind() != Blueprint.SpawnKind.CRATE) continue;
                int[] xyz = owner.placement().toWorld(point.pos().x(), point.pos().y(), point.pos().z());
                if (xyz[0] == at.getBlockX() && xyz[1] == at.getBlockY() && xyz[2] == at.getBlockZ()) return owner;
            }
        }
        return null;
    }

    private boolean playerNearby(World world, StructureInstance instance) {
        int radius = settings.playerBlockRadius();
        if (radius <= 0) {
            return false;
        }
        double limit = (double) radius * radius;
        for (Player player : world.getPlayers()) {
            Location l = player.getLocation();
            if (instance.edgeDistanceSquared(l.getX(), l.getZ()) < limit) {
                return true;
            }
        }
        return false;
    }

    /**
     * Losuje skrzynie od nowa.
     *
     * @param force też pełne skrzynie (np. zaraz po postawieniu albo z komendy)
     * @return liczba postawionych skrzyń albo -1, gdy struktura nie jest wczytana
     */
    public int refresh(StructureInstance instance, boolean force) {
        return refresh(instance, force, false);
    }

    /** Jak {@link #refresh(StructureInstance, boolean)}; {@code rotation} to Rzut (ogłasza skrzynie wojskowe). */
    private int refresh(StructureInstance instance, boolean force, boolean rotation) {
        Blueprint bp = library.get(instance.structureId());
        World world = Bukkit.getWorld(instance.world());
        if (bp == null || world == null) {
            return -1;
        }
        Placement placement = instance.placement();
        int placed = 0;
        Map<String, String> announced = new LinkedHashMap<>(); // klasa → pojemnik, do ogłoszenia po Rzucie
        List<Blueprint.SpawnPoint> points = bp.spawnPoints();
        for (int i = 0; i < points.size(); i++) {
            Blueprint.SpawnPoint point = points.get(i);
            if (isMarker(point.pool())) {
                continue;
            }
            int[] w = placement.toWorld(point.pos().x(), point.pos().y(), point.pos().z());
            if (!world.isChunkLoaded(w[0] >> 4, w[2] >> 4)) {
                continue;
            }
            String facing = placement.rotateFacing(point.facing());
            String key = containerKey(instance, i);
            boolean ok;
            if (point.kind() == Blueprint.SpawnKind.FRAME) {
                ok = refreshFrame(world, w, facing, point.pool(), force, tierOf(instance));
            } else if (containers != null && containers.has(key)) {
                // pojemnik-model odnawia się sam; tu tylko sprzątamy starą skrzynię-blok sprzed zmiany klasy
                Block block = world.getBlockAt(w[0], w[1], w[2]);
                if (isCrateBlock(block.getType())
                        && (force || !(block.getState() instanceof Container c) || isEmpty(c))) {
                    removeCrate(block);
                }
                ok = force && (rotation ? containers.rotate(key) : containers.reroll(key));
                if (rotation && ok) containers.ownTimerCrate(key).ifPresent(id -> announced.put(id, key));
            } else {
                ok = refreshCrate(world, w, facing, point.pool(), force, instance, key);
                if (rotation && ok && containers != null) {
                    containers.ownTimerCrate(key).ifPresent(id -> announced.put(id, key));
                }
            }
            if (ok) {
                placed++;
            }
        }
        TierConfig.Tier tier = tierOf(instance);
        if (containers != null && tier.hqmPerStructure()) {
            containers.assignHqm(instance.id(), settings.emptyLoot() ? 0 : tier.rollHqm(random));
        }
        instance.lastRefresh(System.currentTimeMillis());
        if (containers != null) announced.values().forEach(containers::announceRotation); // raz na strukturę i rodzaj
        if (rotation) rotationListener.accept(instance.id());
        return placed;
    }

    /** Usuwa skrzynie i ramki struktury (przy cofaniu). */
    public void clear(StructureInstance instance) {
        Blueprint bp = library.get(instance.structureId());
        World world = Bukkit.getWorld(instance.world());
        if (bp == null || world == null) {
            return;
        }
        if (containers != null) {
            containers.removeOwner(instance.id());
        }
        for (Blueprint.SpawnPoint point : bp.spawnPoints()) {
            if (isMarker(point.pool())) {
                continue;
            }
            int[] w = instance.placement().toWorld(point.pos().x(), point.pos().y(), point.pos().z());
            if (point.kind() == Blueprint.SpawnKind.FRAME) {
                removeFrames(world, w);
            } else {
                Block block = world.getBlockAt(w[0], w[1], w[2]);
                if (isCrateBlock(block.getType())) {
                    removeCrate(block);
                }
            }
        }
    }

    /**
     * Miejsca, które nie są skrzyniami: zrzuty, strażnicy ({@code npc-}) i wszystkie znaczniki {@code punkt-}
     * (stanowiska oazy, żyły rudy {@code punkt-ruda}, zwierzęta {@code punkt-zwierze-*}).
     */
    /** Ile miejsc w strukturze to skrzynie (bez znaczników, strażników i miejsca zrzutu). */
    public int crateSlots(pl.axon.structure.core.Blueprint bp) {
        int n = 0;
        for (pl.axon.structure.core.Blueprint.SpawnPoint point : bp.spawnPoints()) {
            if (!isMarker(point.pool())) {
                n++;
            }
        }
        return n;
    }

    private boolean isMarker(String pool) {
        String p = pool.toLowerCase(Locale.ROOT);
        return p.equalsIgnoreCase(dropPool) || p.startsWith("npc-") || p.startsWith("punkt-");
    }

    /** Pojemniki-modele, które CrateService stawia w miejscach skrzyń, gdy pula wylosuje klasę {@code blok: model}. */
    public void containers(ContainerService containers) {
        this.containers = containers;
    }

    private static String containerKey(StructureInstance instance, int point) {
        return instance.id() + ":" + point;
    }

    /**
     * Po starcie serwera: pojemniki-modele żyją tylko w pamięci, więc punkty, których pula ma klasę z modelem,
     * rejestrujemy od nowa. Losują się, gdy ich chunk się wczyta.
     */
    public int restoreContainers() {
        if (containers == null) {
            return 0;
        }
        int n = 0;
        for (StructureInstance instance : store.all()) {
            Blueprint bp = library.get(instance.structureId());
            if (bp == null) {
                continue;
            }
            List<Blueprint.SpawnPoint> points = bp.spawnPoints();
            for (int i = 0; i < points.size(); i++) {
                Blueprint.SpawnPoint point = points.get(i);
                if (point.kind() != Blueprint.SpawnKind.CRATE || isMarker(point.pool())
                        || !hasModels(point.pool(), tierOf(instance))) {
                    continue;
                }
                int[] w = instance.placement().toWorld(point.pos().x(), point.pos().y(), point.pos().z());
                String key = containerKey(instance, i);
                containers.register(key, instance.world(), w[0], w[1], w[2],
                        yawOf(instance.placement().rotateFacing(point.facing()), key), point.pool(), instance.id());
                n++;
            }
        }
        return n;
    }

    /** Czy pula (razem z ulepszeniami tieru) może wylosować pojemnik-model. */
    private boolean hasModels(String poolId, TierConfig.Tier tier) {
        CratePool pool = loot.pool(poolId);
        if (pool == null) {
            return false;
        }
        for (String classId : pool.weights().keySet()) {
            if (isModel(classId)) {
                return true;
            }
            Map<String, Double> targets = tier.upgrades().get(classId);
            if (targets != null) {
                for (String target : targets.keySet()) {
                    if (isModel(target)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isModel(String classId) {
        CrateClass crate = loot.crateClass(classId);
        return crate != null && crate.kind() == CrateClass.Kind.MODEL;
    }

    /** Przód pojemnika w stronę punktu; beczki skierowane w górę dostają stały, ale różny dla każdego miejsca obrót. */
    private static float yawOf(String facing, String key) {
        return switch (facing) {
            case "south" -> 0f;
            case "west" -> 90f;
            case "north" -> 180f;
            case "east" -> 270f;
            default -> 90f * Math.floorMod(key.hashCode(), 4);
        };
    }

    /** Klasa wylosowana z puli albo null („brak”, nieznana pula). */
    public CrateClass pickClass(String poolId) {
        return pickClass(poolId, TierConfig.Tier.NONE);
    }

    /** Klasa wylosowana z puli i ulepszona według tieru struktury ({@code tiery.poziomy.N.ulepszenia}). */
    public CrateClass pickClass(String poolId, TierConfig.Tier tier) {
        return poolId == null ? null : pick(poolId, tier);
    }

    /** Tier struktury (z {@code tiery.struktury}); null albo nieznana = bez tieru. */
    public TierConfig.Tier tierOf(StructureInstance instance) {
        return instance == null || loot == null ? TierConfig.Tier.NONE
                : loot.tiers().forStructure(instance.structureId());
    }

    /** Tier struktury o id instancji (pojemniki i strażnicy znają tylko id właściciela). */
    public TierConfig.Tier tierOf(String instanceId) {
        return instanceId == null ? TierConfig.Tier.NONE : tierOf(store.get(instanceId));
    }

    private CrateClass pick(String poolId, TierConfig.Tier tier) {
        CratePool pool = loot.pool(poolId);
        if (pool == null) {
            if (warnedPools.add(poolId)) {
                plugin.getLogger().warning("Brak puli '" + poolId + "' w config.yml – to miejsce zostaje puste.");
            }
            return null;
        }
        String classId = pool.roll(random);
        if (classId != null && pool.mayBeEmpty() && random.nextDouble() >= loot.occupancy()) {
            classId = null; // loot.zapelnienie: część miejsc, które mogą być puste, zostaje pusta
        }
        classId = tier.upgrade(classId, random);
        return classId == null ? null : loot.crateClass(classId);
    }

    private boolean refreshCrate(World world, int[] w, String facing, String poolId, boolean force,
                                 StructureInstance instance, String key) {
        Block block = world.getBlockAt(w[0], w[1], w[2]);
        Material type = block.getType();
        if (isCrateBlock(type)) {
            if (!force && !settings.replaceFull() && block.getState() instanceof Container c && !isEmpty(c)) {
                return false;
            }
            removeCrate(block);
        } else if (!type.isAir()) {
            return false; // gracz coś tu postawił – nie ruszamy
        }
        TierConfig.Tier tier = tierOf(instance);
        CrateClass crate = pick(poolId, tier);
        if (crate == null || crate.kind() == CrateClass.Kind.FRAME) {
            return false;
        }
        // Zwykłych beczek Minecrafta nie stawiamy w strukturach (także z klas „blok: beczka” w starym
        // configu na serwerze). Taka wylosowana klasa działa jak „brak”, a beczka stojąca tu wcześniej
        // została już usunięta wyżej przez removeCrate.
        if (crate.kind() == CrateClass.Kind.BARREL) {
            return false;
        }
        if (crate.kind() == CrateClass.Kind.MODEL) {
            if (containers == null) {
                return false;
            }
            containers.place(key, world.getName(), w[0], w[1], w[2], yawOf(facing, key), poolId, instance.id(), crate);
            return true;
        }
        String horizontal = facing.equals("up") || facing.equals("down") ? "north" : facing;
        String state = crate.kind() == CrateClass.Kind.CHEST
                ? "minecraft:chest[facing=" + horizontal + ",type=single]"
                : "minecraft:barrel[facing=up,open=false]";
        block.setBlockData(Bukkit.createBlockData(state), false);
        BlockState blockState = block.getState();
        if (blockState instanceof Container container) {
            setName(container, crate.displayName());
            container.update(true, false);
        }
        if (block.getState() instanceof Container container) {
            container.getInventory().clear();
            if (!settings.emptyLoot()) {
                crate.fill(container.getInventory(), random, tier, 0, loot.boost(true));
            }
        }
        if (!crate.decoration().isBlank()) {
            Block above = block.getRelative(BlockFace.UP);
            if (above.getType().isAir()) {
                try {
                    BlockData decoration = Bukkit.createBlockData(crate.decoration());
                    above.setBlockData(decoration, false);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Zła dekoracja w klasie '" + crate.id() + "': " + crate.decoration());
                }
            }
        }
        if (!crate.model().isBlank()) {
            removeModels(block);
            spawnModel(block, crate, horizontal);
        }
        return true;
    }

    /**
     * Stawia wyświetlacz przedmiotu z modelem z paczki zasobów. Model jest odrobinę większy od bloku
     * i zakrywa go, a kliknięcie trafia w blok pod nim, więc pojemnik dalej się otwiera. Wyświetlacz
     * stoi blok wyżej i jest przesunięty w dół, bo w środku pełnego bloku światło wynosi 0 i model byłby czarny.
     */
    private void spawnModel(Block block, CrateClass crate, String facing) {
        NamespacedKey key = NamespacedKey.fromString(crate.model());
        if (key == null) {
            plugin.getLogger().warning("Zły model w klasie '" + crate.id() + "': " + crate.model());
            return;
        }
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(key);
        item.setItemMeta(meta);
        Location location = block.getLocation().add(0.5, 1.5, 0.5);
        location.setYaw(switch (facing) {
            case "north" -> 180f;
            case "east" -> -90f;
            case "west" -> 90f;
            default -> 0f;
        });
        block.getWorld().spawn(location, ItemDisplay.class, display -> {
            display.setItemStack(item);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setTransformation(new Transformation(new Vector3f(0f, -1f, 0f), new Quaternionf(),
                    new Vector3f(1f, 1f, 1f), new Quaternionf()));
            display.setDisplayWidth(1.2f);
            display.setDisplayHeight(1.5f);
            display.setViewRange(1.5f);
            display.addScoreboardTag(MODEL_TAG);
            display.setPersistent(true);
        });
    }

    private static void removeModels(Block block) {
        Location center = block.getLocation().add(0.5, 1.5, 0.5);
        for (ItemDisplay display : block.getWorld().getNearbyEntitiesByType(ItemDisplay.class, center, 0.6)) {
            if (display.getScoreboardTags().contains(MODEL_TAG)) {
                display.remove();
            }
        }
    }

    private boolean refreshFrame(World world, int[] w, String facing, String poolId, boolean force,
                                 TierConfig.Tier tier) {
        List<ItemFrame> frames = framesAt(world, w);
        // Usuń pozostałości po lootcie kart w już wklejonych strukturach.
        NamespacedKey oldCardKey = new NamespacedKey(plugin, "axon_access_card");
        for (ItemFrame frame : frames) {
            if (frame.getItem().getPersistentDataContainer().has(oldCardKey)) {
                frame.remove();
            }
        }
        if (!force && !settings.replaceFull()) {
            for (ItemFrame frame : frames) {
                if (frame.isValid() && !frame.getItem().getType().isAir()) {
                    return false; // przedmiot wciąż leży
                }
            }
        }
        removeFrames(world, w);
        if (settings.emptyLoot()) {
            return false; // przedmiot w ramce to też loot
        }
        CrateClass crate = pick(poolId, tier);
        if (crate == null || crate.kind() != CrateClass.Kind.FRAME) {
            return false;
        }
        List<ItemStack> items = crate.roll(random, tier, loot.boost(true));
        if (items.isEmpty()) {
            return false;
        }
        BlockFace face = BlockFace.valueOf(facing.toUpperCase(Locale.ROOT));
        Location location = new Location(world, w[0] + 0.5, w[1] + 0.5, w[2] + 0.5);
        try {
            world.spawn(location, ItemFrame.class, frame -> {
                frame.setFacingDirection(face, true);
                frame.setItem(items.get(0));
            });
            return true;
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Nie udało się postawić ramki na " + w[0] + " " + w[1] + " " + w[2]
                    + ": " + e.getMessage());
            return false;
        }
    }

    private List<ItemFrame> framesAt(World world, int[] w) {
        Location center = new Location(world, w[0] + 0.5, w[1] + 0.5, w[2] + 0.5);
        List<ItemFrame> frames = new java.util.ArrayList<>();
        for (Entity entity : world.getNearbyEntities(center, 0.6, 0.6, 0.6)) {
            if (entity instanceof ItemFrame frame) {
                frames.add(frame);
            }
        }
        return frames;
    }

    private void removeFrames(World world, int[] w) {
        for (ItemFrame frame : framesAt(world, w)) {
            frame.remove();
        }
    }

    private void removeCrate(Block block) {
        if (containers != null) containers.discardPending(block.getLocation());
        if (block.getState() instanceof Container container) {
            container.getInventory().clear();
        }
        block.setBlockData(Bukkit.createBlockData(Material.AIR), false);
        removeModels(block);
        Block above = block.getRelative(BlockFace.UP);
        if (decorationTypes.contains(above.getType())) {
            above.setBlockData(Bukkit.createBlockData(Material.AIR), false);
        }
    }

    private static boolean isCrateBlock(Material type) {
        return type == Material.CHEST || type == Material.BARREL;
    }

    private static boolean isEmpty(Container container) {
        for (ItemStack item : container.getInventory().getContents()) {
            if (item != null && !item.getType().isAir()) {
                return false;
            }
        }
        return true;
    }

    @SuppressWarnings("deprecation")
    private static void setName(Container container, String name) {
        container.setCustomName(name);
    }
}
