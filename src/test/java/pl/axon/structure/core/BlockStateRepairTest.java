package pl.axon.structure.core;

import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BlockStateRepairTest {

    private static final Set<String> VALID = Set.of(
            "minecraft:composter", "minecraft:composter[level=3]", "minecraft:lodestone",
            "minecraft:stone_stairs", "minecraft:stone_stairs[facing=south]",
            "minecraft:stone_stairs[facing=south,half=bottom]",
            "minecraft:stone_stairs[facing=south,half=bottom,shape=straight]",
            "minecraft:stone_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]");

    @Test
    void facingIsDroppedFromBlocksWithoutIt() {
        assertEquals("minecraft:composter", BlockStateRepair.repair("minecraft:composter[facing=south]", VALID::contains));
        assertEquals("minecraft:lodestone", BlockStateRepair.repair("minecraft:lodestone[facing=north]", VALID::contains));
        assertEquals("minecraft:composter[level=3]",
                BlockStateRepair.repair("minecraft:composter[facing=west,level=3]", VALID::contains));
    }

    @Test
    void smoothStoneStairsBecomeStoneStairs() {
        assertEquals("minecraft:stone_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]",
                BlockStateRepair.repair(
                        "minecraft:smooth_stone_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]",
                        VALID::contains));
    }

    @Test
    void unknownBlockGivesNull() {
        assertNull(BlockStateRepair.repair("minecraft:nope[facing=north]", VALID::contains));
        assertNull(BlockStateRepair.repair(null, VALID::contains));
    }
}
