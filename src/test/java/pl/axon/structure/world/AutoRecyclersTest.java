package pl.axon.structure.world;

import org.junit.jupiter.api.Test;
import pl.axon.structure.core.Blueprint;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutoRecyclersTest {

    /** Hala z podłogą z trawy na y=0, ścianami y=1..4 i dachem na y=5. */
    private static Blueprint hall() {
        Blueprint bp = new Blueprint(40, 10, 40).meta("hala", "Hala", "");
        bp.fill(0, 0, 0, 39, 0, 39, "minecraft:grass_block");
        bp.fill(5, 1, 5, 34, 4, 5, "minecraft:bricks");
        bp.fill(5, 1, 34, 34, 4, 34, "minecraft:bricks");
        bp.fill(5, 1, 5, 5, 4, 34, "minecraft:bricks");
        bp.fill(34, 1, 5, 34, 4, 34, "minecraft:bricks");
        bp.fill(5, 5, 5, 34, 5, 34, "minecraft:stone");
        return bp;
    }

    @Test
    void stawiaPrzyScianiePodDachem() {
        AutoRecyclers.Spot spot = AutoRecyclers.find(hall());
        assertNotNull(spot);
        assertEquals(1, spot.y());
        assertTrue(spot.x() == 6 || spot.x() == 33 || spot.z() == 6 || spot.z() == 33, "przy ścianie: " + spot);
        assertTrue(spot.x() > 5 && spot.x() < 34 && spot.z() > 5 && spot.z() < 34, "w środku hali: " + spot);
    }

    @Test
    void dwaRecykleryDalekoOdSiebieIBezDublowania() {
        Blueprint bp = hall();
        List<AutoRecyclers.Spot> added = AutoRecyclers.ensure(bp, 2);
        assertEquals(2, added.size());
        AutoRecyclers.Spot a = added.get(0);
        AutoRecyclers.Spot b = added.get(1);
        assertTrue(Math.hypot(a.x() - b.x(), a.z() - b.z()) >= 20);
        assertEquals(0, AutoRecyclers.ensure(bp, 2).size(), "druga runda niczego nie dopisuje");
    }

    @Test
    void pustePoleBezScianNieMaMiejsca() {
        Blueprint bp = new Blueprint(20, 5, 20).meta("pole", "Pole", "");
        bp.fill(0, 0, 0, 19, 0, 19, "minecraft:grass_block");
        assertNull(AutoRecyclers.find(bp));
    }
}
