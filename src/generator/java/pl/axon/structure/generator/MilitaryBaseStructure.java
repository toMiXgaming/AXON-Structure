package pl.axon.structure.generator;

import pl.axon.structure.api.Entrance;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;
import pl.axon.structure.core.Traits;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static pl.axon.structure.generator.Furniture.AMUNICJA;
import static pl.axon.structure.generator.Furniture.BEBEN_KABLA;
import static pl.axon.structure.generator.Furniture.BUTLE;
import static pl.axon.structure.generator.Furniture.FOTEL;
import static pl.axon.structure.generator.Furniture.GARNEK;
import static pl.axon.structure.generator.Furniture.GRUZ;
import static pl.axon.structure.generator.Furniture.KALORYFER;
import static pl.axon.structure.generator.Furniture.KARTONY;
import static pl.axon.structure.generator.Furniture.KRZESLO;
import static pl.axon.structure.generator.Furniture.KRZESLO_BIUROWE;
import static pl.axon.structure.generator.Furniture.LAMPA;
import static pl.axon.structure.generator.Furniture.LAWKA;
import static pl.axon.structure.generator.Furniture.LODOWKA_DOMOWA;
import static pl.axon.structure.generator.Furniture.LOZKO_SZPITALNE;
import static pl.axon.structure.generator.Furniture.MASZYNA;
import static pl.axon.structure.generator.Furniture.OPONY;
import static pl.axon.structure.generator.Furniture.PALETA;
import static pl.axon.structure.generator.Furniture.PRYCZA;
import static pl.axon.structure.generator.Furniture.REGAL_MAGAZYNOWY;
import static pl.axon.structure.generator.Furniture.SPIND;
import static pl.axon.structure.generator.Furniture.STOL;
import static pl.axon.structure.generator.Furniture.STOL_ODPRAW;
import static pl.axon.structure.generator.Furniture.SZAFA;
import static pl.axon.structure.generator.Furniture.TOKARKA;
import static pl.axon.structure.generator.Furniture.WORKI;
import static pl.axon.structure.generator.Furniture.WOZEK_INWALIDZKI;

/**
 * Jednostka wojskowa JW 2137 (wersja 2, zbudowana od zera): opuszczony, mocno zniszczony garnizon za
 * nieregularnym ogrodzeniem z betonowych płyt. Bardzo dobry loot (broń, amunicja) i pełne PvP.
 * <p>
 * Wysokości w kodzie liczone są od gruntu ({@code grunt: 14}): y = 0 to powierzchnia terenu, schron ma poziomy
 * na -6 (posadzka) i -12. Pod ziemią jest tylko skała i schron, bez zbędnych pustek.
 * <pre>
 *  brama z wartownią x 60-79 / z 4-16, droga główna x 72-77 na południe
 *  strefa koszarowa (z 10-48): dwa bloki koszar x 14-48, plac apelowy x 55-95, sztab x 100-125 / z 12-30,
 *                              stołówka x 100-125 / z 34-48, izba chorych x 128-142 / z 30-44
 *  strefa techniczna (z 56-84): warsztaty x 12-40, garaże x 46-90, magazyn mundurowy x 96-118,
 *                               kotłownia z kominem x 124-140, stacja paliw
 *  strefa bojowa (z 90-122): hangar x 12-44, lądowisko z wrakiem Mi-8 x 48-74, wieża obserwacyjna x 80-84,
 *                            trzy bunkry, strzelnica x 134-143, budka zejścia do schronu x 104-112 / z 88-97
 *  schron x 86-124 / z 90-122: poziom 1 (łączność, sypialnia, sala dowodzenia, magazyn, agregat),
 *                              poziom 2 (zbrojownia za kratą, skarbiec), wyjście awaryjne drabiną
 * </pre>
 */
public final class MilitaryBaseStructure implements StructureDefinition {

    private static final int WIDTH = 150;
    private static final int DEPTH = 130;
    private static final int G = 14;
    private static final int HEIGHT = G + 34;
    /** Posadzki schronu (blok pod stopami). */
    private static final int L1 = -6;
    private static final int L2 = -12;

    @Override
    public String id() {
        return "jednostka";
    }

    @Override
    public String displayName() {
        return "Jednostka wojskowa JW 2137";
    }

    @Override
    public String description() {
        return "Opuszczony garnizon za betonowym płotem: koszary, sztab, park maszyn, kotłownia, hangar, lądowisko "
                + "z wrakiem Mi-8, bunkry, strzelnica i dwupoziomowy schron ze zbrojownią";
    }

    @Override
    public Blueprint build(Random random) {
        Traits d = Traits.defaults();
        Traits traits = new Traits(List.of(new Entrance(74, 0, "north")), d.mapAllowed(), d.sizeClass(),
                Set.of("las", "rownina", "ustronnie"), d.climates(), false, d.tags());
        return new Builder(random).build().traits(traits);
    }

    private static final class Builder {
        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;
        private final Palette grass;
        private final Palette rock;
        private final Palette concrete;
        private final Palette olive;
        private final Palette brick;
        private final Palette rubble;
        private final Palette road;

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            grass = new Palette(rnd).add("grass_block", 14).add("coarse_dirt", 2).add("podzol", 1).add("dirt", 1);
            rock = new Palette(rnd).add("stone", 40).add("andesite", 1).add("tuff", 1);
            concrete = new Palette(rnd).add("light_gray_concrete", 10).add("gray_concrete", 2).add("cracked_stone_bricks", 1)
                    .add("andesite", 1);
            olive = new Palette(rnd).add("green_terracotta", 8).add("lime_terracotta", 1).add("brown_terracotta", 1)
                    .add("mossy_stone_bricks", 1);
            brick = new Palette(rnd).add("bricks", 10).add("granite", 1).add("cracked_stone_bricks", 1);
            rubble = new Palette(rnd).add("cobblestone", 4).add("tuff", 2).add("cracked_stone_bricks", 2)
                    .add("andesite", 1).add("gravel", 2);
            road = new Palette(rnd).add("gray_concrete", 8).add("andesite", 2).add("cobblestone", 1).add("gravel", 1);
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            fence();
            roads();
            gate();
            barracks(14, 26, false);
            barracks(32, 44, true);
            paradeGround();
            headquarters();
            canteen();
            infirmary();
            workshops();
            garages();
            storeroom();
            boilerHouse();
            fuel();
            hangar();
            helipad();
            tower();
            bunker(92, 106);
            bunker(106, 106);
            bunker(120, 104);
            range();
            shelter();
            damage();
            guards();
            stories();
            return bp;
        }

