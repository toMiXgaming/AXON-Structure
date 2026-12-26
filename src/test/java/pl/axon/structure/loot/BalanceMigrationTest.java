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

        // wersja 1 daje dzień 5, wersja 2 zdejmuje próg i obniża szansę 3 → 2
        assertNull(c.getMapList("tiery.poziomy.3.dodatki").get(0).get("od-dnia"));
        assertEquals("2", String.valueOf(c.getMapList("tiery.poziomy.3.dodatki").get(0).get("szansa")));

        List<String> market = c.getMapList("czarny-rynek.lista").stream().map(BalanceMigrationTest::item).toList();
        assertFalse(market.contains("tnt"));
        assertTrue(market.contains("ag:ak47"));
        assertTrue(market.contains("axon:hqm"));

        assertEquals(2, c.getInt(BalanceMigration.KEY));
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
}
