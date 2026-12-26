package pl.axon.structure.command;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import pl.axon.structure.AxonStructurePlugin;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Placement;
import pl.axon.structure.core.Rotation;
import pl.axon.structure.core.StructureInstance;
import pl.axon.structure.loot.CrateClass;
import pl.axon.structure.loot.CratePool;
import pl.axon.structure.loot.TierConfig;
import pl.axon.structure.vehicle.VehicleModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class StrukturyCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS =
            List.of("lista", "wklej", "generuj", "cofnij", "odswiez", "meble", "najblizsza", "usun", "klasy", "tiery", "pojemniki", "pojemnik", "zrzut", "oaza", "zycie", "wrak", "recykler", "przeladuj", "pomoc");
    /** Odległość (w blokach) między graczem a frontem struktury przy {@code wklej}. */
    private static final int FRONT_DISTANCE = 3;

    private final AxonStructurePlugin plugin;

    public StrukturyCommand(AxonStructurePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "pomoc" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "lista" -> list(sender);
            case "wklej" -> paste(sender, label, args);
            case "generuj" -> generate(sender, label, args);
            case "cofnij" -> undo(sender);
            case "odswiez" -> refresh(sender);
            case "meble" -> restoreProps(sender, args);
            case "najblizsza" -> nearest(sender);
            case "usun" -> forget(sender, args);
            case "klasy" -> classes(sender);
            case "tiery" -> tiers(sender);
            case "pojemniki" -> plugin.containers().status().forEach(sender::sendMessage);
            case "pojemnik" -> placeContainer(sender, label, args);
            case "oaza" -> plugin.oasis().status().forEach(sender::sendMessage);
            case "zycie" -> life(sender);
            case "zrzut" -> {
                // samo „zrzut” tylko informuje; zrzut na żądanie wymaga „teraz”, żeby nie odpalić go przypadkiem
                if (args.length >= 2 && args[1].equalsIgnoreCase("teraz")) {
                    sender.sendMessage(plugin.airdrops().trigger(sender));
                } else if (plugin.airdrops().isActive()) {
                    sender.sendMessage("§eZrzut już trwa. §7Nowy na żądanie: §e/" + label + " zrzut teraz");
                } else {
                    sender.sendMessage("§eNastępny zrzut: §f" + plugin.airdrops().nextInfo()
                            + "§e. §7Zrzut od razu: §e/" + label + " zrzut teraz");
                }
            }
            case "wrak" -> wreck(sender, label, args);
            case "recykler" -> recycler(sender, label, args);
            case "przeladuj" -> {
                plugin.reload();
                sender.sendMessage("§aPrzeładowano: " + plugin.library().all().size() + " struktur, "
                        + plugin.crates().loot().classes().size() + " klas skrzyń, "
                        + plugin.crates().loot().pools().size() + " pul.");
            }
            default -> help(sender, label);
        }
        return true;
    }

    private void help(CommandSender sender, String label) {
        sender.sendMessage("§6§lAXON Struktury");
        sender.sendMessage("§e/" + label + " lista §7– wczytane struktury");
        sender.sendMessage("§e/" + label + " wklej <nazwa> §7– stawia strukturę przed tobą, na twojej wysokości");
        sender.sendMessage("§e/" + label + " generuj <nazwa> §7– stawia ją wokół ciebie, dopasowaną do terenu");
        sender.sendMessage("§e/" + label + " cofnij §7– cofa twoje ostatnie postawienie");
        sender.sendMessage("§e/" + label + " odswiez §7– od razu losuje skrzynie w najbliższej strukturze");
        sender.sendMessage("§e/" + label + " meble [wszystkie] §7– stawia od nowa zniknięte modele mebli i pojemników "
                + "(np. po §f/killall all§7) w najbliższej albo we wszystkich wczytanych strukturach");
        sender.sendMessage("§e/" + label + " najblizsza §7– gdzie jest najbliższa postawiona struktura");
        sender.sendMessage("§e/" + label + " usun [id] §7– zapomina najbliższą strukturę: zdejmuje ochronę i skrzynie, bloki zostają");
        sender.sendMessage("§e/" + label + " klasy §7– klasy skrzyń i pule z configu");
        sender.sendMessage("§e/" + label + " tiery §7– tiery struktur: mnożnik lootu, ulepszenia skrzyń i dodatki");
        sender.sendMessage("§e/" + label + " pojemniki §7– beczki przy drogach i pojemniki-modele w strukturach");
        sender.sendMessage("§e/" + label + " pojemnik <klasa> §7– stawia pojemnik-model przed tobą (test, znika po restarcie)");
        sender.sendMessage("§e/" + label + " zrzut [teraz] §7– o której następny zrzut (teraz: zrzuca skrzynię od razu)");
        sender.sendMessage("§e/" + label + " oaza §7– stan oazy: stanowiska, sklep, czy działa Vault");
        sender.sendMessage("§e/" + label + " zycie §7– żyły rudy w kopalni, zwierzęta, odgłosy i czy loot jest pusty");
        sender.sendMessage("§e/" + label + " wrak [model|wyczysc] §7– stawia wrak pojazdu PRL przed tobą "
                + "(bez argumentu losuje; §fwyczysc§7 usuwa wszystkie wraki w świecie)");
        sender.sendMessage("§e/" + label + " recykler [usun] §7– patrz na blok w strukturze: recykler stanie w tym miejscu "
                + "w każdej kopii tej struktury (zapis w pliku struktury); §fusun§7 zdejmuje go z pliku");
        sender.sendMessage("§e/" + label + " przeladuj §7– wczytuje config i pliki struktur od nowa");
        sender.sendMessage("§7Z konsoli: §ewklej <nazwa> <świat> <x> <y> <z> [obrót 0-3]§7, "
                + "§egeneruj <nazwa> <świat> <x> <z> [obrót 0-3]");
    }

    private void list(CommandSender sender) {
        if (plugin.library().all().isEmpty()) {
            sender.sendMessage("§eBrak struktur. Wrzuć pliki .axs do §f"
                    + plugin.library().folder().getPath() + "§e i wpisz §f/struktury przeladuj§e.");
            return;
        }
        sender.sendMessage("§6Struktury:");
        for (Blueprint bp : plugin.library().all()) {
            sender.sendMessage("§e" + bp.id() + " §f– " + bp.name() + " §7(" + bp.width() + "×" + bp.depth() + "×"
                    + bp.height() + ", " + plugin.crates().crateSlots(bp) + " miejsc na skrzynie, "
                    + plugin.crates().loot().tiers().forStructure(bp.id()).label() + "§7)");
        }
    }

    private Blueprint structure(CommandSender sender, String label, String[] args, String usage) {
        if (args.length < 2) {
            sender.sendMessage("§cUżycie: /" + label + " " + usage);
            return null;
        }
        Blueprint bp = plugin.library().get(args[1]);
        if (bp == null) {
            sender.sendMessage("§cNie ma struktury §e" + args[1] + "§c. Zobacz §e/" + label + " lista§c.");
            return null;
        }
        if (plugin.paster().isBusy()) {
            sender.sendMessage("§cTrwa już stawianie albo cofanie, poczekaj chwilę.");
            return null;
        }
        return bp;
    }

    private void paste(CommandSender sender, String label, String[] args) {
        Blueprint bp = structure(sender, label, args, "wklej <nazwa> [świat x y z [obrót]]");
        if (bp == null) {
            return;
        }
        Placement placement;
        if (args.length >= 6) {
            try {
                int steps = args.length >= 7 ? Math.floorMod(Integer.parseInt(args[6]), 4) : 0;
                World world = world(sender, args[2]);
                if (world == null) {
                    return;
                }
                int x = Integer.parseInt(args[3]);
                int y = Integer.parseInt(args[4]);
                int z = Integer.parseInt(args[5]);
                placement = Placement.anchored(world.getName(), x, y - bp.ground(), z, bp.width() / 2, bp.depth() / 2, steps);
            } catch (NumberFormatException e) {
                sender.sendMessage("§cWspółrzędne i obrót muszą być liczbami.");
                return;
            }
        } else if (sender instanceof Player player) {
            Location l = player.getLocation();
            int steps = Rotation.stepsFromYaw(l.getYaw());
            placement = Placement.anchored(l.getWorld().getName(), l.getBlockX(), l.getBlockY() - 1 - bp.ground(), l.getBlockZ(),
                    bp.width() / 2, -FRONT_DISTANCE, steps);
        } else {
            sender.sendMessage("§cZ konsoli podaj: wklej <nazwa> <świat> <x> <y> <z> [obrót]");
            return;
        }
        plugin.paster().paste(bp, placement, sender, owner(sender), false, null);
    }

    private void generate(CommandSender sender, String label, String[] args) {
        Blueprint bp = structure(sender, label, args, "generuj <nazwa> [świat x z [obrót]]");
        if (bp == null) {
            return;
        }
        World world;
        int x;
        int z;
        int steps;
        if (args.length >= 5) {
            world = world(sender, args[2]);
            if (world == null) {
                return;
            }
            try {
                x = Integer.parseInt(args[3]);
                z = Integer.parseInt(args[4]);
                steps = args.length >= 6 ? Math.floorMod(Integer.parseInt(args[5]), 4) : 0;
            } catch (NumberFormatException e) {
                sender.sendMessage("§cWspółrzędne i obrót muszą być liczbami.");
                return;
            }
        } else if (sender instanceof Player player) {
            Location l = player.getLocation();
            world = l.getWorld();
            x = l.getBlockX();
            z = l.getBlockZ();
            steps = Rotation.stepsFromYaw(l.getYaw());
        } else {
            sender.sendMessage("§cZ konsoli podaj: generuj <nazwa> <świat> <x> <z> [obrót]");
            return;
        }
        sender.sendMessage("§7Sprawdzam teren...");
        plugin.autoGenerator().tryPlace(world, bp, x, z, steps, false, sender, owner(sender), ok -> {
            if (!ok) {
                sender.sendMessage("§cNie udało się postawić struktury.");
            }
        });
    }

    private void undo(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cTę komendę może wykonać tylko gracz.");
            return;
        }
        if (plugin.paster().isBusy()) {
            sender.sendMessage("§cTrwa już stawianie albo cofanie, poczekaj chwilę.");
            return;
        }
        if (!plugin.paster().undo(player.getUniqueId(), sender)) {
            sender.sendMessage("§cNie masz nic do cofnięcia.");
        }
    }

    private void refresh(CommandSender sender) {
        StructureInstance instance = nearestTo(sender);
        if (instance == null) {
            return;
        }
        int placed = plugin.crates().refresh(instance, true);
        plugin.store().save();
        if (placed < 0) {
            sender.sendMessage("§cStruktura §e" + instance.structureId() + "§c nie jest wczytana.");
        } else {
            sender.sendMessage("§aWylosowano skrzynie w §e" + instance.structureId() + "§a: " + placed + " z "
                    + plugin.crates().crateSlots(plugin.library().get(instance.structureId())) + " miejsc.");
        }
    }

    /** {@code meble [wszystkie]}: modele mebli od nowa w najbliższej (albo każdej wczytanej) strukturze. */
    private void restoreProps(CommandSender sender, String[] args) {
        if (plugin.paster().isBusy()) {
            sender.sendMessage("§cTrwa już stawianie albo cofanie, poczekaj chwilę.");
            return;
        }
        boolean all = args.length >= 2 && args[1].equalsIgnoreCase("wszystkie");
        List<StructureInstance> targets = new ArrayList<>();
        if (all) {
            targets.addAll(plugin.store().all());
        } else {
            StructureInstance instance = nearestTo(sender);
            if (instance == null) {
                return;
            }
            targets.add(instance);
        }
        int structures = 0;
        int models = 0;
        int skipped = 0;
        for (StructureInstance instance : targets) {
            Blueprint bp = plugin.library().get(instance.structureId());
            if (bp == null) {
                continue;
            }
            int placed = plugin.paster().restoreProps(instance, bp);
            if (placed < 0) {
                skipped++;
                if (!all) {
                    sender.sendMessage("§cStruktura §e" + instance.structureId()
                            + "§c nie jest wczytana. Podejdź bliżej i spróbuj jeszcze raz.");
                    return;
                }
                continue;
            }
            structures++;
            models += placed;
        }
        int containers = plugin.containers().respawnMissing();
        sender.sendMessage("§aModele mebli od nowa: §f" + models + "§a w " + structures + " strukturach"
                + (skipped > 0 ? "§7 (niewczytane pominięte: " + skipped + ")" : "")
                + "§a. Pojemniki postawione od nowa: §f" + containers + "§a.");
    }

    private void nearest(CommandSender sender) {
        StructureInstance instance = nearestTo(sender);
        if (instance == null) {
            return;
        }
        Location l = ((Player) sender).getLocation();
        int distance = (int) Math.sqrt(instance.distanceSquared(l.getX(), l.getZ()));
        Blueprint shown = plugin.library().get(instance.structureId());
        int groundY = instance.placement().originY() + (shown == null ? 0 : shown.ground());
        sender.sendMessage("§aNajbliższa: §e" + instance.structureId() + " §7(id " + instance.id() + ")§a na §f" + instance.centerX() + " "
                + groundY + " " + instance.centerZ() + "§a (" + distance + " bloków"
                + (instance.automatic() ? ", wygenerowana automatycznie" : "") + ", "
                + plugin.crates().tierOf(instance).label() + "§a)");
    }

    private void forget(CommandSender sender, String[] args) {
        StructureInstance instance;
        if (args.length >= 2) {
            instance = plugin.store().get(args[1]);
            if (instance == null) {
                sender.sendMessage("§cNie ma struktury o id §e" + args[1] + "§c.");
                return;
            }
        } else {
            instance = nearestTo(sender);
            if (instance == null) {
                return;
            }
            Location l = ((Player) sender).getLocation();
            if (instance.edgeDistanceSquared(l.getX(), l.getZ()) > FORGET_DISTANCE * FORGET_DISTANCE) {
                sender.sendMessage("§cNajbliższa struktura (§e" + instance.structureId() + "§c, id " + instance.id()
                        + ") jest dalej niż " + FORGET_DISTANCE + " bloków. Podejdź bliżej albo podaj id: §e/struktury usun <id>");
                return;
            }
        }
        plugin.crates().clear(instance);
        plugin.protection().onRemoved(instance);
        plugin.store().remove(instance.id());
        sender.sendMessage("§aZapomniano §e" + instance.structureId() + "§a (id " + instance.id()
                + "). Bloki zostały, ale nie są już chronione, a skrzynie się nie odnawiają.");
    }

    private void life(CommandSender sender) {
        var veins = plugin.veins();
        var animals = plugin.animals();
        var ambient = plugin.ambient().settings();
        sender.sendMessage("§eKopalnia: " + (veins.enabled() ? "§awłączona" : "§cwyłączona") + "§e, żył rudy: §f"
                + veins.veinCount() + "§e, czeka na odrośnięcie: §f" + veins.pendingCount()
                + (veins.enabled() ? "§e (co " + veins.settings().regenMillis() / 60_000L + " min)" : ""));
        sender.sendMessage("§eZwierzęta: §f" + animals.activeCount() + " §ena miejscu, punktów w postawionych strukturach: §f"
                + animals.spotCount() + "§e. Pojawiają się, gdy gracz podejdzie do struktury.");
        sender.sendMessage("§eOdgłosy: " + (ambient.enabled() ? "§awłączone" : "§cwyłączone") + "§e, co "
                + ambient.intervalSeconds() + " s, szansa " + ambient.chancePercent() + "%, własne dla: §f"
                + String.join(", ", plugin.ambient().configuredStructures()));
        sender.sendMessage("§eLoot: " + (plugin.crates().emptyLoot()
                ? "§cpusty §7(loot.puste: true – skrzynie, zrzuty i NPC nic nie dają)"
                : "§alosowany z pul i klas"));
        plugin.getLogger().info("Kopalnia: żył rudy " + veins.veinCount() + ", czeka na odrośnięcie " + veins.pendingCount()
                + "; zwierzęta " + animals.activeCount() + "/" + animals.spotCount()
                + "; loot " + (plugin.crates().emptyLoot() ? "pusty" : "losowany"));
    }

    private static final int FORGET_DISTANCE = 64;

    /**
     * {@code recykler [usun]}: dopisuje recykler (stanowisko AxonItems) do pliku struktury w bloku, na który patrzy
     * admin, i stawia go od razu we wszystkich kopiach tej struktury. Front recyklera patrzy na admina.
     */
    private void recycler(CommandSender sender, String label, String[] args) {
        StructureInstance instance = nearestTo(sender);
        if (instance == null) {
            return;
        }
        Player player = (Player) sender;
        org.bukkit.block.Block target = player.getTargetBlockExact(6);
        if (target == null) {
            sender.sendMessage("§cPopatrz na blok (do 6 kratek), w którym ma stać recykler.");
            return;
        }
        Blueprint bp = plugin.library().get(instance.structureId());
        if (bp == null) {
            sender.sendMessage("§cNie ma pliku struktury §e" + instance.structureId() + "§c.");
            return;
        }
        Placement placement = instance.placement();
        int back = (4 - placement.steps()) % 4;
        int[] local = Rotation.rotate(target.getX() - placement.originX(), target.getZ() - placement.originZ(), back);
        int ly = target.getY() - placement.originY();
        if (local[0] < 0 || local[1] < 0 || ly < 0 || local[0] >= bp.width() || ly >= bp.height() || local[1] >= bp.depth()) {
            sender.sendMessage("§cTen blok nie należy do struktury §e" + bp.id() + "§c.");
            return;
        }
        boolean remove = args.length >= 2 && args[1].equalsIgnoreCase("usun");
        if (remove) {
            if (!bp.removeStation(local[0], ly, local[1])) {
                sender.sendMessage("§cW tym bloku nie ma stanowiska z pliku struktury.");
                return;
            }
            if (plugin.library().save(bp)) {
                sender.sendMessage("§aRecykler usunięty z pliku §e" + bp.id() + "§a. Stojące już recyklery rozbierz ręcznie.");
            }
            return;
        }
        String worldFacing = player.getFacing().getOppositeFace().name().toLowerCase(Locale.ROOT);
        bp.station(local[0], ly, local[1], Rotation.rotateFacing(worldFacing, back), "recykler");
        if (!plugin.library().save(bp)) {
            sender.sendMessage("§cNie udało się zapisać pliku struktury (szczegóły w konsoli).");
            return;
        }
        int placed = 0;
        int copies = 0;
        for (StructureInstance other : plugin.store().all()) {
            if (!other.structureId().equalsIgnoreCase(bp.id())) continue;
            copies++;
            Placement op = other.placement();
            int[] w = op.toWorld(local[0], ly, local[1]);
            if (pl.axon.structure.loot.AxonItemsBridge.registerStation(op.world(), w[0], w[1], w[2], "recykler",
                    op.rotateFacing(Rotation.rotateFacing(worldFacing, back)))) {
                placed++;
            }
        }
        sender.sendMessage("§aRecykler dopisany do struktury §e" + bp.id() + "§a. Stoi teraz w §f" + placed + "/" + copies
                + "§a kopiach, a nowe kopie dostaną go same.");
    }

    private StructureInstance nearestTo(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cTę komendę może wykonać tylko gracz.");
            return null;
        }
        Location l = player.getLocation();
        StructureInstance instance = plugin.store().nearest(l.getWorld().getName(), l.getX(), l.getZ());
        if (instance == null) {
            sender.sendMessage("§cW tym świecie nie ma jeszcze żadnej struktury.");
        }
        return instance;
    }

    /** {@code pojemnik <klasa> [świat x y z [yaw]]}: pojemnik-model o stałej klasie, do sprawdzenia modelu i lootu. */
    private void placeContainer(CommandSender sender, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUżycie: /" + label + " pojemnik <klasa> [świat x y z [yaw]]");
            return;
        }
        CrateClass crate = plugin.crates().loot().crateClass(args[1]);
        if (crate == null || crate.kind() != CrateClass.Kind.MODEL) {
            sender.sendMessage("§cNie ma klasy-modelu §e" + args[1] + "§c (blok: model). Zobacz §e/" + label + " klasy§c.");
            return;
        }
        Location at;
        float yaw;
        if (args.length >= 6) {
            World world = world(sender, args[2]);
            if (world == null) {
                return;
            }
            try {
                at = new Location(world, Integer.parseInt(args[3]), Integer.parseInt(args[4]), Integer.parseInt(args[5]));
                yaw = args.length >= 7 ? Float.parseFloat(args[6]) : 0f;
            } catch (NumberFormatException e) {
                sender.sendMessage("§cZłe współrzędne.");
                return;
            }
        } else if (sender instanceof Player player) {
            Location eye = player.getLocation();
            org.bukkit.util.Vector dir = eye.getDirection().setY(0);
            if (dir.lengthSquared() < 1e-6) {
                dir = new org.bukkit.util.Vector(0, 0, 1);
            }
            dir.normalize().multiply(2);
            at = eye.clone().add(dir);
            // przodem do gracza, zaokrąglone do 90°
            yaw = Math.round((eye.getYaw() + 180f) / 90f) * 90f;
        } else {
            sender.sendMessage("§cZ konsoli: /" + label + " pojemnik <klasa> <świat> <x> <y> <z> [yaw]");
            return;
        }
        plugin.containers().placeCommand(crate, at, yaw);
        sender.sendMessage("§aPostawiono §e" + crate.id() + "§a na §f" + at.getBlockX() + " " + at.getBlockY() + " "
                + at.getBlockZ() + "§a. Znika po restarcie.");
    }

    private void tiers(CommandSender sender) {
        TierConfig tiers = plugin.crates().loot().tiers();
        if (!tiers.enabled()) {
            sender.sendMessage("§eTiery są wyłączone (§ftiery.wlaczone: false§e) – loot wszędzie jak w klasach.");
            return;
        }
        sender.sendMessage("§6Tiery struktur §7(bez wpisu: " + tiers.level(tiers.defaultLevel()).label()
                + "§7, przy drogach: " + tiers.roadside().label() + "§7):");
        for (TierConfig.Tier tier : tiers.levels().values()) {
            StringBuilder upgrades = new StringBuilder();
            tier.upgrades().forEach((from, to) -> to.forEach((target, chance) -> upgrades.append(from).append(" → ")
                    .append(target).append(' ').append(String.format(Locale.ROOT, "%.0f", chance)).append("%, ")));
            List<String> structures = new ArrayList<>();
            for (Blueprint bp : plugin.library().all()) {
                if (tiers.levelOf(bp.id()) == tier.level()) {
                    structures.add(bp.id());
                }
            }
            sender.sendMessage(tier.label() + " §7(" + tier.level() + "): ilość ×§f"
                    + String.format(Locale.ROOT, "%.2f", tier.amount()) + "§7, dodatków §f" + tier.extras().size()
                    + "§7, struktury: §f" + (structures.isEmpty() ? "–" : String.join(", ", structures)));
            if (tier.hqmPerStructure()) {
                sender.sendMessage("  §7HQM na Rzut struktury: §f" + tier.hqm().entrySet().stream()
                        .map(e -> String.format(Locale.ROOT, "%.0f%% na %d", e.getValue(), e.getKey()))
                        .collect(java.util.stream.Collectors.joining(", ")));
            }
            if (!upgrades.isEmpty()) {
                sender.sendMessage("  §7ulepszenia: §f" + upgrades.substring(0, upgrades.length() - 2));
            }
        }
        List<String> none = new ArrayList<>();
        for (Blueprint bp : plugin.library().all()) {
            if (tiers.levelOf(bp.id()) == 0) {
                none.add(bp.id());
            }
        }
        if (!none.isEmpty()) {
            sender.sendMessage("§7Bez tieru (loot jak w klasach): §f" + String.join(", ", none));
        }
    }

    private void classes(CommandSender sender) {
        if (plugin.crates().emptyLoot()) {
            sender.sendMessage("§cloot.puste: true §7– skrzynie stoją puste, zrzuty i NPC nic nie dają. Tabele niżej czekają na później.");
        }
        sender.sendMessage("§6Klasy skrzyń:");
        for (CrateClass crate : plugin.crates().loot().classes().values()) {
            sender.sendMessage("§e" + crate.id() + " §f– " + crate.displayName() + " §7(" + crate.kind().name()
                    .toLowerCase(Locale.ROOT) + ", " + crate.loot().size() + " pozycji lootu)");
        }
        sender.sendMessage("§6Pule:");
        for (CratePool pool : plugin.crates().loot().pools().values()) {
            StringBuilder line = new StringBuilder("§e" + pool.id() + "§7: ");
            int total = pool.weights().values().stream().mapToInt(Integer::intValue).sum();
            for (Map.Entry<String, Integer> e : pool.weights().entrySet()) {
                line.append(e.getKey()).append(' ')
                        .append(total == 0 ? 0 : Math.round(e.getValue() * 100.0 / total)).append("%, ");
            }
            sender.sendMessage(line.substring(0, line.length() - 2));
        }
    }

    /**
     * Wrak pojazdu PRL: {@code /struktury wrak [model|wyczysc]}.
     *
     * <p>Bez argumentu losuje model z wag z configu i stawia go przed graczem (3 kratki do przodu,
     * obrót zgodny z kierunkiem patrzenia). Z argumentem stawia konkretny model. {@code wyczysc}
     * usuwa wszystkie wraki w świecie gracza.
     */
    private void wreck(CommandSender sender, String label, String[] args) {
        if (args.length >= 2 && args[1].equalsIgnoreCase("wyczysc")) {
            World world = sender instanceof Player player ? player.getWorld() : null;
            if (world == null) {
                sender.sendMessage("§cZ konsoli podaj świat: /" + label + " wrak wyczysc <świat>");
                return;
            }
            int removed = plugin.vehicles().clear(world);
            sender.sendMessage("§aUsunięto §e" + removed + "§a wraków w świecie §f" + world.getName() + "§a.");
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cTę komendę może wywołać tylko gracz.");
            return;
        }
        VehicleModel model;
        if (args.length >= 2) {
            model = VehicleModel.byId(args[1]);
            if (model == null) {
                sender.sendMessage("§cNie ma wraku §e" + args[1] + "§c. Dostępne: §f"
                        + String.join(", ", VehicleModel.ids()));
                return;
            }
        } else {
            model = plugin.vehicles().config().roll(new java.util.Random());
            if (model == null) {
                sender.sendMessage("§cWylosowano „brak wraku”. Podaj model: §f"
                        + String.join(", ", VehicleModel.ids()));
                return;
            }
        }
        World world = player.getWorld();
        int steps = Math.floorMod(Math.round(player.getLocation().getYaw() / 90f), 4);
        // 3 kratki przed graczem, w kierunku patrzenia.
        double rad = Math.toRadians(player.getLocation().getYaw());
        int x = player.getLocation().getBlockX() - (int) Math.round(Math.sin(rad) * 3);
        int z = player.getLocation().getBlockZ() + (int) Math.round(Math.cos(rad) * 3);
        int groundY = pl.axon.structure.vehicle.VehicleService.groundY(world, x, z, model, steps);
        if (groundY == Integer.MIN_VALUE) {
            sender.sendMessage("§cPod wrakiem nie ma gruntu (woda albo niewczytany teren).");
            return;
        }
        if (plugin.vehicles().place(world, x, groundY, z, steps, model)) {
            sender.sendMessage("§aPostawiono §f" + model.displayName() + "§a na §f" + x + " " + groundY + " " + z
                    + "§a (obrót " + (steps * 90) + "°).");
        } else {
            sender.sendMessage("§cNie udało się postawić wraku – chunk niewczytany albo miejsce zajęte.");
        }
    }

    private static World world(CommandSender sender, String name) {
        World world = Bukkit.getWorld(name);
        if (world == null) {
            sender.sendMessage("§cNie ma świata §e" + name + "§c.");
        }
        return world;
    }

    private static java.util.UUID owner(CommandSender sender) {
        return sender instanceof Player player ? player.getUniqueId() : null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(SUBCOMMANDS);
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("wklej") || args[0].equalsIgnoreCase("generuj"))) {
            for (Blueprint bp : plugin.library().all()) {
                options.add(bp.id());
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("pojemnik")) {
            for (CrateClass crate : plugin.crates().loot().classes().values()) {
                if (crate.kind() == CrateClass.Kind.MODEL) {
                    options.add(crate.id());
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("zrzut")) {
            options.add("teraz");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("usun")) {
            for (StructureInstance instance : plugin.store().all()) {
                options.add(instance.id());
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("wrak")) {
            options.addAll(VehicleModel.ids());
            options.add("wyczysc");
        } else if (args.length == 3 && (args[0].equalsIgnoreCase("wklej") || args[0].equalsIgnoreCase("generuj"))) {
            for (World world : Bukkit.getWorlds()) {
                options.add(world.getName());
            }
        }
        String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(option -> !option.toLowerCase(Locale.ROOT).startsWith(prefix));
        return options;
    }
}
