package pl.axon.structure.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Jednorazowe poprawki balansu w config.yml na serwerze. Plik serwera ma własne ustawienia admina, więc nowy
 * domyślny config ich nie zmienia; każda wersja zmienia tylko swoje miejsca, raz.
 *
 * <p>Wersja 1 (balans lootu, grudzień 2026):</p>
 * <ul>
 *   <li>skrzynka medyczna bierze tabelę {@code skrzynia_medyczna} z AxonItems (bandaże, apteczki) zamiast papieru,</li>
 *   <li>skrzynia broni: bez tarczy (wycięta z gry), w zamian zestaw naprawczy i amunicja z tabeli
 *       {@code amunicja_broni},</li>
 *   <li>HQM z dodatków tieru III od dnia 5 (jak w lootcie AxonItems), a nie od 7,</li>
 *   <li>paser nie sprzedaje rzeczy wyciętych z gry (TNT, totem, diamentowy pancerz...), tylko towar AxonCore.</li>
 * </ul>
 *
 * <p>Wersja 2 (wipe na 30 dni): bez progów dni. Każde {@code od-dnia} w configu znika (loot, dodatki tierów,
 * zlecenia), a szansa takiego wpisu spada (dawny próg 3 → 60%, 5–7 → 50%, 10+ → 40% szansy).
 * Do tego mniej stali w skrzyniach drewnianych, lepszych i rzadkich.</p>
 */
public final class BalanceMigration {

    public static final String KEY = "balans-wersja";
    public static final int CURRENT = 2;

    /** Wersja 2 (wipe na 30 dni): szansa wpisu bez progu dnia, zależnie od dawnego progu. */
    static int scaledChance(int chance, int day) {
        double factor = day >= 10 ? 0.4 : day >= 5 ? 0.5 : 0.6;
        return Math.max(1, (int) Math.round(chance * factor));
    }

    /** Wersja 2: stal w skrzyniach (klasa → ilość, szansa). */
    static final Map<String, Object[]> STEEL_V2 = Map.of(
            "brazowa", new Object[]{"1-2", 20},
            "lepsza-skrzynia", new Object[]{"1-3", 30},
            "rzadka-skrzynia", new Object[]{"2-4", 50});

    /** Towar pasera, który znika w wersji 1: poza ekonomią serwera. */
    static final Set<String> REMOVED_MARKET_V1 = Set.of("tnt", "totem_of_undying", "diamond_chestplate",
            "diamond_helmet", "enchanted_golden_apple", "netherite_scrap", "experience_bottle");

    private BalanceMigration() {
    }

    /** @return {@code true}, gdy coś zmieniono i plik trzeba zapisać */
    public static boolean apply(ConfigurationSection config) {
        int have = config.getInt(KEY, 0);
        if (have >= CURRENT) return false;
        if (have < 1) v1(config);
        if (have < 2) v2(config);
        config.set(KEY, CURRENT);
        return true;
    }

