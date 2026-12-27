package pl.axon.structure.loot;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/** Klasy skrzyń, pule i tiery wczytane z sekcji {@code klasy}, {@code pule} i {@code tiery} w config.yml. */
public final class LootConfig {

    private final Map<String, CrateClass> classes = new LinkedHashMap<>();
    private final Map<String, CratePool> pools = new LinkedHashMap<>();
    private TierConfig tiers = TierConfig.DISABLED;
    private double boost = 1;
    private double structureBoost = 1;
    private double occupancy = 1;

    /** Sekcja z pojemnikami-modelami; jej klasy i pule zastępują te o tym samym id z {@code klasy} i {@code pule}. */
    public static final String CONTAINERS = "pojemniki";

    /** HP beczki, gdy klasa nie ma własnego {@code hp} ani w configu serwera, ani w domyślnym configu z jara. */
    private double defaultHp = 30;

    public static LootConfig load(ConfigurationSection root, Logger logger) {
        LootConfig config = new LootConfig();
        // bez wartości domyślnej w wywołaniu: brak wpisu na serwerze bierze wartość z configu w jarze
        double hp = root.getDouble(CONTAINERS + ".niszczenie.hp-domyslne");
        config.defaultHp = hp > 0 ? hp : 30;
        double boost = root.getDouble("loot.mnoznik");
        config.boost = boost > 0 ? boost : 1;
        double structureBoost = root.getDouble("loot.mnoznik-struktur");
        config.structureBoost = structureBoost > 0 ? structureBoost : 1;
        double occupancy = root.getDouble("loot.zapelnienie");
        config.occupancy = occupancy > 0 && occupancy < 1 ? occupancy : 1;
        config.loadClasses(root.getConfigurationSection("klasy"), logger);
        config.loadClasses(root.getConfigurationSection(CONTAINERS + ".klasy"), logger);
        config.loadPools(root.getConfigurationSection("pule"), logger);
        config.loadPools(root.getConfigurationSection(CONTAINERS + ".pule"), logger);
        // bez sekcji na serwerze (config sprzed tierów) Bukkit odda sekcję z configu w jarze
        config.tiers = TierConfig.load(root.getConfigurationSection("tiery"), config.classes, logger);
        return config;
    }

    /** Mnożnik łupu: każdy pojemnik {@code loot.mnoznik}, w strukturze jeszcze {@code loot.mnoznik-struktur}. */
    public double boost(boolean structure) {
        return structure ? boost * structureBoost : boost;
    }

    /** Jaka część miejsc z „brak” w puli, które wylosowały skrzynię, naprawdę ją dostaje ({@code loot.zapelnienie}). */
    public double occupancy() {
        return occupancy;
    }

    /**
     * Obrażenia przedmiotów przy rozbijaniu beczek z {@code pojemniki.niszczenie}. Czego nie ma w configu serwera,
     * bierze się z domyślnego configu w jarze (sekcja {@code pojemniki} istnieje na serwerze sprzed tej zmiany, więc
     * nie dopisuje się sama).
     */
    public static BarrelMath.Damage damage(ConfigurationSection root) {
        String base = CONTAINERS + ".niszczenie.";
        BarrelMath.Damage def = BarrelMath.Damage.DEFAULT;
        return new BarrelMath.Damage(
                number(root, base + "reka", def.hand()),
                number(root, base + "inne", def.other()),
                numbers(root, base + "rodzaje", def.types()),
                numbers(root, base + "materialy", def.tiers()),
                numbers(root, base + "przedmioty", def.items()),
                number(root, base + "zaczarowanie-za-poziom", def.enchant()));
    }

    private static double number(ConfigurationSection root, String path, double fallback) {
        return root.contains(path) ? Math.max(0, root.getDouble(path)) : fallback;
    }

    private static Map<String, Double> numbers(ConfigurationSection root, String path, Map<String, Double> fallback) {
        ConfigurationSection section = root.isSet(path) ? root.getConfigurationSection(path) : null;
        if (section == null && root.getRoot() != null && root.getRoot().getDefaults() != null) {
            section = root.getRoot().getDefaults().getConfigurationSection(
                    root.getCurrentPath().isEmpty() ? path : root.getCurrentPath() + "." + path);
        }
        if (section == null) {
            return fallback;
        }
        Map<String, Double> map = new HashMap<>();
        for (String key : section.getKeys(false)) {
            map.put(key.toLowerCase(Locale.ROOT), Math.max(0, section.getDouble(key)));
        }
        return map;
    }

    private void loadClasses(ConfigurationSection classesSection, Logger logger) {
        if (classesSection == null) {
            return;
        }
        for (String id : classesSection.getKeys(false)) {
            ConfigurationSection section = classesSection.getConfigurationSection(id);
            if (section == null) {
                continue;
            }
            try {
                classes.put(id.toLowerCase(Locale.ROOT), parseClass(id, section, defaultHp, logger));
            } catch (IllegalArgumentException e) {
                logger.severe("Klasa skrzyni '" + id + "': " + e.getMessage());
            }
        }
    }

    private void loadPools(ConfigurationSection poolsSection, Logger logger) {
        if (poolsSection == null) {
            return;
        }
        for (String id : poolsSection.getKeys(false)) {
            ConfigurationSection section = poolsSection.getConfigurationSection(id);
            if (section == null) {
                continue;
            }
            LinkedHashMap<String, Integer> weights = new LinkedHashMap<>();
            for (String key : section.getKeys(false)) {
                String classId = key.toLowerCase(Locale.ROOT);
                if (!classId.equals(CratePool.NONE) && !classes.containsKey(classId)) {
                    logger.warning("Pula '" + id + "' odwołuje się do nieznanej klasy '" + key + "'");
                    continue;
                }
                weights.put(classId, section.getInt(key));
            }
            pools.put(id.toLowerCase(Locale.ROOT), new CratePool(id, weights));
        }
    }

