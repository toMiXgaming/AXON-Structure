package pl.axon.structure.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import pl.axon.structure.config.BalanceMigration;

/** Jednorazowe poprawki balansu w config.yml serwera. */
class BalanceMigrationTest {

    private static final String OLD = """
            pojemniki:
              klasy:
                skrzynka-medyczna:
                  loot:
                    - {przedmiot: paper, ilosc: "1-4", szansa: 60}
                skrzynia-broni:
                  loot:
                    - {przedmiot: "axon:pipe", ilosc: "1-2", szansa: 40}
                    - {przedmiot: shield, ilosc: "1", szansa: 15}
            tiery:
              poziomy:
                '3':
                  dodatki:
                    - {przedmiot: "axon:hqm", ilosc: "1", szansa: 3, od-dnia: 7}
            czarny-rynek:
              lista:
                - {przedmiot: "ag:ak47", ilosc: 1, cena: 4500, sztuk: 2}
                - {przedmiot: tnt, ilosc: 8, cena: 1500, sztuk: 3}
            """;

    private static String item(Map<?, ?> row) {
        return String.valueOf(row.get("przedmiot"));
    }

    @Test
    void wersja1PoprawiaLootIPaseraRaz() throws InvalidConfigurationException {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString(OLD);
        assertTrue(BalanceMigration.apply(c));

        List<Map<?, ?>> medical = c.getMapList("pojemniki.klasy.skrzynka-medyczna.loot");
        assertEquals(List.of("tabela:skrzynia_medyczna"), medical.stream().map(BalanceMigrationTest::item).toList());

        List<String> weapons = c.getMapList("pojemniki.klasy.skrzynia-broni.loot").stream()
                .map(BalanceMigrationTest::item).toList();
        assertFalse(weapons.contains("shield"));
        assertTrue(weapons.contains("axon:repair_kit"));
        assertTrue(weapons.contains("tabela:amunicja_broni"));

        // wersja 5 zabiera HQM z dodatków: liczy się na cały Rzut struktury
        assertTrue(c.getMapList("tiery.poziomy.3.dodatki").isEmpty());
        assertEquals(60, c.getInt("tiery.poziomy.3.hqm-na-rzut.3"));

        List<String> market = c.getMapList("czarny-rynek.lista").stream().map(BalanceMigrationTest::item).toList();
        assertFalse(market.contains("tnt"));
        assertTrue(market.contains("ag:ak47"));
        assertTrue(market.contains("axon:hqm"));

        assertEquals(BalanceMigration.CURRENT, c.getInt(BalanceMigration.KEY));
        assertFalse(BalanceMigration.apply(c));
    }

    @Test
    void domyslnyConfigJestJuzPoMigracji() {
        YamlConfiguration c = YamlConfiguration.loadConfiguration(new java.io.File("src/main/resources/config.yml"));
        assertFalse(BalanceMigration.apply(c));
        assertTrue(c.getMapList("pojemniki.klasy.skrzynka-medyczna.loot").stream()
                .anyMatch(r -> "tabela:skrzynia_medyczna".equals(item(r))));
    }

    @Test
    void wersja2ZdejmujeProgiDniITnieStal() throws InvalidConfigurationException {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("""
                balans-wersja: 1
                pojemniki:
                  klasy:
                    brazowa:
                      loot:
                        - {przedmiot: "axon:steel", ilosc: "2-4", szansa: 25}
                        - {przedmiot: "axon:body_smg", ilosc: "1", szansa: 4, od-dnia: 3}
                oaza:
                  zlecenia:
                    lista:
                      - {przedmiot: "axon:steel", ilosc: 64, nagroda-przedmiot: "axon:body_rifle", od-dnia: 10}
                """);
        assertTrue(BalanceMigration.apply(c));
        List<Map<?, ?>> loot = c.getMapList("pojemniki.klasy.brazowa.loot");
        assertEquals("1-2", String.valueOf(loot.get(0).get("ilosc")));
        assertNull(loot.get(1).get("od-dnia"));
        assertEquals("2", String.valueOf(loot.get(1).get("szansa")));
        assertNull(c.getMapList("oaza.zlecenia.lista").get(0).get("od-dnia"));
        assertFalse(BalanceMigration.apply(c));
    }

