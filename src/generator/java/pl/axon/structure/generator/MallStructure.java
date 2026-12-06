package pl.axon.structure.generator;

import pl.axon.structure.api.Entrance;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;
import pl.axon.structure.core.Traits;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static pl.axon.structure.generator.Furniture.AMUNICJA;
import static pl.axon.structure.generator.Furniture.AUTOMAT_GIER;
import static pl.axon.structure.generator.Furniture.BUTLE;
import static pl.axon.structure.generator.Furniture.FOTEL;
import static pl.axon.structure.generator.Furniture.GRUZ;
import static pl.axon.structure.generator.Furniture.KANAPA;
import static pl.axon.structure.generator.Furniture.KARTONY;
import static pl.axon.structure.generator.Furniture.KOMODA;
import static pl.axon.structure.generator.Furniture.KRZESLO;
import static pl.axon.structure.generator.Furniture.KRZESLO_BIUROWE;
import static pl.axon.structure.generator.Furniture.LAMPA;
import static pl.axon.structure.generator.Furniture.MASZYNA;
import static pl.axon.structure.generator.Furniture.OPONY;
import static pl.axon.structure.generator.Furniture.PALETA;
import static pl.axon.structure.generator.Furniture.REGAL_MAGAZYNOWY;
import static pl.axon.structure.generator.Furniture.SPIND;
import static pl.axon.structure.generator.Furniture.STOL;
import static pl.axon.structure.generator.Furniture.SZAFA;
import static pl.axon.structure.generator.Furniture.WORKI;
import static pl.axon.structure.generator.Furniture.ZABAWKI;

/**
 * Galeria Kometa (wersja 2, zbudowana od zera): zniszczone centrum handlowe w kształcie litery L,
 * zajęte przez gang. Najlepszy loot w mieście i pełne PvP: cztery wejścia na parterze, dwie klatki schodowe,
 * ruchome schody, dziury w stropach, osłony z lad i regałów, stanowisko snajpera na dachu.
 * <p>
 * Wysokości w kodzie liczone są od gruntu ({@code grunt: 9}): y = 0 to posadzka parteru, piętra na 6 i 12,
 * dach na 18, garaż podziemny na -8.
 * <pre>
 *  z 0-36    parking od frontu, wjazd od drogi x 64-75, rampa do garażu x 108-112 (z 27-43)
 *  skrzydło A x 8-131 / z 44-85: pasaż z 58-71 przez całą długość, atrium x 30-109 / z 61-68 do świetlika,
 *            sklepy od północy (witryny z 57) i od południa (witryny z 72, tylko x 19-90), hol wejściowy
 *            x 60-79 na dwie kondygnacje, klatki schodowe x 9-16 i x 120-127 (z 46-49), toalety x 9-18 (płd.)
 *  skrzydło B x 90-131 / z 72-113: parter Maximarket, 1 piętro Elektro-Max i salon gier,
 *            2 piętro food court i kino
 *  podwórze dostaw x 4-88 / z 87-113, droga serwisowa od wschodu (x 133-138) i z tyłu (z 114-118)
 *  garaż x 10-129 / z 46-83 pod skrzydłem A, liczarnia herszta x 11-24 / z 72-83
 *  dach: świetlik z zawalonym fragmentem, maszynownia, billboard, gniazdo snajpera, zrzut
 * </pre>
 */
public final class MallStructure implements StructureDefinition {

    private static final int WIDTH = 140;
    private static final int DEPTH = 120;
    private static final int G = 9;
    private static final int HEIGHT = G + 31;
    private static final int[] FLOOR = {0, 6, 12};
    private static final int ROOF = 18;
    private static final int GB = -8;

    // skrzydło A
    private static final int AX1 = 8;
    private static final int AX2 = 131;
    private static final int AZ1 = 44;
    private static final int AZ2 = 85;
    // skrzydło B
    private static final int BX1 = 90;
    private static final int BZ1 = 72;
    private static final int BZ2 = 113;
    // pasaż i atrium
    private static final int PZ1 = 58;
    private static final int PZ2 = 71;
    private static final int VX1 = 30;
    private static final int VX2 = 109;
    private static final int VZ1 = 61;
    private static final int VZ2 = 68;
    // hol wejściowy (dwie kondygnacje)
    private static final int HX1 = 60;
    private static final int HX2 = 79;
    // klatki schodowe: początek biegu (a) i pierwszy rząd z
    private static final int WEST_CORE = 11;
    private static final int EAST_CORE = 122;
    private static final int CORE_Z = 46;

    private static final int[] NORTH_WALLS = {17, 27, 37, 47, 59, 80, 90, 100, 110, 119};
    private static final int[] SOUTH_WALLS = {19, 29, 39, 49, 59, 69, 79, 90};

    @Override
    public String id() {
        return "galeria";
    }

    @Override
    public String displayName() {
        return "Galeria Kometa";
    }

    @Override
    public String description() {
        return "Zniszczone centrum handlowe w kształcie litery L, zajęte przez gang: trzy piętra sklepów, Maximarket, "
                + "food court, kino, salon gier, garaż z liczarnią herszta i snajper na dachu";
    }

    @Override
    public Blueprint build(Random random) {
        Traits d = Traits.defaults();
        Traits traits = new Traits(List.of(new Entrance(69, 0, "north"), new Entrance(WIDTH - 1, 116, "east")),
                d.mapAllowed(), d.sizeClass(), Set.of("rownina", "srodek"), d.climates(), false, d.tags());
        return new Builder(random).build().traits(traits);
    }

    enum Kind {
        APTEKA("APTEKA", "galeria-apteka"), KANTOR("KANTOR", "galeria-jubiler"), DROGERIA("DROGERIA", "galeria-sklep"),
        PIEKARNIA("PIEKARNIA", "galeria-jedzenie"), JUBILER("JUBILER", "galeria-jubiler"), OPTYK("OPTYK", "galeria-sklep"),
        TELEFONY("TELEFONY", "galeria-elektronika"), MILITARIA("MYŚLIWY", "galeria-militaria"),
        ODZIEZ("MODA", "galeria-sklep"), OBUWIE("OBUWIE", "galeria-sklep"), KWIACIARNIA("KWIATY", "galeria-sklep"),
        PRASA("PRASA", "galeria-sklep"), ZABAWKI("ZABAWKI", "galeria-sklep"), FOTO("FOTO", "galeria-elektronika"),
        KSIEGARNIA("KSIĘGARNIA", "galeria-sklep"), KAWIARNIA("KAWIARNIA", "galeria-jedzenie"),
        KOMPUTERY("KOMPUTERY", "galeria-elektronika"), MUZYKA("MUZYKA", "galeria-sklep"),
        BIURO("BIURO PODRÓŻY", "galeria-biuro"), FRYZJER("FRYZJER", "galeria-sklep"), SILOWNIA("SIŁOWNIA", "galeria-sklep"),
        PUSTY("DO WYNAJĘCIA", "galeria-zaplecze");

        final String sign;
        final String pool;

        Kind(String sign, String pool) {
            this.sign = sign;
            this.pool = pool;
        }
    }

    /** Lokal w rzędzie sklepów skrzydła A: ściany x1 i x2, wnętrze x1+1 .. x2-1. */
    record Unit(int x1, int x2, int f, boolean north) {
        int a() {
            return x1 + 1;
        }

        int b() {
            return x2 - 1;
        }

        int mid() {
            return (x1 + x2) / 2;
        }

        /** Rząd witryny (ściana od pasażu). */
        int front() {
            return north ? 57 : 72;
        }

        /** Rząd tuż za witryną (d = 0) i dalej w głąb (d = 1, 2…). */
        int z(int d) {
            return north ? 56 - d : 73 + d;
        }

        /** Ściana zaplecza. */
        int back() {
            return north ? 48 : 81;
        }

        /** Kierunek w stronę pasażu. */
        String out() {
            return north ? "south" : "north";
        }

        String in() {
            return north ? "north" : "south";
        }
    }

