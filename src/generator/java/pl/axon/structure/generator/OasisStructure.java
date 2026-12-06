package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Oaza „Świt” – okrągła, zadbana osada handlowa za palisadą. To jedyne miejsce na mapie bez przemocy: PvP jest
 * wyłączone ({@code strefa: bezpieczna}), strażnicy pilnują muru, a gracze handlują na targu w środku.
 * <p>
 * Struktura ma {@code grunt: 6} (piwniczka baru). W kodzie wysokości liczone są od gruntu (y = 0 to powierzchnia).
 * Środek koła to (74.5, 69.5).
 * <pre>
 *  mur        palisada z łatami z blachy na promieniu 65-66.6 (y 1-4, zęby y 5), chodnik y 3 na 63.5-65,
 *             bramy x 72-77 na północy i południu, pomosty bramne z budką (północ), bastiony z budkami
 *             na wschodzie i zachodzie, cztery wieże na przekątnych (kabina y 9 z pryczą)
 *  wartownie  x 62-68 / z 11-16 i z 123-128 (po dwa łóżka)
 *  północ     depozyt x 48-62 / z 20-32, radiostacja z masztem x 30-42 / z 28-40,
 *             Bar Pod Kanistrem x 84-106 / z 20-34 z kuchnią i piwniczką, noclegownia x 20-44 / z 45-60 (2 piętra)
 *  środek     targ (promień 15): studnia, 8 straganów (punkt-handel), tablica zleceń, kiosk-sklep x 84-90 / z 51-57
 *  wschód     świetlica ze sceną x 100-126 / z 40-60 (bar, stoły do gry, automaty, ławki, scena)
 *  południe   lazaret x 88-102 / z 80-94, warsztat z Żukiem x 108-124 / z 76-97, lądowisko (106, 106),
 *             sad x 80-96 / z 98-120, kaplica x 58-70 / z 106-120, plac z ogniskiem x 46-58 / z 78-92
 *  zachód     ogrody z chatką x 22-44 / z 76-98, szklarnia x 32-46 / z 100-110, zagrody x 48-56 / z 98-116
 * </pre>
 */
public final class OasisStructure implements StructureDefinition {

    private static final int WIDTH = 150;
    private static final int DEPTH = 140;
    private static final int G = 6;
    private static final int HEIGHT = G + 30;

    private static final double CX = 74.5;
    private static final double CZ = 69.5;
    /** Chodnik po wewnętrznej stronie muru. */
    private static final double WALK_IN = 63.5;
    private static final double WALL_IN = 65.0;
    private static final double WALL_OUT = 66.6;
    private static final double PLAZA = 15.0;

    @Override
    public String id() {
        return "oaza";
    }

    @Override
    public String displayName() {
        return "Oaza Świt";
    }

    @Override
    public String description() {
        return "Bezpieczna, okrągła osada za palisadą: targ ze stanowiskami wymiany, sklep, depozyt, bar z piwniczką, "
                + "świetlica ze sceną i automatami, radiostacja, lazaret, noclegownia i ogrody – bez PvP";
    }

    @Override
    public Blueprint build(Random random) {
        Blueprint bp = new Builder(random).build();
        pl.axon.structure.core.Traits t = bp.traits();
        // bezpieczna baza w środku mapy (README: oaza – strefa: srodek)
        return bp.traits(new pl.axon.structure.core.Traits(t.entrances(), t.mapAllowed(), t.sizeClass(),
                java.util.Set.of("srodek"), t.climates(), t.safe(), t.tags()));
    }

    private static final class Builder {

        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;

        private final Palette grass;
        private final Palette rock;
        private final Palette road;
        private final Palette paving;
        private final Palette palisade;
        private final Palette sheet;
        private final Palette plaster;
        private final Palette brick;
        private final Palette wood;
        private final Palette white;
        private final Palette stone;

        /** Znaczniki NPC stawiane na końcu, żeby nie przesuwały losowania wystroju. */
        private final List<Runnable> residents = new ArrayList<>();

        Builder(Random rnd) {
            this.rnd = rnd;
            f = new Furniture(bp, G, rnd).vanilla();
            grass = new Palette(rnd).add("grass_block", 16).add("coarse_dirt", 1).add("podzol", 1);
            rock = new Palette(rnd).add("stone", 30).add("andesite", 2).add("tuff", 1);
            road = new Palette(rnd).add("dirt_path", 7).add("gravel", 2).add("coarse_dirt", 1);
            paving = new Palette(rnd).add("stone_bricks", 6).add("polished_andesite", 3).add("smooth_stone", 2)
                    .add("andesite", 1);
            palisade = new Palette(rnd).add("spruce_log[axis=y]", 8).add("stripped_spruce_log[axis=y]", 2)
                    .add("dark_oak_log[axis=y]", 1);
            sheet = new Palette(rnd).add("iron_block", 4).add("light_gray_concrete", 2).add("waxed_cut_copper", 1)
                    .add("waxed_exposed_cut_copper", 1);
            plaster = new Palette(rnd).add("light_gray_concrete", 6).add("white_terracotta", 3).add("smooth_stone", 1);
            brick = new Palette(rnd).add("bricks", 12).add("terracotta", 1).add("mud_bricks", 1);
            wood = new Palette(rnd).add("spruce_planks", 8).add("stripped_spruce_log[axis=y]", 1);
            white = new Palette(rnd).add("white_concrete", 6).add("white_terracotta", 2).add("light_gray_concrete", 1);
            stone = new Palette(rnd).add("stone_bricks", 6).add("andesite", 1).add("polished_andesite", 1);
        }

        Blueprint build() {
            bp.ground(G);
            bp.safeZone(true);
            terrain();
            roads();
            plaza();
            wall();
            gates();
            decks();
            tower(28, 23);
            tower(121, 23);
            tower(28, 116);
            tower(121, 116);
            guardhouse(13);
            guardhouse(126);
            depot();
            radio();
            dorm();
            bar();
            hall();
            kiosk();
            market();
            infirmary();
            workshop();
            helipad();
            orchard();
            chapel();
            gardens();
            greenhouse();
            pens();
            bonfire();
            paths();
            greenery();
            outside();
            strays();
            npcs();
            residents.forEach(Runnable::run);
            weeds();
            connect();
            return bp;
        }

        // ------------------------------------------------------------------ narzędzia (y względem gruntu)

        private void set(int x, int y, int z, String state) {
            bp.set(x, y + G, z, state);
        }

        private String get(int x, int y, int z) {
            return bp.get(x, y + G, z);
        }

        private boolean air(int x, int y, int z) {
            return bp.isAir(x, y + G, z);
        }

        private void fill(int x1, int y1, int z1, int x2, int y2, int z2, String state) {
            bp.fill(x1, y1 + G, z1, x2, y2 + G, z2, state);
        }

        private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Palette palette) {
            bp.fill(x1, y1 + G, z1, x2, y2 + G, z2, palette);
        }

        private boolean chance(double p) {
            return rnd.nextDouble() < p;
        }

        private String pick(String... states) {
            return states[rnd.nextInt(states.length)];
        }

        private static double r(int x, int z) {
            return Math.hypot(x - CX, z - CZ);
        }

        private void marker(int x, int y, int z, String facing, String pool) {
            if (pool.startsWith("npc-")) {
                residents.add(() -> bp.crate(x, y + G, z, facing, pool));
                return;
            }
            bp.crate(x, y + G, z, facing, pool);
        }

        /** Punkt w bloku lady / maszyny: znacznik, a w nim widoczny blok. */
        private void counterMarker(int x, int y, int z, String facing, String pool, String block) {
            bp.crate(x, y + G, z, facing, pool);
            set(x, y, z, block);
        }

        private void sign(int x, int y, int z, String facing, String... lines) {
            bp.sign(x, y + G, z, "spruce_wall_sign[facing=" + facing + ",waterlogged=false]", lines);
        }

        private void post(int x, int y, int z, int rotation, String... lines) {
            bp.sign(x, y + G, z, "spruce_sign[rotation=" + rotation + ",waterlogged=false]", lines);
        }

        private void door(int x, int y, int z, String type, String facing, String hinge, boolean open) {
            String props = "facing=" + facing + ",hinge=" + hinge + ",open=" + open + ",powered=false";
            set(x, y, z, type + "[half=lower," + props + "]");
            set(x, y + 1, z, type + "[half=upper," + props + "]");
        }

        private void doubleDoor(int x, int y, int z, String facing) {
            Furniture.doubleDoor(this::door, x, y, z, "spruce_door", facing, false);
        }

        private static String stairs(String material, String facing) {
            return material + "_stairs[facing=" + facing + ",half=bottom,shape=straight,waterlogged=false]";
        }

        private static String slab(String material, String type) {
            return material + "_slab[type=" + type + ",waterlogged=false]";
        }

        private static String lantern() {
            return "lantern[hanging=false,waterlogged=false]";
        }

        private static String hanging() {
            return "lantern[hanging=true,waterlogged=false]";
        }

        private static String ladder(String facing) {
            return "ladder[facing=" + facing + ",waterlogged=false]";
        }

        private static String barrel(String facing) {
            return "barrel[facing=" + facing + ",open=false]";
        }

