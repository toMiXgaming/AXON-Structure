package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;
import pl.axon.structure.core.Traits;
import pl.axon.structure.api.Entrance;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static pl.axon.structure.generator.Furniture.BEBEN_KABLA;
import static pl.axon.structure.generator.Furniture.BUTLE;
import static pl.axon.structure.generator.Furniture.KARTONY;
import static pl.axon.structure.generator.Furniture.KRZESLO_BIUROWE;
import static pl.axon.structure.generator.Furniture.MASZYNA;
import static pl.axon.structure.generator.Furniture.OPONY;
import static pl.axon.structure.generator.Furniture.PALETA;
import static pl.axon.structure.generator.Furniture.REGAL_MAGAZYNOWY;
import static pl.axon.structure.generator.Furniture.SPIND;
import static pl.axon.structure.generator.Furniture.TOKARKA;
import static pl.axon.structure.generator.Furniture.WORKI;

/**
 * Kombinat Rolny „Przyszłość”: państwowy kombinat z budynkami rozrzuconymi wokół alejki z płyt, średnio
 * zniszczony. Długa obora ze strychem na siano, chlewnia z paszarnią, baza maszynowa z kanałem pod ciągnikiem,
 * warsztatem i pomostem, magazyn nawozów, wieża elewatora z komorami zbożowymi, suszarnia z kominem i silosy.
 * <p>
 * Struktura ma {@code grunt: 3} (kanał w bazie). Wysokości w kodzie liczone są od gruntu.
 * <pre>
 *  z 0-3     droga, z 5 płot z bramą x 42-49 (łuk KOMBINAT „PRZYSZŁOŚĆ”)
 *  x 43-48   alejka z płyt do z 63; waga x 36-41 / z 9-16, portiernia x 51-55 / z 6-11
 *  x 57-67   biuro brygadzisty z 6-13
 *  x 6-20    obora z 14-58 (strych pod dwuspadowym dachem)
 *  x 26-37   chlewnia z 22-41, paszarnia z 41-52 (piętro y 5)
 *  x 56-84   baza maszynowa z 16-46: kanał x 66-67 / z 26-37, warsztat z 17-21, pomost y 5 przy ścianie wschodniej
 *  x 56-70   magazyn nawozów z 52-64
 *  x 40-45   wieża elewatora z 64-70 (do y 26), komory zbożowe x 46-53 / z 63-71
 *  x 22-36   suszarnia z 56-63 z kominem; silosy na tyłach
 * </pre>
 */
public final class CollectiveFarmStructure implements StructureDefinition {

    private static final int WIDTH = 90;
    private static final int DEPTH = 80;
    private static final int G = 3;
    private static final int HEIGHT = G + 30;

    @Override
    public String id() {
        return "kombinat";
    }

    @Override
    public String displayName() {
        return "Kombinat Rolny „Przyszłość”";
    }

    @Override
    public String description() {
        return "Państwowy kombinat rolny: obora ze strychem, chlewnia z paszarnią, baza maszynowa z kanałem i warsztatem, "
                + "magazyn nawozów, wieża elewatora, suszarnia i silosy wokół alejki z płyt";
    }

    @Override
    public Blueprint build(Random random) {
        Traits d = Traits.defaults();
        return new Builder(random).build().traits(new Traits(List.of(new Entrance(45, 0, "north")), d.mapAllowed(),
                d.sizeClass(), d.zones(), d.climates(), d.safe(), d.tags()));
    }

    private static final class Builder {
        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;
        private final Palette rock;
        private final Palette brick;
        private final Palette tin;
        private final List<Runnable> residents = new ArrayList<>();
        private final Patches ground;
        private final Patches paving;
        private final Patches mud;
        private final Patches hay;

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            ground = new Patches(rnd, 9);
            paving = new Patches(rnd, 7);
            mud = new Patches(rnd, 6);
            hay = new Patches(rnd, 4);
            rock = new Palette(rnd).add("stone", 60).add("andesite", 3).add("tuff", 1);
            brick = new Palette(rnd).add("bricks", 60).add("cracked_stone_bricks", 1);
            tin = new Palette(rnd).add("light_gray_terracotta", 30).add("gray_terracotta", 1);
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            roads();
            fence();
            gatehouse();
            weighbridge();
            foremanOffice();
            cowshed();
            piggery();
            machineBase();
            fertilizerStore();
            elevator();
            dryer();
            silos();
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
        // ------------------------------------------------------------------ teren, drogi, płot

