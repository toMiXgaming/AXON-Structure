package pl.axon.structure.generator;

import pl.axon.structure.api.Entrance;
import pl.axon.structure.api.SizeClass;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;
import pl.axon.structure.core.Traits;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static pl.axon.structure.generator.Furniture.FOTEL;
import static pl.axon.structure.generator.Furniture.KANAPA;
import static pl.axon.structure.generator.Furniture.KOMODA;
import static pl.axon.structure.generator.Furniture.LAWKA;
import static pl.axon.structure.generator.Furniture.OPONY;
import static pl.axon.structure.generator.Furniture.PALETA;
import static pl.axon.structure.generator.Furniture.SZAFA;
import static pl.axon.structure.generator.Furniture.ZABAWKI;

/**
 * Opuszczony ośrodek wczasowy FWP nad jeziorem: trzypiętrowy dom wczasowy z recepcją, stołówką i pokojami,
 * domki kempingowe, kawiarnia z tarasem, plaża z wieżą ratownika i przebieralniami, przystań z pomostem,
 * muszla koncertowa z parkietem, boisko, plac zabaw, a przy bramie portiernia i parking z Autosanem.
 * <p>
 * Struktura ma {@code grunt: 4} (jezioro). Wysokości w kodzie liczone są od gruntu (0 = grunt, woda do 0).
 * <pre>
 *  z 0-3     droga, z 5 płot z bramą x 60-67, portiernia x 52-58
 *  parking   x 6-44, z 7-22;  domki  z 27-31 i z 35-39 od x 6
 *  dom       x 72-106, z 10-28, poziomy 0 / 5 / 10, dach 15; schody x 73-79 przy z 23-26
 *  boisko    x 110-127, z 8-30;  plac zabaw x 86-100 / z 36-46;  parkiet x 106-124 / z 38-48, muszla z 49-58
 *  kawiarnia x 30-44, z 44-54 z tarasem do z 59;  plaża od z 60, przystań x 42-52, pomost x 60-62
 *  jezioro   od linii brzegu około z 73-79 do końca działki
 * </pre>
 */
public final class HolidayResortStructure implements StructureDefinition {

    private static final int WIDTH = 130;
    private static final int DEPTH = 104;
    private static final int G = 4;
    private static final int HEIGHT = G + 20;
    private static final int LAKE_WEST = 20;
    private static final int LAKE_EAST = 109;
    private static final int DAM_X = 110;
    private static final int LAKE_Z = 86;

    @Override
    public String id() {
        return "osrodek";
    }

    @Override
    public String displayName() {
        return "Opuszczony ośrodek wczasowy";
    }

    @Override
    public String description() {
        return "dom wczasowy FWP nad jeziorem: recepcja, stołówka i pokoje, domki kempingowe, kawiarnia, plaża z wieżą "
                + "ratownika, przystań z pomostem, muszla koncertowa, boisko i plac zabaw";
    }

    @Override
    public Blueprint build(Random random) {
        Traits traits = new Traits(List.of(new Entrance(63, 0, "north")), true, SizeClass.DUZA,
                Set.of("rownina", "las"), Set.of("umiarkowany", "snieg"), false, Map.of());
        return new Builder(random).build().traits(traits);
    }

    private static final class Builder {
        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;
        private final Palette rock;
        private final Palette brick;
        private final Palette plaster;
        private final Palette wood;
        private final List<Runnable> residents = new ArrayList<>();
        private final Patches ground;
        private final Patches paving;
        private final Patches stones;
        /** Zalew: dla kolumny x woda od shore[x] do bottom[x] (bez wody: shore > bottom). Zapora na x 110-112. */
        private final int[] shore = new int[WIDTH];
        private final int[] bottom = new int[WIDTH];
        private final int[] beach = new int[WIDTH];

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            ground = new Patches(rnd, 9);
            paving = new Patches(rnd, 7);
            stones = new Patches(rnd, 4);
            rock = new Palette(rnd).add("stone", 60).add("andesite", 3).add("tuff", 1);
            brick = new Palette(rnd).add("bricks", 60).add("cracked_stone_bricks", 1);
            plaster = new Palette(rnd).add("white_concrete", 50).add("white_terracotta", 6).add("light_gray_concrete", 2);
            wood = new Palette(rnd).add("spruce_planks", 30).add("stripped_spruce_log[axis=y]", 3);
            double p1 = rnd.nextDouble() * 6.3;
            double p2 = rnd.nextDouble() * 6.3;
            for (int x = 0; x < WIDTH; x++) {
                if (x >= LAKE_WEST && x <= LAKE_EAST) {
                    double t = (DAM_X - x) / (double) (DAM_X - LAKE_WEST + 1);
                    double h = 12.0 * Math.sqrt(Math.max(0, 1 - t * t));
                    shore[x] = (int) Math.round(LAKE_Z - h + 1.0 * Math.sin(x / 7.0 + p1));
                    bottom[x] = (int) Math.round(LAKE_Z + h + 1.0 * Math.sin(x / 5.0 + p2));
                } else {
                    shore[x] = DEPTH;
                    bottom[x] = -1;
                }
                beach[x] = 60 + (int) Math.round(1.0 + Math.sin(x / 6.0 + p2));
            }
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            paths();
            fence();
            gatehouse();
            parking();
            mainHouse();
            for (int i = 0; i < 5; i++) {
                cabin(6 + 7 * i, 27, true, i);
            }
            for (int i = 0; i < 3; i++) {
                cabin(6 + 7 * i, 35, false, 5 + i);
            }
            cafe();
            boathouse();
            pier();
            dam();
            beachLife();
            lifeguardTower();
            stage();
            playground();
            pitch();
            trees();
            yardDetails();
            stories();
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
        // ------------------------------------------------------------------ teren i płot

