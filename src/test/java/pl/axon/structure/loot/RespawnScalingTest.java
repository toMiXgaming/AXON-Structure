package pl.axon.structure.loot;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RespawnScalingTest {

    private static List<RespawnScaling.Step> bundled() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        try (var in = RespawnScalingTest.class.getResourceAsStream("/config.yml")) {
            config.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return RespawnScaling.parse(config);
    }

    @Test
    void progiZDomyslnegoConfigu() throws Exception {
        List<RespawnScaling.Step> steps = bundled();
        long tenMin = 600_000L;
        assertEquals(tenMin, RespawnScaling.scale(tenMin, steps, 10));
        assertEquals(tenMin, RespawnScaling.scale(tenMin, steps, 34));
        assertEquals(390_000L, RespawnScaling.scale(tenMin, steps, 35));
        assertEquals(330_000L, RespawnScaling.scale(tenMin, steps, 50));
        assertEquals(270_000L, RespawnScaling.scale(tenMin, steps, 65));
        assertEquals(240_000L, RespawnScaling.scale(tenMin, steps, 120));
    }

    @Test
    void wylaczoneNicNieZmienia() throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("odnawianie-przy-graczach:\n  wlaczone: false\n  progi:\n"
                + "    - {od-graczy: 1, krocej-o-procent: 50}\n");
        assertEquals(600_000L, RespawnScaling.scale(600_000L, RespawnScaling.parse(config), 60));
    }

    @Test
    void czekanieBezKoncaZostaje() {
        assertEquals(Long.MAX_VALUE, RespawnScaling.scale(Long.MAX_VALUE,
                List.of(new RespawnScaling.Step(1, 50)), 60));
    }
}