    @Test
    void wersja5UstawiaHqmNaRzutIZostawiaWlasneUstawienia() throws InvalidConfigurationException {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("""
                balans-wersja: 4
                tiery:
                  poziomy:
                    '1':
                      hqm-na-rzut: {2: 100}
                    '2':
                      dodatki:
                        - {przedmiot: "axon:gears", ilosc: "1", szansa: 6}
                    '3':
                      dodatki:
                        - {przedmiot: "axon:hqm", ilosc: "1", szansa: 2}
                        - {przedmiot: "axon:body_rifle", ilosc: "1", szansa: 1}
                """);
        assertTrue(BalanceMigration.apply(c));
        assertEquals(100, c.getInt("tiery.poziomy.1.hqm-na-rzut.2"));
        assertFalse(c.isSet("tiery.poziomy.1.hqm-na-rzut.1"), "własne ustawienie admina zostaje");
        assertEquals(40, c.getInt("tiery.poziomy.2.hqm-na-rzut.2"));
        assertEquals(20, c.getInt("tiery.poziomy.3.hqm-na-rzut.4"));
        assertEquals(1, c.getMapList("tiery.poziomy.2.dodatki").size());
        // wersja 6 zabiera też domyślny 1% na korpus karabinu (korpus jest w skrzyniach wojskowych)
        assertEquals(List.of(),
                c.getMapList("tiery.poziomy.3.dodatki").stream().map(BalanceMigrationTest::item).toList());
    }

    @Test
    void wersja4PodnosiCeneKarabinuUPasera() throws InvalidConfigurationException {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("""
                balans-wersja: 3
                czarny-rynek:
                  lista:
                    - {przedmiot: "ag:ak47", ilosc: 1, cena: 12000, sztuk: 1}
                    - {przedmiot: "ag:remington", ilosc: 1, cena: 5000, sztuk: 2}
                """);
        assertTrue(BalanceMigration.apply(c));
        List<Map<?, ?>> rows = c.getMapList("czarny-rynek.lista");
        assertEquals("55000", String.valueOf(rows.get(0).get("cena")));   // v4 30 000, v6 jak u handlarzy
        assertEquals("7000", String.valueOf(rows.get(1).get("cena")));
        assertFalse(BalanceMigration.apply(c));
    }

    @Test
    void wersja3ZmieniaSklepyPaseraILoot() throws InvalidConfigurationException {
        YamlConfiguration c = new YamlConfiguration();
        c.setDefaults(YamlConfiguration.loadConfiguration(new java.io.File("src/main/resources/config.yml")));
        c.loadFromString("""
                balans-wersja: 2
                oaza:
                  sklep:
                    oferty:
                      - {przedmiot: bread, ilosc: 8, kupno: 40, skup: 10}
                      - {przedmiot: iron_chestplate, ilosc: 1, kupno: 900, skup: 150}
                      - {przedmiot: diamond, ilosc: 1, kupno: 600, skup: 150}
                  zlecenia:
                    lista:
                      - {przedmiot: diamond, ilosc: 3, nagroda-przedmiot: "axon:hqm", nagroda-ilosc: 2}
                stanowiska:
                  sklepy:
                    galeria:
                      oferty:
                        - {przedmiot: shield, ilosc: 1, kupno: 220, skup: 30}
                        - {przedmiot: bow, ilosc: 1, kupno: 170, skup: 25}
                czarny-rynek:
                  lista:
                    - {przedmiot: "ag:m4a1s", ilosc: 1, cena: 5500, sztuk: 2}
                pojemniki:
                  klasy:
                    zrzut:
                      loot:
                        - {przedmiot: iron_chestplate, ilosc: "1", szansa: 30}
                        - {przedmiot: shield, ilosc: "1", szansa: 15}
                """);
        assertTrue(BalanceMigration.apply(c));

        List<String> shop = c.getMapList("oaza.sklep.oferty").stream().map(BalanceMigrationTest::item).toList();
        assertTrue(shop.contains("bread"));
        assertFalse(shop.contains("iron_chestplate"));
        assertFalse(shop.contains("diamond"));
        assertTrue(shop.contains("axon:scrap"));
        assertTrue(shop.contains("axon:tulacz_helm"));
        assertTrue(shop.size() <= 45);

        // galeria nigdzie nie stoi, więc wersja 6 ją usuwa
        assertFalse(c.isSet("stanowiska.sklepy.galeria"));

        assertFalse(c.getMapList("czarny-rynek.lista").stream().map(BalanceMigrationTest::item)
                .anyMatch("ag:m4a1s"::equals));
        assertEquals("1", String.valueOf(c.getMapList("oaza.zlecenia.lista").get(0).get("nagroda-ilosc")));

        List<Map<?, ?>> drop = c.getMapList("pojemniki.klasy.zrzut.loot");
        assertEquals(1, drop.size());
        assertEquals("axon:legion_kamizelka", item(drop.get(0)));
        assertEquals("15", String.valueOf(drop.get(0).get("szansa")));
        assertFalse(BalanceMigration.apply(c));
    }