    private static final class Builder {
        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;
        private final Palette grass;
        private final Palette asphalt;
        private final Palette rock;
        private final Palette facade;
        private final Palette wall;
        private final Palette tile;
        private final Palette rubble;
        private final Palette garage;

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            grass = new Palette(rnd).add("grass_block", 12).add("coarse_dirt", 2).add("podzol", 1).add("dirt", 1);
            asphalt = new Palette(rnd).add("gray_concrete", 10).add("andesite", 2).add("cobblestone", 1).add("tuff", 1);
            rock = new Palette(rnd).add("stone", 40).add("andesite", 1).add("tuff", 1);
            facade = new Palette(rnd).add("light_gray_concrete", 14).add("light_gray_terracotta", 2).add("stone", 1)
                    .add("cracked_stone_bricks", 1);
            wall = new Palette(rnd).add("white_concrete", 10).add("white_terracotta", 2).add("calcite", 1)
                    .add("light_gray_concrete", 1);
            tile = new Palette(rnd).add("polished_diorite", 8).add("calcite", 3).add("diorite", 1)
                    .add("polished_andesite", 1).add("cracked_stone_bricks", 1);
            rubble = new Palette(rnd).add("cobblestone", 4).add("tuff", 2).add("cracked_stone_bricks", 2)
                    .add("andesite", 1).add("gravel", 1);
            garage = new Palette(rnd).add("gray_concrete", 8).add("andesite", 2).add("cobblestone", 1).add("tuff", 1);
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            parking();
            garageLevel();
            ramp();
            shell();
            cores();
            wingAUnits();
            hall();
            westEnd();
            eastEnd();
            wingB();
            atrium();
            roof();
            yard();
            damage();
            loot();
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

        private void sign(int x, int y, int z, String facing, String... lines) {
            bp.sign(x, y + G, z, "oak_wall_sign[facing=" + facing + ",waterlogged=false]", lines);
        }

