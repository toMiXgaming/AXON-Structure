package pl.axon.structure.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.Configuration;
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
 *
 * <p>Wersja 3 (ekonomia i pancerze): sklepy bez diamentów, żelaznej zbroi, tarczy, pereł i złotych jabłek,
 * z pancerzami AxonArmor i skupem przedmiotów AxonCore (nowe wpisy z domyślnego configu), nowy towar pasera,
 * 1 HQM za 3 diamenty, a w lootcie zamiast żelaznych i diamentowych zbroi pancerze AxonArmor.</p>
 *
 * <p>Wersja 4: karabin u pasera droższy (30 000 zamiast 12 000), tak jak mocna broń u handlarzy AxonNPC2.</p>
 *
 * <p>Wersja 5: HQM liczony na cały Rzut struktury ({@code tiery.poziomy.N.hqm-na-rzut}): tier I 40% na 1,
 * tier II 1 (60%) albo 2, tier III 3 (60%), 2 albo 4. Dodatek HQM w tierach znika.</p>
 *
 * <p>Wersja 6 (audyt): bez radia i zapowiedzi zrzutów, bez złotych jabłek (w lootcie apteczki), pereł, tarcz,
 * netherytu, lawy i mleka (puste wiadro), bez martwych sklepów (kiosk, fastfood, galeria) i sekcji potwory, bez zleceń z potworów,
 * zlecenie HQM za 48 zębatek albo 6 diamentów, ceny pasera dopasowane do handlarzy, kopalnia odnawia rudę co
 * 50 minut i nie daje szmaragdów, częstsze skrzynie
 * wojskowe w tierze III, a korpus karabinu tylko z nich.</p>
 *
 * <p>Wersja 8: HQM na Rzut w tierze I 25% zamiast 40% na 1 sztukę. Kryjówka czarnego rynku na tierze I
 * i ze słabszymi skrzyniami (mało części broni): mała skrzynka 55, skrzynia drewniana 20, skrzynia broni 10,
 * brak 15. Ręcznie zmienione wartości zostają.</p>
 */
public final class BalanceMigration {

    public static final String KEY = "balans-wersja";
    public static final int CURRENT = 8;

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

    /** Towary, które w wersji 3 znikają ze sklepu w oazie. */
    static final Set<String> REMOVED_SHOP_V3 = Set.of("golden_apple", "diamond", "leather_chestplate",
            "iron_chestplate", "iron_helmet", "shield", "ender_pearl", "experience_bottle");

    /** Towary, które w wersji 3 znikają ze sklepu w galerii (zastępują je pancerze AxonArmor). */
    static final Set<String> REMOVED_GALLERY_V3 = Set.of("leather_helmet", "leather_chestplate", "leather_boots",
            "shield");

    /** Zbroja z Minecrafta w lootcie → pancerz AxonArmor (wersja 3). */
    static final Map<String, String> LOOT_ARMOR_V3 = Map.of(
            "iron_chestplate", "axon:legion_kamizelka",
            "iron_helmet", "axon:ranger_helm",
            "diamond_chestplate", "axon:legion_kamizelka",
            "diamond_helmet", "axon:legion_helm");

    private BalanceMigration() {
    }

