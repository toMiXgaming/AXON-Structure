package pl.axon.structure.generator;

import pl.axon.structure.api.Entrance;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;
import pl.axon.structure.api.SizeClass;
import pl.axon.structure.core.Traits;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static pl.axon.structure.generator.Furniture.BEBEN_KABLA;
import static pl.axon.structure.generator.Furniture.KRZESLO_BIUROWE;
import static pl.axon.structure.generator.Furniture.OPONY;
import static pl.axon.structure.generator.Furniture.PALETA;
import static pl.axon.structure.generator.Furniture.REGAL_MAGAZYNOWY;
import static pl.axon.structure.generator.Furniture.SPIND;
import static pl.axon.structure.generator.Furniture.TOKARKA;

/**
 * Opuszczona zajezdnia kolejowa: ceglana lokomotywownia na dwa tory z kanałami i suwnicą, przybudówka
 * z warsztatem (skup złomu), socjalnym i dyspozytornią na piętrze, nastawnia z dźwigniami, cysterna z pomostem,
 * a za halą tory z odstawionymi wagonami (modele z paczki), złomowisko i blaszak złomiarza.
 * Lokomotywy to model {@code axon:lokomotywa}, wagony to wraki {@code wrak_wagon_towarowy} i {@code wrak_wagon_osobowy}.
 * <p>
 * Struktura ma {@code grunt: 3} (kanały). Wysokości w kodzie liczone są od gruntu (0 = grunt i podkłady, 1 = szyny).
 * <pre>
 *  z 0-3     droga, z 5 płot z bramą x 44-49
 *  hala      x 3-30, z 8-40, tory x 10 i 22 z kanałami z 12-36, bramy w ścianie z 40, suwnica y 8
 *  przybud.  x 30-42, z 8-24: warsztat ze skupem złomu, socjalny; piętro y 5: dyspozytornia
 *  cysterna  x 44-52, z 11-26 z pomostem na y 7
 *  bocznica  x 34 od z 27; nastawnia x 44-52 / z 43-51; blaszak złomiarza x 44-50 / z 58-65
 *  tory      za halą do z 68, od z 56 rozkradzione
 * </pre>
 */
public final class RailDepotStructure implements StructureDefinition {

    private static final int WIDTH = 56;
    private static final int DEPTH = 72;
    private static final int G = 3;
    private static final int HEIGHT = G + 20;

    static final String LOCO_MODEL = "axon:lokomotywa";
    /** Skala modelu: 3 jednostki modelu na kratkę (gen_lokomotywa.py w Axonguns-resourcespack). */
    static final float LOCO_SCALE = 16f / 3f;
    /** Długość lokomotywy w kratkach. */
    static final int LOCO_LENGTH = 14;

    private static final int[] TRACKS = {10, 22};
    private static final int SIDING = 34;
    private static final int TRACK_END = 68;

    @Override
    public String id() {
        return "zajezdnia";
    }

    @Override
    public String displayName() {
        return "Opuszczona zajezdnia kolejowa";
    }

    @Override
    public String description() {
        return "lokomotywownia na dwa tory z kanałami i suwnicą, dwie lokomotywy, dyspozytornia, nastawnia, cysterna "
                + "i odstawione wagony na torach za halą";
    }