    @Test
    void wersja6UsuwaRadioJablkaPerlyIZlecenia() throws Exception {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("""
                balans-wersja: 5
                zrzuty:
                  komunikat: "cos"
                oaza:
                  radio:
                    cena: 500
                  depozyt:
                    rzedy: 3
                  sklep:
                    oferty:
                      - {przedmiot: iron_ingot, ilosc: 8, kupno: 240, skup: 60}
                      - {przedmiot: bread, ilosc: 8, kupno: 40, skup: 10}
                  zlecenia:
                    lista:
                      - {przedmiot: iron_ingot, ilosc: 16, nagroda: 300}
                      - {przedmiot: string, ilosc: 32, nagroda: 180}
                      - {przedmiot: "axon:gears", ilosc: 12, nagroda-przedmiot: "axon:hqm", nagroda-ilosc: 1}
                      - {przedmiot: diamond, ilosc: 3, nagroda-przedmiot: "axon:hqm", nagroda-ilosc: 1}
                czarny-rynek:
                  lista:
                    - {przedmiot: ender_pearl, ilosc: 2, cena: 1500, sztuk: 2}
                    - {przedmiot: "axon:pipe", ilosc: 3, cena: 999, sztuk: 3}
                klasy:
                  zrzut:
                    loot:
                      - {przedmiot: iron_ingot, ilosc: "6-16", szansa: 100}
                pojemniki:
                  klasy:
                    rzadka:
                      loot:
                        - {przedmiot: golden_apple, ilosc: "1", szansa: 8, nazwa: "Apteczka"}
                        - {przedmiot: ender_pearl, ilosc: "1", szansa: 10}
                kopalnia:
                  odnawianie-minut: 15
                  rudy:
                    emerald: 1
                potwory:
                  wlaczone: true
                pule:
                  dach: {brazowa: 45, narzedziowa: 35, zrzut: 5, brak: 20}
                  skarbiec:
                    rzadka-skrzynia: 100
                  galeria-skarbiec:
                    rzadka-skrzynia: 50
                    brak: 50
                """);
        assertTrue(BalanceMigration.apply(c));
        assertFalse(c.isSet("zrzuty.komunikat"));
        assertFalse(c.isSet("oaza.radio"));
        assertFalse(c.isSet("potwory"));
        assertEquals(3, c.getMapList("oaza.zlecenia.lista").size());
        assertEquals("axon:metal_fragments", item(c.getMapList("oaza.zlecenia.lista").get(0)));
        assertEquals("80", String.valueOf(c.getMapList("oaza.zlecenia.lista").get(0).get("ilosc")));
        assertEquals("48", String.valueOf(c.getMapList("oaza.zlecenia.lista").get(1).get("ilosc")));
        assertEquals("6", String.valueOf(c.getMapList("oaza.zlecenia.lista").get(2).get("ilosc")));
        assertEquals(List.of("bread"), c.getMapList("oaza.sklep.oferty").stream().map(BalanceMigrationTest::item).toList());
        assertEquals("axon:metal_fragments", item(c.getMapList("klasy.zrzut.loot").get(0)));
        assertEquals("30-60", c.getMapList("klasy.zrzut.loot").get(0).get("ilosc"));
        assertEquals(1, c.getMapList("czarny-rynek.lista").size());
        assertEquals("999", String.valueOf(c.getMapList("czarny-rynek.lista").get(0).get("cena")));   // własna cena
        List<Map<?, ?>> loot = c.getMapList("pojemniki.klasy.rzadka.loot");
        assertEquals(1, loot.size());
        assertEquals("axon:small_medkit", item(loot.get(0)));
        assertEquals(0, c.getInt("kopalnia.odnawianie-minut")); // v6 dało 50, v7 przypina do Rzutu
        assertEquals(0, c.getInt("kopalnia.rudy.emerald"));
        assertFalse(c.isSet("oaza.depozyt"));
        assertEquals(100, c.getInt("pule.skarbiec.skrzynia-elitarna"));
        assertFalse(c.isSet("pule.dach.zrzut"));
        assertEquals(25, c.getInt("pule.dach.brak"));
        assertFalse(c.isSet("pule.skarbiec.rzadka-skrzynia"));
        assertEquals(50, c.getInt("pule.galeria-skarbiec.rzadka-skrzynia"));   // zmienione ręcznie zostaje
        List<Map<?, ?>> rare = c.getMapList("pojemniki.klasy.rzadka-skrzynia.loot");
        assertTrue(rare.isEmpty());   // brak klasy w pliku = nic nie dopisujemy
    }

