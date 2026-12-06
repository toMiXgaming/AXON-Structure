package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static pl.axon.structure.generator.Furniture.AMUNICJA;
import static pl.axon.structure.generator.Furniture.FOTEL;
import static pl.axon.structure.generator.Furniture.GARNEK;
import static pl.axon.structure.generator.Furniture.KANAPA;
import static pl.axon.structure.generator.Furniture.KARTONY;
import static pl.axon.structure.generator.Furniture.KRZESLO;
import static pl.axon.structure.generator.Furniture.KRZESLO_BIUROWE;
import static pl.axon.structure.generator.Furniture.LAMPA;
import static pl.axon.structure.generator.Furniture.LAWKA;
import static pl.axon.structure.generator.Furniture.LODOWKA_DOMOWA;
import static pl.axon.structure.generator.Furniture.MASZYNA;
import static pl.axon.structure.generator.Furniture.PRALKA;
import static pl.axon.structure.generator.Furniture.REGAL_MAGAZYNOWY;
import static pl.axon.structure.generator.Furniture.SPIND;
import static pl.axon.structure.generator.Furniture.STOL;
import static pl.axon.structure.generator.Furniture.STOL_ODPRAW;
import static pl.axon.structure.generator.Furniture.TOKARKA;

/**
 * Zakład karny w Szarej Woli po buncie: sześciokąt za podwójnym murem, pawilony cel w gwiazdę od wieży
 * centralnej. Klawisze bronią się w śluzie, wieżach i wieży nadzoru, więźniowie trzymają pawilony, a herszt
 * siedzi w gabinecie naczelnika nad zdobytą zbrojownią. Pełne PvP, najlepszy loot w depozycie i zbrojowni.
 * <p>
 * Struktura ma {@code grunt: 6} (karcer i tunel ucieczki). Wysokości w kodzie liczone są od gruntu.
 * Środek sześciokąta to (64.5, 66.5), krawędzie płaskie na północy i południu.
 * <pre>
 *  z 0-13    dojazd, parking z wrakami Autosana i Nysy
 *  mur       zewnętrzny (h 59.4-61, y 1-7, drut na y 8), pas śmierci, wewnętrzny (h 53.6-55, y 1-5, kraty y 6),
 *            śluza x 56-73 / z 14-20 z wartownią, 4 wieże na narożnikach (34|95, 15|118), wyrwy po buncie
 *  z 22-41   administracja x 50-79: sala widzeń z szybą, archiwum, depozyt, zbrojownia; piętro: gabinet
 *            naczelnika, sekretariat, sala odpraw, pokój klawiszy
 *  z 42-58   łącznik do wieży centralnej x 59-70 / z 59-70 (3 kondygnacje i kabina nadzoru na y 16)
 *  pawilony  wschodni x 71-104, zachodni x 25-58 (z 58-70), południowy z 71-104 (x 58-70): 3 piętra cel
 *            z galeriami nad atrium, świetlica, prysznice
 *  NE / NW   stołówka z kuchnią x 80-97 / z 28-45, warsztaty (stolarnia, szwalnia) x 32-49 / z 28-45
 *  SE        spacerniak z boiskiem x 74-96 / z 76-100, klatki spacerowe x 98-103
 *  SW        izolatki x 30-50 / z 76-94, pod nimi karcer i tunel ucieczki na zachód za mur (wyjście x 8)
 * </pre>
 */
public final class PrisonStructure implements StructureDefinition {

    private static final int WIDTH = 130;
    private static final int DEPTH = 130;
    private static final int G = 6;
    private static final int HEIGHT = G + 26;

    private static final double CX = 64.5;
    private static final double CZ = 66.5;
    private static final double OUT_IN = 59.4;
    private static final double OUT = 61.0;
    private static final double IN_IN = 53.6;
    private static final double IN = 55.0;

    private static final int[] LEVELS = {0, 5, 10};
    private static final int ROOF = 15;

    @Override
    public String id() {
        return "zaklad-karny";
    }

    @Override
    public String displayName() {
        return "Zakład Karny w Szarej Woli";
    }

    @Override
    public String description() {
        return "Więzienie po buncie: podwójny mur z wieżami, śluza, wieża nadzoru i trzy pawilony cel z galeriami, "
                + "administracja z depozytem i zbrojownią, stołówka, warsztaty, spacerniak, karcer z tunelem ucieczki";
    }

    @Override
    public Blueprint build(Random random) {
        return new Builder(random).build();
    }

    private enum Wing { EAST, WEST, SOUTH }

    private static final class Builder {
        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;
        private final Palette grass;
        private final Palette rock;
        private final Palette concrete;
        private final Palette lino;
        private final Palette asphalt;
        private final Palette rubble;
        private final Palette tiles;
        /** Znaczniki NPC stawiane na końcu, żeby nie przesuwały losowania wystroju. */
        private final List<Runnable> residents = new ArrayList<>();

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            grass = new Palette(rnd).add("grass_block", 8).add("coarse_dirt", 4).add("dirt", 1).add("gravel", 1);
            rock = new Palette(rnd).add("stone", 40).add("andesite", 1).add("tuff", 1);
            concrete = new Palette(rnd).add("gray_concrete", 7).add("light_gray_concrete", 3).add("andesite", 1)
                    .add("cracked_stone_bricks", 1);
            lino = new Palette(rnd).add("polished_andesite", 4).add("light_gray_terracotta", 2).add("gray_terracotta", 1)
                    .add("white_terracotta", 1);
            asphalt = new Palette(rnd).add("gray_concrete", 8).add("andesite", 2).add("cobblestone", 1)
                    .add("black_concrete", 1);
            rubble = new Palette(rnd).add("cobblestone", 4).add("gravel", 3).add("cracked_stone_bricks", 2)
                    .add("andesite", 1);
            tiles = new Palette(rnd).add("white_terracotta", 4).add("white_concrete", 2).add("light_gray_terracotta", 1);
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            approach();
            walls();
            sluice();
            tower(34, 15);
            tower(95, 15);
            tower(34, 118);
            tower(95, 118);
            breaches();
            admin();
            connector();
            central();
            for (Wing w : Wing.values()) {
                wing(w);
            }
            canteen();
            workshops();
            yard();
            isolation();
            courtyard();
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