        // ------------------------------------------------------------------ narzędzia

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
            bp.sign(x, y + G, z, "spruce_wall_sign[facing=" + facing + ",waterlogged=false]", lines);
        }

        private boolean freeFloor(int x, int y, int z) {
            return bp.inBounds(x, y + G, z) && air(x, y, z) && air(x, y + 1, z)
                    && Weathering.isFullBlock(get(x, y - 1, z)) && !marker(x, y, z);
        }

        private boolean marker(int x, int y, int z) {
            Blueprint.Pos p = new Blueprint.Pos(x, y + G, z);
            Blueprint.Pos below = new Blueprint.Pos(x, y + G - 1, z);
            return bp.spawnPoints().stream().anyMatch(s -> s.pos().equals(p) || s.pos().equals(below));
        }

        private boolean nextToWall(int x, int y, int z) {
            return Weathering.isFullBlock(get(x + 1, y, z)) || Weathering.isFullBlock(get(x - 1, y, z))
                    || Weathering.isFullBlock(get(x, y, z + 1)) || Weathering.isFullBlock(get(x, y, z - 1));
        }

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

        /** Tafla szkła połączona z sąsiadami albo pusta (wybita). */
        private String pane(int x, int y, int z) {
            if (chance(0.45)) {
                return "air";
            }
            boolean ew = !air(x + 1, y, z) || !air(x - 1, y, z);
            return "glass_pane[east=" + ew + ",north=" + !ew + ",south=" + !ew + ",waterlogged=false,west=" + ew + "]";
        }

        /**
         * Budynek: ściany na obrysie, posadzki co {@code storey} kratek ({@code floors} kondygnacji), dach płaski,
         * okna co 3 kratki na każdej kondygnacji.
         */
        private void building(int x1, int z1, int x2, int z2, int floors, int storey, Palette walls, String floor) {
            int top = floors * storey;
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    set(x, 0, z, edge ? "stone_bricks" : floor);
                    for (int i = 1; i < floors; i++) {
                        set(x, i * storey, z, edge ? "stone_bricks" : "smooth_stone");
                    }
                    set(x, top, z, edge ? "stone_bricks" : "gray_concrete");
                    if (edge) {
                        for (int y = 1; y < top; y++) {
                            if (y % storey != 0) {
                                set(x, y, z, walls.next());
                            }
                        }
                        set(x, top + 1, z, "stone_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]");
                    } else {
                        fill(x, 1, z, x, top - 1, z, "air");
                        for (int i = 1; i < floors; i++) {
                            set(x, i * storey, z, "smooth_stone");
                        }
                    }
                }
            }
            for (int i = 0; i < floors; i++) {
                int y = i * storey;
                for (int x = x1 + 2; x <= x2 - 2; x += 3) {
                    for (int z : new int[]{z1, z2}) {
                        set(x, y + 2, z, pane(x, y + 2, z));
                        set(x, y + 3, z, pane(x, y + 3, z));
                    }
                }
                for (int z = z1 + 2; z <= z2 - 2; z += 3) {
                    for (int x : new int[]{x1, x2}) {
                        set(x, y + 2, z, pane(x, y + 2, z));
                        set(x, y + 3, z, pane(x, y + 3, z));
                    }
                }
            }
        }

        /** Otwór drzwiowy 1x2 (albo szerszy) na poziomie posadzki {@code y}. */
        private void door(int x1, int z1, int x2, int z2, int y) {
            fill(x1, y + 1, z1, x2, y + 2, z2, "air");
        }

        /** Schody wzdłuż +x: stopnie y+1 .. y+h, dwa rzędy z, otwór w stropie nad nimi. */
        private void stairsX(int x, int z, int y, int h) {
            for (int k = 0; k < h; k++) {
                for (int dz = 0; dz < 2; dz++) {
                    set(x + k, y + 1 + k, z + dz, "stone_brick_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
                    if (k > 0) {
                        fill(x + k, y + 1, z + dz, x + k, y + k, z + dz, "stone_bricks");
                    }
                }
            }
            fill(x, y + h, z, x + h - 2, y + h, z + 1, "air");
        }

        /** Łóżko do spania NPC (prawdziwe, Retrofit go nie zamienia, bo obok jest punkt NPC). */
        private void cot(int x, int y, int z, String facing) {
            f.bed(x, y, z, facing, "green");
        }

        // ------------------------------------------------------------------ teren i ogrodzenie

        /** Wnętrze ogrodzenia: prostokąt ze ściętymi narożnikami, różnej wielkości. */
        private static boolean inside(int x, int z) {
            if (x < 4 || x > 145 || z < 4 || z > 125) {
                return false;
            }
            return x + z >= 34 && (145 - x) + z >= 24 && x + (125 - z) >= 28 && (145 - x) + (125 - z) >= 14;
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
                    if (!inside(x, z) && chance(0.035)) {
                        tree(x, z);
                    } else if (chance(0.05)) {
                        set(x, 1, z, chance(0.7) ? "short_grass" : "fern");
                    }
                }
            }
        }

        private void tree(int x, int z) {
            if (x < 2 || z < 2 || x > WIDTH - 3 || z > DEPTH - 3) {
                return;
            }
            boolean spruce = chance(0.6);
            String log = spruce ? "spruce_log[axis=y]" : "birch_log[axis=y]";
            String leaves = (spruce ? "spruce" : "birch") + "_leaves[distance=1,persistent=true,waterlogged=false]";
            int h = 4 + rnd.nextInt(3);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int y = h - 2; y <= h + 1; y++) {
                        int r = y >= h ? 1 : 2;
                        if (Math.abs(dx) <= r && Math.abs(dz) <= r && air(x + dx, y, z + dz) && !inside(x + dx, z + dz)) {
                            set(x + dx, y, z + dz, leaves);
                        }
                    }
                }
            }
            fill(x, 1, z, x, h, z, log);
        }

        private void fence() {
            int i = 0;
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    if (!fenceCell(x, z)) {
                        continue;
                    }
                    i++;
                    fill(x, 1, z, x, 3, z, (x + z) % 4 == 0 ? "polished_andesite" : "light_gray_concrete");
                    set(x, 4, z, (x + z) % 4 == 0 ? "polished_andesite"
                            : chance(0.5) ? "iron_bars" : chance(0.5) ? "cobweb" : "air");
                }
            }
            // wyrwy w płocie
            fill(4, 1, 70, 4, 4, 73, "air");
            fill(98, 1, 125, 101, 4, 125, "air");
            fill(145, 1, 40, 145, 4, 42, "air");
            for (int z = 70; z <= 73; z++) {
                set(5, 1, z, rubble.next());
                set(3, 1, z, rubble.next());
            }
            // dwie wieżyczki wartownicze przy płocie
            watchPost(6, 47);
            watchPost(128, 112);
        }

        private void watchPost(int x, int z) {
            for (int[] leg : new int[][]{{x, z}, {x + 3, z}, {x, z + 3}, {x + 3, z + 3}}) {
                fill(leg[0], 1, leg[1], leg[0], 6, leg[1], "spruce_log[axis=y]");
            }
            fill(x, 7, z, x + 3, 7, z + 3, "spruce_planks");
            fill(x + 1, 1, z + 3, x + 1, 6, z + 3, "spruce_log[axis=y]");
            for (int y = 1; y <= 8; y++) {
                set(x + 1, y, z + 4, "ladder[facing=south,waterlogged=false]");
            }
            for (int dx = 0; dx <= 3; dx++) {
                set(x + dx, 8, z, "spruce_fence");
                set(x + dx, 8, z + 3, dx == 1 ? "air" : "spruce_fence");
            }
            set(x, 8, z + 1, "spruce_fence");
            set(x, 8, z + 2, "spruce_fence");
            set(x + 3, 8, z + 1, "spruce_fence");
            set(x + 3, 8, z + 2, "spruce_fence");
            fill(x, 10, z, x + 3, 10, z + 3, "spruce_slab[type=bottom,waterlogged=false]");
            for (int[] leg : new int[][]{{x, z}, {x + 3, z}, {x, z + 3}, {x + 3, z + 3}}) {
                set(leg[0], 9, leg[1], "spruce_fence");
            }
            crate(x + 2, 8, z + 1, "south", "wieze-wartownicze");
        }

        private void roads() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    boolean main = x >= 72 && x <= 77 && z <= 88;
                    boolean ring1 = z >= 50 && z <= 54 && x >= 8 && x <= 142;
                    boolean ring2 = z >= 84 && z <= 88 && x >= 8 && x <= 130;
                    if ((main || ring1 || ring2) && (inside(x, z) || main)) {
                        set(x, 0, z, chance(0.06) ? "mud" : road.next());
                        if (air(x, 1, z) == false && get(x, 1, z).contains("grass")) {
                            set(x, 1, z, "air");
                        }
                        if (get(x, 1, z).contains("fern") || get(x, 1, z).contains("short_grass")) {
                            set(x, 1, z, "air");
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------------ strefa koszarowa

        private void gate() {
            // szlaban i bramy
            fill(70, 1, 4, 70, 5, 4, "polished_andesite");
            fill(79, 1, 4, 79, 5, 4, "polished_andesite");
            fill(71, 1, 4, 78, 4, 4, "air");
            fill(71, 5, 4, 78, 5, 4, "red_concrete");
            set(74, 1, 6, "oak_fence");
            fill(74, 2, 6, 77, 2, 6, "white_concrete");
            sign(74, 3, 3, "north", "JEDNOSTKA", "WOJSKOWA", "JW 2137", "WSTĘP WZBRONIONY");
            // kozły i worki z piaskiem
            for (int x : new int[]{71, 78}) {
                prop(x, 1, 7, WORKI, "north");
                prop(x, 1, 8, WORKI, "north");
            }
            // wartownia x 60-69 / z 6-16
            building(60, 6, 69, 16, 1, 5, concrete, "polished_andesite");
            door(69, 10, 69, 11, 0);
            door(63, 6, 64, 6, 0);
            fill(60, 0, 6, 69, 0, 16, "polished_andesite");
            fill(64, 1, 7, 64, 4, 15, "light_gray_concrete");
            door(64, 9, 64, 10, 0);
            // dyżurka: okno na bramę, biurko, radiostacja
            prop(68, 1, 8, "lectern", "west");
            prop(67, 1, 8, KRZESLO_BIUROWE, "east");
            prop(68, 1, 14, "observer", "west");
            prop(65, 1, 15, SPIND, "north");
            prop(66, 1, 15, SPIND, "north");
            // pokój wypoczynku wartowników
            cot(61, 1, 7, "south");
            cot(62, 1, 13, "north");
            prop(61, 1, 11, STOL, "south");
            prop(62, 1, 11, KRZESLO, "west");
            prop(63, 1, 15, KALORYFER, "north");
            set(62, 4, 10, "lantern[hanging=true,waterlogged=false]");
            set(67, 4, 11, "lantern[hanging=true,waterlogged=false]");
            crateIn(65, 7, 68, 15, 1, "west", "parter");
        }

        /** Blok koszar x 14-48 na dwie kondygnacje, cztery sale na piętrze. */
        private void barracks(int z1, int z2, boolean ruined) {
            int x1 = 14;
            int x2 = 48;
            building(x1, z1, x2, z2, 2, 5, olive, "spruce_planks");
            int mid = (z1 + z2) / 2;
            door(x2, mid, x2, mid + 1, 0);
            door(31, ruined ? z1 : z2, 32, ruined ? z1 : z2, 0);
            for (int fl = 0; fl < 2; fl++) {
                int y = fl * 5;
                // ściany sal z przejściem przez środek
                for (int x : new int[]{22, 30, 38}) {
                    fill(x, y + 1, z1 + 1, x, y + 4, z2 - 1, "white_terracotta");
                    door(x, mid, x, mid + 1, y);
                }
                // sale: prycze pod ścianami, szafki, stół
                for (int rx : new int[]{23, 31, 39}) {
                    for (int i = 0; i < 3; i++) {
                        if (ruined && fl == 1 && rx == 39 && i > 0) {
                            continue;
                        }
                        prop(rx + 1 + i * 2, y + 1, z1 + 1, PRYCZA, "south");
                        prop(rx + 1 + i * 2, y + 1, z2 - 1, PRYCZA, "north");
                    }
                    prop(rx, y + 1, z1 + 2, SPIND, "east");
                    prop(rx + 3, y + 1, mid, STOL, "south");
                    prop(rx + 3, y + 1, mid - 1, KRZESLO, "south");
                    prop(rx + 3, y + 1, mid + 2, KRZESLO, "north");
                    set(rx + 3, y + 4, mid, "lantern[hanging=true,waterlogged=false]");
                }
                // pierwsza sala: umywalnia i schody
                f.sink(15, y + 1, z1 + 1, "north");
                f.sink(17, y + 1, z1 + 1, "north");
                f.toilet(15, y + 1, z2 - 1, "south");
                f.toilet(17, y + 1, z2 - 1, "south");
            }
            stairsX(16, mid - 1, 0, 5);
            sign(x2 + 1, 3, mid - 1, "east", "KOMPANIA", ruined ? "II" : "I", "", "");
            for (int fl = 0; fl < 2; fl++) {
                crateIn(23, z1 + 1, 47, z2 - 1, fl * 5 + 1, "south", fl == 0 ? "parter" : "strych");
                crateIn(23, z1 + 1, 47, z2 - 1, fl * 5 + 1, "south", "lada");
            }
            if (ruined) {
                // zawalony koniec: dach i strop zapadnięte, gruz na parterze
                for (int x = 40; x <= 47; x++) {
                    for (int z = z1 + 1; z <= z2 - 1; z++) {
                        if (x + z % 3 > 41) {
                            set(x, 10, z, "air");
                            if (chance(0.6)) {
                                set(x, 5, z, "air");
                            }
                            if (chance(0.5) && air(x, 1, z)) {
                                set(x, 1, z, rubble.next());
                            }
                        }
                    }
                }
            }
        }

        private void paradeGround() {
            for (int x = 55; x <= 95; x++) {
                for (int z = 20; z <= 46; z++) {
                    set(x, 0, z, chance(0.05) ? "cracked_stone_bricks" : chance(0.7) ? "gray_concrete" : "andesite");
                    if (get(x, 1, z).contains("grass") || get(x, 1, z).contains("fern")) {
                        set(x, 1, z, "air");
                    }
                }
            }
            for (int x = 57; x <= 93; x += 4) {
                set(x, 0, 30, "white_concrete");
                set(x, 0, 36, "white_concrete");
            }
            // maszt z flagą
            fill(75, 1, 33, 75, 12, 33, "iron_bars");
            fill(76, 10, 33, 78, 12, 33, "red_wool");
            fill(76, 11, 33, 78, 12, 33, "white_wool");
            set(75, 13, 33, "iron_block");
            // trybuna
            for (int r = 0; r < 3; r++) {
                fill(56 + r, r, 24, 56 + r, r, 42, "smooth_stone");
                fill(56 + r, r + 1, 24, 56 + r, r + 1, 42, "smooth_stone_slab[type=bottom,waterlogged=false]");
            }
            // leje po pociskach
            int[][] craters = {{64, 27}, {88, 40}, {82, 24}};
            for (int[] c : craters) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (dx * dx + dz * dz <= 5) {
                            set(c[0] + dx, 0, c[1] + dz, "coarse_dirt");
                            if (dx * dx + dz * dz <= 1) {
                                set(c[0] + dx, 0, c[1] + dz, "air");
                                set(c[0] + dx, -1, c[1] + dz, "gravel");
                            }
                        }
                    }
                }
            }
            // wraki na placu
            vehicle(86, 1, 30, false, "wrak_star_266");
            vehicle(60, 1, 44, true, "wrak_czolg");
            crateIn(57, 20, 94, 46, 1, "north", "plac");
            crateIn(57, 20, 94, 46, 1, "north", "plac");
        }

        private void headquarters() {
            int x1 = 100;
            int z1 = 12;
            int x2 = 125;
            int z2 = 30;
            building(x1, z1, x2, z2, 2, 5, brick, "polished_andesite");
            door(111, z1, 113, z1, 0);
            door(x1, 21, x1, 22, 0);
            // parter: hol, kancelaria (x 101-109), sala odpraw (x 115-124)
            fill(110, 1, z1 + 1, 110, 4, z2 - 1, "white_terracotta");
            fill(114, 1, z1 + 1, 114, 4, z2 - 1, "white_terracotta");
            door(110, 16, 110, 16, 0);
            door(114, 16, 114, 16, 0);
            for (int z = 14; z <= 28; z += 3) {
                prop(101, 1, z, "chiseled_bookshelf", "east");
            }
            prop(105, 1, 16, "lectern", "south");
            prop(105, 1, 17, KRZESLO_BIUROWE, "north");
            prop(105, 1, 23, "lectern", "south");
            prop(105, 1, 24, KRZESLO_BIUROWE, "north");
            prop(108, 1, 28, SZAFA, "west");
            for (int x = 117; x <= 121; x += 2) {
                prop(x, 1, 21, STOL_ODPRAW, "south");
                prop(x, 1, 19, KRZESLO, "south");
                prop(x, 1, 23, KRZESLO, "north");
            }
            prop(124, 1, 21, "observer", "west");
            stairsX(111, 25, 0, 5);
            // piętro: gabinet dowódcy (x 101-112), łączność (x 115-124)
            fill(113, 6, z1 + 1, 113, 9, z2 - 1, "white_terracotta");
            door(113, 20, 113, 20, 5);
            fill(113, 6, 25, 113, 8, 26, "air"); // wyjście ze schodów do łączności
            prop(104, 6, 16, "lectern", "south");
            prop(104, 6, 17, FOTEL, "north");
            prop(101, 6, 14, SZAFA, "east");
            prop(101, 6, 20, KALORYFER, "east");
            prop(106, 6, 27, Furniture.KANAPA, "north");
            prop(107, 6, 27, Furniture.KANAPA, "north");
            for (int x = 116; x <= 123; x += 2) {
                prop(x, 6, 13, "observer", "south");
            }
            prop(118, 6, 16, "lectern", "south");
            prop(124, 6, 25, "sticky_piston", "west");
            crate(102, 6, 13, "south", "sztab");
            crateIn(115, 13, 124, 29, 6, "north", "sztab");
            crateIn(101, 13, 109, 29, 1, "east", "parter");
            sign(112, 3, 11, "north", "", "SZTAB", "", "");
            // spalone skrzydło
            for (int x = 120; x <= 124; x++) {
                for (int z = 24; z <= 29; z++) {
                    set(x, 10, z, chance(0.7) ? "air" : "coal_block");
                    if (chance(0.3)) {
                        set(x, 6, z, "black_carpet");
                    }
                }
            }
        }

        private void canteen() {
            building(100, 34, 125, 48, 1, 6, brick, "smooth_stone");
            door(111, 34, 113, 34, 0);
            door(125, 44, 125, 45, 0);
            // kuchnia x 117-124
            fill(116, 1, 35, 116, 5, 47, "white_terracotta");
            door(116, 40, 116, 41, 0);
            for (int z = 36; z <= 44; z += 2) {
                prop(124, 1, z, "smoker", "west");
            }
            prop(124, 1, 46, LODOWKA_DOMOWA, "west");
            prop(118, 1, 36, GARNEK, "south");
            prop(120, 1, 47, REGAL_MAGAZYNOWY, "north");
            for (int z = 38; z <= 44; z++) {
                prop(117, 1, z, "jack_o_lantern", "west");
            }
            // sala: długie stoły z ławkami
            for (int z = 37; z <= 45; z += 4) {
                for (int x = 102; x <= 112; x++) {
                    prop(x, 1, z, STOL, "south");
                }
                for (int x = 102; x <= 110; x += 3) {
                    prop(x, 1, z - 1, LAWKA, "south");
                    prop(x + 1, 1, z - 1, LAWKA, "south");
                    prop(x + 2, 1, z - 1, LAWKA, "south");
                }
            }
            set(106, 5, 41, "lantern[hanging=true,waterlogged=false]");
            set(120, 5, 41, "lantern[hanging=true,waterlogged=false]");
            crateIn(117, 35, 124, 47, 1, "west", "lada");
            crateIn(101, 35, 115, 47, 1, "north", "parter");
            sign(112, 4, 33, "north", "", "STOŁÓWKA", "", "");
        }

        private void infirmary() {
            building(128, 30, 142, 44, 1, 5, concrete, "white_concrete");
            door(128, 36, 128, 37, 0);
            for (int x = 131; x <= 140; x += 3) {
                prop(x, 1, 31, LOZKO_SZPITALNE, "south");
                prop(x + 1, 1, 31, "brewing_stand", "south");
                prop(x, 1, 43, LOZKO_SZPITALNE, "north");
            }
            prop(141, 1, 37, SZAFA, "west");
            prop(141, 1, 38, "lectern", "west");
            prop(134, 1, 37, WOZEK_INWALIDZKI, "east");
            set(135, 4, 37, "lantern[hanging=true,waterlogged=false]");
            crateIn(129, 31, 141, 43, 1, "west", "izba-chorych");
            crateIn(129, 31, 141, 43, 1, "west", "izba-chorych");
            sign(127, 3, 38, "west", "", "IZBA", "CHORYCH", "");
        }

        // ------------------------------------------------------------------ strefa techniczna

        private void workshops() {
            building(12, 58, 40, 72, 1, 7, concrete, "gray_concrete");
            door(24, 58, 28, 58, 0);
            fill(24, 3, 58, 28, 4, 58, "air");
            // kanał naprawczy
            fill(18, -2, 63, 20, 0, 69, "air");
            fill(17, -3, 62, 21, -3, 70, "stone_bricks");
            fill(17, -2, 62, 17, 0, 70, "stone_bricks");
            fill(21, -2, 62, 21, 0, 70, "stone_bricks");
            fill(18, -2, 62, 20, 0, 62, "stone_bricks");
            fill(18, -2, 70, 20, 0, 70, "stone_bricks");
            for (int y = -2; y <= 0; y++) {
                set(19, y, 69, "ladder[facing=north,waterlogged=false]");
            }
            for (int x = 26; x <= 38; x += 3) {
                prop(x, 1, 71, x % 2 == 0 ? TOKARKA : "crafting_table", "north");
            }
            prop(39, 1, 62, "grindstone", "west");
            prop(39, 1, 65, BEBEN_KABLA, "west");
            prop(39, 1, 68, BUTLE, "west");
            prop(13, 1, 60, OPONY, "east");
            prop(13, 1, 61, OPONY, "east");
            prop(13, 1, 71, MASZYNA, "east");
            set(26, 6, 65, "lantern[hanging=true,waterlogged=false]");
            set(34, 6, 65, "lantern[hanging=true,waterlogged=false]");
            crateIn(23, 59, 39, 71, 1, "north", "klepisko");
            crateIn(13, 59, 39, 71, 1, "north", "klepisko");
            crate(19, -2, 66, "north", "strych");
            sign(26, 5, 57, "north", "", "WARSZTATY", "", "");
        }

        private void garages() {
            int[] walls = {46, 55, 64, 73, 82, 90};
            building(46, 58, 90, 74, 1, 6, olive, "gray_concrete");
            for (int i = 1; i < walls.length - 1; i++) {
                fill(walls[i], 1, 59, walls[i], 5, 73, "stone_bricks");
            }
            for (int i = 0; i + 1 < walls.length; i++) {
                fill(walls[i] + 2, 1, 58, walls[i + 1] - 2, 4, 58, "air");
                set(walls[i] + 4, 5, 57, "iron_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]");
            }
            vehicle(50, 1, 66, false, "wrak_star_266");
            vehicle(60, 1, 64, false, "wrak_czolg");
            vehicle(68, 1, 66, false, "wrak_zuk");
            vehicle(77, 1, 66, false, "wrak_nysa");
            // ostatni boks: dyżurka kierowców
            cot(84, 1, 72, "west");
            cot(88, 1, 70, "north");
            prop(88, 1, 64, "lectern", "west");
            prop(87, 1, 64, KRZESLO_BIUROWE, "east");
            prop(83, 1, 60, SPIND, "east");
            prop(83, 1, 61, SPIND, "east");
            for (int x = 48; x <= 80; x += 9) {
                prop(x, 1, 73, OPONY, "north");
                prop(x + 1, 1, 73, BUTLE, "north");
            }
            crateIn(47, 59, 89, 73, 1, "north", "klepisko");
            crateIn(47, 59, 89, 73, 1, "north", "paliwo");
            crate(60, 1, 72, "north", "strych");
        }

        private void storeroom() {
            building(96, 58, 118, 74, 1, 7, concrete, "smooth_stone");
            door(105, 58, 108, 58, 0);
            for (int x = 98; x <= 116; x += 4) {
                for (int z = 62; z <= 72; z++) {
                    if (z == 67) {
                        continue;
                    }
                    prop(x, 1, z, REGAL_MAGAZYNOWY, "east");
                }
            }
            for (int x = 99; x <= 103; x++) {
                prop(x, 1, 60, "jack_o_lantern", "north");
            }
            prop(117, 1, 60, WORKI, "west");
            prop(117, 1, 61, WORKI, "west");
            prop(117, 1, 59, KARTONY, "west");
            set(107, 6, 66, "lantern[hanging=true,waterlogged=false]");
            crateIn(97, 59, 117, 73, 1, "north", "strych");
            crateIn(97, 59, 117, 73, 1, "north", "strych");
            crateIn(97, 59, 117, 73, 1, "north", "parter");
            sign(106, 5, 57, "north", "", "MAGAZYN", "MUNDUROWY", "");
        }

        private void boilerHouse() {
            building(124, 58, 140, 76, 1, 8, brick, "gray_concrete");
            door(124, 66, 124, 68, 0);
            for (int x = 127; x <= 133; x += 3) {
                fill(x, 1, 60, x + 1, 4, 62, "iron_block");
                set(x, 5, 61, "iron_bars");
                prop(x, 1, 64, MASZYNA, "south");
            }
            fill(127, 1, 71, 132, 2, 75, "coal_block");
            fill(128, 3, 72, 131, 3, 74, "coal_block");
            prop(139, 1, 60, "sticky_piston", "west");
            set(130, 7, 67, "lantern[hanging=true,waterlogged=false]");
            // komin z drabiną i pomostem na szczycie
            fill(136, 1, 70, 138, 30, 72, "bricks");
            fill(137, 9, 71, 137, 30, 71, "air");
            for (int y = 9; y <= 28; y++) {
                set(137, y, 69, "ladder[facing=north,waterlogged=false]");
            }
            for (int y = 1; y <= 8; y++) {
                set(137, y, 69, "ladder[facing=north,waterlogged=false]");
            }
            fill(134, 28, 68, 140, 28, 74, "iron_block");
            fill(136, 28, 70, 138, 28, 72, "bricks");
            set(137, 28, 69, "ladder[facing=north,waterlogged=false]");
            for (int x = 134; x <= 140; x++) {
                for (int z = 68; z <= 74; z++) {
                    if ((x == 134 || x == 140 || z == 68 || z == 74) && air(x, 29, z)) {
                        set(x, 29, z, "iron_bars");
                    }
                }
            }
            crate(139, 29, 73, "west", "komin");
            crateIn(125, 59, 139, 75, 1, "west", "klepisko");
        }

        private void fuel() {
            fill(96, 1, 78, 104, 1, 82, "smooth_stone");
            prop(98, 2, 80, "damaged_anvil", "north");
            set(98, 3, 80, "barrier");
            prop(102, 2, 80, "damaged_anvil", "north");
            set(102, 3, 80, "barrier");
            fill(96, 5, 78, 104, 5, 82, "iron_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]");
            for (int[] p : new int[][]{{96, 78}, {104, 78}, {96, 82}, {104, 82}}) {
                fill(p[0], 2, p[1], p[0], 4, p[1], "iron_bars");
            }
            crate(100, 2, 81, "north", "paliwo");
            crate(97, 2, 79, "north", "paliwo");
        }

        // ------------------------------------------------------------------ strefa bojowa

        private void hangar() {
            int x1 = 12;
            int x2 = 44;
            int z1 = 92;
            int z2 = 118;
            int cx = 28;
            int r = 16;
            for (int x = x1; x <= x2; x++) {
                int h = (int) Math.round(Math.sqrt(Math.max(0, r * r - (x - cx) * (x - cx))) * 0.75);
                for (int z = z1; z <= z2; z++) {
                    set(x, 0, z, "gray_concrete");
                    if (x == x1 || x == x2) {
                        fill(x, 1, z, x, Math.max(1, h), z, "light_gray_concrete");
                    } else {
                        set(x, Math.max(2, h), z, (z % 6 == 0) ? "iron_block" : "light_gray_concrete");
                        if (z == z2) {
                            fill(x, 1, z, x, Math.max(2, h) - 1, z, "light_gray_concrete");
                        }
                    }
                    if (z == z1 && x > x1 && x < x2) {
                        // wrota: połowa zamknięta
                        if (x < cx - 6) {
                            fill(x, 1, z, x, Math.max(2, h) - 1, z, "iron_block");
                        }
                    }
                }
            }
            // dziury w dachu
            for (int i = 0; i < 6; i++) {
                int x = 16 + rnd.nextInt(24);
                int z = 96 + rnd.nextInt(20);
                int h = (int) Math.round(Math.sqrt(Math.max(0, r * r - (x - cx) * (x - cx))) * 0.75);
                set(x, Math.max(2, h), z, "air");
                set(x + 1, Math.max(2, h), z, "air");
                if (air(x, 1, z)) {
                    set(x, 1, z, rubble.next());
                }
            }
            vehicle(28, 1, 108, false, "wrak_star_266");
            for (int z = 96; z <= 116; z += 4) {
                prop(14, 1, z, REGAL_MAGAZYNOWY, "east");
            }
            prop(42, 1, 96, BEBEN_KABLA, "west");
            prop(42, 1, 99, BUTLE, "west");
            prop(42, 1, 102, PALETA, "west");
            prop(42, 1, 103, PALETA, "west");
            prop(40, 1, 116, AMUNICJA, "north");
            crateIn(13, 93, 43, 117, 1, "north", "magazyn-broni");
            crateIn(13, 93, 43, 117, 1, "north", "klepisko");
            crateIn(13, 93, 43, 117, 1, "north", "paliwo");
        }

        private void helipad() {
            for (int x = 48; x <= 74; x++) {
                for (int z = 90; z <= 114; z++) {
                    double d = Math.hypot(x - 61, z - 102);
                    String b = chance(0.1) ? "cracked_stone_bricks" : "gray_concrete";
                    if (Math.abs(d - 9) < 0.6) {
                        b = "yellow_concrete";
                    }
                    boolean hBar = (x == 58 || x == 64) && z >= 98 && z <= 106;
                    boolean hCross = z == 102 && x >= 58 && x <= 64;
                    if (hBar || hCross) {
                        b = "white_concrete";
                    }
                    set(x, 0, z, b);
                    if (get(x, 1, z).contains("grass") || get(x, 1, z).contains("fern")) {
                        set(x, 1, z, "air");
                    }
                }
            }
            new Mi8(bp, G, 0, 0, rnd).place();
            crate(60, 2, 95, "west", "wrak");
            crate(50, 1, 110, "east", "plac");
            crate(70, 1, 110, "north", "zrzut");
        }

        private void tower() {
            int x1 = 80;
            int z1 = 96;
            for (int[] leg : new int[][]{{x1, z1}, {x1 + 4, z1}, {x1, z1 + 4}, {x1 + 4, z1 + 4}}) {
                fill(leg[0], 1, leg[1], leg[0], 15, leg[1], "iron_block");
            }
            for (int y = 4; y <= 12; y += 4) {
                for (int i = 0; i <= 4; i++) {
                    set(x1 + i, y, z1, "iron_bars");
                    set(x1 + i, y, z1 + 4, "iron_bars");
                    set(x1, y, z1 + i, "iron_bars");
                    set(x1 + 4, y, z1 + i, "iron_bars");
                }
            }
            for (int y = 1; y <= 16; y++) {
                set(x1 + 2, y, z1 - 1, "ladder[facing=north,waterlogged=false]");
            }
            fill(x1 - 1, 16, z1 - 1, x1 + 5, 16, z1 + 5, "spruce_planks");
            set(x1 + 2, 16, z1 - 1, "air");
            for (int x = x1 - 1; x <= x1 + 5; x++) {
                for (int z = z1 - 1; z <= z1 + 5; z++) {
                    boolean edge = x == x1 - 1 || x == x1 + 5 || z == z1 - 1 || z == z1 + 5;
                    if (edge && !(x == x1 + 2 && z == z1 - 1)) {
                        set(x, 17, z, "spruce_planks");
                        set(x, 18, z, (x + z) % 2 == 0 ? "air" : "spruce_fence");
                        set(x, 19, z, "spruce_planks");
                    }
                }
            }
            fill(x1 - 1, 20, z1 - 1, x1 + 5, 20, z1 + 5, "spruce_slab[type=bottom,waterlogged=false]");
            set(x1 + 2, 19, z1 - 1, "spruce_planks");
            cot(x1 + 3, 17, z1 + 3, "west");
            prop(x1, 17, z1, WORKI, "south");
            prop(x1 + 4, 17, z1, WORKI, "south");
            set(x1 + 1, 19, z1 + 2, "lantern[hanging=true,waterlogged=false]");
            crate(x1 + 4, 17, z1 + 1, "west", "wieze-wartownicze");
        }

        /** Bunkier magazynu broni: betonowa komora przysypana ziemią, wejście od północy. */
        private void bunker(int x1, int z1) {
            int x2 = x1 + 9;
            int z2 = z1 + 9;
            for (int x = x1 - 3; x <= x2 + 3; x++) {
                for (int z = z1 - 1; z <= z2 + 3; z++) {
                    int dist = Math.max(Math.max(x1 - x, x - x2), Math.max(0, z - z2));
                    int h = 6 - Math.max(0, dist) * 2;
                    if (h > 0 && inside(x, z)) {
                        fill(x, 1, z, x, h, z, "dirt");
                        set(x, h, z, "grass_block");
                    }
                }
            }
            fill(x1, 1, z1, x2, 5, z2, "stone_bricks");
            fill(x1 + 1, 1, z1 + 1, x2 - 1, 4, z2 - 1, "air");
            fill(x1, 0, z1, x2, 0, z2, "polished_andesite");
            fill(x1 + 4, 1, z1, x1 + 5, 3, z1, "air");
            fill(x1 + 4, 1, z1 - 1, x1 + 5, 3, z1 - 1, "air");
            set(x1 + 3, 1, z1 - 2, "iron_bars");
            prop(x1 + 2, 1, z1 - 2, WORKI, "north");
            prop(x1 + 7, 1, z1 - 2, WORKI, "north");
            for (int x = x1 + 1; x <= x2 - 1; x += 2) {
                prop(x, 1, z2 - 1, AMUNICJA, "north");
            }
            prop(x1 + 1, 1, z1 + 3, REGAL_MAGAZYNOWY, "east");
            prop(x2 - 1, 1, z1 + 3, REGAL_MAGAZYNOWY, "west");
            set(x1 + 4, 4, z1 + 4, "lantern[hanging=true,waterlogged=false]");
            crateIn(x1 + 1, z1 + 1, x2 - 1, z2 - 1, 1, "north", "magazyn-broni");
            crateIn(x1 + 1, z1 + 1, x2 - 1, z2 - 1, 1, "north", "magazyn-broni");
        }

        private void range() {
            int x1 = 134;
            int x2 = 143;
            for (int x = x1; x <= x2; x++) {
                for (int z = 82; z <= 112; z++) {
                    set(x, 0, z, z < 86 ? "gray_concrete" : chance(0.3) ? "coarse_dirt" : "grass_block");
                }
            }
            // stanowiska strzeleckie z ladą i przegrodami
            for (int x = x1; x <= x2; x++) {
                prop(x, 1, 85, "jack_o_lantern", "south");
            }
            for (int x = x1 + 2; x <= x2; x += 3) {
                fill(x, 1, 83, x, 2, 84, "spruce_planks");
            }
            fill(x1, 4, 82, x2, 4, 85, "spruce_slab[type=bottom,waterlogged=false]");
            // tarcze i wał
            for (int x = x1 + 1; x <= x2; x += 3) {
                set(x, 1, 106, "hay_block[axis=y]");
                set(x, 2, 106, "target[power=0]");
            }
            fill(x1, 1, 110, x2, 4, 112, "dirt");
            fill(x1, 5, 111, x2, 5, 112, "grass_block");
            sign(x1, 2, 81, "north", "", "STRZELNICA", "", "");
            crate(x1 + 1, 1, 83, "east", "magazyn-broni");
        }

        // ------------------------------------------------------------------ schron

        private void shelter() {
            int x1 = 86;
            int x2 = 124;
            int z1 = 90;
            int z2 = 122;
            for (int level : new int[]{L1, L2}) {
                fill(x1, level, z1, x2, level + 5, z2, "deepslate_bricks");
                fill(x1 + 1, level + 1, z1 + 1, x2 - 1, level + 4, z2 - 1, "air");
                fill(x1 + 1, level, z1 + 1, x2 - 1, level, z2 - 1, "polished_andesite");
            }
            int y = L1 + 1;
            // korytarz z 97-99, ściany pomieszczeń
            fill(x1 + 1, y, 96, x2 - 1, y + 3, 96, "deepslate_bricks");
            fill(x1 + 1, y, 100, x2 - 1, y + 3, 100, "deepslate_bricks");
            fill(106, y, 91, 106, y + 3, 95, "deepslate_bricks");
            fill(109, y, 91, 109, y + 3, 95, "deepslate_bricks");
            fill(106, y, 101, 106, y + 3, 121, "deepslate_bricks");
            fill(x1 + 1, y, 113, 105, y + 3, 113, "deepslate_bricks");
            fill(107, y, 113, x2 - 1, y + 3, 113, "deepslate_bricks");
            door(98, 96, 99, 96, L1);   // łączność
            door(115, 96, 116, 96, L1); // sypialnia
            door(96, 100, 97, 100, L1); // sala dowodzenia
            door(115, 100, 116, 100, L1); // magazyn
            door(98, 113, 99, 113, L1); // agregat
            door(110, 113, 111, 113, L1); // zejście na poziom 2 (z magazynu)
            for (int x = 90; x <= 120; x += 6) {
                set(x, y + 3, 98, "lantern[hanging=true,waterlogged=false]");
            }
            // zejście z budki na powierzchni: schody z 91-96 przy x 107-108
            building(104, 87, 112, 97, 1, 5, concrete, "polished_andesite");
            door(107, 87, 108, 87, 0);
            fill(106, L1 + 1, 90, 106, 4, 96, "deepslate_bricks");
            fill(109, L1 + 1, 90, 109, 4, 96, "deepslate_bricks");
            for (int k = 1; k <= 6; k++) {
                for (int x = 107; x <= 108; x++) {
                    fill(x, -k + 1, 90 + k, x, 4, 90 + k, "air");
                    set(x, -k, 90 + k, "stone_brick_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]");
                }
            }
            fill(107, L1 + 1, 97, 108, L1 + 3, 97, "air");
            sign(107, 3, 86, "north", "", "SCHRON", "DOWODZENIA", "");
            cot(110, 1, 88, "south");
            prop(105, 1, 88, WORKI, "east");
            // łączność x 87-105 / z 91-95
            for (int x = 88; x <= 104; x += 2) {
                prop(x, y, 91, "observer", "south");
            }
            prop(92, y, 94, "lectern", "north");
            prop(100, y, 94, "lectern", "north");
            prop(104, y, 95, "sticky_piston", "west");
            // sypialnia x 110-123 / z 91-95: prawdziwe łóżka dla wartowników i prycze
            cot(111, y, 91, "east");
            cot(111, y, 94, "east");
            for (int x = 116; x <= 122; x += 2) {
                prop(x, y, 91, PRYCZA, "south");
            }
            prop(123, y, 95, SPIND, "west");
            // sala dowodzenia x 87-105 / z 101-112
            for (int x = 92; x <= 100; x += 2) {
                prop(x, y, 106, STOL_ODPRAW, "south");
                prop(x, y, 105, KRZESLO_BIUROWE, "south");
                prop(x, y, 107, KRZESLO_BIUROWE, "north");
            }
            for (int x = 88; x <= 104; x += 3) {
                prop(x, y, 112, "observer", "north");
            }
            prop(87, y, 102, "chiseled_bookshelf", "east");
            prop(87, y, 103, "chiseled_bookshelf", "east");
            set(96, y + 3, 106, "lantern[hanging=true,waterlogged=false]");
            // magazyn x 107-123 / z 101-112
            for (int x = 108; x <= 122; x += 3) {
                prop(x, y, 112, REGAL_MAGAZYNOWY, "north");
                prop(x, y, 101, KARTONY, "south");
            }
            prop(120, y, 106, PALETA, "west");
            // agregat x 87-105 / z 114-121
            prop(92, y, 118, MASZYNA, "south");
            prop(96, y, 118, MASZYNA, "south");
            prop(100, y, 121, BUTLE, "north");
            prop(88, y, 121, BEBEN_KABLA, "east");
            set(96, y + 3, 116, "lantern[hanging=true,waterlogged=false]");
            // zejście na poziom 2: schody z 115-120 przy x 110-111
            fill(109, L1 + 1, 114, 109, L1 + 4, 121, "deepslate_bricks");
            fill(112, L1 + 1, 114, 112, L1 + 4, 121, "deepslate_bricks");
            for (int k = 1; k <= 6; k++) {
                for (int x = 110; x <= 111; x++) {
                    fill(x, L1 - k + 1, 114 + k, x, L1 + 4, 114 + k, "air");
                    set(x, L1 - k, 114 + k, "stone_brick_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]");
                }
            }
            fill(110, L1 + 1, 114, 111, L1 + 3, 114, "air");
            door(112, 114, 112, 114, L1); // z podestu do wyjścia awaryjnego
            fill(110, L2 + 1, 121, 111, L2 + 3, 121, "air");
            // wyjście awaryjne: drabina z poziomu 1 na powierzchnię przy x 122, z 121
            fill(122, L1 + 1, 121, 122, 2, 121, "air");
            for (int yy = L1 + 1; yy <= 1; yy++) {
                set(122, yy, 121, "ladder[facing=north,waterlogged=false]");
            }
            fill(121, 0, 120, 123, 0, 122, "polished_andesite");
            set(122, 0, 121, "ladder[facing=north,waterlogged=false]");
            fill(121, 1, 122, 123, 2, 122, "stone_bricks");
            set(121, 1, 121, "stone_bricks");
            set(123, 1, 121, "stone_bricks");
            fill(121, 3, 121, 123, 3, 122, "stone_brick_slab[type=bottom,waterlogged=false]");
            fill(122, 1, 121, 122, 2, 121, "air");
            set(122, 1, 121, "ladder[facing=north,waterlogged=false]");
            set(122, L1 + 1, 120, "air");
            // poziom 2: zbrojownia x 87-123 / z 91-111 za kratą, hala z 113-121, skarbiec x 87-96
            int y2 = L2 + 1;
            for (int x = x1 + 1; x <= x2 - 1; x++) {
                fill(x, y2, 112, x, y2 + 3, 112, "iron_bars[east=true,north=false,south=false,waterlogged=false,west=true]");
            }
            fill(114, y2, 112, 115, y2 + 2, 112, "air");
            fill(97, y2, 113, 97, y2 + 3, 121, "deepslate_bricks");
            door(97, 117, 97, 117, L2);
            for (int z = 92; z <= 110; z += 3) {
                prop(88, y2, z, REGAL_MAGAZYNOWY, "east");
                prop(122, y2, z, REGAL_MAGAZYNOWY, "west");
            }
            for (int x = 94; x <= 116; x += 4) {
                prop(x, y2, 96, AMUNICJA, "south");
                prop(x, y2, 104, AMUNICJA, "north");
            }
            for (int x = 100; x <= 104; x++) {
                prop(x, y2, 110, "jack_o_lantern", "south");
            }
            prop(110, y2, 92, SPIND, "south");
            cot(94, y2, 92, "east");
            set(100, y2 + 3, 100, "lantern[hanging=true,waterlogged=false]");
            set(110, y2 + 3, 117, "lantern[hanging=true,waterlogged=false]");
            prop(118, y2, 120, MASZYNA, "north");
            prop(104, y2, 120, KARTONY, "north");
            set(92, y2 + 3, 117, "lantern[hanging=true,waterlogged=false]");
            // loot schronu
            crateIn(87, 91, 105, 95, y, "south", "schron-1");
            crateIn(87, 101, 105, 112, y, "south", "schron-1");
            crateIn(107, 101, 123, 112, y, "south", "parter");
            crateIn(87, 91, 123, 111, y2, "south", "zbrojownia");
            crateIn(87, 91, 123, 111, y2, "south", "zbrojownia");
            crateIn(87, 91, 123, 111, y2, "south", "zbrojownia");
            crate(88, y2, 120, "east", "skarbiec");
            crate(95, y2, 114, "west", "skarbiec");
            crateIn(98, 114, 123, 121, y2, "north", "magazyn-broni");
        }

        // ------------------------------------------------------------------ pojazdy

        /** Wrak z paczki ({@code axon:wrak_*}) kołami na posadzce poziomu y, środek w (x, z), bariery w obrysie. */
        private void vehicle(int x, int y, int z, boolean alongX, String id) {
            pl.axon.structure.vehicle.VehicleModel m = pl.axon.structure.vehicle.VehicleModel.byId(id);
            int halfLength = (int) Math.floor(m.length() / 2.0 + 1e-9);
            int halfWidth = (int) Math.floor(m.width() / 2.0 + 1e-9);
            int hx = alongX ? halfLength : halfWidth;
            int hz = alongX ? halfWidth : halfLength;
            int layers = Math.max(1, (int) Math.round(m.height()));
            for (int dy = 0; dy < layers; dy++) {
                for (int dx = -hx; dx <= hx; dx++) {
                    for (int dz = -hz; dz <= hz; dz++) {
                        set(x + dx, y + dy, z + dz, "barrier");
                    }
                }
            }
            float yaw = alongX ? (chance(0.5) ? 90f : 270f) : (chance(0.5) ? 0f : 180f);
            bp.prop(new Blueprint.PropSpec(x + 0.5, G + y + m.centerHeight(), z + 0.5, "axon:" + id, (float) m.scale(), yaw));
        }

        // ------------------------------------------------------------------ zniszczenia, NPC, napisy

        private void damage() {
            for (int i = 0; i < 120; i++) {
                int x = 8 + rnd.nextInt(134);
                int z = 8 + rnd.nextInt(114);
                if (inside(x, z) && air(x, 1, z) && Weathering.isFullBlock(get(x, 0, z))) {
                    set(x, 1, z, chance(0.5) ? rubble.next() : chance(0.5) ? "dead_bush" : "cobweb");
                }
            }
            for (int i = 0; i < 18; i++) {
                int x = 10 + rnd.nextInt(130);
                int z = 10 + rnd.nextInt(110);
                if (inside(x, z) && air(x, 1, z) && Weathering.isFullBlock(get(x, 0, z))) {
                    prop(x, 1, z, chance(0.5) ? GRUZ : OPONY, "south");
                }
            }
            f.traces(15, 15, 47, 43, 1, 4, 3);
            f.traces(101, 13, 124, 29, 1, 2, 4);
            f.traces(87, 91, 123, 121, L1 + 1, 3, 3);
        }

        private void guard(int x, int y, int z, String facing, String role) {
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
        }

        private void guards() {
            String s = "zolnierz";
            guard(74, 1, 9, "north", s);        // brama
            guard(66, 1, 18, "north", s);       // przy wartowni
            guard(68, 1, 56, "south", s);       // przed garażami
            guard(86, 1, 66, "west", s);        // dyżurka kierowców
            guard(81, 17, 98, "south", s);      // wieża obserwacyjna
            guard(108, 1, 85, "north", s);      // budka zejścia do schronu
            guard(102, L1 + 1, 98, "east", s);  // korytarz schronu
            guard(98, L2 + 1, 100, "east", "kwatermistrz"); // zbrojownia
        }

        private void stories() {
            f.graffiti(14, 14, 48, 26, 2, "DO CYWILA", "ZOSTAŁO", "312 DNI.", "");
            f.graffiti(100, 12, 125, 30, 7, "ROZKAZ:", "SPALIĆ", "AKTA.", "");
            f.graffiti(86, 90, 124, 100, L1 + 2, "SCHRON", "ZAMKNIĘTY", "DO ODWOŁANIA.", "");
            f.graffiti(96, 58, 118, 74, 2, "BUTY 42", "TYLKO NA", "ZAMIANĘ.", "");
        }
    }
}
