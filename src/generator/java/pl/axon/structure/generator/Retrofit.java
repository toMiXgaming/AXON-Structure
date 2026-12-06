package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Poprawki gotowej struktury po umeblowaniu i postarzeniu (wołane z {@link StructureExporter} po usunięciu
 * barier-sierot):
 * <ul>
 *     <li>modele zbiorcze: rzędy i piętra regałów sklepowych, regałów, lad i ławek stają się jednym modelem
 *     (nośnik w środku, reszta kratek to bariera) – galeria miała ~2 800 encji i dławiła klienta,</li>
 *     <li>jednostka: piętrowe łóżka z dwóch zwykłych łóżek → prycza ({@code axon:lozko_pietrowe}),</li>
 *     <li>szpital: zwykłe łóżka → łóżko szpitalne,</li>
 *     <li>kroplówka (1,75 kratki) dostaje barierę nad sobą,</li>
 *     <li>zajezdnia: lampy pod stropem hali (było 2 źródła światła na całą strukturę).</li>
 * </ul>
 * Oaza (meble.bez-zamiany) zostaje bez zmian.
 */
final class Retrofit {

    /** Nośniki modeli zbiorczych; muszą się zgadzać z meble.bloki w config.yml i z paczką (meble_zbiorcze.py). */
    static final String REGAL_SKLEPOWY_3X2 = "piston";               // axon:regal_sklepowy_3x2
    static final String REGAL_SKLEPOWY_3X1 = "dropper";              // axon:regal_sklepowy_3x1
    static final String REGAL_SKLEPOWY_1X2 = "comparator";           // axon:regal_sklepowy_1x2
    static final String LADA_3 = "repeater";                         // axon:lada_3
    static final String REGAL_3X1 = "soul_campfire";                 // axon:regal_3x1
    static final String REGAL_1X2 = "big_dripleaf";                  // axon:regal_1x2
    static final String LAWKA_3 = "creeper_wall_head";               // axon:lawka_3

    private record Group(String base, String carrier3x2, String carrier3x1, String carrier1x2) {
    }

    private static final List<Group> GROUPS = List.of(
            new Group("bee_nest", REGAL_SKLEPOWY_3X2, REGAL_SKLEPOWY_3X1, REGAL_SKLEPOWY_1X2),
            new Group("jack_o_lantern", null, LADA_3, null),
            new Group("bookshelf", null, REGAL_3X1, REGAL_1X2),
            new Group(Furniture.LAWKA, null, LAWKA_3, null));

    private Retrofit() {
    }

    static void apply(String id, Blueprint bp) {
        if (id.equals("oaza")) {
            return;
        }
        drips(bp);
        if (id.equals("jednostka")) {
            beds(bp, Furniture.PRYCZA, true);
        } else if (id.equals("zaklad-karny")) {
            beds(bp, Furniture.PRYCZA, true);
        } else if (id.equals("szpital")) {
            beds(bp, Furniture.LOZKO_SZPITALNE, false);
        }
        if (id.equals("zajezdnia")) {
            lights(bp, 6);
        }
        for (Group g : GROUPS) {
            merge(bp, g);
        }
    }

    static String name(String state) {
        String n = state.replace("minecraft:", "");
        int i = n.indexOf('[');
        return i < 0 ? n : n.substring(0, i);
    }

    static String facing(String state) {
        int i = state.indexOf("facing=");
        if (i < 0) {
            return null;
        }
        int end = i + 7;
        while (end < state.length() && Character.isLetter(state.charAt(end))) {
            end++;
        }
        return state.substring(i + 7, end);
    }

    /** Kroplówka ma 28 px wysokości: bariera nad nią, żeby nie dało się przejść przez stojak. */
    private static void drips(Blueprint bp) {
        for (Blueprint.Pos p : new ArrayList<>(bp.blocks().keySet())) {
            if (name(bp.get(p.x(), p.y(), p.z())).equals("brewing_stand") && bp.isAir(p.x(), p.y() + 1, p.z())) {
                bp.set(p.x(), p.y() + 1, p.z(), "barrier");
            }
        }
    }

