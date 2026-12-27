package pl.axon.structure.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

/** Dobieranie do min-przedmiotow nie może podbijać rzadkich pozycji – bez serwera. */
class MinItemsFillTest {

    private static final CrateClass.LootEntry CZESTY = CrateClass.LootEntry.table("czesty", 95);
    private static final CrateClass.LootEntry RZADKI = CrateClass.LootEntry.table("rzadki", 5);
    private static final CrateClass.LootEntry NIGDY = CrateClass.LootEntry.table("nigdy", 0);

    private static CrateClass crate(CrateClass.LootEntry... loot) {
        return new CrateClass("x", "x", CrateClass.Kind.CHEST, "", "", 2, List.of(loot), null);
    }

    @Test
    void dobieraProporcjonalnieDoSzansy() {
        CrateClass crate = crate(CZESTY, RZADKI, NIGDY);
        Random random = new Random(1);
        int rzadkie = 0;
        for (int i = 0; i < 100_000; i++) {
            CrateClass.LootEntry picked = crate.pickByChance(random);
            assertTrue(picked != NIGDY, "pozycja z szansą 0 nie jest dobierana");
            if (picked == RZADKI) {
                rzadkie++;
            }
        }
        assertEquals(0.05, rzadkie / 100_000.0, 0.005);
    }

    @Test
    void gdyWszystkieSzanseSaZeroweLosujeRowno() {
        CrateClass crate = crate(NIGDY);
        assertEquals(NIGDY, crate.pickByChance(new Random(1)));
    }

    @Test
    void mnoznikUlamkaDolosowujeSztuke() {
        Random random = new Random(5);
        double total = 0;
        for (int i = 0; i < 100_000; i++) {
            total += CrateClass.multiplied(10, 1.755, random);
        }
        assertEquals(17.55, total / 100_000.0, 0.02);
    }
}