        private boolean isMarker(int x, int y, int z) {
            Blueprint.Pos p = new Blueprint.Pos(x, y + G, z);
            Blueprint.Pos below = new Blueprint.Pos(x, y + G - 1, z);
            return bp.spawnPoints().stream().anyMatch(s -> s.pos().equals(p) || s.pos().equals(below));
        }

        private boolean freeFloor(int x, int y, int z) {
            return bp.inBounds(x, y + G, z) && air(x, y, z) && air(x, y + 1, z)
                    && Weathering.isFullBlock(get(x, y - 1, z)) && !isMarker(x, y, z);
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

        /** Mebel z paczki na losowym wolnym polu przy ścianie (nie stawia, gdy brak miejsca). */
        private void propIn(int x1, int z1, int x2, int z2, int y, String carrier, String facing) {
            for (int k = 0; k < 200; k++) {
                int x = Math.min(x1, x2) + rnd.nextInt(Math.abs(x2 - x1) + 1);
                int z = Math.min(z1, z2) + rnd.nextInt(Math.abs(z2 - z1) + 1);
                if (freeFloor(x, y, z) && nextToWall(x, y, z) && (!Furniture.isTall(carrier) || air(x, y + 2, z))) {
                    prop(x, y, z, carrier, facing);
                    return;
                }
            }
        }

        private static String stairs(String mat, String facing) {
            return mat + "_stairs[facing=" + facing + ",half=bottom,shape=straight,waterlogged=false]";
        }

        private static String slab(String mat, String type) {
            return mat + "_slab[type=" + type + ",waterlogged=false]";
        }

        private static String hanging() {
            return "lantern[hanging=true,waterlogged=false]";
        }

        private static String ladder(String facing) {
            return "ladder[facing=" + facing + ",waterlogged=false]";
        }

        private void door(int x, int y, int z, String type, String facing, String hinge, boolean open) {
            String props = "facing=" + facing + ",hinge=" + hinge + ",open=" + open + ",powered=false";
            set(x, y, z, type + "[half=lower," + props + "]");
            set(x, y + 1, z, type + "[half=upper," + props + "]");
        }

        /** Krata albo pusta rama (wybita po buncie). */
        private String bars() {
            return chance(0.85) ? "iron_bars" : "air";
        }

        private String pane() {
            double v = rnd.nextDouble();
            return v < 0.45 ? "glass_pane" : v < 0.8 ? "air" : "iron_bars";
        }

        private void bed(int x, int y, int z, String facing) {
            f.bed(x, y, z, facing, pick("white", "light_gray", "gray"));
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

        /** Bieg schodów: {@code n} stopni w górę w stronę {@code dir}, trzy kratki luzu nad, podmurówka od base. */
        private void flight(int x, int y, int z, int n, String dir, int width, int base) {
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
                        fill(px, base, pz, px, py - 1, pz, "stone_bricks");
                    }
                    set(px, py, pz, stairs("stone_brick", dir));
                }
            }
        }