    /**
     * Zwykłe łóżka → mebel z paczki stojący na wezgłowiu (nogi znikają). {@code bunk}: łóżko na łóżku to jedna
     * prycza (górne łóżko → bariera), pojedyncze łóżko dostaje barierę nad sobą, bez miejsca zostaje łóżkiem.
     */
    private static void beds(Blueprint bp, String carrier, boolean bunk) {
        List<Blueprint.Pos> heads = new ArrayList<>();
        for (Map.Entry<Blueprint.Pos, String> e : bp.blocks().entrySet()) {
            if (name(e.getValue()).endsWith("_bed") && e.getValue().contains("part=head")) {
                heads.add(e.getKey());
            }
        }
        heads.sort(Comparator.comparingInt(Blueprint.Pos::y));
        Set<Blueprint.Pos> done = new HashSet<>();
        for (Blueprint.Pos p : heads) {
            if (done.contains(p) || nearResident(bp, p)) {
                continue; // łóżko NPC zostaje prawdziwym łóżkiem: AxonNPC2 kładzie mieszkańców tylko do łóżek
            }
            String state = bp.get(p.x(), p.y(), p.z());
            String f = facing(state);
            int fx = -Furniture.dx(f);
            int fz = -Furniture.dz(f);
            String above = bp.get(p.x(), p.y() + 1, p.z());
            boolean stacked = name(above).endsWith("_bed") && above.contains("part=head");
            if (bunk) {
                if (stacked) {
                    done.add(new Blueprint.Pos(p.x(), p.y() + 1, p.z()));
                    clearFoot(bp, p.x() + fx, p.y() + 1, p.z() + fz);
                    bp.set(p.x(), p.y() + 1, p.z(), "barrier");
                } else if (bp.isAir(p.x(), p.y() + 1, p.z())) {
                    bp.set(p.x(), p.y() + 1, p.z(), "barrier");
                } else {
                    continue;
                }
            }
            clearFoot(bp, p.x() + fx, p.y(), p.z() + fz);
            // wezgłowie modelu jest z tyłu (-z), więc przodem od ściany, przy której stało wezgłowie łóżka
            bp.set(p.x(), p.y(), p.z(), Furniture.model(carrier, Furniture.opposite(f)));
        }
    }

    /** Czy w promieniu 16 kratek (±2 w pionie) jest punkt NPC – wtedy łóżko jest do spania, nie na model. */
    private static boolean nearResident(Blueprint bp, Blueprint.Pos bed) {
        for (Blueprint.SpawnPoint sp : bp.spawnPoints()) {
            Blueprint.Pos p = sp.pos();
            if (sp.pool().startsWith("npc-") && Math.abs(p.x() - bed.x()) <= 16 && Math.abs(p.z() - bed.z()) <= 16
                    && Math.abs(p.y() - bed.y()) <= 2) {
                return true;
            }
        }
        return false;
    }

    private static void clearFoot(Blueprint bp, int x, int y, int z) {
        if (name(bp.get(x, y, z)).endsWith("_bed")) {
            bp.set(x, y, z, Blueprint.AIR);
        }
    }

    /**
     * Lampy wiszące pod stropem w krytych halach, w siatce co {@code spacing} kratek, tylko tam, gdzie w
     * promieniu {@code spacing} nie ma innego światła, a pod lampą są co najmniej 3 kratki pustego.
     */
    private static void lights(Blueprint bp, int spacing) {
        List<Blueprint.Pos> lights = new ArrayList<>();
        for (Map.Entry<Blueprint.Pos, String> e : bp.blocks().entrySet()) {
            String n = name(e.getValue());
            if (n.contains("lantern") || n.contains("torch") || n.contains("lamp") || n.equals("glowstone")
                    || n.equals("sea_lantern") || n.contains("froglight")) {
                lights.add(e.getKey());
            }
        }
        for (int x = 2; x < bp.width() - 2; x += spacing) {
            for (int z = 2; z < bp.depth() - 2; z += spacing) {
                for (int y = bp.height() - 2; y > bp.ground() + 3; y--) {
                    if (!bp.isAir(x, y, z) || !ceiling(bp.get(x, y + 1, z))) {
                        continue;
                    }
                    if (!bp.isAir(x, y - 1, z) || !bp.isAir(x, y - 2, z)) {
                        break;
                    }
                    final int lx = x;
                    final int ly = y;
                    final int lz = z;
                    boolean lit = lights.stream().anyMatch(l -> Math.abs(l.x() - lx) < spacing
                            && Math.abs(l.z() - lz) < spacing && Math.abs(l.y() - ly) < 6);
                    boolean floor = false;
                    for (int d = 3; d <= 20 && y - d >= 0; d++) {
                        if (!bp.isAir(x, y - d, z)) {
                            floor = Weathering.isFullBlock(bp.get(x, y - d, z));
                            break;
                        }
                    }
                    if (!lit && floor) {
                        bp.set(x, y, z, "lantern[hanging=true,waterlogged=false]");
                        lights.add(new Blueprint.Pos(x, y, z));
                    }
                    break;
                }
            }
        }
    }

    /** Strop, pod którym można powiesić lampę: pełny blok, belka, schodek albo płyta (nie szyba, krata, liście). */
    private static boolean ceiling(String state) {
        String n = name(state);
        if (n.equals("air") || n.contains("glass") || n.contains("pane") || n.contains("bars") || n.contains("leaves")
                || n.contains("chain") || n.contains("lantern") || n.contains("fence") || n.contains("rail")
                || n.contains("carpet") || n.contains("barrier") || n.contains("water")) {
            return false;
        }
        return Weathering.isFullBlock(state) || n.contains("stairs") || n.contains("slab") || n.contains("planks")
                || n.contains("log") || n.contains("wood");
    }