        private static String gate(String facing, boolean open) {
            return "spruce_fence_gate[facing=" + facing + ",in_wall=false,open=" + open + ",powered=false]";
        }

        private String flower() {
            return pick("poppy", "dandelion", "cornflower", "oxeye_daisy", "azure_bluet", "allium", "red_tulip",
                    "white_tulip", "lily_of_the_valley");
        }

        private String flowerPot() {
            return pick("potted_red_tulip", "potted_cornflower", "potted_fern", "potted_dandelion", "potted_poppy",
                    "potted_oxeye_daisy", "potted_azure_bluet", "potted_allium");
        }

        private void bed(int x, int y, int z, String facing) {
            f.bed(x, y, z, facing, pick("red", "blue", "green", "yellow", "light_blue", "orange", "brown", "cyan"));
        }

        /** Okno po remoncie: zwykle nowa szyba, czasem jeszcze deski. */
        private String window() {
            double v = rnd.nextDouble();
            if (v < 0.78) {
                return "glass_pane";
            }
            if (v < 0.92) {
                return "light_gray_stained_glass_pane";
            }
            return "spruce_planks";
        }

        private void windowsX(int z, int x1, int x2, int step, int... ys) {
            for (int x = x1; x <= x2; x += step) {
                String w = window();
                for (int y : ys) {
                    set(x, y, z, w);
                }
            }
        }

        private void windowsZ(int x, int z1, int z2, int step, int... ys) {
            for (int z = z1; z <= z2; z += step) {
                String w = window();
                for (int y : ys) {
                    set(x, y, z, w);
                }
            }
        }