    @Test
    void wersja6PodnosiSzanseNaSkrzynieWojskowaINieRuszaWlasnych() throws InvalidConfigurationException {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("""
                balans-wersja: 5
                tiery:
                  poziomy:
                    '3':
                      ulepszenia:
                        lepsza-skrzynia: {rzadka-skrzynia: 15, skrzynia-wojskowa: 10}
                        rzadka-skrzynia: {skrzynia-wojskowa: 50}
                        skrzynia-broni: {skrzynia-wojskowa: 15}
                """);
        assertTrue(BalanceMigration.apply(c));
        assertEquals(13, c.getInt("tiery.poziomy.3.ulepszenia.lepsza-skrzynia.skrzynia-wojskowa"));
        assertEquals(50, c.getInt("tiery.poziomy.3.ulepszenia.rzadka-skrzynia.skrzynia-wojskowa"));
        assertEquals(20, c.getInt("tiery.poziomy.3.ulepszenia.skrzynia-broni.skrzynia-wojskowa"));
    }

    @Test
    void wersja8DajeKryjowceTierIISlabszeSkrzynie() throws InvalidConfigurationException {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("""
                balans-wersja: 7
                tiery:
                  poziomy:
                    '1': {hqm-na-rzut: {'1': 40}}
                    '2': {hqm-na-rzut: {'2': 40, '1': 60}}
                  struktury: {czarny-rynek: 2, kombinat: 2}
                pule:
                  czarny-rynek: {lepsza-skrzynia: 40, skrzynia-broni: 25, mala-skrzynka: 20, brak: 15}
                """);
        assertTrue(BalanceMigration.apply(c));
        assertEquals(25, c.getInt("tiery.poziomy.1.hqm-na-rzut.1"));
        assertEquals(60, c.getInt("tiery.poziomy.2.hqm-na-rzut.1"));
        assertEquals(1, c.getInt("tiery.struktury.czarny-rynek"));
        assertEquals(2, c.getInt("tiery.struktury.kombinat"));
        assertEquals(55, c.getInt("pule.czarny-rynek.mala-skrzynka"));
        assertEquals(20, c.getInt("pule.czarny-rynek.brazowa"));
        assertEquals(10, c.getInt("pule.czarny-rynek.skrzynia-broni"));
        assertEquals(15, c.getInt("pule.czarny-rynek.brak"));
        assertFalse(c.isSet("pule.czarny-rynek.lepsza-skrzynia"));
    }

    @Test
    void wersja8NieRuszaWlasnejPuliKryjowki() throws InvalidConfigurationException {
        YamlConfiguration c = new YamlConfiguration();
        c.loadFromString("""
                balans-wersja: 7
                tiery:
                  poziomy:
                    '1': {hqm-na-rzut: {'1': 30}}
                  struktury: {czarny-rynek: 3}
                pule:
                  czarny-rynek: {lepsza-skrzynia: 50, brak: 50}
                """);
        assertTrue(BalanceMigration.apply(c));
        assertEquals(30, c.getInt("tiery.poziomy.1.hqm-na-rzut.1"));
        assertEquals(3, c.getInt("tiery.struktury.czarny-rynek"));
        assertEquals(50, c.getInt("pule.czarny-rynek.lepsza-skrzynia"));
        assertFalse(c.isSet("pule.czarny-rynek.mala-skrzynka"));
    }
}
