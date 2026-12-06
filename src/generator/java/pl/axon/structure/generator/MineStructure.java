package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static pl.axon.structure.generator.Furniture.AMUNICJA;
import static pl.axon.structure.generator.Furniture.BEBEN_KABLA;
import static pl.axon.structure.generator.Furniture.BUTLE;
import static pl.axon.structure.generator.Furniture.KARTONY;
import static pl.axon.structure.generator.Furniture.KRZESLO;
import static pl.axon.structure.generator.Furniture.KRZESLO_BIUROWE;
import static pl.axon.structure.generator.Furniture.LAWKA;
import static pl.axon.structure.generator.Furniture.MASZYNA;
import static pl.axon.structure.generator.Furniture.OPONY;
import static pl.axon.structure.generator.Furniture.PALETA;
import static pl.axon.structure.generator.Furniture.REGAL_MAGAZYNOWY;
import static pl.axon.structure.generator.Furniture.SPIND;
import static pl.axon.structure.generator.Furniture.STOL;
import static pl.axon.structure.generator.Furniture.TOKARKA;
import static pl.axon.structure.generator.Furniture.WORKI;

/**
 * Zamknięta Kopalnia Węgla Kamiennego „Jedność”: plac z torami wokół wieży szybowej, cechownia, sortownia
 * połączona z nadszybiem galerią taśmociągu, maszynownia z bębnem maszyny wyciągowej, hałda ze sztolnią,
 * a pod ziemią podszybie z chodnikami w obudowie, składem materiałów wybuchowych za kratą, magazynem
 * i zalaną komorą pomp. Średnio zniszczona; najlepszy loot w podszybiu, PvP w chodnikach.
 * <p>
 * Struktura ma {@code grunt: 12}. Wysokości w kodzie liczone są od gruntu (y &lt; 0 to podziemie).
 * <pre>
 *  z 0-3     droga, z 5 płot z bramą x 36-45 (KWK JEDNOŚĆ), portiernia x 47-53 / z 6-11
 *  x 3-21    cechownia z 9-27: lampownia z okienkiem, łaźnia łańcuszkowa; piętro: biuro sztygara, szatnia, toalety
 *  x 58-70   sortownia z 8-20 (3 poziomy), galeria taśmociągu na y 12 do dachu nadszybia
 *  z 28-30   tor przez cały plac, bocznica x 64 do sortowni
 *  x 28-50   nadszybie z 32-48: szyb x 38-41 / z 38-41, wieża szybowa x 34-45 (pomost y 24, pokład y 36,
 *            koła linowe do y 45), klatka schodowa x 46-49 / z 36-43 na sam pokład
 *  x 56-74   maszynownia z 34-48: bęben maszyny wyciągowej, pomost z pulpitem maszynisty, rozdzielnia
 *  x 73-79   szybik wentylacyjny z 49-55 (drugie zejście do podszybia)
 *  hałda     środek (14, 56), sztolnia od wschodu z komorą narzędziową
 *  y -10     podszybie x 32-48 / z 34-46; chodnik wschodni do szybiku i komory pomp, przekop na północ
 *            do składu (z 15-21), chodnik zachodni do magazynu (x 18-25)
 * </pre>
 */
public final class MineStructure implements StructureDefinition {

    private static final int WIDTH = 82;
    private static final int DEPTH = 74;
    private static final int G = 12;
    private static final int HEIGHT = G + 46;
    /** Poziom stóp w podszybiu. */
    private static final int UY = -10;

    private static final int HCX = 14;
    private static final int HCZ = 56;
    private static final double HR = 12.5;
    private static final int HTOP = 12;

    @Override
    public String id() {
        return "kopalnia";
    }

    @Override
    public String displayName() {
        return "Kopalnia Węgla Kamiennego „Jedność”";
    }

    @Override
    public String description() {
        return "Zamknięta kopalnia: wieża szybowa z kołami linowymi, nadszybie, maszynownia, sortownia z galerią "
                + "taśmociągu, cechownia, hałda ze sztolnią i podszybie z chodnikami, składem i komorą pomp";
    }

    @Override
    public Blueprint build(Random random) {
        pl.axon.structure.core.Traits d = pl.axon.structure.core.Traits.defaults();
        return new Builder(random).build().traits(new pl.axon.structure.core.Traits(d.entrances(), d.mapAllowed(),
                d.sizeClass(), java.util.Set.of("przy-gorach"), d.climates(), d.safe(), d.tags()));
    }

    private static final class Builder {
        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;
        private final Palette rock;
        private final Palette brick;
        private final Palette tin;
        private final List<Runnable> residents = new ArrayList<>();
        private final int[][] heap = new int[WIDTH][DEPTH];
        /** Płaty materiału na placu i na hałdzie (zamiast losowania każdego bloku). */
        private final Patches ground;
        private final Patches dust;
        private final Patches heapMix;

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            ground = new Patches(rnd, 9);
            dust = new Patches(rnd, 6);
            heapMix = new Patches(rnd, 5);
            rock = new Palette(rnd).add("stone", 60).add("andesite", 3).add("tuff", 1);
            brick = new Palette(rnd).add("bricks", 60).add("cracked_stone_bricks", 1);
            tin = new Palette(rnd).add("light_gray_terracotta", 30).add("gray_terracotta", 1);
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            fence();
            track();
            gatehouse();
            changehouse();
            headframeHall();
            tower();
            towerStairs();
            winderHouse();
            sortingPlant();
            conveyorBridge();
            ventShaftHouse();
            spoilHeap();
            adit();
            underground();
            oreVeins();
            yardDetails();
            npcs();
            residents.forEach(Runnable::run);
            connect();
            return bp;
        }

        // ------------------------------------------------------------------ narzędzia (y względem gruntu)

        private void set(int x, int y, int z, String state) {
            bp.set(x, y + G, z, state);
        }

        private void fill(int x1, int y1, int z1, int x2, int y2, int z2, String state) {
            bp.fill(Math.min(x1, x2), y1 + G, Math.min(z1, z2), Math.max(x1, x2), y2 + G, Math.max(z1, z2), state);
        }

