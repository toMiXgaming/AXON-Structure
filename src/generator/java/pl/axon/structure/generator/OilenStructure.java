package pl.axon.structure.generator;

import pl.axon.structure.api.Entrance;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;
import pl.axon.structure.core.Traits;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static pl.axon.structure.generator.Furniture.KRZESLO_BIUROWE;
import static pl.axon.structure.generator.Furniture.OPONY;
import static pl.axon.structure.generator.Furniture.PALETA;
import static pl.axon.structure.generator.Furniture.REGAL_MAGAZYNOWY;
import static pl.axon.structure.generator.Furniture.SPIND;

/**
 * Opuszczona stacja paliw Oilen przy drodze: wiata z napisem OILEN i czterema dystrybutorami na wyspie, pylon
 * z cenami, pawilon (sala sprzedaży z ladą, kasą, regałami i lodówkami; zaplecze z biurem, toaletami i magazynem),
 * myjnia z wrakiem w środku, a na tylnym placu naziemny zbiornik paliwa, zbiornik gazu, budka telefoniczna
 * i blaszak mechanika.
 * <p>
 * Struktura ma {@code grunt: 1}. Wysokości w kodzie liczone są od gruntu (0 = asfalt).
 * <pre>
 *  z 0-3     droga, wjazd x 8 i wyjazd x 42
 *  z 4-22    plac: wiata x 6-30 / z 7-17 (dach y 6, napis y 8-12), pylon x 46-47
 *  z 24-40   myjnia x 2-14, przejście x 15-21, pawilon x 22-46 (sala z 25-32, zaplecze z 34-39)
 *  z 41-48   tylny plac: blaszak x 2-10, zbiornik x 18-30, gaz x 35-38, budka x 46-48
 *  z 49      siatka
 * </pre>
 * Meble z paczki (kasa, lada, dystrybutor, lodówka, kibel, regał sklepowy, rozdzielnia, kanistry, wózek, frytkownica)
 * są blokami vanilla, które plugin zamienia na modele (sekcja {@code meble.bloki} w configu).
 */
public final class OilenStructure implements StructureDefinition {

    private static final int WIDTH = 52;
    private static final int DEPTH = 50;
    private static final int G = 1;
    private static final int HEIGHT = G + 14;

    @Override
    public String id() {
        return "oilen";
    }

    @Override
    public String displayName() {
        return "Opuszczona stacja paliw Oilen";
    }

    @Override
    public String description() {
        return "stacja paliw z wiatą i dystrybutorami, pawilonem ze sklepem i zapleczem, myjnią i tylnym placem ze zbiornikami";
    }

    @Override
    public Blueprint build(Random random) {
        Traits defaults = Traits.defaults();
        // wjazd i wyjazd z drogi biegnącej wzdłuż frontu
        Traits traits = new Traits(List.of(new Entrance(8, 0, "north"), new Entrance(42, 0, "north")), true, null,
                defaults.zones(), defaults.climates(), false, Map.of());
        return new Builder(random).build().traits(traits);
    }

    private static final class Builder {
        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;
        private final Palette rock;
        private final Palette brick;
        private final Palette plaster;
        private final Palette tin;
        private final List<Runnable> residents = new ArrayList<>();
        private final Patches ground;
        private final Patches paving;
        private final Patches stones;

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            ground = new Patches(rnd, 8);
            paving = new Patches(rnd, 6);
            stones = new Patches(rnd, 4);
            rock = new Palette(rnd).add("stone", 60).add("andesite", 3);
            brick = new Palette(rnd).add("bricks", 60).add("cracked_stone_bricks", 1);
            plaster = new Palette(rnd).add("white_concrete", 40).add("white_terracotta", 4).add("light_gray_concrete", 2);
            tin = new Palette(rnd).add("light_gray_terracotta", 30).add("gray_terracotta", 1);
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            fence();
            canopy();
            pylon();
            pavilion();
            carWash();
            backyard();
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

