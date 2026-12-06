package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static pl.axon.structure.generator.Furniture.BEBEN_KABLA;
import static pl.axon.structure.generator.Furniture.FOTEL;
import static pl.axon.structure.generator.Furniture.GARNEK;
import static pl.axon.structure.generator.Furniture.GRUZ;
import static pl.axon.structure.generator.Furniture.KALORYFER;
import static pl.axon.structure.generator.Furniture.KANAPA;
import static pl.axon.structure.generator.Furniture.KARTONY;
import static pl.axon.structure.generator.Furniture.KRZESLO;
import static pl.axon.structure.generator.Furniture.KRZESLO_BIUROWE;
import static pl.axon.structure.generator.Furniture.LAMPA;
import static pl.axon.structure.generator.Furniture.LODOWKA_DOMOWA;
import static pl.axon.structure.generator.Furniture.LOZKO_SZPITALNE;
import static pl.axon.structure.generator.Furniture.MASZYNA;
import static pl.axon.structure.generator.Furniture.PALETA;
import static pl.axon.structure.generator.Furniture.PRALKA;
import static pl.axon.structure.generator.Furniture.REGAL_MAGAZYNOWY;
import static pl.axon.structure.generator.Furniture.SPIND;
import static pl.axon.structure.generator.Furniture.STOL;
import static pl.axon.structure.generator.Furniture.STOL_ODPRAW;
import static pl.axon.structure.generator.Furniture.STOL_OPERACYJNY;
import static pl.axon.structure.generator.Furniture.SZAFA;
import static pl.axon.structure.generator.Furniture.WORKI;
import static pl.axon.structure.generator.Furniture.WOZEK_INWALIDZKI;

/**
 * Szpital Powiatowy „Pod Lipami” (wersja 2, zbudowany od zera): pięciokondygnacyjny blok w kształcie litery T
 * z izbą przyjęć od ulicy, pawilonem zabiegowym na łączniku, piwnicą z kostnicą i zapleczem w parku.
 * Mocno zniszczony, dobry loot medyczny, PvP.
 * <p>
 * Wysokości w kodzie liczone są od gruntu ({@code grunt: 9}): y = 0 to powierzchnia, kondygnacje co 6 kratek
 * (posadzki 0, 6, 12, 18, 24, dach 30), piwnica ma posadzkę na -6.
 * <pre>
 *  z 0-3     ulica, z 4 ogrodzenie z bramą x 50-57 i budką
 *  z 6-19    parking z wrakami karetek i aut, podjazd z daszkiem x 49-58 / z 12-19
 *  z 20-32   izba przyjęć (SOR) x 44-63: rejestracja, poczekalnia, reanimacja, boksy, obóz szabrowników
 *  z 32-47   blok główny x 14-95: korytarz z 39-40, sale z 33-37 i 42-46, klatki x 15-24 (do piwnicy)
 *            i x 85-94; parter przychodnia, piętra 1-3 oddziały, 4 dyrekcja, dach z lądowiskiem
 *  x 65-69   łącznik na 1 piętrze do pawilonu zabiegowego x 56-85 / z 56-75 (apteka, blok operacyjny)
 *  z 48-53   zjazd do kostnicy x 16-19 (tylne wejście do piwnicy)
 *  z 58-82   budynek gospodarczy x 8-34 (kuchnia, pralnia, kotłownia), park z altaną x 38-53, kaplica x 90-101
 *  piwnica   pod blokiem: kostnica, magazyn pościeli, archiwum, rozdzielnia, kotłownia, zalane składziki
 * </pre>
 */
public final class HospitalStructure implements StructureDefinition {

    private static final int WIDTH = 110;
    private static final int DEPTH = 90;
    private static final int G = 9;
    private static final int HEIGHT = G + 37;
    /** Posadzki kondygnacji bloku głównego i dach. */
    private static final int[] FLOORS = {0, 6, 12, 18, 24};
    private static final int ROOF = 30;
    /** Posadzka piwnicy. */
    private static final int B = -6;

    /** Blok główny. */
    private static final int MX1 = 14;
    private static final int MX2 = 95;
    private static final int MZ1 = 32;
    private static final int MZ2 = 47;
    /** Ściany korytarza i rzędy sal. */
    private static final int NORTH_WALL = 38;
    private static final int SOUTH_WALL = 41;
    private static final int[] NORTH_X = {24, 32, 40, 48, 56, 64, 72, 80, 85};
    private static final int[] SOUTH_X = {14, 22, 30, 38, 46, 54, 62, 70, 78, 86, 95};
    private static final int WEST_CORE = 18;
    private static final int EAST_CORE = 88;
    private static final int CORE_Z = 34;

    @Override
    public String id() {
        return "szpital";
    }

    @Override
    public String displayName() {
        return "Szpital Powiatowy Pod Lipami";
    }

    @Override
    public String description() {
        return "Opuszczony szpital: izba przyjęć, oddziały na pięciu kondygnacjach, pawilon z apteką i blokiem "
                + "operacyjnym, lądowisko na dachu, piwnica z kostnicą i park z kaplicą";
    }

    @Override
    public Blueprint build(Random random) {
        return new Builder(random).build();
    }

    private enum Kind {
        SALA, DYZURKA, ZABIEGOWY, WC, MAGAZYN, GABINET, POCZEKALNIA, RTG, LAB, DYREKTOR, SEKRETARIAT,
        KONFERENCJA, ARCHIWUM, PUSTY, PRZEJSCIE, HOL, KAPLICZKA
    }

    private static final class Builder {
        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;
        private final Palette grass;
        private final Palette rock;
        private final Palette white;
        private final Palette lino;
        private final Palette brick;
        private final Palette rubble;
        private final Palette asphalt;
        /** Znaczniki NPC stawiane na końcu, żeby nie przesuwały losowania wystroju. */
        private final List<Runnable> residents = new ArrayList<>();

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            grass = new Palette(rnd).add("grass_block", 14).add("coarse_dirt", 2).add("podzol", 1).add("dirt", 1);
            rock = new Palette(rnd).add("stone", 40).add("andesite", 1).add("tuff", 1);
            white = new Palette(rnd).add("white_concrete", 9).add("white_terracotta", 3).add("light_gray_concrete", 2)
                    .add("cracked_stone_bricks", 1);
            lino = new Palette(rnd).add("white_terracotta", 5).add("light_gray_terracotta", 3).add("cyan_terracotta", 1)
                    .add("polished_andesite", 1);
            brick = new Palette(rnd).add("bricks", 12).add("terracotta", 2).add("mud_bricks", 1);
            rubble = new Palette(rnd).add("cobblestone", 4).add("tuff", 2).add("cracked_stone_bricks", 2)
                    .add("andesite", 1).add("gravel", 2);
            asphalt = new Palette(rnd).add("gray_concrete", 8).add("andesite", 2).add("cobblestone", 1)
                    .add("cracked_stone_bricks", 1);
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            fence();
            street();
            parking();
            gate();
            canopy();
            basement();
            mainBlock();
            emergency();
            cores();
            wards();
            roof();
            link();
            pavilion();
            morgueRamp();
            serviceBuilding();
            chapel();
            park();
            damage();
            lifeSigns();
            crates();
            npcs();
            residents.forEach(Runnable::run);
            return bp;
        }

        // ------------------------------------------------------------------ narzędzia (y względem gruntu)

        private void set(int x, int y, int z, String state) {
            bp.set(x, y + G, z, state);
        }

        private void fill(int x1, int y1, int z1, int x2, int y2, int z2, String state) {
            bp.fill(x1, y1 + G, z1, x2, y2 + G, z2, state);
        }

