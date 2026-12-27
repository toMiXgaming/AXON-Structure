package pl.axon.structure.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** HQM struktury: dokładnie tyle sztuk, tylko w nieprzeszukanych pojemnikach. */
class HqmShareTest {

    private static final class Spot {
        final boolean free;
        int hqm = 5;

        Spot(boolean free) {
            this.free = free;
        }
    }

    private static List<Spot> spots(boolean... free) {
        java.util.ArrayList<Spot> list = new java.util.ArrayList<>();
        for (boolean f : free) list.add(new Spot(f));
        return list;
    }

    @Test
    void sztukiIdaPoJednejDoWolnych() {
        List<Spot> spots = spots(true, false, true, true, false, true);
        HqmShare.share(spots, s -> s.free, (s, n) -> s.hqm = n, 3, new Random(1));
        assertEquals(3, spots.stream().mapToInt(s -> s.hqm).sum());
        assertEquals(3, spots.stream().filter(s -> s.hqm == 1).count());
        assertEquals(0, spots.stream().filter(s -> !s.free).mapToInt(s -> s.hqm).sum());
    }

    @Test
    void gdyMiejscJestMniejNizSztukIdaWKolko() {
        List<Spot> spots = spots(true, false, true);
        HqmShare.share(spots, s -> s.free, (s, n) -> s.hqm = n, 3, new Random(2));
        assertEquals(3, spots.stream().mapToInt(s -> s.hqm).sum());
    }

    @Test
    void zeroZabieraStaryPrzydzial() {
        List<Spot> spots = spots(true, false);
        HqmShare.share(spots, s -> s.free, (s, n) -> s.hqm = n, 0, new Random(3));
        assertEquals(0, spots.stream().mapToInt(s -> s.hqm).sum());
    }
}
