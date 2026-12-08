package pl.axon.structure.generator;

import pl.axon.structure.api.Entrance;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;
import pl.axon.structure.core.Traits;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static pl.axon.structure.generator.Furniture.KANAPA;
import static pl.axon.structure.generator.Furniture.KARTONY;
import static pl.axon.structure.generator.Furniture.KOMODA;
import static pl.axon.structure.generator.Furniture.LAWKA;
import static pl.axon.structure.generator.Furniture.MASZYNA;
import static pl.axon.structure.generator.Furniture.OPONY;
import static pl.axon.structure.generator.Furniture.SKRZYNKA_WARZYW;
import static pl.axon.structure.generator.Furniture.SZAFA;
import static pl.axon.structure.generator.Furniture.WORKI;

/**
 * Gospodarstwo PGR „Agro-Pol”: zabudowa w podkowę wokół podwórka ze studnią. Od zachodu stodoła z klepiskiem,
 * warsztatem i strychem na siano, od wschodu piętrowy dom gospodarza z piwnicą i balkonem, za nim kurnik
 * z wybiegiem i chlewik z kojcami, od południa szopa na węgiel i drewno oraz dwa silosy, w środku grządki
 * z rowem. Na podwórzu Żuk, w stodole Ursus (modele z paczki), na punktach zwierząt kury, świnie, kot i pies.
 * <p>
 * Struktura ma {@code grunt: 3} (piwnica). Wysokości w kodzie liczone są od gruntu.
 * <pre>
 *  z 0-3     droga, z 5 płot z bramą x 25-31
 *  stodoła   x 4-15, z 8-44, strych y 6 nad z 9-26, wrota w ścianie x 15 przy z 24-27
 *  dom       x 40-51, z 8-21, piętro y 5, piwnica y -3, balkon od podwórka
 *  kurnik    x 42-51, z 27-35 z wybiegiem x 36-41;  chlewik x 42-51, z 38-48
 *  grządki   x 19-36, z 32-44;  szopa x 18-30, z 48-56;  silosy wokół (36, 53) i (43, 53)
 * </pre>
 */
public final class FarmStructure implements StructureDefinition {

    private static final int WIDTH = 56;
    private static final int DEPTH = 62;
    private static final int G = 3;
    private static final int HEIGHT = G + 19;

    @Override
    public String id() {
        return "gospodarstwo";
    }

    @Override
    public String displayName() {
        return "Opuszczone gospodarstwo Agro-Pol";
    }

    @Override
    public String description() {
        return "dawny PGR w podkowę wokół podwórka: stodoła ze strychem, dom gospodarza z piwnicą i balkonem, "
                + "kurnik, chlewik, grządki, szopa i silosy";
    }

    @Override
    public Blueprint build(Random random) {
        Traits d = Traits.defaults();
        Traits traits = new Traits(List.of(new Entrance(28, 0, "north")), d.mapAllowed(), d.sizeClass(),
                Set.of("rownina"), d.climates(), false, Map.of());
        return new Builder(random).build().traits(traits);
    }