    /**
     * Łączy sąsiednie meble jednego rodzaju i kierunku: trzy obok siebie (wzdłuż frontu) i/lub dwa jeden na
     * drugim w jeden model. Rząd jest prostopadły do kierunku mebla, więc model 3-kratkowy jest symetryczny
     * względem nośnika w środku i obrót go nie psuje.
     */
    private static void merge(Blueprint bp, Group g) {
        List<Blueprint.Pos> cells = new ArrayList<>();
        for (Map.Entry<Blueprint.Pos, String> e : bp.blocks().entrySet()) {
            if (name(e.getValue()).equals(g.base())) {
                cells.add(e.getKey());
            }
        }
        cells.sort(Comparator.comparingInt(Blueprint.Pos::y).thenComparingInt(Blueprint.Pos::x)
                .thenComparingInt(Blueprint.Pos::z));
        Set<Blueprint.Pos> used = new HashSet<>();
        for (Blueprint.Pos p : cells) {
            if (used.contains(p)) {
                continue;
            }
            // regał (bookshelf) nie ma kierunku: plugin stawia go zawsze przodem na południe, rząd idzie wzdłuż x
            String f = facing(bp.get(p.x(), p.y(), p.z()));
            if (f == null) {
                f = "south";
            }
            int ax = f.equals("north") || f.equals("south") ? 1 : 0;
            int az = 1 - ax;
            boolean row = same(bp, g, used, p.x() + ax, p.y(), p.z() + az, f)
                    && same(bp, g, used, p.x() + 2 * ax, p.y(), p.z() + 2 * az, f);
            if (row && (g.carrier3x2() != null || g.carrier3x1() != null)) {
                boolean tall = g.carrier3x2() != null;
                for (int k = 0; k < 3 && tall; k++) {
                    tall = same(bp, g, used, p.x() + k * ax, p.y() + 1, p.z() + k * az, f);
                }
                if (tall || g.carrier3x1() != null) {
                    for (int k = 0; k < 3; k++) {
                        claim(bp, used, p.x() + k * ax, p.y(), p.z() + k * az);
                        if (tall) {
                            claim(bp, used, p.x() + k * ax, p.y() + 1, p.z() + k * az);
                        }
                    }
                    bp.set(p.x() + ax, p.y(), p.z() + az, Furniture.model(tall ? g.carrier3x2() : g.carrier3x1(), f));
                    fixState(bp, p.x() + ax, p.y(), p.z() + az, f);
                    continue;
                }
            }
            if (g.carrier1x2() != null && same(bp, g, used, p.x(), p.y() + 1, p.z(), f)) {
                claim(bp, used, p.x(), p.y(), p.z());
                claim(bp, used, p.x(), p.y() + 1, p.z());
                bp.set(p.x(), p.y(), p.z(), Furniture.model(g.carrier1x2(), f));
                fixState(bp, p.x(), p.y(), p.z(), f);
            }
        }
    }

    private static boolean same(Blueprint bp, Group g, Set<Blueprint.Pos> used, int x, int y, int z, String f) {
        String s = bp.get(x, y, z);
        String sf = facing(s);
        return name(s).equals(g.base()) && f.equals(sf == null ? "south" : sf) && !used.contains(new Blueprint.Pos(x, y, z));
    }

    private static void claim(Blueprint bp, Set<Blueprint.Pos> used, int x, int y, int z) {
        used.add(new Blueprint.Pos(x, y, z));
        bp.set(x, y, z, "barrier");
    }

    /** Pełny stan nośnika (Paper odrzuca niektóre bloki bez wszystkich właściwości tylko w starych wersjach). */
    private static void fixState(Blueprint bp, int x, int y, int z, String f) {
        String n = name(bp.get(x, y, z));
        String state = switch (n) {
            case "piston" -> "piston[extended=false,facing=" + f + "]";
            case "dropper" -> "dropper[facing=" + f + ",triggered=false]";
            case "comparator" -> "comparator[facing=" + f + ",mode=compare,powered=false]";
            case "repeater" -> "repeater[delay=1,facing=" + f + ",locked=false,powered=false]";
            case "soul_campfire" -> "soul_campfire[facing=" + f + ",lit=false,signal_fire=false,waterlogged=false]";
            case "big_dripleaf" -> "big_dripleaf[facing=" + f + ",tilt=none,waterlogged=false]";
            case "creeper_wall_head" -> "creeper_wall_head[facing=" + f + ",powered=false]";
            default -> null;
        };
        if (state != null) {
            bp.set(x, y, z, state);
        }
    }
}