    private static CrateClass parseClass(String id, ConfigurationSection section, double defaultHp, Logger logger) {
        CrateClass.Kind kind = CrateClass.Kind.parse(section.getString("blok", "skrzynia"));
        String name = color(section.getString("nazwa", id));
        String decoration = section.getString("dekoracja", "");
        String model = section.getString("model", "");
        int minItems = section.getInt("min-przedmiotow", 1);
        List<CrateClass.LootEntry> loot = parseEntries("Klasa '" + id + "'", section.getMapList("loot"), logger);
        CrateClass.ContainerSpec container = null;
        if (kind == CrateClass.Kind.MODEL) {
            if (model == null || model.isBlank()) {
                throw new IllegalArgumentException("blok: model wymaga pola model (np. axon:beczka)");
            }
            long respawn = section.contains("odnowienie-minut")
                    ? Math.max(1, section.getLong("odnowienie-minut")) * 60_000L : -1;
            container = new CrateClass.ContainerSpec(section.getString("model-rozbity", ""),
                    // contains/getDouble bez domyślnej: klasa z configu serwera dostaje hp z jara, jeśli go nie ma
                    BarrelMath.hp(section.contains("hp") ? section.getDouble("hp") : defaultHp),
                    respawn,
                    color(section.getString("ogloszenie", "")),
                    Math.max(1, Math.min(3, section.getInt("dlugosc", 1))),
                    (float) Math.max(0.2, section.getDouble("szerokosc", 0.9)),
                    (float) Math.max(0.2, section.getDouble("wysokosc", 1.0)),
                    Math.max(0, section.getInt("blokada-minut", 0)));
        }
        return new CrateClass(id, name, kind, decoration == null ? "" : decoration,
                model == null ? "" : model, minItems, loot, container);
    }

    /**
     * Pozycje lootu w formacie klas ({@code przedmiot}, {@code ilosc}, {@code szansa}, {@code od-dnia}, {@code nazwa},
     * {@code opis}, {@code tabela:<id>}). Używane też przez dodatki tierów.
     *
     * @param owner skąd wpisy (do ostrzeżeń w logu)
     */
    static List<CrateClass.LootEntry> parseEntries(String owner, List<Map<?, ?>> entries, Logger logger) {
        List<CrateClass.LootEntry> loot = new ArrayList<>();
        for (Map<?, ?> raw : entries) {
            Map<String, Object> entry = new HashMap<>();
            raw.forEach((k, v) -> entry.put(String.valueOf(k), v));
            Object itemName = entry.get("przedmiot");
            String itemId = itemName == null ? "" : String.valueOf(itemName).trim();
            String axonId = null;
            Material material = null;
            if (itemId.toLowerCase(Locale.ROOT).startsWith(AxonItemsBridge.TABLE_PREFIX)) {
                String table = itemId.substring(AxonItemsBridge.TABLE_PREFIX.length()).toLowerCase(Locale.ROOT);
                if (table.isBlank()) {
                    logger.warning(owner + ": pusta nazwa tabeli w '" + itemName + "', pomijam");
                    continue;
                }
                double chance = Double.parseDouble(String.valueOf(entry.getOrDefault("szansa", 100)));
                loot.add(CrateClass.LootEntry.table(table, chance));
                continue;
            }
            if (itemId.toLowerCase(Locale.ROOT).startsWith(AxonItemsBridge.PREFIX)) {
                // sprawdzane dopiero przy losowaniu: AxonItems włącza się po nas (load: STARTUP)
                axonId = itemId.substring(AxonItemsBridge.PREFIX.length()).toLowerCase(Locale.ROOT);
            } else {
                material = Material.matchMaterial(itemId);
            }
            if (material == null && (axonId == null || axonId.isBlank())) {
                logger.warning(owner + ": nieznany przedmiot '" + itemName + "', pomijam");
                continue;
            }
            int[] amount = parseRange(String.valueOf(entry.getOrDefault("ilosc", "1")));
            double chance = Double.parseDouble(String.valueOf(entry.getOrDefault("szansa", 100)));
            String display = entry.containsKey("nazwa") ? color(String.valueOf(entry.get("nazwa"))) : null;
            List<String> lore = new ArrayList<>();
            if (entry.get("opis") instanceof List<?> lines) {
                for (Object line : lines) {
                    lore.add(color(String.valueOf(line)));
                }
            }
            int fromDay = Math.max(0, Integer.parseInt(String.valueOf(entry.getOrDefault("od-dnia", 0)).trim()));
            loot.add(new CrateClass.LootEntry(material, axonId, amount[0], amount[1], chance, display, lore, null,
                    fromDay));
        }
        return loot;
    }

    private static int[] parseRange(String value) {
        String v = value.trim();
        int dash = v.indexOf('-', 1);
        if (dash < 0) {
            int n = Integer.parseInt(v);
            return new int[]{n, n};
        }
        int a = Integer.parseInt(v.substring(0, dash).trim());
        int b = Integer.parseInt(v.substring(dash + 1).trim());
        return new int[]{Math.min(a, b), Math.max(a, b)};
    }

    @SuppressWarnings("deprecation")
    public static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    public CrateClass crateClass(String id) {
        return classes.get(id.toLowerCase(Locale.ROOT));
    }

    public CratePool pool(String id) {
        return pools.get(id.toLowerCase(Locale.ROOT));
    }

    public Map<String, CrateClass> classes() {
        return classes;
    }

    /** Tiery struktur z sekcji {@code tiery}. */
    public TierConfig tiers() {
        return tiers;
    }

    public Map<String, CratePool> pools() {
        return pools;
    }
}