    private static final class Builder {
        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;
        private final Palette rock;
        private final Palette brick;
        private final Palette plaster;
        private final Palette boards;
        private final List<Runnable> residents = new ArrayList<>();
        private final Patches ground;
        private final Patches paving;
        private final Patches stones;

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            ground = new Patches(rnd, 7);
            paving = new Patches(rnd, 5);
            stones = new Patches(rnd, 4);
            rock = new Palette(rnd).add("stone", 60).add("andesite", 3).add("dirt", 4);
            brick = new Palette(rnd).add("bricks", 60).add("cracked_stone_bricks", 1).add("mud_bricks", 3);
            plaster = new Palette(rnd).add("light_gray_concrete", 25).add("white_terracotta", 10).add("cracked_stone_bricks", 1);
            boards = new Palette(rnd).add("spruce_planks", 30).add("dark_oak_planks", 6).add("stripped_spruce_log[axis=y]", 2);
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            fence();
            barn();
            house();
            henhouse();
            pigsty();
            garden();
            shed();
            silos();
            yard();
            stories();
            npcs();
            residents.forEach(Runnable::run);
            connectFences();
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
                    fill(x, -G, z, x, -2, z, rock);
                    set(x, -1, z, "dirt");
                    String surface;
                    if (z <= 3) {
                        surface = paving.pick(x, z, 0.5, "gravel", 0.75, "coarse_dirt", "dirt_path");
                    } else if (x >= 16 && x <= 40 && z >= 6 && z <= 30) {
                        // podwórze: ubita ziemia, szuter i błoto
                        surface = ground.pick(x, z, 0.25, "gravel", 0.5, "coarse_dirt", 0.62, "packed_mud", 0.72, "dirt",
                                "grass_block");
                    } else {
                        surface = ground.pick(x, z, 0.12, "coarse_dirt", 0.2, "dirt", "grass_block");
                    }
                    set(x, 0, z, surface);
                }
            }
            for (int z = 4; z <= 10; z++) {
                for (int x = 26; x <= 30; x++) {
                    set(x, 0, z, paving.pick(x * 3, z * 3, 0.5, "dirt_path", 0.8, "gravel", "coarse_dirt"));
                }
            }
        }

        private void fence() {
            for (int x = 1; x <= 54; x++) {
                if (x < 25 || x > 31) {
                    rail(x, 5);
                }
                rail(x, 60);
            }
            for (int z = 6; z <= 59; z++) {
                rail(1, z);
                rail(54, z);
            }
            // brama z belką i tablicą
            for (int x : new int[]{25, 31}) {
                fill(x, 1, 5, x, 4, 5, "bricks");
            }
            fill(25, 5, 5, 31, 5, 5, "dark_oak_planks");
            sign(28, 5, 4, "north", "PGR", "„AGRO-POL”", "ZAKŁAD ROLNY", "NR 3");
            set(26, 1, 6, "spruce_fence_gate[facing=north,in_wall=false,open=true,powered=false]");
            set(30, 1, 6, "spruce_fence_gate[facing=north,in_wall=false,open=true,powered=false]");
        }

        private void rail(int x, int z) {
            if (chance(0.9)) {
                set(x, 1, z, "spruce_fence");
            }
        }

        // ------------------------------------------------------------------ stodoła

        private void barn() {
            int x1 = 4;
            int x2 = 15;
            int z1 = 8;
            int z2 = 44;
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    set(x, 0, z, edge ? "cobblestone" : stones.pick(x, z, 0.4, "coarse_dirt", 0.7, "packed_mud", "dirt"));
                    if (edge) {
                        boolean post = (x == x1 || x == x2) && (z - z1) % 6 == 0 || (z == z1 || z == z2) && (x == x1 || x == x2);
                        for (int y = 1; y <= 7; y++) {
                            set(x, y, z, post ? "dark_oak_log[axis=y]" : chance(0.94) ? boards.next() : "air");
                        }
                    } else {
                        fill(x, 1, z, x, 12, z, "air");
                    }
                }
            }
            // dach dwuspadowy z kalenicą wzdłuż z
            for (int x = x1 - 1; x <= x2 + 1; x++) {
                int k = Math.min(x - (x1 - 1), (x2 + 1) - x);
                int y = 7 + k;
                for (int z = z1 - 1; z <= z2 + 1; z++) {
                    boolean hole = z >= 30 && z <= 34 && x >= 6 && x <= 8;
                    if (hole) {
                        continue;
                    }
                    if (x == 9 || x == 10) {
                        set(x, y, z, slab("dark_oak", "bottom"));
                    } else {
                        set(x, y, z, stairs("dark_oak", x < 9 ? "east" : "west"));
                    }
                }
                // szczyty
                if (x >= x1 && x <= x2) {
                    for (int z : new int[]{z1, z2}) {
                        fill(x, 8, z, x, y - 1, z, "spruce_planks");
                    }
                }
            }
            // wrota od podwórka i drzwi od południa
            fill(x2, 1, 24, x2, 5, 27, "air");
            fill(9, 1, z2, 10, 3, z2, "air");
            door(x2, 1, 36, "spruce_door", "east", "left", true);
            // strych na siano
            for (int x = x1 + 1; x <= x2 - 1; x++) {
                for (int z = z1 + 1; z <= 26; z++) {
                    set(x, 6, z, chance(0.93) ? "spruce_planks" : "air");
                }
            }
            fill(5, 1, 26, 5, 5, 26, "dark_oak_log[axis=y]");
            set(5, 6, 26, "spruce_planks");
            set(5, 6, 27, "air");
            for (int y = 1; y <= 6; y++) {
                set(5, y, 27, ladder("south"));
            }
            for (int[] h : new int[][]{{7, 10, 3}, {8, 10, 2}, {12, 12, 3}, {13, 13, 2}, {11, 17, 1}, {7, 21, 2}, {13, 22, 3},
                    {12, 22, 2}, {12, 21, 1}, {9, 25, 1}}) {
                fill(h[0], 7, h[1], h[0], 6 + h[2], h[1], "hay_block[axis=y]");
            }
            crate(14, 7, 9, "west", "strych");
            crate(10, 7, 14, "south", "strych");
            crate(12, 9, 22, "north", "strych");
            // klepisko: Ursus, siano, maszyny
            vehicle(10, 1, 16, false, "wrak_ursus");
            for (int x = 12; x <= 14; x++) {
                for (int z = 29; z <= 35; z++) {
                    int h = (int) Math.round(stones.at(x * 7, z * 7) * 3);
                    if (h > 0) {
                        fill(x, 1, z, x, h, z, "hay_block[axis=" + (z % 2 == 0 ? "x" : "z") + "]");
                    }
                }
            }
            prop(5, 1, 31, MASZYNA, "east");
            prop(5, 1, 34, OPONY, "east");
            prop(14, 1, 10, WORKI, "west");
            prop(14, 1, 26, WORKI, "west");
            crate(5, 1, 20, "east", "klepisko");
            crate(14, 1, 38, "west", "klepisko");
            // warsztat parobka
            set(5, 1, 39, "crafting_table");
            set(5, 1, 40, "anvil[facing=north]");
            set(5, 1, 41, "grindstone[face=floor,facing=east]");
            set(5, 1, 43, "smithing_table");
            crate(8, 1, 43, "north", "klepisko");
            bed(13, 1, 43, "east");
            set(12, 1, 43, "barrel[facing=up,open=false]");
            f.hangingLamp(9, 6, 36);
            f.hangingLamp(9, 5, 16);
            traces(5, 9, 14, 43, 1, 1, 2);
        }

        // ------------------------------------------------------------------ dom gospodarza

        private void house() {
            int x1 = 40;
            int x2 = 51;
            int z1 = 8;
            int z2 = 21;
            hall(x1, z1, x2, z2, new int[]{0, 5}, 9, plaster, "spruce_planks");
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    if (x == x1 || x == x2 || z == z1 || z == z2) {
                        set(x, 10, z, "air");
                        set(x, 4, z, "bricks");
                    }
                }
            }
            // dach dwuspadowy z dachówki, kalenica wzdłuż z
            for (int x = x1 - 1; x <= x2 + 1; x++) {
                int k = Math.min(x - (x1 - 1), (x2 + 1) - x);
                int y = 9 + k;
                for (int z = z1 - 1; z <= z2 + 1; z++) {
                    if (x == 45 || x == 46) {
                        set(x, y, z, slab("brick", "bottom"));
                    } else {
                        set(x, y, z, stairs("brick", x < 45 ? "east" : "west"));
                    }
                }
                if (x > x1 && x < x2) {
                    for (int z : new int[]{z1, z2}) {
                        fill(x, 10, z, x, y - 1, z, plaster);
                    }
                }
            }
            fill(48, 10, 14, 48, 15, 14, "bricks");
            // parter: kuchnia i pokój od północy, sień ze schodami od południa
            fill(x1 + 1, 1, 15, x2 - 1, 4, 15, "white_terracotta");
            fill(47, 1, z1 + 1, 47, 4, 14, "white_terracotta");
            door(44, 1, 15, "spruce_door", "north", "left", true);
            door(49, 1, 15, "spruce_door", "north", "left", chance(0.6));
            door(x1, 1, 17, "spruce_door", "west", "left", true);
            door(x1, 1, 18, "spruce_door", "west", "right", chance(0.4));
            // kuchnia z piecem kaflowym
            fill(41, 1, 9, 42, 2, 9, "bricks");
            set(41, 1, 10, "furnace[facing=south,lit=false]");
            set(42, 3, 9, "brick_wall");
            f.stove(46, 1, 9, "south");
            set(46, 1, 11, "water_cauldron[level=3]");
            f.dining(43, 1, 12, true, "spruce");
            crate(41, 1, 14, "east", "lodowki");
            crate(45, 1, 9, "south", "parter");
            prop(46, 1, 13, SKRZYNKA_WARZYW, "west");
            f.hangingLamp(44, 4, 11);
            // pokój gospodarza
            bed(50, 1, 9, "south");
            prop(48, 1, 9, SZAFA, "south");
            prop(50, 1, 13, KANAPA, "west");
            crate(48, 1, 13, "east", "parter");
            f.radiator(48, 1, 11, "east");
            // sień i schody na piętro
            flight(42, 1, 19, 5, "east", 2, 0, "spruce");
            prop(48, 1, 19, KOMODA, "north");
            // piwnica pod domem
            for (int x = x1 + 1; x <= x2 - 1; x++) {
                for (int z = z1 + 1; z <= z2 - 1; z++) {
                    fill(x, -2, z, x, -1, z, "air");
                    set(x, -3, z, stones.pick(x, z, 0.5, "cobblestone", "packed_mud"));
                }
            }
            for (int y = -2; y <= 0; y++) {
                set(50, y, 19, ladder("west"));
            }
            for (int z = 9; z <= 13; z++) {
                set(41, -2, z, "barrel[facing=up,open=false]");
            }
            crate(45, -2, 9, "south", "piwnica");
            crate(50, -2, 11, "west", "piwnica");
            crate(43, -2, 20, "north", "piwnica");
            prop(47, -2, 9, KARTONY, "south");
            f.hangingLamp(46, -1, 15);
            // piętro: dwie sypialnie i balkon od podwórka
            fill(x1 + 1, 6, 15, x2 - 1, 8, 15, "white_terracotta");
            fill(48, 6, 15, 49, 7, 15, "air");
            door(43, 6, 15, "spruce_door", "south", "left", true);
            bed(41, 6, 9, "south");
            bed(43, 6, 9, "south");
            prop(46, 6, 9, SZAFA, "south");
            crate(50, 6, 9, "west", "pietro");
            prop(50, 6, 12, KOMODA, "west");
            bed(50, 6, 20, "north");
            crate(48, 6, 20, "north", "pietro");
            for (int z = 12; z <= 16; z++) {
                set(38, 5, z, "spruce_planks");
                set(39, 5, z, "spruce_planks");
                set(37, 6, z, "spruce_fence");
            }
            set(38, 6, 11, "spruce_fence");
            set(39, 6, 11, "spruce_fence");
            set(38, 6, 17, "spruce_fence");
            set(39, 6, 17, "spruce_fence");
            fill(38, 1, 12, 38, 4, 12, "dark_oak_log[axis=y]");
            fill(38, 1, 16, 38, 4, 16, "dark_oak_log[axis=y]");
            door(x1, 6, 13, "spruce_door", "west", "left", true);
            f.chair(39, 6, 14, "east", "spruce");
            traces(41, 9, 50, 20, 1, 1, 2);
            traces(41, 9, 50, 20, 6, 0, 2);
        }

        // ------------------------------------------------------------------ kurnik i chlewik

        private void henhouse() {
            for (int x = 42; x <= 51; x++) {
                for (int z = 27; z <= 35; z++) {
                    boolean edge = x == 42 || x == 51 || z == 27 || z == 35;
                    set(x, 0, z, "spruce_planks");
                    if (edge) {
                        fill(x, 1, z, x, 3, z, boards);
                    } else {
                        fill(x, 1, z, x, 3, z, "air");
                    }
                    set(x, 4, z, slab("spruce", "bottom"));
                }
            }
            door(42, 1, 31, "spruce_door", "west", "left", true);
            for (int z = 28; z <= 34; z += 2) {
                set(50, 1, z, "composter[level=" + (2 + rnd.nextInt(5)) + "]");
            }
            fill(44, 1, 34, 47, 1, 34, "hay_block[axis=x]");
            crate(43, 1, 28, "east", "zaplecze");
            f.animal(46, 1, 30, "chicken");
            // wybieg
            for (int x = 36; x <= 41; x++) {
                set(x, 1, 27, "spruce_fence");
                set(x, 1, 35, "spruce_fence");
            }
            for (int z = 28; z <= 34; z++) {
                set(36, 1, z, z == 31 ? "spruce_fence_gate[facing=west,in_wall=false,open=true,powered=false]" : "spruce_fence");
            }
            for (int x = 37; x <= 41; x++) {
                for (int z = 28; z <= 34; z++) {
                    set(x, 0, z, ground.pick(x * 4, z * 4, 0.5, "coarse_dirt", "dirt"));
                }
            }
            f.animal(38, 1, 29, "chicken");
            f.animal(40, 1, 33, "chicken");
            sign(42, 3, 30, "west", "KURY", "NIE WYPUSZCZAĆ", "(LISY)", "");
        }

        private void pigsty() {
            for (int x = 42; x <= 51; x++) {
                for (int z = 38; z <= 48; z++) {
                    boolean edge = x == 42 || x == 51 || z == 38 || z == 48;
                    set(x, 0, z, edge ? "cobblestone" : "mud");
                    if (edge) {
                        fill(x, 1, z, x, 3, z, brick);
                    } else {
                        fill(x, 1, z, x, 3, z, "air");
                    }
                    set(x, 4, z, chance(0.9) ? slab("mud_brick", "bottom") : "air");
                }
            }
            door(42, 1, 43, "spruce_door", "west", "left", true);
            // korytarz z 42-44 i trzy kojce od wschodu
            for (int z = 39; z <= 47; z++) {
                set(43, 0, z, "cobblestone");
                set(44, 0, z, "cobblestone");
            }
            for (int z : new int[]{41, 44}) {
                fill(45, 1, z, 50, 1, z, "spruce_fence");
            }
            for (int z = 39; z <= 47; z++) {
                if (z == 41 || z == 44) {
                    continue;
                }
                boolean gate = z == 40 || z == 43 || z == 46;
                set(45, 1, z, gate ? "spruce_fence_gate[facing=west,in_wall=false,open=true,powered=false]" : "spruce_fence");
            }
            for (int z : new int[]{39, 42, 47}) {
                set(50, 1, z, "cauldron");
            }
            f.animal(48, 1, 40, "pig");
            f.animal(48, 1, 43, "pig");
            f.animal(47, 1, 46, "pig");
            crate(43, 1, 47, "north", "klepisko");
            prop(43, 1, 39, WORKI, "east");
        }

        // ------------------------------------------------------------------ grządki

        private void garden() {
            for (int x = 19; x <= 36; x++) {
                for (int z = 32; z <= 44; z++) {
                    if (z == 38) {
                        set(x, 0, z, "water");
                        continue;
                    }
                    if (x == 19 || x == 36 || z == 32 || z == 44) {
                        set(x, 0, z, "dirt_path");
                        continue;
                    }
                    set(x, 0, z, "farmland[moisture=7]");
                    if (chance(0.82)) {
                        String crop = x < 25 ? "wheat" : x < 31 ? "carrots" : "potatoes";
                        set(x, 1, z, crop + "[age=" + rnd.nextInt(8) + "]");
                    }
                }
            }
            // kładki nad rowem
            set(22, 0, 38, "spruce_planks");
            set(33, 0, 38, "spruce_planks");
            // strach na wróble
            fill(28, 1, 35, 28, 2, 35, "spruce_fence");
            set(28, 3, 35, "carved_pumpkin[facing=north]");
            set(27, 2, 35, "spruce_fence");
            set(29, 2, 35, "spruce_fence");
            set(20, 1, 45, "composter[level=6]");
            crate(36, 1, 45, "north", "plac");
        }

        // ------------------------------------------------------------------ szopa i silosy

        private void shed() {
            for (int x = 18; x <= 30; x++) {
                for (int z = 48; z <= 56; z++) {
                    set(x, 0, z, "packed_mud");
                    boolean back = z == 56;
                    boolean side = x == 18 || x == 30;
                    int roof = 4 + (z - 48) / 4;
                    if (back || side) {
                        fill(x, 1, z, x, roof - 1, z, boards);
                    }
                    set(x, roof, z, slab("spruce", "bottom"));
                }
            }
            // węgiel i drewno
            for (int x = 19; x <= 23; x++) {
                for (int z = 53; z <= 55; z++) {
                    int h = 1 + (int) Math.round(stones.at(x * 5, z * 5) * 2);
                    fill(x, 1, z, x, h, z, chance(0.7) ? "coal_block" : "black_concrete_powder");
                }
            }
            for (int x = 25; x <= 29; x++) {
                fill(x, 1, 55, x, 3, 55, "oak_log[axis=z]");
            }
            set(26, 1, 51, "stripped_oak_log[axis=y]");
            crate(28, 1, 50, "north", "magazyn");
            crate(20, 1, 50, "north", "magazyn");
        }

        private void silo(int cx, int cz, boolean ladder) {
            for (int x = cx - 3; x <= cx + 3; x++) {
                for (int z = cz - 3; z <= cz + 3; z++) {
                    double r = Math.hypot(x - cx, z - cz);
                    if (r > 2.9) {
                        continue;
                    }
                    set(x, 0, z, "smooth_stone");
                    for (int y = 1; y <= 14; y++) {
                        boolean wall = r > 1.9;
                        if (wall || y == 14) {
                            set(x, y, z, y % 4 == 0 ? "gray_concrete" : "light_gray_concrete");
                        } else {
                            set(x, y, z, y <= 4 ? "hay_block[axis=y]" : "air");
                        }
                    }
                }
            }
            if (ladder) {
                for (int y = 1; y <= 14; y++) {
                    set(cx, y, cz - 3, ladder("north"));
                }
                crate(cx, 15, cz, "north", "dach");
            }
        }

        private void silos() {
            silo(36, 53, true);
            silo(43, 53, false);
            for (int x = 39; x <= 40; x++) {
                set(x, 12, 53, "iron_bars");
            }
            fill(32, 1, 49, 32, 1, 50, "barrel[facing=up,open=false]");
            crate(47, 1, 51, "west", "plac");
        }

        // ------------------------------------------------------------------ podwórze

        private void yard() {
            // studnia z daszkiem
            for (int x = 27; x <= 29; x++) {
                for (int z = 21; z <= 23; z++) {
                    set(x, 1, z, x == 28 && z == 22 ? "water_cauldron[level=3]" : "cobblestone_wall");
                }
            }
            for (int[] c : new int[][]{{27, 21}, {29, 23}}) {
                fill(c[0], 2, c[1], c[0], 3, c[1], "spruce_fence");
            }
            for (int x = 27; x <= 29; x++) {
                for (int z = 21; z <= 23; z++) {
                    set(x, 4, z, slab("spruce", "bottom"));
                }
            }
            set(28, 3, 22, "chain[axis=y,waterlogged=false]");
            // Żuk na podwórzu, psia buda, ławka pod domem
            vehicle(34, 1, 12, false, "wrak_zuk");
            fill(37, 1, 24, 38, 1, 25, "spruce_planks");
            set(37, 2, 24, slab("spruce", "bottom"));
            set(38, 2, 25, slab("spruce", "bottom"));
            set(37, 2, 25, slab("spruce", "bottom"));
            set(38, 2, 24, slab("spruce", "bottom"));
            f.animal(36, 1, 26, "wolf");
            f.animal(45, 1, 11, "cat");
            f.bench(39, 1, 9, 3, false, "east", "spruce");
            crate(17, 1, 9, "east", "plac");
            crate(39, 1, 28, "north", "plac");
            set(17, 1, 28, "barrel[facing=up,open=false]");
            set(18, 1, 28, "barrel[facing=up,open=false]");
            set(40, 3, 18, "lantern[hanging=false,waterlogged=false]");
            set(39, 3, 18, "air");
            for (int x = 2; x < WIDTH - 1; x++) {
                for (int z = 6; z < DEPTH - 1; z++) {
                    String s = get(x, 0, z);
                    if (!s.contains("grass_block")) {
                        continue;
                    }
                    if (air(x, 1, z) && air(x, 2, z) && !isCrate(x, 1, z) && chance(0.22)) {
                        set(x, 1, z, chance(0.7) ? "short_grass" : chance(0.8) ? "fern" : "dandelion");
                    }
                }
            }
        }

        private void stories() {
            sign(41, 3, 12, "east", "PLAN NA", "TEN ROK:", "300 Q PSZENICY", "(JAKOŚ BĘDZIE)");
            sign(14, 3, 30, "west", "SIANO", "NA ZIMĘ", "NIE RUSZAĆ", "");
            sign(31, 2, 4, "north", "SKUP", "MLEKA", "NIECZYNNY", "");
            set(31, 2, 5, "bricks");
            sign(6, 3, 38, "east", "NARZĘDZIA", "ODKŁADAĆ", "NA MIEJSCE", "ZENEK!!!");
        }

        // ------------------------------------------------------------------ mieszkańcy AxonNPC2

        private void npcs() {
            marker(44, 1, 10, "south", "npc-gospodarz");
            marker(7, 1, 40, "west", "npc-parobek");
        }

        // ------------------------------------------------------------------ łączenie krat, szyb i płotów

        private static boolean fenceLike(String other) {
            String o = bare(other);
            return o.endsWith("_fence") || o.endsWith("_fence_gate") || solid(other);
        }

        private void connectFences() {
            int[][] d = {{0, -1}, {0, 1}, {1, 0}, {-1, 0}};
            for (Map.Entry<Blueprint.Pos, String> e : new ArrayList<>(bp.blocks().entrySet())) {
                String s = e.getValue();
                if (s.contains("[") || !bare(s).endsWith("_fence")) {
                    continue;
                }
                Blueprint.Pos p = e.getKey();
                boolean[] c = new boolean[4];
                for (int i = 0; i < 4; i++) {
                    c[i] = fenceLike(bp.get(p.x() + d[i][0], p.y(), p.z() + d[i][1]));
                }
                bp.set(p.x(), p.y(), p.z(), "minecraft:" + bare(s) + "[east=" + c[2] + ",north=" + c[0] + ",south=" + c[1]
                        + ",waterlogged=false,west=" + c[3] + "]");
            }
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