        private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Palette p) {
            bp.fill(Math.min(x1, x2), y1 + G, Math.min(z1, z2), Math.max(x1, x2), y2 + G, Math.max(z1, z2), p);
        }

        private String get(int x, int y, int z) {
            return bp.get(x, y + G, z);
        }

        private boolean air(int x, int y, int z) {
            return bp.isAir(x, y + G, z);
        }

        private boolean isCrate(int x, int y, int z) {
            Blueprint.Pos p = new Blueprint.Pos(x, y + G, z);
            return bp.spawnPoints().stream().anyMatch(s -> s.pos().equals(p));
        }

        private boolean chance(double p) {
            return rnd.nextDouble() < p;
        }

        private String pick(String... s) {
            return s[rnd.nextInt(s.length)];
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

        private void marker(int x, int y, int z, String facing, String pool) {
            residents.add(() -> bp.crate(x, y + G, z, facing, pool));
        }

        private static String stairs(String mat, String facing) {
            return mat + "_stairs[facing=" + facing + ",half=bottom,shape=straight,waterlogged=false]";
        }

        private static String slab(String mat, String type) {
            return mat + "_slab[type=" + type + ",waterlogged=false]";
        }

        private static String ladder(String facing) {
            return "ladder[facing=" + facing + ",waterlogged=false]";
        }

        private static String hanging() {
            return "lantern[hanging=true,waterlogged=false]";
        }

        private void door(int x, int y, int z, String type, String facing, String hinge, boolean open) {
            String props = "facing=" + facing + ",hinge=" + hinge + ",open=" + open + ",powered=false";
            set(x, y, z, type + "[half=lower," + props + "]");
            set(x, y + 1, z, type + "[half=upper," + props + "]");
        }

        private String pane() {
            double v = rnd.nextDouble();
            return v < 0.35 ? "glass_pane" : v < 0.8 ? "air" : "iron_bars";
        }

        private void bed(int x, int y, int z, String facing) {
            f.bed(x, y, z, facing, pick("brown", "gray", "light_gray"));
        }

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

        /** Bieg schodów: {@code n} stopni w górę w stronę {@code dir}, trzy kratki luzu nad, podmurówka od base. */
        private void flight(int x, int y, int z, int n, String dir, int width, int base, String mat) {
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
                        fill(px, base, pz, px, py - 1, pz, "polished_andesite");
                    }
                    set(px, py, pz, stairs(mat, dir));
                }
            }
        }

        private void traces(int x1, int z1, int x2, int z2, int y, int blood, int papers) {
            f.traces(Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2), y, blood, papers);
        }

        private void graffiti(int x1, int z1, int x2, int z2, int y, String... lines) {
            f.graffiti(Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2), y, lines);
        }

        /** Budynek: ceglane ściany, posadzki na poziomach, płaski dach z attyką, okna w rzędach. */
        private void hall(int x1, int z1, int x2, int z2, int[] levels, int top, Palette walls, String floor) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    set(x, 0, z, edge ? "stone_bricks" : floor);
                    if (edge) {
                        fill(x, 1, z, x, top, z, walls);
                        set(x, top + 1, z, slab("smooth_stone", "bottom"));
                    } else {
                        fill(x, 1, z, x, top - 1, z, "air");
                        for (int y : levels) {
                            if (y > 0) {
                                set(x, y, z, "smooth_stone");
                            }
                        }
                        set(x, top, z, chance(0.93) ? "gray_concrete" : "air");
                    }
                }
            }
            for (int y : levels) {
                for (int x = x1 + 2; x <= x2 - 2; x += 3) {
                    set(x, y + 2, z1, pane());
                    set(x, y + 3, z1, pane());
                    set(x, y + 2, z2, pane());
                    set(x, y + 3, z2, pane());
                }
                for (int z = z1 + 2; z <= z2 - 2; z += 3) {
                    set(x1, y + 2, z, pane());
                    set(x1, y + 3, z, pane());
                    set(x2, y + 2, z, pane());
                    set(x2, y + 3, z, pane());
                }
            }
        }

        private void lampPost(int x, int z) {
            fill(x, 1, z, x, 4, z, "iron_bars");
            set(x, 5, z, "redstone_lamp[lit=" + chance(0.25) + "]");
        }

        // ------------------------------------------------------------------ teren, płot, tor

        private void terrain() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    fill(x, -G, z, x, -4, z, rock);
                    fill(x, -3, z, x, -1, z, "dirt");
                    boolean inside = z > 5 && z < 72 && x > 1 && x < 80;
                    String surface;
                    if (z <= 3) {
                        surface = "gray_concrete";
                    } else if (inside) {
                        surface = ground.pick(x, z, 0.38, "gravel", 0.58, "coarse_dirt", 0.66, "dirt", "grass_block");
                        if (dust.at(x, z) > 0.86) {
                            surface = "black_concrete_powder";
                        }
                    } else {
                        surface = ground.at(x, z) > 0.8 ? "coarse_dirt" : "grass_block";
                    }
                    set(x, 0, z, surface);
                }
            }
        }

        private void fence() {
            for (int x = 1; x <= 80; x++) {
                post(x, 5, x % 5 == 0);
                post(x, 72, x % 5 == 0);
            }
            for (int z = 6; z <= 71; z++) {
                if (z >= 27 && z <= 31) {
                    continue;
                }
                post(1, z, z % 5 == 0);
                post(80, z, z % 5 == 0);
            }
            // brama
            fill(36, 1, 5, 45, 3, 5, "air");
            for (int x : new int[]{35, 46}) {
                fill(x, 1, 5, x, 5, 5, "bricks");
            }
            fill(36, 5, 5, 45, 5, 5, "dark_oak_planks");
            sign(40, 5, 4, "north", "KWK", "„JEDNOŚĆ”", "", "Szczęść Boże");
            sign(41, 5, 4, "north", "Zakład", "Górniczy", "", "");
            set(37, 1, 6, "iron_bars");
            set(37, 2, 6, "iron_bars");
            for (int x = 36; x <= 45; x++) {
                set(x, 0, 5, "gray_concrete");
                set(x, 0, 4, "gray_concrete");
            }
        }

        private void post(int x, int z, boolean pillar) {
            if (pillar) {
                fill(x, 1, z, x, 3, z, "bricks");
            } else if (chance(0.85)) {
                fill(x, 1, z, x, 2, z, "iron_bars");
            }
        }

        private void track() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 28; z <= 30; z++) {
                    set(x, 0, z, "gravel");
                    if (air(x, 1, z) || get(x, 1, z).contains("bars")) {
                        set(x, 1, z, "air");
                    }
                }
                if (chance(0.9)) {
                    set(x, 1, 29, "rail[shape=east_west,waterlogged=false]");
                }
            }
            for (int z = 21; z <= 27; z++) {
                set(64, 0, z, "gravel");
                set(64, 1, z, "rail[shape=north_south,waterlogged=false]");
            }
        }

        // ------------------------------------------------------------------ portiernia i cechownia

        private void gatehouse() {
            hall(47, 6, 53, 11, new int[]{0}, 4, brick, "polished_andesite");
            door(47, 1, 9, "spruce_door", "west", "left", chance(0.6));
            set(47, 2, 7, "glass_pane");
            set(47, 3, 7, "glass_pane");
            set(48, 1, 7, slab("smooth_stone", "top"));
            prop(49, 1, 7, KRZESLO_BIUROWE, "west");
            prop(52, 1, 10, SPIND, "west");
            crate(52, 1, 7, "west", "parter");
            bed(48, 1, 10, "east");
            sign(46, 3, 9, "west", "PORTIERNIA", "", "Przepustki", "okazać");
            vehicle(43, 1, 9, false, "wrak_zuk");
        }

        /** Cechownia: lampownia z okienkiem, łaźnia łańcuszkowa; piętro: biuro sztygara, szatnia, toalety. */
        private void changehouse() {
            hall(3, 9, 21, 27, new int[]{0, 5}, 10, brick, "white_terracotta");
            for (int z = 10; z <= 26; z++) {
                set(21, 0, z, "stone_bricks");
            }
            // wejście od placu
            door(21, 1, 17, "spruce_door", "east", "left", true);
            door(21, 1, 18, "spruce_door", "east", "right", chance(0.5));
            sign(22, 4, 17, "east", "CECHOWNIA", "", "", "");
            // parter: ściana x13, lampownia z 10-15, łaźnia z 17-26
            fill(13, 1, 10, 13, 4, 26, "white_concrete");
            fill(4, 1, 16, 12, 4, 16, "white_concrete");
            fill(13, 1, 14, 13, 2, 14, "air");
            fill(13, 1, 21, 13, 2, 21, "air");
            door(13, 1, 21, "birch_door", "west", "left", true);
            // okienko lampowni z ladą
            set(13, 1, 11, slab("smooth_stone", "top"));
            set(13, 2, 11, "air");
            set(13, 1, 12, slab("smooth_stone", "top"));
            set(13, 2, 12, "air");
            crate(12, 1, 11, "east", "lada");
            for (int z = 10; z <= 15; z += 1) {
                if (z != 11 && z != 12 && z != 14) {
                    set(4, 1, z, "barrel[facing=up,open=false]");
                }
                set(4, 2, z, slab("spruce", "top"));
                set(4, 3, z, "lantern[hanging=false,waterlogged=false]");
            }
            bed(6, 1, 11, "east");
            prop(10, 1, 15, REGAL_MAGAZYNOWY, "north");
            // łaźnia łańcuszkowa
            for (int x = 5; x <= 11; x += 2) {
                for (int z = 18; z <= 25; z += 2) {
                    set(x, 4, z, "chain[axis=y,waterlogged=false]");
                    if (chance(0.6)) {
                        set(x, 3, z, "chain[axis=y,waterlogged=false]");
                    }
                }
            }
            for (int z = 18; z <= 25; z += 3) {
                set(4, 3, z, "lightning_rod[facing=east,powered=false,waterlogged=false]");
            }
            f.bench(6, 1, 26, 5, true, "south", "spruce");
            crate(5, 1, 17, "south", "zaplecze");
            // hol: schody na piętro
            flight(15, 1, 20, 5, "north", 2, 0, "stone_brick");
            prop(20, 1, 10, SPIND, "west");
            prop(20, 1, 11, SPIND, "west");
            crate(20, 1, 25, "west", "parter");
            crate(14, 1, 26, "north", "parter");
            sign(14, 2, 9 + 1, "south", "TABLICA", "Zmiana I: 6-14", "Zmiana II: 14-22", "Zmiana III: 22-6");
            // piętro
            fill(13, 6, 10, 13, 9, 26, "white_concrete");
            fill(4, 6, 18, 12, 9, 18, "white_concrete");
            fill(13, 6, 12, 13, 7, 12, "air");
            fill(13, 6, 23, 13, 7, 23, "air");
            door(13, 6, 12, "birch_door", "west", "left", chance(0.6));
            // biuro sztygara
            f.desk(5, 6, 15, 8, 15, "spruce");
            prop(6, 6, 16, KRZESLO_BIUROWE, "north");
            bed(5, 6, 11, "west");
            prop(11, 6, 10, SPIND, "south");
            sign(12, 7, 13, "west", "SZTYGAR", "ZMIANOWY", "", "");
            // szatnia czysta
            for (int x = 4; x <= 12; x += 2) {
                prop(x, 6, 26, SPIND, "north");
            }
            f.bench(5, 6, 22, 6, true, "north", "spruce");
            // toalety
            fill(17, 6, 22, 20, 9, 22, "white_concrete");
            fill(16, 6, 22, 16, 9, 26, "white_concrete");
            fill(16, 6, 24, 16, 7, 24, "air");
            for (int x = 18; x <= 20; x += 2) {
                f.toilet(x, 6, 26, "south");
            }
            crate(17, 6, 23, "east", "toalety");
            traces(4, 17, 12, 26, 1, 2, 2);
            traces(14, 10, 20, 26, 6, 1, 3);
        }

        // ------------------------------------------------------------------ nadszybie i wieża

        private void headframeHall() {
            hall(28, 32, 50, 48, new int[]{0}, 12, brick, "polished_andesite");
            // szyb w podłodze z barierką
            fill(38, 0, 38, 41, 0, 41, "air");
            for (int x = 37; x <= 42; x++) {
                for (int z = 37; z <= 42; z++) {
                    boolean ring = x == 37 || x == 42 || z == 37 || z == 42;
                    if (ring && !(x == 39 && z == 37)) {
                        set(x, 1, z, "iron_bars");
                    }
                }
            }
            // brama na wagoniki od południa (tor), drzwi z zachodu i ze wschodu
            fill(38, 1, 32, 41, 5, 32, "air");
            door(28, 1, 40, "spruce_door", "west", "left", true);
            door(50, 1, 46, "spruce_door", "east", "left", chance(0.6));
            // kąt meliniarza
            bed(30, 1, 42, "east");
            prop(29, 1, 44, KARTONY, "east");
            set(29, 1, 43, "campfire[facing=east,lit=false,signal_fire=false,waterlogged=false]");
            crate(30, 1, 47, "north", "plac");
            bed(46, 1, 46, "east");
            crate(48, 1, 33, "west", "plac");
            crate(33, 1, 33, "south", "parter");
            prop(31, 1, 34, PALETA, "south");
            prop(46, 1, 47, BEBEN_KABLA, "north");
            prop(29, 1, 36, OPONY, "east");
            // otwarty dach nad wieżą zostaje (wieża przechodzi przez dach), w attyce przejście na galerię
            set(50, 13, 32, "air");
            graffiti(29, 33, 49, 47, 2, "KLATKA", "NIE JEDZIE", "– ZEJŚCIE", "DRABINĄ");
            traces(29, 33, 36, 47, 1, 2, 2);
        }

        /** Stalowa wieża szybowa: cztery nogi, wieńce co 6, pomost na y 24, pokład na y 36, dwa koła linowe. */
        private void tower() {
            int[][] legs = {{34, 34}, {44, 34}, {34, 44}, {44, 44}};
            for (int[] l : legs) {
                fill(l[0], 1, l[1], l[0] + 1, 36, l[1] + 1, "red_terracotta");
            }
            for (int y = 6; y <= 30; y += 6) {
                for (int x = 34; x <= 45; x++) {
                    for (int z = 34; z <= 45; z++) {
                        boolean ring = x == 34 || x == 45 || z == 34 || z == 45;
                        if (ring && air(x, y, z)) {
                            set(x, y, z, y == 12 ? "gray_concrete" : "iron_bars");
                        }
                    }
                }
            }
            // pomost na y 24
            for (int x = 36; x <= 45; x++) {
                for (int z = 36; z <= 43; z++) {
                    set(x, 24, z, (x >= 39 && x <= 41 && z >= 39 && z <= 40) ? "air" : "smooth_stone");
                }
            }
            for (int x = 36; x <= 44; x++) {
                set(x, 25, 44, "iron_bars");
            }
            // drabina z pomostu na pokład
            for (int y = 25; y <= 36; y++) {
                set(36, y, 35, ladder("east"));
            }
            // pokład na y 36 (razem z górą klatki schodowej)
            for (int x = 34; x <= 49; x++) {
                for (int z = 34; z <= 45; z++) {
                    if (!get(x, 36, z).contains("ladder")) {
                        set(x, 36, z, "polished_andesite");
                    }
                    boolean edge = x == 34 || x == 49 || z == 34 || z == 45;
                    if (edge) {
                        set(x, 37, z, "iron_bars");
                    }
                }
            }
            // budka na pokładzie
            for (int x = 34; x <= 37; x++) {
                for (int z = 34; z <= 37; z++) {
                    boolean edge = x == 34 || x == 37 || z == 34 || z == 37;
                    if (edge) {
                        fill(x, 37, z, x, 39, z, tin);
                    } else {
                        fill(x, 37, z, x, 39, z, "air");
                    }
                    set(x, 40, z, slab("smooth_stone", "bottom"));
                }
            }
            door(37, 37, 36, "iron_door", "east", "left", true);
            set(35, 38, 37, "glass_pane");
            crate(35, 37, 35, "south", "wieza-szybowa");
            // koła linowe (płaszczyzna x-y), oś na y 41
            for (int z : new int[]{38, 41}) {
                for (int x = 36; x <= 44; x++) {
                    for (int y = 37; y <= 45; y++) {
                        double r = Math.hypot(x - 40, y - 41);
                        boolean rim = Math.abs(r - 4) < 0.5;
                        boolean spoke = (x == 40 || y == 41) && r < 4;
                        if (rim || spoke) {
                            set(x, y, z, "iron_bars");
                        }
                    }
                }
                fill(40, 37, z, 40, 40, z, "iron_bars");
            }
            fill(40, 41, 38, 40, 41, 41, "iron_block");
            for (int z : new int[]{39, 40}) {
                fill(40, 37, z, 40, 40, z, "iron_bars");
            }
            // lina z klatki wyciągowej na koło
            for (int y = -1; y <= 35; y++) {
                if (air(40, y, 40) || y == 0 || y == 12 || y == 24) {
                    set(40, y, 40, "chain[axis=y,waterlogged=false]");
                }
            }
        }

        /** Klatka schodowa obok wieży: biegi po 6 stopni na przemian, podesty na y 0, 6, ..., 36. */
        private void towerStairs() {
            for (int y = 0; y <= 30; y += 6) {
                boolean a = (y / 6) % 2 == 0;
                fill(46, y, 36, 49, y, 36, "polished_andesite");
                fill(46, y, 43, 49, y, 43, "polished_andesite");
                if (a) {
                    flight(46, y + 1, 37, 6, "south", 2, y, "stone_brick");
                } else {
                    flight(48, y + 1, 42, 6, "north", 2, y, "stone_brick");
                }
            }
            fill(46, 36, 36, 49, 36, 36, "polished_andesite");
            for (int y = 13; y <= 37; y++) {
                for (int z = 36; z <= 43; z++) {
                    if (air(50, y, z)) {
                        set(50, y, z, "iron_bars");
                    }
                }
                if (y >= 19) {
                    for (int x = 46; x <= 49; x++) {
                        if (air(x, y, 35)) {
                            set(x, y, 35, "iron_bars");
                        }
                        if (air(x, y, 44)) {
                            set(x, y, 44, "iron_bars");
                        }
                    }
                }
            }
            // przejście z podestu na pomost wieży
            for (int y = 25; y <= 27; y++) {
                set(45, y, 36, "air");
            }
        }

        // ------------------------------------------------------------------ maszynownia

        private void winderHouse() {
            hall(56, 34, 74, 48, new int[]{0}, 13, brick, "polished_andesite");
            door(56, 1, 41, "spruce_door", "west", "left", chance(0.6));
            fill(64, 1, 34, 65, 3, 34, "air");
            // bęben maszyny wyciągowej (oś wzdłuż z)
            for (int x = 60; x <= 68; x++) {
                for (int y = 1; y <= 9; y++) {
                    double r = Math.hypot(x - 64, y - 5);
                    if (r <= 3.4) {
                        fill(x, y, 38, x, y, 44, r > 2.4 ? "black_concrete" : "iron_block");
                    }
                }
            }
            fill(62, 1, 37, 66, 1, 37, "polished_andesite");
            fill(62, 1, 45, 66, 1, 45, "polished_andesite");
            // pomost maszynisty na y 5 z pulpitem, schody od południa
            for (int x = 70; x <= 73; x++) {
                for (int z = 35; z <= 41; z++) {
                    set(x, 5, z, "smooth_stone");
                }
            }
            for (int z = 35; z <= 41; z++) {
                set(69, 6, z, "iron_bars");
            }
            flight(72, 1, 46, 5, "north", 2, 0, "stone_brick");
            fill(73, 6, 37, 73, 6, 39, "polished_andesite");
            set(72, 6, 37, "lever[face=floor,facing=west,powered=false]");
            set(72, 6, 39, "lever[face=floor,facing=west,powered=true]");
            set(73, 7, 38, "stone_button[face=floor,facing=west,powered=false]");
            crate(71, 6, 36, "west", "maszynownia");
            prop(71, 6, 40, KRZESLO_BIUROWE, "east");
            // rozdzielnia i warsztat
            for (int x = 57; x <= 61; x++) {
                set(x, 1, 47, "sticky_piston[extended=false,facing=north]");
            }
            prop(58, 1, 35, TOKARKA, "south");
            prop(68, 1, 47, MASZYNA, "north");
            crate(70, 1, 47, "north", "zaplecze");
            crate(57, 1, 37, "east", "parter");
            bed(57, 1, 44, "south");
            // suwnica i liny do wieży
            fill(57, 11, 41, 73, 11, 41, "iron_bars");
            for (int x = 51; x <= 60; x++) {
                if (air(x, 9, 41) || x == 56) {
                    set(x, 9, 41, "chain[axis=x,waterlogged=false]");
                }
                if (air(x, 9, 42) || x == 56) {
                    set(x, 9, 42, "chain[axis=x,waterlogged=false]");
                }
            }
            set(50, 9, 41, "chain[axis=x,waterlogged=false]");
            set(50, 9, 42, "chain[axis=x,waterlogged=false]");
            traces(57, 35, 68, 47, 1, 1, 2);
        }

        // ------------------------------------------------------------------ sortownia i galeria

        private void sortingPlant() {
            hall(58, 8, 70, 20, new int[]{0, 6, 12}, 18, tin, "polished_andesite");
            for (int x = 58; x <= 70; x++) {
                fill(x, 1, 8, x, 5, 8, brick);
                fill(x, 1, 20, x, 5, 20, brick);
            }
            for (int z = 8; z <= 20; z++) {
                fill(58, 1, z, 58, 5, z, brick);
                fill(70, 1, z, 70, 5, z, brick);
            }
            // wjazd toru i drzwi
            fill(63, 1, 20, 65, 4, 20, "air");
            door(58, 1, 15, "spruce_door", "west", "left", chance(0.6));
            for (int z = 9; z <= 19; z++) {
                set(64, 1, z, "rail[shape=north_south,waterlogged=false]");
            }
            // schody: A z parteru na 6, B z 6 na 12
            flight(68, 1, 18, 6, "north", 2, 0, "stone_brick");
            flight(66, 7, 10, 6, "south", 2, 6, "stone_brick");
            // zsypy w stropie nad torem
            for (int x = 62; x <= 65; x += 3) {
                for (int z = 11; z <= 17; z += 3) {
                    set(x, 6, z, "hopper[enabled=true,facing=down]");
                }
            }
            prop(60, 1, 10, PALETA, "south");
            crate(60, 1, 19, "north", "magazyn");
            bed(59, 1, 13, "south");
            // poziom 6: stoły sortownicze
            for (int x = 60; x <= 61; x++) {
                prop(x, 7, 12, STOL, "south");
                prop(x, 7, 16, STOL, "south");
            }
            prop(63, 7, 18, WORKI, "north");
            crate(59, 7, 9, "east", "magazyn");
            // poziom 12: taśmociąg od galerii, strych
            for (int z = 10; z <= 19; z++) {
                set(59, 13, z, "black_carpet");
                set(60, 13, z, "black_carpet");
            }
            fill(59, 13, 20, 60, 14, 20, "air");
            crate(69, 13, 9, "west", "strych");
            crate(62, 13, 19, "north", "strych");
            prop(65, 13, 9, KARTONY, "south");
            sign(57, 4, 14, "west", "SORTOWNIA", "", "", "");
            traces(59, 9, 69, 19, 13, 1, 2);
        }

        /** Galeria taśmociągu: z dachu nadszybia (y 12) przez plac do najwyższego poziomu sortowni. */
        private void conveyorBridge() {
            for (int x = 51; x <= 60; x++) {
                for (int z = 31; z <= 32; z++) {
                    set(x, 12, z, "smooth_stone");
                    fill(x, 13, z, x, 15, z, "air");
                }
            }
            for (int z = 21; z <= 32; z++) {
                for (int x = 59; x <= 60; x++) {
                    set(x, 12, z, "smooth_stone");
                    fill(x, 13, z, x, 15, z, "air");
                }
            }
            for (int z = 21; z <= 30; z++) {
                set(58, 13, z, "iron_bars");
            }
            for (int z = 21; z <= 33; z++) {
                set(61, 13, z, "iron_bars");
            }
            for (int x = 51; x <= 58; x++) {
                set(x, 13, 30, "iron_bars");
            }
            for (int x = 51; x <= 61; x++) {
                set(x, 13, 33, "iron_bars");
            }
            for (int x = 51; x <= 60; x++) {
                set(x, 13, 31, chance(0.3) ? "black_carpet" : "air");
            }
            fill(59, 1, 25, 59, 11, 25, "iron_bars");
            fill(53, 1, 31, 53, 11, 31, "iron_bars");
        }

        private void ventShaftHouse() {
            hall(73, 49, 79, 55, new int[]{0}, 5, brick, "polished_andesite");
            door(73, 1, 52, "iron_door", "west", "left", true);
            set(76, 0, 52, ladder("north"));
            for (int x = 75; x <= 77; x++) {
                set(x, 5, 51, "iron_bars");
                set(x, 5, 53, "iron_bars");
            }
            set(75, 5, 52, "iron_bars");
            set(77, 5, 52, "iron_bars");
            set(76, 5, 52, "iron_bars");
            sign(72, 3, 52, "west", "SZYBIK", "WENTYLACYJNY", "", "Zjazd awaryjny");
            prop(78, 1, 54, BUTLE, "north");
        }

        // ------------------------------------------------------------------ hałda i sztolnia

        private void spoilHeap() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    double d = Math.hypot(x - HCX, (z - HCZ) * 1.1);
                    double h = HTOP * (1 - d / HR) + (rnd.nextDouble() - 0.5) * 1.2;
                    int hi = (int) Math.round(h);
                    if (hi >= 1 && x > 1 && x < 80 && z > 5 && z < 72) {
                        heap[x][z] = hi;
                        for (int y = 1; y <= hi; y++) {
                            set(x, y, z, heapMix.pick(x + y * 3, z - y * 2, 0.45, "blackstone", 0.62, "tuff", 0.8, "gravel",
                                    "black_concrete"));
                        }
                    }
                }
            }
        }

        private void adit() {
            // chodnik od wschodu w głąb hałdy, komora na końcu
            for (int x = 10; x <= 27; x++) {
                for (int z = 55; z <= 57; z++) {
                    fill(x, 1, z, x, 3, z, "air");
                    set(x, 0, z, "gravel");
                }
                if (x % 3 == 0) {
                    fill(x, 1, 54, x, 3, 54, "stripped_spruce_log[axis=y]");
                    fill(x, 1, 58, x, 3, 58, "stripped_spruce_log[axis=y]");
                    fill(x, 4, 54, x, 4, 58, "spruce_planks");
                }
            }
            for (int x = 6; x <= 11; x++) {
                for (int z = 52; z <= 60; z++) {
                    fill(x, 1, z, x, 3, z, "air");
                    set(x, 0, z, "gravel");
                    set(x, 4, z, chance(0.7) ? "spruce_planks" : "blackstone");
                }
            }
            fill(26, 1, 54, 26, 4, 54, "oak_log[axis=y]");
            fill(26, 1, 58, 26, 4, 58, "oak_log[axis=y]");
            fill(26, 4, 55, 26, 4, 57, "oak_log[axis=z]");
            sign(27, 3, 54, "east", "SZTOLNIA", "„JEDNOŚĆ”", "", "");
            set(14, 3, 56, hanging());
            set(8, 3, 56, hanging());
            set(11, 1, 52, "smithing_table");
            set(6, 1, 54, "anvil[facing=north]");
            set(7, 1, 60, "grindstone[face=floor,facing=north]");
            crate(6, 1, 58, "east", "sztolnia");
            crate(10, 1, 60, "north", "sztolnia");
            set(9, 3, 53, "cobweb");
        }

        // ------------------------------------------------------------------ podszybie

        /** Chodnik w obudowie: 3 kratki wysokości, kaszty ze stojaków i stropnic co 3 bloki, szyny po środku. */
        private void drift(int x1, int z1, int x2, int z2, boolean alongX) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    fill(x, UY, z, x, UY + 2, z, "air");
                    set(x, UY - 1, z, chance(0.8) ? "gravel" : "stone");
                }
            }
            if (alongX) {
                int zc = (z1 + z2) / 2;
                for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                    if (x % 3 == 0) {
                        fill(x, UY, z1 - 1, x, UY + 2, z1 - 1, "stripped_spruce_log[axis=y]");
                        fill(x, UY, z2 + 1, x, UY + 2, z2 + 1, "stripped_spruce_log[axis=y]");
                        fill(x, UY + 3, z1 - 1, x, UY + 3, z2 + 1, "spruce_planks");
                    }
                    if (chance(0.75)) {
                        set(x, UY, zc, "rail[shape=east_west,waterlogged=false]");
                    }
                    if (x % 9 == 4) {
                        set(x, UY + 2, zc, hanging());
                    }
                }
            } else {
                int xc = (x1 + x2) / 2;
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    if (z % 3 == 0) {
                        fill(x1 - 1, UY, z, x1 - 1, UY + 2, z, "stripped_spruce_log[axis=y]");
                        fill(x2 + 1, UY, z, x2 + 1, UY + 2, z, "stripped_spruce_log[axis=y]");
                        fill(x1 - 1, UY + 3, z, x2 + 1, UY + 3, z, "spruce_planks");
                    }
                    if (chance(0.75)) {
                        set(xc, UY, z, "rail[shape=north_south,waterlogged=false]");
                    }
                    if (z % 9 == 4) {
                        set(xc, UY + 2, z, hanging());
                    }
                }
            }
        }

        private void chamber(int x1, int z1, int x2, int z2, int h, String floor) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    fill(x, UY, z, x, UY + h - 1, z, "air");
                    set(x, UY - 1, z, floor);
                }
            }
        }

        private void underground() {
            // podszybie
            chamber(32, 34, 48, 46, 4, "polished_andesite");
            for (int x = 32; x <= 48; x += 4) {
                fill(x, UY + 3, 34, x, UY + 3, 46, "spruce_planks");
            }
            // obmurze szybu z przejściami na wschód, zachód i południe
            for (int x = 37; x <= 42; x++) {
                for (int z = 37; z <= 42; z++) {
                    boolean ring = x == 37 || x == 42 || z == 37 || z == 42;
                    if (ring) {
                        fill(x, UY, z, x, -1, z, "stone_bricks");
                    } else {
                        fill(x, UY, z, x, 0, z, "air");
                    }
                }
            }
            fill(42, UY, 39, 42, UY + 1, 40, "air");
            fill(37, UY, 39, 37, UY + 1, 40, "air");
            fill(39, UY, 42, 40, UY + 1, 42, "air");
            for (int y = UY; y <= 0; y++) {
                set(39, y, 38, ladder("south"));
            }
            // klatka wyciągowa zawieszona w szybie
            for (int x = 40; x <= 41; x++) {
                for (int z = 39; z <= 41; z++) {
                    set(x, -6, z, "iron_block");
                    set(x, -3, z, "iron_block");
                    fill(x, -5, z, x, -4, z, z == 41 || x == 41 ? "iron_bars" : "air");
                }
            }
            set(40, -2, 40, "chain[axis=y,waterlogged=false]");
            crate(34, UY, 35, "south", "podszybie");
            bed(33, UY, 41, "south");
            bed(47, UY, 41, "south");
            crate(47, UY, 45, "north", "podszybie");
            prop(33, UY, 45, BEBEN_KABLA, "north");
            prop(46, UY, 35, LAWKA, "south");
            sign(42, UY + 2, 43, "south", "PODSZYBIE", "poziom 410", "", "");
            graffiti(32, 34, 48, 46, UY + 1, "WYCHODŹCIE", "GÓRĄ!", "", "");
            // chodnik wschodni do szybiku wentylacyjnego
            drift(49, 39, 76, 41, true);
            drift(74, 42, 76, 51, false);
            fill(76, UY, 52, 76, -1, 52, "air");
            for (int y = UY; y <= -1; y++) {
                set(76, y, 52, ladder("north"));
            }
            // komora pomp (zalana) na południe od chodnika
            chamber(62, 30, 74, 37, 4, "stone");
            fill(66, UY, 38, 67, UY + 2, 38, "air");
            for (int x = 62; x <= 69; x++) {
                for (int z = 30; z <= 34; z++) {
                    set(x, UY - 1, z, "water[level=0]");
                }
            }
            prop(72, UY, 31, MASZYNA, "west");
            prop(73, UY, 33, MASZYNA, "west");
            prop(71, UY, 36, BUTLE, "north");
            crate(73, UY, 36, "west", "podszybie");
            fill(62, UY + 3, 30, 74, UY + 3, 30, "iron_bars");
            // przekop na północ do składu materiałów wybuchowych za kratą
            drift(39, 22, 41, 33, false);
            chamber(34, 15, 46, 21, 3, "stone_bricks");
            for (int x = 34; x <= 46; x++) {
                fill(x, UY, 22, x, UY + 2, 22, x >= 39 && x <= 41 ? "iron_bars" : "stone_bricks");
            }
            fill(40, UY, 22, 40, UY + 1, 22, "air");
            for (int x = 35; x <= 45; x += 2) {
                prop(x, UY, 15, AMUNICJA, "south");
            }
            crate(36, UY, 18, "east", "podszybie-sklad");
            crate(44, UY, 19, "west", "podszybie-sklad");
            // chodnik zachodni do magazynu
            drift(26, 39, 31, 41, true);
            chamber(18, 35, 25, 44, 3, "stone");
            for (int z = 36; z <= 43; z += 2) {
                prop(18, UY, z, REGAL_MAGAZYNOWY, "east");
            }
            prop(24, UY, 35, PALETA, "south");
            crate(22, UY, 44, "north", "magazyn");
            crate(25, UY, 36, "west", "magazyn");
            set(21, UY + 2, 40, hanging());
            traces(33, 35, 47, 45, UY, 2, 1);
        }

        // ------------------------------------------------------------------ żyły rudy

        private void oreVeins() {
            List<int[]> under = new ArrayList<>();
            List<int[]> adit = new ArrayList<>();
            for (int x = 14; x <= 79; x++) {
                for (int z = 12; z <= 54; z++) {
                    for (int y = UY; y <= UY + 1; y++) {
                        if (oreSpot(x, y, z)) {
                            under.add(new int[]{x, y, z});
                        }
                    }
                }
            }
            for (int x = 5; x <= 26; x++) {
                for (int z = 51; z <= 61; z++) {
                    for (int y = 1; y <= 2; y++) {
                        if (oreSpot(x, y, z)) {
                            adit.add(new int[]{x, y, z});
                        }
                    }
                }
            }
            veins(under, 44, 0.35);
            veins(adit, 16, 0.1);
        }

        /** Skała z dokładnie jedną odsłoniętą ścianą (z boku), bez niczego do niej przyczepionego. */
        private boolean oreSpot(int x, int y, int z) {
            if (!isOreHost(get(x, y, z)) || isCrate(x, y, z)) {
                return false;
            }
            int[][] d = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};
            int open = 0;
            for (int i = 0; i < d.length; i++) {
                int nx = x + d[i][0];
                int ny = y + d[i][1];
                int nz = z + d[i][2];
                String n = get(nx, ny, nz);
                if (n.equals(Blueprint.AIR)) {
                    if (i >= 4 || isCrate(nx, ny, nz)) {
                        return false;
                    }
                    open++;
                    boolean feet = !air(nx, ny - 1, nz) && air(nx, ny + 1, nz);
                    boolean head = air(nx, ny - 1, nz) && !air(nx, ny - 2, nz);
                    boolean roofed = !air(nx, ny + 1, nz) || !air(nx, ny + 2, nz) || !air(nx, ny + 3, nz);
                    if (!feet && !head || !roofed) {
                        return false;
                    }
                } else if (!isOreHost(n) && !n.contains("stone_bricks") && !n.contains("bricks") && !n.contains("gravel")
                        && !n.contains("dirt") && !n.contains("grass_block")) {
                    return false;
                }
            }
            return open == 1;
        }

        private static boolean isOreHost(String state) {
            return switch (state) {
                case "minecraft:stone", "minecraft:andesite", "minecraft:tuff", "minecraft:black_concrete",
                     "minecraft:blackstone", "minecraft:cobbled_deepslate" -> true;
                default -> false;
            };
        }

        private void veins(List<int[]> spots, int count, double deepslate) {
            Collections.shuffle(spots, rnd);
            Set<Long> used = new HashSet<>();
            List<int[]> seeds = new ArrayList<>();
            int placed = 0;
            for (int[] s : spots) {
                if (placed >= count) {
                    break;
                }
                boolean far = true;
                for (int[] o : seeds) {
                    if (Math.abs(o[0] - s[0]) + Math.abs(o[2] - s[2]) < 2) {
                        far = false;
                        break;
                    }
                }
                if (!far) {
                    continue;
                }
                seeds.add(s);
                String ore = oreType();
                boolean deep = chance(deepslate);
                int size = switch (ore) {
                    case "diamond", "emerald" -> 1;
                    case "gold", "redstone", "lapis" -> 1 + rnd.nextInt(2);
                    default -> 2 + rnd.nextInt(3);
                };
                List<int[]> vein = new ArrayList<>();
                vein.add(s);
                for (int[] o : spots) {
                    if (vein.size() >= size) {
                        break;
                    }
                    int dist = Math.abs(o[0] - s[0]) + Math.abs(o[1] - s[1]) + Math.abs(o[2] - s[2]);
                    if (dist == 1) {
                        vein.add(o);
                    }
                }
                for (int[] v : vein) {
                    long key = ((long) v[0] << 32) | ((long) (v[1] + 64) << 16) | v[2];
                    if (placed >= count || !used.add(key)) {
                        continue;
                    }
                    set(v[0], v[1], v[2], (deep ? "deepslate_" : "") + ore + "_ore");
                    crate(v[0], v[1], v[2], "north", "punkt-ruda");
                    placed++;
                }
            }
        }

        private String oreType() {
            int r = rnd.nextInt(100);
            if (r < 30) {
                return "coal";
            }
            if (r < 52) {
                return "iron";
            }
            if (r < 70) {
                return "copper";
            }
            if (r < 80) {
                return "redstone";
            }
            if (r < 88) {
                return "gold";
            }
            if (r < 95) {
                return "lapis";
            }
            return r < 98 ? "diamond" : "emerald";
        }

        // ------------------------------------------------------------------ plac

        private void yardDetails() {
            vehicle(50, 1, 22, true, "wrak_star_266");
            vehicle(30, 1, 13, false, "wrak_nysa");
            for (int[] p : new int[][]{{26, 8}, {54, 26}, {26, 34}, {76, 26}, {52, 52}}) {
                if (air(p[0], 1, p[1])) {
                    lampPost(p[0], p[1]);
                }
            }
            // hałdki węgla przy torze
            for (int[] p : new int[][]{{70, 25}, {72, 26}, {33, 25}}) {
                set(p[0], 1, p[1], "coal_block");
                if (chance(0.5)) {
                    set(p[0] + 1, 1, p[1], "black_concrete_powder");
                }
            }
            crate(24, 1, 22, "east", "plac");
            crate(45, 1, 26, "north", "plac");
            crate(37, 1, 50, "north", "plac");
            crate(52, 1, 47, "north", "paliwo");
            crate(53, 1, 47, "north", "paliwo");
            prop(54, 1, 47, BUTLE, "north");
            prop(26, 1, 23, OPONY, "east");
            set(40, 1, 18, "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]");
            f.bench(38, 1, 16, 3, true, "north", "spruce");
            graffiti(22, 6, 56, 27, 2, "WĘGIEL", "ZA CHLEB", "PYTAĆ", "W OAZIE");
            // zarośla na placu
            for (int x = 2; x < 80; x++) {
                for (int z = 6; z < 72; z++) {
                    if (heap[x][z] > 0 || !get(x, 0, z).contains("grass_block") && !get(x, 0, z).contains("coarse_dirt")) {
                        continue;
                    }
                    if (air(x, 1, z) && air(x, 2, z) && !isCrate(x, 1, z) && chance(0.15)) {
                        set(x, 1, z, chance(0.75) ? "short_grass" : "fern");
                    }
                }
            }
        }

        // ------------------------------------------------------------------ mieszkańcy AxonNPC2

        private void npcs() {
            marker(8, 1, 13, "east", "npc-gornik");
            marker(60, 1, 17, "north", "npc-gornik");
            marker(8, 6, 13, "east", "npc-sztygar");
            // meliniarze trzymają kopalnię: brama, nadszybie, maszynownia i podszybie (łóżka obok, śpią na zmiany)
            marker(42, 1, 8, "south", "npc-meliniarz");
            marker(35, 1, 40, "east", "npc-meliniarz");
            marker(44, 1, 41, "west", "npc-meliniarz");
            marker(59, 1, 41, "east", "npc-meliniarz");
            marker(36, UY, 44, "north", "npc-meliniarz");
            marker(45, UY, 44, "north", "npc-meliniarz");
        }

        // ------------------------------------------------------------------ łączenie krat i szyb

        private static String bare(String state) {
            String s = state.replace("minecraft:", "");
            int i = s.indexOf('[');
            return i < 0 ? s : s.substring(0, i);
        }

        private static boolean solid(String state) {
            String n = bare(state);
            if (n.equals("air")) {
                return false;
            }
            return Weathering.isFullBlock("minecraft:" + n) && !n.contains("cobweb");
        }

        private static boolean connects(String other) {
            String o = bare(other);
            return o.endsWith("glass_pane") || o.equals("iron_bars") || solid(other);
        }

        private void connect() {
            int[][] d = {{0, -1}, {0, 1}, {1, 0}, {-1, 0}};
            for (Map.Entry<Blueprint.Pos, String> e : new ArrayList<>(bp.blocks().entrySet())) {
                String s = e.getValue();
                if (s.contains("[")) {
                    continue;
                }
                String n = bare(s);
                if (!n.endsWith("glass_pane") && !n.equals("iron_bars")) {
                    continue;
                }
                Blueprint.Pos p = e.getKey();
                boolean[] c = new boolean[4];
                for (int i = 0; i < 4; i++) {
                    c[i] = connects(bp.get(p.x() + d[i][0], p.y(), p.z() + d[i][1]));
                }
                bp.set(p.x(), p.y(), p.z(), "minecraft:" + n + "[east=" + c[2] + ",north=" + c[0] + ",south=" + c[1]
                        + ",waterlogged=false,west=" + c[3] + "]");
            }
        }
    }
}
