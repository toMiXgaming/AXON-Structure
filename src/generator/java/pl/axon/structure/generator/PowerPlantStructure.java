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

import static pl.axon.structure.generator.Furniture.BEBEN_KABLA;
import static pl.axon.structure.generator.Furniture.BUTLE;
import static pl.axon.structure.generator.Furniture.GARNEK;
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
 * Elektrownia Rybnica: zamknięta elektrownia węglowa, średnio zniszczona. Komin na 95 kratek z trzema
 * odcinkami drabin i balkonami, kotłownia z dwoma kotłami i pomostami na trzech poziomach, hala maszyn
 * z turbozespołami, suwnicą i nastawnią na antresoli, rozdzielnia z polem transformatorów, chłodnia
 * kominowa z rusztowaniem w środku, skład węgla z galerią taśmociągu na pomost kotłowni i kanał kablowy
 * pod placem z hali do rozdzielni.
 * <p>
 * Struktura ma {@code grunt: 4}. Wysokości w kodzie liczone są od gruntu (y &lt; 0 to kanał kablowy).
 * <pre>
 *  z 0-3     droga, z 5 płot z bramą x 6-11 (szlaban), portiernia x 13-18 / z 6-11
 *  x 22-40   budynek socjalny z 7-15: stołówka i kuchnia; piętro: szatnia, biuro kierownika, toalety
 *  x 50-62   rozdzielnia z 6-16 (szafy), x 63-81 pole transformatorów
 *  x 20-47   hala maszyn z 22-42: dwa turbozespoły, suwnica na y 13, nastawnia na antresoli y 6
 *  x 47-63   kotłownia z 20-46: dwa kotły, pomosty y 9 i 18, właz na dach, czopuch do komina
 *  komin     środek (73, 31), balkony y 39 i 69, pomost na szczycie y 94
 *  chłodnia  środek (20, 62), rusztowanie w środku
 *  x 44-81   skład węgla z 50-77, galeria taśmociągu x 52-53 z dołu (z 67) na pomost y 18 kotłowni
 *  y -3      kanał kablowy: właz w hali (45, 41), pod placem na północ i na wschód do rozdzielni (61, 13)
 * </pre>
 */
public final class PowerPlantStructure implements StructureDefinition {

    private static final int WIDTH = 84;
    private static final int DEPTH = 80;
    private static final int G = 4;
    private static final int HEIGHT = G + 99;

    private static final int CX = 73;
    private static final int CZ = 31;
    private static final int TX = 20;
    private static final int TZ = 62;

    @Override
    public String id() {
        return "elektrownia";
    }

    @Override
    public String displayName() {
        return "Elektrownia Rybnica";
    }

    @Override
    public String description() {
        return "Zamknięta elektrownia węglowa: komin na 95 kratek, kotłownia z pomostami, hala turbin z nastawnią "
                + "i suwnicą, rozdzielnia z transformatorami, chłodnia kominowa, skład węgla z taśmociągiem i kanał kablowy";
    }