    @Override
    public Blueprint build(Random random) {
        Traits traits = new Traits(List.of(new Entrance(46, 0, "north")), true, SizeClass.SREDNIA,
                Set.of("rownina"), Set.of("snieg", "umiarkowany", "suchy"), false, Map.of());
        return new Builder(random).build().traits(traits);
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
        private final Patches stones;

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            ground = new Patches(rnd, 9);
            paving = new Patches(rnd, 7);
            stones = new Patches(rnd, 4);
            rock = new Palette(rnd).add("stone", 60).add("andesite", 3).add("tuff", 1);
            brick = new Palette(rnd).add("bricks", 60).add("cracked_stone_bricks", 1);
            tin = new Palette(rnd).add("light_gray_terracotta", 30).add("gray_terracotta", 1);
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            fence();
            hall();
            annex();
            tank();
            signalBox();
            tracksOutside();
            shed();
            locomotive(TRACKS[0], 16);
            locomotive(TRACKS[1], 33);
            vehicle(SIDING, 1, 48, false, "wrak_wagon_towarowy");
            vehicle(SIDING, 1, 62, false, "wrak_wagon_towarowy");
            vehicle(TRACKS[0], 1, 60, false, "wrak_wagon_osobowy");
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
                    fill(x, -G, z, x, -2, z, rock);
                    set(x, -1, z, "dirt");
                    String surface;
                    if (z <= 3) {
                        surface = paving.pick(x, z, 0.62, "black_concrete", 0.82, "gray_concrete", "cobblestone");
                    } else if (x >= 43 && x <= 50 && z <= 10 || x >= 36 && x <= 53 && z >= 27 && z <= 41) {
                        surface = paving.pick(x, z, 0.12, "gravel", 0.72, "light_gray_concrete", 0.88, "andesite",
                                "light_gray_concrete");
                    } else {
                        surface = ground.pick(x, z, 0.3, "gravel", 0.48, "coarse_dirt", 0.55, "dirt", "grass_block");
                    }
                    set(x, 0, z, surface);
                }
            }
        }

        private void fence() {
            for (int x = 1; x <= 54; x++) {
                if (x < 43 || x > 50) {
                    post(x, 5, x % 4 == 0);
                }
                post(x, 71, x % 4 == 0);
            }
            for (int z = 6; z <= 70; z++) {
                post(1, z, z % 4 == 0);
                post(54, z, z % 4 == 0);
            }
            for (int x : new int[]{43, 50}) {
                fill(x, 1, 5, x, 4, 5, "bricks");
            }
            set(51, 1, 7, "polished_andesite");
            for (int y = 2; y <= 6; y++) {
                set(51, y, 7, y % 2 == 0 ? "red_terracotta" : "white_terracotta");
            }
        }

        private void post(int x, int z, boolean pillar) {
            if (pillar) {
                fill(x, 1, z, x, 2, z, "polished_andesite");
            } else if (chance(0.8)) {
                fill(x, 1, z, x, 2, z, "iron_bars");
            }
        }

        // ------------------------------------------------------------------ lokomotywownia

        private boolean pit(int x, int z) {
            return (x == TRACKS[0] || x == TRACKS[1]) && z >= 12 && z <= 36;
        }

        private void hall() {
            hall(3, 8, 30, 40, new int[]{0}, 12, brick, "smooth_stone");
            for (int x = 5; x <= 28; x += 3) {
                for (int y = 6; y <= 8; y++) {
                    set(x, y, 8, pane());
                }
            }
            for (int z = 10; z <= 38; z += 3) {
                for (int y = 6; y <= 8; y++) {
                    set(3, y, z, pane());
                }
            }
            // bramy na tory w ścianie z 40
            for (int t : TRACKS) {
                fill(t - 2, 1, 40, t + 2, 6, 40, "air");
            }
            // tory i kanały
            for (int t : TRACKS) {
                for (int z = 9; z <= 40; z++) {
                    if (pit(t, z)) {
                        set(t, -2, z, "stone_bricks");
                        fill(t, -1, z, t, 0, z, "air");
                    } else if (z == 37) {
                        set(t, -1, z, stairs("stone_brick", "south"));
                        set(t, 0, z, "air");
                    } else {
                        set(t, 1, z, "rail[shape=north_south,waterlogged=false]");
                    }
                    set(t - 1, 0, z, "stone_bricks");
                    set(t + 1, 0, z, "stone_bricks");
                }
            }
            set(TRACKS[0], -1, 30, hanging());
            crate(TRACKS[1], -1, 14, "south", "lokomotywownia");
            // suwnica: tory na y 8 przy ścianach z 9-10 i 38-39, most x 16-17
            for (int x = 4; x <= 29; x++) {
                fill(x, 8, 9, x, 8, 10, "smooth_stone");
                fill(x, 8, 38, x, 8, 39, "smooth_stone");
            }
            for (int z = 11; z <= 37; z++) {
                set(16, 8, z, "yellow_terracotta");
                set(17, 8, z, "yellow_terracotta");
            }
            for (int y = 4; y <= 7; y++) {
                set(16, y, 24, "chain[axis=y,waterlogged=false]");
            }
            set(16, 3, 24, "anvil[facing=north]");
            for (int y = 1; y <= 8; y++) {
                set(4, y, 11, ladder("east"));
            }
            crate(17, 9, 20, "west", "lokomotywownia");
            crate(28, 9, 39, "north", "lokomotywownia");
            // lampy co 6 kratek
            for (int z = 12; z <= 36; z += 6) {
                set(16, 11, z - 1, hanging());
                set(6, 11, z, hanging());
                set(27, 11, z, hanging());
            }
            // zawalony kawałek dachu
            for (int x = 4; x <= 9; x++) {
                for (int z = 30; z <= 35; z++) {
                    set(x, 12, z, "air");
                    if (chance(0.3) && air(x, 1, z) && !pit(x, z)) {
                        set(x, 1, z, chance(0.5) ? "bricks" : "gravel");
                    }
                }
            }
            crate(4, 1, 20, "east", "lokomotywownia");
            crate(29, 1, 31, "west", "lokomotywownia");
            prop(28, 1, 36, REGAL_MAGAZYNOWY, "west");
            prop(5, 1, 38, OPONY, "east");
            prop(26, 1, 9, BEBEN_KABLA, "south");
            bed(28, 1, 15, "south");
            door(30, 1, 12, "spruce_door", "east", "left", true);
            traces(4, 9, 29, 39, 1, 1, 2);
            graffiti(3, 12, 3, 38, 2, "PKP", "TO MY", "– ZAJEZDNIA");
        }

        // ------------------------------------------------------------------ przybudówka

        private void annex() {
            hall(30, 8, 42, 24, new int[]{0, 5}, 9, brick, "polished_andesite");
            door(30, 1, 12, "spruce_door", "east", "left", true);
            door(42, 1, 20, "spruce_door", "east", "left", chance(0.6));
            fill(31, 1, 16, 41, 4, 16, "white_concrete");
            door(36, 1, 16, "birch_door", "south", "left", true);
            // warsztat ze skupem złomu: lada ze stanowiskiem GUI, za nią waga
            bp.crate(33, 1 + G, 11, "north", "punkt-sklep-zajezdnia");
            for (int x = 32; x <= 34; x++) {
                set(x, 1, 11, slab("smooth_stone", "top"));
            }
            set(33, 1, 10, "heavy_weighted_pressure_plate[power=0]");
            set(37, 1, 9, "anvil[facing=east]");
            prop(39, 1, 9, TOKARKA, "south");
            set(40, 1, 9, "respawn_anchor[charges=0]");
            crate(41, 1, 13, "west", "warsztat-kolejowy");
            crate(38, 1, 15, "north", "warsztat-kolejowy");
            prop(41, 1, 10, REGAL_MAGAZYNOWY, "west");
            // socjalny
            f.dining(33, 1, 20, true, "spruce");
            f.stove(31, 1, 23, "north");
            crate(31, 1, 17, "east", "lodowki");
            crate(35, 1, 23, "north", "zaplecze");
            f.toilet(37, 1, 23, "south");
            crate(38, 1, 23, "north", "toalety");
            prop(39, 1, 17, SPIND, "south");
            // schody na piętro
            flight(40, 1, 22, 5, "north", 2, 0, "spruce");
            for (int z = 18; z <= 22; z++) {
                set(39, 6, z, "iron_bars");
            }
            // dyspozytornia
            for (int x = 33; x <= 38; x++) {
                set(x, 6, 10, stairs("polished_andesite", "north"));
            }
            prop(35, 6, 11, KRZESLO_BIUROWE, "north");
            f.desk(31, 6, 14, 31, 17, "dark_oak");
            crate(31, 6, 20, "east", "dyspozytornia");
            crate(41, 6, 9, "west", "dyspozytornia");
            prop(41, 6, 14, BEBEN_KABLA, "west");
            traces(31, 9, 41, 15, 1, 1, 3);
            traces(31, 9, 38, 23, 6, 0, 5);
        }

        // ------------------------------------------------------------------ cysterna

        private void tank() {
            for (int z : new int[]{14, 24}) {
                fill(46, 1, z, 50, 2, z, "polished_andesite");
            }
            for (int x = 45; x <= 51; x++) {
                for (int y = 1; y <= 7; y++) {
                    if (Math.hypot(x - 48, y - 4) <= 2.6) {
                        fill(x, y, 13, x, y, 25, "light_gray_concrete");
                    }
                }
            }
            fill(48, 1, 12, 48, 6, 12, "polished_andesite");
            for (int y = 1; y <= 7; y++) {
                set(48, y, 11, ladder("north"));
            }
            for (int z = 12; z <= 25; z++) {
                for (int x = 47; x <= 49; x++) {
                    set(x, 7, z, "spruce_planks");
                }
                set(46, 8, z, "iron_bars");
                set(50, 8, z, "iron_bars");
            }
            crate(48, 8, 20, "north", "paliwo");
            set(43, 1, 19, "damaged_anvil[facing=west]");
            set(43, 2, 19, "barrier");
            crate(44, 1, 27, "north", "paliwo");
            crate(52, 1, 27, "north", "paliwo");
            sign(48, 3, 27, "south", "ZAKAZ PALENIA", "PALIWA I TAK", "NIE MA", "KIEROWNIK");
            set(48, 3, 26, "polished_andesite");
        }

        // ------------------------------------------------------------------ nastawnia

        private void signalBox() {
            hall(44, 43, 52, 51, new int[]{0, 5}, 9, brick, "spruce_planks");
            door(49, 1, 51, "spruce_door", "south", "left", true);
            flight(45, 1, 49, 5, "north", 2, 0, "spruce");
            for (int z = 45; z <= 49; z++) {
                set(47, 6, z, "iron_bars");
            }
            for (int x = 45; x <= 51; x++) {
                set(x, 7, 43, "glass_pane");
                set(x, 8, 43, chance(0.7) ? "glass_pane" : "air");
                set(x, 7, 51, "glass_pane");
            }
            for (int z = 44; z <= 50; z++) {
                set(52, 7, z, "glass_pane");
                set(44, 7, z, "glass_pane");
            }
            for (int x = 48; x <= 51; x++) {
                set(x, 6, 44, "lever[face=floor,facing=south,powered=false]");
            }
            f.desk(48, 6, 50, 49, 50, "spruce");
            bed(51, 6, 47, "south");
            crate(48, 6, 48, "east", "nastawnia");
            crate(50, 1, 44, "west", "nastawnia");
            prop(51, 1, 50, SPIND, "west");
            sign(48, 3, 52, "south", "NASTAWNIA", "„Zj 1”", "", "");
        }

        // ------------------------------------------------------------------ tory za halą

        private void ballast(int t, int z1, int z2) {
            for (int z = z1; z <= z2; z++) {
                for (int x = t - 1; x <= t + 1; x++) {
                    set(x, 0, z, stones.pick(x, z, 0.6, "gravel", 0.8, "andesite", "tuff"));
                }
                if (z % 2 == 0) {
                    fill(t - 1, 0, z, t + 1, 0, z, "stripped_spruce_log[axis=x]");
                }
            }
        }

        private void tracksOutside() {
            for (int t : TRACKS) {
                ballast(t, 41, TRACK_END);
                for (int z = 41; z <= TRACK_END; z++) {
                    boolean stolen = z >= 56 && stones.at(t * 7, z) > 0.55;
                    if (!stolen) {
                        set(t, 1, z, "rail[shape=north_south,waterlogged=false]");
                    }
                }
            }
            ballast(SIDING, 27, TRACK_END);
            for (int z = 27; z <= TRACK_END; z++) {
                if (z < 58 || stones.at(SIDING * 7, z) < 0.6) {
                    set(SIDING, 1, z, "rail[shape=north_south,waterlogged=false]");
                }
            }
            // kozły oporowe na końcach
            for (int t : new int[]{TRACKS[0], TRACKS[1], SIDING}) {
                fill(t - 1, 1, TRACK_END + 1, t + 1, 1, TRACK_END + 1, "dark_oak_planks");
                set(t, 2, TRACK_END + 1, "red_terracotta");
            }
            // żuraw wodny i semafor
            fill(16, 1, 46, 16, 4, 46, "polished_blackstone_wall");
            set(17, 4, 46, "polished_blackstone_wall");
            set(18, 4, 46, "dark_oak_trapdoor[facing=west,half=top,open=false,powered=false,waterlogged=false]");
            fill(28, 1, 64, 28, 6, 64, "iron_bars");
            set(28, 6, 63, "red_wool");
            set(28, 7, 64, "lantern[hanging=false,waterlogged=false]");
        }

        // ------------------------------------------------------------------ złomowisko i blaszak

        private void shed() {
            hall(44, 58, 50, 65, new int[]{0}, 4, tin, "polished_andesite");
            door(44, 1, 61, "spruce_door", "west", "left", true);
            bed(49, 1, 59, "south");
            set(45, 1, 64, "furnace[facing=east,lit=false]");
            crate(49, 1, 64, "west", "wagon");
            crate(45, 1, 59, "east", "wagon");
            set(47, 1, 64, "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]");
            sign(43, 3, 62, "west", "TU MIESZKA", "WIESIEK", "PUKAĆ", "DWA RAZY");
            // złom
            for (int x = 38; x <= 42; x++) {
                for (int z = 58; z <= 68; z++) {
                    double v = stones.at(x * 3, z * 3);
                    if (v > 0.62) {
                        set(x, 1, z, v > 0.8 ? "iron_block" : "iron_bars");
                        if (v > 0.75) {
                            set(x, 2, z, "chain[axis=x,waterlogged=false]");
                        }
                    }
                }
            }
            prop(42, 1, 57, OPONY, "west");
            prop(38, 1, 69, PALETA, "north");
            crate(43, 1, 67, "north", "plac");
        }

        // ------------------------------------------------------------------ lokomotywa

        /**
         * Lokomotywa z modelu {@code axon:lokomotywa} na torze w kolumnie {@code track}, od kratki {@code zs}
         * (krótka maska) przez 14 kratek. Kolizję dają bariery, środek kabiny jest pusty (wejście bokiem po stopniu).
         */
        private void locomotive(int track, int zs) {
            for (int z = zs; z < zs + LOCO_LENGTH; z++) {
                int lz = z - zs;
                boolean cab = lz >= 3 && lz <= 5;
                for (int x = track - 1; x <= track + 1; x++) {
                    set(x, 2, z, "barrier");
                    if (!cab) {
                        set(x, 3, z, "barrier");
                        set(x, 4, z, "barrier");
                    } else {
                        boolean wall = x != track && lz != 4;
                        set(x, 3, z, wall ? "barrier" : "air");
                        set(x, 4, z, wall ? "barrier" : "air");
                        set(x, 5, z, "barrier");
                    }
                    if (x != track) {
                        set(x, 1, z, "air");
                    }
                }
            }
            // stopnie pod drzwiami kabiny (kratka obok ramy)
            set(track - 2, 1, zs + 4, "barrier");
            set(track + 2, 1, zs + 4, "barrier");
            crate(track, 3, zs + 3, "south", "kabina");
            bp.prop(new Blueprint.PropSpec(track + 0.5, G + 1 + 2.5, zs + 7.0, LOCO_MODEL, LOCO_SCALE, 0f));
        }

        // ------------------------------------------------------------------ plac

        private void yardDetails() {
            for (int[] p : new int[][]{{42, 7}, {31, 30}, {42, 40}, {53, 30}, {28, 52}, {53, 55}}) {
                if (air(p[0], 1, p[1])) {
                    lampPost(p[0], p[1]);
                }
            }
            crate(38, 1, 30, "east", "plac");
            set(37, 1, 33, "barrel[facing=up,open=false]");
            set(37, 1, 34, "barrel[facing=up,open=false]");
            set(2, 1, 20, "barrel[facing=up,open=false]");
            crate(2, 1, 44, "east", "plac");
            for (int x = 2; x < 54; x++) {
                for (int z = 6; z < 71; z++) {
                    if (!get(x, 0, z).contains("grass_block") && !get(x, 0, z).contains("coarse_dirt")) {
                        continue;
                    }
                    if (air(x, 1, z) && air(x, 2, z) && !isCrate(x, 1, z) && chance(0.18)) {
                        set(x, 1, z, chance(0.75) ? "short_grass" : "fern");
                    }
                }
            }
        }

        private void stories() {
            sign(16, 4, 7, "north", "ZAKŁAD TABORU", "KOLEJOWEGO", "LOKOMOTYWOWNIA", "NR 2");
            sign(42, 2, 4, "north", "WSTĘP", "WZBRONIONY", "PSY NIE GRYZĄ", "(PSÓW NIE MA)");
            sign(14, 3, 9, "south", "DNI BEZ", "WYPADKU:", "0", "ZENEK, WIEMY");
            sign(4, 3, 14, "east", "KLUCZ 32", "WISI TU", "JAK NIE WISI", "TO KTO?");
            sign(29, 3, 20, "west", "LOK NIE JEDZIE", "NIE PYTAĆ", "CZEMU", "");
            sign(32, 3, 17, "south", "KAWA 5000 ZŁ", "HERBATA 3000", "NA ZESZYT", "NIE DAJEMY");
            sign(41, 8, 23, "north", "DYŻUR NOCNY:", "MIETEK", "MIETEK", "MIETEK");
            sign(14, 3, 41, "south", "KTO UKRADŁ", "SZYNY", "NIECH ODDA", "CHOCIAŻ JEDNĄ");
        }

        // ------------------------------------------------------------------ mieszkańcy AxonNPC2 i zrzut

        private void npcs() {
            marker(27, 1, 14, "west", "npc-kolejarz");
            marker(47, 1, 62, "west", "npc-zlomiarz");
            marker(49, 6, 46, "north", "npc-droznik");
            // zrzut spada na otwarty plac między przybudówką, cysterną i nastawnią
            crate(46, 1, 34, "north", "zrzut");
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