        private boolean lake(int x, int z) {
            return z >= shore[x] && z <= bottom[x];
        }

        /** Odległość do brzegu zalewu (0 = pierwsza kratka wody). */
        private int depthAt(int x, int z) {
            int d = Math.min(z - shore[x], bottom[x] - z);
            for (int k = 1; k <= 6 && k <= d; k++) {
                if (!lake(x - k, z) && x - k < DAM_X) {
                    d = Math.min(d, k - 1);
                }
            }
            return d;
        }

        private boolean nearLake(int x, int z, int r) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    int px = x + dx;
                    int pz = z + dz;
                    if (px >= 0 && px < WIDTH && pz >= 0 && pz < DEPTH && lake(px, pz)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private void terrain() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    fill(x, -G, z, x, -2, z, rock);
                    set(x, -1, z, "dirt");
                    if (z <= 3) {
                        set(x, 0, z, paving.pick(x, z, 0.62, "black_concrete", 0.82, "gray_concrete", "cobblestone"));
                    } else if (lake(x, z)) {
                        int d = depthAt(x, z);
                        int top = Math.max(-3, -(d + 1) / 2);
                        set(x, top - 1, z, stones.pick(x, z, 0.45, "sand", 0.7, "gravel", 0.85, "clay", "mud"));
                        fill(x, top, z, x, 0, z, "water");
                        if (top <= -2 && chance(0.08)) {
                            set(x, top, z, "seagrass");
                        }
                    } else if (x >= 34 && x <= 108 && z >= beach[x] && z < shore[x]) {
                        set(x, -1, z, "sand");
                        set(x, 0, z, z >= shore[x] - 1 ? stones.pick(x, z, 0.5, "sand", "gravel") : "sand");
                    } else if (z > 60 && nearLake(x, z, 1)) {
                        set(x, 0, z, stones.pick(x, z, 0.4, "sand", 0.7, "gravel", "coarse_dirt"));
                    } else {
                        set(x, 0, z, ground.pick(x, z, 0.16, "podzol", 0.28, "coarse_dirt", "grass_block"));
                    }
                }
            }
        }

        /** Alejka z płyt chodnikowych (z łatami szutru i andezytu). */
        private void path(int x1, int z1, int x2, int z2) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    if (!lake(x, z)) {
                        set(x, 0, z, paving.pick(x, z, 0.12, "gravel", 0.2, "andesite", "light_gray_concrete"));
                    }
                }
            }
        }

        private void paths() {
            path(60, 4, 67, 9);
            path(62, 10, 65, 61);
            path(4, 32, 127, 34);
            path(66, 18, 71, 19);
            path(94, 29, 95, 31);
            path(36, 35, 38, 43);
            path(102, 35, 105, 49);
            path(106, 20, 109, 31);
        }

        private void fence() {
            for (int x = 1; x <= 128; x++) {
                if (x < 59 || x > 68) {
                    post(x, 5, x % 4 == 0);
                }
                post(x, 102, x % 4 == 0);
            }
            for (int z = 6; z <= 101; z++) {
                post(1, z, z % 4 == 0);
                post(128, z, z % 4 == 0);
            }
            // brama z łukiem
            for (int x : new int[]{59, 68}) {
                fill(x, 1, 5, x, 6, 5, "bricks");
            }
            fill(59, 7, 5, 68, 7, 5, "spruce_planks");
            for (int x = 60; x <= 67; x++) {
                set(x, 6, 5, x % 2 == 0 ? "blue_terracotta" : "white_terracotta");
            }
            sign(63, 6, 4, "north", "OŚRODEK", "WCZASOWY", "„LETNISKO”", "FWP");
            sign(64, 6, 4, "north", "ZAPRASZAMY", "NA TURNUS", "", "");
            set(58, 1, 7, "polished_andesite");
            for (int y = 2; y <= 6; y++) {
                set(58, y, 7, y % 2 == 0 ? "red_terracotta" : "white_terracotta");
            }
        }

        private void post(int x, int z, boolean pillar) {
            if (pillar) {
                fill(x, 1, z, x, 2, z, "bricks");
                set(x, 3, z, slab("brick", "bottom"));
            } else if (chance(0.8)) {
                fill(x, 1, z, x, 2, z, "iron_bars");
            }
        }

        // ------------------------------------------------------------------ portiernia i parking

        private void gatehouse() {
            hall(51, 7, 57, 12, new int[]{0}, 4, brick, "polished_andesite");
            door(57, 1, 10, "spruce_door", "east", "left", true);
            for (int x = 52; x <= 56; x++) {
                set(x, 2, 7, chance(0.6) ? "glass_pane" : "air");
            }
            f.desk(52, 1, 8, 55, 8, "spruce");
            prop(54, 1, 9, FOTEL, "north");
            crate(52, 1, 11, "east", "zaplecze");
            sign(56, 2, 13, "south", "PORTIERNIA", "PRZEPUSTKI", "OKAZYWAĆ", "");
            set(56, 2, 12, "bricks");
        }

        private void parking() {
            for (int x = 6; x <= 44; x++) {
                for (int z = 7; z <= 22; z++) {
                    set(x, 0, z, paving.pick(x * 2, z * 2, 0.55, "black_concrete", 0.75, "gray_concrete", 0.9, "cobblestone",
                            "gravel"));
                }
            }
            for (int x = 8; x <= 42; x += 4) {
                set(x, 0, 16, "white_concrete");
            }
            vehicle(22, 1, 11, true, "wrak_autosan");
            vehicle(34, 1, 19, false, "wrak_fiat_126p");
            vehicle(40, 1, 11, false, "wrak_polonez");
            vehicle(12, 1, 19, true, "wrak_nysa");
            crate(8, 1, 8, "south", "plac");
            crate(43, 1, 21, "west", "paliwo");
            prop(44, 1, 8, OPONY, "west");
            sign(22, 4, 7, "south", "„ORBIS”", "KOLONIE", "TURNUS III", "");
            set(22, 4, 6, "polished_andesite");
            fill(22, 1, 6, 22, 3, 6, "iron_bars");
        }

        // ------------------------------------------------------------------ dom wczasowy

        private static final int[][] ROOMS = {{81, 85}, {87, 91}, {93, 97}, {99, 105}};

        private void mainHouse() {
            hall(72, 10, 106, 28, new int[]{0, 5, 10}, 15, plaster, "polished_andesite");
            // pas z cegły nad parterem i balkony od jeziora
            for (int x = 72; x <= 106; x++) {
                set(x, 4, 10, "bricks");
                set(x, 4, 28, "bricks");
            }
            for (int L : new int[]{5, 10}) {
                for (int x = 81; x <= 105; x++) {
                    set(x, L, 29, slab("smooth_stone", "top"));
                    if (x % 6 != 4 && chance(0.9)) {
                        set(x, L + 1, 29, "iron_bars");
                    }
                }
            }
            for (int z = 10; z <= 28; z++) {
                set(106, 4, z, "bricks");
                set(72, 4, z, "bricks");
            }
            // wejścia
            door(72, 1, 18, "birch_door", "west", "left", true);
            door(72, 1, 19, "birch_door", "west", "right", chance(0.5));
            door(95, 1, 28, "birch_door", "south", "left", true);
            fill(73, 5, 17, 73, 5, 20, "smooth_stone");
            sign(72, 6, 18, "west", "DOM WCZASOWY", "„LETNISKO”", "", "");
            set(72, 5, 18, "bricks");
            groundFloor();
            for (int L : new int[]{5, 10}) {
                upperFloor(L);
            }
            // schody: 0 → 5 wzdłuż ściany z 27, 5 → 10 z powrotem
            flight(74, 1, 25, 5, "east", 2, 0, "spruce");
            flight(78, 6, 23, 5, "west", 2, 5, "spruce");
            for (int x = 75; x <= 78; x++) {
                set(x, 11, 22, "iron_bars");
            }
            // drabina na dach
            for (int y = 11; y <= 15; y++) {
                set(73, y, 12, ladder("east"));
            }
            roof();
        }

        private void groundFloor() {
            fill(83, 1, 11, 83, 4, 27, "white_concrete");
            fill(100, 1, 11, 100, 4, 27, "white_concrete");
            door(83, 1, 19, "birch_door", "east", "left", true);
            door(100, 1, 19, "birch_door", "east", "left", chance(0.7));
            // recepcja: lada z okienkiem sklepu, za nią kierownik
            bp.crate(79, 1 + G, 14, "west", "punkt-sklep-osrodek");
            for (int z = 12; z <= 16; z++) {
                set(79, 1, z, slab("spruce", "top"));
            }
            bed(81, 1, 11, "east");
            crate(82, 1, 16, "west", "recepcja");
            crate(82, 1, 13, "west", "recepcja");
            sign(82, 3, 14, "west", "KLUCZE", "DO POKOI", "ZWRACAĆ", "NA RECEPCJI");
            prop(74, 1, 12, KANAPA, "south");
            prop(76, 1, 12, FOTEL, "south");
            prop(74, 1, 16, LAWKA, "east");
            f.radiator(73, 1, 14, "east");
            f.hangingLamp(77, 4, 18);
            // stołówka
            for (int x : new int[]{86, 90, 94}) {
                for (int z : new int[]{13, 17, 23}) {
                    f.dining(x, 1, z, true, "birch");
                }
            }
            crate(98, 1, 11, "south", "stolowka");
            crate(85, 1, 27, "north", "stolowka");
            bed(97, 1, 26, "west");
            for (int x = 87; x <= 96; x += 4) {
                f.hangingLamp(x, 4, 19);
            }
            // kuchnia
            for (int z = 12; z <= 14; z++) {
                f.stove(105, 1, z, "west");
            }
            f.sink(105, 1, 16, "east");
            crate(101, 1, 11, "south", "lodowki");
            crate(105, 1, 18, "west", "lodowki");
            crate(105, 1, 26, "west", "zaplecze");
            prop(101, 1, 27, PALETA, "north");
            set(105, 1, 23, "barrel[facing=up,open=false]");
            set(105, 1, 24, "barrel[facing=up,open=false]");
            traces(73, 11, 105, 27, 1, 1, 4);
            graffiti(84, 11, 99, 11, 2, "TU BYŁ", "TURNUS", "1989");
        }

        private void upperFloor(int L) {
            fill(80, L + 1, 11, 80, L + 4, 17, "white_concrete");
            fill(80, L + 1, 21, 80, L + 4, 27, "white_concrete");
            fill(81, L + 1, 17, 105, L + 4, 17, "white_concrete");
            fill(81, L + 1, 21, 105, L + 4, 21, "white_concrete");
            for (int x : new int[]{86, 92, 98}) {
                fill(x, L + 1, 11, x, L + 4, 16, "white_concrete");
                fill(x, L + 1, 22, x, L + 4, 27, "white_concrete");
            }
            int n = 0;
            for (int[] r : ROOMS) {
                int x1 = r[0];
                int x2 = r[1];
                // pokój od strony drogi
                door(x1 + 2, L + 1, 17, "birch_door", "south", "left", chance(0.6));
                if (x2 == 105 && L == 5) {
                    // łazienka na piętrze
                    f.toilet(x1, L + 1, 11, "north");
                    f.toilet(x1 + 2, L + 1, 11, "north");
                    f.sink(x2, L + 1, 13, "east");
                    crate(x2, L + 1, 11, "west", "toalety");
                } else {
                    bed(x1, L + 1, 11, "south");
                    if (chance(0.7)) {
                        crate(x1 + 3, L + 1, 11, "south", "pokoj");
                    }
                    prop(x2, L + 1, 15, chance(0.5) ? KOMODA : SZAFA, "west");
                }
                // pokój od jeziora
                door(x1 + 2, L + 1, 21, "birch_door", "north", "left", chance(0.6));
                bed(x1, L + 1, 27, "north");
                if (chance(0.7) || n == 0) {
                    crate(x1 + 3, L + 1, 27, "north", "pokoj");
                }
                prop(x2, L + 1, 23, chance(0.5) ? KOMODA : SZAFA, "west");
                f.chair(x2 - 1, L + 1, 27, "south", "birch");
                n++;
            }
            for (int x = 82; x <= 104; x += 5) {
                f.hangingLamp(x, L + 4, 19);
            }
            traces(81, 18, 105, 20, L + 1, 1, 3);
            traces(73, 11, 79, 22, L + 1, 0, 2);
        }

        private void roof() {
            set(73, 15, 12, "air");
            crate(100, 16, 20, "north", "dach");
            crate(78, 16, 26, "north", "dach");
            // zbiornik na wodę i maszt
            for (int x = 90; x <= 93; x++) {
                for (int z = 13; z <= 16; z++) {
                    fill(x, 16, z, x, 18, z, "light_gray_concrete");
                }
            }
            fill(84, 16, 26, 84, 21, 26, "iron_bars");
            set(84, 22, 26, "lightning_rod[facing=up,powered=false,waterlogged=false]");
            // napis na dachu od jeziora
            for (int x = 86; x <= 98; x++) {
                set(x, 16, 27, "spruce_planks");
                set(x, 17, 27, x % 2 == 0 ? "blue_concrete" : "white_concrete");
            }
        }

        // ------------------------------------------------------------------ domki kempingowe

        private void cabin(int x0, int z0, boolean doorSouth, int index) {
            int x4 = x0 + 4;
            int z4 = z0 + 4;
            for (int x = x0; x <= x4; x++) {
                for (int z = z0; z <= z4; z++) {
                    set(x, 0, z, "spruce_planks");
                    boolean edge = x == x0 || x == x4 || z == z0 || z == z4;
                    boolean corner = (x == x0 || x == x4) && (z == z0 || z == z4);
                    if (edge) {
                        fill(x, 1, z, x, 3, z, corner ? "stripped_dark_oak_log[axis=y]" : "spruce_planks");
                    } else {
                        fill(x, 1, z, x, 4, z, "air");
                    }
                }
                // dwuspadowy dach z kalenicą wzdłuż z
                String mat = "dark_oak";
                int y = x == x0 || x == x4 ? 4 : x == x0 + 1 || x == x4 - 1 ? 5 : 6;
                for (int z = z0 - 1; z <= z4 + 1; z++) {
                    if (y == 6) {
                        set(x, 6, z, slab(mat, "bottom"));
                    } else {
                        set(x, y, z, stairs(mat, x < x0 + 2 ? "east" : "west"));
                    }
                }
            }
            for (int z : new int[]{z0, z4}) {
                fill(x0 + 1, 4, z, x4 - 1, 4, z, "spruce_planks");
                set(x0 + 2, 5, z, "spruce_planks");
            }
            set(x0, 2, z0 + 2, pane());
            set(x4, 2, z0 + 2, pane());
            int front = doorSouth ? z4 : z0;
            int back = doorSouth ? z0 + 1 : z4 - 1;
            int inner = doorSouth ? z4 - 1 : z0 + 1;
            door(x0 + 2, 1, front, "spruce_door", doorSouth ? "south" : "north", "left", chance(0.5));
            bed(x0 + 1, 1, back, doorSouth ? "south" : "north");
            if (index != 6) {
                crate(x0 + 3, 1, back, doorSouth ? "south" : "north", "domek");
            }
            if (chance(0.6)) {
                f.table(x0 + 3, 1, inner, "spruce");
            }
            sign(x0 + 1, 2, front + (doorSouth ? 1 : -1), doorSouth ? "south" : "north", "DOMEK", "NR " + (index + 1), "", "");
        }

        // ------------------------------------------------------------------ kawiarnia

        private void cafe() {
            Palette walls = new Palette(rnd).add("brown_terracotta", 20).add("spruce_planks", 20);
            hall(30, 44, 44, 54, new int[]{0}, 4, walls, "spruce_planks");
            for (int x = 32; x <= 42; x++) {
                for (int y = 1; y <= 3; y++) {
                    set(x, y, 54, x == 37 || x == 38 ? "air" : y == 1 ? "spruce_planks" : pane());
                }
            }
            door(37, 1, 54, "spruce_door", "south", "left", true);
            door(38, 1, 54, "spruce_door", "south", "right", chance(0.5));
            door(37, 1, 44, "spruce_door", "north", "left", chance(0.6));
            // bufet
            f.desk(32, 1, 47, 39, 47, "spruce");
            crate(33, 1, 45, "south", "lada");
            crate(31, 1, 45, "east", "lodowki");
            crate(43, 1, 45, "west", "zaplecze");
            f.sink(36, 1, 45, "north");
            f.dining(33, 1, 50, true, "spruce");
            f.dining(40, 1, 50, true, "spruce");
            f.hangingLamp(36, 3, 49);
            // taras
            for (int x = 30; x <= 44; x++) {
                for (int z = 55; z <= 59; z++) {
                    set(x, 0, z, "spruce_planks");
                }
            }
            for (int x : new int[]{32, 37, 42}) {
                umbrella(x, 57, x == 37 ? "orange" : "white");
                if (x != 37) {
                    f.chair(x - 1, 1, 57, "west", "spruce");
                    f.chair(x + 1, 1, 57, "east", "spruce");
                }
            }
            crate(44, 1, 59, "north", "plac");
            sign(34, 4, 55, "south", "KAWIARNIA", "„POD ŻAGLEM”", "LODY, KAWA", "NIECZYNNE");
            traces(31, 45, 43, 53, 1, 0, 3);
        }

        /** Parasol: kij z płotka i daszek z wełny na y 3. */
        private void umbrella(int x, int z, String color) {
            fill(x, 1, z, x, 2, z, "spruce_fence");
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    set(x + dx, 3, z + dz, dx == 0 || dz == 0 ? color + "_wool" : color + "_carpet");
                }
            }
        }

        // ------------------------------------------------------------------ przystań i pomost

        private void boathouse() {
            hall(42, 62, 52, 70, new int[]{0}, 4, wood, "spruce_planks");
            door(47, 1, 62, "spruce_door", "north", "left", true);
            fill(44, 1, 70, 50, 3, 70, "air");
            for (int x = 44; x <= 50; x++) {
                set(x, 0, 70, "spruce_planks");
                for (int z = 71; z < shore[x]; z++) {
                    set(x, 0, z, "spruce_planks");
                }
            }
            crate(43, 1, 63, "east", "przystan");
            crate(51, 1, 68, "west", "przystan");
            bed(50, 1, 63, "east");
            prop(43, 1, 68, PALETA, "east");
            set(43, 1, 66, "respawn_anchor[charges=0]");
            for (int z = 64; z <= 68; z += 2) {
                set(52 - 1, 3, z, "chain[axis=y,waterlogged=false]");
            }
            sign(46, 3, 61, "north", "WYPOŻYCZALNIA", "SPRZĘTU", "WODNEGO", "KAJAKI – BRAK");
            set(46, 3, 62, "spruce_planks");
            traces(43, 63, 51, 69, 1, 0, 2);
        }

        private void pier() {
            int start = shore[61] - 1;
            int end = start + 14;
            for (int z = start; z <= end; z++) {
                boolean head = z >= end - 4;
                int xa = head ? 56 : 60;
                int xb = head ? 66 : 62;
                for (int x = xa; x <= xb; x++) {
                    set(x, 1, z, chance(0.95) ? "spruce_planks" : slab("spruce", "top"));
                }
                if (z % 4 == 0 || z == end) {
                    for (int x : new int[]{xa, xb}) {
                        for (int y = -3; y <= 0; y++) {
                            if (get(x, y, z).contains("water") || get(x, y, z).contains("seagrass")) {
                                set(x, y, z, "spruce_log[axis=y]");
                            }
                        }
                    }
                }
            }
            for (int x = 56; x <= 66; x++) {
                if (x < 60 || x > 62) {
                    set(x, 2, end, "spruce_fence");
                }
            }
            set(56, 2, end - 4, "spruce_fence");
            set(66, 2, end - 4, "spruce_fence");
            set(56, 3, end - 4, "lantern[hanging=false,waterlogged=false]");
            crate(65, 2, end - 2, "west", "przystan");
            set(57, 2, end - 2, "barrel[facing=up,open=false]");
            sign(61, 2, start, "north", "POMOST", "SKAKANIE", "WZBRONIONE", "");
        }

        // ------------------------------------------------------------------ zapora

        private void dam() {
            int z1 = Math.min(shore[LAKE_EAST], shore[LAKE_EAST - 1]) - 1;
            int z2 = Math.max(bottom[LAKE_EAST], bottom[LAKE_EAST - 1]) + 1;
            Palette concrete = new Palette(rnd).add("light_gray_concrete", 30).add("stone_bricks", 4).add("cracked_stone_bricks", 1);
            for (int z = z1; z <= z2; z++) {
                for (int x = DAM_X; x <= DAM_X + 3; x++) {
                    fill(x, -G, z, x, -1, z, concrete);
                    set(x, 0, z, x == DAM_X || x == DAM_X + 3 ? "polished_andesite" : "smooth_stone");
                }
                if (chance(0.85)) {
                    set(DAM_X, 1, z, "iron_bars");
                }
                set(DAM_X + 3, 1, z, "iron_bars");
            }
            // niecka przelewu za zaporą
            for (int x = DAM_X + 4; x <= DAM_X + 11; x++) {
                for (int z = LAKE_Z - 4; z <= LAKE_Z + 4; z++) {
                    boolean edge = x == DAM_X + 11 || z == LAKE_Z - 4 || z == LAKE_Z + 4;
                    fill(x, -3, z, x, 0, z, "air");
                    set(x, -4, z, "light_gray_concrete");
                    if (edge) {
                        fill(x, -3, z, x, 0, z, concrete);
                    } else if (x > DAM_X + 4) {
                        set(x, -3, z, "water");
                    } else {
                        set(x, -3, z, "light_gray_concrete");
                    }
                }
            }
            for (int z = LAKE_Z - 1; z <= LAKE_Z + 1; z++) {
                set(DAM_X + 3, 1, z, "iron_bars");
                set(DAM_X + 3, -1, z, "air");
                set(DAM_X + 3, -2, z, "air");
                set(DAM_X + 3, -3, z, "light_gray_concrete");
            }
            // zasuwy i budka obsługi na północnym końcu
            for (int z : new int[]{LAKE_Z - 3, LAKE_Z + 3}) {
                set(DAM_X + 1, 1, z, "grindstone[face=floor,facing=north]");
            }
            hall(112, 66, 117, 71, new int[]{0}, 4, brick, "polished_andesite");
            door(114, 1, 71, "spruce_door", "south", "left", true);
            prop(116, 1, 67, Furniture.BEBEN_KABLA, "west");
            crate(113, 1, 67, "east", "zapora");
            set(116, 1, 70, "lever[face=wall,facing=west,powered=false]");
            sign(115, 3, 72, "south", "ZAPORA", "WSTĘP", "WZBRONIONY", "ZARZĄD WÓD");
            set(115, 3, 71, "bricks");
            sign(DAM_X + 1, 1, z2 + 1, "south", "PRZEJŚCIE", "KORONĄ ZAPORY", "NA WŁASNE", "RYZYKO");
        }

        // ------------------------------------------------------------------ plaża

        private void beachLife() {
            // przebieralnie
            String[] colors = {"blue_terracotta", "white_terracotta", "light_blue_terracotta", "white_terracotta"};
            for (int i = 0; i < 4; i++) {
                int x0 = 66 + 3 * i;
                for (int x = x0; x <= x0 + 2; x++) {
                    for (int z = 62; z <= 64; z++) {
                        if (x != x0 + 1 || z == 62) {
                            fill(x, 1, z, x, 2, z, colors[i]);
                        }
                        set(x, 3, z, slab("smooth_stone", "bottom"));
                    }
                }
                set(x0 + 1, 1, 64, "air");
                set(x0 + 1, 2, 64, "air");
                door(x0 + 1, 1, 64, "birch_door", "south", "left", chance(0.5));
                if (i % 2 == 1) {
                    crate(x0 + 1, 1, 63, "south", "plaza");
                }
            }
            // parasole, leżaki i ręczniki
            int[][] spots = {{94, 66}, {101, 64}, {108, 67}, {57, 66}, {74, 68}};
            for (int[] s : spots) {
                umbrella(s[0], s[1], pick("red", "yellow", "white", "blue"));
                set(s[0] + 2, 1, s[1], stairs("birch", "west"));
                set(s[0] + 2, 1, s[1] + 1, slab("birch", "bottom"));
                set(s[0] - 2, 1, s[1] + 1, pick("red", "yellow", "light_blue") + "_carpet");
            }
            crate(103, 1, 66, "north", "plaza");
            crate(60, 1, 63, "north", "plaza");
            // boje kąpieliska
            for (int x = 66; x <= 104; x += 3) {
                int z = shore[x] + 8;
                if (lake(x, z)) {
                    set(x, 0, z, x % 2 == 0 ? "red_concrete" : "white_concrete");
                }
            }
            // grążele przy brzegu po bokach
            for (int x = 0; x < WIDTH; x++) {
                for (int z = Math.max(0, shore[x]); z <= bottom[x]; z++) {
                    if (x > 38 && z < bottom[x] - 3 || x >= 52 && x <= 70) {
                        continue;
                    }
                    if (stones.at(x * 5, z * 5) > 0.7 && get(x, 0, z).contains("water")) {
                        set(x, 1, z, "lily_pad");
                    }
                }
            }
            sign(63, 2, 61, "south", "KĄPIELISKO", "STRZEŻONE", "RATOWNIK:", "KIEDYŚ BYŁ");
            set(63, 1, 61, "spruce_fence");
            set(63, 2, 60, "spruce_planks");
            set(63, 1, 60, "spruce_fence");
        }

        private void lifeguardTower() {
            for (int[] c : new int[][]{{83, 64}, {87, 64}, {83, 68}, {87, 68}}) {
                fill(c[0], 1, c[1], c[0], 4, c[1], "stripped_spruce_log[axis=y]");
                fill(c[0], 6, c[1], c[0], 8, c[1], "spruce_fence");
            }
            fill(85, 1, 68, 85, 4, 68, "spruce_planks");
            for (int x = 83; x <= 87; x++) {
                for (int z = 64; z <= 68; z++) {
                    set(x, 5, z, "spruce_planks");
                    set(x, 9, z, slab("spruce", "bottom"));
                    boolean edge = x == 83 || x == 87 || z == 64 || z == 68;
                    boolean corner = (x == 83 || x == 87) && (z == 64 || z == 68);
                    if (edge && !corner && !(x == 85 && z == 68)) {
                        set(x, 6, z, "spruce_fence");
                    }
                }
            }
            for (int y = 1; y <= 5; y++) {
                set(85, y, 69, ladder("south"));
            }
            bed(84, 6, 65, "east");
            crate(86, 6, 67, "west", "ratownik");
            set(84, 6, 67, "red_banner[rotation=8]");
            sign(85, 3, 63, "north", "RATOWNIK", "WOPR", "", "");
            set(85, 3, 64, "spruce_planks");
            set(85, 2, 64, "spruce_planks");
            set(85, 1, 64, "spruce_planks");
        }

        // ------------------------------------------------------------------ muszla koncertowa i parkiet

        private void stage() {
            for (int x = 106; x <= 124; x++) {
                for (int z = 38; z <= 48; z++) {
                    boolean edge = x == 106 || x == 124 || z == 38;
                    set(x, 0, z, edge ? "stone_bricks" : (x + z) % 2 == 0 ? "oak_planks" : "stripped_oak_wood[axis=x]");
                }
            }
            f.bench(107, 1, 39, 6, true, "north", "spruce");
            f.bench(117, 1, 39, 6, true, "north", "spruce");
            // scena
            for (int x = 109; x <= 121; x++) {
                for (int z = 51; z <= 58; z++) {
                    set(x, 1, z, "smooth_stone");
                }
            }
            for (int x = 113; x <= 117; x++) {
                set(x, 1, 50, stairs("smooth_stone", "south"));
                set(x, 0, 49, "stone_bricks");
            }
            // muszla: ćwierć kuli otwarta na parkiet
            for (int x = 106; x <= 124; x++) {
                for (int z = 51; z <= 59; z++) {
                    for (int y = 1; y <= 10; y++) {
                        double r = Math.sqrt(Math.pow(x - 115, 2) + Math.pow(y - 1, 2) + Math.pow(z - 51, 2));
                        if (r >= 6.8 && r < 7.9) {
                            int ring = (int) Math.round(Math.atan2(y - 1, z - 51 + 0.01) * 4);
                            set(x, y, z, ring % 2 == 0 ? "white_concrete" : "light_blue_concrete");
                        }
                    }
                }
            }
            bed(112, 2, 55, "east");
            crate(118, 2, 56, "west", "muszla");
            set(115, 2, 57, "jukebox");
            set(116, 2, 52, "end_rod[facing=up]");
            set(110, 2, 52, "note_block[instrument=harp,note=0,powered=false]");
            for (int[] p : new int[][]{{106, 38}, {124, 38}, {106, 48}, {124, 48}}) {
                lampPost(p[0], p[1]);
            }
            sign(115, 3, 37, "north", "DANCING", "SOBOTA 20:00", "ZESPÓŁ „FALA”", "");
            set(115, 3, 38, "spruce_planks");
            fill(115, 1, 38, 115, 2, 38, "spruce_fence");
        }

        // ------------------------------------------------------------------ plac zabaw i boisko

        private void playground() {
            for (int x = 86; x <= 100; x++) {
                for (int z = 36; z <= 46; z++) {
                    set(x, 0, z, ground.pick(x * 3, z * 3, 0.5, "sand", "grass_block"));
                }
            }
            // piaskownica
            for (int x = 88; x <= 91; x++) {
                for (int z = 38; z <= 41; z++) {
                    boolean edge = x == 88 || x == 91 || z == 38 || z == 41;
                    set(x, 0, z, "sand");
                    if (edge) {
                        set(x, 1, z, slab("oak", "bottom"));
                    }
                }
            }
            prop(89, 1, 39, ZABAWKI, "south");
            // huśtawka
            fill(94, 1, 38, 94, 4, 38, "stripped_spruce_log[axis=y]");
            fill(99, 1, 38, 99, 4, 38, "stripped_spruce_log[axis=y]");
            fill(95, 4, 38, 98, 4, 38, "stripped_spruce_log[axis=x]");
            for (int x : new int[]{96, 97}) {
                set(x, 3, 38, "chain[axis=y,waterlogged=false]");
                set(x, 2, 38, "chain[axis=y,waterlogged=false]");
                set(x, 1, 38, slab("spruce", "top"));
            }
            // karuzela
            set(95, 1, 43, "stripped_spruce_log[axis=y]");
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                set(95 + d[0], 1, 43 + d[1], slab("cut_copper", "bottom"));
            }
            set(95, 2, 43, "lightning_rod[facing=up,powered=false,waterlogged=false]");
            crate(100, 1, 46, "west", "plac");
            sign(87, 2, 35, "north", "PLAC ZABAW", "RODZICE", "PILNUJĄ", "DZIECI");
            set(87, 1, 35, "spruce_fence");
            set(87, 2, 36, "spruce_planks");
            set(87, 1, 36, "spruce_fence");
        }

        private void pitch() {
            for (int x = 110; x <= 127; x++) {
                for (int z = 8; z <= 30; z++) {
                    boolean line = x == 110 || x == 127 || z == 8 || z == 30 || z == 19;
                    set(x, 0, z, line ? "white_concrete" : ground.pick(x * 2, z * 2, 0.2, "coarse_dirt", "grass_block"));
                }
            }
            for (int z : new int[]{9, 29}) {
                fill(116, 1, z, 116, 2, z, "white_concrete");
                fill(121, 1, z, 121, 2, z, "white_concrete");
                fill(116, 3, z, 121, 3, z, "white_concrete");
                int net = z == 9 ? 8 : 30;
                fill(117, 1, net, 120, 2, net, "iron_bars");
            }
            crate(127, 1, 7, "south", "plac");
            f.bench(108, 1, 12, 6, false, "west", "spruce");
        }

        // ------------------------------------------------------------------ las

        private boolean freeForTree(int x, int z) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int px = x + dx;
                    int pz = z + dz;
                    if (px < 1 || pz < 6 || px >= WIDTH - 1 || pz >= DEPTH - 1) {
                        return false;
                    }
                    String s = get(px, 0, pz);
                    if (!s.contains("grass_block") && !s.contains("podzol") && !s.contains("coarse_dirt")) {
                        return false;
                    }
                    for (int y = 1; y <= 11; y++) {
                        if (!air(px, y, pz) || isCrate(px, y, pz)) {
                            return false;
                        }
                    }
                }
            }
            return true;
        }

        private void trees() {
            List<int[]> placed = new ArrayList<>();
            for (int i = 0; i < 900 && placed.size() < 70; i++) {
                int x = 2 + rnd.nextInt(WIDTH - 4);
                int z = 7 + rnd.nextInt(DEPTH - 8);
                boolean close = placed.stream().anyMatch(p -> Math.abs(p[0] - x) + Math.abs(p[1] - z) < 6);
                if (close || !freeForTree(x, z)) {
                    continue;
                }
                placed.add(new int[]{x, z});
                int h = 7 + rnd.nextInt(4);
                fill(x, 1, z, x, h, z, "spruce_log[axis=y]");
                String leaves = "spruce_leaves[distance=1,persistent=true,waterlogged=false]";
                for (int y = 4; y <= h + 1; y++) {
                    int r = y >= h ? 0 : (h - y) % 2 == 0 ? 1 : 2;
                    if (y == h + 1) {
                        set(x, y, z, leaves);
                        continue;
                    }
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (Math.abs(dx) + Math.abs(dz) <= r + (r == 2 ? 1 : 0) && air(x + dx, y, z + dz)) {
                                set(x + dx, y, z + dz, leaves);
                            }
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------------ teren

        private void yardDetails() {
            for (int z = 12; z <= 58; z += 9) {
                lampPost(61, z);
                lampPost(66, z + 4);
            }
            for (int x = 10; x <= 124; x += 12) {
                if (air(x, 1, 35) && !get(x, 0, 35).contains("planks")) {
                    lampPost(x, 35);
                }
            }
            f.bench(67, 1, 40, 4, false, "east", "spruce");
            f.bench(60, 1, 46, 4, false, "west", "spruce");
            crate(67, 1, 30, "west", "smietnik");
            crate(2, 1, 41, "east", "plac");
            for (int x = 2; x < WIDTH - 1; x++) {
                for (int z = 6; z < DEPTH; z++) {
                    String s = get(x, 0, z);
                    if (!s.contains("grass_block") && !s.contains("podzol") && !s.contains("coarse_dirt")) {
                        continue;
                    }
                    if (air(x, 1, z) && air(x, 2, z) && !isCrate(x, 1, z) && chance(0.16)) {
                        set(x, 1, z, chance(0.7) ? "short_grass" : chance(0.6) ? "fern" : "sweet_berry_bush[age=1]");
                    }
                }
            }
        }

        private void stories() {
            sign(74, 3, 11, "south", "REGULAMIN:", "CISZA NOCNA", "OD 22:00", "OBOWIĄZUJE");
            sign(99, 3, 11, "south", "OBIAD 13:00", "KOLACJA 18:00", "DOKŁADEK", "NIE MA");
            sign(73, 7, 20, "east", "POKOJE", "101-108", "→", "");
            sign(73, 12, 20, "east", "POKOJE", "201-208", "→", "");
            sign(95, 8, 20, "south", "KTO ZABRAŁ", "TELEWIZOR", "ZE ŚWIETLICY", "NIECH ODDA");
            sign(40, 3, 46, "south", "LODY", "WODNE", "500 ZŁ", "(NIE MA)");
            sign(44, 3, 66, "east", "KAJAKI", "ROZKRADZIONE", "1994", "");
            sign(120, 2, 7, "north", "BOISKO", "MECZ", "WCZASOWICZE", "KONTRA KADRA");
        }

        // ------------------------------------------------------------------ mieszkańcy AxonNPC2 i zrzut

        private void npcs() {
            marker(81, 1, 14, "west", "npc-kierownik");
            marker(92, 1, 20, "north", "npc-ocalaly");
            marker(46, 1, 66, "south", "npc-ocalaly");
            marker(86, 6, 66, "south", "npc-ratownik");
            marker(115, 2, 54, "north", "npc-powsinoga");
            marker(16, 1, 37, "north", "npc-spiacy");
            // zrzut spada na parkiet przed muszlą
            crate(115, 1, 44, "north", "zrzut");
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