    @Override
    public Blueprint build(Random random) {
        Traits d = Traits.defaults();
        return new Builder(random).build().traits(new Traits(List.of(new Entrance(8, 0, "north")), d.mapAllowed(),
                d.sizeClass(), Set.of("rownina"), d.climates(), d.safe(), d.tags()));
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
        private final Patches ground;
        private final Patches paving;
        private final Patches coalMix;
        private final Patches heapShape;

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            ground = new Patches(rnd, 9);
            paving = new Patches(rnd, 7);
            coalMix = new Patches(rnd, 4);
            heapShape = new Patches(rnd, 5);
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
            socialBuilding();
            switchgear();
            transformers();
            turbineHall();
            controlRoom();
            crane();
            boilerHouse();
            chimney();
            flue();
            coolingTower();
            coalYard();
            conveyor();
            cableTunnel();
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
                    boolean inside = z > 5 && z < 78 && x > 1 && x < 82;
                    String surface;
                    if (z <= 3) {
                        surface = paving.pick(x, z, 0.62, "black_concrete", 0.82, "gray_concrete", "cobblestone");
                    } else if (inside) {
                        surface = ground.pick(x, z, 0.34, "gravel", 0.55, "coarse_dirt", 0.62, "dirt", "grass_block");
                    } else {
                        surface = ground.at(x, z) > 0.8 ? "coarse_dirt" : "grass_block";
                    }
                    set(x, 0, z, surface);
                }
            }
        }

        private String plate(int x, int z) {
            return paving.pick(x, z, 0.66, "gray_concrete", 0.86, "light_gray_concrete", "andesite");
        }

        private void pave(int x1, int z1, int x2, int z2) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(x, 0, z, plate(x, z));
                }
            }
        }

        private void roads() {
            pave(6, 4, 11, 46);
            pave(12, 17, 46, 20);
            pave(47, 17, 62, 19);
            pave(12, 43, 46, 46);
            pave(42, 47, 49, 51);
        }

        private void fence() {
            for (int x = 1; x <= 82; x++) {
                if (x < 5 || x > 12) {
                    post(x, 5, x % 6 == 0);
                }
                post(x, 78, x % 6 == 0);
            }
            for (int z = 6; z <= 77; z++) {
                post(1, z, z % 6 == 0);
                post(82, z, z % 6 == 0);
            }
            // brama z napisem
            for (int x : new int[]{5, 12}) {
                fill(x, 1, 5, x, 5, 5, "bricks");
            }
            fill(6, 5, 5, 11, 5, 5, "dark_oak_planks");
            sign(8, 5, 4, "north", "ELEKTROWNIA", "„RYBNICA”", "", "Wstęp wzbroniony");
            sign(9, 5, 4, "north", "Zakład", "Energetyczny", "", "");
            // podniesiony szlaban
            set(12, 1, 7, "polished_andesite");
            for (int y = 2; y <= 7; y++) {
                set(12, y, 7, y % 2 == 0 ? "red_terracotta" : "white_terracotta");
            }
        }

        private void post(int x, int z, boolean pillar) {
            if (pillar) {
                fill(x, 1, z, x, 3, z, "bricks");
            } else if (chance(0.85)) {
                fill(x, 1, z, x, 2, z, "iron_bars");
            }
        }

        // ------------------------------------------------------------------ portiernia i budynek socjalny

        private void gatehouse() {
            hall(13, 6, 18, 11, new int[]{0}, 4, brick, "polished_andesite");
            door(13, 1, 9, "spruce_door", "west", "left", true);
            f.desk(14, 1, 7, 15, 7, "spruce");
            prop(15, 1, 8, KRZESLO_BIUROWE, "north");
            prop(17, 1, 7, SPIND, "west");
            bed(16, 1, 10, "east");
            crate(14, 1, 10, "north", "parter");
            sign(12, 3, 9, "west", "PORTIERNIA", "", "Przepustki", "okazać");
        }

        /** Stołówka z kuchnią; piętro: szatnia, biuro kierownika, toalety. */
        private void socialBuilding() {
            hall(22, 7, 40, 15, new int[]{0, 5}, 10, brick, "white_terracotta");
            door(31, 1, 15, "spruce_door", "south", "left", true);
            door(32, 1, 15, "spruce_door", "south", "right", chance(0.5));
            sign(30, 3, 16, "south", "BUDYNEK", "SOCJALNY", "", "");
            // parter: ściana x33, kuchnia na wschodzie
            fill(33, 1, 8, 33, 4, 14, "white_concrete");
            door(33, 1, 12, "birch_door", "east", "left", true);
            f.stove(35, 1, 8, "south");
            f.stove(36, 1, 8, "south");
            f.sink(37, 1, 8, "north");
            crate(39, 1, 8, "south", "lodowki");
            prop(39, 1, 10, GARNEK, "west");
            for (int x = 35; x <= 39; x++) {
                set(x, 1, 11, slab("smooth_stone", "top"));
            }
            crate(38, 1, 13, "north", "lada");
            // stołówka
            f.dining(27, 1, 10, true, "oak");
            f.dining(27, 1, 13, true, "oak");
            f.dining(30, 1, 10, true, "oak");
            prop(32, 1, 8, KARTONY, "south");
            // schody na piętro
            flight(23, 1, 13, 5, "north", 2, 0, "stone_brick");
            for (int z = 9; z <= 13; z++) {
                set(25, 6, z, "iron_bars");
            }
            // piętro
            fill(31, 6, 8, 31, 9, 14, "white_concrete");
            door(31, 6, 9, "birch_door", "east", "left", true);
            fill(32, 6, 11, 39, 9, 11, "white_concrete");
            door(35, 6, 11, "birch_door", "south", "left", chance(0.6));
            // szatnia
            for (int x = 26; x <= 30; x++) {
                prop(x, 6, 14, SPIND, "north");
            }
            f.bench(26, 6, 11, 4, true, "south", "spruce");
            crate(30, 6, 8, "south", "pietro");
            // biuro kierownika
            f.desk(36, 6, 9, 38, 9, "dark_oak");
            prop(37, 6, 10, KRZESLO_BIUROWE, "north");
            crate(39, 6, 8, "south", "pietro");
            prop(32, 6, 8, REGAL_MAGAZYNOWY, "south");
            sign(34, 8, 10, "south", "KIEROWNIK", "ELEKTROWNI", "", "");
            // toalety
            for (int x = 33; x <= 37; x += 2) {
                f.toilet(x, 6, 14, "south");
            }
            f.sink(39, 6, 12, "east");
            crate(39, 6, 14, "west", "toalety");
            traces(23, 8, 32, 14, 1, 1, 3);
            traces(32, 8, 39, 14, 6, 1, 3);
            graffiti(22, 15, 40, 15, 2, "PRĄDU", "NIE BĘDZIE");
        }

        // ------------------------------------------------------------------ rozdzielnia i transformatory

        private void switchgear() {
            hall(50, 6, 62, 16, new int[]{0}, 6, brick, "polished_andesite");
            door(50, 1, 11, "iron_door", "west", "left", true);
            door(56, 1, 16, "spruce_door", "south", "left", chance(0.6));
            door(62, 1, 11, "iron_door", "east", "left", true);
            for (int x = 52; x <= 60; x++) {
                set(x, 1, 7, "sticky_piston[extended=false,facing=south]");
            }
            for (int x = 52; x <= 58; x++) {
                set(x, 1, 12, "sticky_piston[extended=false,facing=north]");
                set(x, 1, 13, "sticky_piston[extended=false,facing=south]");
            }
            // kąt elektryka
            bed(59, 1, 15, "east");
            prop(51, 1, 15, BEBEN_KABLA, "east");
            crate(51, 1, 14, "east", "maszynownia");
            crate(60, 1, 9, "west", "punkt-radio");
            prop(61, 1, 8, TOKARKA, "west");
            sign(49, 3, 11, "west", "ROZDZIELNIA", "6 kV", "", "NIE DOTYKAĆ");
            sign(49, 3, 12, "west", "", "⚡ WYSOKIE", "NAPIĘCIE", "");
            traces(51, 8, 61, 15, 1, 1, 2);
        }

        private void transformers() {
            // ogrodzenie pola z kratą
            for (int x = 63; x <= 81; x++) {
                if (x < 70 || x > 71) {
                    fill(x, 1, 17, x, 2, 17, "iron_bars");
                }
            }
            for (int z = 6; z <= 16; z++) {
                fill(81, 1, z, 81, 2, z, "iron_bars");
            }
            for (int x = 63; x <= 80; x++) {
                for (int z = 6; z <= 16; z++) {
                    set(x, 0, z, "gravel");
                }
            }
            int n = 0;
            for (int x0 : new int[]{65, 70, 75}) {
                boolean burnt = n++ == 2;
                fill(x0, 0, 9, x0 + 3, 0, 13, "smooth_stone");
                fill(x0, 1, 10, x0 + 3, 3, 12, burnt ? "black_concrete" : "gray_concrete");
                for (int x = x0; x <= x0 + 3; x++) {
                    set(x, 1, 9, "iron_bars");
                    set(x, 2, 9, "iron_bars");
                    set(x, 1, 13, "iron_bars");
                    set(x, 2, 13, "iron_bars");
                }
                for (int x = x0; x <= x0 + 3; x += 3) {
                    set(x, 4, 11, "lightning_rod[facing=up,powered=false,waterlogged=false]");
                }
                set(x0 + 1, 4, 11, "lightning_rod[facing=up,powered=false,waterlogged=false]");
                set(x0 + 2, 4, 10, "iron_block");
                if (burnt) {
                    set(x0 + 1, 4, 12, "cobweb");
                    set(x0 + 4, 1, 12, "black_concrete_powder");
                }
            }
            // bramka liniowa nad polem: dwa słupy i belka, linie na północ
            for (int x : new int[]{64, 80}) {
                fill(x, 1, 7, x, 9, 7, "iron_bars");
            }
            fill(64, 10, 7, 80, 10, 7, "iron_bars");
            for (int x = 66; x <= 78; x += 6) {
                set(x, 9, 7, "lightning_rod[facing=down,powered=false,waterlogged=false]");
            }
            crate(79, 1, 15, "north", "plac");
        }

        // ------------------------------------------------------------------ hala maszyn

        private void turbineHall() {
            hall(20, 22, 47, 42, new int[]{0}, 16, brick, "polished_andesite");
            // wysokie okna
            for (int x = 22; x <= 45; x += 3) {
                for (int y = 9; y <= 12; y++) {
                    set(x, y, 22, pane());
                    set(x, y, 42, pane());
                }
            }
            // brama od drogi, drzwi od zachodu i z placu za halą
            fill(30, 1, 22, 33, 4, 22, "air");
            door(20, 1, 32, "spruce_door", "west", "left", true);
            door(38, 1, 42, "spruce_door", "south", "left", chance(0.6));
            sign(29, 5, 21, "north", "HALA", "MASZYN", "", "");
            // dwa turbozespoły
            for (int z0 : new int[]{26, 36}) {
                fill(32, 1, z0, 44, 1, z0 + 2, "smooth_stone");
                fill(33, 2, z0, 38, 3, z0 + 2, "green_terracotta");
                fill(40, 2, z0, 44, 3, z0 + 2, "gray_concrete");
                set(39, 2, z0 + 1, "iron_block");
                fill(34, 4, z0 + 1, 37, 4, z0 + 1, "green_terracotta");
                fill(41, 4, z0 + 1, 43, 4, z0 + 1, "gray_concrete");
                set(36, 4, z0, "lightning_rod[facing=up,powered=false,waterlogged=false]");
            }
            // drugi turbozespół rozebrany: brak obudowy generatora
            fill(41, 3, 36, 44, 4, 38, "air");
            prop(42, 2, 37, MASZYNA, "north");
            prop(45, 1, 33, PALETA, "west");
            prop(45, 1, 34, BUTLE, "west");
            crate(46, 1, 24, "west", "maszynownia");
            crate(31, 1, 34, "east", "plac");
            prop(30, 1, 40, TOKARKA, "north");
            prop(31, 1, 40, REGAL_MAGAZYNOWY, "north");
            traces(29, 23, 46, 41, 1, 2, 2);
            graffiti(20, 23, 20, 41, 2, "TURBINA", "STOI", "OD 1993");
        }

        /** Nastawnia na antresoli (y 6) w zachodniej części hali. */
        private void controlRoom() {
            for (int x = 21; x <= 28; x++) {
                for (int z = 23; z <= 41; z++) {
                    set(x, 6, z, "smooth_stone");
                }
            }
            for (int z = 27; z <= 41; z += 4) {
                fill(28, 1, z, 28, 5, z, "stone_bricks");
            }
            flight(30, 1, 24, 6, "west", 2, 0, "stone_brick");
            for (int x = 21; x <= 28; x++) {
                set(x, 7, 26, x == 23 ? "air" : "white_concrete");
                set(x, 8, 26, x == 23 ? "air" : "white_concrete");
                set(x, 9, 26, "white_concrete");
            }
            door(23, 7, 26, "iron_door", "south", "left", true);
            for (int z = 27; z <= 41; z++) {
                set(28, 7, z, "white_concrete");
                set(28, 8, z, "glass_pane");
                set(28, 9, z, chance(0.7) ? "glass_pane" : "air");
            }
            for (int x = 21; x <= 28; x++) {
                for (int z = 26; z <= 41; z++) {
                    set(x, 10, z, "smooth_stone");
                }
            }
            for (int z = 23; z <= 25; z++) {
                set(29, 7, z, "iron_bars");
            }
            // pulpity i tablica synoptyczna
            for (int z = 29; z <= 39; z++) {
                set(26, 7, z, stairs("polished_andesite", "west"));
                set(21, 8, z, z % 2 == 0 ? "redstone_lamp[lit=false]" : "gray_concrete");
                set(21, 9, z, "gray_concrete");
            }
            prop(25, 7, 31, KRZESLO_BIUROWE, "east");
            prop(25, 7, 36, KRZESLO_BIUROWE, "east");
            bed(22, 7, 40, "east");
            crate(22, 7, 27, "south", "pietro");
            crate(27, 7, 41, "north", "punkt-radio");
            sign(22, 8, 25, "north", "NASTAWNIA", "BLOKOWA", "", "");
            traces(21, 27, 27, 41, 7, 1, 4);
        }

        /** Suwnica: tory na y 13 wzdłuż ścian z 23 i 41, most na x 37-38, drabina przy ścianie wschodniej. */
        private void crane() {
            for (int x = 21; x <= 46; x++) {
                fill(x, 13, 23, x, 13, 24, "smooth_stone");
                fill(x, 13, 40, x, 13, 41, "smooth_stone");
            }
            for (int y = 1; y <= 13; y++) {
                set(46, y, 25, ladder("west"));
            }
            for (int x = 45; x <= 46; x++) {
                for (int z = 23; z <= 24; z++) {
                    set(x, 13, z, "smooth_stone");
                }
            }
            set(46, 13, 25, ladder("west"));
            for (int z = 25; z <= 39; z++) {
                set(37, 13, z, "yellow_terracotta");
                set(38, 13, z, "yellow_terracotta");
            }
            fill(37, 14, 31, 38, 14, 31, "air");
            for (int y = 8; y <= 12; y++) {
                set(38, y, 32, "chain[axis=y,waterlogged=false]");
            }
            set(38, 7, 32, "anvil[facing=north]");
            crate(37, 14, 30, "east", "suwnica");
            crate(22, 14, 41, "north", "suwnica");
        }

        // ------------------------------------------------------------------ kotłownia

        private void boilerHouse() {
            hall(47, 20, 63, 46, new int[]{0}, 28, brick, "polished_andesite");
            for (int z = 22; z <= 44; z += 3) {
                for (int y = 12; y <= 15; y++) {
                    set(63, y, z, pane());
                }
                for (int y = 21; y <= 24; y++) {
                    set(63, y, z, pane());
                }
            }
            // przejście do hali, brama od drogi, drzwi na skład węgla
            fill(47, 1, 30, 47, 3, 31, "air");
            fill(52, 1, 20, 55, 4, 20, "air");
            door(58, 1, 46, "spruce_door", "south", "left", true);
            sign(51, 5, 19, "north", "KOTŁOWNIA", "", "", "");
            // dwa kotły
            for (int z0 : new int[]{23, 35}) {
                for (int y = 1; y <= 24; y++) {
                    String m = y % 6 == 0 ? "gray_concrete" : "light_gray_terracotta";
                    fill(50, y, z0, 55, y, z0 + 8, y == 24 ? "iron_block" : m);
                }
                set(56, 2, z0 + 2, "blast_furnace[facing=east,lit=false]");
                set(56, 2, z0 + 6, "blast_furnace[facing=east,lit=false]");
                for (int y = 25; y <= 27; y++) {
                    set(52, y, z0 + 4, "iron_bars");
                }
            }
            // pomosty na y 9 i 18
            for (int y : new int[]{9, 18}) {
                for (int x = 48; x <= 62; x++) {
                    for (int z = 21; z <= 45; z++) {
                        boolean east = x >= 56;
                        boolean west = x <= 49;
                        boolean cross = z == 33 || z == 34;
                        boolean south = z >= 44;
                        boolean north = z <= 22;
                        if ((east || west || cross || south || north) && air(x, y, z)) {
                            set(x, y, z, "smooth_stone");
                        }
                    }
                }
                for (int z = 21; z <= 45; z++) {
                    if (air(57, y + 1, z) && (z < 33 || z > 34) && z > 22 && z < 44) {
                        set(57, y + 1, z, "iron_bars");
                    }
                }
            }
            // schody: A x 61-62 z parteru na y 9, B x 59-60 z y 9 na y 18
            flight(61, 1, 44, 9, "north", 2, 0, "stone_brick");
            flight(59, 10, 36, 9, "south", 2, 9, "stone_brick");
            for (int z = 36; z <= 44; z++) {
                set(57, 10, z, "air");
            }
            // drabina na dach
            for (int y = 19; y <= 28; y++) {
                set(62, y, 21, ladder("west"));
            }
            // dach
            crate(60, 29, 24, "west", "dach");
            for (int x = 48; x <= 62; x += 7) {
                fill(x, 29, 45, x, 31, 45, "bricks");
            }
            // zakątek palacza
            bed(61, 1, 26, "south");
            prop(49, 1, 45, WORKI, "north");
            for (int x = 57; x <= 59; x++) {
                for (int z = 27; z <= 30; z++) {
                    set(x, 1, z, coalMix.at(x, z) > 0.5 ? "coal_block" : "black_concrete_powder");
                }
            }
            crate(48, 1, 33, "east", "zaplecze");
            crate(48, 10, 45, "north", "plac");
            crate(48, 19, 21, "south", "maszynownia");
            prop(62, 1, 23, OPONY, "west");
            traces(48, 21, 62, 45, 1, 2, 1);
        }

        // ------------------------------------------------------------------ komin

        private double chimneyR(int y) {
            return y < 39 ? 5 : y < 69 ? 4 : 3;
        }

        private void chimney() {
            for (int y = 0; y <= 93; y++) {
                double r = chimneyR(y);
                for (int x = CX - 6; x <= CX + 6; x++) {
                    for (int z = CZ - 6; z <= CZ + 6; z++) {
                        double d = Math.hypot(x - CX, z - CZ);
                        if (d <= r + 0.4 && d > r - 1.1) {
                            String m = y >= 75 && (y / 4) % 2 == 0 ? "red_terracotta"
                                    : y >= 75 ? "white_terracotta" : brick.next();
                            set(x, y, z, m);
                        } else if (d <= r - 1.1 && y > 0) {
                            set(x, y, z, "air");
                        }
                    }
                }
            }
            // balkony na zmianie średnicy i na szczycie
            balcony(39, 4, 6.4);
            balcony(69, 3, 5.4);
            balcony(94, -1, 4.6);
            // drabiny od wschodu
            for (int y = 1; y <= 39; y++) {
                set(CX + 6, y, CZ, ladder("east"));
            }
            for (int y = 40; y <= 69; y++) {
                set(CX + 5, y, CZ, ladder("east"));
            }
            for (int y = 70; y <= 94; y++) {
                set(CX + 4, y, CZ, ladder("east"));
            }
            set(CX, 96, CZ, "lightning_rod[facing=up,powered=false,waterlogged=false]");
            crate(CX - 2, 95, CZ, "east", "komin");
            sign(CX + 6, 3, CZ - 1, "east", "WEJŚCIE", "NA KOMIN", "WZBRONIONE", "");
        }

        /** Pomost wokół komina na poziomie y; inner to promień trzonu nad pomostem (-1 = szczyt, pełny). */
        private void balcony(int y, int inner, double outer) {
            for (int x = CX - 7; x <= CX + 7; x++) {
                for (int z = CZ - 7; z <= CZ + 7; z++) {
                    double d = Math.hypot(x - CX, z - CZ);
                    if (d <= outer && (inner < 0 || d > inner - 0.6)) {
                        set(x, y, z, "smooth_stone");
                        if (d > outer - 1 && air(x, y + 1, z)) {
                            set(x, y + 1, z, "iron_bars");
                        }
                    }
                }
            }
        }

        /** Czopuch: ceglany kanał spalin z kotłowni do komina. */
        private void flue() {
            for (int x = 64; x <= 68; x++) {
                fill(x, 8, 29, x, 13, 33, brick);
            }
        }

        // ------------------------------------------------------------------ chłodnia kominowa

        private double towerR(int y) {
            double t = (y - 22) / 18.5;
            return 9 * Math.sqrt(1 + t * t);
        }

        private void coolingTower() {
            for (int x = TX - 15; x <= TX + 15; x++) {
                for (int z = TZ - 15; z <= TZ + 15; z++) {
                    double d = Math.hypot(x - TX, z - TZ);
                    if (d < 13.6) {
                        set(x, 0, z, ground.pick(x, z, 0.45, "mud", 0.7, "packed_mud", "gravel"));
                    }
                }
            }
            for (int y = 1; y <= 30; y++) {
                double r = towerR(y);
                for (int x = TX - 15; x <= TX + 15; x++) {
                    for (int z = TZ - 15; z <= TZ + 15; z++) {
                        double d = Math.hypot(x - TX, z - TZ);
                        if (Math.abs(d - r) < 0.75) {
                            double a = Math.toDegrees(Math.atan2(z - TZ, x - TX)) + 360;
                            boolean leg = (a % 30) < 8;
                            boolean gap = y >= 10 && y <= 19 && a % 360 > 160 && a % 360 < 195 && y + (a % 7) > 12;
                            if ((y <= 4 && !leg) || gap) {
                                set(x, y, z, "air");
                            } else {
                                set(x, y, z, "light_gray_concrete");
                            }
                        }
                    }
                }
            }
            // gruz pod wyrwą
            for (int i = 0; i < 18; i++) {
                int x = TX - 12 - rnd.nextInt(5);
                int z = TZ - 2 + rnd.nextInt(5);
                if (air(x, 1, z)) {
                    set(x, 1, z, chance(0.5) ? "light_gray_concrete" : "gravel");
                }
            }
            // rury rozprowadzające na y 4
            for (int x = TX - 15; x <= TX + 15; x++) {
                for (int z = TZ - 15; z <= TZ + 15; z++) {
                    double d = Math.hypot(x - TX, z - TZ);
                    boolean ring = Math.abs(d - 10) < 0.6;
                    boolean spoke = (x == TX || z == TZ) && d < 10;
                    if ((ring || spoke) && air(x, 4, z)) {
                        set(x, 4, z, "weathered_cut_copper");
                    }
                }
            }
            // rusztowanie x 18-21 z 60-63, drabina od północy
            for (int y = 1; y <= 20; y++) {
                for (int[] c : new int[][]{{18, 60}, {21, 60}, {18, 63}, {21, 63}}) {
                    set(c[0], y, c[1], "spruce_fence");
                }
                set(19, y, 60, "spruce_log[axis=y]");
                set(19, y, 59, ladder("north"));
                if (y % 5 == 0) {
                    for (int x = 18; x <= 21; x++) {
                        for (int z = 60; z <= 63; z++) {
                            if (!(x == 19 && z == 60)) {
                                set(x, y, z, "spruce_planks");
                            }
                        }
                    }
                }
            }
            for (int y = 5; y <= 15; y += 5) {
                set(TX, y, TZ, "spruce_planks");
            }
            crate(20, 21, 62, "north", "plac");
            crate(TX + 6, 1, TZ + 4, "west", "plac");
            prop(TX - 5, 1, TZ + 6, BEBEN_KABLA, "north");
        }

        // ------------------------------------------------------------------ skład węgla i taśmociąg

        private void coalYard() {
            int[][] heaps = {{66, 67, 11}, {76, 60, 8}, {46, 72, 6}};
            for (int x = 40; x < 82; x++) {
                for (int z = 47; z < 78; z++) {
                    if (x >= 51 && x <= 54 && z >= 47) {
                        continue;
                    }
                    int h = 0;
                    for (int[] hp : heaps) {
                        double d = Math.hypot(x - hp[0], z - hp[1]) + heapShape.at(x, z) * 2.5;
                        h = Math.max(h, (int) Math.floor((hp[2] - d) * 0.8));
                    }
                    h = Math.min(h, 7);
                    if (h <= 0) {
                        if (x >= 44 && z >= 50 && coalMix.at(x, z) > 0.6) {
                            set(x, 0, z, "black_concrete_powder");
                        }
                        continue;
                    }
                    heap[x][z] = h;
                    for (int y = 1; y <= h; y++) {
                        set(x, y, z, coalMix.pick(x + y * 3, z - y * 2, 0.55, "coal_block", 0.8, "black_concrete_powder",
                                "black_concrete"));
                    }
                }
            }
            // bocznica wzdłuż z 52
            for (int x = 44; x <= 81; x++) {
                if (x >= 51 && x <= 54) {
                    set(x, 0, 52, "gravel");
                }
                if (heap[x][52] == 0) {
                    set(x, 0, 52, "gravel");
                    if (chance(0.92)) {
                        set(x, 1, 52, "rail[shape=east_west,waterlogged=false]");
                    }
                }
            }
            vehicle(60, 1, 56, true, "wrak_star_266");
            vehicle(74, 1, 73, true, "wrak_ursus");
            crate(57, 1, 75, "north", "plac");
            crate(80, 1, 55, "west", "paliwo");
            prop(79, 1, 56, BUTLE, "west");
            sign(45, 2, 50, "north", "SKŁAD", "WĘGLA", "", "");
        }

        /** Kryta galeria taśmociągu: schody z placu (z 67) na pomost y 18 kotłowni przez ścianę z 46. */
        private void conveyor() {
            for (int k = 0; k < 18; k++) {
                int z = 67 - k;
                int y = 1 + k;
                for (int x = 52; x <= 53; x++) {
                    fill(x, y + 1, z, x, y + 3, z, "air");
                    set(x, y, z, stairs("stone_brick", "north"));
                    if (k > 0) {
                        set(x, y - 1, z, "smooth_stone");
                    }
                }
                set(51, y, z, "black_concrete");
                set(54, y, z, "smooth_stone");
                set(51, y + 1, z, "iron_bars");
                set(54, y + 1, z, "iron_bars");
                for (int x = 51; x <= 54; x++) {
                    set(x, y + 4, z, slab("smooth_stone", "bottom"));
                }
                if (k % 6 == 1) {
                    fill(51, 1, z, 51, y - 1, z, "stone_bricks");
                    fill(54, 1, z, 54, y - 1, z, "stone_bricks");
                }
            }
            for (int z = 46; z <= 49; z++) {
                for (int x = 51; x <= 54; x++) {
                    set(x, 18, z, "smooth_stone");
                    set(x, 22, z, slab("smooth_stone", "bottom"));
                }
                fill(52, 19, z, 53, 21, z, "air");
                if (z > 46) {
                    set(51, 19, z, "iron_bars");
                    set(54, 19, z, "iron_bars");
                }
            }
            // kosz zasypowy u dołu
            fill(50, 1, 69, 55, 1, 70, "smooth_stone");
            fill(50, 2, 70, 55, 3, 70, "iron_bars");
            crate(52, 19, 49, "north", "plac");
        }

        // ------------------------------------------------------------------ kanał kablowy

        private void cableTunnel() {
            for (int x = 44; x <= 46; x++) {
                for (int z = 12; z <= 41; z++) {
                    tunnelCell(x, z);
                }
            }
            for (int x = 47; x <= 61; x++) {
                for (int z = 12; z <= 14; z++) {
                    tunnelCell(x, z);
                }
            }
            for (int y = -3; y <= 0; y++) {
                set(45, y, 41, ladder("north"));
                set(61, y, 13, ladder("west"));
            }
            set(44, 1, 40, "iron_bars");
            set(46, 1, 40, "iron_bars");
            for (int z = 14; z <= 40; z += 8) {
                set(45, -1, z, hanging());
            }
            set(54, -1, 13, hanging());
            crate(44, -3, 20, "east", "magazyn");
            crate(50, -3, 12, "south", "maszynownia");
            f.skeleton(46, -3, 28, "north");
        }

        private void tunnelCell(int x, int z) {
            set(x, -4, z, "smooth_stone");
            fill(x, -3, z, x, -1, z, "air");
            boolean wallX = x == 44 || x == 46;
            if (x <= 46 && wallX && z % 2 == 0) {
                set(x, -1, z, "chain[axis=z,waterlogged=false]");
            }
            if (x > 46 && (z == 12 || z == 14) && x % 2 == 0) {
                set(x, -1, z, "chain[axis=x,waterlogged=false]");
            }
        }

        // ------------------------------------------------------------------ plac

        private void yardDetails() {
            vehicle(15, 1, 24, false, "wrak_nysa");
            vehicle(40, 1, 49, true, "wrak_polonez");
            for (int[] p : new int[][]{{13, 16}, {48, 16}, {13, 42}, {66, 20}, {66, 44}, {42, 76}}) {
                if (air(p[0], 1, p[1])) {
                    lampPost(p[0], p[1]);
                }
            }
            crate(19, 1, 18, "east", "plac");
            crate(64, 1, 26, "north", "plac");
            crate(80, 1, 40, "west", "plac");
            prop(65, 1, 40, BEBEN_KABLA, "north");
            prop(66, 1, 38, PALETA, "north");
            set(10, 1, 30, "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]");
            f.bench(11, 1, 28, 3, false, "east", "spruce");
            graffiti(5, 22, 19, 42, 2, "RYBNICA", "ŚWIECI", "– DLA NAS");
            for (int x = 2; x < 82; x++) {
                for (int z = 6; z < 78; z++) {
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
            marker(58, 1, 10, "south", "npc-elektryk");
            marker(24, 7, 33, "east", "npc-elektryk");
            marker(59, 1, 24, "east", "npc-palacz");
            marker(16, 1, 8, "west", "npc-meliniarz");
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