    private static void v1(ConfigurationSection config) {
        String medical = "pojemniki.klasy.skrzynka-medyczna.loot";
        if (config.isList(medical)) {
            config.set(medical, List.of(entry("tabela:skrzynia_medyczna", null, 100)));
        }

        String weapons = "pojemniki.klasy.skrzynia-broni.loot";
        if (config.isList(weapons)) {
            List<Map<?, ?>> rows = new ArrayList<>(config.getMapList(weapons));
            rows.removeIf(row -> "shield".equalsIgnoreCase(item(row)));
            if (rows.stream().noneMatch(row -> "axon:repair_kit".equalsIgnoreCase(item(row)))) {
                rows.add(entry("axon:repair_kit", "1", 15));
            }
            if (rows.stream().noneMatch(row -> "tabela:amunicja_broni".equalsIgnoreCase(item(row)))) {
                rows.add(entry("tabela:amunicja_broni", null, 40));
            }
            config.set(weapons, rows);
        }

        String extras = "tiery.poziomy.3.dodatki";
        if (config.isList(extras)) {
            List<Map<?, ?>> rows = new ArrayList<>();
            for (Map<?, ?> row : config.getMapList(extras)) {
                if ("axon:hqm".equalsIgnoreCase(item(row)) && "7".equals(String.valueOf(row.get("od-dnia")))) {
                    Map<String, Object> copy = copy(row);
                    copy.put("od-dnia", 5);
                    rows.add(copy);
                } else {
                    rows.add(row);
                }
            }
            config.set(extras, rows);
        }

        String market = "czarny-rynek.lista";
        if (config.isList(market)) {
            List<Map<?, ?>> rows = new ArrayList<>(config.getMapList(market));
            boolean removed = rows.removeIf(row -> REMOVED_MARKET_V1.contains(item(row).toLowerCase()
                    .replace("minecraft:", "")));
            if (removed) {
                rows.add(offer("axon:hqm", 2, 3000, 3));
                rows.add(offer("axon:body_smg", 1, 2500, 2));
                rows.add(offer("axon:military_medkit", 1, 1500, 3));
                rows.add(offer("axon:silencer", 1, 4000, 1));
                rows.add(offer("axon:scope", 1, 4000, 1));
            }
            config.set(market, rows);
        }
    }

    private static void v2(ConfigurationSection config) {
        remapDays(config);
        for (Map.Entry<String, Object[]> e : STEEL_V2.entrySet()) {
            String path = "pojemniki.klasy." + e.getKey() + ".loot";
            if (!config.isList(path)) continue;
            List<Map<?, ?>> rows = new ArrayList<>();
            for (Map<?, ?> row : config.getMapList(path)) {
                if ("axon:steel".equalsIgnoreCase(item(row))) {
                    Map<String, Object> copy = copy(row);
                    copy.put("ilosc", e.getValue()[0]);
                    copy.put("szansa", e.getValue()[1]);
                    rows.add(copy);
                } else {
                    rows.add(row);
                }
            }
            config.set(path, rows);
        }
    }

    /** Zdejmuje {@code od-dnia} ze wszystkich list wpisów w całym configu i obniża ich szansę. */
    static void remapDays(ConfigurationSection section) {
        for (String key : section.getKeys(false)) {
            if (section.isConfigurationSection(key)) {
                remapDays(section.getConfigurationSection(key));
                continue;
            }
            if (!section.isList(key)) continue;
            List<?> raw = section.getList(key);
            if (raw == null || raw.isEmpty() || !(raw.get(0) instanceof Map)) continue;
            boolean changed = false;
            List<Map<?, ?>> rows = new ArrayList<>();
            for (Map<?, ?> row : section.getMapList(key)) {
                Object day = row.get("od-dnia");
                if (day != null) {
                    Map<String, Object> copy = copy(row);
                    copy.remove("od-dnia");
                    try {
                        int d = Integer.parseInt(String.valueOf(day).trim());
                        Object chance = copy.get("szansa");
                        if (d > 0 && chance != null) {
                            copy.put("szansa", scaledChance(Integer.parseInt(String.valueOf(chance).trim()), d));
                        }
                    } catch (NumberFormatException ignored) {
                        // zostawiamy szansę bez zmian
                    }
                    rows.add(copy);
                    changed = true;
                    continue;
                }
                rows.add(row);
            }
            if (changed) section.set(key, rows);
        }
    }

    private static String item(Map<?, ?> row) {
        Object value = row.get("przedmiot");
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static Map<String, Object> copy(Map<?, ?> row) {
        Map<String, Object> copy = new LinkedHashMap<>();
        row.forEach((k, v) -> copy.put(String.valueOf(k), v));
        return copy;
    }

    private static Map<String, Object> entry(String item, String amount, int chance) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("przedmiot", item);
        if (amount != null) row.put("ilosc", amount);
        row.put("szansa", chance);
        return row;
    }

    private static Map<String, Object> offer(String item, int amount, int price, int pieces) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("przedmiot", item);
        row.put("ilosc", amount);
        row.put("cena", price);
        row.put("sztuk", pieces);
        return row;
    }
}