        private void crate(int x, int y, int z, String facing, String pool) {
            bp.crate(x, y + G, z, facing, pool);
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

        /** Skrzynia w losowej wolnej kratce prostokąta, najchętniej pod ścianą. */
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

        private boolean nextToWall(int x, int y, int z) {
            return Weathering.isFullBlock(get(x + 1, y, z)) || Weathering.isFullBlock(get(x - 1, y, z))
                    || Weathering.isFullBlock(get(x, y, z + 1)) || Weathering.isFullBlock(get(x, y, z - 1));
        }

        private void prop(int x, int y, int z, String carrier, String facing) {
            f.prop(x, y, z, carrier, facing);
        }

        private static boolean inA(int x, int z) {
            return x >= AX1 && x <= AX2 && z >= AZ1 && z <= AZ2;
        }

        private static boolean inB(int x, int z) {
            return x >= BX1 && x <= AX2 && z >= BZ1 && z <= BZ2;
        }

        private static boolean inside(int x, int z) {
            return inA(x, z) || inB(x, z);
        }

        private static boolean edge(int x, int z) {
            return inside(x, z) && (!inside(x + 1, z) || !inside(x - 1, z) || !inside(x, z + 1) || !inside(x, z - 1));
        }

        private static boolean atrium(int x, int z) {
            return x >= VX1 && x <= VX2 && z >= VZ1 && z <= VZ2;
        }

        // ------------------------------------------------------------------ teren, parking

        private void terrain() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    fill(x, -G, z, x, -4, z, rock);
                    fill(x, -3, z, x, -1, z, "dirt");
                    set(x, 0, z, grass.next());
                    boolean entry = x >= 64 && x <= 75 && z <= 36;
                    boolean lot = x >= 2 && x <= 137 && z >= 2 && z <= 36;
                    boolean east = x >= 133 && x <= 138 && z >= 30;
                    boolean back = z >= 114 && z <= 118 && x >= 4;
                    boolean yard = x >= 4 && x <= 88 && z >= 87 && z <= 113;
                    if (entry || lot || east || back) {
                        set(x, 0, z, chance(0.04) ? "mud" : asphalt.next());
                    } else if (yard) {
                        set(x, 0, z, chance(0.1) ? "cracked_stone_bricks" : chance(0.5) ? "gray_concrete" : "andesite");
                    } else if (z >= 37 && z <= 43 && x >= 4 && x <= 135) {
                        set(x, 0, z, chance(0.08) ? "cracked_stone_bricks" : chance(0.6) ? "smooth_stone" : "stone");
                    }
                }
            }
        }

        private void parking() {
            // linie postojowe
            for (int x = 6; x <= 134; x += 4) {
                if (x >= 62 && x <= 77) {
                    continue;
                }
                for (int z : new int[]{6, 7, 8, 9, 22, 23, 24, 25}) {
                    set(x, 0, z, "white_concrete");
                }
            }
            // wraki aut z bloków
            // wraki aut (modele z paczki) na miejscach postojowych, środkiem między liniami
            String[] civil = {"wrak_fiat_126p", "wrak_polonez", "wrak_polonez", "wrak_fiat_126p", "wrak_zuk", "wrak_nysa"};
            int[][] cars = {{8, 9}, {24, 8}, {36, 23}, {48, 8}, {84, 23}, {96, 8}, {108, 23}, {124, 8}, {20, 23}, {116, 8}};
            for (int[] c : cars) {
                if (chance(0.85)) {
                    vehicle(c[0], 1, c[1], false, civil[rnd.nextInt(civil.length)]);
                }
            }
            vehicle(30, 1, 31, true, "wrak_autosan"); // autobus przy wyjeździe
            vehicle(130, 1, 16, false, "wrak_wsk");
            // latarnie
            for (int x = 12; x <= 128; x += 20) {
                for (int z : new int[]{15, 33}) {
                    if (x >= 62 && x <= 77) {
                        continue;
                    }
                    fill(x, 1, z, x, 5, z, "iron_bars");
                    set(x, 6, z, chance(0.6) ? "redstone_lamp[lit=false]" : "air");
                }
            }
            // pylon z logo przy wjeździe
            fill(78, 1, 2, 79, 10, 3, "light_gray_concrete");
            fill(77, 8, 2, 80, 10, 2, "orange_concrete");
            sign(78, 9, 1, "north", "", "GALERIA", "KOMETA", "");
            // przystanek
            fill(50, 1, 38, 56, 1, 38, "smooth_stone_slab[type=bottom,waterlogged=false]");
            fill(50, 1, 40, 56, 3, 40, "glass_pane[east=true,north=false,south=false,waterlogged=false,west=true]");
            fill(50, 4, 38, 56, 4, 40, "smooth_stone_slab[type=bottom,waterlogged=false]");
            f.bench(52, 1, 39, 3, true, "south", "spruce");
            // barykada gangu przed głównym wejściem: wózki, lady, worki
            for (int x = 62; x <= 77; x++) {
                if (x >= 68 && x <= 71) {
                    continue; // przejście
                }
                if (chance(0.7)) {
                    prop(x, 1, 41, chance(0.5) ? "lodestone" : WORKI, "north");
                }
            }
            prop(66, 1, 40, "jack_o_lantern", "north");
            prop(73, 1, 40, "jack_o_lantern", "north");
        }

        /**
         * Wrak z paczki ({@code axon:wrak_*}) stojący kołami na posadzce poziomu {@code y} (y = kratka nad podłożem),
         * środek w kratce (x, z). Bariery w obrysie modelu jak przy wrakach przy drogach (VehicleMath).
         */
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
                        if (air(x + dx, y + dy, z + dz)) {
                            set(x + dx, y + dy, z + dz, "barrier");
                        }
                    }
                }
            }
            float yaw = alongX ? (chance(0.5) ? 90f : 270f) : (chance(0.5) ? 0f : 180f);
            bp.prop(new Blueprint.PropSpec(x + 0.5, G + y + m.centerHeight(), z + 0.5, "axon:" + id, (float) m.scale(), yaw));
        }

        // ------------------------------------------------------------------ garaż i rampa

        private void garageLevel() {
            fill(9, GB, 45, 130, -1, 84, "light_gray_concrete");
            fill(10, GB, 46, 129, GB, 83, garage);
            fill(10, GB + 1, 46, 129, -1, 83, "air");
            for (int x = 14; x <= 126; x += 8) {
                for (int z : new int[]{54, 64, 74}) {
                    fill(x, GB + 1, z, x, -1, z, "stone_bricks");
                }
                for (int z = 47; z <= 52; z++) {
                    set(x + 3, GB, z, "white_concrete");
                }
                for (int z = 77; z <= 82; z++) {
                    set(x + 3, GB, z, "white_concrete");
                }
            }
            for (int x = 18; x <= 120; x += 12) {
                for (int z : new int[]{58, 70}) {
                    set(x, -1, z, chance(0.4) ? "sea_lantern" : "light_gray_concrete");
                }
            }
            String[] garaged = {"wrak_fiat_126p", "wrak_polonez", "wrak_nysa", "wrak_fiat_126p", "wrak_polonez"};
            int[][] parked = {{29, 50}, {53, 79}, {69, 50}, {93, 79}, {45, 50}};
            for (int i = 0; i < parked.length; i++) {
                vehicle(parked[i][0], GB + 1, parked[i][1], false, garaged[i]);
            }
            // zalany narożnik
            for (int x = 100; x <= 116; x++) {
                for (int z = 70; z <= 83; z++) {
                    if (air(x, GB + 1, z) && (x - 100) + (z - 70) > 6) {
                        set(x, GB + 1, z, "water[level=0]");
                    }
                }
            }
            // liczarnia herszta: krata, sejfy, stół z pieniędzmi
            fill(25, GB + 1, 71, 25, -1, 83, "stone_bricks");
            fill(11, GB + 1, 71, 25, -1, 71, "stone_bricks");
            fill(25, GB + 1, 76, 25, GB + 3, 78, "iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]");
            set(25, GB + 1, 77, "air");
            set(25, GB + 2, 77, "air");
            fill(18, GB + 1, 71, 19, GB + 2, 71, "air"); // drugie wejście od strony klatki
            set(14, -1, 78, "sea_lantern");
            set(20, -1, 75, "sea_lantern");
            prop(15, GB + 1, 80, STOL, "north");
            prop(16, GB + 1, 80, STOL, "north");
            prop(17, GB + 1, 80, KRZESLO_BIUROWE, "north");
            prop(12, GB + 1, 73, REGAL_MAGAZYNOWY, "east");
            prop(12, GB + 1, 76, REGAL_MAGAZYNOWY, "east");
            prop(23, GB + 1, 82, WORKI, "north");
            prop(22, GB + 1, 82, WORKI, "north");
            prop(12, GB + 1, 82, KANAPA, "north");
            prop(13, GB + 1, 82, KANAPA, "north");
            f.bed(20, GB + 1, 80, "south", "red");
            f.bed(22, GB + 1, 79, "south", "black");
        }

        private void ramp() {
            for (int z = 27; z <= 45; z++) {
                int t = Math.min(16, z - 26);
                double stand = 1 - t / 2.0;
                for (int x = 108; x <= 112; x++) {
                    fill(x, (int) Math.floor(stand) - 1, z, x, 1, z, "air");
                    if (stand == Math.floor(stand)) {
                        set(x, (int) stand - 1, z, garage.next());
                    } else {
                        set(x, (int) Math.floor(stand), z, "smooth_stone_slab[type=bottom,waterlogged=false]");
                        set(x, (int) Math.floor(stand) - 1, z, garage.next());
                    }
                }
                fill(107, (int) Math.floor(stand) - 1, z, 107, 1, z, "light_gray_concrete");
                fill(113, (int) Math.floor(stand) - 1, z, 113, 1, z, "light_gray_concrete");
            }
            fill(108, GB + 1, 43, 112, GB + 4, 46, "air");
            fill(108, GB, 43, 112, GB, 46, garage);
            fill(107, GB + 5, 43, 113, 0, 43, "light_gray_concrete");
            sign(110, GB + 5, 42, "north", "", "GARAŻ", "WJAZD", "");
            // obozowisko strażnika rampy
            f.camp(100, GB + 1, 50, "east");
            f.bed(96, GB + 1, 47, "east", "gray");
        }

        // ------------------------------------------------------------------ bryła

        private void shell() {
            for (int x = AX1; x <= AX2; x++) {
                for (int z = AZ1; z <= BZ2; z++) {
                    if (!inside(x, z)) {
                        continue;
                    }
                    set(x, 0, z, tile.next());
                    for (int fl : new int[]{6, 12}) {
                        set(x, fl, z, "smooth_stone");
                    }
                    set(x, ROOF, z, chance(0.08) ? "andesite" : "gray_concrete");
                    if (edge(x, z)) {
                        for (int y = 1; y <= ROOF + 2; y++) {
                            boolean band = y % 6 >= 2 && y % 6 <= 4 && y <= 16;
                            set(x, y, z, band && (x + z) % 4 != 0 ? "gray_stained_glass_pane" : facade.next());
                        }
                    }
                }
            }
            // poprawka szyb: tafle łączą się w rzędzie
            for (int x = AX1; x <= AX2; x++) {
                for (int z = AZ1; z <= BZ2; z++) {
                    for (int y = 1; y <= 16; y++) {
                        if (get(x, y, z).contains("glass_pane")) {
                            set(x, y, z, pane(x, y, z, "gray_stained_glass_pane"));
                        }
                    }
                }
            }
            // wejścia na parterze: główne (północ), zachodnie, wschodnie, tylne skrzydła B
            fill(66, 1, AZ1, 73, 4, AZ1, "air");
            fill(AX1, 1, 62, AX1, 4, 67, "air");
            fill(AX2, 1, 62, AX2, 4, 67, "air");
            fill(108, 1, BZ2, 113, 4, BZ2, "air");
            // daszki nad wejściami
            fill(64, 5, 41, 75, 5, 43, "smooth_stone_slab[type=top,waterlogged=false]");
            sign(69, 6, 43, "north", "", "KOMETA", "", "");
            // ściana skrzydła B od pasażu i działowa x = 90
            for (int fl : FLOOR) {
                fill(BX1, fl + 1, BZ1 + 1, BX1, fl + 5, BZ2, wall);
            }
            // światło: świetlówki w stropach pasażu
            for (int fl : FLOOR) {
                for (int x = 12; x <= 128; x += 6) {
                    for (int z : new int[]{PZ1 + 1, PZ2 - 1}) {
                        if (chance(0.55)) {
                            set(x, fl + 6, z, "sea_lantern");
                        }
                    }
                }
            }
        }

        /** Tafla szkła połączona z sąsiadami, jeśli ci też są szkłem albo ścianą. */
        private String pane(int x, int y, int z, String type) {
            boolean e = !air(x + 1, y, z);
            boolean w = !air(x - 1, y, z);
            boolean n = !air(x, y, z - 1);
            boolean s = !air(x, y, z + 1);
            return type + "[east=" + e + ",north=" + n + ",south=" + s + ",waterlogged=false,west=" + w + "]";
        }

        /**
         * Klatka schodowa: biegi w szybie x a-2 .. a+5, z z1 .. z1+3; bieg A na wschód (z1, z1+1), spocznik,
         * bieg B na zachód (z1+2, z1+3), wyjście na piętro przy x a-2 .. a-1. Od garażu po dach.
         */
        private void core(int a, int z1) {
            int[] levels = {GB, 0, 6, 12, ROOF};
            fill(a - 3, GB, z1 - 1, a + 6, ROOF + 3, z1 + 4, "stone_bricks");
            fill(a - 2, GB + 1, z1, a + 5, ROOF + 2, z1 + 3, "air");
            for (int i = 0; i + 1 < levels.length; i++) {
                int y = levels[i];
                int n = (levels[i + 1] - y) / 2;
                fill(a - 2, y, z1, a - 1, y, z1 + 3, "polished_andesite");
                // bieg A na wschód: stopnie y+1 .. y+n
                for (int k = 0; k < n; k++) {
                    for (int z = z1; z <= z1 + 1; z++) {
                        set(a + k, y + 1 + k, z, "stone_brick_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
                        fill(a + k, y + 1, z, a + k, y + k, z, "stone_bricks");
                    }
                }
                // spocznik na wysokości ostatniego stopnia
                fill(a + n, y + 1, z1, a + n + 1, y + n, z1 + 3, "stone_bricks");
                // bieg B na zachód: stopnie y+n+1 .. y+2n, ostatni przy x = a, równo z posadzką piętra
                for (int k = 0; k < n; k++) {
                    for (int z = z1 + 2; z <= z1 + 3; z++) {
                        set(a + n - 1 - k, y + n + 1 + k, z, "stone_brick_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]");
                    }
                }
                set(a - 2, y + 4, z1 + 3, "sea_lantern");
                // wyjście z klatki na kondygnację
                fill(a - 2, y + 1, z1 + 4, a - 1, y + 3, z1 + 4, "air");
            }
            fill(a - 2, ROOF, z1, a - 1, ROOF, z1 + 3, "polished_andesite");
            fill(a - 2, ROOF + 1, z1 + 4, a - 1, ROOF + 2, z1 + 4, "air");
            fill(a - 3, ROOF + 3, z1 - 1, a + 6, ROOF + 3, z1 + 4, "gray_concrete");
        }

        private void cores() {
            core(WEST_CORE, CORE_Z);
            core(EAST_CORE, CORE_Z);
        }

        // ------------------------------------------------------------------ sklepy skrzydła A

        private void wingAUnits() {
            Kind[][] north = {
                    {Kind.APTEKA, Kind.KANTOR, Kind.DROGERIA, Kind.PIEKARNIA, null, Kind.JUBILER, Kind.OPTYK, Kind.TELEFONY, Kind.MILITARIA},
                    {Kind.ODZIEZ, Kind.OBUWIE, Kind.KAWIARNIA, Kind.DROGERIA, null, Kind.JUBILER, Kind.KOMPUTERY, Kind.MUZYKA, Kind.BIURO},
                    {Kind.SILOWNIA, Kind.PUSTY, Kind.KSIEGARNIA, Kind.FRYZJER, null, Kind.PUSTY, Kind.ZABAWKI, Kind.FOTO, Kind.PUSTY}};
            Kind[][] south = {
                    {Kind.ODZIEZ, Kind.OBUWIE, Kind.KWIACIARNIA, Kind.PRASA, Kind.ZABAWKI, Kind.FOTO, Kind.KSIEGARNIA},
                    {Kind.ZABAWKI, Kind.ODZIEZ, Kind.FRYZJER, Kind.PUSTY, Kind.KAWIARNIA, Kind.APTEKA, Kind.TELEFONY},
                    {Kind.PUSTY, Kind.MUZYKA, Kind.ODZIEZ, Kind.KOMPUTERY, Kind.PUSTY, Kind.BIURO, Kind.MILITARIA}};
            for (int fi = 0; fi < 3; fi++) {
                int fl = FLOOR[fi];
                for (int i = 0; i + 1 < NORTH_WALLS.length; i++) {
                    Kind k = north[fi][i];
                    if (k == null) {
                        continue; // hol (parter i 1 p.) albo biura zarządu (2 p.) – osobno
                    }
                    unit(new Unit(NORTH_WALLS[i], NORTH_WALLS[i + 1], fl, true), k);
                }
                for (int i = 0; i + 1 < SOUTH_WALLS.length; i++) {
                    unit(new Unit(SOUTH_WALLS[i], SOUTH_WALLS[i + 1], fl, false), south[fi][i]);
                }
            }
        }

        private void unit(Unit u, Kind k) {
            int y = u.f();
            int zf = u.front();
            int zMin = Math.min(u.z(0), u.back() + (u.north() ? -3 : 3));
            int zMax = Math.max(u.z(0), u.back() + (u.north() ? -3 : 3));
            // ściany boczne, zaplecze, posadzka
            for (int x : new int[]{u.x1(), u.x2()}) {
                fill(x, y + 1, Math.min(zf, zMin), x, y + 5, Math.max(zf, zMax), wall);
            }
            fill(u.a(), y + 1, u.back(), u.b(), y + 5, u.back(), wall);
            set(u.a() + 1, y + 1, u.back(), "air");
            set(u.a() + 1, y + 2, u.back(), "air");
            String floor = switch (k) {
                case KAWIARNIA, KSIEGARNIA, MUZYKA, BIURO -> "oak_planks";
                case SILOWNIA -> "black_concrete";
                case JUBILER, KANTOR -> "polished_blackstone";
                default -> chance(0.5) ? "smooth_stone" : "polished_andesite";
            };
            int salesFrom = u.north() ? u.back() + 1 : u.z(0);
            int salesTo = u.north() ? u.z(0) : u.back() - 1;
            fill(u.a(), y, salesFrom, u.b(), y, salesTo, floor);
            // witryna: szkło, nad nim pas z szyldem, drzwi w środku
            fill(u.a(), y + 1, zf, u.b(), y + 3, zf, "glass_pane");
            fill(u.x1(), y + 4, zf, u.x2(), y + 5, zf, "white_concrete");
            fill(u.mid(), y + 1, zf, u.mid() + 1, y + 3, zf, "air");
            for (int x = u.a(); x <= u.b(); x++) {
                for (int yy = y + 1; yy <= y + 3; yy++) {
                    if (get(x, yy, zf).startsWith("minecraft:glass_pane")) {
                        set(x, yy, zf, chance(0.35) ? "air" : pane(x, yy, zf, "glass_pane"));
                    }
                }
            }
            int sz = u.north() ? zf + 1 : zf - 1;
            sign(u.mid(), y + 4, sz, u.out(), "", k.sign, "", "");
            // światło
            set(u.mid(), y + 6, u.z(4), chance(0.6) ? "sea_lantern" : "smooth_stone");
            // zaplecze
            int bz1 = u.north() ? 45 : u.back() + 1;
            int bz2 = u.north() ? u.back() - 1 : 84;
            prop(u.b(), y + 1, bz1 + (u.north() ? 0 : 2), REGAL_MAGAZYNOWY, "west");
            prop(u.a(), y + 1, u.north() ? bz2 : bz1, KARTONY, "east");
            if (u.f() == 0 && !u.north()) {
                // tylne drzwi z zaplecza na podwórze dostaw
                fill(u.b() - 1, 1, AZ2, u.b(), 3, AZ2, "air");
            }
            interior(u, k);
            // przejście do drzwi zaplecza zawsze wolne
            for (int d = 6; d <= 7; d++) {
                fill(u.a() + 1, y + 1, u.z(d), u.a() + 1, y + 3, u.z(d), "air");
            }
        }

        /** Regały sklepowe pod ścianą w dwóch piętrach, odcinkami po 3 (model zbiorczy 3x2). */
        private void shelves(int a, int b, int y, int z, String facing) {
            for (int x = a; x + 2 <= b; x += 3) {
                for (int i = 0; i < 3; i++) {
                    prop(x + i, y, z, "bee_nest", facing);
                    prop(x + i, y + 1, z, "bee_nest", facing);
                }
            }
        }

        /** Wyposażenie sali sprzedaży. Rząd d = 0 to witryna, d = 7 tuż przed ścianą zaplecza. */
        private void interior(Unit u, Kind k) {
            int y = u.f() + 1;
            String in = u.in();
            String out = u.out();
            int a = u.a();
            int b = u.b();
            int back = u.z(6); // rząd z(7) zostaje wolny: przejście do drzwi zaplecza
            switch (k) {
                case APTEKA -> {
                    shelves(a, b, y, back, out);
                    for (int x = a + 1; x <= b - 1; x++) {
                        prop(x, y, u.z(4), "jack_o_lantern", out);
                    }
                    set(a + 2, y + 1, u.z(4), "ender_chest[facing=" + out + ",waterlogged=false]");
                    prop(a, y, u.z(2), "brewing_stand", "east");
                }
                case KANTOR, JUBILER -> {
                    for (int x = a; x <= b; x++) {
                        if (x != u.mid() && x != u.mid() + 1) {
                            prop(x, y, u.z(3), "jack_o_lantern", out);
                        }
                    }
                    fill(a, y + 1, u.z(3), b, y + 2, u.z(3), "iron_bars");
                    for (int x = a; x <= b; x++) {
                        if (get(x, y, u.z(3)).contains("jack")) {
                            set(x, y + 1, u.z(3), "air");
                        }
                    }
                    prop(a, y, back, SZAFA, out);
                    prop(b, y, back, SZAFA, out);
                    set(u.mid(), y, back, "iron_block");
                }
                case DROGERIA, OPTYK, PRASA, KWIACIARNIA -> {
                    shelves(a, b, y, back, out);
                    prop(a + 1, y, u.z(4), "bee_nest", "east");
                    prop(a + 1, y, u.z(5), "bee_nest", "east");
                    prop(b - 1, y, u.z(4), "bee_nest", "west");
                    prop(b - 1, y, u.z(5), "bee_nest", "west");
                    prop(a, y, u.z(1), "jack_o_lantern", "east");
                    if (k == Kind.KWIACIARNIA) {
                        for (int x = a; x <= b; x += 2) {
                            set(x, y, u.z(2), "potted_dead_bush");
                        }
                    }
                }
                case PIEKARNIA, KAWIARNIA -> {
                    for (int x = a; x <= b; x++) {
                        prop(x, y, u.z(5), "jack_o_lantern", out);
                    }
                    set(u.mid(), y, u.z(5), "air");
                    prop(a, y, back, "smoker", out);
                    prop(b, y, back, "calibrated_sculk_sensor", out);
                    set(b, y + 1, back, "barrier");
                    for (int x = a + 1; x <= b - 1; x += 3) {
                        prop(x, y, u.z(2), STOL, "south");
                        prop(x, y, u.z(1), KRZESLO, in);
                        prop(x, y, u.z(3), KRZESLO, out);
                    }
                }
                case TELEFONY, KOMPUTERY, FOTO -> {
                    for (int x = a; x <= b; x++) {
                        prop(x, y, back, "jack_o_lantern", out);
                        if ((x - a) % 3 == 1) {
                            set(x, y + 1, back, "loom[facing=" + out + "]");
                        }
                    }
                    prop(u.mid(), y, u.z(3), STOL, "south");
                    prop(u.mid() + 1, y, u.z(3), STOL, "south");
                    prop(a, y, u.z(1), "lectern", "east");
                }
                case MILITARIA -> {
                    for (int x = a; x <= b; x++) {
                        prop(x, y, back, x % 2 == 0 ? AMUNICJA : REGAL_MAGAZYNOWY, out);
                    }
                    prop(a, y, u.z(3), "jack_o_lantern", "east");
                    prop(a, y, u.z(4), "jack_o_lantern", "east");
                    fill(a + 2, y, u.z(1), b - 1, y + 2, u.z(1), "iron_bars");
                    set(u.mid(), y, u.z(1), "air");
                    set(u.mid(), y + 1, u.z(1), "air");
                    prop(b, y, u.z(4), WORKI, "west");
                }
                case ODZIEZ, OBUWIE -> {
                    for (int x = a; x <= b; x++) {
                        prop(x, y, back, x % 3 == 0 ? SZAFA : KOMODA, out);
                    }
                    for (int z = 2; z <= 5; z += 3) {
                        fill(a + 2, y + 2, u.z(z), b - 2, y + 2, u.z(z), "chain[axis=x,waterlogged=false]");
                        fill(a + 2, y, u.z(z), a + 2, y + 1, u.z(z), "iron_bars");
                        fill(b - 2, y, u.z(z), b - 2, y + 1, u.z(z), "iron_bars");
                    }
                    prop(b, y, u.z(1), "jack_o_lantern", "west");
                }
                case ZABAWKI -> {
                    for (int x = a; x <= b; x++) {
                        prop(x, y, back, ZABAWKI, out);
                    }
                    prop(a + 2, y, u.z(3), ZABAWKI, "east");
                    prop(b - 2, y, u.z(3), ZABAWKI, "west");
                    prop(a, y, u.z(1), "jack_o_lantern", "east");
                }
                case KSIEGARNIA, MUZYKA -> {
                    fill(a, y, back, b, y + 1, back, "bookshelf");
                    fill(a + 2, y, u.z(3), a + 4, y, u.z(3), "bookshelf");
                    prop(a, y, u.z(1), "jack_o_lantern", "east");
                    if (k == Kind.MUZYKA) {
                        set(b, y, u.z(1), "jukebox[has_record=false]");
                    }
                }
                case BIURO -> {
                    prop(a + 1, y, u.z(3), "lectern", out);
                    prop(a + 1, y, u.z(4), KRZESLO_BIUROWE, out);
                    prop(b - 1, y, u.z(3), "lectern", out);
                    prop(b - 1, y, u.z(4), KRZESLO_BIUROWE, out);
                    prop(a, y, back, "chiseled_bookshelf", out);
                    prop(b, y, back, SZAFA, out);
                    prop(u.mid(), y, u.z(1), KANAPA, in);
                }
                case FRYZJER -> {
                    for (int x = a; x <= b; x += 2) {
                        prop(x, y, back, FOTEL, out);
                        set(x, y + 1, u.z(8), "glass_pane");
                        prop(x, y, u.z(6), "water_cauldron", out);
                    }
                    prop(a, y, u.z(1), KANAPA, "east");
                    prop(a, y, u.z(2), KANAPA, "east");
                }
                case SILOWNIA -> {
                    for (int x = a; x <= b; x += 3) {
                        prop(x, y, u.z(3), MASZYNA, out);
                        prop(x, y, u.z(6), MASZYNA, out);
                    }
                    prop(b, y, back, SPIND, out);
                    prop(b - 1, y, back, SPIND, out);
                }
                case PUSTY -> {
                    for (int i = 0; i < 4; i++) {
                        int x = a + rnd.nextInt(b - a + 1);
                        int z = u.z(1 + rnd.nextInt(7));
                        prop(x, y, z, chance(0.5) ? GRUZ : KARTONY, out);
                    }
                }
            }
        }

        // ------------------------------------------------------------------ hol, końce skrzydła A

        private void hall() {
            // hol wejściowy na dwie kondygnacje: x 60-79, z 45-57, strop parteru otwarty
            for (int x : new int[]{HX1 - 1, HX2 + 1}) {
                fill(x, 1, 45, x, 11, 57, wall);
            }
            fill(HX1, 6, 45, HX2, 6, 57, "air");
            fill(HX1, 1, 57, HX2, 5, 57, "air"); // otwarty do pasażu
            fill(HX1, 7, 57, HX2, 7, 57, "glass_pane");
            for (int x = HX1; x <= HX2; x++) {
                set(x, 7, 57, pane(x, 7, 57, "glass_pane"));
            }
            for (int x = 63; x <= 76; x += 13) {
                fill(x, 1, 47, x, 11, 47, "quartz_pillar[axis=y]");
            }
            set(69, 11, 51, "sea_lantern");
            set(70, 11, 51, "sea_lantern");
            // stoisko informacji
            for (int x = 67; x <= 72; x++) {
                prop(x, 1, 52, "repeater".equals("") ? KARTONY : "jack_o_lantern", "north");
            }
            sign(69, 3, 52, "south", "", "INFORMACJA", "", "");
            // obozowisko strażników przy wejściu
            f.camp(63, 1, 49, "east");
            f.bed(62, 1, 54, "east", "brown");
            prop(77, 1, 46, WORKI, "south");
            prop(78, 1, 46, WORKI, "south");
            // biura zarządu na 2 piętrze nad holem
            int y = 13;
            fill(HX1 - 1, 13, 57, HX2 + 1, 17, 57, wall);
            fill(69, 13, 57, 70, 14, 57, "air");
            sign(69, 16, 58, "south", "", "ZARZĄD", "GALERII", "");
            fill(HX1, 12, 51, HX2, 12, 51, "smooth_stone");
            fill(HX1, 13, 51, HX2, 17, 51, wall);
            fill(64, 13, 51, 64, 14, 51, "air");
            fill(75, 13, 51, 75, 14, 51, "air");
            for (int x = 62; x <= 77; x += 4) {
                prop(x, y, 54, "lectern", "south");
                prop(x, y, 55, KRZESLO_BIUROWE, "north");
            }
            prop(HX1, y, 46, "chiseled_bookshelf", "east");
            prop(HX1, y, 47, "chiseled_bookshelf", "east");
            prop(HX2, y, 46, SZAFA, "west");
            prop(66, y, 46, "lectern", "south");
            prop(66, y, 47, FOTEL, "north");
            prop(72, y, 46, KANAPA, "south");
            prop(73, y, 46, KANAPA, "south");
            // monitoring ochrony
            for (int x = 74; x <= 78; x++) {
                set(x, y + 1, 45, "loom[facing=south]");
                prop(x, y, 45, "jack_o_lantern", "south");
            }
        }

        private void westEnd() {
            // pokój ochrony przy klatce A (x 9-16, z 51-56)
            for (int fl : FLOOR) {
                fill(9, fl + 1, 51, 16, fl + 5, 51, wall);
                fill(9, fl + 1, 57, 16, fl + 5, 57, wall);
                fill(9, fl + 1, 51, 10, fl + 3, 51, "air"); // przejście z klatki
                fill(12, fl + 1, 57, 13, fl + 3, 57, "air");
                prop(15, fl + 1, 53, "lectern", "west");
                prop(14, fl + 1, 53, KRZESLO_BIUROWE, "east");
                prop(16, fl + 1, 56, SPIND, "west");
                // toalety x 9-18, z 73-84
                fill(9, fl + 1, 72, 18, fl + 5, 72, wall);
                fill(13, fl + 1, 72, 14, fl + 3, 72, "air");
                fill(13, fl + 1, 73, 13, fl + 4, 84, wall);
                fill(13, fl + 1, 75, 13, fl + 3, 75, "air");
                for (int z = 80; z <= 84; z += 4) {
                    f.toilet(9, fl + 1, z, "west");
                    f.toilet(18, fl + 1, z, "east");
                }
                f.sink(10, fl + 1, 74, "north");
                f.sink(17, fl + 1, 74, "north");
                sign(12, fl + 4, 71, "north", "", "WC", "", "");
            }
        }

        private void eastEnd() {
            // biuro obsługi przy klatce B (x 120-130, z 51-56) – tylko ściany, wnętrza na każdym piętrze
            for (int fl : FLOOR) {
                fill(120, fl + 1, 51, 130, fl + 5, 51, wall);
                fill(120, fl + 1, 57, 130, fl + 5, 57, wall);
                fill(120, fl + 1, 51, 121, fl + 3, 51, "air");
                fill(125, fl + 1, 57, 126, fl + 3, 57, "air");
                fill(129, fl + 1, 45, 130, fl + 5, 50, "stone_bricks");
                prop(122, fl + 1, 55, PALETA, "east");
                prop(130, fl + 1, 53, REGAL_MAGAZYNOWY, "west");
                prop(130, fl + 1, 54, REGAL_MAGAZYNOWY, "west");
            }
        }

        // ------------------------------------------------------------------ skrzydło B

        private void wingB() {
            int x1 = BX1 + 1;
            int x2 = AX2 - 1;
            // front od pasażu: szkło z bramkami, na każdej kondygnacji
            for (int fl : FLOOR) {
                for (int x = x1; x <= x2; x++) {
                    for (int y = fl + 1; y <= fl + 5; y++) {
                        set(x, y, BZ1, y <= fl + 3 ? "glass_pane" : "white_concrete");
                    }
                }
                for (int x = x1; x <= x2; x++) {
                    for (int y = fl + 1; y <= fl + 3; y++) {
                        boolean door = x % 9 == 3 || x % 9 == 4;
                        set(x, y, BZ1, door || chance(0.3) ? "air" : pane(x, y, BZ1, "glass_pane"));
                    }
                }
            }
            sign(110, 4, BZ1 - 1, "north", "", "MAXIMARKET", "", "");
            sign(110, 10, BZ1 - 1, "north", "", "ELEKTRO-MAX", "SALON GIER", "");
            sign(110, 16, BZ1 - 1, "north", "", "FOOD COURT", "KINO", "");
            maximarket(x1, x2);
            electro(x1, x2);
            arcade(x1, x2);
            foodCourt(x1, x2);
            cinema(x1, x2);
        }

        private void maximarket(int x1, int x2) {
            int y = 1;
            // kasy przy wejściu
            for (int x = x1 + 2; x <= x2 - 4; x += 5) {
                prop(x, y, 76, "jack_o_lantern", "east");
                prop(x, y, 77, "jack_o_lantern", "east");
                set(x, y + 1, 76, "ender_chest[facing=east,waterlogged=false]");
            }
            // regały w alejkach
            // regały plecami do siebie, po dwa piętra: model zbiorczy 3x2 łączy po 6 kratek
            for (int x = x1 + 3; x <= x2 - 3; x += 6) {
                for (int z = 81; z <= 100; z++) {
                    if (z == 90 || z == 91) {
                        continue; // poprzeczna alejka
                    }
                    for (int dy = 0; dy < 2; dy++) {
                        prop(x, y + dy, z, "bee_nest", "west");
                        prop(x + 1, y + dy, z, "bee_nest", "east");
                    }
                }
            }
            // lodówki pod zachodnią ścianą
            for (int z = 80; z <= 100; z += 2) {
                prop(x1, y, z, "calibrated_sculk_sensor", "east");
                set(x1, y + 1, z, "barrier");
            }
            // dział warzywny
            for (int x = x1 + 3; x <= x2 - 3; x += 3) {
                prop(x, y, 103, Furniture.SKRZYNKA_WARZYW, "north");
            }
            // zaplecze magazynowe
            fill(x1, y, 106, x2, y + 4, 106, wall);
            fill(118, y, 106, 120, y + 2, 106, "air");
            for (int x = x1; x <= x2; x += 3) {
                prop(x, y, 112, REGAL_MAGAZYNOWY, "north");
            }
            for (int x = x1 + 3; x <= x2 - 8; x += 5) {
                prop(x, y, 109, PALETA, "north");
            }
            // biuro kierownika z włazem do garażu przez klatkę B
            fill(124, y, 107, 124, y + 4, 112, wall);
            set(124, y, 110, "air");
            set(124, y + 1, 110, "air");
            prop(128, y, 109, "lectern", "west");
            prop(127, y, 109, KRZESLO_BIUROWE, "east");
            prop(130, y, 112, SZAFA, "west");
            for (int x = x1 + 4; x <= x2; x += 8) {
                for (int z = 80; z <= 104; z += 8) {
                    set(x, 6, z, chance(0.5) ? "sea_lantern" : "smooth_stone");
                }
            }
        }

        private void electro(int x1, int x2) {
            int y = 7;
            fill(x1, y, 93, x2, y + 4, 93, wall);
            fill(108, y, 93, 110, y + 2, 93, "air");
            for (int x = x1; x <= x2; x++) {
                prop(x, y, 92, "jack_o_lantern", "north");
                if (x % 4 == 0) {
                    set(x, y + 1, 92, "loom[facing=north]");
                }
            }
            for (int x = x1 + 3; x <= x2 - 3; x += 5) {
                for (int z = 78; z <= 88; z += 5) {
                    prop(x, y, z, "jack_o_lantern", "south");
                    set(x, y + 1, z, "loom[facing=south]");
                }
            }
            for (int x = x1 + 4; x <= x2; x += 8) {
                set(x, 12, 83, chance(0.5) ? "sea_lantern" : "smooth_stone");
            }
        }

        private void arcade(int x1, int x2) {
            int y = 7;
            // salon gier x 91-112, toalety x 114-130
            fill(113, y, 94, 113, y + 4, 112, wall);
            fill(113, y, 100, 113, y + 2, 101, "air");
            for (int x = x1 + 1; x <= 111; x += 2) {
                prop(x, y, 96, AUTOMAT_GIER, "south");
                prop(x, y, 111, AUTOMAT_GIER, "north");
            }
            prop(x1, y, 100, "jack_o_lantern", "east");
            prop(x1, y, 101, "jack_o_lantern", "east");
            set(100, 12, 100, "sea_lantern");
            for (int z = 96; z <= 110; z += 3) {
                f.toilet(130, y, z, "east");
            }
            f.sink(115, y, 95, "north");
            f.sink(117, y, 95, "north");
            sign(113, y + 3, 99, "east", "", "WC", "", "");
        }

        private void foodCourt(int x1, int x2) {
            int y = 13;
            fill(x1, y, 93, x2, y + 4, 93, wall);
            fill(104, y, 93, 106, y + 2, 93, "air");
            // budki z jedzeniem przy ścianie x = 91 (ściana działowa z pasażem)
            for (int z = 75; z <= 91; z += 4) {
                prop(x1, y, z, "vault", "east");
                prop(x1, y, z + 1, "smoker", "east");
                prop(x1 + 2, y, z, "jack_o_lantern", "east");
                prop(x1 + 2, y, z + 1, "jack_o_lantern", "east");
            }
            // stoliki
            for (int x = 98; x <= 128; x += 6) {
                for (int z = 77; z <= 89; z += 6) {
                    if (chance(0.15)) {
                        prop(x, y, z, GRUZ, "south");
                        continue;
                    }
                    prop(x, y, z, STOL, "south");
                    prop(x, y, z - 1, KRZESLO, "south");
                    prop(x, y, z + 1, KRZESLO, "north");
                }
            }
            // obozowisko gangu
            f.camp(125, y, 88, "west");
            f.bed(128, y, 91, "west", "gray");
            f.bed(96, y, 74, "east", "red");
            prop(129, y, 76, "calibrated_sculk_sensor", "west");
            set(129, y + 1, 76, "barrier");
            for (int x = x1 + 4; x <= x2; x += 8) {
                set(x, 18, 83, chance(0.5) ? "sea_lantern" : "gray_concrete");
            }
        }

        private void cinema(int x1, int x2) {
            int y = 13;
            // sala: ekran od wschodu (x 130), rzędy foteli schodkowo
            fill(129, y, 96, 129, y + 4, 111, "white_concrete");
            for (int r = 0; r < 7; r++) {
                int x = 125 - r * 3;
                int h = r / 2;
                fill(x - 2, y, 95, x, y + h - 1, 111, "red_terracotta");
                for (int z = 96; z <= 110; z++) {
                    if (z == 103) {
                        continue;
                    }
                    set(x, y + h, z, "red_nether_brick_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]");
                }
            }
            for (int z = 96; z <= 110; z += 7) {
                set(110, 18, z, "redstone_lamp[lit=false]");
            }
            // kasa kina w korytarzu przy wejściu
            prop(99, y, 95, "jack_o_lantern", "north");
            prop(100, y, 95, "jack_o_lantern", "north");
            sign(102, y + 2, 94, "north", "", "KINO", "\"ODLOT\"", "");
        }

        // ------------------------------------------------------------------ atrium: fontanna, ruchome schody, kładka

        private void atrium() {
            for (int fl : new int[]{6, 12}) {
                fill(VX1, fl, VZ1, VX2, fl, VZ2, "air");
                for (int x = VX1 - 1; x <= VX2 + 1; x++) {
                    set(x, fl + 1, VZ1 - 1, "iron_bars[east=true,north=false,south=false,waterlogged=false,west=true]");
                    set(x, fl + 1, VZ2 + 1, "iron_bars[east=true,north=false,south=false,waterlogged=false,west=true]");
                }
                for (int z = VZ1; z <= VZ2; z++) {
                    set(VX1 - 1, fl + 1, z, "iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]");
                    set(VX2 + 1, fl + 1, z, "iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]");
                }
            }
            // fontanna
            fill(64, 1, 62, 75, 1, 67, "polished_andesite");
            fill(65, 1, 63, 74, 1, 66, "water[level=0]");
            fill(65, 0, 63, 74, 0, 66, "prismarine_bricks");
            fill(69, 1, 64, 70, 3, 65, "polished_diorite");
            set(69, 4, 64, "end_rod[facing=up]");
            set(70, 4, 65, "end_rod[facing=up]");
            set(66, 1, 64, "lily_pad");
            // drzewo w donicy
            fill(50, 1, 63, 52, 1, 66, "polished_andesite");
            set(51, 2, 64, "oak_log[axis=y]");
            set(51, 3, 64, "oak_log[axis=y]");
            fill(50, 4, 63, 52, 5, 65, "oak_leaves[distance=1,persistent=true,waterlogged=false]");
            // ruchome schody parter -> 1 piętro (x 40-45, z 62-63) i podest do galerii północnej
            escalator(40, 0, 62, true);
            fill(46, 6, 59, 47, 6, 63, "smooth_stone");
            // ruchome schody 1 -> 2 piętro (x 94-99, z 66-67) i podest do galerii południowej
            escalator(94, 6, 66, true);
            fill(100, 12, 66, 101, 12, 70, "smooth_stone");
            // kładka na 2 piętrze
            fill(68, 12, VZ1, 71, 12, VZ2, "smooth_stone");
            for (int z = VZ1; z <= VZ2; z++) {
                set(67, 13, z, "glass_pane[east=false,north=true,south=true,waterlogged=false,west=false]");
                set(72, 13, z, "glass_pane[east=false,north=true,south=true,waterlogged=false,west=false]");
            }
            fill(68, 13, VZ1 - 1, 71, 13, VZ1 - 1, "air");
            fill(68, 13, VZ2 + 1, 71, 13, VZ2 + 1, "air");
            // ławki i kosze w pasażu
            for (int x = 22; x <= 118; x += 16) {
                if (x >= 60 && x <= 80) {
                    continue;
                }
                prop(x, 1, PZ1 + 1, "creeper_wall_head".equals("") ? KARTONY : Furniture.LAWKA, "south");
                prop(x + 1, 1, PZ1 + 1, Furniture.LAWKA, "south");
                prop(x + 2, 1, PZ1 + 1, Furniture.LAWKA, "south");
                prop(x + 4, 1, PZ1 + 1, "composter", "south");
            }
            // obozowisko przy fontannie
            f.camp(58, 1, 69, "east");
            f.bed(56, 1, 66, "south", "green");
            f.camp(95, 1, 60, "east");
            f.bed(98, 1, 59, "east", "brown");
        }

        private void escalator(int x0, int y0, int z0, boolean east) {
            for (int k = 0; k < 6; k++) {
                for (int z = z0; z <= z0 + 1; z++) {
                    set(x0 + k, y0 + 1 + k, z, "smooth_quartz_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
                    fill(x0 + k, y0 + 1, z, x0 + k, y0 + k, z, "iron_block");
                }
                set(x0 + k, y0 + 2 + k, z0 - 1, "black_stained_glass_pane[east=true,north=false,south=false,waterlogged=false,west=true]");
                set(x0 + k, y0 + 2 + k, z0 + 2, "black_stained_glass_pane[east=true,north=false,south=false,waterlogged=false,west=true]");
            }
        }

        // ------------------------------------------------------------------ dach

        private void roof() {
            int y = ROOF + 1;
            // świetlik nad atrium
            for (int x = VX1; x <= VX2; x++) {
                for (int z = VZ1; z <= VZ2; z++) {
                    boolean collapsed = x >= 82 && x <= 90;
                    set(x, ROOF, z, collapsed ? "air" : (x + z) % 5 == 0 ? "iron_bars" : "glass");
                }
            }
            // gruz pod zawalonym fragmentem
            for (int x = 81; x <= 91; x++) {
                for (int z = VZ1; z <= VZ2; z++) {
                    if (chance(0.5) && air(x, 1, z)) {
                        set(x, 1, z, rubble.next());
                        if (chance(0.3) && air(x, 2, z)) {
                            set(x, 2, z, "glass");
                        }
                    }
                }
            }
            // maszynownia na skrzydle B
            fill(94, y, 96, 103, y + 3, 104, "light_gray_concrete");
            fill(95, y, 97, 102, y + 2, 103, "air");
            fill(98, y, 96, 99, y + 1, 96, "air");
            prop(96, y, 98, MASZYNA, "east");
            prop(96, y, 101, MASZYNA, "east");
            prop(101, y, 99, "sticky_piston", "west");
            prop(101, y, 102, Furniture.BEBEN_KABLA, "west");
            // wentylatory i kominki
            for (int x = 20; x <= 120; x += 25) {
                fill(x, y, 50, x + 1, y + 1, 51, "iron_block");
                set(x, y + 2, 50, "iron_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]");
            }
            // billboard
            fill(40, y, 46, 40, y + 7, 46, "iron_bars");
            fill(52, y, 46, 52, y + 7, 46, "iron_bars");
            fill(39, y + 5, 45, 53, y + 8, 45, "orange_concrete");
            sign(46, y + 6, 44, "north", "", "KOMETA", "ZAPRASZA", "");
            // gniazdo snajpera nad wejściem wschodnim
            for (int x = 122; x <= 129; x++) {
                prop(x, y, 58, WORKI, "north");
            }
            for (int z = 58; z <= 64; z++) {
                prop(129, y, z, WORKI, "east");
            }
            f.camp(124, y, 62, "west");
            f.bed(121, y, 64, "west", "brown");
            set(125, y, 60, "lantern[hanging=false,waterlogged=false]");
        }

        // ------------------------------------------------------------------ podwórze dostaw

        private void yard() {
            // rampy rozładunkowe przy południowej ścianie skrzydła A
            for (int x = 22; x <= 86; x += 10) {
                fill(x, 1, 86, x + 4, 1, 88, "smooth_stone");
                fill(x + 1, 1, 89, x + 3, 1, 89, "smooth_stone_slab[type=bottom,waterlogged=false]");
            }
            // ciężarówki pod rampami
            vehicle(34, 1, 94, false, "wrak_star_266");
            vehicle(64, 1, 94, false, "wrak_zuk");
            // kontenery
            fill(60, 1, 104, 71, 3, 107, "red_terracotta");
            fill(61, 1, 105, 70, 2, 106, "air");
            fill(71, 1, 105, 71, 2, 106, "air");
            fill(10, 1, 100, 21, 3, 103, "blue_terracotta");
            // kosze, palety, opony
            for (int x = 8; x <= 86; x += 9) {
                if (chance(0.6)) {
                    prop(x, 1, 110, "composter", "north");
                }
                if (chance(0.5)) {
                    prop(x + 3, 1, 92, PALETA, "south");
                }
            }
            prop(54, 1, 112, OPONY, "north");
            prop(55, 1, 112, OPONY, "north");
            prop(80, 1, 100, BUTLE, "west");
            sign(86, 2, 113, "north", "", "DOSTAWY", "TYLKO", "");
        }

        // ------------------------------------------------------------------ zniszczenia

        private void damage() {
            // dziury w stropach (skróty dla graczy) z gruzem na dole
            int[][] holes = {{34, 6, 59}, {104, 6, 70}, {44, 12, 70}, {88, 12, 59}, {25, 6, 64}, {115, 12, 64}};
            for (int[] h : holes) {
                fill(h[0], h[1], h[2], h[0] + 1, h[1], h[2] + 1, "air");
                for (int x = h[0] - 1; x <= h[0] + 2; x++) {
                    for (int z = h[2] - 1; z <= h[2] + 2; z++) {
                        if (chance(0.5) && air(x, h[1] - 5, z) && Weathering.isFullBlock(get(x, h[1] - 6, z))) {
                            set(x, h[1] - 5, z, rubble.next());
                        }
                    }
                }
            }
            // zawalony fragment ściany frontowej skrzydła B od podwórza
            for (int x = 92; x <= 97; x++) {
                for (int y = 1; y <= 4 - (x - 92) / 2; y++) {
                    set(x, y, BZ2, "air");
                }
                set(x, 1, BZ2 + 1, rubble.next());
            }
            // pajęczyny i pnącza
            for (int i = 0; i < 160; i++) {
                int x = AX1 + 1 + rnd.nextInt(AX2 - AX1 - 1);
                int z = AZ1 + 1 + rnd.nextInt(BZ2 - AZ1 - 1);
                int fl = FLOOR[rnd.nextInt(3)];
                if (!inside(x, z) || !air(x, fl + 5, z) || air(x, fl + 6, z)) {
                    continue;
                }
                set(x, fl + 5, z, chance(0.6) ? "cobweb" : "vine[east=false,north=false,south=false,up=true,west=false]");
            }
            // gruz i śmieci na pasażu
            for (int i = 0; i < 90; i++) {
                int x = 12 + rnd.nextInt(116);
                int z = PZ1 + rnd.nextInt(PZ2 - PZ1 + 1);
                int fl = FLOOR[rnd.nextInt(3)];
                if (freeFloor(x, fl + 1, z) && !atrium(x, z)) {
                    set(x, fl + 1, z, chance(0.5) ? "gravel" : chance(0.5) ? "dead_bush" : "brown_carpet");
                }
            }
            f.traces(12, PZ1, 128, PZ2, 1, 6, 6);
            f.traces(91, 73, 130, 105, 1, 3, 4);
            f.traces(12, PZ1, 128, PZ2, 7, 3, 4);
        }

        // ------------------------------------------------------------------ loot

        private void loot() {
            String[][] northKinds = {
                    {"galeria-apteka", "galeria-jubiler", "galeria-sklep", "galeria-jedzenie", null, "galeria-jubiler", "galeria-sklep", "galeria-elektronika", "galeria-militaria"},
                    {"galeria-sklep", "galeria-sklep", "galeria-jedzenie", "galeria-sklep", null, "galeria-jubiler", "galeria-elektronika", "galeria-sklep", "galeria-biuro"},
                    {"galeria-sklep", "galeria-zaplecze", "galeria-sklep", "galeria-sklep", null, "galeria-zaplecze", "galeria-sklep", "galeria-elektronika", "galeria-zaplecze"}};
            for (int fi = 0; fi < 3; fi++) {
                int y = FLOOR[fi] + 1;
                for (int i = 0; i + 1 < NORTH_WALLS.length; i++) {
                    String pool = northKinds[fi][i];
                    if (pool == null) {
                        continue;
                    }
                    int a = NORTH_WALLS[i] + 1;
                    int b = NORTH_WALLS[i + 1] - 1;
                    crateIn(a, 49, b, 55, y, "south", pool);
                    crateIn(a, 45, b, 47, y, "south", "galeria-zaplecze");
                }
                for (int i = 0; i + 1 < SOUTH_WALLS.length; i++) {
                    int a = SOUTH_WALLS[i] + 1;
                    int b = SOUTH_WALLS[i + 1] - 1;
                    crateIn(a, 73, b, 80, y, "north", fi == 0 ? "galeria-sklep" : chance(0.3) ? "galeria-elektronika" : "galeria-sklep");
                    if (chance(0.6)) {
                        crateIn(a, 82, b, 84, y, "north", "galeria-zaplecze");
                    }
                }
            }
            // Maximarket, zaplecze, lodówki
            crateIn(92, 78, 129, 104, 1, "north", "galeria-hipermarket");
            crateIn(92, 78, 129, 104, 1, "north", "galeria-hipermarket");
            crateIn(92, 107, 123, 112, 1, "north", "galeria-zaplecze");
            crateIn(92, 107, 123, 112, 1, "north", "galeria-zaplecze");
            crateIn(125, 107, 130, 112, 1, "west", "galeria-biuro");
            crateIn(92, 80, 93, 100, 1, "east", "lodowki");
            // 1 i 2 piętro skrzydła B
            crateIn(92, 74, 129, 91, 7, "north", "galeria-elektronika");
            crateIn(92, 74, 129, 91, 7, "north", "galeria-elektronika");
            crateIn(92, 95, 112, 110, 7, "north", "galeria-sklep");
            crateIn(94, 74, 129, 91, 13, "north", "galeria-jedzenie");
            crateIn(94, 74, 129, 91, 13, "north", "galeria-jedzenie");
            crateIn(92, 95, 108, 111, 13, "north", "galeria-sklep");
            // biura zarządu i ochrony
            crateIn(60, 45, 79, 50, 13, "south", "galeria-biuro");
            crateIn(60, 52, 79, 56, 13, "south", "galeria-biuro");
            crateIn(9, 52, 16, 56, 1, "east", "galeria-biuro");
            // liczarnia herszta
            crate(12, GB + 1, 79, "east", "galeria-skarbiec");
            crate(23, GB + 1, 73, "west", "galeria-skarbiec");
            // garaż, rampa, podwórze, parking, dach
            crateIn(30, 47, 110, 82, GB + 1, "north", "galeria-parking");
            crateIn(30, 47, 110, 82, GB + 1, "north", "galeria-parking");
            crate(104, GB + 1, 47, "west", "paliwo");
            crateIn(6, 88, 86, 112, 1, "north", "plac");
            crateIn(6, 88, 86, 112, 1, "north", "plac");
            crateIn(4, 3, 135, 35, 1, "north", "galeria-parking");
            crate(98, ROOF + 1, 102, "north", "galeria-dach");
            crate(127, ROOF + 1, 60, "west", "galeria-dach");
            crate(70, ROOF + 1, 76, "north", "zrzut");
        }

        // ------------------------------------------------------------------ gang

        /** Strażnik: znacznik w podanym miejscu albo w najbliższej wolnej kratce obok (łóżka są w pobliżu). */
        private void guard(int x, int y, int z, String facing, String kit) {
            for (int r = 0; r <= 5; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == r && freeFloor(x + dx, y, z + dz)) {
                            crate(x + dx, y, z + dz, facing, "npc-" + kit);
                            return;
                        }
                    }
                }
            }
        }

        private void guards() {
            String b = "bandyta";
            guard(70, 1, 38, "north", b);   // barykada na parkingu
            guard(70, 1, 50, "north", b);   // hol
            guard(60, 1, 60, "east", b);    // pasaż przy fontannie
            guard(80, 1, 70, "west", b);
            guard(100, 13, 80, "south", b); // food court
            guard(120, 13, 84, "west", b);
            guard(126, ROOF + 1, 60, "north", b); // snajper na dachu
            guard(110, GB + 1, 49, "north", b);   // rampa garażu
            guard(17, GB + 1, 77, "east", "herszt");
        }

        private void stories() {
            f.graffiti(60, 45, 79, 56, 2, "TERYTORIUM", "KOMETY.", "KTO WEJDZIE,", "TEN PŁACI.");
            f.graffiti(20, 73, 88, 84, 2, "WSZYSTKO", "WYNIEŚLI.", "ZOSTAŁA", "KRATA.");
            f.graffiti(92, 74, 129, 92, 14, "STOLIK", "ZAJĘTY", "OD 1989.", "");
            sign(14, 4, 58, "south", "", "KLATKA A", "GARAŻ · DACH", "");
            sign(127, 4, 58, "south", "", "KLATKA B", "GARAŻ · DACH", "");
            f.graffiti(9, 45, 16, 50, 8, "SCHODAMI", "NA DACH.", "WINDA NIE", "DZIAŁA.");
        }
    }
}
