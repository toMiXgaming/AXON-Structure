package pl.axon.structure.loot;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

/**
 * Krótsze odnawianie lootu przy dużej liczbie graczy online ({@code odnawianie-przy-graczach}).
 * Przy 35+ graczach skrzynie wracają np. o 35% szybciej, przy 50+ o 45%: więcej graczy to więcej
 * rywalizacji o te same skrzynie, więc loot wraca częściej.
 */
public final class RespawnScaling {

    /** Próg: od tylu graczy online czas odnowienia jest krótszy o {@code percent} procent. */
    public record Step(int players, int percent) {
    }

    private static volatile List<Step> steps = List.of();
    private static volatile IntSupplier online = () -> 0;

    private RespawnScaling() {
    }

    public static void configure(ConfigurationSection config, IntSupplier onlinePlayers) {
        steps = parse(config);
        online = onlinePlayers;
    }

    static List<Step> parse(ConfigurationSection config) {
        if (config == null || !config.getBoolean("odnawianie-przy-graczach.wlaczone", true)) {
            return List.of();
        }
        List<Step> out = new ArrayList<>();
        for (Map<?, ?> row : config.getMapList("odnawianie-przy-graczach.progi")) {
            try {
                int players = Integer.parseInt(String.valueOf(row.get("od-graczy")).trim());
                int percent = Integer.parseInt(String.valueOf(row.get("krocej-o-procent")).trim());
                if (players > 0) out.add(new Step(players, Math.max(0, Math.min(90, percent))));
            } catch (NumberFormatException ignored) {
                // zły wpis pomijamy
            }
        }
        out.sort(Comparator.comparingInt(Step::players));
        return List.copyOf(out);
    }

    /** Procent skrócenia dla danej liczby graczy (najwyższy osiągnięty próg). */
    static int percentFor(List<Step> steps, int players) {
        int percent = 0;
        for (Step step : steps) {
            if (players >= step.players()) percent = step.percent();
        }
        return percent;
    }

    static long scale(long millis, List<Step> steps, int players) {
        int percent = percentFor(steps, players);
        if (percent <= 0 || millis <= 0 || millis == Long.MAX_VALUE) return millis;
        return Math.max(1000L, Math.round(millis * (100 - percent) / 100.0));
    }

    /** Czas odnowienia skrócony według liczby graczy online teraz. */
    public static long scale(long millis) {
        return scale(millis, steps, online.getAsInt());
    }
}