        private void terrain() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    fill(x, -G, z, x, -2, z, rock);
                    set(x, -1, z, "dirt");
                    String surface;
                    if (z <= 3) {
                        surface = paving.pick(x, z, 0.62, "black_concrete", 0.82, "gray_concrete", "cobblestone");
                    } else {
                        surface = ground.pick(x, z, 0.22, "coarse_dirt", 0.3, "dirt", "grass_block");
                        if (x < 26 && z > 10 && mud.at(x, z) > 0.72) {
                            surface = "mud";
                        }
                    }
                    set(x, 0, z, surface);
                }
            }
        }

        private String plate(int x, int z) {
            if (z % 4 == 0 && paving.at(x * 3, z) > 0.4) {
                return "gray_concrete";
            }
            return paving.pick(x, z, 0.12, "gravel", 0.72, "light_gray_concrete", 0.88, "andesite", "light_gray_concrete");
        }

        private void pave(int x1, int z1, int x2, int z2) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(x, 0, z, plate(x, z));
                }
            }
        }

        private void roads() {
            pave(43, 4, 48, 63);
            pave(21, 28, 42, 31);
            pave(38, 30, 42, 47);
            pave(49, 18, 55, 44);
            pave(49, 53, 55, 60);
            pave(49, 6, 50, 13);
        }

        private void fence() {
            for (int x = 1; x <= 88; x++) {
                if (x < 41 || x > 50) {
                    post(x, 5, x % 4 == 0);
                }
                post(x, 78, x % 4 == 0);
            }
            for (int z = 6; z <= 77; z++) {
                post(1, z, z % 4 == 0);
                post(88, z, z % 4 == 0);
            }
            for (int x : new int[]{41, 50}) {
                fill(x, 1, 5, x, 6, 5, "bricks");
            }
            fill(42, 6, 5, 49, 6, 5, "white_concrete");
            sign(45, 6, 4, "north", "KOMBINAT", "ROLNY", "", "");
            sign(46, 6, 4, "north", "„PRZYSZŁOŚĆ”", "", "Plan 1985:", "wykonany!");
        }

        private void post(int x, int z, boolean pillar) {
            if (pillar) {
                fill(x, 1, z, x, 2, z, "polished_andesite");
            } else if (chance(0.8)) {
                fill(x, 1, z, x, 2, z, "iron_bars");
            }
        }

        // ------------------------------------------------------------------ portiernia, waga, biuro

        private void gatehouse() {
            hall(51, 6, 55, 11, new int[]{0}, 4, brick, "polished_andesite");
            door(51, 1, 9, "spruce_door", "west", "left", true);
            f.desk(52, 1, 7, 53, 7, "spruce");
            prop(53, 1, 8, KRZESLO_BIUROWE, "north");
            crate(54, 1, 10, "west", "parter");
            sign(50, 3, 9, "west", "PORTIERNIA", "", "", "");
        }

        private void weighbridge() {
            for (int x = 36; x <= 41; x++) {
                for (int z = 9; z <= 16; z++) {
                    boolean edge = x == 36 || x == 41 || z == 9 || z == 16;
                    set(x, 0, z, edge ? "iron_block" : "polished_andesite");
                }
            }
            sign(40, 1, 8, "north", "WAGA", "30 t", "", "");
            set(40, 0, 8, "polished_andesite");
            set(39, 1, 8, "polished_andesite");
            set(39, 2, 8, "polished_andesite");
            set(40, 2, 8, "air");
        }

        private void foremanOffice() {
            hall(57, 6, 67, 13, new int[]{0}, 4, brick, "spruce_planks");
            door(57, 1, 10, "spruce_door", "west", "left", chance(0.6));
            f.desk(60, 1, 7, 62, 7, "spruce");
            prop(61, 1, 8, KRZESLO_BIUROWE, "north");
            f.bookshelf(66, 1, 7, 66, 9, 2, "west");
            prop(58, 1, 12, SPIND, "north");
            prop(59, 1, 12, REGAL_MAGAZYNOWY, "north");
            bed(64, 1, 12, "east");
            crate(66, 1, 11, "west", "parter");
            sign(56, 3, 10, "west", "BRYGADZISTA", "", "Norma: 120%", "");
            traces(58, 7, 66, 12, 1, 0, 5);
        }

        // ------------------------------------------------------------------ obora

        /** Dach dwuspadowy z eternitu nad prostokątem, kalenica wzdłuż z; szczyty z cegły. */
        private void gable(int x1, int z1, int x2, int z2, int base) {
            int half = (x2 - x1) / 2;
            for (int i = 0; i <= half; i++) {
                int y = base + i;
                for (int z = z1; z <= z2; z++) {
                    if (x1 + i == x2 - i) {
                        set(x1 + i, y, z, slab("andesite", "bottom"));
                    } else {
                        set(x1 + i, y, z, stairs("andesite", "east"));
                        set(x2 - i, y, z, stairs("andesite", "west"));
                    }
                }
                for (int x = x1 + i + 1; x < x2 - i; x++) {
                    set(x, y, z1, brick.next());
                    set(x, y, z2, brick.next());
                }
            }
        }

        private void cowshed() {
            hall(6, 14, 20, 58, new int[]{0}, 5, brick, "stone");
            for (int x = 7; x <= 19; x++) {
                for (int z = 15; z <= 57; z++) {
                    set(x, 5, z, "spruce_planks");
                }
            }
            gable(6, 14, 20, 58, 6);
            // bramy na końcach, drzwi do alejki
            fill(12, 1, 14, 14, 3, 14, "air");
            fill(12, 1, 58, 14, 3, 58, "air");
            door(20, 1, 29, "spruce_door", "east", "left", true);
            door(20, 1, 30, "spruce_door", "east", "right", chance(0.5));
            sign(21, 3, 31, "east", "OBORA", "nr 2", "", "");
            // żłoby i stanowiska
            for (int z = 15; z <= 57; z++) {
                boolean gap = z == 24 || z == 25 || z == 36 || z == 37 || z == 48 || z == 49 || z == 29 || z == 30;
                if (!gap) {
                    set(11, 1, z, slab("stone_brick", "bottom"));
                    set(15, 1, z, slab("stone_brick", "bottom"));
                }
                if (z % 3 == 0 && !gap) {
                    for (int x = 7; x <= 9; x++) {
                        set(x, 1, z, "oak_fence");
                    }
                    for (int x = 17; x <= 19; x++) {
                        set(x, 1, z, "oak_fence");
                    }
                }
            }
            for (int[] h : new int[][]{{8, 17}, {18, 22}, {8, 40}, {17, 52}, {9, 46}}) {
                set(h[0], 1, h[1], "hay_block[axis=y]");
            }
            f.animal(8, 1, 26, "cow");
            f.animal(18, 1, 34, "cow");
            crate(7, 1, 44, "east", "klepisko");
            crate(19, 1, 16, "west", "klepisko");
            // strych: drabina, siano płatami
            for (int y = 1; y <= 5; y++) {
                set(13, y, 15, ladder("south"));
            }
            for (int x = 9; x <= 17; x++) {
                for (int z = 16; z <= 57; z++) {
                    if (x == 13 || x == 12 && z < 20) {
                        continue;
                    }
                    double v = hay.at(x, z);
                    int h = v > 0.72 ? 2 : v > 0.5 ? 1 : 0;
                    for (int y = 6; y < 6 + h; y++) {
                        set(x, y, z, "hay_block[axis=" + (chance(0.5) ? "x" : "z") + "]");
                    }
                }
            }
            for (int[] c : new int[][]{{13, 40}, {12, 55}}) {
                fill(c[0], 7, c[1], c[0], 8, c[1], "air");
                fill(c[0] - 1, 6, c[1] - 1, c[0] + 1, 8, c[1] - 1, "air");
            }
            crate(13, 6, 40, "south", "strych");
            crate(12, 6, 55, "north", "strych");
            // zawalony fragment dachu
            for (int z = 44; z <= 50; z++) {
                for (int i = 0; i <= 4; i++) {
                    set(20 - i, 6 + i, z, "air");
                }
                for (int x = 15; x <= 19; x++) {
                    set(x, 5, z, "air");
                }
            }
            for (int i = 0; i < 14; i++) {
                int x = 15 + rnd.nextInt(5);
                int z = 44 + rnd.nextInt(7);
                if (air(x, 1, z)) {
                    set(x, 1, z, chance(0.5) ? "spruce_planks" : "andesite");
                }
            }
            traces(7, 15, 19, 57, 1, 1, 1);
        }

        // ------------------------------------------------------------------ chlewnia i paszarnia

        private void piggery() {
            hall(26, 22, 37, 41, new int[]{0}, 4, brick, "stone");
            hall(26, 41, 37, 52, new int[]{0, 5}, 9, brick, "smooth_stone");
            door(31, 1, 22, "spruce_door", "north", "left", true);
            door(37, 1, 31, "spruce_door", "east", "left", true);
            door(37, 1, 47, "spruce_door", "east", "left", chance(0.6));
            door(31, 1, 41, "spruce_door", "south", "left", true);
            sign(38, 3, 31, "east", "CHLEWNIA", "", "", "");
            sign(38, 3, 47, "east", "PASZARNIA", "", "", "");
            // kojce
            for (int z = 23; z <= 40; z++) {
                if (z % 4 != 2) {
                    set(29, 1, z, "stone_brick_wall");
                    set(34, 1, z, "stone_brick_wall");
                }
                if (z % 4 == 0) {
                    for (int x = 27; x <= 28; x++) {
                        set(x, 1, z, "stone_brick_wall");
                    }
                    for (int x = 35; x <= 36; x++) {
                        set(x, 1, z, "stone_brick_wall");
                    }
                }
            }
            crate(27, 1, 38, "east", "parter");
            f.skeleton(35, 1, 26, "west");
            sign(30, 2, 23, "south", "GDZIE SĄ", "ŚWINIE?", "", "");
            // paszarnia: parter
            prop(30, 1, 45, MASZYNA, "south");
            prop(31, 1, 45, MASZYNA, "south");
            for (int z = 43; z <= 51; z += 2) {
                prop(36, 1, z, WORKI, "west");
            }
            crate(33, 1, 51, "north", "magazyn");
            // schody na piętro
            flight(27, 1, 50, 5, "north", 2, 0, "spruce");
            for (int z = 46; z <= 50; z++) {
                set(29, 6, z, "iron_bars");
            }
            // piętro: worki, skrzynie strychu
            for (int x = 31; x <= 36; x += 2) {
                prop(x, 6, 51, WORKI, "north");
            }
            prop(35, 6, 42, KARTONY, "south");
            crate(36, 6, 46, "west", "strych");
            crate(31, 6, 42, "south", "strych");
            traces(27, 42, 36, 51, 1, 0, 2);
        }

        // ------------------------------------------------------------------ baza maszynowa

        private void machineBase() {
            hall(56, 16, 84, 46, new int[]{0}, 9, tin, "polished_andesite");
            for (int z0 : new int[]{20, 29, 38}) {
                fill(56, 1, z0, 56, 5, z0 + 3, "air");
            }
            sign(55, 7, 25, "west", "BAZA", "MASZYNOWA", "", "");
            // kanał pod ciągnikiem
            for (int x = 66; x <= 67; x++) {
                for (int z = 26; z <= 36; z++) {
                    set(x, -2, z, "smooth_stone");
                    fill(x, -1, z, x, 0, z, "air");
                }
                set(x, -1, 37, stairs("stone_brick", "south"));
                set(x, 0, 37, "air");
            }
            vehicle(66, 1, 31, false, "wrak_ursus");
            crate(66, -1, 27, "south", "zaplecze");
            set(67, -1, 33, hanging());
            vehicle(76, 1, 38, false, "wrak_ursus");
            // warsztat i stanowisko kabla (AxonNPC2 work.cable: ławka 69 / stół 71, z 21)
            set(69, 1, 21, "smithing_table");
            set(71, 1, 21, "crafting_table");
            prop(73, 1, 17, TOKARKA, "south");
            set(75, 1, 17, "anvil[facing=east]");
            prop(77, 1, 17, BEBEN_KABLA, "south");
            prop(64, 1, 17, BEBEN_KABLA, "south");
            crate(72, 1, 21, "south", "zaplecze");
            for (int x = 78; x <= 82; x += 2) {
                prop(x, 1, 17, REGAL_MAGAZYNOWY, "south");
            }
            // pomost przy ścianie wschodniej
            for (int x = 80; x <= 83; x++) {
                for (int z = 21; z <= 45; z++) {
                    set(x, 5, z, "smooth_stone");
                }
            }
            for (int z = 22; z <= 45; z++) {
                set(79, 6, z, "iron_bars");
            }
            for (int y = 1; y <= 5; y++) {
                set(83, y, 21, ladder("west"));
            }
            crate(82, 6, 30, "west", "suwnica");
            crate(81, 6, 43, "west", "suwnica");
            prop(82, 6, 36, PALETA, "west");
            prop(83, 6, 25, OPONY, "west");
            // kąty do spania
            bed(58, 1, 17, "east");
            bed(61, 1, 26, "south");
            bed(72, 1, 44, "east");
            bed(82, 1, 43, "south");
            prop(83, 1, 40, SPIND, "west");
            prop(58, 1, 45, OPONY, "north");
            crate(60, 1, 45, "north", "parter");
            traces(57, 17, 79, 45, 1, 1, 2);
            graffiti(84, 17, 84, 45, 2, "CIĄGNIK", "BEZ PALIWA", "NIE JEDZIE");
        }

        // ------------------------------------------------------------------ magazyn nawozów

        private void fertilizerStore() {
            hall(56, 52, 70, 64, new int[]{0}, 6, tin, "smooth_stone");
            fill(56, 1, 56, 56, 4, 59, "air");
            sign(55, 5, 57, "west", "MAGAZYN", "NAWOZÓW", "SZTUCZNYCH", "");
            for (int x = 59; x <= 68; x += 3) {
                for (int z = 54; z <= 62; z += 4) {
                    double v = rnd.nextDouble();
                    if (v < 0.4) {
                        prop(x, 1, z, PALETA, "west");
                        prop(x, 2, z, WORKI, "west");
                    } else if (v < 0.7) {
                        set(x, 1, z, "barrel[facing=up,open=false]");
                        set(x + 1, 1, z, "barrel[facing=up,open=false]");
                    } else {
                        prop(x, 1, z, WORKI, "west");
                    }
                }
            }
            crate(69, 1, 53, "west", "magazyn-nawozow");
            crate(69, 1, 63, "west", "magazyn-nawozow");
            vehicle(62, 1, 49, true, "wrak_star_266");
        }

        // ------------------------------------------------------------------ elewator

        private void elevator() {
            // komory zbożowe x 46-53 / z 63-71, dach na y 15
            for (int x = 46; x <= 53; x++) {
                for (int z = 63; z <= 71; z++) {
                    boolean edge = x == 46 || x == 53 || z == 63 || z == 71;
                    if (edge) {
                        fill(x, 1, z, x, 14, z, "light_gray_concrete");
                        set(x, 16, z, "iron_bars");
                    } else {
                        fill(x, 1, z, x, 14, z, "air");
                        if (x == 49 || x == 50) {
                            fill(x, 1, z, x, 14, z, "light_gray_concrete");
                        }
                    }
                    set(x, 15, z, "smooth_stone");
                }
            }
            for (int x = 47; x <= 52; x++) {
                set(x, 16, 63, "iron_bars");
                set(x, 16, 71, "iron_bars");
            }
            // zsypy z wieży na komory
            for (int y = 16; y <= 22; y++) {
                set(47, y, 65, "iron_bars");
                set(52, y, 69, "iron_bars");
            }
            set(47, 16, 65, "hopper[enabled=true,facing=down]");
            set(52, 16, 69, "hopper[enabled=true,facing=down]");
            fill(47, 22, 65, 52, 22, 65, "iron_bars");
            fill(52, 22, 65, 52, 22, 69, "iron_bars");
            crate(51, 16, 67, "west", "elewator");
            // wieża x 40-45 / z 64-70
            for (int x = 40; x <= 45; x++) {
                for (int z = 64; z <= 70; z++) {
                    boolean edge = x == 40 || x == 45 || z == 64 || z == 70;
                    set(x, 0, z, edge ? "stone_bricks" : "smooth_stone");
                    if (edge) {
                        fill(x, 1, z, x, 26, z, "white_concrete");
                    } else {
                        fill(x, 1, z, x, 25, z, "air");
                        for (int y : new int[]{8, 15, 22}) {
                            set(x, y, z, "smooth_stone");
                        }
                        set(x, 26, z, "smooth_stone");
                    }
                    if (edge) {
                        set(x, 27, z, slab("smooth_stone", "bottom"));
                    }
                }
            }
            door(42, 1, 64, "iron_door", "north", "left", true);
            for (int y = 1; y <= 22; y++) {
                set(41, y, 69, ladder("north"));
            }
            // okna i wyjście na dach komór
            for (int y : new int[]{10, 17, 24}) {
                set(40, y, 67, pane());
                set(42, y, 64, pane());
                set(43, y, 70, pane());
            }
            for (int z = 65; z <= 69; z += 2) {
                set(40, 23, z, "air");
                set(40, 24, z, "air");
            }
            set(45, 16, 67, "air");
            set(46, 16, 67, "air");
            set(45, 17, 67, "air");
            sign(43, 4, 63, "north", "ELEWATOR", "ZBOŻOWY", "", "");
            crate(43, 9, 66, "west", "elewator");
            crate(44, 23, 68, "west", "wieza");
            prop(43, 16, 66, KARTONY, "south");
        }

        // ------------------------------------------------------------------ suszarnia i silosy

        private void dryer() {
            hall(22, 56, 36, 63, new int[]{0}, 6, brick, "smooth_stone");
            fill(22, 1, 59, 22, 3, 60, "air");
            door(29, 1, 56, "spruce_door", "north", "left", true);
            for (int x = 25; x <= 31; x += 3) {
                prop(x, 1, 61, MASZYNA, "north");
            }
            set(34, 1, 58, "blast_furnace[facing=west,lit=false]");
            set(34, 1, 59, "blast_furnace[facing=west,lit=false]");
            crate(35, 1, 62, "west", "parter");
            fill(37, 1, 60, 38, 16, 61, "bricks");
            sign(28, 3, 55, "north", "SUSZARNIA", "", "", "");
        }

        private void silos() {
            int[][] cs = {{10, 68}, {19, 71}, {29, 69}};
            for (int[] c : cs) {
                for (int x = c[0] - 4; x <= c[0] + 4; x++) {
                    for (int z = c[1] - 4; z <= c[1] + 4; z++) {
                        double d = Math.hypot(x - c[0], z - c[1]);
                        if (d <= 3.4) {
                            set(x, 0, z, "smooth_stone");
                            if (d > 2.3) {
                                fill(x, 1, z, x, 14, z, "light_gray_concrete");
                            }
                            set(x, 15, z, d > 2.3 ? slab("smooth_stone", "bottom") : "light_gray_concrete");
                        }
                    }
                }
            }
            for (int y = 1; y <= 15; y++) {
                set(19, y, 67, ladder("north"));
            }
            set(19, 15, 67, ladder("north"));
            crate(19, 16, 71, "north", "wieza");
            // rury między silosami i do suszarni
            for (int x = 13; x <= 16; x++) {
                set(x, 12, 69, "weathered_cut_copper");
            }
            for (int x = 23; x <= 26; x++) {
                set(x, 12, 70, "weathered_cut_copper");
            }
            for (int y = 7; y <= 12; y++) {
                set(29, y, 65, "weathered_cut_copper");
            }
            set(29, 7, 64, "weathered_cut_copper");
        }

        // ------------------------------------------------------------------ plac

        private void yardDetails() {
            vehicle(30, 1, 10, true, "wrak_autosan");
            vehicle(53, 1, 15, false, "wrak_wsk");
            for (int[] p : new int[][]{{42, 12}, {42, 26}, {42, 50}, {49, 34}, {49, 62}, {24, 20}, {55, 50}}) {
                if (air(p[0], 1, p[1])) {
                    lampPost(p[0], p[1]);
                }
            }
            crate(54, 1, 44, "west", "paliwo");
            crate(54, 1, 45, "west", "paliwo");
            prop(54, 1, 46, BUTLE, "west");
            crate(23, 1, 33, "east", "plac");
            crate(40, 1, 60, "east", "plac");
            crate(74, 1, 70, "north", "plac");
            crate(3, 1, 74, "east", "plac");
            set(24, 1, 46, "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]");
            f.bench(23, 1, 44, 3, true, "north", "spruce");
            for (int x = 70; x <= 86; x += 4) {
                for (int z = 68; z <= 75; z += 3) {
                    if (chance(0.5)) {
                        set(x, 1, z, "hay_block[axis=x]");
                        if (chance(0.4)) {
                            set(x, 2, z, "hay_block[axis=z]");
                        }
                    }
                }
            }
            graffiti(22, 6, 40, 20, 2, "PGR", "NIE WRÓCI");
            for (int x = 2; x < 88; x++) {
                for (int z = 6; z < 78; z++) {
                    if (!get(x, 0, z).contains("grass_block") && !get(x, 0, z).contains("coarse_dirt")) {
                        continue;
                    }
                    if (air(x, 1, z) && air(x, 2, z) && !isCrate(x, 1, z) && chance(0.2)) {
                        set(x, 1, z, chance(0.75) ? "short_grass" : "fern");
                    }
                }
            }
        }

        // ------------------------------------------------------------------ mieszkańcy AxonNPC2

        private void npcs() {
            marker(69, 1, 25, "south", "npc-powsinoga");
            marker(62, 1, 10, "north", "npc-brygadzista");
            marker(70, 1, 41, "west", "npc-traktorzysta");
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