        private void terrain() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    set(x, -1, z, "dirt");
                    String surface;
                    if (z <= 3) {
                        surface = paving.pick(x, z, 0.62, "black_concrete", 0.82, "gray_concrete", "cobblestone");
                    } else if (z <= 22) {
                        surface = paving.pick(x * 2, z * 2, 0.55, "gray_concrete", 0.78, "black_concrete", 0.9, "cobblestone",
                                "gravel");
                    } else if (x >= 15 && x <= 21 || z >= 41 && z <= 44 || x >= 2 && x <= 14 && z <= 40) {
                        surface = paving.pick(x, z, 0.2, "gravel", 0.3, "andesite", "light_gray_concrete");
                    } else {
                        surface = ground.pick(x, z, 0.3, "gravel", 0.5, "coarse_dirt", 0.58, "dirt", "grass_block");
                    }
                    set(x, 0, z, surface);
                }
            }
            // krawężnik od drogi poza wjazdami
            for (int x = 0; x < WIDTH; x++) {
                if (Math.abs(x - 8) > 4 && Math.abs(x - 42) > 4) {
                    set(x, 0, 4, "smooth_stone");
                }
            }
            // linie parkingowe
            for (int x = 33; x <= 49; x += 4) {
                for (int z = 18; z <= 21; z++) {
                    set(x, 0, z, "white_concrete");
                }
            }
        }

        private void fence() {
            for (int z = 23; z <= 49; z++) {
                post(0, z, z % 4 == 0);
                post(51, z, z % 4 == 0);
            }
            for (int x = 1; x <= 50; x++) {
                post(x, 49, x % 4 == 0);
            }
        }

        private void post(int x, int z, boolean pillar) {
            if (pillar) {
                fill(x, 1, z, x, 2, z, "polished_andesite");
            } else if (chance(0.8)) {
                fill(x, 1, z, x, 2, z, "iron_bars");
            }
        }

        // ------------------------------------------------------------------ wiata i dystrybutory

        private static final String[] OILEN = {
                "111 111 100 111 1001",
                "101 010 100 100 1101",
                "101 010 100 110 1011",
                "101 010 100 100 1001",
                "111 111 111 111 1001"};

        private void canopy() {
            for (int[] p : new int[][]{{8, 9}, {8, 15}, {28, 9}, {28, 15}}) {
                fill(p[0], 1, p[1], p[0], 5, p[1], "polished_andesite");
            }
            for (int x = 6; x <= 30; x++) {
                for (int z = 7; z <= 17; z++) {
                    boolean edge = x == 6 || x == 30 || z == 7 || z == 17;
                    set(x, 6, z, edge ? "lime_terracotta" : chance(0.96) ? "light_gray_concrete" : "air");
                }
            }
            for (int x = 9; x <= 27; x += 6) {
                for (int z = 9; z <= 15; z += 6) {
                    set(x, 5, z, hanging());
                }
            }
            // napis OILEN na tablicy nad frontem
            fill(7, 7, 8, 29, 13, 8, "white_concrete");
            for (int r = 0; r < OILEN.length; r++) {
                String row = OILEN[r];
                for (int i = 0; i < row.length(); i++) {
                    if (row.charAt(i) == '1') {
                        set(8 + i, 12 - r, 7, "lime_concrete");
                    }
                }
            }
            for (int x = 7; x <= 29; x++) {
                set(x, 7, 7, "yellow_concrete");
            }
            // wyspa z czterema dystrybutorami
            for (int x = 10; x <= 26; x++) {
                set(x, 1, 12, slab("smooth_stone", "bottom"));
            }
            for (int x : new int[]{11, 15, 21, 25}) {
                set(x, 1, 12, "damaged_anvil[facing=" + (x < 18 ? "north" : "south") + "]");
                set(x, 2, 12, "barrier");
            }
            set(13, 1, 12, "composter[level=" + rnd.nextInt(4) + "]");
            set(23, 1, 12, "composter[level=0]");
            set(18, 1, 12, "respawn_anchor[charges=0]");
            crate(10, 1, 12, "west", "paliwo");
            crate(26, 1, 12, "east", "paliwo");
            // drabina na dach wiaty przy filarze
            for (int y = 1; y <= 6; y++) {
                set(28, y, 16, ladder("south"));
            }
            crate(20, 7, 14, "north", "dach");
            crate(10, 7, 10, "south", "plac");
        }

        private void pylon() {
            fill(46, 1, 6, 47, 9, 6, "white_concrete");
            fill(46, 10, 6, 47, 10, 6, "lime_concrete");
            sign(46, 7, 5, "north", "OILEN", "ON: ---", "PB 95: ---", "LPG: ---");
            sign(47, 7, 5, "north", "CZYNNE", "CAŁĄ DOBĘ", "", "(BYŁO)");
            sign(46, 4, 5, "north", "MYJNIA", "HOT-DOG", "KAWA", "");
        }

        // ------------------------------------------------------------------ pawilon

        private void pavilion() {
            hall(22, 24, 46, 40, new int[]{0}, 5, plaster, "smooth_stone");
            for (int x = 22; x <= 46; x++) {
                set(x, 4, 24, "lime_terracotta");
                set(x, 4, 40, "lime_terracotta");
            }
            // szklany front
            for (int x = 24; x <= 44; x++) {
                for (int y = 1; y <= 3; y++) {
                    set(x, y, 24, y == 1 && x % 5 == 0 ? "white_concrete" : pane());
                }
            }
            door(30, 1, 24, "iron_door", "north", "left", true);
            door(31, 1, 24, "iron_door", "north", "right", true);
            set(30, 1, 24, "air");
            set(30, 2, 24, "air");
            set(31, 1, 24, "air");
            set(31, 2, 24, "air");
            sign(34, 5, 23, "north", "OILEN", "SKLEP", "", "");
            // podział: sala / zaplecze
            fill(23, 1, 33, 45, 4, 33, "white_concrete");
            fill(31, 1, 34, 31, 4, 39, "white_concrete");
            fill(36, 1, 34, 36, 4, 39, "white_concrete");
            door(27, 1, 33, "spruce_door", "south", "left", true);
            door(33, 1, 33, "birch_door", "south", "left", chance(0.5));
            door(40, 1, 33, "spruce_door", "south", "left", chance(0.7));
            door(42, 1, 40, "iron_door", "south", "left", true);
            set(42, 1, 40, "air");
            set(42, 2, 40, "air");
            hall2Sales();
            backRooms();
            // dach
            set(44, 6, 40, "air");
            for (int y = 1; y <= 5; y++) {
                set(44, y, 41, ladder("south"));
            }
            crate(30, 6, 37, "north", "dach");
            crate(43, 6, 27, "west", "dach");
            fill(36, 6, 30, 37, 6, 31, "light_gray_concrete");
            fill(25, 6, 38, 25, 9, 38, "iron_bars");
            set(25, 10, 38, "lightning_rod[facing=up,powered=false,waterlogged=false]");
        }

        private void hall2Sales() {
            // lada z kasą i okienkiem sklepu
            bp.crate(25, 1 + G, 27, "east", "punkt-sklep-stacja");
            for (int z = 26; z <= 28; z++) {
                set(25, 1, z, "jack_o_lantern[facing=east]");
            }
            set(25, 2, 27, "ender_chest[facing=east,waterlogged=false]");
            crate(23, 1, 26, "east", "lada");
            crate(23, 1, 29, "east", "lada");
            // trzy regały sklepowe 3 × 2
            for (int x0 : new int[]{29, 34, 39}) {
                for (int x = x0; x <= x0 + 2; x++) {
                    set(x, 1, 29, "bee_nest[facing=north,honey_level=0]");
                    set(x, 2, 29, "bee_nest[facing=north,honey_level=0]");
                }
            }
            crate(32, 1, 30, "north", "sklep");
            crate(37, 1, 31, "north", "sklep");
            crate(42, 1, 30, "north", "sklep");
            crate(29, 1, 26, "south", "sklep");
            // lodówki pod ścianą
            for (int z : new int[]{26, 28, 30}) {
                set(45, 1, z, "calibrated_sculk_sensor[facing=west,power=0,sculk_sensor_phase=inactive,waterlogged=false]");
                set(45, 2, z, "barrier");
            }
            crate(45, 1, 27, "west", "lodowki");
            crate(45, 1, 31, "west", "lodowki");
            bp.crate(45, 1 + G, 32, "west", "punkt-sklep-automat-napoje");
            set(45, 1, 32, "calibrated_sculk_sensor[facing=west,power=0,sculk_sensor_phase=inactive,waterlogged=false]");
            set(45, 2, 32, "barrier");
            // kącik z hot-dogami
            set(40, 1, 25, "vault[facing=south,ominous=false,vault_state=inactive]");
            set(41, 1, 25, "jack_o_lantern[facing=south]");
            set(36, 1, 26, "lodestone");
            set(28, 1, 32, "lodestone");
            traces(26, 25, 44, 32, 1, 1, 4);
        }

        private void backRooms() {
            // biuro
            set(24, 1, 35, "lectern[facing=south,has_book=false,powered=false]");
            prop(24, 1, 36, KRZESLO_BIUROWE, "north");
            set(30, 1, 34, "sticky_piston[extended=false,facing=west]");
            f.table(27, 1, 36, "spruce");
            bed(28, 1, 39, "east");
            crate(23, 1, 39, "east", "zaplecze");
            prop(23, 1, 37, SPIND, "east");
            // toalety
            set(32, 1, 39, "end_portal_frame[eye=false,facing=north]");
            set(34, 1, 39, "end_portal_frame[eye=false,facing=north]");
            f.sink(35, 1, 35, "east");
            crate(35, 1, 37, "west", "toalety");
            // magazyn
            prop(38, 1, 39, REGAL_MAGAZYNOWY, "north");
            prop(45, 1, 36, REGAL_MAGAZYNOWY, "west");
            crate(40, 1, 39, "north", "magazyn-regal");
            crate(44, 1, 34, "west", "magazyn");
            crate(37, 1, 35, "east", "magazyn");
            prop(44, 1, 38, PALETA, "west");
            set(45, 1, 34, "sticky_piston[extended=false,facing=west]");
            set(37, 1, 37, "respawn_anchor[charges=0]");
            traces(23, 34, 45, 39, 1, 0, 3);
        }

        // ------------------------------------------------------------------ myjnia

        private void carWash() {
            for (int z = 25; z <= 39; z++) {
                for (int x : new int[]{2, 14}) {
                    for (int y = 1; y <= 4; y++) {
                        set(x, y, z, y == 3 ? "blue_terracotta" : "light_gray_concrete");
                    }
                }
                for (int x = 2; x <= 14; x++) {
                    set(x, 5, z, x == 2 || x == 14 ? "lime_terracotta" : "light_gray_concrete");
                    set(x, 0, z, (x == 8 && z % 3 == 0) ? "iron_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]"
                            : "smooth_stone");
                }
            }
            // szczotki i brama myjąca
            for (int z = 30; z <= 31; z++) {
                fill(5, 1, z, 5, 3, z, "blue_wool");
                fill(11, 1, z, 11, 3, z, "blue_wool");
            }
            fill(3, 4, 30, 13, 4, 31, "light_gray_concrete");
            vehicle(8, 1, 35, false, "wrak_polonez");
            f.sink(13, 1, 27, "east");
            set(13, 2, 28, "chain[axis=y,waterlogged=false]");
            set(3, 1, 38, "barrel[facing=up,open=false]");
            crate(3, 1, 26, "east", "plac");
            for (int y = 1; y <= 5; y++) {
                set(1, y, 33, ladder("west"));
            }
            crate(8, 6, 28, "north", "dach");
            sign(8, 4, 24, "north", "MYJNIA", "AUTOMATYCZNA", "ŻETONY", "W KASIE");
            set(8, 4, 25, "light_gray_concrete");
        }

        // ------------------------------------------------------------------ tylny plac

        private void backyard() {
            // naziemny zbiornik paliwa na podporach
            for (int x = 18; x <= 30; x++) {
                for (int y = 1; y <= 5; y++) {
                    for (int z = 43; z <= 47; z++) {
                        if (Math.hypot(y - 3.2, z - 45) <= 2.2) {
                            set(x, y, z, x == 18 || x == 30 ? "light_gray_concrete" : "white_concrete");
                        }
                    }
                }
            }
            for (int x : new int[]{20, 28}) {
                fill(x, 1, 43, x, 1, 47, "polished_andesite");
            }
            for (int y = 1; y <= 5; y++) {
                set(17, y, 45, ladder("west"));
            }
            crate(24, 6, 45, "north", "paliwo");
            sign(24, 3, 42, "north", "ZBIORNIK", "ON 20 m³", "ZAKAZ", "PALENIA");
            crate(31, 1, 43, "east", "paliwo");
            set(32, 1, 44, "barrel[facing=up,open=false]");
            // zbiornik gazu za siatką
            fill(36, 1, 45, 37, 3, 46, "white_concrete");
            set(36, 4, 45, "iron_bars");
            for (int x = 34; x <= 39; x++) {
                set(x, 1, 43, "iron_bars");
                set(x, 1, 48, "iron_bars");
            }
            for (int z = 44; z <= 47; z++) {
                set(34, 1, z, "iron_bars");
                set(39, 1, z, "iron_bars");
            }
            set(36, 1, 43, "iron_door[facing=north,half=lower,hinge=left,open=true,powered=false]");
            set(36, 2, 43, "iron_door[facing=north,half=upper,hinge=left,open=true,powered=false]");
            sign(37, 2, 42, "north", "LPG", "PROPAN-BUTAN", "", "");
            set(37, 2, 43, "iron_bars");
            set(37, 1, 43, "iron_bars");
            // budka telefoniczna
            for (int x = 46; x <= 48; x++) {
                for (int z = 42; z <= 44; z++) {
                    boolean corner = (x == 46 || x == 48) && (z == 42 || z == 44);
                    if (corner) {
                        fill(x, 1, z, x, 2, z, "orange_terracotta");
                    } else if (!(x == 47 && z == 43) && !(x == 46 && z == 43)) {
                        set(x, 1, z, "orange_terracotta");
                        set(x, 2, z, "glass_pane");
                    }
                    set(x, 3, z, slab("cut_red_sandstone", "bottom"));
                }
            }
            sign(47, 2, 43, "west", "TELEFON", "NA ŻETONY", "NIECZYNNY", "");
            set(48, 2, 43, "orange_terracotta");
            // blaszak mechanika
            hall(2, 42, 10, 48, new int[]{0}, 4, tin, "polished_andesite");
            door(10, 1, 45, "spruce_door", "east", "left", true);
            set(3, 1, 43, "crafting_table");
            set(3, 1, 44, "grindstone[face=floor,facing=east]");
            set(3, 1, 46, "anvil[facing=east]");
            prop(6, 1, 43, OPONY, "south");
            bed(8, 1, 47, "west");
            crate(4, 1, 47, "north", "magazyn");
            set(5, 1, 47, "furnace[facing=north,lit=false]");
            vehicle(43, 1, 46, true, "wrak_zuk");
            crate(13, 1, 48, "north", "plac");
            crate(49, 1, 47, "west", "plac");
            prop(32, 1, 47, PALETA, "west");
            graffiti(22, 40, 44, 40, 2, "OILEN", "NIE MA", "PALIWA");
        }

        private void yardDetails() {
            for (int[] p : new int[][]{{3, 6}, {32, 6}, {49, 16}, {16, 22}}) {
                if (air(p[0], 1, p[1])) {
                    lampPost(p[0], p[1]);
                }
            }
            vehicle(36, 1, 19, false, "wrak_fiat_126p");
            prop(48, 1, 20, OPONY, "west");
            set(33, 1, 22, "composter[level=0]");
            crate(17, 1, 30, "east", "plac");
            crate(20, 1, 38, "west", "plac");
            for (int x = 1; x < WIDTH - 1; x++) {
                for (int z = 23; z < DEPTH - 1; z++) {
                    String s = get(x, 0, z);
                    if (!s.contains("grass_block") && !s.contains("coarse_dirt")) {
                        continue;
                    }
                    if (air(x, 1, z) && air(x, 2, z) && !isCrate(x, 1, z) && chance(0.2)) {
                        set(x, 1, z, chance(0.75) ? "short_grass" : "fern");
                    }
                }
            }
        }

        private void stories() {
            sign(26, 3, 25, "south", "PALIWA", "NIE MA", "I NIE BĘDZIE", "KIEROWNIK");
            sign(44, 3, 33, "north", "KAWA", "Z AUTOMATU", "TYLKO", "NA ŻETONY");
            sign(23, 3, 34, "east", "ZMIANA", "NOCNA:", "ROMEK", "(ZNOWU)");
            sign(16, 3, 41, "north", "TOALETA", "TYLKO DLA", "KLIENTÓW", "");
            set(16, 3, 42, "polished_andesite");
            fill(16, 1, 42, 16, 2, 42, "iron_bars");
        }

        // ------------------------------------------------------------------ mieszkańcy AxonNPC2

        private void npcs() {
            marker(14, 1, 44, "east", "npc-mechanik");
            marker(26, 1, 37, "north", "npc-kierowca");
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