    /** @return {@code true}, gdy coś zmieniono i plik trzeba zapisać */
    public static boolean apply(ConfigurationSection config) {
        int have = config.getInt(KEY, 0);
        if (have >= CURRENT) return false;
        if (have < 1) v1(config);
        if (have < 2) v2(config);
        if (have < 3) v3(config);
        if (have < 4) v4(config);
        if (have < 5) v5(config);
        if (have < 6) v6(config);
        if (have < 7) v7(config);
        if (have < 8) v8(config);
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

    private static void v3(ConfigurationSection config) {
        Configuration defaults = config.getRoot() == null ? null : config.getRoot().getDefaults();
        updateShop(config, defaults, "oaza.sklep.oferty", REMOVED_SHOP_V3);
        updateShop(config, defaults, "stanowiska.sklepy.galeria.oferty", REMOVED_GALLERY_V3);

        String market = "czarny-rynek.lista";
        if (defaults != null && config.isSet(market) && defaults.isList(market)) {
            config.set(market, defaults.getList(market));
        }

        String jobs = "oaza.zlecenia.lista";
        if (config.isSet(jobs)) {
            List<Map<?, ?>> rows = new ArrayList<>();
            for (Map<?, ?> row : config.getMapList(jobs)) {
                if ("diamond".equals(plain(item(row)))
                        && "axon:hqm".equalsIgnoreCase(String.valueOf(row.get("nagroda-przedmiot")))) {
                    Map<String, Object> copy = copy(row);
                    copy.put("nagroda-ilosc", 1);
                    rows.add(copy);
                } else {
                    rows.add(row);
                }
            }
            config.set(jobs, rows);
        }
        replaceLootArmor(config);
    }

    /** Zmienia tylko domyślną cenę 12 000; własną cenę admina zostawia. */
    private static void v4(ConfigurationSection config) {
        String market = "czarny-rynek.lista";
        if (!config.isList(market)) return;
        List<Map<?, ?>> rows = new ArrayList<>();
        for (Map<?, ?> row : config.getMapList(market)) {
            if ("ag:ak47".equalsIgnoreCase(item(row)) && "12000".equals(String.valueOf(row.get("cena")))) {
                Map<String, Object> copy = copy(row);
                copy.put("cena", 30000);
                rows.add(copy);
            } else {
                rows.add(row);
            }
        }
        config.set(market, rows);
    }

    private static void v5(ConfigurationSection config) {
        Map<String, Map<Integer, Integer>> perTier = Map.of(
                "1", Map.of(1, 40),
                "2", Map.of(1, 60, 2, 40),
                "3", Map.of(2, 20, 3, 60, 4, 20));
        perTier.forEach((level, chances) -> {
            String tier = "tiery.poziomy." + level;
            if (!config.isConfigurationSection(tier)) return;
            if (!config.isSet(tier + ".hqm-na-rzut")) {
                chances.forEach((pieces, chance) -> config.set(tier + ".hqm-na-rzut." + pieces, chance));
            }
            if (config.isList(tier + ".dodatki")) {
                List<Map<?, ?>> extras = new ArrayList<>(config.getMapList(tier + ".dodatki"));
                if (extras.removeIf(row -> "axon:hqm".equalsIgnoreCase(item(row)))) {
                    config.set(tier + ".dodatki", extras);
                }
            }
        });
    }

    /** Przedmioty wycięte z serwera w wersji 6. */
    static final Set<String> BANNED_V6 = Set.of("golden_apple", "enchanted_golden_apple", "ender_pearl", "shield",
            "netherite_scrap", "netherite_ingot", "lava_bucket", "milk_bucket");

    /** Zlecenia z potworów (agresywne moby znikną z mapy). */
    static final Set<String> MOB_JOBS_V6 = Set.of("string", "gunpowder", "rotten_flesh", "bone", "spider_eye",
            "ender_pearl");

    static final Map<String, String> PLANS_V6 = Map.of("brazowa", "plany_zwykle", "mala-skrzynka", "plany_zwykle",
            "lepsza-skrzynia", "plany_lepsze", "narzedziowa", "plany_lepsze",
            "rzadka-skrzynia", "plany_rzadkie", "skrzynia-broni", "plany_rzadkie");

    /** Ceny pasera sprzed podwyżki u handlarzy → nowe (towar: stara, nowa cena). */
    static final Map<String, int[]> MARKET_V6 = Map.of(
            "ag:ak47", new int[]{30000, 55000},
            "ag:remington", new int[]{5000, 7000},
            "axon:body_smg", new int[]{4000, 2800},
            "axon:military_medkit", new int[]{2000, 600},
            "axon:pipe", new int[]{1200, 240},
            "axon:spring", new int[]{1200, 200});

    /** Zmienia tylko dawne domyślne ceny; własne ceny admina zostają. */
    private static void repriceMarket(ConfigurationSection config) {
        String market = "czarny-rynek.lista";
        if (!config.isList(market)) return;
        List<Map<?, ?>> rows = new ArrayList<>();
        for (Map<?, ?> row : config.getMapList(market)) {
            int[] price = MARKET_V6.get(item(row).toLowerCase());
            if (price != null && String.valueOf(price[0]).equals(String.valueOf(row.get("cena")))) {
                Map<String, Object> copy = copy(row);
                copy.put("cena", price[1]);
                rows.add(copy);
            } else {
                rows.add(row);
            }
        }
        config.set(market, rows);
    }

    /**
     * Wersja 7 (dopiski z audytu, 27.12): depozytu w oazie nie ma, rudy w kopalni odrastają z Rzutem,
     * wraki przy drogach co 90 minut (beczki biorą nowy wpis z domyślnego configu). Sztabek żelaza nie ma
     * (nie brała ich żadna receptura): znikają ze sklepów, a zlecenie i zrzut dają fragmenty metalu.
     */
    private static void v7(ConfigurationSection config) {
        config.set("oaza.depozyt", null);
        if (config.getInt("kopalnia.odnawianie-minut", 0) == 50) config.set("kopalnia.odnawianie-minut", 0);
        if (config.getInt("wraki.odnowienie-minut", 0) == 10) config.set("wraki.odnowienie-minut", 90);
        for (String shop : List.of("oaza.sklep.oferty", "stanowiska.sklepy.zajezdnia.oferty")) {
            replaceIron(config, shop, null, null);
        }
        replaceIron(config, "oaza.zlecenia.lista", "16", 80);
        replaceIron(config, "klasy.zrzut.loot", "6-16", "30-60");
        replaceIron(config, "pojemniki.klasy.zrzut.loot", "6-16", "30-60");
    }

    /** Pula kryjówki czarnego rynku przed wersją 8. */
    static final Map<String, Integer> MARKET_POOL_V7 = Map.of(
            "lepsza-skrzynia", 40, "skrzynia-broni", 25, "mala-skrzynka", 20, "brak", 15);

    private static void v8(ConfigurationSection config) {
        String tierOne = "tiery.poziomy.1.hqm-na-rzut";
        ConfigurationSection hqm = config.getConfigurationSection(tierOne);
        if (hqm != null && hqm.getKeys(false).equals(Set.of("1")) && hqm.getDouble("1") == 40) {
            config.set(tierOne + ".1", 25);
        }
        if (config.getInt("tiery.struktury.czarny-rynek", 0) == 2) config.set("tiery.struktury.czarny-rynek", 1);
        String pool = "pule.czarny-rynek";
        ConfigurationSection section = config.getConfigurationSection(pool);
        if (section == null) return;
        Map<String, Integer> have = new java.util.HashMap<>();
        for (String key : section.getKeys(false)) have.put(key, section.getInt(key));
        if (!have.equals(MARKET_POOL_V7)) return;
        config.set(pool, null);
        config.set(pool + ".mala-skrzynka", 55);
        config.set(pool + ".brazowa", 20);
        config.set(pool + ".skrzynia-broni", 10);
        config.set(pool + ".brak", 15);
    }

    /**
     * Wiersze z {@code iron_ingot}: bez zamiennika ({@code amount == null}) wypadają z listy, inaczej stają się
     * fragmentami metalu, a domyślna ilość {@code oldAmount} zmienia się na {@code amount}.
     */
    private static void replaceIron(ConfigurationSection config, String path, String oldAmount, Object amount) {
        if (!config.isList(path)) return;
        List<Map<?, ?>> rows = new ArrayList<>();
        for (Map<?, ?> row : config.getMapList(path)) {
            if (!"iron_ingot".equals(plain(item(row)))) {
                rows.add(row);
            } else if (amount != null) {
                Map<String, Object> copy = copy(row);
                copy.put("przedmiot", "axon:metal_fragments");
                if (oldAmount.equals(String.valueOf(copy.get("ilosc")))) copy.put("ilosc", amount);
                rows.add(copy);
            }
        }
        config.set(path, rows);
    }

    private static void v6(ConfigurationSection config) {
        for (String key : List.of("zrzuty.komunikat", "zrzuty.komunikat-wyladowal", "zrzuty.komunikat-zniknal",
                "oaza.radio", "stanowiska.sklepy.kiosk", "stanowiska.sklepy.fastfood", "stanowiska.sklepy.galeria",
                "potwory")) {
            config.set(key, null);
        }
        stripBanned(config);
        repriceMarket(config);
        // dawna skrzynia zrzutu na dachach (beczka usunięta w #69)
        if (config.getInt("pule.dach.zrzut", 0) == 5 && config.getInt("pule.dach.brak", 0) == 20) {
            config.set("pule.dach.zrzut", null);
            config.set("pule.dach.brak", 25);
        }

        String jobs = "oaza.zlecenia.lista";
        if (config.isList(jobs)) {
            List<Map<?, ?>> rows = new ArrayList<>();
            for (Map<?, ?> row : config.getMapList(jobs)) {
                if (MOB_JOBS_V6.contains(plain(item(row)))) continue;
                boolean hqm = "axon:hqm".equalsIgnoreCase(String.valueOf(row.get("nagroda-przedmiot")));
                if (hqm && "axon:gears".equalsIgnoreCase(item(row)) && "12".equals(String.valueOf(row.get("ilosc")))) {
                    Map<String, Object> copy = copy(row);
                    copy.put("ilosc", 48);
                    rows.add(copy);
                } else if (hqm && "diamond".equals(plain(item(row))) && "3".equals(String.valueOf(row.get("ilosc")))) {
                    Map<String, Object> copy = copy(row);
                    copy.put("ilosc", 6);
                    rows.add(copy);
                } else {
                    rows.add(row);
                }
            }
            config.set(jobs, rows);
        }

        String slots = "oaza.automaty.symbole";
        if (config.isList(slots)) {
            List<Map<?, ?>> rows = new ArrayList<>();
            for (Map<?, ?> row : config.getMapList(slots)) {
                if ("emerald".equals(plain(item(row)))) {
                    Map<String, Object> copy = copy(row);
                    copy.put("przedmiot", "amethyst_shard");
                    rows.add(copy);
                } else {
                    rows.add(row);
                }
            }
            config.set(slots, rows);
        }

        // skarbce w wojsku, zakładzie karnym i galerii dają skrzynię elitarną (inaczej nie pojawiała się nigdzie)
        for (String pool : List.of("pule.skarbiec", "pule.galeria-skarbiec")) {
            ConfigurationSection weights = config.getConfigurationSection(pool);
            if (weights != null && weights.getKeys(false).equals(Set.of("rzadka-skrzynia"))) {
                config.set(pool + ".rzadka-skrzynia", null);
                config.set(pool + ".skrzynia-elitarna", 100);
            }
        }
        // zwykłe skrzynie dorzucają plany receptur (tabele plany_* w loot.yml AxonItems)
        PLANS_V6.forEach((crate, table) -> {
            String path = "pojemniki.klasy." + crate + ".loot";
            if (!config.isList(path)) return;
            String spec = "tabela:" + table;
            List<Map<?, ?>> rows = new ArrayList<>(config.getMapList(path));
            if (rows.stream().noneMatch(r -> spec.equals(item(r)))) {
                rows.add(entry(spec, null, 100));
                config.set(path, rows);
            }
        });

        // depozyt to sejf, którego nie da się zrajdować: jeden rząd zamiast trzech (nadmiar wraca przy otwarciu)
        if (config.getInt("oaza.depozyt.rzedy", 0) == 3) config.set("oaza.depozyt.rzedy", 1);

        if (config.getInt("kopalnia.odnawianie-minut", 0) == 15) config.set("kopalnia.odnawianie-minut", 50);
        if (config.getInt("kopalnia.blokada-gdy-gracz-blizej-niz", 0) == 3) {
            config.set("kopalnia.blokada-gdy-gracz-blizej-niz", 8);
        }
        if (config.isSet("kopalnia.rudy.emerald")) config.set("kopalnia.rudy.emerald", 0);

        // skrzynie wojskowe: średnio ok. 10 na mapie mimo mniejszego zapełnienia, a korpus karabinu tylko z nich
        String upgrades = "tiery.poziomy.3.ulepszenia.";
        upgrade(config, upgrades + "lepsza-skrzynia.skrzynia-wojskowa", 10, 13);
        upgrade(config, upgrades + "rzadka-skrzynia.skrzynia-wojskowa", 30, 40);
        upgrade(config, upgrades + "skrzynia-broni.skrzynia-wojskowa", 15, 20);
        String extras = "tiery.poziomy.3.dodatki";
        if (config.isList(extras)) {
            List<Map<?, ?>> rows = new ArrayList<>(config.getMapList(extras));
            if (rows.removeIf(row -> "axon:body_rifle".equalsIgnoreCase(item(row))
                    && "1".equals(String.valueOf(row.get("szansa"))))) {
                config.set(extras, rows);
            }
        }
    }

    /** Zmienia szansę tylko, gdy serwer wciąż ma starą domyślną. */
    private static void upgrade(ConfigurationSection config, String path, int old, int now) {
        if (config.isSet(path) && config.getInt(path) == old) config.set(path, now);
    }

    /**
     * Wycięte przedmioty znikają z każdej listy w configu: w lootcie (wpisy z {@code szansa}) złote jabłko
     * staje się małą apteczką, reszta wpisów (także oferty sklepów i pasera) znika.
     */
    static void stripBanned(ConfigurationSection section) {
        for (String key : section.getKeys(false)) {
            if (section.isConfigurationSection(key)) {
                stripBanned(section.getConfigurationSection(key));
                continue;
            }
            if (!section.isList(key)) continue;
            List<?> raw = section.getList(key);
            if (raw == null || raw.isEmpty() || !(raw.get(0) instanceof Map)) continue;
            boolean changed = false;
            List<Map<?, ?>> rows = new ArrayList<>();
            for (Map<?, ?> row : section.getMapList(key)) {
                String id = plain(item(row));
                if (!BANNED_V6.contains(id)) {
                    rows.add(row);
                    continue;
                }
                changed = true;
                if (row.get("szansa") != null && id.endsWith("golden_apple")) {
                    Map<String, Object> copy = copy(row);
                    copy.put("przedmiot", "axon:small_medkit");
                    copy.remove("nazwa");
                    rows.add(copy);
                }
            }
            if (changed) section.set(key, rows);
        }
    }

    /** Usuwa wycofane towary i dopisuje nowe towary {@code axon:} z domyślnego configu. */
    private static void updateShop(ConfigurationSection config, Configuration defaults, String path,
            Set<String> removed) {
        if (!config.isSet(path)) return;
        List<Map<?, ?>> rows = new ArrayList<>(config.getMapList(path));
        rows.removeIf(row -> removed.contains(plain(item(row))));
        if (defaults != null) {
            for (Map<?, ?> row : defaults.getMapList(path)) {
                String id = item(row);
                if (!id.startsWith("axon:")) continue;
                if (rows.stream().noneMatch(have -> id.equalsIgnoreCase(item(have)))) rows.add(row);
            }
        }
        config.set(path, rows);
    }

    /** W tabelach lootu (wpisy z {@code szansa}) zbroja z Minecrafta staje się pancerzem, tarcza znika. */
    static void replaceLootArmor(ConfigurationSection section) {
        for (String key : section.getKeys(false)) {
            if (section.isConfigurationSection(key)) {
                replaceLootArmor(section.getConfigurationSection(key));
                continue;
            }
            if (!section.isList(key)) continue;
            List<?> raw = section.getList(key);
            if (raw == null || raw.isEmpty() || !(raw.get(0) instanceof Map)) continue;
            boolean changed = false;
            List<Map<?, ?>> rows = new ArrayList<>();
            for (Map<?, ?> row : section.getMapList(key)) {
                String id = plain(item(row));
                if (row.get("szansa") == null) {
                    rows.add(row);
                } else if ("shield".equals(id)) {
                    changed = true;
                } else if (LOOT_ARMOR_V3.containsKey(id)) {
                    Map<String, Object> copy = copy(row);
                    copy.put("przedmiot", LOOT_ARMOR_V3.get(id));
                    if (id.endsWith("chestplate")) {
                        try {
                            int chance = Integer.parseInt(String.valueOf(copy.get("szansa")).trim());
                            copy.put("szansa", Math.max(1, chance / 2));
                        } catch (NumberFormatException ignored) {
                            // zostawiamy szansę bez zmian
                        }
                    }
                    rows.add(copy);
                    changed = true;
                } else {
                    rows.add(row);
                }
            }
            if (changed) section.set(key, rows);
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

    private static String plain(String item) {
        String lower = item.toLowerCase(Locale.ROOT);
        return lower.startsWith("minecraft:") ? lower.substring("minecraft:".length()) : lower;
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