        /** Bryła: ściany na obrysie, posadzki na poziomach, dach z attyką. */
        private void box(int x1, int z1, int x2, int z2, int[] levels, int top) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    if (edge) {
                        set(x, 0, z, "stone_bricks");
                        fill(x, 1, z, x, top, z, concrete);
                        set(x, top + 1, z, slab("smooth_stone", "bottom"));
                    } else {
                        fill(x, 1, z, x, top - 1, z, "air");
                        for (int y : levels) {
                            set(x, y, z, lino.next());
                        }
                        set(x, top, z, "gray_concrete");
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

        private void wallX(int x1, int x2, int z, int y1, int y2) {
            fill(x1, y1, z, x2, y2, z, concrete);
        }

        private void wallZ(int x, int z1, int z2, int y1, int y2) {
            fill(x, y1, z1, x, y2, z2, concrete);
        }

        private void opening(int x1, int z1, int x2, int z2, int y) {
            fill(x1, y + 1, z1, x2, y + 2, z2, "air");
        }

        /** Odległość „sześciokątna” od środka (płaskie krawędzie na północy i południu). */
        private static double hex(int x, int z) {
            double dx = Math.abs(x - CX);
            double dz = Math.abs(z - CZ);
            return Math.max(dz / 0.866, dx + dz * 0.577);
        }

        // ------------------------------------------------------------------ teren, dojazd, mury

        private void terrain() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    fill(x, -G, z, x, -4, z, rock);
                    fill(x, -3, z, x, -1, z, "dirt");
                    double h = hex(x, z);
                    set(x, 0, z, h < IN_IN ? grass.next() : h < OUT ? (chance(0.8) ? "gravel" : "coarse_dirt")
                            : (chance(0.9) ? "grass_block" : "coarse_dirt"));
                    if (h > OUT + 1 && chance(0.05)) {
                        set(x, 1, z, chance(0.8) ? "short_grass" : "fern");
                    }
                }
            }
        }

        private void approach() {
            for (int x = 60; x <= 69; x++) {
                for (int z = 0; z <= 14; z++) {
                    set(x, 0, z, asphalt.next());
                }
            }
            for (int x = 40; x <= 88; x++) {
                for (int z = 2; z <= 10; z++) {
                    if (x < 60 || x > 69) {
                        set(x, 0, z, asphalt.next());
                    }
                }
            }
            for (int x = 42; x <= 56; x += 3) {
                set(x, 0, 2, "white_concrete");
                set(x, 0, 3, "white_concrete");
            }
            vehicle(49, 1, 7, true, "wrak_autosan");
            vehicle(80, 1, 6, true, "wrak_nysa");
            for (int x : new int[]{59, 70}) {
                fill(x, 1, 1, x, 4, 1, "iron_bars");
                set(x, 5, 1, "redstone_lamp[lit=true]");
            }
            bp.sign(58, 1 + G, 2, "spruce_sign[rotation=8,waterlogged=false]",
                    "ZAKŁAD KARNY", "w Szarej Woli", "", "Wstęp wzbroniony");
            bp.sign(71, 1 + G, 2, "spruce_sign[rotation=8,waterlogged=false]",
                    "UWAGA!", "Teren strzeżony", "Broń palna", "w użyciu");
        }

        private void walls() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    double h = hex(x, z);
                    if (h >= OUT_IN && h < OUT) {
                        set(x, 0, z, "stone_bricks");
                        fill(x, 1, z, x, 7, z, concrete);
                        set(x, 8, z, (x + z) % 3 == 0 ? "cobweb" : "iron_bars");
                    } else if (h >= IN_IN && h < IN) {
                        set(x, 0, z, "stone_bricks");
                        fill(x, 1, z, x, 5, z, concrete);
                        set(x, 6, z, "iron_bars");
                    } else if (h >= IN && h < OUT_IN && chance(0.025)) {
                        set(x, 1, z, "cobweb");
                    }
                }
            }
            // latarnie w pasie śmierci
            for (int x = 0; x < WIDTH; x += 1) {
                for (int z = 0; z < DEPTH; z += 1) {
                    double h = hex(x, z);
                    if (Math.abs(h - 57.2) < 0.45 && Math.floorMod(x * 7 + z * 13, 23) == 0) {
                        fill(x, 1, z, x, 3, z, "iron_bars");
                        set(x, 4, z, "redstone_lamp[lit=" + chance(0.5) + "]");
                    }
                }
            }
        }

        /** Śluza przy bramie: dwie bramy z kratą, wartownia z okienkiem i magazynek, drzwi do pasa śmierci. */
        private void sluice() {
            fill(62, 1, 14, 67, 3, 15, "air");
            fill(62, 1, 19, 67, 3, 20, "air");
            fill(56, 1, 16, 56, 6, 18, concrete);
            fill(73, 1, 16, 73, 6, 18, concrete);
            fill(57, 1, 16, 72, 6, 18, "air");
            fill(56, 0, 14, 73, 0, 20, "polished_andesite");
            fill(56, 7, 14, 73, 7, 20, "gray_concrete");
            fill(61, 1, 16, 61, 3, 18, "iron_bars");
            fill(68, 1, 16, 68, 3, 18, "iron_bars");
            fill(61, 4, 16, 61, 6, 18, concrete);
            fill(68, 4, 16, 68, 6, 18, concrete);
            fill(62, 3, 15, 67, 3, 15, "iron_bars");
            fill(62, 3, 19, 67, 3, 19, "iron_bars");
            door(61, 1, 17, "iron_door", "west", "left", true);
            door(68, 1, 17, "iron_door", "east", "left", true);
            door(56, 1, 17, "iron_door", "west", "left", true);
            door(73, 1, 17, "iron_door", "east", "left", true);
            // wartownia zachodnia: pulpit z monitorami, łóżko klawisza
            for (int z = 16; z <= 17; z++) {
                set(57, 1, z, slab("smooth_stone", "top"));
                set(57, 2, z, "black_stained_glass");
            }
            set(57, 3, 16, "redstone_lamp[lit=true]");
            prop(59, 1, 16, KRZESLO_BIUROWE, "west");
            bed(58, 1, 18, "west");
            set(59, 6, 17, hanging());
            // magazynek wschodni
            crate(72, 1, 16, "west", "zaplecze");
            prop(72, 1, 18, SPIND, "west");
            set(70, 6, 17, hanging());
            set(64, 6, 17, hanging());
            sign(64, 5, 13, "north", "ZAKŁAD KARNY", "W SZAREJ WOLI", "", "");
            sign(65, 5, 13, "north", "Widzenia", "wt. i czw.", "10:00-14:00", "");
        }

        /** Wieża strażnicza na narożniku muru: drabina w trzonie, kabina y 11 z pryczą i reflektorem. */
        private void tower(int cx, int cz) {
            boolean north = cz < CZ;
            int x1 = cx - 2;
            int x2 = cx + 2;
            int z1 = cz - 2;
            int z2 = cz + 2;
            fill(x1, 1, z1, x2, 15, z2, "air");
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    set(x, 0, z, "stone_bricks");
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    boolean corner = (x == x1 || x == x2) && (z == z1 || z == z2);
                    if (corner) {
                        fill(x, 1, z, x, 13, z, "stone_bricks");
                    } else if (edge) {
                        fill(x, 1, z, x, 9, z, concrete);
                        set(x, 11, z, concrete.next());
                    }
                    set(x, 10, z, "gray_concrete");
                    set(x, 14, z, "gray_concrete");
                }
            }
            for (int x = x1 + 1; x < x2; x++) {
                set(x, 12, z1, "iron_bars");
                set(x, 12, z2, "iron_bars");
            }
            for (int z = z1 + 1; z < z2; z++) {
                set(x1, 12, z, "iron_bars");
                set(x2, 12, z, "iron_bars");
            }
            int in = north ? 1 : -1;
            int lz = cz - in;
            String lf = north ? "south" : "north";
            for (int y = 1; y <= 11; y++) {
                set(cx, y, lz, ladder(lf));
            }
            door(cx, 1, cz + 2 * in, "iron_door", north ? "north" : "south", "left", true);
            set(cx, 13, cz, hanging());
            set(cx, 9, cz, hanging());
            set(x1, 15, z1, "redstone_lamp[lit=true]");
            set(x2, 15, z2, "redstone_lamp[lit=false]");
            bed(cx - 1, 11, cz + in, "east");
            crate(cx + 1, 11, cz - in, north ? "south" : "north", "wieze-wartownicze");
        }

        /** Wyrwy po buncie: w murze zewnętrznym na wschodzie, w wewnętrznym na zachodzie i w kracie nad bramą. */
        private void breaches() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    double h = hex(x, z);
                    boolean outer = h >= OUT_IN && h < OUT && x > 110 && z >= 70 && z <= 72;
                    boolean inner = h >= IN_IN && h < IN && x < 40 && z >= 96 && z <= 98;
                    if (outer || inner) {
                        fill(x, 1, z, x, 8, z, "air");
                        set(x, 0, z, rubble.next());
                        if (chance(0.5)) {
                            set(x, 1, z, "cobblestone_slab[type=bottom,waterlogged=false]");
                        }
                    }
                }
            }
            for (int[] p : new int[][]{{123, 68}, {125, 74}, {118, 73}, {25, 95}, {28, 100}, {22, 99}}) {
                if (air(p[0], 1, p[1])) {
                    set(p[0], 1, p[1], rubble.next());
                }
            }
        }

        // ------------------------------------------------------------------ administracja i łącznik

        private void admin() {
            int x1 = 50;
            int z1 = 22;
            int x2 = 79;
            int z2 = 41;
            box(x1, z1, x2, z2, new int[]{0, 5}, 10);
            for (int y : new int[]{0, 5}) {
                wallZ(61, z1 + 1, z2 - 1, y + 1, y + 4);
                wallZ(68, z1 + 1, z2 - 1, y + 1, y + 4);
                wallX(x1 + 1, 60, 32, y + 1, y + 4);
                wallX(69, x2 - 1, 32, y + 1, y + 4);
                set(64, y + 4, 28, hanging());
                set(64, y + 4, 37, hanging());
            }
            // wejście i przejście do łącznika
            door(64, 1, z1, "iron_door", "south", "left", true);
            door(65, 1, z1, "iron_door", "south", "right", true);
            opening(63, z2, 66, z2, 0);
            sign(63, 3, z1 - 1, "north", "ADMINISTRACJA", "", "Wejście dla", "interesantów");
            // schody na piętro w korytarzu
            flight(62, 1, 30, 5, "south", 2, 1);
            // parter zachód: sala widzeń z szybą i archiwum
            opening(61, 25, 61, 25, 0);
            opening(61, 29, 61, 29, 0);
            for (int x = 51; x <= 60; x++) {
                set(x, 1, 27, slab("smooth_stone", "top"));
                fill(x, 2, 27, x, 3, 27, x % 3 == 0 ? "air" : "glass_pane");
                set(x, 4, 27, "light_gray_concrete");
            }
            for (int x = 52; x <= 59; x += 2) {
                prop(x, 1, 26, KRZESLO, "south");
                prop(x, 1, 28, KRZESLO, "north");
            }
            sign(60, 3, 24, "south", "SALA WIDZEŃ", "", "Rozmowy przez", "telefon");
            opening(61, 36, 61, 36, 0);
            for (int x = 52; x <= 59; x += 2) {
                f.bookshelf(x, 1, 34, x, 38, 3, "east");
            }
            crate(53, 1, 40, "north", "sztab");
            f.traces(51, 33, 60, 40, 1, 0, 3);
            // parter wschód: depozyt i zbrojownia
            opening(68, 25, 68, 25, 0);
            for (int x = 69; x <= 77; x++) {
                set(x, 1, 27, slab("smooth_stone", "top"));
                set(x, 2, 27, x == 73 ? "air" : "iron_bars");
                set(x, 3, 27, "iron_bars");
            }
            for (int x = 70; x <= 77; x++) {
                fill(x, 1, 23, x, 2, 23, "iron_block");
            }
            crate(74, 1, 24, "north", "skarbiec");
            crate(71, 1, 25, "north", "dyrekcja");
            sign(70, 3, 28, "south", "DEPOZYT", "", "Rzeczy osadzonych", "");
            door(68, 1, 36, "iron_door", "east", "left", true);
            for (int x = 70; x <= 77; x += 2) {
                prop(x, 1, 33, REGAL_MAGAZYNOWY, "south");
            }
            prop(78, 1, 37, SPIND, "west");
            prop(78, 1, 39, SPIND, "west");
            prop(70, 1, 40, AMUNICJA, "north");
            crate(72, 1, 36, "south", "zbrojownia");
            crate(75, 1, 38, "north", "zbrojownia");
            crate(77, 1, 35, "west", "zbrojownia");
            crate(73, 1, 40, "north", "magazyn-broni");
            sign(69, 3, 35, "east", "ZBROJOWNIA", "", "Tylko dla", "funkcjonariuszy");
            // piętro: gabinet naczelnika, sekretariat, sala odpraw, pokój klawiszy
            opening(68, 25, 68, 25, 5);
            opening(68, 36, 68, 36, 5);
            opening(61, 25, 61, 25, 5);
            opening(61, 36, 61, 36, 5);
            fill(71, 6, 29, 74, 6, 29, slab("dark_oak", "top"));
            prop(72, 6, 30, FOTEL, "north");
            prop(76, 6, 30, KANAPA, "north");
            set(70, 6, 24, "lectern[facing=south,has_book=false,powered=false]");
            f.bed(76, 6, 24, "east", "red");
            f.bookshelf(69, 6, 31, 69, 31, 3, "east");
            crate(78, 6, 28, "west", "dyrekcja");
            sign(69, 8, 26, "east", "NACZELNIK", "", "", "");
            for (int x = 70; x <= 76; x += 3) {
                fill(x, 6, 35, x + 1, 6, 35, slab("spruce", "top"));
                prop(x, 6, 36, KRZESLO_BIUROWE, "north");
            }
            crate(77, 6, 39, "north", "sztab");
            prop(55, 6, 27, STOL_ODPRAW, "south");
            prop(57, 6, 27, STOL_ODPRAW, "south");
            for (int x = 54; x <= 58; x += 2) {
                prop(x, 6, 25, KRZESLO, "south");
                prop(x, 6, 29, KRZESLO, "north");
            }
            bed(52, 6, 34, "west");
            bed(52, 6, 37, "west");
            prop(58, 6, 40, SPIND, "north");
            prop(60, 6, 40, SPIND, "north");
            crate(56, 6, 34, "south", "izba-chorych");
            f.graffiti(x1, z1, x2, z1, 1, "BUNT", "84");
            f.traces(62, 23, 67, 40, 1, 2, 2);
            f.traces(69, 33, 78, 40, 6, 1, 1);
        }

        private void connector() {
            for (int z = 42; z <= 58; z++) {
                set(61, 0, z, "stone_bricks");
                set(68, 0, z, "stone_bricks");
                fill(61, 1, z, 61, 4, z, concrete);
                fill(68, 1, z, 68, 4, z, concrete);
                fill(62, 0, z, 67, 0, z, lino);
                fill(62, 1, z, 67, 4, z, "air");
                fill(61, 5, z, 68, 5, z, "gray_concrete");
                if (z % 4 == 0) {
                    set(61, 2, z, "iron_bars");
                    set(68, 2, z, "iron_bars");
                }
            }
            fill(62, 1, 50, 67, 3, 50, "iron_bars");
            door(64, 1, 50, "iron_door", "south", "left", true);
            door(65, 1, 50, "iron_door", "south", "right", true);
            set(64, 4, 46, hanging());
            set(65, 4, 54, hanging());
            f.traces(62, 42, 67, 58, 1, 2, 1);
        }

        // ------------------------------------------------------------------ wieża centralna i pawilony

        private void central() {
            int x1 = 59;
            int z1 = 59;
            int x2 = 70;
            int z2 = 70;
            box(x1, z1, x2, z2, LEVELS, ROOF);
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                    set(x, ROOF + 1, z, edge ? concrete.next() : "air");
                    if (edge) {
                        set(x, ROOF + 2, z, pane());
                        set(x, ROOF + 3, z, pane());
                    } else {
                        fill(x, ROOF + 2, z, x, ROOF + 3, z, "air");
                    }
                    set(x, ROOF + 4, z, "gray_concrete");
                }
            }
            for (int y = 1; y <= ROOF + 1; y++) {
                set(60, y, 60, ladder("east"));
            }
            // przejścia do pawilonów na każdym poziomie i do łącznika na parterze
            for (int y : LEVELS) {
                opening(70, 63, 70, 65, y);
                opening(59, 63, 59, 65, y);
                opening(63, 70, 65, 70, y);
                set(66, y + 4, 66, hanging());
            }
            opening(63, 59, 66, 59, 0);
            // dyżurka na parterze
            for (int z = 62; z <= 67; z++) {
                set(61, 1, z, slab("smooth_stone", "top"));
                if (z % 2 == 0) {
                    set(61, 2, z, "black_stained_glass");
                }
            }
            prop(62, 1, 64, KRZESLO_BIUROWE, "west");
            crate(69, 1, 61, "west", "sztab");
            // poziom 1: kwatera klawisza
            bed(68, 6, 61, "south");
            prop(60, 6, 68, SPIND, "east");
            prop(60, 6, 66, SPIND, "east");
            // kabina nadzoru
            for (int x = 62; x <= 67; x++) {
                set(x, ROOF + 1, 61, slab("smooth_stone", "top"));
                set(x, ROOF + 2, 61, x % 2 == 0 ? "black_stained_glass" : "lever[face=floor,facing=south,powered=false]");
            }
            prop(64, ROOF + 1, 62, KRZESLO_BIUROWE, "north");
            crate(68, ROOF + 1, 68, "north", "wieza-lotow");
            set(64, ROOF + 3, 65, hanging());
            f.traces(60, 60, 69, 69, 1, 2, 2);
        }

        private int wx(Wing w, int u, int v) {
            return switch (w) {
                case EAST -> 71 + u;
                case WEST -> 58 - u;
                case SOUTH -> 58 + v;
            };
        }

        private int wz(Wing w, int u, int v) {
            return switch (w) {
                case EAST, WEST -> 58 + v;
                case SOUTH -> 71 + u;
            };
        }

        /** Kierunek lokalny ("u+", "u-", "v+", "v-") w świecie. */
        private static String wf(Wing w, String local) {
            return switch (w) {
                case EAST -> switch (local) {
                    case "u+" -> "east";
                    case "u-" -> "west";
                    case "v+" -> "south";
                    default -> "north";
                };
                case WEST -> switch (local) {
                    case "u+" -> "west";
                    case "u-" -> "east";
                    case "v+" -> "south";
                    default -> "north";
                };
                case SOUTH -> switch (local) {
                    case "u+" -> "south";
                    case "u-" -> "north";
                    case "v+" -> "east";
                    default -> "west";
                };
            };
        }

        private void ws(Wing w, int u, int y, int v, String state) {
            set(wx(w, u, v), y, wz(w, u, v), state);
        }

        private void wfill(Wing w, int u1, int y1, int v1, int u2, int y2, int v2, Palette p) {
            for (int u = Math.min(u1, u2); u <= Math.max(u1, u2); u++) {
                for (int v = Math.min(v1, v2); v <= Math.max(v1, v2); v++) {
                    for (int y = y1; y <= y2; y++) {
                        ws(w, u, y, v, p.next());
                    }
                }
            }
        }

        private void wfill(Wing w, int u1, int y1, int v1, int u2, int y2, int v2, String s) {
            for (int u = Math.min(u1, u2); u <= Math.max(u1, u2); u++) {
                for (int v = Math.min(v1, v2); v <= Math.max(v1, v2); v++) {
                    for (int y = y1; y <= y2; y++) {
                        ws(w, u, y, v, s);
                    }
                }
            }
        }

        private void wdoor(Wing w, int u, int y, int v, String face, boolean open) {
            door(wx(w, u, v), y, wz(w, u, v), "iron_door", face, "left", open);
        }

        /**
         * Pawilon cel (lokalnie: u od wieży na zewnątrz 0-33, v w poprzek 0-12). Cele po 6 w rzędzie na każdym z 3
         * pięter, galerie nad atrium (v 5 i 7, pustka v 6), na końcu świetlica, prysznice i schody.
         */
        private void wing(Wing w) {
            // bryła
            for (int u = 0; u <= 33; u++) {
                for (int v = 0; v <= 12; v++) {
                    boolean edge = v == 0 || v == 12 || u == 33;
                    if (edge) {
                        ws(w, u, 0, v, "stone_bricks");
                        wfill(w, u, 1, v, u, ROOF - 1, v, concrete);
                    } else {
                        wfill(w, u, 1, v, u, ROOF - 1, v, "air");
                        ws(w, u, 0, v, lino.next());
                        boolean voidCell = v == 6 && u <= 24 && u != 12;
                        for (int y : new int[]{5, 10}) {
                            ws(w, u, y, v, voidCell ? "air" : lino.next());
                        }
                    }
                    ws(w, u, ROOF, v, "gray_concrete");
                    if (edge) {
                        ws(w, u, ROOF + 1, v, slab("smooth_stone", "bottom"));
                    }
                }
            }
            // cele
            for (int y : LEVELS) {
                for (int row = 0; row < 2; row++) {
                    int back = row == 0 ? 0 : 12;
                    int front = row == 0 ? 4 : 8;
                    int in = row == 0 ? 1 : -1;
                    String toFront = row == 0 ? "v+" : "v-";
                    String toBack = row == 0 ? "v-" : "v+";
                    wfill(w, 0, y + 1, front, 24, y + 4, front, concrete);
                    wfill(w, 24, y + 1, back + in, 24, y + 4, front - in, concrete);
                    for (int c = 0; c < 6; c++) {
                        int u0 = c * 4;
                        wfill(w, u0, y + 1, back + in, u0, y + 4, front - in, concrete);
                        ws(w, u0 + 2, y + 3, back, "iron_bars");
                        ws(w, u0 + 1, y + 1, front, "iron_bars");
                        ws(w, u0 + 1, y + 2, front, "iron_bars");
                        ws(w, u0 + 1, y + 3, front, "iron_bars");
                        ws(w, u0 + 3, y + 1, front, "iron_bars");
                        ws(w, u0 + 3, y + 2, front, "iron_bars");
                        ws(w, u0 + 3, y + 3, front, "iron_bars");
                        boolean open = chance(0.75);
                        wdoor(w, u0 + 2, y + 1, front, wf(w, toFront), open);
                        ws(w, u0 + 2, y + 3, front, "iron_bars");
                        // wnętrze: prycza (łóżko), kibel, stołek albo skrzynia
                        int bv = back + in;
                        bed(wx(w, u0 + 1, bv), y + 1, wz(w, u0 + 1, bv), wf(w, "u+"));
                        set(wx(w, u0 + 3, bv), y + 1, wz(w, u0 + 3, bv),
                                "end_portal_frame[eye=false,facing=" + wf(w, toFront) + "]");
                        int sv = back + 3 * in;
                        if (open && chance(0.35)) {
                            crate(wx(w, u0 + 1, sv), y + 1, wz(w, u0 + 1, sv), wf(w, toBack), "parter");
                        } else if (chance(0.6)) {
                            prop(wx(w, u0 + 1, sv), y + 1, wz(w, u0 + 1, sv), KRZESLO, wf(w, toBack));
                        }
                        if (chance(0.3)) {
                            int gv = back + 2 * in;
                            ws(w, u0 + 3, y + 1, gv, chance(0.5) ? "white_carpet" : "brown_carpet");
                        }
                    }
                }
                // galerie: poręcz nad pustką, kładka na u 12
                if (y > 0) {
                    for (int u = 0; u <= 24; u++) {
                        if (u != 12) {
                            ws(w, u, y + 1, 6, "iron_bars");
                        }
                    }
                }
                ws(w, 8, y + 4, 6, hanging());
                ws(w, 18, y + 4, 6, hanging());
            }
            // koniec pawilonu: ściany pokoi, drzwi, schody
            for (int y : LEVELS) {
                wfill(w, 25, y + 1, 4, 32, y + 4, 4, concrete);
                wfill(w, 25, y + 1, 8, 32, y + 4, 8, concrete);
                ws(w, 32, y + 1, 4, "air");
                ws(w, 32, y + 2, 4, "air");
                ws(w, 32, y + 1, 8, "air");
                ws(w, 32, y + 2, 8, "air");
                ws(w, 28, y + 4, 2, hanging());
                ws(w, 28, y + 4, 10, hanging());
                for (int u = 27; u <= 31; u += 2) {
                    ws(w, u, y + 3, 0, "iron_bars");
                    ws(w, u, y + 3, 12, "iron_bars");
                }
            }
            String up = wf(w, "u+");
            String down = wf(w, "u-");
            flightW(w, 26, 1, 5, up);
            flightW(w, 30, 6, 7, down);
            ws(w, 30, 9, 6, hanging());
            // parter: świetlica (v 1-3) i prysznice (v 9-11)
            String toAtrium = wf(w, "v+");
            for (int u = 26; u <= 30; u += 2) {
                prop(wx(w, u, 3), 1, wz(w, u, 3), LAWKA, wf(w, "v-"));
            }
            ws(w, 28, 1, 1, "black_concrete");
            ws(w, 28, 2, 1, "black_stained_glass");
            prop(wx(w, 31, 1), 1, wz(w, 31, 1), STOL, toAtrium);
            prop(wx(w, 25, 2), 1, wz(w, 25, 2), KRZESLO, wf(w, "u+"));
            crate(wx(w, 32, 1), 1, wz(w, 32, 1), toAtrium, "zaplecze");
            for (int u = 25; u <= 32; u++) {
                for (int v = 9; v <= 11; v++) {
                    ws(w, u, 0, v, tiles.next());
                }
                if (u % 2 == 1) {
                    ws(w, u, 3, 11, "lightning_rod[facing=down,powered=false,waterlogged=false]");
                }
            }
            ws(w, 26, 1, 9, "water_cauldron[level=1]");
            crate(wx(w, 31, 9), 1, wz(w, 31, 9), wf(w, "v-"), "toalety");
            // piętra na końcu: pralnia i biblioteka
            prop(wx(w, 26, 9), 6, wz(w, 26, 9), PRALKA, wf(w, "v-"));
            prop(wx(w, 28, 9), 6, wz(w, 28, 9), PRALKA, wf(w, "v-"));
            for (int u = 26; u <= 30; u += 2) {
                ws(w, u, 6, 1, "bookshelf");
                ws(w, u, 7, 1, "bookshelf");
            }
            crate(wx(w, 31, 2), 6, wz(w, 31, 2), toAtrium, "parter");
            crate(wx(w, 30, 10), 11, wz(w, 30, 10), wf(w, "v-"), "parter");
            // ślady buntu: ognisko w beczce, barykady z kartonów, krew
            ws(w, 16, 1, 6, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
            ws(w, 15, 1, 6, "cauldron");
            prop(wx(w, 4, 6), 1, wz(w, 4, 6), KARTONY, up);
            prop(wx(w, 21, 7), 1, wz(w, 21, 7), STOL, up);
            int ax1 = Math.min(wx(w, 0, 5), wx(w, 24, 7));
            int ax2 = Math.max(wx(w, 0, 5), wx(w, 24, 7));
            int az1 = Math.min(wz(w, 0, 5), wz(w, 24, 7));
            int az2 = Math.max(wz(w, 0, 5), wz(w, 24, 7));
            f.traces(ax1, az1, ax2, az2, 1, 3, 2);
            f.traces(ax1, az1, ax2, az2, 6, 2, 0);
            f.traces(ax1, az1, ax2, az2, 11, 2, 0);
        }

        /** Bieg 5 stopni w pawilonie, na v, od u0 (posadzka y0 - 1) w stronę {@code dir} w świecie. */
        private void flightW(Wing w, int u0, int y, int v, String dir) {
            flight(wx(w, u0, v), y, wz(w, u0, v), 5, dir, 1, y);
        }

        // ------------------------------------------------------------------ stołówka, warsztaty, spacerniak

        private void canteen() {
            box(80, 28, 97, 45, new int[]{0}, 6);
            door(88, 1, 28, "iron_door", "north", "left", true);
            door(89, 1, 28, "iron_door", "north", "right", true);
            door(87, 1, 45, "iron_door", "south", "left", true);
            sign(87, 4, 27, "north", "STOŁÓWKA", "", "", "");
            wallX(81, 96, 38, 1, 5);
            for (int x = 84; x <= 92; x++) {
                set(x, 1, 38, slab("smooth_stone", "top"));
                fill(x, 2, 38, x, 3, 38, "air");
            }
            opening(94, 38, 94, 38, 0);
            for (int z : new int[]{31, 35}) {
                for (int x = 83; x <= 94; x++) {
                    set(x, 1, z, slab("smooth_stone", "top"));
                }
                for (int x = 83; x <= 94; x += 3) {
                    prop(x, 1, z - 1, LAWKA, "south");
                    prop(x, 1, z + 1, LAWKA, "north");
                }
            }
            for (int x = 84; x <= 93; x += 3) {
                set(x, 5, 33, hanging());
            }
            // kuchnia
            for (int x = 89; x <= 95; x += 2) {
                f.stove(x, 1, 44, "north");
            }
            set(91, 1, 40, "water_cauldron[level=3]");
            set(93, 1, 40, "water_cauldron[level=2]");
            prop(96, 1, 41, LODOWKA_DOMOWA, "west");
            prop(87, 1, 39, GARNEK, "south");
            f.sink(96, 1, 43, "east");
            crate(89, 1, 39, "south", "lada");
            crate(95, 1, 39, "south", "lada");
            set(91, 5, 42, hanging());
            // spiżarnia z posłaniem kucharza
            wallZ(86, 39, 44, 1, 5);
            opening(86, 41, 86, 41, 0);
            bed(83, 1, 40, "west");
            prop(81, 1, 43, REGAL_MAGAZYNOWY, "east");
            prop(84, 1, 44, KARTONY, "north");
            crate(85, 1, 43, "west", "lodowki");
            set(83, 5, 42, hanging());
            f.traces(81, 29, 96, 37, 1, 2, 1);
        }

        private void workshops() {
            box(32, 28, 49, 45, new int[]{0}, 6);
            door(36, 1, 28, "iron_door", "north", "left", true);
            door(37, 1, 28, "iron_door", "north", "right", true);
            door(44, 1, 28, "iron_door", "north", "left", true);
            door(45, 1, 28, "iron_door", "north", "right", true);
            sign(40, 4, 27, "north", "WARSZTATY", "", "Stolarnia", "Szwalnia");
            wallZ(40, 29, 44, 1, 5);
            opening(40, 36, 40, 37, 0);
            // stolarnia
            set(33, 1, 30, "crafting_table");
            set(34, 1, 30, "stonecutter[facing=south]");
            set(35, 1, 30, "crafting_table");
            prop(37, 1, 30, TOKARKA, "south");
            prop(33, 1, 43, MASZYNA, "north");
            for (int z = 34; z <= 40; z += 3) {
                fill(36, 1, z, 38, 1, z, "spruce_planks");
                set(37, 2, z, slab("spruce", "bottom"));
            }
            crate(39, 1, 44, "north", "klepisko");
            set(36, 5, 37, hanging());
            // szwalnia
            for (int z = 30; z <= 42; z += 4) {
                for (int x = 42; x <= 46; x += 2) {
                    set(x, 1, z, "loom[facing=south]");
                    prop(x, 1, z + 1, KRZESLO, "north");
                }
            }
            fill(48, 1, 30, 48, 2, 33, "white_wool");
            crate(48, 1, 43, "west", "klepisko");
            set(44, 5, 37, hanging());
            f.traces(41, 29, 48, 44, 1, 1, 2);
        }

        private void yard() {
            for (int x = 74; x <= 96; x++) {
                for (int z = 76; z <= 100; z++) {
                    boolean line = x == 75 || x == 95 || z == 77 || z == 99 || z == 88;
                    set(x, 0, z, line ? "white_concrete" : asphalt.next());
                    boolean edge = x == 74 || x == 96 || z == 76 || z == 100;
                    boolean gap = (x == 74 && z >= 86 && z <= 88) || (z == 76 && x >= 84 && x <= 86)
                            || (x == 96 && z >= 92 && z <= 93);
                    if (edge && !gap) {
                        fill(x, 1, z, x, 3, z, "iron_bars");
                    }
                }
            }
            for (int z : new int[]{78, 98}) {
                fill(85, 1, z, 85, 4, z, "iron_bars");
                int b = z == 78 ? z - 0 : z;
                fill(84, 5, b, 86, 6, b, "white_concrete");
                set(85, 5, z == 78 ? z + 1 : z - 1,
                        "iron_trapdoor[facing=" + (z == 78 ? "south" : "north") + ",half=top,open=false,powered=false,waterlogged=false]");
            }
            prop(77, 1, 90, LAWKA, "east");
            prop(77, 1, 84, LAWKA, "east");
            set(93, 1, 82, "anvil[facing=north]");
            crate(94, 1, 96, "west", "plac");
            crate(76, 1, 97, "east", "plac");
            // klatki spacerowe
            for (int z0 : new int[]{76, 81, 86}) {
                for (int x = 98; x <= 103; x++) {
                    for (int z = z0; z <= z0 + 4; z++) {
                        boolean edge = x == 98 || x == 103 || z == z0 || z == z0 + 4;
                        set(x, 0, z, "gray_concrete");
                        if (edge) {
                            fill(x, 1, z, x, 3, z, "iron_bars");
                        }
                        set(x, 4, z, "iron_bars");
                    }
                }
                fill(98, 1, z0 + 2, 98, 2, z0 + 2, "air");
            }
        }

        // ------------------------------------------------------------------ izolatki, karcer, tunel

        private void isolation() {
            int x1 = 30;
            int z1 = 76;
            int x2 = 50;
            int z2 = 94;
            box(x1, z1, x2, z2, new int[]{0}, 5);
            door(x2, 1, 85, "iron_door", "east", "left", true);
            sign(x2 + 1, 3, 84, "east", "IZOLATKI", "", "Oddział", "zamknięty");
            wallX(x1 + 1, x2 - 1, 83, 1, 4);
            wallX(x1 + 1, x2 - 1, 87, 1, 4);
            for (int x = 34; x <= 46; x += 4) {
                wallZ(x, z1 + 1, 82, 1, 4);
                wallZ(x, 88, z2 - 1, 1, 4);
            }
            for (int x0 = 30; x0 <= 46; x0 += 4) {
                int mx = x0 + 2;
                boolean openN = chance(0.7);
                boolean openS = chance(0.7);
                door(mx, 1, 83, "iron_door", "south", "left", openN);
                door(mx, 1, 87, "iron_door", "north", "left", openS);
                bed(x0 + 1, 1, 77, "east");
                bed(x0 + 1, 1, 93, "east");
                set(x0 + 3, 1, 78, "end_portal_frame[eye=false,facing=south]");
                if (openN && chance(0.4)) {
                    crate(x0 + 1, 1, 81, "south", "parter");
                }
                set(mx, 3, z1, "iron_bars");
                set(mx, 3, z2, "iron_bars");
            }
            set(40, 4, 85, hanging());
            // karcer pod izolatkami
            fill(x1, -6, z1, x2, -1, z2, "stone_bricks");
            fill(x1 + 1, -4, z1 + 1, x2 - 1, -1, z2 - 1, "air");
            fill(x1 + 1, -5, z1 + 1, x2 - 1, -5, z2 - 1, "polished_andesite");
            flight(36, -4, 85, 5, "east", 2, -4);
            fill(x1 + 1, -4, 82, x2 - 1, -1, 82, "stone_bricks");
            fill(x1 + 1, -4, 88, x2 - 1, -1, 88, "stone_bricks");
            for (int x = 34; x <= 46; x += 4) {
                fill(x, -4, z1 + 1, x, -1, 81, "stone_bricks");
                fill(x, -4, 89, x, -1, z2 - 1, "stone_bricks");
            }
            for (int x0 = 30; x0 <= 46; x0 += 4) {
                door(x0 + 2, -4, 82, "iron_door", "south", "left", true);
                door(x0 + 2, -4, 88, "iron_door", "north", "left", x0 != 30);
                set(x0 + 1, -4, 78, "chain[axis=y,waterlogged=false]");
            }
            crate(43, -4, 78, "south", "piwnica");
            crate(47, -4, 92, "north", "piwnica");
            set(40, -1, 85, hanging());
            set(33, -1, 85, hanging());
            // tunel ucieczki: z celi karceru (x 31-33) pod oba mury na zachód
            fill(31, -4, 79, 33, -3, 81, "air");
            fill(30, -4, 80, 30, -3, 80, "air");
            for (int x = 8; x <= 29; x++) {
                fill(x, -4, 80, x, -3, 80, "air");
                set(x, -5, 80, chance(0.7) ? "dirt" : "gravel");
                if (x % 4 == 0) {
                    set(x, -2, 80, "oak_planks");
                    set(x, -2, 79, "oak_planks");
                    set(x, -2, 81, "oak_planks");
                }
                if (x % 8 == 2) {
                    set(x, -3, 79, "torch");
                }
            }
            set(31, -4, 79, "gravel");
            for (int y = -4; y <= 0; y++) {
                set(7, y, 80, ladder("east"));
                set(6, y, 80, "dirt");
            }
            fill(7, -2, 79, 7, 0, 79, "dirt");
            fill(7, -2, 81, 7, 0, 81, "dirt");
            set(7, 1, 80, "air");
            set(6, 1, 80, "sweet_berry_bush[age=2]");
            set(7, 1, 79, "sweet_berry_bush[age=1]");
            set(8, 1, 81, "short_grass");
            f.traces(x1 + 1, z1 + 1, x2 - 1, z2 - 1, -4, 2, 1);
        }

        // ------------------------------------------------------------------ dziedziniec

        private void courtyard() {
            // plac apelowy przed administracją
            for (int x = 36; x <= 93; x++) {
                for (int z = 21; z <= 26; z++) {
                    if (hex(x, z) < IN_IN - 0.5 && air(x, 1, z)) {
                        set(x, 0, z, asphalt.next());
                    }
                }
            }
            // ścieżki z placu na dziedziniec
            int[][] paths = {{47, 27, 49, 75}, {80, 46, 82, 74}, {50, 71, 57, 74}, {71, 71, 73, 76}, {58, 105, 70, 108}};
            for (int[] p : paths) {
                for (int x = p[0]; x <= p[2]; x++) {
                    for (int z = p[1]; z <= p[3]; z++) {
                        if (air(x, 1, z) && hex(x, z) < IN_IN && get(x, 0, z).endsWith("grass_block")
                                || air(x, 1, z) && hex(x, z) < IN_IN && get(x, 0, z).endsWith("coarse_dirt")) {
                            set(x, 0, z, asphalt.next());
                        }
                    }
                }
            }
            vehicle(108, 1, 50, false, "wrak_star_266");
            for (int[] p : new int[][]{{55, 50}, {90, 74}, {40, 100}, {75, 112}, {105, 72}}) {
                if (air(p[0], 1, p[1]) && air(p[0], 2, p[1])) {
                    set(p[0], 1, p[1], "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]");
                }
            }
            for (int[] p : new int[][]{{52, 48, 1}, {84, 52, 2}, {30, 74, 3}, {100, 104, 4}}) {
                if (air(p[0], 1, p[1])) {
                    set(p[0], 1, p[1], "black_concrete");
                    set(p[0], 0, p[1], "coal_block");
                }
            }
            f.graffiti(71, 58, 104, 58, 1, "WOLNOŚĆ");
            f.graffiti(25, 70, 58, 70, 1, "KLAWISZE", "NA WIEŻE");
            f.graffiti(70, 71, 70, 104, 1, "JP");
        }

        // ------------------------------------------------------------------ mieszkańcy AxonNPC2

        private void npcs() {
            // klawisze: śluza, dwie wieże północne, wieża centralna
            marker(59, 1, 17, "north", "npc-klawisz");
            marker(35, 11, 15, "south", "npc-klawisz");
            marker(96, 11, 15, "south", "npc-klawisz");
            marker(66, 6, 66, "south", "npc-klawisz");
            // więźniowie: świetlice trzech pawilonów i kuchnia
            for (Wing w : Wing.values()) {
                marker(wx(w, 27, 2), 1, wz(w, 27, 2), wf(w, "v+"), "npc-wiezien");
            }
            marker(90, 1, 41, "north", "npc-wiezien");
            // herszt w gabinecie naczelnika nad zbrojownią
            marker(73, 6, 27, "south", "npc-herszt");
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

        /** Łączy kraty i szyby z sąsiadami (plugin wkleja bloki bez aktualizacji kształtu). */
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
