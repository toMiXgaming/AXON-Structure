package pl.axon.structure.world;

import org.bukkit.configuration.ConfigurationSection;
import pl.axon.structure.core.Blueprint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Samo rozstawia recyklery w strukturach z {@code recyklery.struktury} (id struktury → ile recyklerów).
 *
 * <p>Szuka miejsca na parterze, pod dachem, przy ścianie, z wolnym przejściem przed frontem i z dala od
 * skrzyń. Znalezione miejsce trafia do sekcji {@code stanowiska:} pliku struktury, więc każda kopia struktury
 * (także nowo generowana) dostaje recykler. Struktura, która ma już dość recyklerów, zostaje bez zmian.</p>
 */
public final class AutoRecyclers {

    public static final String TYPE = "recykler";

    /** Miejsce recyklera w układzie struktury i kierunek frontu. */
    public record Spot(int x, int y, int z, String facing) {
    }

    private static final String[] FACINGS = {"north", "east", "south", "west"};
    private static final int[][] DIR = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
    private static final String[] NOT_SOLID = {"water", "lava", "short_grass", "tall_grass", "fern", "flower", "sapling", "torch",
            "carpet", "vine", "sign", "button", "rail", "pressure_plate", "bush", "banner", "door",
            "ladder", "fence", "_wall", "pane", "bars", "leaves", "chain", "lantern", "candle", "cobweb",
            "dandelion", "poppy", "tulip", "orchid", "allium", "bluet", "daisy", "lily", "rose", "peony",
            "lilac", "kelp", "seagrass", "mushroom", "dead_bush", "head", "skull", "pot", "lever", "string"};
    private static final int EDGE = 4;
    private static final int CRATE_GAP = 3;
    private static final int RECYCLER_GAP = 20;

    private AutoRecyclers() {
    }

    /** id struktury → docelowa liczba recyklerów; pusta mapa, gdy wyłączone. */
    public static Map<String, Integer> targets(ConfigurationSection config) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (config == null || !config.getBoolean("recyklery.automatycznie", true)) return out;
        ConfigurationSection section = config.getConfigurationSection("recyklery.struktury");
        if (section == null) return out;
        for (String key : section.getKeys(false)) {
            int count = section.getInt(key, 0);
            if (count > 0) out.put(key.toLowerCase(Locale.ROOT), Math.min(count, 4));
        }
        return out;
    }

    /**
     * Dopisuje brakujące recyklery do struktury.
     *
     * @return dopisane miejsca (puste, gdy struktura ma już dość albo nie ma dobrego miejsca)
     */
    public static List<Spot> ensure(Blueprint bp, int wanted) {
        List<Spot> added = new ArrayList<>();
        long have = bp.stations().stream().filter(s -> TYPE.equalsIgnoreCase(s.type())).count();
        for (long i = have; i < wanted; i++) {
            Spot spot = find(bp);
            if (spot == null) break;
            bp.station(spot.x(), spot.y(), spot.z(), spot.facing(), TYPE);
            added.add(spot);
        }
        return added;
    }

    /** Najlepsze wolne miejsce na recykler albo {@code null}. */
    public static Spot find(Blueprint bp) {
        int ground = bp.ground();
        double cx = bp.width() / 2.0;
        double cz = bp.depth() / 2.0;
        Spot best = null;
        double bestScore = Double.MAX_VALUE;
        for (int y = Math.max(1, ground); y <= Math.min(bp.height() - 3, ground + 2); y++) {
            for (int x = EDGE; x < bp.width() - EDGE; x++) {
                for (int z = EDGE; z < bp.depth() - EDGE; z++) {
                    if (!free(bp, x, y, z) || !floor(bp, x, y - 1, z)) continue;
                    String facing = facing(bp, x, y, z);
                    if (facing == null || nearCrate(bp, x, y, z) || nearRecycler(bp, x, y, z)) continue;
                    boolean covered = covered(bp, x, y, z);
                    double dist = Math.hypot(x - cx, z - cz);
                    // pod dachem zawsze przed miejscem na dworze; potem bliżej środka i bliżej parteru
                    double score = (covered ? 0 : 100_000) + dist + (y - ground) * 5;
                    if (score < bestScore) {
                        bestScore = score;
                        best = new Spot(x, y, z, facing);
                    }
                }
            }
        }
        return best;
    }

    /** Front w stronę wolnego przejścia, plecami do ściany. */
    private static String facing(Blueprint bp, int x, int y, int z) {
        for (int i = 0; i < 4; i++) {
            int fx = x + DIR[i][0];
            int fz = z + DIR[i][1];
            int bx = x - DIR[i][0];
            int bz = z - DIR[i][1];
            boolean frontOpen = free(bp, fx, y, fz) && floor(bp, fx, y - 1, fz)
                    && free(bp, fx + DIR[i][0], y, fz + DIR[i][1]);
            boolean wallBehind = solid(bp, bx, y, bz) && solid(bp, bx, y + 1, bz);
            if (frontOpen && wallBehind) return FACINGS[i];
        }
        return null;
    }

    private static boolean free(Blueprint bp, int x, int y, int z) {
        return bp.inBounds(x, y, z) && bp.inBounds(x, y + 1, z) && bp.isAir(x, y, z) && bp.isAir(x, y + 1, z);
    }

    private static boolean floor(Blueprint bp, int x, int y, int z) {
        return solid(bp, x, y, z);
    }

    static boolean solid(Blueprint bp, int x, int y, int z) {
        if (!bp.inBounds(x, y, z) || bp.isAir(x, y, z)) return false;
        String state = bp.get(x, y, z);
        int bracket = state.indexOf('[');
        String id = (bracket < 0 ? state : state.substring(0, bracket)) + "[";
        if (id.equals("minecraft:grass[") || id.equals("minecraft:snow[")) return false;
        for (String word : NOT_SOLID) {
            if (id.contains(word)) return false;
        }
        return true;
    }

    private static boolean covered(Blueprint bp, int x, int y, int z) {
        for (int up = y + 2; up <= Math.min(bp.height() - 1, y + 8); up++) {
            if (solid(bp, x, up, z)) return true;
        }
        return false;
    }

    private static boolean nearCrate(Blueprint bp, int x, int y, int z) {
        for (Blueprint.SpawnPoint point : bp.spawnPoints()) {
            Blueprint.Pos p = point.pos();
            if (Math.abs(p.x() - x) <= CRATE_GAP && Math.abs(p.z() - z) <= CRATE_GAP && Math.abs(p.y() - y) <= 2) {
                return true;
            }
        }
        for (Blueprint.StationSpec station : bp.stations()) {
            Blueprint.Pos p = station.pos();
            if (Math.abs(p.x() - x) <= CRATE_GAP && Math.abs(p.z() - z) <= CRATE_GAP && Math.abs(p.y() - y) <= 2) {
                return true;
            }
        }
        return false;
    }

    private static boolean nearRecycler(Blueprint bp, int x, int y, int z) {
        for (Blueprint.StationSpec station : bp.stations()) {
            if (!TYPE.equalsIgnoreCase(station.type())) continue;
            Blueprint.Pos p = station.pos();
            if (Math.hypot(p.x() - x, p.z() - z) < RECYCLER_GAP) return true;
        }
        return false;
    }
}