        /** Budynek: fundament i posadzka na y 0, ściany y 1..h, wnętrze puste. */
        private void box(int x1, int z1, int x2, int z2, int h, Palette walls, Palette floor) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    if (edge) {
                        set(x, 0, z, "stone_bricks");
                        fill(x, 1, z, x, h, z, walls);
                    } else {
                        set(x, 0, z, floor.next());
                        fill(x, 1, z, x, h, z, "air");
                    }
                }
            }
        }

        /** Płaski dach z attyką i kilkoma panelami słonecznymi. */
        private void flatRoof(int x1, int z1, int x2, int z2, int y, boolean solar) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    set(x, y, z, chance(0.9) ? "smooth_stone" : "light_gray_concrete");
                    if (x == x1 || x == x2 || z == z1 || z == z2) {
                        set(x, y + 1, z, slab("stone_brick", "bottom"));
                    }
                }
            }
            if (solar) {
                for (int x = x1 + 2; x <= (x1 + x2) / 2; x++) {
                    for (int z = z1 + 2; z <= z2 - 2; z += 3) {
                        set(x, y + 1, z, "daylight_detector[inverted=false,power=0]");
                    }
                }
            }
        }

        /** Dach dwuspadowy z kalenicą wzdłuż x; szczyty na x1 i x2 zamurowane. */
        private void gableX(int x1, int z1, int x2, int z2, int y0, String mat, Palette gable) {
            for (int k = 0; z1 + k <= z2 - k; k++) {
                int y = y0 + k;
                for (int x = x1 - 1; x <= x2 + 1; x++) {
                    if (z1 + k == z2 - k) {
                        set(x, y, z1 + k, slab(mat, "bottom"));
                    } else {
                        set(x, y, z1 + k, stairs(mat, "south"));
                        set(x, y, z2 - k, stairs(mat, "north"));
                    }
                }
                for (int z = z1 + k + 1; z <= z2 - k - 1; z++) {
                    set(x1, y, z, gable.next());
                    set(x2, y, z, gable.next());
                }
            }
        }

        /** Dach dwuspadowy z kalenicą wzdłuż z; szczyty na z1 i z2 zamurowane. */
        private void gableZ(int x1, int z1, int x2, int z2, int y0, String mat, Palette gable) {
            for (int k = 0; x1 + k <= x2 - k; k++) {
                int y = y0 + k;
                for (int z = z1 - 1; z <= z2 + 1; z++) {
                    if (x1 + k == x2 - k) {
                        set(x1 + k, y, z, slab(mat, "bottom"));
                    } else {
                        set(x1 + k, y, z, stairs(mat, "east"));
                        set(x2 - k, y, z, stairs(mat, "west"));
                    }
                }
                for (int x = x1 + k + 1; x <= x2 - k - 1; x++) {
                    set(x, y, z1, gable.next());
                    set(x, y, z2, gable.next());
                }
            }
        }

        /**
         * Bieg schodów: {@code n} stopni w górę w stronę {@code dir}, pierwszy w (x, y, z), {@code width} kratek
         * szerokości (w prawo od kierunku x/z rosnącego). Nad stopniami trzy kratki luzu, pod nimi podmurówka
         * od {@code base}.
         */
        private void flight(int x, int y, int z, int n, String dir, int width, int base, String mat, String support) {
            int dx = Furniture.dx(dir);
            int dz = Furniture.dz(dir);
            int wx = dz != 0 ? 1 : 0;
            int wz = dx != 0 ? 1 : 0;
            for (int k = 0; k < n; k++) {
                for (int w = 0; w < width; w++) {
                    int px = x + dx * k + wx * w;
                    int pz = z + dz * k + wz * w;
                    int py = y + k;
                    fill(px, py + 1, pz, px, py + 3, pz, "air");
                    if (py - 1 >= base) {
                        fill(px, base, pz, px, py - 1, pz, support);
                    }
                    set(px, py, pz, stairs(mat, dir));
                }
            }
        }

        private void lampPost(int x, int z) {
            set(x, 1, z, "stone_bricks");
            fill(x, 2, z, x, 3, z, "spruce_fence");
            set(x, 4, z, lantern());
        }

        private void tree(int x, int z, String kind) {
            int trunk = 4 + rnd.nextInt(2);
            for (int y = 1; y <= trunk; y++) {
                set(x, y, z, kind + "_log[axis=y]");
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int y = trunk - 1; y <= trunk + 1; y++) {
                        int rr = y > trunk ? 1 : 2;
                        if (Math.abs(dx) <= rr && Math.abs(dz) <= rr && !(Math.abs(dx) == 2 && Math.abs(dz) == 2)
                                && air(x + dx, y, z + dz)) {
                            set(x + dx, y, z + dz, kind + "_leaves[distance=1,persistent=true,waterlogged=false]");
                        }
                    }
                }
            }
        }

        /** Model pojazdu z paczki ({@code axon:wrak_*}), kołami na posadzce y, bariery w obrysie. */
        private void vehicle(int x, int y, int z, boolean alongX, String id) {
            pl.axon.structure.vehicle.VehicleModel m = pl.axon.structure.vehicle.VehicleModel.byId(id);
            int hx = (int) Math.floor((alongX ? m.length() : m.width()) / 2.0 + 1e-9);
            int hz = (int) Math.floor((alongX ? m.width() : m.length()) / 2.0 + 1e-9);
            int layers = Math.max(1, (int) Math.round(m.height()));
            for (int dy = 0; dy < layers; dy++) {
                for (int dx = -hx; dx <= hx; dx++) {
                    for (int dz = -hz; dz <= hz; dz++) {
                        if (air(x + dx, y + dy, z + dz)) {
                            set(x + dx, y + dy, z + dz, "barrier");
                        }
                    }
                }
            }
            float yaw = alongX ? (chance(0.5) ? 90f : 270f) : (chance(0.5) ? 0f : 180f);
            bp.prop(new Blueprint.PropSpec(x + 0.5, G + y + m.centerHeight(), z + 0.5, "axon:" + id, (float) m.scale(), yaw));
        }

        /** Ścieżka na trawie (nie rusza bruku ani budynków). */
        private void path(int x1, int z1, int x2, int z2) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    String s = get(x, 0, z);
                    if ((s.endsWith("grass_block") || s.endsWith("coarse_dirt") || s.endsWith("podzol"))
                            && air(x, 1, z)) {
                        set(x, 0, z, road.next());
                    } else if ((s.endsWith("grass_block") || s.endsWith("podzol")) && !air(x, 1, z)
                            && (get(x, 1, z).contains("grass") || get(x, 1, z).contains("fern"))) {
                        set(x, 1, z, "air");
                        set(x, 0, z, road.next());
                    }
                }
            }
        }

        // ------------------------------------------------------------------ teren, drogi, targ

        private void terrain() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    fill(x, -G, z, x, -4, z, rock);
                    fill(x, -3, z, x, -1, z, "dirt");
                    set(x, 0, z, grass.next());
                }
            }
        }

        private void roads() {
            for (int z = 0; z < DEPTH; z++) {
                for (int x = 73; x <= 76; x++) {
                    set(x, 0, z, road.next());
                }
            }
            for (int x = 12; x <= 137; x++) {
                for (int z = 68; z <= 71; z++) {
                    set(x, 0, z, road.next());
                }
            }
        }

        private void plaza() {
            for (int x = 55; x <= 95; x++) {
                for (int z = 50; z <= 90; z++) {
                    double d = r(x, z);
                    if (d <= PLAZA) {
                        set(x, 0, z, paving.next());
                    } else if (d <= PLAZA + 0.9) {
                        set(x, 0, z, "polished_andesite");
                    }
                }
            }
            // studnia z daszkiem
            for (int x = 73; x <= 76; x++) {
                for (int z = 68; z <= 71; z++) {
                    boolean edge = x == 73 || x == 76 || z == 68 || z == 71;
                    if (edge) {
                        set(x, 0, z, "stone_bricks");
                        set(x, 1, z, "stone_bricks");
                    } else {
                        fill(x, -4, z, x, -4, z, "stone_bricks");
                        fill(x, -3, z, x, 0, z, "water[level=0]");
                    }
                }
            }
            fill(72, -4, 67, 77, -1, 67, "stone_bricks");
            fill(72, -4, 72, 77, -1, 72, "stone_bricks");
            fill(72, -4, 67, 72, -1, 72, "stone_bricks");
            fill(77, -4, 67, 77, -1, 72, "stone_bricks");
            fill(73, -4, 68, 76, -1, 68, "stone_bricks");
            fill(73, -4, 71, 76, -1, 71, "stone_bricks");
            fill(73, -4, 68, 73, -1, 71, "stone_bricks");
            fill(76, -4, 68, 76, -1, 71, "stone_bricks");
            for (int[] c : new int[][]{{73, 68}, {76, 68}, {73, 71}, {76, 71}}) {
                fill(c[0], 2, c[1], c[0], 3, c[1], "spruce_fence");
            }
            fill(72, 4, 67, 77, 4, 72, slab("spruce", "bottom"));
            fill(73, 4, 68, 76, 4, 71, "spruce_planks");
            set(74, 3, 69, "chain[axis=y,waterlogged=false]");
            set(75, 3, 70, hanging());
        }

        // ------------------------------------------------------------------ mur, bramy, pomosty, wieże

        private void wall() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    double d = r(x, z);
                    if (d >= WALL_IN && d < WALL_OUT) {
                        double a = Math.atan2(z - CZ, x - CX) + Math.PI;
                        int sector = (int) Math.floor(a * 66 / 7.0);
                        boolean patch = sector % 5 == 2;
                        set(x, 0, z, "cobblestone");
                        fill(x, 1, z, x, 4, z, patch ? sheet : palisade);
                        if ((x + z) % 2 == 0) {
                            set(x, 5, z, patch ? "iron_bars" : "spruce_fence");
                        }
                    } else if (d >= WALK_IN && d < WALL_IN) {
                        set(x, 3, z, chance(0.85) ? "spruce_planks" : slab("spruce", "top"));
                        if (Math.floorMod(x * 3 + z * 7, 11) == 0) {
                            fill(x, 1, z, x, 2, z, "spruce_log[axis=y]");
                        }
                    }
                }
            }
        }

        /** Bramy x 72-77: przejazd y 1-2 pod chodnikiem, kamienne słupy, tablice od zewnątrz i od środka. */
        private void gates() {
            for (boolean north : new boolean[]{true, false}) {
                int outer = -1;
                int inner = -1;
                for (int k = 0; k < 20; k++) {
                    int z = north ? k : DEPTH - 1 - k;
                    double d = r(74, z);
                    if (outer < 0 && d < WALL_OUT) {
                        outer = z;
                    }
                    if (d < WALK_IN) {
                        inner = z;
                        break;
                    }
                }
                int step = north ? 1 : -1;
                for (int z = outer; z != inner; z += step) {
                    for (int x = 72; x <= 77; x++) {
                        fill(x, 1, z, x, 2, z, "air");
                        set(x, 0, z, "stone_bricks");
                        if (r(x, z) >= WALL_IN) {
                            set(x, 3, z, "stripped_spruce_log[axis=x]");
                        }
                    }
                    fill(71, 0, z, 71, 6, z, "stone_bricks");
                    fill(78, 0, z, 78, 6, z, "stone_bricks");
                    if (z == outer) {
                        set(71, 7, z, lantern());
                        set(78, 7, z, lantern());
                    }
                }
                // brama otwarta: skrzydła z desek przy słupach
                String face = north ? "south" : "north";
                int z0 = outer - step;
                sign(74, 4, z0, north ? "north" : "south", "", "OAZA ŚWIT", "", "");
                sign(75, 4, z0, north ? "north" : "south", "STREFA", "BEZ PRZEMOCY", "", "");
                post(70, 1, z0 - step, north ? 8 : 0, "OAZA ŚWIT", "Handel, nocleg,", "lazaret", "Broń w kaburze!");
                post(79, 1, z0 - step, north ? 8 : 0, "ZASADY", "Bez PvP", "Bez kradzieży", "Słuchaj straży");
                int zi = inner;
                fill(70, 1, zi, 70, 3, zi, "spruce_fence");
                set(70, 4, zi, lantern());
                fill(79, 1, zi, 79, 3, zi, "spruce_fence");
                set(79, 4, zi, lantern());
                sign(71, 2, zi, face, "Witamy", "w Oazie Świt", "", "");
            }
        }

        /**
         * Pomosty na chodniku: nad bramami (z budką strażnika na północy) i bastiony na wschodzie i zachodzie
         * (z budkami). Każdy ma schody z placu.
         */
        private void decks() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    double d = r(x, z);
                    if (d >= WALL_IN) {
                        continue;
                    }
                    boolean gateDeck = x >= 64 && x <= 85 && (z <= 9 || z >= DEPTH - 10);
                    boolean bastion = z >= 63 && z <= 76 && (x <= 16 || x >= WIDTH - 17);
                    if (gateDeck || bastion) {
                        set(x, 3, z, "spruce_planks");
                        boolean edge = gateDeck ? (z == 9 || z == DEPTH - 10 || x == 64 || x == 85)
                                : (x == 16 || x == WIDTH - 17 || z == 63 || z == 76);
                        boolean passage = x >= 71 && x <= 78;
                        if (edge && !passage && (x + z) % 4 == 0) {
                            fill(x, 1, z, x, 2, z, "spruce_log[axis=y]");
                        }
                    }
                }
            }
            // poręcze
            for (int x = 64; x <= 83; x++) {
                if (x < 79) {
                    set(x, 4, 9, "spruce_fence");
                }
                set(x, 4, DEPTH - 10, "spruce_fence");
            }
            for (int z = 63; z <= 76; z++) {
                if (z == 66 || z == 67) {
                    continue;
                }
                set(16, 4, z, "spruce_fence");
                set(WIDTH - 17, 4, z, "spruce_fence");
            }
            flight(84, 1, 11, 2, "north", 2, 1, "spruce", "spruce_planks");
            flight(84, 1, DEPTH - 11, 2, "south", 2, 1, "spruce", "spruce_planks");
            flight(18, 1, 66, 2, "west", 2, 1, "spruce", "spruce_planks");
            flight(WIDTH - 19, 1, 66, 2, "east", 2, 1, "spruce", "spruce_planks");
            // budki strażników
            hut(79, 6, 83, 9, "south");
            bed(80, 4, 7, "east");
            hut(12, 70, 15, 74, "east");
            bed(13, 4, 71, "south");
            hut(WIDTH - 16, 70, WIDTH - 13, 74, "west");
            bed(WIDTH - 14, 4, 71, "south");
        }

        /** Budka na pomoście (posadzka y 3, ściany y 4-6, daszek y 7); drzwi w środku ściany {@code doorSide}. */
        private void hut(int x1, int z1, int x2, int z2, String doorSide) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    set(x, 3, z, "spruce_planks");
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    boolean corner = (x == x1 || x == x2) && (z == z1 || z == z2);
                    if (corner) {
                        fill(x, 4, z, x, 6, z, "spruce_log[axis=y]");
                    } else if (edge) {
                        fill(x, 4, z, x, 6, z, "spruce_planks");
                        set(x, 5, z, chance(0.5) ? "glass_pane" : "spruce_planks");
                    } else {
                        fill(x, 4, z, x, 6, z, "air");
                    }
                }
            }
            fill(x1 - 1, 7, z1 - 1, x2 + 1, 7, z2 + 1, slab("spruce", "bottom"));
            int mx = (x1 + x2) / 2;
            int mz = (z1 + z2) / 2;
            switch (doorSide) {
                case "south" -> door(mx, 4, z2, "spruce_door", "north", "left", false);
                case "north" -> door(mx, 4, z1, "spruce_door", "south", "left", false);
                case "east" -> door(x2, 4, z2 - 1, "spruce_door", "west", "left", false);
                default -> door(x1, 4, z2 - 1, "spruce_door", "east", "left", false);
            }
            set(mx, 6, mz, hanging());
        }

        /** Wieża na przekątnej: trzon 5 × 5 z drabiną, wejście z placu i z chodnika, kabina y 9 z pryczą. */
        private void tower(int cx, int cz) {
            boolean north = cz < CZ;
            int x1 = cx - 2;
            int x2 = cx + 2;
            int z1 = cz - 2;
            int z2 = cz + 2;
            fill(x1, 1, z1, x2, 13, z2, "air");
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    set(x, 0, z, "stone_bricks");
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    boolean corner = (x == x1 || x == x2) && (z == z1 || z == z2);
                    if (corner) {
                        fill(x, 1, z, x, 11, z, "spruce_log[axis=y]");
                    } else if (edge) {
                        fill(x, 1, z, x, 2, z, stone);
                        fill(x, 3, z, x, 7, z, "spruce_planks");
                        set(x, 9, z, "spruce_planks");
                    } else {
                        set(x, 3, z, "spruce_planks");
                    }
                    set(x, 8, z, "spruce_planks");
                }
            }
            // przejścia z chodnika (y 4-5) tam, gdzie do boku dochodzi chodnik
            for (int t = -1; t <= 1; t++) {
                int[][] sides = {{cx + t, z1, 0, -1}, {cx + t, z2, 0, 1}, {x1, cz + t, -1, 0}, {x2, cz + t, 1, 0}};
                for (int[] s : sides) {
                    double d = r(s[0] + s[2], s[1] + s[3]);
                    if (d >= WALK_IN && d < WALL_IN) {
                        fill(s[0], 4, s[1], s[0], 5, s[1], "air");
                    }
                }
            }
            int inZ = north ? 1 : -1;
            int lz = cz - inZ;
            String lf = north ? "south" : "north";
            for (int y = 1; y <= 9; y++) {
                set(cx, y, lz, ladder(lf));
            }
            // wejście od placu
            door(cx, 1, cz + 2 * inZ, "spruce_door", north ? "north" : "south", "left", false);
            // dach
            fill(x1 - 1, 12, z1 - 1, x2 + 1, 12, z2 + 1, slab("spruce", "bottom"));
            fill(x1, 12, z1, x2, 12, z2, "spruce_planks");
            set(cx, 11, cz, hanging());
            set(cx, 7, cz, hanging());
            bed(cx - 1, 9, cz + inZ, "east");
        }

        /** Wartownia przy bramie: dwa łóżka, stół, piecyk. {@code zc} to środek budynku w z. */
        private void guardhouse(int zc) {
            int z1 = zc - 2;
            int z2 = zc + 3;
            if (zc > CZ) {
                z1 = zc - 3;
                z2 = zc + 2;
            }
            box(62, z1, 68, z2, 3, brick, paving);
            windowsX(z1, 64, 66, 2, 2);
            windowsX(z2, 64, 66, 2, 2);
            flatRoof(62, z1, 68, z2, 4, false);
            door(68, 1, zc, "spruce_door", "west", "left", false);
            bed(64, 1, z1 + 1, "west");
            bed(64, 1, z2 - 1, "west");
            f.table(66, 1, z1 + 1, "spruce");
            f.chair(67, 1, z1 + 1, "east", "spruce");
            f.stove(63, 1, zc, "east");
            set(67, 1, z2 - 1, barrel("up"));
            set(65, 3, zc, hanging());
            sign(69, 3, zc - 1, "east", "WARTOWNIA", "", "Straż Oazy", "");
        }

        // ------------------------------------------------------------------ budynki północy

        /** Depozyt: hala z ladą za kratą (punkt-depozyt w okienku), sejfy i biuro z łóżkiem. */
        private void depot() {
            box(48, 20, 62, 32, 4, plaster, paving);
            windowsX(20, 50, 60, 3, 2, 3);
            windowsZ(48, 22, 30, 3, 2, 3);
            windowsZ(62, 28, 30, 2, 2, 3);
            flatRoof(48, 20, 62, 32, 5, true);
            doubleDoor(55, 1, 32, "north");
            sign(53, 3, 33, "south", "DEPOZYT", "", "Twoje rzeczy", "bezpieczne");
            // lada z kratą
            for (int x = 49; x <= 61; x++) {
                if (x == 61) {
                    set(x, 1, 26, gate("east", true));
                    continue;
                }
                if (x == 55) {
                    counterMarker(55, 1, 26, "south", "punkt-depozyt", slab("smooth_stone", "top"));
                    set(55, 3, 26, "iron_bars");
                    continue;
                }
                set(x, 1, 26, slab("smooth_stone", "top"));
                set(x, 2, 26, "iron_bars");
                set(x, 3, 26, "iron_bars");
            }
            fill(49, 4, 26, 61, 4, 26, "light_gray_concrete");
            // sejfy
            for (int x = 56; x <= 61; x++) {
                fill(x, 1, 21, x, 3, 21, "iron_block");
                set(x, 1, 22, "iron_trapdoor[facing=south,half=bottom,open=true,powered=false,waterlogged=false]");
                set(x, 2, 22, "iron_trapdoor[facing=south,half=bottom,open=true,powered=false,waterlogged=false]");
            }
            // biuro x 49-53
            fill(54, 1, 21, 54, 4, 25, plaster);
            door(54, 1, 24, "spruce_door", "west", "right", false);
            bed(50, 1, 22, "west");
            set(53, 1, 21, "lectern[facing=south,has_book=false,powered=false]");
            f.chair(52, 1, 24, "west", "spruce");
            f.bookshelf(49, 1, 25, 49, 25, 2, "east");
            set(51, 4, 23, hanging());
            // hala dla klientów
            f.bench(49, 1, 31, 4, true, "south", "spruce");
            f.bench(58, 1, 31, 4, true, "south", "spruce");
            set(49, 1, 27, flowerPot());
            set(61, 1, 27, flowerPot());
            set(52, 4, 29, hanging());
            set(58, 4, 29, hanging());
            set(58, 4, 23, hanging());
        }

        /** Radiostacja: biurko radiooperatora (punkt-radio), mapa, łóżko i maszt na dachu. */
        private void radio() {
            box(30, 28, 42, 40, 4, plaster, paving);
            windowsX(28, 32, 40, 3, 2, 3);
            windowsX(40, 32, 40, 3, 2, 3);
            windowsZ(30, 30, 38, 3, 2, 3);
            flatRoof(30, 28, 42, 40, 5, true);
            door(42, 1, 34, "spruce_door", "west", "left", false);
            sign(43, 3, 33, "east", "RADIOSTACJA", "", "Wiadomości", "z okolicy");
            counterMarker(36, 1, 29, "south", "punkt-radio", slab("dark_oak", "top"));
            set(35, 1, 29, slab("dark_oak", "top"));
            set(37, 1, 29, slab("dark_oak", "top"));
            set(35, 2, 29, "observer[facing=south,powered=false]");
            set(37, 2, 29, "note_block[instrument=harp,note=0,powered=false]");
            f.chair(36, 1, 30, "south", "dark_oak");
            set(31, 1, 29, "cartography_table");
            set(32, 1, 29, "lodestone");
            f.bookshelf(41, 1, 37, 41, 39, 2, "west");
            bed(32, 1, 38, "west");
            f.table(34, 1, 36, "spruce");
            set(36, 4, 32, hanging());
            set(36, 4, 37, hanging());
            // maszt z poprzeczkami
            fill(40, 7, 30, 40, 24, 30, "iron_bars");
            for (int y : new int[]{12, 17, 22}) {
                fill(39, y, 30, 41, y, 30, "iron_bars");
                set(40, y, 29, "iron_bars");
                set(40, y, 31, "iron_bars");
            }
            set(40, 6, 30, "polished_andesite");
            set(40, 25, 30, "lightning_rod[facing=up,powered=false,waterlogged=false]");
            set(38, 6, 33, "daylight_detector[inverted=false,power=0]");
        }

        /** Noclegownia: dwa piętra łóżek, łaźnia, schody w rogu. */
        private void dorm() {
            int x1 = 20;
            int z1 = 45;
            int x2 = 44;
            int z2 = 60;
            box(x1, z1, x2, z2, 9, brick, paving);
            for (int x = x1 + 1; x < x2; x++) {
                for (int z = z1 + 1; z < z2; z++) {
                    set(x, 5, z, "spruce_planks");
                }
            }
            windowsX(z1, 22, 42, 3, 2, 3);
            windowsX(z2, 22, 42, 3, 2, 3);
            windowsX(z1, 22, 42, 3, 7, 8);
            windowsX(z2, 22, 42, 3, 7, 8);
            windowsZ(x1, 48, 58, 3, 2, 3);
            windowsZ(x1, 48, 58, 3, 7, 8);
            flatRoof(x1, z1, x2, z2, 10, true);
            doubleDoor(32, 1, z2, "north");
            sign(31, 4, z2 + 1, "south", "NOCLEGOWNIA", "", "Cisza nocna", "22:00-6:00");
            // schody na piętro w rogu
            flight(22, 1, 46, 5, "east", 2, 1, "spruce", "spruce_planks");
            for (int x = 22; x <= 25; x++) {
                set(x, 6, 48, "spruce_fence");
            }
            // łaźnia x 39-43
            fill(38, 1, 46, 38, 4, 59, brick);
            door(38, 1, 52, "spruce_door", "east", "left", false);
            for (int z = 47; z <= 57; z += 3) {
                f.sink(43, 1, z, "east");
            }
            f.toilet(39, 1, 46, "north");
            f.toilet(41, 1, 46, "north");
            f.toilet(39, 1, 59, "south");
            set(41, 1, 59, barrel("up"));
            set(41, 4, 52, hanging());
            // parter: łóżka pod ścianami
            for (int x = 28; x <= 36; x += 2) {
                bed(x, 1, 47, "north");
            }
            for (int x : new int[]{21, 23, 25, 27, 29, 35, 37}) {
                if (x < 38) {
                    bed(x, 1, 58, "south");
                }
            }
            f.dining(30, 1, 52, true, "spruce");
            f.stove(21, 1, 52, "east");
            set(21, 1, 53, barrel("east"));
            for (int x = 24; x <= 36; x += 6) {
                set(x, 4, 52, hanging());
            }
            // piętro
            for (int x = 28; x <= 42; x += 2) {
                bed(x, 6, 47, "north");
            }
            for (int x = 21; x <= 42; x += 2) {
                bed(x, 6, 58, "south");
            }
            for (int x = 29; x <= 41; x += 4) {
                f.wardrobe(x, 6, 52, "south", "spruce");
            }
            for (int x = 24; x <= 40; x += 8) {
                set(x, 9, 53, hanging());
            }
            // pranie przy ścianie
            fill(21, 1, 62, 21, 2, 62, "spruce_fence");
            fill(30, 1, 62, 30, 2, 62, "spruce_fence");
            for (int x = 22; x <= 29; x++) {
                set(x, 2, 62, x % 3 == 0 ? "white_wool" : "chain[axis=x,waterlogged=false]");
            }
        }

        /** Bar Pod Kanistrem: sala z ladą i stolikami, kuchnia, zaplecze, piwniczka; ogródek przed wejściem. */
        private void bar() {
            int x1 = 84;
            int z1 = 20;
            int x2 = 106;
            int z2 = 34;
            box(x1, z1, x2, z2, 5, brick, new Palette(rnd).add("spruce_planks", 5).add("dark_oak_planks", 1));
            windowsX(z2, 86, 104, 3, 2, 3);
            windowsX(z1, 86, 104, 3, 2, 3);
            windowsZ(x1, 22, 32, 3, 2, 3);
            gableX(x1, z1, x2, z2, 6, "spruce", wood);
            doubleDoor(92, 1, z2, "north");
            sign(92, 4, z2 + 1, "south", "BAR", "POD KANISTREM", "", "Zupa dnia");
            sign(93, 4, z2 + 1, "south", "Otwarte", "od świtu", "do ostatniego", "gościa");
            // lada
            for (int x = 86; x <= 96; x++) {
                set(x, 1, 24, slab("spruce", "top"));
            }
            set(88, 2, 24, "brewing_stand[has_bottle_0=true,has_bottle_1=false,has_bottle_2=true]");
            set(94, 2, 24, lantern());
            for (int x = 85; x <= 90; x++) {
                set(x, 1, 21, barrel("south"));
                set(x, 2, 21, chance(0.5) ? barrel("south") : "air");
            }
            for (int x = 87; x <= 95; x += 2) {
                f.chair(x, 1, 25, "south", "spruce");
            }
            f.dining(87, 1, 28, true, "spruce");
            f.dining(91, 1, 28, true, "spruce");
            f.dining(87, 1, 32, true, "spruce");
            f.dining(95, 1, 32, true, "spruce");
            for (int x = 88; x <= 96; x += 4) {
                set(x, 5, 27, hanging());
            }
            // zejście do piwniczki za ladą
            fill(84, -5, 20, 98, -1, 34, "stone_bricks");
            fill(85, -4, 21, 97, -1, 33, "air");
            fill(85, -5, 21, 97, -5, 33, "polished_andesite");
            flight(91, -4, 22, 5, "east", 2, -4, "spruce", "spruce_planks");
            for (int z = 26; z <= 32; z += 2) {
                for (int x = 86; x <= 96; x += 1) {
                    if (x % 4 != 1) {
                        set(x, -4, z, barrel(pick("up", "east", "west")));
                        if (chance(0.5)) {
                            set(x, -3, z, barrel("up"));
                        }
                    }
                }
            }
            for (int z = 22; z <= 24; z++) {
                set(85, -4, z, "hay_block[axis=y]");
                set(85, -3, z, "decorated_pot[cracked=false,facing=east,waterlogged=false]");
            }
            set(88, -1, 23, hanging());
            set(91, -1, 29, hanging());
            set(95, -1, 31, hanging());
            // kuchnia x 99-105, zaplecze z 21-25
            fill(98, 1, 21, 98, 5, 33, brick);
            fill(99, 1, 26, 105, 5, 26, brick);
            door(98, 1, 30, "spruce_door", "east", "left", false);
            door(102, 1, 26, "spruce_door", "north", "left", false);
            f.stove(105, 1, 28, "west");
            f.stove(105, 1, 30, "west");
            f.sink(105, 1, 32, "east");
            for (int x = 100; x <= 104; x++) {
                set(x, 1, 33, slab("spruce", "top"));
            }
            set(101, 2, 33, "cauldron");
            set(103, 2, 33, "decorated_pot[cracked=false,facing=north,waterlogged=false]");
            set(99, 1, 28, barrel("east"));
            set(99, 1, 29, barrel("east"));
            set(102, 4, 30, hanging());
            bed(103, 1, 24, "east");
            set(99, 1, 22, barrel("up"));
            f.wardrobe(105, 1, 22, "west", "spruce");
            set(101, 4, 23, hanging());
            // ogródek przed barem
            for (int x : new int[]{86, 90, 97, 101}) {
                f.table(x, 1, 37, "spruce");
                f.chair(x - 1, 1, 37, "west", "spruce");
                f.chair(x + 1, 1, 37, "east", "spruce");
            }
            for (int x = 85; x <= 102; x += 17) {
                fill(x, 1, 39, x, 3, 39, "spruce_fence");
                set(x, 4, 39, lantern());
            }
        }

        /** Świetlica ze sceną: bar, stoły do gry, automaty (punkt-automat), ławki przed sceną. */
        private void hall() {
            int x1 = 100;
            int z1 = 40;
            int x2 = 126;
            int z2 = 60;
            box(x1, z1, x2, z2, 6, wood, new Palette(rnd).add("spruce_planks", 4).add("oak_planks", 1));
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    if ((x == x1 || x == x2 || z == z1 || z == z2) && !((x == x1 || x == x2) && (z == z1 || z == z2))) {
                        set(x, 1, z, "white_terracotta");
                    }
                }
            }
            windowsX(z1, 102, 124, 3, 3, 4);
            windowsX(z2, 102, 124, 3, 3, 4);
            gableX(x1, z1, x2, z2, 7, "dark_oak", wood);
            doubleDoor(x1, 1, 49, "east");
            doubleDoor(112, 1, z2, "north");
            sign(99, 4, 48, "west", "ŚWIETLICA", "", "Koncerty, gry,", "zebrania");
            sign(111, 4, z2 + 1, "south", "ŚWIETLICA", "ZE SCENĄ", "", "");
            // scena
            fill(120, 1, 43, 125, 1, 57, "spruce_planks");
            for (int z = 47; z <= 53; z++) {
                set(119, 1, z, stairs("spruce", "east"));
            }
            fill(125, 2, 43, 125, 6, 57, "red_wool");
            fill(120, 2, 43, 121, 6, 44, "red_wool");
            fill(120, 2, 56, 121, 6, 57, "red_wool");
            fill(121, 7, z1 + 1, 121, 7, z2 - 1, "stripped_spruce_log[axis=z]");
            for (int z = 43; z <= 57; z += 3) {
                set(121, 6, z, hanging());
            }
            set(123, 2, 50, "lightning_rod[facing=up,powered=false,waterlogged=false]");
            fill(124, 2, 45, 124, 3, 45, "note_block[instrument=bass,note=0,powered=false]");
            fill(124, 2, 55, 124, 3, 55, "note_block[instrument=bass,note=0,powered=false]");
            set(122, 2, 46, "jukebox[has_record=false]");
            set(123, 2, 54, barrel("up"));
            // ławki przed sceną (przejście z 49-51)
            for (int x = 106; x <= 115; x += 3) {
                f.bench(x, 1, 44, 5, false, "west", "spruce");
                f.bench(x, 1, 52, 5, false, "west", "spruce");
            }
            // bar w rogu
            for (int x = 101; x <= 105; x++) {
                set(x, 1, 44, slab("spruce", "top"));
                set(x, 1, 41, barrel("south"));
            }
            set(102, 2, 44, "brewing_stand[has_bottle_0=true,has_bottle_1=true,has_bottle_2=false]");
            set(104, 2, 44, lantern());
            // automaty do gry pod północną ścianą
            for (int x = 109; x <= 115; x += 2) {
                counterMarker(x, 1, 41, "south", "punkt-automat", "dispenser[facing=south,triggered=false]");
                set(x, 2, 41, pick("lime_stained_glass", "light_blue_stained_glass", "magenta_stained_glass"));
            }
            sign(112, 3, 42, "south", "AUTOMATY", "", "Żetony", "w barze");
            // stoły do gry
            f.dining(102, 1, 54, true, "dark_oak");
            f.dining(102, 1, 57, true, "dark_oak");
            for (int x = 108; x <= 110; x++) {
                set(x, 1, 58, slab("dark_oak", "top"));
                set(x, 2, 58, "green_carpet");
            }
            for (int x = 113; x <= 115; x++) {
                set(x, 1, 58, slab("dark_oak", "top"));
                set(x, 2, 58, "green_carpet");
            }
            for (int x = 104; x <= 116; x += 4) {
                set(x, 6, 50, hanging());
            }
            set(103, 6, 43, hanging());
            set(112, 6, 56, hanging());
        }

        /** Kiosk handlarza: lada z markizą (punkt-sklep), zaplecze z dwoma łóżkami. */
        private void kiosk() {
            box(84, 51, 90, 57, 3, wood, new Palette(rnd).add("spruce_planks", 1));
            fill(83, 4, 50, 91, 4, 56, slab("spruce", "bottom"));
            for (int x = 83; x <= 91; x++) {
                set(x, 4, 57, x % 2 == 0 ? "red_wool" : "white_wool");
                set(x, 4, 58, x % 2 == 0 ? "red_wool" : "white_wool");
            }
            for (int x = 85; x <= 89; x++) {
                set(x, 1, 57, slab("spruce", "top"));
            }
            for (int x = 86; x <= 88; x++) {
                fill(x, 2, 57, x, 3, 57, "air");
            }
            counterMarker(87, 1, 57, "south", "punkt-sklep", slab("spruce", "top"));
            sign(85, 3, 58, "south", "SKLEP", "", "Kupno za", "gotówkę");
            door(90, 1, 54, "spruce_door", "west", "left", false);
            bed(85, 1, 52, "east");
            bed(89, 1, 52, "west");
            set(85, 1, 54, barrel("east"));
            set(85, 2, 54, barrel("east"));
            set(89, 1, 55, barrel("west"));
            set(87, 3, 54, hanging());
            set(86, 2, 57, flowerPot());
        }

        // ------------------------------------------------------------------ targ

        private void market() {
            stall(69, 57, "south", "red");
            stall(80, 57, "south", "blue");
            stall(69, 82, "north", "green");
            stall(80, 82, "north", "yellow");
            stall(62, 64, "east", "orange");
            stall(62, 75, "east", "cyan");
            stall(87, 64, "west", "lime");
            stall(87, 75, "west", "purple");
            // tablica zleceń
            fill(62, 1, 81, 65, 3, 81, "spruce_planks");
            fill(61, 4, 80, 66, 4, 82, slab("spruce", "bottom"));
            sign(62, 2, 80, "north", "TABLICA", "ZLECEŃ", "", "");
            sign(64, 2, 80, "north", "Zlecenia", "odnawiają się", "co jakiś czas", "");
            sign(65, 2, 80, "north", "Nagrody", "wypłaca", "Oaza", "");
            marker(63, 1, 80, "north", "punkt-zlecenia");
            for (int[] p : new int[][]{{65, 59}, {84, 60}, {67, 79}, {84, 79}}) {
                lampPost(p[0], p[1]);
            }
            f.bench(70, 1, 61, 3, true, "north", "spruce");
            f.bench(78, 1, 78, 3, true, "south", "spruce");
            for (int[] p : new int[][]{{66, 66}, {83, 73}, {71, 76}, {78, 63}}) {
                set(p[0], 1, p[1], "spruce_planks");
                set(p[0], 2, p[1], flowerPot());
            }
        }

        /**
         * Stragan: lada 3 kratki na (cx, cz) przodem do {@code face} (w stronę klientów), za nią miejsce sprzedawcy
         * i beczki, markiza w paski na y 4. Punkt-handel w środku lady.
         */
        private void stall(int cx, int cz, String face, String color) {
            int dx = Furniture.dx(face);
            int dz = Furniture.dz(face);
            int px = dz != 0 ? 1 : 0;
            int pz = dx != 0 ? 1 : 0;
            for (int i = -1; i <= 1; i++) {
                int x = cx + px * i;
                int z = cz + pz * i;
                if (i == 0) {
                    counterMarker(x, 1, z, face, "punkt-handel", slab("smooth_stone", "top"));
                } else {
                    set(x, 1, z, slab("spruce", "top"));
                    fill(x, 2, z, x, 3, z, "spruce_fence");
                }
                set(x - dx, 0, z - dz, "spruce_planks");
                int bx = x - 2 * dx;
                int bz = z - 2 * dz;
                set(bx, 0, bz, "spruce_planks");
                set(bx, 1, bz, i == 0 ? "composter[level=0]" : barrel(face));
                if (i != 0) {
                    fill(bx, 2, bz, bx, 3, bz, "spruce_fence");
                }
                for (int k = 0; k <= 2; k++) {
                    set(x - k * dx, 4, z - k * dz, (k + i) % 2 == 0 ? color + "_wool" : "white_wool");
                }
            }
            set(cx - dx + px, 3, cz - dz + pz, hanging());
        }

        // ------------------------------------------------------------------ budynki południa

        private void infirmary() {
            int x1 = 88;
            int z1 = 80;
            int x2 = 102;
            int z2 = 94;
            box(x1, z1, x2, z2, 4, white, new Palette(rnd).add("white_terracotta", 3).add("smooth_stone", 1));
            windowsX(z1, 90, 100, 2, 2, 3);
            windowsX(z2, 90, 100, 2, 2, 3);
            windowsZ(x2, 82, 92, 3, 2, 3);
            flatRoof(x1, z1, x2, z2, 5, false);
            doubleDoor(x1, 1, 86, "east");
            // czerwony krzyż na ścianie od targu
            fill(x1, 2, 83, x1, 4, 83, "red_concrete");
            fill(x1, 3, 82, x1, 3, 84, "red_concrete");
            sign(87, 3, 89, "west", "LAZARET", "", "Opatrunki", "i leki");
            for (int x = 90; x <= 96; x += 2) {
                f.bed(x, 1, 82, "north", "white");
            }
            for (int x = 90; x <= 94; x += 2) {
                f.bed(x, 1, 92, "south", "white");
            }
            for (int z = 84; z <= 88; z++) {
                set(101, 1, z, slab("smooth_stone", "top"));
            }
            set(101, 2, 85, "brewing_stand[has_bottle_0=true,has_bottle_1=false,has_bottle_2=false]");
            set(101, 2, 87, lantern());
            f.sink(101, 1, 90, "east");
            set(101, 1, 92, barrel("west"));
            set(101, 1, 93, barrel("west"));
            f.bookshelf(99, 1, 81, 100, 81, 2, "south");
            f.chair(98, 1, 87, "west", "birch");
            for (int x = 92; x <= 100; x += 4) {
                set(x, 4, 87, hanging());
            }
        }

        private void workshop() {
            int x1 = 108;
            int z1 = 76;
            int x2 = 124;
            int z2 = 88;
            box(x1, z1, x2, z2, 5, sheet, new Palette(rnd).add("polished_andesite", 3).add("gray_concrete", 1));
            fill(x1, 1, z1, x2, 2, z1, brick);
            windowsX(z1, 110, 122, 3, 3, 4);
            windowsZ(x2, 84, 86, 2, 3, 4);
            flatRoof(x1, z1, x2, z2, 6, true);
            fill(112, 1, z2, 117, 3, z2, "air");
            fill(112, 4, z2, 117, 4, z2, "stripped_spruce_log[axis=x]");
            door(x1, 1, 84, "spruce_door", "east", "left", false);
            sign(111, 5, z2 + 1, "south", "WARSZTAT", "", "Naprawy", "na zamówienie");
            set(110, 1, 77, "crafting_table");
            set(111, 1, 77, "smithing_table");
            set(112, 1, 77, "anvil[facing=east]");
            set(113, 1, 77, "grindstone[face=floor,facing=south]");
            set(114, 1, 77, "stonecutter[facing=south]");
            set(115, 1, 77, "blast_furnace[facing=south,lit=false]");
            set(116, 1, 77, barrel("south"));
            set(117, 1, 77, barrel("south"));
            for (int x = 110; x <= 117; x++) {
                set(x, 3, 77, x % 2 == 0 ? "chain[axis=y,waterlogged=false]" : "air");
            }
            vehicle(111, 1, 85, true, "wrak_wsk");
            // zaplecze z łóżkiem
            fill(118, 1, 77, 118, 5, 81, brick);
            fill(118, 1, 82, 123, 5, 82, brick);
            door(118, 1, 80, "spruce_door", "west", "left", false);
            bed(121, 1, 78, "east");
            set(123, 1, 81, barrel("west"));
            f.table(120, 1, 81, "spruce");
            set(121, 5, 80, hanging());
            set(114, 5, 82, hanging());
            set(121, 5, 86, hanging());
            // plac z Żukiem w naprawie
            for (int x = x1; x <= x2; x++) {
                for (int z = z2 + 1; z <= 97; z++) {
                    set(x, 0, z, chance(0.7) ? "gravel" : "andesite");
                }
            }
            vehicle(116, 1, 93, true, "wrak_zuk");
            set(121, 1, 91, barrel("up"));
            set(122, 1, 91, barrel("up"));
            set(121, 1, 96, "hay_block[axis=y]");
            fill(110, 1, 96, 110, 3, 96, "spruce_fence");
            set(110, 4, 96, lantern());
        }

        private void helipad() {
            int cx = 106;
            int cz = 106;
            for (int x = cx - 7; x <= cx + 7; x++) {
                for (int z = cz - 7; z <= cz + 7; z++) {
                    double d = Math.hypot(x - cx, z - cz);
                    if (d > 7.4) {
                        continue;
                    }
                    String b = chance(0.85) ? "smooth_stone" : "light_gray_concrete";
                    if (d > 6.2) {
                        b = "yellow_concrete";
                    }
                    boolean hBar = (x == cx - 2 || x == cx + 2) && Math.abs(z - cz) <= 3;
                    boolean hCross = z == cz && Math.abs(x - cx) <= 2;
                    if (hBar || hCross) {
                        b = "white_concrete";
                    }
                    set(x, 0, z, b);
                }
            }
            for (int[] p : new int[][]{{cx - 7, cz}, {cx + 7, cz}, {cx, cz - 7}, {cx, cz + 7}}) {
                set(p[0], 0, p[1], "sea_lantern");
            }
            fill(cx + 9, 1, cz - 6, cx + 9, 4, cz - 6, "spruce_fence");
            set(cx + 10, 4, cz - 6, "orange_wool");
            set(cx + 11, 4, cz - 6, "white_wool");
            post(cx - 8, 1, cz - 6, 8, "LĄDOWISKO", "", "Nie stawać", "na krzyżu");
        }

        private void orchard() {
            for (int x = 82; x <= 94; x += 5) {
                for (int z = 100; z <= 118; z += 6) {
                    tree(x, z, (x + z) % 2 == 0 ? "oak" : "birch");
                }
            }
            set(95, 1, 117, "beehive[facing=west,honey_level=3]");
            set(95, 1, 114, "beehive[facing=west,honey_level=1]");
            f.bench(84, 1, 103, 3, true, "north", "oak");
            f.bench(89, 1, 115, 3, true, "south", "oak");
            post(80, 1, 98, 4, "SAD", "", "Owoce dla", "wszystkich");
        }

        private void chapel() {
            int x1 = 58;
            int z1 = 106;
            int x2 = 70;
            int z2 = 120;
            box(x1, z1, x2, z2, 5, white, stone);
            windowsZ(x1, 109, 117, 4, 2, 3, 4);
            windowsZ(x2, 109, 117, 4, 2, 3, 4);
            gableZ(x1, z1, x2, z2, 6, "spruce", white);
            set(64, 9, z1, "glass_pane");
            set(64, 10, z1, "glass_pane");
            doubleDoor(63, 1, z1, "south");
            for (int z = 109; z <= 115; z += 2) {
                f.bench(59, 1, z, 4, true, "north", "spruce");
                f.bench(65, 1, z, 4, true, "north", "spruce");
            }
            fill(62, 1, 118, 66, 1, 119, "chiseled_stone_bricks");
            for (int x = 62; x <= 66; x += 2) {
                set(x, 2, 118, "candle[candles=3,lit=true,waterlogged=false]");
            }
            fill(64, 2, 119, 64, 5, 119, "stripped_dark_oak_log[axis=y]");
            set(63, 4, 119, "stripped_dark_oak_log[axis=x]");
            set(65, 4, 119, "stripped_dark_oak_log[axis=x]");
            set(64, 5, 112, hanging());
            set(66, 1, z1 - 2, "bell[attachment=floor,facing=north,powered=false]");
            sign(62, 4, z1 - 1, "north", "KAPLICA", "", "Wszyscy", "mile widziani");
        }

        // ------------------------------------------------------------------ zachód: ogrody, szklarnia, zagrody

        private void gardens() {
            box(22, 76, 28, 81, 3, wood, new Palette(rnd).add("spruce_planks", 1));
            gableZ(22, 76, 28, 81, 4, "spruce", wood);
            windowsX(76, 24, 26, 2, 2);
            door(28, 1, 79, "spruce_door", "west", "left", false);
            bed(24, 1, 77, "west");
            bed(24, 1, 80, "west");
            f.table(26, 1, 78, "spruce");
            set(27, 1, 77, barrel("west"));
            set(25, 3, 79, hanging());
            set(29, 1, 76, "composter[level=4]");
            String[] crops = {"wheat[age=7]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]"};
            int[][] fields = {{30, 77, 44, 97}, {22, 83, 28, 97}};
            for (int fi = 0; fi < fields.length; fi++) {
                int[] fl = fields[fi];
                for (int x = fl[0]; x <= fl[2]; x++) {
                    for (int z = fl[1]; z <= fl[3]; z++) {
                        if (z % 5 == 0) {
                            set(x, 0, z, "water[level=0]");
                            set(x, -1, z, "dirt");
                        } else {
                            set(x, 0, z, "farmland[moisture=7]");
                            set(x, 1, z, crops[((z / 5) + fi + x / 8) % crops.length]);
                        }
                    }
                }
            }
            for (int z = 76; z <= 98; z++) {
                set(29, 0, z, road.next());
                set(29, 1, z, "air");
            }
            fill(37, 1, 87, 37, 2, 87, "spruce_fence");
            set(37, 3, 87, "carved_pumpkin[facing=west]");
            post(30, 1, 99, 0, "OGRODY", "", "Nie deptać", "grządek!");
        }

        private void greenhouse() {
            int x1 = 32;
            int z1 = 100;
            int x2 = 46;
            int z2 = 110;
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    boolean corner = (x == x1 || x == x2) && (z == z1 || z == z2);
                    if (edge) {
                        set(x, 0, z, "stone_bricks");
                        fill(x, 1, z, x, 4, z, corner || (x - x1) % 4 == 0 && (z == z1 || z == z2)
                                ? "stripped_birch_log[axis=y]" : "glass");
                    } else {
                        fill(x, 1, z, x, 4, z, "air");
                        if (x == x1 + 1) {
                            set(x, 0, z, road.next());
                        } else if (z == 105) {
                            set(x, 0, z, "water[level=0]");
                        } else {
                            set(x, 0, z, "farmland[moisture=7]");
                            set(x, 1, z, pick("carrots[age=7]", "potatoes[age=5]", "beetroots[age=3]",
                                    "wheat[age=6]", "carrots[age=4]"));
                        }
                    }
                    set(x, 5, z, "glass");
                }
            }
            for (int x = x1; x <= x2; x += 2) {
                set(x, 5, (z1 + z2) / 2, "stripped_birch_log[axis=z]");
            }
            door(x1, 1, 103, "birch_door", "east", "left", false);
            set(x1 + 1, 4, 105, hanging());
            set(x2 - 3, 4, 105, hanging());
        }

        private void pens() {
            int x1 = 48;
            int x2 = 56;
            int[][] pens = {{98, 103}, {104, 109}, {110, 116}};
            for (int x = x1; x <= x2; x++) {
                for (int z = 98; z <= 116; z++) {
                    set(x, 0, z, chance(0.7) ? "coarse_dirt" : "podzol");
                }
            }
            for (int[] p : pens) {
                for (int x = x1; x <= x2; x++) {
                    set(x, 1, p[0], "spruce_fence");
                    set(x, 1, p[1], "spruce_fence");
                }
                for (int z = p[0]; z <= p[1]; z++) {
                    set(x1, 1, z, "spruce_fence");
                    set(x2, 1, z, "spruce_fence");
                }
                set(x1, 1, (p[0] + p[1]) / 2, gate("east", false));
                set(x2 - 1, 1, p[0] + 1, "hay_block[axis=y]");
                set(x2 - 1, 1, p[1] - 1, "water_cauldron[level=3]");
            }
            animal(51, 1, 100, "chicken");
            animal(53, 1, 101, "chicken");
            animal(50, 1, 102, "chicken");
            animal(54, 1, 100, "chicken");
            animal(51, 1, 106, "sheep");
            animal(53, 1, 107, "sheep");
            animal(50, 1, 108, "sheep");
            animal(51, 1, 112, "pig");
            animal(53, 1, 114, "pig");
            animal(50, 1, 114, "cow");
            animal(53, 1, 112, "cow");
            post(47, 1, 97, 4, "ZAGRODY", "", "Zamykaj", "furtki!");
        }

        private void animal(int x, int y, int z, String type) {
            f.animal(x, y, z, type);
        }

        private void bonfire() {
            int cx = 52;
            int cz = 85;
            for (int x = 46; x <= 58; x++) {
                for (int z = 78; z <= 92; z++) {
                    double d = Math.hypot(x - cx, z - cz);
                    if (d <= 5.5) {
                        set(x, 0, z, chance(0.6) ? "gravel" : "coarse_dirt");
                    }
                }
            }
            set(cx, 0, cz, "stone");
            set(cx, 1, cz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
            for (int[] o : new int[][]{{-3, 0}, {3, 0}, {0, -3}, {0, 3}}) {
                set(cx + o[0], 1, cz + o[1], "stripped_oak_log[axis=" + (o[0] == 0 ? "x" : "z") + "]");
            }
            f.camp(56, 1, 90, "east");
            fill(48, 1, 80, 48, 2, 80, "spruce_fence");
            set(48, 3, 80, lantern());
            set(49, 1, 88, "note_block[instrument=guitar,note=6,powered=false]");
        }

        // ------------------------------------------------------------------ ścieżki, zieleń, okolica

        private void paths() {
            path(55, 33, 72, 34);
            path(43, 34, 54, 35);
            path(32, 61, 33, 67);
            path(77, 35, 93, 36);
            path(77, 49, 99, 50);
            path(91, 50, 91, 54);
            path(112, 61, 113, 67);
            path(77, 86, 87, 87);
            path(103, 72, 107, 97);
            path(63, 100, 72, 101);
            path(63, 102, 64, 105);
            path(29, 72, 30, 75);
            path(29, 99, 31, 105);
            path(47, 93, 47, 116);
            path(69, 13, 72, 13);
            path(69, DEPTH - 14, 72, DEPTH - 14);
            path(84, 12, 85, 19);
            path(84, DEPTH - 20, 85, DEPTH - 13);
            path(19, 66, 21, 67);
            path(WIDTH - 22, 66, WIDTH - 20, 67);
            path(57, 72, 61, 73);
            path(58, 78, 60, 85);
            path(78, 88, 79, 100);
        }

        private void greenery() {
            for (int z : new int[]{28, 40, 98, 108, 118}) {
                tree(71, z, "birch");
                tree(78, z, "birch");
            }
            for (int x : new int[]{26, 38, 50, 98, 120, 130}) {
                tree(x, 65, "oak");
                tree(x, 74, "oak");
            }
            int[][] lamps = {{72, 22}, {77, 46}, {72, 92}, {77, 112}, {40, 67}, {58, 72}, {96, 67}, {118, 72}};
            for (int[] p : lamps) {
                if (air(p[0], 1, p[1]) && air(p[0], 4, p[1])) {
                    lampPost(p[0], p[1]);
                }
            }
            for (int[] p : new int[][]{{44, 42}, {66, 36}, {96, 44}, {104, 66}, {58, 96}, {22, 102}}) {
                if (air(p[0], 1, p[1])) {
                    set(p[0], 1, p[1], "spruce_planks");
                    set(p[0], 2, p[1], flowerPot());
                }
            }
        }

        private void outside() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    double d = r(x, z);
                    if (d > WALL_OUT + 3 && chance(0.012) && air(x, 1, z) && Math.abs(x - 74.5) > 6) {
                        tree(x, z, chance(0.5) ? "birch" : "spruce");
                    }
                }
            }
            for (int z : new int[]{0, DEPTH - 1}) {
                for (int x : new int[]{71, 78}) {
                    fill(x, 1, z, x, 2, z, "spruce_fence");
                    set(x, 3, z, lantern());
                }
            }
        }

        private void strays() {
            animal(86, 1, 38, "cat");
            animal(33, 1, 63, "cat");
            animal(70, 1, 16, "wolf");
        }

        // ------------------------------------------------------------------ mieszkańcy AxonNPC2

        private void npcs() {
            // straż: 4 wieże, pomost północny, 2 bastiony, 2 bramy
            marker(29, 9, 23, "north", "npc-ochroniarz");
            marker(122, 9, 23, "north", "npc-ochroniarz");
            marker(29, 9, 116, "south", "npc-ochroniarz");
            marker(122, 9, 116, "south", "npc-ochroniarz");
            marker(68, 4, 8, "north", "npc-ochroniarz");
            marker(14, 4, 66, "west", "npc-ochroniarz");
            marker(WIDTH - 15, 4, 66, "east", "npc-ochroniarz");
            marker(70, 1, 12, "north", "npc-ochroniarz");
            marker(70, 1, DEPTH - 13, "south", "npc-ochroniarz");
            // handel
            marker(87, 1, 56, "south", "npc-handlarz");
            // osadnicy: ogrody ×2, warsztat, kuchnia baru
            marker(29, 1, 80, "east", "npc-osadnik");
            marker(29, 1, 85, "east", "npc-osadnik");
            marker(115, 1, 82, "south", "npc-osadnik");
            marker(102, 1, 30, "east", "npc-osadnik");
            // ocaleni: targ, lazaret, depozyt, radiostacja, plac z ogniskiem
            marker(86, 1, 59, "south", "npc-ocalaly");
            marker(96, 1, 87, "west", "npc-ocalaly");
            marker(57, 1, 25, "south", "npc-ocalaly");
            marker(35, 1, 31, "north", "npc-ocalaly");
            marker(53, 1, 88, "north", "npc-ocalaly");
            // śpiący w noclegowni
            marker(30, 1, 50, "south", "npc-spiacy");
            marker(34, 1, 55, "north", "npc-spiacy");
            marker(32, 6, 52, "south", "npc-spiacy");
        }

        // ------------------------------------------------------------------ wykończenie

        private boolean nearMarker(int x, int y, int z) {
            for (Blueprint.SpawnPoint p : bp.spawnPoints()) {
                if (Math.abs(p.pos().x() - x) <= 1 && Math.abs(p.pos().z() - z) <= 1 && Math.abs(p.pos().y() - (y + G)) <= 2) {
                    return true;
                }
            }
            return false;
        }

        private void weeds() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    if (!get(x, 0, z).equals("minecraft:grass_block") || !air(x, 1, z) || !air(x, 2, z)) {
                        continue;
                    }
                    boolean in = r(x, z) < WALL_IN;
                    if (!chance(in ? 0.07 : 0.14) || nearMarker(x, 1, z)) {
                        continue;
                    }
                    double v = rnd.nextDouble();
                    if (v < 0.35) {
                        set(x, 1, z, flower());
                    } else if (v < 0.9 || in) {
                        set(x, 1, z, "short_grass");
                    } else {
                        set(x, 1, z, "tall_grass[half=lower]");
                        set(x, 2, z, "tall_grass[half=upper]");
                    }
                }
            }
        }

        private static String bare(String state) {
            String s = state.replace("minecraft:", "");
            int i = s.indexOf('[');
            return i < 0 ? s : s.substring(0, i);
        }

        private static boolean fullSolid(String state) {
            String n = bare(state);
            if (n.equals("air")) {
                return false;
            }
            String[] not = {"slab", "stairs", "fence", "_wall", "pane", "bars", "door", "carpet", "sign", "lantern", "torch",
                    "ladder", "chain", "button", "lever", "pot", "flower", "grass", "fern", "bed", "cauldron", "campfire",
                    "candle", "water", "rod", "sapling", "wheat", "carrots", "potatoes", "beetroots", "farmland",
                    "dirt_path", "scaffolding", "hopper", "anvil", "grindstone", "brewing", "bell", "lectern", "composter",
                    "cobweb", "tripwire", "plate", "daylight", "bush", "tulip", "poppy", "dandelion", "allium", "bluet",
                    "daisy", "cornflower", "lily", "skull", "glass", "stonecutter", "end_rod", "leaves", "trapdoor",
                    "barrier", "stem", "jukebox", "hive"};
            for (String s : not) {
                if (n.contains(s)) {
                    return false;
                }
            }
            return true;
        }

        private static boolean connects(String self, String other) {
            String o = bare(other);
            if (o.equals("air")) {
                return false;
            }
            if (self.endsWith("_fence")) {
                return o.endsWith("_fence") && !o.contains("nether") || o.contains("fence_gate") || fullSolid(other);
            }
            if (self.endsWith("_wall")) {
                return o.endsWith("_wall") || o.contains("fence_gate") || o.equals("iron_bars") || o.endsWith("pane")
                        || fullSolid(other);
            }
            return o.endsWith("glass_pane") || o.equals("iron_bars") || o.endsWith("_wall") || o.equals("glass")
                    || o.endsWith("stained_glass") || fullSolid(other);
        }

        /** Łączy płoty, szyby, kraty i murki z sąsiadami (plugin wkleja bloki bez aktualizacji kształtu). */
        private void connect() {
            int[][] d = {{0, -1}, {0, 1}, {1, 0}, {-1, 0}};
            for (Map.Entry<Blueprint.Pos, String> e : new ArrayList<>(bp.blocks().entrySet())) {
                String s = e.getValue();
                if (s.contains("[")) {
                    continue;
                }
                String n = bare(s);
                boolean fence = n.endsWith("_fence");
                boolean wall = n.endsWith("_wall");
                boolean pane = n.endsWith("glass_pane") || n.equals("iron_bars");
                if (!fence && !wall && !pane) {
                    continue;
                }
                Blueprint.Pos p = e.getKey();
                boolean[] c = new boolean[4];
                for (int i = 0; i < 4; i++) {
                    c[i] = connects(n, bp.get(p.x() + d[i][0], p.y(), p.z() + d[i][1]));
                }
                StringBuilder sb = new StringBuilder("minecraft:").append(n).append('[');
                if (wall) {
                    boolean straight = c[0] && c[1] && !c[2] && !c[3] || c[2] && c[3] && !c[0] && !c[1];
                    boolean above = !bp.isAir(p.x(), p.y() + 1, p.z());
                    sb.append("east=").append(c[2] ? "low" : "none")
                            .append(",north=").append(c[0] ? "low" : "none")
                            .append(",south=").append(c[1] ? "low" : "none")
                            .append(",up=").append(!straight || above)
                            .append(",waterlogged=false")
                            .append(",west=").append(c[3] ? "low" : "none");
                } else {
                    sb.append("east=").append(c[2])
                            .append(",north=").append(c[0])
                            .append(",south=").append(c[1])
                            .append(",waterlogged=false")
                            .append(",west=").append(c[3]);
                }
                sb.append(']');
                bp.set(p.x(), p.y(), p.z(), sb.toString());
            }
        }
    }
}