        private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Palette p) {
            bp.fill(x1, y1 + G, z1, x2, y2 + G, z2, p);
        }

        private String get(int x, int y, int z) {
            return bp.get(x, y + G, z);
        }

        private boolean air(int x, int y, int z) {
            return bp.isAir(x, y + G, z);
        }

        private boolean chance(double p) {
            return rnd.nextDouble() < p;
        }

        private void prop(int x, int y, int z, String carrier, String facing) {
            f.prop(x, y, z, carrier, facing);
        }

        private void crate(int x, int y, int z, String facing, String pool) {
            bp.crate(x, y + G, z, facing, pool);
        }

        private void sign(int x, int y, int z, String facing, String... lines) {
            bp.sign(x, y + G, z, "birch_wall_sign[facing=" + facing + ",waterlogged=false]", lines);
        }

        private boolean marker(int x, int y, int z) {
            Blueprint.Pos p = new Blueprint.Pos(x, y + G, z);
            Blueprint.Pos below = new Blueprint.Pos(x, y + G - 1, z);
            return bp.spawnPoints().stream().anyMatch(s -> s.pos().equals(p) || s.pos().equals(below));
        }

        private boolean freeFloor(int x, int y, int z) {
            return bp.inBounds(x, y + G, z) && air(x, y, z) && air(x, y + 1, z)
                    && Weathering.isFullBlock(get(x, y - 1, z)) && !marker(x, y, z);
        }

        private boolean nextToWall(int x, int y, int z) {
            return Weathering.isFullBlock(get(x + 1, y, z)) || Weathering.isFullBlock(get(x - 1, y, z))
                    || Weathering.isFullBlock(get(x, y, z + 1)) || Weathering.isFullBlock(get(x, y, z - 1));
        }

        /** Skrzynia na losowym wolnym polu przy ścianie w prostokącie. */
        private boolean crateIn(int x1, int z1, int x2, int z2, int y, String facing, String pool) {
            for (int k = 0; k < 400; k++) {
                int x = Math.min(x1, x2) + rnd.nextInt(Math.abs(x2 - x1) + 1);
                int z = Math.min(z1, z2) + rnd.nextInt(Math.abs(z2 - z1) + 1);
                if (freeFloor(x, y, z) && (k > 250 || nextToWall(x, y, z))) {
                    crate(x, y, z, facing, pool);
                    return true;
                }
            }
            return false;
        }

        /** Tafla szkła albo pusta rama (wybita). */
        private String pane(boolean alongX) {
            if (chance(0.5)) {
                return "air";
            }
            return "glass_pane[east=" + alongX + ",north=" + !alongX + ",south=" + !alongX + ",waterlogged=false,west=" + alongX + "]";
        }

        /** Otwór drzwiowy (posadzka na {@code y}, 2 kratki wysokości). */
        private void door(int x1, int z1, int x2, int z2, int y) {
            fill(x1, y + 1, z1, x2, y + 2, z2, "air");
        }

        private void bed(int x, int y, int z, String facing) {
            f.bed(x, y, z, facing, chance(0.5) ? "white" : "light_gray");
        }

        /** Wrak z paczki ({@code axon:wrak_*}), kołami na posadzce y, bariery w obrysie. */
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

        /** Klatka schodowa jak w galerii: dwa biegi na kondygnację, wyjście na południe (z1 + 4). */
        private void core(int a, int z1, int[] levels, int top) {
            fill(a - 3, levels[0], z1 - 1, a + 6, top + 3, z1 + 4, "stone_bricks");
            fill(a - 2, levels[0] + 1, z1, a + 5, top + 2, z1 + 3, "air");
            int[] all = new int[levels.length + 1];
            System.arraycopy(levels, 0, all, 0, levels.length);
            all[levels.length] = top;
            for (int i = 0; i + 1 < all.length; i++) {
                int y = all[i];
                int n = (all[i + 1] - y) / 2;
                fill(a - 2, y, z1, a - 1, y, z1 + 3, "polished_andesite");
                for (int k = 0; k < n; k++) {
                    for (int z = z1; z <= z1 + 1; z++) {
                        set(a + k, y + 1 + k, z, "stone_brick_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
                        if (k > 0) {
                            fill(a + k, y + 1, z, a + k, y + k, z, "stone_bricks");
                        }
                    }
                }
                fill(a + n, y + 1, z1, a + n + 1, y + n, z1 + 3, "stone_bricks");
                for (int k = 0; k < n; k++) {
                    for (int z = z1 + 2; z <= z1 + 3; z++) {
                        set(a + n - 1 - k, y + n + 1 + k, z, "stone_brick_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]");
                    }
                }
                set(a - 2, y + 4, z1 + 3, "sea_lantern");
                fill(a - 2, y + 1, z1 + 4, a - 1, y + 3, z1 + 4, "air");
            }
            fill(a - 2, top, z1, a - 1, top, z1 + 3, "polished_andesite");
            fill(a - 2, top + 1, z1 + 4, a - 1, top + 2, z1 + 4, "air");
            fill(a - 3, top + 3, z1 - 1, a + 6, top + 3, z1 + 4, "gray_concrete");
        }

        /**
         * Bryła budynku: ściany na obrysie z oknami co 3 kratki, posadzki na {@code levels}, dach na {@code top}
         * z attyką.
         */
        private void building(int x1, int z1, int x2, int z2, int[] levels, int top, Palette walls) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    if (edge) {
                        fill(x, levels[0], z, x, top, z, walls);
                        set(x, top + 1, z, "smooth_stone_slab[type=bottom,waterlogged=false]");
                    } else {
                        fill(x, levels[0] + 1, z, x, top - 1, z, "air");
                        for (int y : levels) {
                            set(x, y, z, lino.next());
                        }
                        set(x, top, z, "gray_concrete");
                    }
                }
            }
            for (int y : levels) {
                for (int x = x1 + 2; x <= x2 - 2; x += 3) {
                    for (int z : new int[]{z1, z2}) {
                        set(x, y + 2, z, pane(true));
                        set(x, y + 3, z, pane(true));
                    }
                }
                for (int z = z1 + 2; z <= z2 - 2; z += 3) {
                    for (int x : new int[]{x1, x2}) {
                        set(x, y + 2, z, pane(false));
                        set(x, y + 3, z, pane(false));
                    }
                }
            }
        }

        // ------------------------------------------------------------------ teren, płot, ulica, parking

        /** Teren za płotem: prostokąt ze ściętymi narożnikami. */
        private static boolean inside(int x, int z) {
            if (x < 3 || x > 106 || z < 4 || z > 87) {
                return false;
            }
            return x + z >= 14 && (106 - x) + z >= 10 && x + (87 - z) >= 18 && (106 - x) + (87 - z) >= 12;
        }

        private static boolean fenceCell(int x, int z) {
            return inside(x, z) && (!inside(x + 1, z) || !inside(x - 1, z) || !inside(x, z + 1) || !inside(x, z - 1));
        }

        private void terrain() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    fill(x, -G, z, x, -4, z, rock);
                    fill(x, -3, z, x, -1, z, "dirt");
                    set(x, 0, z, grass.next());
                    if (!inside(x, z) && z > 4 && chance(0.03)) {
                        tree(x, z, false);
                    } else if (chance(0.05)) {
                        set(x, 1, z, chance(0.7) ? "short_grass" : "fern");
                    }
                }
            }
        }

        /** Lipa albo brzoza. */
        private void tree(int x, int z, boolean lime) {
            if (x < 2 || z < 2 || x > WIDTH - 3 || z > DEPTH - 3) {
                return;
            }
            String wood = lime || chance(0.6) ? "oak" : "birch";
            int h = 4 + rnd.nextInt(3);
            fill(x, 1, z, x, h, z, wood + "_log[axis=y]");
            String leaves = wood + "_leaves[distance=1,persistent=true,waterlogged=false]";
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = h - 1; dy <= h + 1; dy++) {
                        if (Math.abs(dx) + Math.abs(dz) + Math.max(0, dy - h) * 2 <= 3 && air(x + dx, dy, z + dz)
                                && !(dx == 0 && dz == 0 && dy <= h)) {
                            set(x + dx, dy, z + dz, leaves);
                        }
                    }
                }
            }
        }

        private void fence() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    if (!fenceCell(x, z)) {
                        continue;
                    }
                    set(x, 0, z, "stone_bricks");
                    if ((x + z) % 4 == 0) {
                        fill(x, 1, z, x, 3, z, "white_concrete");
                    } else {
                        set(x, 1, z, "white_concrete");
                        set(x, 2, z, "iron_bars");
                        if (chance(0.8)) {
                            set(x, 3, z, "iron_bars");
                        }
                    }
                    if (chance(0.06)) {
                        fill(x, 2, z, x, 3, z, "air"); // wygięte pręty
                    }
                }
            }
        }

        private void street() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z <= 3; z++) {
                    set(x, 0, z, asphalt.next());
                    set(x, 1, z, "air");
                }
                if (x % 6 < 3) {
                    set(x, 0, 2, "white_concrete");
                }
            }
            // przystanek
            fill(20, 1, 3, 20, 3, 3, "iron_bars");
            fill(19, 4, 3, 24, 4, 3, "smooth_stone_slab[type=bottom,waterlogged=false]");
            prop(22, 1, 3, Furniture.LAWKA, "north");
            prop(23, 1, 3, Furniture.LAWKA, "north");
            vehicle(80, 1, 1, true, "wrak_autosan");
        }

        private void gate() {
            fill(50, 1, 4, 57, 3, 4, "air");
            for (int x = 50; x <= 57; x++) {
                set(x, 0, 4, asphalt.next());
            }
            set(49, 1, 4, "white_concrete");
            set(49, 2, 4, "white_concrete");
            // szlaban: słupek i opuszczone, złamane ramię
            set(58, 1, 5, "stone_bricks");
            fill(52, 1, 5, 57, 1, 5, "air");
            for (int x = 54; x <= 57; x++) {
                set(x, 1, 6, x % 2 == 0 ? "red_wool" : "white_wool");
            }
            // budka parkingowego
            fill(59, 0, 6, 62, 0, 9, "smooth_stone");
            fill(59, 1, 6, 62, 3, 9, "white_concrete");
            fill(60, 1, 7, 61, 2, 8, "air");
            set(59, 2, 7, pane(false));
            door(59, 8, 59, 8, 0);
            fill(59, 4, 6, 62, 4, 9, "smooth_stone_slab[type=bottom,waterlogged=false]");
            prop(61, 1, 7, "lectern", "west");
            sign(56, 2, 3, "north", "", "SZPITAL", "POWIATOWY", "POD LIPAMI");
        }

        private void parking() {
            for (int x = 5; x <= 102; x++) {
                for (int z = 5; z <= 19; z++) {
                    if (inside(x, z) && !fenceCell(x, z)) {
                        set(x, 0, z, asphalt.next());
                        if (z == 12 && x % 4 == 0) {
                            set(x, 0, z, "white_concrete");
                        }
                    }
                }
            }
            vehicle(30, 1, 9, false, "wrak_karetka");
            vehicle(37, 1, 16, false, "wrak_polonez");
            vehicle(24, 1, 15, false, "wrak_fiat_126p");
            vehicle(70, 1, 9, false, "wrak_nysa");
            vehicle(78, 1, 16, false, "wrak_karetka");
            vehicle(88, 1, 9, false, "wrak_zuk");
            vehicle(16, 1, 9, true, "wrak_wsk");
            for (int i = 0; i < 10; i++) {
                int x = 8 + rnd.nextInt(92);
                int z = 6 + rnd.nextInt(13);
                if (inside(x, z) && air(x, 1, z) && chance(0.6)) {
                    set(x, 1, z, chance(0.5) ? rubble.next() : "dead_bush");
                }
            }
        }

        /** Podjazd z daszkiem przed izbą przyjęć, karetka pod daszkiem. */
        private void canopy() {
            for (int[] p : new int[][]{{49, 12}, {58, 12}, {49, 19}, {58, 19}}) {
                fill(p[0], 1, p[1], p[0], 4, p[1], "white_concrete");
            }
            for (int x = 49; x <= 58; x++) {
                for (int z = 12; z <= 19; z++) {
                    if (!(x >= 51 && x <= 53 && z >= 13 && z <= 15)) { // zapadnięty fragment
                        set(x, 5, z, "smooth_stone_slab[type=bottom,waterlogged=false]");
                    }
                }
            }
            fill(52, 1, 14, 53, 1, 14, rubble);
            vehicle(55, 1, 16, false, "wrak_karetka");
            sign(53, 4, 19, "north", "", "IZBA", "PRZYJĘĆ", "");
        }

        // ------------------------------------------------------------------ piwnica

        private void basement() {
            fill(MX1, B, MZ1, MX2, -1, MZ2, "stone_bricks");
            fill(MX1 + 1, B, MZ1 + 1, MX2 - 1, B, MZ2 - 1, "polished_andesite");
            fill(MX1 + 1, B + 1, MZ1 + 1, MX2 - 1, -1, MZ2 - 1, "air");
            int y = B + 1;
            fill(MX1 + 1, y, NORTH_WALL, MX2 - 1, -1, NORTH_WALL, "stone_bricks");
            fill(MX1 + 1, y, SOUTH_WALL, MX2 - 1, -1, SOUTH_WALL, "stone_bricks");
            for (int x : new int[]{40, 64}) {
                fill(x, y, MZ1 + 1, x, -1, NORTH_WALL, "stone_bricks");
            }
            for (int x : new int[]{30, 46, 62}) {
                fill(x, y, SOUTH_WALL, x, -1, MZ2 - 1, "stone_bricks");
            }
            // drzwi: rozdzielnia, kotłownia, składzik, kostnica, magazyn pościeli, archiwum, zalane piwnice
            door(32, NORTH_WALL, 33, NORTH_WALL, B);
            door(52, NORTH_WALL, 53, NORTH_WALL, B);
            door(76, NORTH_WALL, 77, NORTH_WALL, B);
            door(26, SOUTH_WALL, 27, SOUTH_WALL, B);
            door(38, SOUTH_WALL, 39, SOUTH_WALL, B);
            door(54, SOUTH_WALL, 55, SOUTH_WALL, B);
            door(70, SOUTH_WALL, 71, SOUTH_WALL, B);
            for (int x = 20; x <= 90; x += 7) {
                set(x, -1, 39, "lantern[hanging=true,waterlogged=false]");
            }
            // rozdzielnia x 25-39 / z 33-37
            for (int x = 26; x <= 38; x += 3) {
                prop(x, y, 33, "sticky_piston", "south");
            }
            prop(36, y, 36, BEBEN_KABLA, "west");
            prop(27, y, 36, BEBEN_KABLA, "east");
            // kotłownia x 41-63
            prop(45, y, 34, MASZYNA, "south");
            prop(50, y, 34, MASZYNA, "south");
            prop(58, y, 34, MASZYNA, "south");
            fill(61, y, 33, 63, y + 2, 34, "bricks");
            set(62, y + 1, 35, "furnace[facing=south,lit=false]");
            // składzik x 65-84: kartony i graty
            for (int x = 66; x <= 83; x += 2) {
                prop(x, y, 33, chance(0.5) ? KARTONY : PALETA, "south");
            }
            prop(70, y, 36, WOZEK_INWALIDZKI, "north");
            prop(80, y, 36, LOZKO_SZPITALNE, "north");
            // kostnica x 15-29 / z 42-46: stoły sekcyjne i chłodnie w ścianie
            for (int x = 17; x <= 27; x += 5) {
                prop(x, y, 44, STOL_OPERACYJNY, "north");
            }
            for (int x = 15; x <= 29; x++) {
                if (x % 2 == 1) {
                    set(x, y + 1, 46, "iron_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]");
                }
            }
            f.sink(29, y, 42, "east");
            sign(28, y + 2, 42, "north", "", "KOSTNICA", "WSTĘP", "WZBRONIONY");
            // magazyn pościeli x 31-45: łóżka szabrowników, worki z bielizną, pralki
            bed(32, y, 45, "west");
            bed(35, y, 45, "west");
            for (int x = 38; x <= 44; x += 2) {
                prop(x, y, 46, WORKI, "north");
            }
            prop(44, y, 42, PRALKA, "west");
            prop(31, y, 42, REGAL_MAGAZYNOWY, "east");
            f.camp(41, y, 43, "west");
            // archiwum x 47-61
            for (int x = 48; x <= 60; x += 2) {
                prop(x, y, 46, "chiseled_bookshelf", "north");
                if (x % 4 == 0) {
                    prop(x, y, 43, "chiseled_bookshelf", "south");
                }
            }
            // zalane piwnice x 63-94: kałuże
            for (int x = 64; x <= 93; x++) {
                for (int z = 42; z <= 46; z++) {
                    if (chance(0.35)) {
                        set(x, B, z, "water");
                    }
                }
            }
            for (int x = 75; x <= 92; x += 4) {
                prop(x, y, 46, KARTONY, "north");
            }
        }

        // ------------------------------------------------------------------ blok główny

        private void mainBlock() {
            building(MX1, MZ1, MX2, MZ2, FLOORS, ROOF, white);
            for (int y : FLOORS) {
                fill(MX1 + 1, y + 1, NORTH_WALL, MX2 - 1, y + 5, NORTH_WALL, white);
                fill(MX1 + 1, y + 1, SOUTH_WALL, MX2 - 1, y + 5, SOUTH_WALL, white);
                for (int x : NORTH_X) {
                    fill(x, y + 1, MZ1 + 1, x, y + 5, NORTH_WALL, white);
                }
                for (int x : SOUTH_X) {
                    fill(x, y + 1, SOUTH_WALL, x, y + 5, MZ2 - 1, white);
                }
                for (int x = 17; x <= 92; x += 6) {
                    set(x, y + 5, 39, "lantern[hanging=true,waterlogged=false]");
                }
            }
            // parter: wejście z izby przyjęć (hol x 49-55 otwarty na korytarz), wyjście do parku
            fill(49, 1, NORTH_WALL, 55, 4, NORTH_WALL, "air");
            fill(MX1 + 1, 0, MZ1, MX1 + 1, 0, MZ1, "white_concrete");
            door(50, MZ2, 51, MZ2, 0);
            door(MX1, 39, MX1, 40, 0);
            door(MX2, 39, MX2, 40, 0);
            sign(52, 3, 41, "north", "", "WYJŚCIE", "DO PARKU", "");
        }

        private void emergency() {
            int x1 = 44;
            int x2 = 63;
            int z1 = 20;
            int z2 = 32;
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z < z2; z++) {
                    boolean edge = x == x1 || x == x2 || z == z1;
                    if (edge) {
                        fill(x, 0, z, x, 6, z, white);
                        set(x, 7, z, "smooth_stone_slab[type=bottom,waterlogged=false]");
                    } else {
                        set(x, 0, z, lino.next());
                        fill(x, 1, z, x, 5, z, "air");
                        set(x, 6, z, "gray_concrete");
                    }
                }
            }
            for (int x = x1 + 2; x <= x2 - 2; x += 3) {
                set(x, 2, z1, pane(true));
                set(x, 3, z1, pane(true));
            }
            // szerokie drzwi od podjazdu i przejście do holu bloku
            fill(52, 1, z1, 55, 3, z1, "air");
            fill(50, 1, MZ1, 54, 3, MZ1, "air");
            // zawalony strop nad rejestracją
            for (int x = 46; x <= 49; x++) {
                for (int z = 22; z <= 24; z++) {
                    set(x, 6, z, "air");
                    if (chance(0.6)) {
                        set(x, 1, z, rubble.next());
                    }
                }
            }
            // rejestracja: lada z okienkiem
            for (int x = 46; x <= 50; x++) {
                prop(x, 1, 27, "jack_o_lantern", "north");
            }
            prop(47, 1, 29, KRZESLO_BIUROWE, "north");
            prop(49, 1, 29, "chiseled_bookshelf", "north");
            prop(45, 1, 30, "chiseled_bookshelf", "east");
            // poczekalnia: rzędy krzeseł
            for (int z = 23; z <= 27; z += 2) {
                f.bench(56, 1, z, 5, true, "south", "birch");
            }
            prop(62, 1, 22, KALORYFER, "west");
            // boks zabiegowy x 57-62 / z 29-31 za ścianką
            fill(57, 1, 28, 62, 3, 28, "white_stained_glass_pane[east=true,north=false,south=false,waterlogged=false,west=true]");
            set(60, 1, 28, "air");
            set(60, 2, 28, "air");
            set(60, 3, 28, "air");
            prop(58, 1, 30, LOZKO_SZPITALNE, "east");
            prop(62, 1, 30, LOZKO_SZPITALNE, "west");
            prop(58, 1, 31, "brewing_stand", "east");
            // obóz szabrowników w kącie sali reanimacyjnej
            bed(45, 1, 22, "east");
            bed(45, 1, 24, "east");
            prop(45, 1, 26, WORKI, "east");
            set(48, 1, 25, "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]");
            sign(53, 3, 31, "south", "", "ODDZIAŁY", "SCHODY >", "");
        }

        private void cores() {
            core(WEST_CORE, CORE_Z, new int[]{B, 0, 6, 12, 18, 24}, ROOF);
            core(EAST_CORE, CORE_Z, new int[]{0, 6, 12, 18, 24}, ROOF);
        }

        // ------------------------------------------------------------------ sale

        private void wards() {
            Kind[][] north = {
                    {Kind.RTG, Kind.LAB, Kind.LAB, Kind.HOL, Kind.GABINET, Kind.GABINET, Kind.MAGAZYN, Kind.WC},
                    {Kind.SALA, Kind.SALA, Kind.ZABIEGOWY, Kind.SALA, Kind.DYZURKA, Kind.SALA, Kind.SALA, Kind.WC},
                    {Kind.SALA, Kind.ZABIEGOWY, Kind.SALA, Kind.SALA, Kind.DYZURKA, Kind.SALA, Kind.MAGAZYN, Kind.WC},
                    {Kind.SALA, Kind.SALA, Kind.SALA, Kind.ZABIEGOWY, Kind.DYZURKA, Kind.PUSTY, Kind.PUSTY, Kind.WC},
                    {Kind.ARCHIWUM, Kind.SEKRETARIAT, Kind.DYREKTOR, Kind.GABINET, Kind.KAPLICZKA, Kind.ARCHIWUM, Kind.PUSTY, Kind.WC}};
            Kind[][] south = {
                    {Kind.WC, Kind.GABINET, Kind.GABINET, Kind.POCZEKALNIA, Kind.PRZEJSCIE, Kind.GABINET, Kind.PUSTY, Kind.RTG, Kind.MAGAZYN, Kind.WC},
                    {Kind.WC, Kind.SALA, Kind.SALA, Kind.ZABIEGOWY, Kind.SALA, Kind.SALA, Kind.PRZEJSCIE, Kind.SALA, Kind.MAGAZYN, Kind.SALA},
                    {Kind.WC, Kind.SALA, Kind.SALA, Kind.SALA, Kind.MAGAZYN, Kind.SALA, Kind.SALA, Kind.ZABIEGOWY, Kind.SALA, Kind.SALA},
                    {Kind.WC, Kind.SALA, Kind.SALA, Kind.MAGAZYN, Kind.SALA, Kind.SALA, Kind.PUSTY, Kind.PUSTY, Kind.SALA, Kind.SALA},
                    {Kind.WC, Kind.ARCHIWUM, Kind.KONFERENCJA, Kind.KONFERENCJA, Kind.GABINET, Kind.SEKRETARIAT, Kind.PUSTY, Kind.ARCHIWUM, Kind.GABINET, Kind.MAGAZYN}};
            for (int fi = 0; fi < FLOORS.length; fi++) {
                int y = FLOORS[fi];
                for (int i = 0; i + 1 < NORTH_X.length; i++) {
                    room(NORTH_X[i] + 1, NORTH_X[i + 1] - 1, y, true, north[fi][i], fi);
                }
                for (int i = 0; i + 1 < SOUTH_X.length; i++) {
                    room(SOUTH_X[i] + 1, SOUTH_X[i + 1] - 1, y, false, south[fi][i], fi);
                }
            }
            // sala konferencyjna na 4 piętrze: dwie sale połączone
            fill(38, FLOORS[4] + 1, 42, 38, FLOORS[4] + 4, 46, "air");
            for (int x = 34; x <= 42; x += 2) {
                prop(x, FLOORS[4] + 1, 44, STOL_ODPRAW, "south");
                prop(x, FLOORS[4] + 1, 43, KRZESLO_BIUROWE, "south");
                prop(x, FLOORS[4] + 1, 45, KRZESLO_BIUROWE, "north");
            }
        }

        /**
         * Sala między ścianami (wnętrze x a..b) na kondygnacji y. Drzwi do korytarza przy x = a + 1, kolumna a + 1
         * i rząd przy drzwiach zostają wolne.
         */
        private void room(int a, int b, int y, boolean north, Kind k, int floor) {
            int wallZ = north ? NORTH_WALL : SOUTH_WALL;
            int far = north ? MZ1 + 1 : MZ2 - 1;            // rząd przy oknie
            int mid = north ? MZ1 + 3 : MZ2 - 3;
            int near = north ? NORTH_WALL - 1 : SOUTH_WALL + 1;
            String in = north ? "south" : "north";           // meble przy oknie patrzą do sali
            String out = north ? "north" : "south";
            int fy = y + 1;
            if (k != Kind.HOL) {
                door(a + 1, wallZ, a + 1, wallZ, y);
            }
            switch (k) {
                case SALA -> {
                    for (int x = a + 2; x <= b; x += 2) {
                        prop(x, fy, far, LOZKO_SZPITALNE, in);
                    }
                    for (int x = a + 3; x <= b; x += 2) {
                        prop(x, fy, far, "brewing_stand", in);
                    }
                    if (b - a >= 6) {
                        prop(a + 3, fy, mid, LOZKO_SZPITALNE, in);
                        prop(a + 5, fy, mid, LOZKO_SZPITALNE, in);
                    }
                    if (chance(0.4)) {
                        prop(b, fy, near, WOZEK_INWALIDZKI, out);
                    }
                }
                case DYZURKA -> {
                    prop(a + 2, fy, near, "jack_o_lantern", out);
                    prop(a + 3, fy, near, "jack_o_lantern", out);
                    prop(a + 3, fy, mid, KRZESLO_BIUROWE, out);
                    prop(b, fy, far, "chiseled_bookshelf", in);
                    prop(b - 1, fy, far, "chiseled_bookshelf", in);
                    prop(a + 2, fy, far, LODOWKA_DOMOWA, in);
                    prop(b, fy, mid, KANAPA, "west");
                }
                case ZABIEGOWY -> {
                    prop(a + 4, fy, mid, STOL_OPERACYJNY, in);
                    prop(a + 3, fy, mid, "brewing_stand", in);
                    f.sink(b, fy, far, "east");
                    prop(a + 2, fy, far, SPIND, in);
                    prop(b, fy, near, REGAL_MAGAZYNOWY, out);
                    prop(a + 5, fy, far, LAMPA, in);
                }
                case WC -> {
                    for (int x = a + 2; x <= b; x++) {
                        f.toilet(x, fy, far, out);
                    }
                    if (b - a >= 3) {
                        f.sink(b, fy, mid, "east");
                    }
                }
                case MAGAZYN -> {
                    for (int x = a + 2; x <= b; x += 2) {
                        prop(x, fy, far, REGAL_MAGAZYNOWY, in);
                    }
                    prop(b, fy, near, chance(0.5) ? PRALKA : WORKI, out);
                    prop(a + 3, fy, mid, KARTONY, in);
                }
                case GABINET -> {
                    prop(a + 3, fy, far, "lectern", in);
                    prop(a + 3, fy, mid, KRZESLO_BIUROWE, out);
                    prop(b, fy, far, LOZKO_SZPITALNE, in);
                    prop(b, fy, near, SZAFA, out);
                    prop(a + 5, fy, far, KALORYFER, in);
                }
                case POCZEKALNIA -> {
                    f.bench(a + 2, fy, far, b - a - 1, true, out, "birch");
                    f.bench(a + 3, fy, mid, b - a - 2, true, out, "birch");
                }
                case RTG -> {
                    prop(a + 4, fy, mid, STOL_OPERACYJNY, in);
                    prop(a + 4, fy, far, MASZYNA, in);
                    prop(b, fy, far, "lectern", in);
                    fill(a + 2, fy, near - (north ? 1 : -1), a + 2, fy + 1, near - (north ? 1 : -1), "iron_block"); // osłona
                }
                case LAB -> {
                    for (int x = a + 2; x <= b; x++) {
                        prop(x, fy, far, x % 2 == 0 ? STOL : "brewing_stand", in);
                    }
                    prop(b, fy, near, LODOWKA_DOMOWA, out);
                    prop(a + 3, fy, mid, KRZESLO, in);
                }
                case DYREKTOR -> {
                    prop(a + 4, fy, mid, "lectern", out);
                    prop(a + 4, fy, mid + (north ? -1 : 1), FOTEL, out);
                    prop(a + 2, fy, far, SZAFA, in);
                    prop(b, fy, far, KANAPA, in);
                    prop(b - 1, fy, far, KANAPA, in);
                    prop(b, fy, near, "chiseled_bookshelf", out);
                    prop(a + 5, fy, far, KALORYFER, in);
                }
                case SEKRETARIAT -> {
                    prop(a + 3, fy, mid, "lectern", out);
                    prop(a + 3, fy, mid + (north ? -1 : 1), KRZESLO_BIUROWE, out);
                    prop(b, fy, far, "chiseled_bookshelf", in);
                    prop(b - 1, fy, far, "chiseled_bookshelf", in);
                    prop(a + 2, fy, far, KALORYFER, in);
                }
                case KONFERENCJA -> {
                    prop(b, fy, far, KALORYFER, in);
                }
                case ARCHIWUM -> {
                    for (int x = a + 2; x <= b; x++) {
                        prop(x, fy, far, "chiseled_bookshelf", in);
                        if (x % 2 == 0) {
                            prop(x, fy, mid, "chiseled_bookshelf", in);
                        }
                    }
                }
                case PUSTY -> {
                    for (int i = 0; i < 3; i++) {
                        int x = a + 2 + rnd.nextInt(Math.max(1, b - a - 1));
                        int z = north ? MZ1 + 1 + rnd.nextInt(3) : MZ2 - 1 - rnd.nextInt(3);
                        if (air(x, fy, z)) {
                            prop(x, fy, z, chance(0.5) ? GRUZ : KARTONY, in);
                        }
                    }
                }
                case PRZEJSCIE -> {
                    // korytarzyk do łącznika (1 p.) albo do parku (parter): drzwi na obu końcach
                }
                case HOL -> {
                    f.bench(a + 1, fy, far, 3, true, out, "birch");
                    prop(b, fy, far, KALORYFER, in);
                }
                case KAPLICZKA -> {
                    for (int x = a + 2; x <= b; x++) {
                        set(x, fy, far, "candle[candles=" + (1 + rnd.nextInt(3)) + ",lit=false,waterlogged=false]");
                    }
                    f.bench(a + 2, fy, mid, b - a - 1, true, out, "spruce");
                }
            }
        }

        // ------------------------------------------------------------------ dach

        private void roof() {
            int y = ROOF;
            // lądowisko: żółty okrąg z literą H
            int cx = 50;
            int cz = 40;
            for (int x = cx - 7; x <= cx + 7; x++) {
                for (int z = cz - 7; z <= cz + 7; z++) {
                    double d = Math.hypot(x - cx, z - cz);
                    if (z > MZ1 && z < MZ2) {
                        set(x, y, z, d >= 5.5 && d < 6.6 ? "yellow_concrete" : "gray_concrete");
                    }
                }
            }
            for (int z = cz - 3; z <= cz + 3; z++) {
                set(cx - 2, y, z, "white_concrete");
                set(cx + 2, y, z, "white_concrete");
            }
            set(cx - 1, y, cz, "white_concrete");
            set(cx, y, cz, "white_concrete");
            set(cx + 1, y, cz, "white_concrete");
            // maszynownia i wentylatory
            fill(66, y + 1, 34, 72, y + 4, 38, "white_concrete");
            fill(67, y + 1, 35, 71, y + 3, 37, "air");
            door(69, 38, 69, 38, y);
            prop(68, y + 1, 35, MASZYNA, "south");
            prop(70, y + 1, 35, "sticky_piston", "south");
            for (int x : new int[]{30, 36, 76}) {
                fill(x, y + 1, 44, x + 1, y + 2, 45, "iron_block");
                set(x, y + 3, 44, "iron_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]");
            }
            // obóz na dachu i wiatrochron z worków
            f.camp(80, y + 1, 42, "west");
            for (int z = 40; z <= 44; z++) {
                prop(77, y + 1, z, WORKI, "west");
            }
            // zawalony fragment dachu nad 4 piętrem (od zachodu)
            for (int x = 27; x <= 31; x++) {
                for (int z = 43; z <= 46; z++) {
                    if (chance(0.8)) {
                        set(x, y, z, "air");
                        if (chance(0.5)) {
                            set(x, FLOORS[4] + 1, z, rubble.next());
                        }
                    }
                }
            }
            sign(cx, y + 1, cz + 7, "south", "", "LĄDOWISKO", "LPR", "");
        }

        // ------------------------------------------------------------------ łącznik i pawilon

        /** Przeszklony łącznik na 1 piętrze między blokiem a pawilonem; pod nim przejście do parku. */
        private void link() {
            int y = FLOORS[1];
            for (int z = MZ2; z <= 56; z++) {
                for (int x = 65; x <= 69; x++) {
                    boolean side = x == 65 || x == 69;
                    set(x, y, z, side ? "white_concrete" : lino.next());
                    set(x, y + 5, z, "gray_concrete");
                    if (side) {
                        set(x, y + 1, z, "white_concrete");
                        set(x, y + 2, z, z % 3 == 0 ? "white_concrete" : pane(false));
                        set(x, y + 3, z, z % 3 == 0 ? "white_concrete" : pane(false));
                        set(x, y + 4, z, "white_concrete");
                    } else {
                        fill(x, y + 1, z, x, y + 4, z, "air");
                    }
                }
            }
            for (int z : new int[]{50, 53}) {
                fill(65, 1, z, 65, y - 1, z, "white_concrete");
                fill(69, 1, z, 69, y - 1, z, "white_concrete");
            }
            fill(66, y + 1, MZ2, 68, y + 3, MZ2, "air");
            fill(66, y + 1, 56, 68, y + 3, 56, "air");
            // ślady walki w łączniku
            prop(67, y + 1, 51, WOZEK_INWALIDZKI, "south");
            prop(66, y + 1, 53, LOZKO_SZPITALNE, "east");
        }

        private void pavilion() {
            int x1 = 56;
            int x2 = 85;
            int z1 = 56;
            int z2 = 75;
            building(x1, z1, x2, z2, new int[]{0, 6}, 12, white);
            int y0 = 1;
            int y1 = 7;
            // korytarz z 62-64, ściany z 61 i z 65 na obu kondygnacjach
            for (int y : new int[]{0, 6}) {
                fill(x1 + 1, y + 1, 61, 75, y + 5, 61, white);
                fill(x1 + 1, y + 1, 65, 75, y + 5, 65, white);
                fill(70, y + 1, 66, 70, y + 5, z2 - 1, white);
            }
            door(60, z1, 61, z1, 0);
            door(x1, 63, x1, 64, 0);
            // parter: poczekalnia przychodni z 57-60, apteka x 57-69 / z 66-74, zaplecze x 71-75
            door(63, 61, 64, 61, 0);
            door(63, 65, 63, 65, 0);
            door(72, 65, 72, 65, 0);
            door(70, 72, 70, 72, 0);
            f.bench(58, y0, 57, 5, true, "north", "birch");
            prop(67, y0, 57, KALORYFER, "south");
            prop(74, y0, 57, "lectern", "south");
            prop(74, y0, 58, KRZESLO_BIUROWE, "north");
            // apteka: okienko (lada), regały z lekami, kartoteka
            for (int x = 57; x <= 62; x++) {
                prop(x, y0, 67, "jack_o_lantern", "north");
            }
            for (int x = 58; x <= 68; x += 2) {
                prop(x, y0, 74, REGAL_MAGAZYNOWY, "north");
            }
            for (int z = 69; z <= 72; z++) {
                prop(57, y0, z, "bookshelf", "east");
            }
            prop(64, y0, 70, "chiseled_bookshelf", "south");
            prop(65, y0, 70, "chiseled_bookshelf", "south");
            prop(69, y0, 67, LODOWKA_DOMOWA, "west");
            sign(63, 3, 66, "north", "", "APTEKA", "SZPITALNA", "");
            // zaplecze apteki: legowisko szabrownika
            bed(72, y0, 73, "east");
            prop(75, y0, 74, WORKI, "west");
            prop(71, y0, 67, KARTONY, "south");
            // piętro: sala pooperacyjna z 57-60, dwie sale operacyjne, sterylizacja x 71-75
            door(59, 67, 59, 67, 6);
            door(60, 61, 61, 61, 6);
            door(63, 65, 64, 65, 6);
            door(72, 65, 72, 65, 6);
            for (int x = 58; x <= 74; x += 3) {
                prop(x, y1, 57, LOZKO_SZPITALNE, "south");
                prop(x + 1, y1, 57, "brewing_stand", "south");
            }
            fill(63, y1, 66, 63, y1 + 4, z2 - 1, white);
            door(63, 69, 63, 69, 6);
            for (int xc : new int[]{60, 67}) {
                prop(xc, y1, 70, STOL_OPERACYJNY, "north");
                prop(xc, y1, 72, LAMPA, "north");
                prop(xc - 1, y1, 70, "brewing_stand", "east");
                prop(xc + 1, y1, 74, MASZYNA, "north");
                set(xc, y1 + 4, 70, "sea_lantern");
            }
            f.sink(71, y1, 66, "north");
            f.sink(72, y1, 66, "north");
            prop(75, y1, 70, REGAL_MAGAZYNOWY, "west");
            prop(75, y1, 72, SPIND, "west");
            sign(66, 9, 65, "north", "", "BLOK", "OPERACYJNY", "");
            // klatka po wschodniej stronie
            core(79, 57, new int[]{0, 6}, 12);
        }

        /** Zjazd do kostnicy: rampa x 16-19 z podwórza do drzwi piwnicy w z 47. */
        private void morgueRamp() {
            fill(15, B, 48, 20, 0, 54, "stone_bricks");
            for (int k = 0; k <= 6; k++) {
                int z = 48 + k;
                for (int x = 16; x <= 19; x++) {
                    int yStep = B + k;
                    fill(x, yStep + 1, z, x, 2, z, "air");
                    if (k == 0) {
                        set(x, B, z, "polished_andesite");
                    } else {
                        set(x, yStep, z, "stone_brick_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]");
                    }
                }
            }
            for (int z = 48; z <= 54; z++) {
                set(15, 1, z, "iron_bars");
                set(20, 1, z, "iron_bars");
            }
            fill(16, B + 1, MZ2, 19, B + 3, MZ2, "air");
            sign(21, 2, 54, "south", "", "KOSTNICA", "ZJAZD", "");
        }

        // ------------------------------------------------------------------ zaplecze

        private void serviceBuilding() {
            int x1 = 8;
            int x2 = 34;
            int z1 = 60;
            int z2 = 80;
            building(x1, z1, x2, z2, new int[]{0}, 7, brick);
            fill(21, 1, z1 + 1, 21, 6, z2 - 1, brick);
            fill(22, 1, 71, x2 - 1, 6, 71, brick);
            door(14, z1, 15, z1, 0);
            door(27, z1, 28, z1, 0);
            door(21, 66, 21, 66, 0);
            door(25, 71, 26, 71, 0);
            // kuchnia
            for (int z = 62; z <= 72; z += 2) {
                f.stove(9, 1, z, "east");
            }
            for (int x = 12; x <= 18; x += 3) {
                prop(x, 1, 68, STOL, "south");
                prop(x, 1, 75, GARNEK, "south");
            }
            prop(20, 1, 79, LODOWKA_DOMOWA, "north");
            prop(9, 1, 79, REGAL_MAGAZYNOWY, "east");
            // pralnia
            for (int x = 22; x <= 33; x += 2) {
                prop(x, 1, 70, PRALKA, "north");
            }
            prop(33, 1, 62, WORKI, "west");
            prop(33, 1, 64, WORKI, "west");
            // kotłownia z kominem
            prop(24, 1, 76, MASZYNA, "south");
            prop(28, 1, 76, MASZYNA, "south");
            fill(31, 1, 77, 33, 18, 79, "bricks");
            fill(32, 8, 78, 32, 18, 78, "air");
            set(30, 1, 74, "furnace[facing=west,lit=false]");
        }

        private void chapel() {
            int x1 = 90;
            int x2 = 101;
            int z1 = 58;
            int z2 = 74;
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    set(x, 0, z, edge ? "stone_bricks" : "polished_andesite");
                    if (edge) {
                        fill(x, 1, z, x, 6, z, chance(0.15) ? "cracked_stone_bricks" : "stone_bricks");
                    } else {
                        fill(x, 1, z, x, 6, z, "air");
                    }
                }
            }
            // dach dwuspadowy
            for (int k = 0; k <= 6; k++) {
                for (int z = z1 - 1; z <= z2 + 1; z++) {
                    set(x1 + k, 7 + k, z, "dark_oak_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
                    set(x2 - k, 7 + k, z, "dark_oak_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]");
                }
            }
            for (int z = z1; z <= z2; z += 4) {
                if (chance(0.5)) {
                    set(x1 + 3, 10, z, "air"); // dziury w dachu
                }
            }
            door(95, z1, 96, z1, 0);
            for (int z = z1 + 3; z <= z2 - 3; z += 3) {
                set(x1, 3, z, "red_stained_glass_pane[east=false,north=true,south=true,waterlogged=false,west=false]");
                set(x2, 3, z, "blue_stained_glass_pane[east=false,north=true,south=true,waterlogged=false,west=false]");
            }
            for (int z = 61; z <= 69; z += 2) {
                f.bench(92, 1, z, 3, true, "north", "spruce");
                f.bench(97, 1, z, 3, true, "north", "spruce");
            }
            fill(94, 1, 72, 97, 1, 72, "smooth_quartz");
            set(95, 2, 72, "candle[candles=4,lit=false,waterlogged=false]");
            set(96, 2, 72, "candle[candles=2,lit=false,waterlogged=false]");
            fill(95, 3, 73, 96, 3, 73, "spruce_planks");
            fill(96, 2, 73, 96, 5, 73, "spruce_planks");
            fill(95, 4, 73, 97, 4, 73, "spruce_planks");
            fill(95, 14, 66, 95, 16, 66, "spruce_fence");
            sign(95, 3, z1 - 1, "north", "", "KAPLICA", "SZPITALNA", "");
        }

        private void park() {
            for (int x = 36; x <= 54; x++) {
                for (int z = 49; z <= 86; z++) {
                    if (!inside(x, z) || fenceCell(x, z)) {
                        continue;
                    }
                    if (x == 50 || x == 51 || z == 66) {
                        set(x, 0, z, "gravel");
                        set(x, 1, z, "air");
                    }
                }
            }
            for (int[] t : new int[][]{{39, 52}, {44, 56}, {38, 61}, {54, 52}, {40, 72}, {44, 83}, {54, 80}, {37, 79}}) {
                if (inside(t[0], t[1])) {
                    tree(t[0], t[1], true);
                }
            }
            f.bench(47, 1, 58, 3, false, "west", "oak");
            f.bench(53, 1, 60, 3, false, "east", "oak");
            f.bench(40, 1, 65, 3, true, "north", "oak");
            // altana
            int ax = 46;
            int az = 76;
            for (int[] p : new int[][]{{ax - 2, az - 2}, {ax + 2, az - 2}, {ax - 2, az + 2}, {ax + 2, az + 2}}) {
                fill(p[0], 1, p[1], p[0], 3, p[1], "oak_fence");
            }
            fill(ax - 2, 4, az - 2, ax + 2, 4, az + 2, "oak_slab[type=bottom,waterlogged=false]");
            fill(ax - 1, 0, az - 1, ax + 1, 0, az + 1, "oak_planks");
            prop(ax, 1, az, STOL, "south");
            prop(ax - 1, 1, az, KRZESLO, "east");
            prop(ax + 1, 1, az, KRZESLO, "west");
            // sucha fontanna
            fill(48, 0, 69, 53, 0, 72, "stone_bricks");
            fill(49, 0, 70, 52, 0, 71, "mud");
            set(50, 1, 70, "stone_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]");
        }

        // ------------------------------------------------------------------ zniszczenia i ślady

        private void damage() {
            // zawalony strop na 3 piętrze (wschód) aż do 2 piętra
            for (int x = 71; x <= 77; x++) {
                for (int z = 42; z <= 46; z++) {
                    if (chance(0.8)) {
                        set(x, FLOORS[3], z, "air");
                        if (chance(0.6)) {
                            set(x, FLOORS[2] + 1, z, rubble.next());
                        }
                    }
                }
            }
            // dziury w elewacji po ostrzale
            for (int i = 0; i < 10; i++) {
                int x = MX1 + 3 + rnd.nextInt(MX2 - MX1 - 6);
                int y = FLOORS[rnd.nextInt(FLOORS.length)] + 2;
                int z = chance(0.5) ? MZ1 : MZ2;
                fill(x, y, z, x + 1, y + 1, z, "air");
            }
            // gruz, pajęczyny i zeschłe krzaki
            for (int i = 0; i < 260; i++) {
                int x = MX1 + 1 + rnd.nextInt(MX2 - MX1 - 1);
                int z = MZ1 + 1 + rnd.nextInt(MZ2 - MZ1 - 1);
                int y = FLOORS[rnd.nextInt(FLOORS.length)] + (chance(0.5) ? 1 : 4);
                if (air(x, y, z) && z != 39 && z != 40) {
                    set(x, y, z, y % 6 == 1 ? (chance(0.5) ? rubble.next() : "cobweb") : "cobweb");
                }
            }
            for (int i = 0; i < 40; i++) {
                int x = 6 + rnd.nextInt(98);
                int z = 48 + rnd.nextInt(38);
                if (inside(x, z) && air(x, 1, z) && Weathering.isFullBlock(get(x, 0, z))) {
                    set(x, 1, z, chance(0.5) ? "dead_bush" : rubble.next());
                }
            }
            // pnącza na elewacji
            for (int i = 0; i < 40; i++) {
                int x = MX1 + rnd.nextInt(MX2 - MX1);
                int top = 4 + rnd.nextInt(16);
                for (int y = 1; y <= top; y++) {
                    if (air(x, y, MZ2 + 1)) {
                        set(x, y, MZ2 + 1, "vine[east=false,north=true,south=false,up=false,west=false]");
                    }
                }
            }
        }

        private void lifeSigns() {
            f.traces(45, 21, 62, 31, 1, 6, 6);
            f.traces(MX1 + 1, 39, MX2 - 1, 40, 1, 4, 6);
            f.traces(MX1 + 1, 39, MX2 - 1, 40, FLOORS[1] + 1, 4, 4);
            f.traces(MX1 + 1, 39, MX2 - 1, 40, FLOORS[2] + 1, 3, 4);
            f.traces(57, 66, 69, 74, 1, 2, 4);
            f.traces(15, 42, 29, 46, B + 1, 3, 2);
            f.graffiti(45, 21, 62, 31, 2, "NIE MA", "LEKARZY.", "NIE MA", "LEKÓW.");
            f.graffiti(MX1 + 1, 39, MX2 - 1, 40, FLOORS[2] + 2, "SALA 3:", "ZARAŻENI", "NIE OTWIERAĆ", "");
            f.graffiti(MX1 + 1, 39, MX2 - 1, 40, FLOORS[1] + 2, "DZIEŃ 12", "MAMA ŚPI", "JUŻ DŁUGO", "");
            f.graffiti(15, 42, 29, 46, B + 2, "ONI", "WSTAJĄ", "W NOCY", "");
        }

        // ------------------------------------------------------------------ łup

        private void crates() {
            // izba przyjęć i parking
            crateIn(45, 21, 62, 31, 1, "south", "izba-chorych");
            crateIn(45, 21, 62, 31, 1, "south", "izba-chorych");
            crateIn(45, 21, 62, 31, 1, "south", "parter");
            crateIn(6, 6, 46, 19, 1, "north", "plac");
            crateIn(60, 6, 100, 19, 1, "north", "plac");
            crate(57, 1, 13, "west", "plac");
            // parter bloku
            crateIn(15, 33, 47, 37, 1, "south", "parter");
            crateIn(57, 33, 79, 37, 1, "south", "parter");
            crateIn(15, 42, 53, 46, 1, "north", "izba-chorych");
            crateIn(55, 42, 94, 46, 1, "north", "parter");
            // oddziały 1-3: po cztery skrzynie na piętro
            for (int fi = 1; fi <= 3; fi++) {
                int y = FLOORS[fi] + 1;
                crateIn(25, 33, 55, 37, y, "south", "izba-chorych");
                crateIn(57, 33, 84, 37, y, "south", "izba-chorych");
                crateIn(15, 42, 53, 46, y, "north", "izba-chorych");
                crateIn(55, 42, 94, 46, y, "north", fi == 2 ? "parter" : "izba-chorych");
            }
            // dyrekcja
            crateIn(49, 33, 55, 37, FLOORS[4] + 1, "south", "dyrekcja");
            crateIn(31, 42, 45, 46, FLOORS[4] + 1, "north", "dyrekcja");
            crateIn(57, 33, 79, 37, FLOORS[4] + 1, "south", "parter");
            // dach
            crate(56, ROOF + 1, 34, "south", "ladowisko");
            crate(44, ROOF + 1, 46, "north", "ladowisko");
            crate(50, ROOF + 1, 43, "north", "zrzut");
            // pawilon
            crate(66, 1, 72, "north", "apteka");
            crate(61, 1, 73, "north", "apteka");
            crate(68, 1, 69, "west", "apteka");
            crate(59, 7, 73, "north", "blok-operacyjny");
            crate(66, 7, 73, "north", "blok-operacyjny");
            crate(74, 7, 67, "west", "blok-operacyjny");
            crateIn(57, 57, 75, 60, 1, "south", "izba-chorych");
            // łącznik
            crate(68, FLOORS[1] + 1, 49, "west", "izba-chorych");
            // piwnica
            crate(16, B + 1, 43, "east", "kostnica");
            crate(26, B + 1, 46, "north", "kostnica");
            crateIn(47, 42, 61, 46, B + 1, "north", "parter");
            crateIn(25, 33, 39, 37, B + 1, "south", "parter");
            // zaplecze
            crate(12, 1, 62, "south", "lada");
            crate(18, 1, 78, "north", "lada");
            crateIn(22, 61, 33, 69, 1, "south", "parter");
            crate(99, 1, 72, "west", "plac");
            crate(46, 1, 77, "north", "plac");
            crateIn(37, 49, 54, 86, 1, "north", "plac");
        }

        // ------------------------------------------------------------------ mieszkańcy AxonNPC2

        private void guard(int x, int y, int z, String facing, String role) {
            residents.add(() -> {
                for (int r = 0; r <= 5; r++) {
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) == r && freeFloor(x + dx, y, z + dz)) {
                                crate(x + dx, y, z + dz, facing, "npc-" + role);
                                return;
                            }
                        }
                    }
                }
            });
        }

        private void npcs() {
            guard(54, 1, 25, "north", "szabrownik");          // izba przyjęć, patroluje parter i parking
            guard(64, 1, 69, "north", "szabrownik");          // pilnuje apteki
            guard(22, B + 1, 43, "south", "szabrownik");      // kostnica, tylne wejście
            guard(42, FLOORS[1] + 1, 39, "south", "cpun");    // snuje się po 1 piętrze
            guard(70, FLOORS[2] + 1, 40, "north", "cpun");    // i po 2 piętrze
            guard(60, FLOORS[1] + 1, 36, "south", "sanitariusz"); // dyżurka na 1 piętrze
            // łóżko sanitariusza w dyżurce
            bed(62, FLOORS[1] + 1, 34, "west");
        }
    }
}
