package pl.axon.structure.generator;

import pl.axon.structure.api.Entrance;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;
import pl.axon.structure.core.Traits;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static pl.axon.structure.generator.Furniture.FOTEL;
import static pl.axon.structure.generator.Furniture.GRUZ;
import static pl.axon.structure.generator.Furniture.KALORYFER;
import static pl.axon.structure.generator.Furniture.KANAPA;
import static pl.axon.structure.generator.Furniture.KARTONY;
import static pl.axon.structure.generator.Furniture.KOMODA;
import static pl.axon.structure.generator.Furniture.LAMPA;
import static pl.axon.structure.generator.Furniture.LODOWKA_DOMOWA;
import static pl.axon.structure.generator.Furniture.OPONY;
import static pl.axon.structure.generator.Furniture.PRALKA;
import static pl.axon.structure.generator.Furniture.STOL;
import static pl.axon.structure.generator.Furniture.SZAFA;
import static pl.axon.structure.generator.Furniture.TOKARKA;
import static pl.axon.structure.generator.Furniture.ZABAWKI;

/**
 * Osiedle Słoneczne: kawałek blokowiska z wielkiej płyty. Dwa czteropiętrowe bloki z dwiema klatkami (blok 3 od
 * ulicy, blok 4 od południa) i pięciopiętrowy punktowiec (blok 5) stoją wokół podwórka z trzepakiem, piaskownicą,
 * huśtawką i altaną śmietnikową. Od ulicy parking z wrakami (modele), od zachodu uliczka z rzędem blaszanych garaży.
 * <p>
 * Każdy segment bloku to dwa mieszkania na piętrze (pokój z balkonem, kuchnia, łazienka, przedpokój) i klatka
 * między nimi: bieg A i bieg B na przemian, środkiem kładka między podestami, z ostatniego piętra drabina na dach.
 * Pod blokiem 3 piwnica z komórkami lokatorskimi i kanciapą dozorcy (zejście z parteru pierwszej klatki), na
 * parterze drugiej klatki sklep z wejściem od ulicy. Wschodni koniec bloku 4 jest zawalony: w drugiej klatce nie ma
 * biegu na 2 piętro, więc na 2 i 3 piętro tej klatki wchodzi się tylko po gruzowisku od podwórka (lepszy loot).
 * <p>
 * Struktura ma {@code grunt: 6} (piwnica). Wysokości w kodzie liczone są od gruntu.
 * <pre>
 *  z 0-4     ulica i chodnik (wjazd od północy x 22)
 *  x 2-40    parking z wrakami, z 5-26
 *  x 46-94   blok 3, z 5-16 (front na południe), piwnica y -5..-1
 *  x 4-28    blok 5 (punktowiec, 5 pięter), z 30-41 (front na południe)
 *  x 30-94   podwórko, z 18-58
 *  x 46-94   blok 4, z 60-71 (front na północ), zawalony koniec x 86-94, gruzowisko z 51-59
 *  z 73-77   uliczka od zachodu (wjazd x 0), garaże x 2-38 / z 78-83
 * </pre>
 */
public final class HousingEstateStructure implements StructureDefinition {

    private static final int WIDTH = 96;
    private static final int DEPTH = 84;
    private static final int G = 6;
    private static final int HEIGHT = G + 26;

    /** Wysokość kondygnacji: strop w y = 4 * piętro, chodzi się po y + 1. */
    private static final int STOREY = 4;
    /** Szerokość segmentu z jedną klatką (ściany szczytowe wspólne). */
    private static final int SEGMENT = 24;

    @Override
    public String id() {
        return "osiedle";
    }

    @Override
    public String displayName() {
        return "Osiedle Słoneczne";
    }

    @Override
    public String description() {
        return "Blokowisko z wielkiej płyty: dwa bloki i punktowiec wokół podwórka, piwnice z komórkami, sklep, "
                + "parking z wrakami, blaszane garaże i zawalony koniec bloku z najlepszym lootem";
    }

    @Override
    public Blueprint build(Random random) {
        Traits defaults = Traits.defaults();
        Traits traits = new Traits(List.of(new Entrance(22, 0, "north"), new Entrance(0, 75, "west")), true, null,
                new LinkedHashSet<>(List.of("rownina", "srodek")), defaults.climates(), false, Map.of());
        return new Builder(random).build().traits(traits);
    }

    /** Blok: x0 to zachodnia ściana, front to ściana z wejściami, s = +1 gdy tył bloku leży dalej na południe. */
    private record Slab(int x0, int segments, int front, int s, int storeys) {
        int x1() {
            return x0 + SEGMENT * segments;
        }

        int z(int v) {
            return front + s * v;
        }

        int zMin() {
            return Math.min(z(0), z(11));
        }

        int zMax() {
            return Math.max(z(0), z(11));
        }

        int roof() {
            return STOREY * storeys;
        }

        /** Kierunek od frontu do tyłu. */
        String back() {
            return s > 0 ? "south" : "north";
        }

        String fore() {
            return s > 0 ? "north" : "south";
        }
    }

    private static final class Builder {
        private final Random rnd;
        private final Blueprint bp = new Blueprint(WIDTH, HEIGHT, DEPTH);
        private final Furniture f;
        private final Palette rock;
        private final Palette panel;
        private final Palette cellar;
        private final Palette rubble;
        private final List<Runnable> residents = new ArrayList<>();
        /** Płaty trawy i wydeptanej ziemi, łaty na asfalcie (zamiast losowania każdego bloku). */
        private final Patches lawnPatches;
        private final Patches tarPatches;

        private final Slab blok3 = new Slab(46, 2, 16, -1, 4);
        private final Slab blok4 = new Slab(46, 2, 60, 1, 4);
        private final Slab blok5 = new Slab(4, 1, 41, -1, 5);

        Builder(Random rnd) {
            this.rnd = rnd;
            this.f = new Furniture(bp, G, rnd);
            lawnPatches = new Patches(rnd, 8);
            tarPatches = new Patches(rnd, 6);
            rock = new Palette(rnd).add("stone", 30).add("andesite", 2).add("tuff", 1);
            panel = new Palette(rnd).add("light_gray_concrete", 50).add("smooth_stone", 1);
            cellar = new Palette(rnd).add("stone_bricks", 30).add("cracked_stone_bricks", 1)
                    .add("cracked_stone_bricks", 1);
            rubble = new Palette(rnd).add("cobblestone", 5).add("light_gray_concrete", 4).add("gravel", 2)
                    .add("andesite", 2).add("cracked_stone_bricks", 1);
        }

        Blueprint build() {
            bp.ground(G);
            terrain();
            street();
            parking();
            slab(blok3);
            basement(blok3);
            shop(blok3);
            slab(blok5);
            antenna(blok5);
            slab(blok4);
            collapse(blok4);
            courtyard();
            garages();
            npcs();
            residents.forEach(Runnable::run);
            // skrzynie, pod którymi nie ma podłogi (wyrwa w bloku 4), znikają
            bp.spawnPoints().removeIf(p -> !p.pool().startsWith("punkt-") && !p.pool().startsWith("npc-")
                    && bp.isAir(p.pos().x(), p.pos().y() - 1, p.pos().z()));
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

        private String tar(int x, int z) {
            return tarPatches.pick(x, z, 0.74, "black_concrete", 0.9, "gray_concrete", "cobblestone");
        }

        private static String stairs(String mat, String facing) {
            return mat + "_stairs[facing=" + facing + ",half=bottom,shape=straight,waterlogged=false]";
        }

        private static String slabState(String mat, String type) {
            return mat + "_slab[type=" + type + ",waterlogged=false]";
        }

        private static String ladder(String facing) {
            return "ladder[facing=" + facing + ",waterlogged=false]";
        }

        private void door(int x, int y, int z, String type, String facing, String hinge, boolean open) {
            String props = "facing=" + facing + ",hinge=" + hinge + ",open=" + open + ",powered=false";
            set(x, y, z, type + "[half=lower," + props + "]");
            set(x, y + 1, z, type + "[half=upper," + props + "]");
        }

        private String pane() {
            double v = rnd.nextDouble();
            return v < 0.5 ? "glass_pane" : v < 0.85 ? "air" : "brown_stained_glass_pane";
        }

        private void bed(int x, int y, int z, String facing) {
            f.bed(x, y, z, facing, pick("brown", "light_gray", "orange", "green"));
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
                        fill(px, base, pz, px, py - 1, pz, "polished_andesite");
                    }
                    set(px, py, pz, stairs("stone_brick", dir));
                }
            }
        }

        private void traces(int x1, int z1, int x2, int z2, int y, int blood, int papers) {
            f.traces(Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2), y, blood, papers);
        }

        private void graffiti(int x1, int z1, int x2, int z2, int y, String... lines) {
            f.graffiti(Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2), y, lines);
        }

        private void tree(int x, int z, boolean birch) {
            String log = birch ? "birch_log[axis=y]" : "oak_log[axis=y]";
            String leaves = (birch ? "birch" : "oak") + "_leaves[distance=7,persistent=true,waterlogged=false]";
            int h = 4 + rnd.nextInt(2);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = h - 2; dy <= h + 1; dy++) {
                        int r = Math.abs(dx) + Math.abs(dz);
                        if (r <= (dy == h + 1 ? 1 : 3) && air(x + dx, dy, z + dz) && chance(0.9)) {
                            set(x + dx, dy, z + dz, leaves);
                        }
                    }
                }
            }
            fill(x, 1, z, x, h, z, log);
        }

        private void lampPost(int x, int z) {
            fill(x, 1, z, x, 3, z, "iron_bars");
            set(x, 4, z, "redstone_lamp[lit=" + chance(0.3) + "]");
        }

        // ------------------------------------------------------------------ teren, ulica, parking

        private void terrain() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    fill(x, -G, z, x, -4, z, rock);
                    fill(x, -3, z, x, -1, z, "dirt");
                    set(x, 0, z, lawnPatches.pick(x, z, 0.78, "grass_block", 0.86, "coarse_dirt", "dirt"));
                    if (chance(0.06)) {
                        set(x, 1, z, chance(0.8) ? "short_grass" : pick("fern", "dandelion", "poppy"));
                    }
                }
            }
        }

        private void street() {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z <= 3; z++) {
                    set(x, 0, z, tar(x, z));
                    set(x, 1, z, "air");
                }
                set(x, 0, 4, chance(0.9) ? "smooth_stone" : "cracked_stone_bricks");
                set(x, 1, 4, "air");
                if (x % 4 < 2) {
                    set(x, 0, 2, "white_concrete");
                }
            }
            for (int x : new int[]{8, 44, 68, 92}) {
                lampPost(x, 4);
            }
            // uliczka do garaży od zachodu
            for (int x = 0; x <= 44; x++) {
                for (int z = 73; z <= 77; z++) {
                    set(x, 0, z, tar(x, z));
                    set(x, 1, z, "air");
                }
            }
            bp.sign(42, 1 + G, 5, "spruce_sign[rotation=8,waterlogged=false]", "OSIEDLE", "SŁONECZNE", "", "ul. Kosmonautów");
        }

        private void parking() {
            for (int x = 2; x <= 40; x++) {
                for (int z = 5; z <= 26; z++) {
                    set(x, 0, z, tar(x, z));
                    set(x, 1, z, "air");
                }
            }
            // linie miejsc postojowych
            for (int x = 4; x <= 38; x += 4) {
                for (int z = 7; z <= 11; z++) {
                    set(x, 0, z, "white_concrete");
                }
                for (int z = 20; z <= 24; z++) {
                    set(x, 0, z, "white_concrete");
                }
            }
            // krawężnik od podwórka
            for (int z = 5; z <= 26; z++) {
                set(41, 0, z, "smooth_stone");
            }
            vehicle(6, 1, 9, false, "wrak_fiat_126p");
            vehicle(18, 1, 9, false, "wrak_polonez");
            vehicle(26, 1, 22, false, "wrak_nysa");
            vehicle(10, 1, 22, false, "wrak_fiat_126p");
            vehicle(33, 1, 16, true, "wrak_zuk");
            lampPost(2, 16);
            lampPost(40, 16);
            crate(13, 1, 15, "north", "plac");
            crate(29, 1, 7, "south", "plac");
            crate(37, 1, 25, "north", "paliwo");
            prop(14, 1, 15, OPONY, "north");
            prop(30, 1, 7, KARTONY, "south");
            set(22, 1, 15, "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]");
        }

        // ------------------------------------------------------------------ bloki z wielkiej płyty

        /** Kierunek „w stronę klatki” w mieszkaniu: A rośnie na wschód, B na zachód. */
        private static String toward(boolean a, int sign) {
            return (a ? sign : -sign) > 0 ? "east" : "west";
        }

        private void slab(Slab b) {
            int x0 = b.x0();
            int x1 = b.x1();
            int top = b.roof();
            // bryła: ściany zewnętrzne, stropy, dach z attyką
            for (int x = x0; x <= x1; x++) {
                for (int v = 0; v <= 11; v++) {
                    int z = b.z(v);
                    boolean edge = x == x0 || x == x1 || v == 0 || v == 11;
                    set(x, 0, z, edge ? "gray_concrete" : "polished_andesite");
                    if (edge) {
                        fill(x, 1, z, x, top, z, panel);
                        for (int k = 1; k < b.storeys(); k++) {
                            set(x, STOREY * k, z, "gray_concrete");
                        }
                        set(x, top + 1, z, slabState("smooth_stone", "bottom"));
                    } else {
                        fill(x, 1, z, x, top - 1, z, "air");
                        for (int k = 1; k < b.storeys(); k++) {
                            set(x, STOREY * k, z, "light_gray_concrete");
                        }
                        set(x, top, z, chance(0.9) ? "gray_concrete" : "gravel");
                    }
                }
            }
            for (int s = 0; s < b.segments(); s++) {
                int sx = x0 + SEGMENT * s;
                // ściany klatki i ściana między segmentami
                for (int wx : new int[]{sx + 9, sx + 15, sx + SEGMENT}) {
                    for (int v = 1; v <= 10; v++) {
                        fill(wx, 1, b.z(v), wx, top - 1, b.z(v), panel);
                    }
                }
                for (int k = 0; k < b.storeys(); k++) {
                    flat(b, sx, k, true);
                    flat(b, sx, k, false);
                }
                stairwell(b, sx, s);
            }
            // kominy wentylacyjne i skrzynie na dachu
            for (int i = 0; i < b.segments() * 3; i++) {
                int x = x0 + 3 + rnd.nextInt(x1 - x0 - 5);
                int z = b.z(3 + rnd.nextInt(6));
                if (air(x, top + 1, z)) {
                    fill(x, top + 1, z, x, top + 2, z, "bricks");
                    set(x, top + 3, z, slabState("smooth_stone", "bottom"));
                }
            }
            crate(x0 + 4, top + 1, b.z(9), b.fore(), "dach");
            if (chance(0.5)) {
                crate(x1 - 4, top + 1, b.z(2), b.back(), "dach");
            }
            graffiti(x0, b.z(0) - b.s(), x1, b.z(0) - b.s(), 1, pick("HWDP", "LEGIA", "KTO TU BYŁ", "JP", "SŁONECZNE"));
        }

        private int ux(int sx, boolean a, int u) {
            return a ? sx + 1 + u : sx + SEGMENT - 1 - u;
        }

        /** Mieszkanie: przedpokój, pokój z balkonem od frontu, kuchnia od tyłu, łazienka. */
        private void flat(Slab b, int sx, int k, boolean a) {
            int y = STOREY * k;
            int w = y + 1;
            boolean cut = b == blok4 && sx > b.x0() && !a && k >= 2;
            boolean shopHere = b == blok3 && sx > b.x0() && !a && k == 0;
            int outerWall = a ? sx : sx + SEGMENT;
            boolean gable = outerWall == b.x0() || outerWall == b.x1();
            String inX = toward(a, 1);
            String outX = toward(a, -1);
            // podłogi: jedna klepka i jedne kafle na całe mieszkanie
            String wood = pick("spruce_planks", "oak_planks", "birch_planks", "dark_oak_planks");
            String tile = pick("white_terracotta", "light_gray_terracotta", "white_concrete");
            for (int u = 0; u <= 7; u++) {
                for (int v = 1; v <= 10; v++) {
                    set(ux(sx, a, u), y, b.z(v), u >= 6 && v >= 9 ? tile : v >= 7 && u <= 4 ? tile : wood);
                }
            }
            // okna: pokój od frontu, kuchnia od tyłu, szczyty
            boolean balcony = k >= 1 && !(b == blok4 && sx > b.x0() && !a);
            for (int u : new int[]{1, 3}) {
                set(ux(sx, a, u), y + 2, b.z(0), pane());
                set(ux(sx, a, u), y + 3, b.z(0), pane());
                set(ux(sx, a, u), y + 2, b.z(11), pane());
                set(ux(sx, a, u), y + 3, b.z(11), pane());
            }
            set(ux(sx, a, 6), y + 3, b.z(11), pane());
            if (!balcony) {
                set(ux(sx, a, 2), y + 2, b.z(0), pane());
                set(ux(sx, a, 2), y + 3, b.z(0), pane());
            }
            if (gable) {
                for (int v : new int[]{3, 8}) {
                    set(outerWall, y + 2, b.z(v), pane());
                    set(outerWall, y + 3, b.z(v), pane());
                }
            }
            if (shopHere) {
                return;
            }
            // ściany działowe: u5 (pokój/kuchnia od przedpokoju), v6 (pokój/kuchnia), v8 (łazienka)
            for (int v = 1; v <= 10; v++) {
                fill(ux(sx, a, 5), w, b.z(v), ux(sx, a, 5), y + 3, b.z(v), "white_concrete");
            }
            for (int u = 0; u <= 4; u++) {
                fill(ux(sx, a, u), w, b.z(6), ux(sx, a, u), y + 3, b.z(6), "white_concrete");
            }
            for (int u = 6; u <= 7; u++) {
                fill(ux(sx, a, u), w, b.z(8), ux(sx, a, u), y + 3, b.z(8), "white_concrete");
            }
            fill(ux(sx, a, 5), w, b.z(3), ux(sx, a, 5), w + 1, b.z(3), "air");
            fill(ux(sx, a, 5), w, b.z(7), ux(sx, a, 5), w + 1, b.z(7), "air");
            fill(ux(sx, a, 7), w, b.z(8), ux(sx, a, 7), w + 1, b.z(8), "air");
            // drzwi w każdym przejściu (wystrój nie stawia mebli przy drzwiach, więc przejścia zostają wolne)
            door(ux(sx, a, 5), w, b.z(3), "birch_door", inX, "left", chance(0.7));
            door(ux(sx, a, 5), w, b.z(7), "birch_door", inX, "right", chance(0.8));
            door(ux(sx, a, 7), w, b.z(8), "birch_door", b.back(), "left", chance(0.7));
            // drzwi z klatki (podest frontowy)
            int doorX = a ? sx + 9 : sx + 15;
            String doorType = chance(0.75) ? "spruce_door" : "dark_oak_door";
            door(doorX, w, b.z(1), doorType, toward(a, 1), "right", chance(0.55));
            if (balcony) {
                balcony(b, sx, a, y);
            }
            if (cut) {
                // zawalone piętra: gruz zamiast mebli, lepszy loot
                for (int i = 0; i < 5; i++) {
                    int u = rnd.nextInt(5);
                    int v = 1 + rnd.nextInt(10);
                    if (air(ux(sx, a, u), w, b.z(v)) && v != 6) {
                        prop(ux(sx, a, u), w, b.z(v), GRUZ, pick("north", "south", "east", "west"));
                    }
                }
                crate(ux(sx, a, 1), w, b.z(9), b.fore(), "pietro");
                crate(ux(sx, a, 4), w, b.z(2), b.back(), "pietro");
                return;
            }
            boolean looted = chance(0.3);
            // łazienka: kibel, pralka, umywalka
            f.toilet(ux(sx, a, 6), w, b.z(10), b.back());
            if (!looted) {
                prop(ux(sx, a, 7), w, b.z(10), PRALKA, b.fore());
            }
            f.sink(ux(sx, a, 6), w, b.z(9), outX);
            // kuchnia: kuchenka, zlew, lodówka, stół
            f.stove(ux(sx, a, 0), w, b.z(10), b.fore());
            f.sink(ux(sx, a, 1), w, b.z(10), b.back());
            if (!looted) {
                prop(ux(sx, a, 4), w, b.z(10), LODOWKA_DOMOWA, b.fore());
                prop(ux(sx, a, 2), w, b.z(8), STOL, "south");
            }
            prop(ux(sx, a, 0), w, b.z(7), KALORYFER, inX);
            // pokój: wersalka, meblościanka, kanapa, fotel
            bed(ux(sx, a, 0), w, b.z(4), b.back());
            if (!looted) {
                prop(ux(sx, a, 2), w, b.z(5), SZAFA, b.fore());
                prop(ux(sx, a, 3), w, b.z(5), KOMODA, b.fore());
                prop(ux(sx, a, 4), w, b.z(1), FOTEL, b.back());
                prop(ux(sx, a, 4), w, b.z(4), KANAPA, outX);
            } else {
                prop(ux(sx, a, 3), w, b.z(4), KARTONY, b.fore());
                traces(ux(sx, a, 0), b.z(1), ux(sx, a, 4), b.z(5), w, 1, 3);
            }
            if (chance(0.4)) {
                prop(ux(sx, a, 7), w, b.z(7), LAMPA, b.fore());
            }
            String pool = k == b.storeys() - 1 && chance(0.35) ? "pietro" : "mieszkanie";
            int[][] spots = {{1, 1}, {3, 9}, {6, 4}, {6, 7}};
            for (int[] p : spots) {
                if (air(ux(sx, a, p[0]), w, b.z(p[1])) && air(ux(sx, a, p[0]), w + 1, b.z(p[1]))) {
                    crate(ux(sx, a, p[0]), w, b.z(p[1]), pick("north", "south", "east", "west"), pool);
                    break;
                }
            }
        }

        /** Balkon przed pokojem: płyta, barierka z krat, drzwi balkonowe. */
        private void balcony(Slab b, int sx, boolean a, int y) {
            for (int u = 0; u <= 4; u++) {
                for (int v = -2; v <= -1; v++) {
                    set(ux(sx, a, u), y, b.z(v), "gray_concrete");
                    boolean rail = v == -2 || u == 0 || u == 4;
                    set(ux(sx, a, u), y + 1, b.z(v), rail ? (chance(0.9) ? "iron_bars" : "air") : "air");
                }
            }
            door(ux(sx, a, 2), y + 1, b.z(0), "birch_door", b.fore(), "left", chance(0.5));
            if (chance(0.3)) {
                prop(ux(sx, a, 1), y + 1, b.z(-1), chance(0.5) ? KARTONY : ZABAWKI, b.back());
            }
        }

        /** Klatka: biegi A i B na przemian, kładka środkiem, drabina na dach. */
        private void stairwell(Slab b, int sx, int seg) {
            int c = sx + 10;
            int top = b.roof();
            for (int k = 0; k < b.storeys(); k++) {
                int y = STOREY * k;
                for (int x = c; x <= c + 4; x++) {
                    for (int v = 1; v <= 10; v++) {
                        set(x, y, b.z(v), "polished_andesite");
                    }
                }
                // okienko klatki od tyłu
                set(c + 2, y + 2, b.z(11), pane());
                set(c + 2, y + 3, b.z(11), pane());
                if (chance(0.5)) {
                    set(c + 2, y + 3, b.z(1), "lantern[hanging=true,waterlogged=false]");
                }
            }
            boolean ruined = b == blok4 && seg == 1;
            for (int k = 0; k < b.storeys() - 1; k++) {
                int y = STOREY * k;
                if (k % 2 == 0) {
                    flight(c, y + 1, b.z(3), 4, b.back(), 2, y);
                } else if (!(ruined && k == 1)) {
                    flight(c + 3, y + 1, b.z(6), 4, b.fore(), 2, y);
                } else {
                    // urwany bieg: kikut i gruz
                    set(c + 3, y + 1, b.z(6), stairs("stone_brick", b.fore()));
                    set(c + 4, y + 1, b.z(5), "cobblestone");
                    prop(c + 4, y + 1, b.z(4), GRUZ, b.fore());
                }
            }
            // wejście do klatki
            door(c + 2, 1, b.z(0), "dark_oak_door", b.fore(), "left", chance(0.6));
            set(c + 2, 3, b.z(0), "air");
            set(c + 2, 3, b.z(-1), slabState("smooth_stone", "top"));
            set(c + 1, 3, b.z(-1), slabState("smooth_stone", "top"));
            set(c + 3, 3, b.z(-1), slabState("smooth_stone", "top"));
            set(c + 2, 0, b.z(-1), "smooth_stone");
            sign(c + 3, 2, b.z(-1), b.fore(), "Klatka " + (seg + 1), "", "Dozorca:", "piwnica");
            // drabina na dach z ostatniego piętra
            int last = STOREY * (b.storeys() - 1);
            for (int y = last + 1; y <= top; y++) {
                set(c + 4, y, b.z(10), ladder(b.fore()));
            }
            set(c + 4, top + 1, b.z(10), "air");
        }

        // ------------------------------------------------------------------ piwnica i sklep bloku 3

        private void basement(Slab b) {
            int x0 = b.x0();
            int x1 = b.x1();
            for (int x = x0; x <= x1; x++) {
                for (int v = 0; v <= 11; v++) {
                    int z = b.z(v);
                    boolean edge = x == x0 || x == x1 || v == 0 || v == 11;
                    set(x, -5, z, "polished_andesite");
                    if (edge) {
                        fill(x, -4, z, x, -1, z, cellar);
                    } else {
                        fill(x, -4, z, x, -1, z, "air");
                        if (v <= 7) {
                            set(x, -5, z, "stone_bricks");
                        }
                    }
                }
            }
            // zejście z parteru pierwszej klatki (wolne kolumny c+3..c+4)
            int c = x0 + 10;
            flight(c + 3, -4, b.z(7), 5, b.fore(), 2, -5);
            // ściana komórek (v7) i przegrody co 4 kratki
            for (int x = x0 + 1; x < x1; x++) {
                if (x == c + 3 || x == c + 4) {
                    continue;
                }
                fill(x, -4, b.z(7), x, -1, b.z(7), "spruce_planks");
            }
            // przegrody komórek; za zejściem (x0+16..x0+22) kanciapa dozorcy
            int[] walls = {4, 8, 12, 15, 23, 27, 31, 35, 39, 43};
            List<int[]> cells = new ArrayList<>();
            int prev = 0;
            for (int wv : walls) {
                for (int v = 1; v <= 6; v++) {
                    fill(x0 + wv, -4, b.z(v), x0 + wv, -1, b.z(v), "spruce_planks");
                }
                if (wv != 15) {
                    cells.add(new int[]{x0 + prev + 1, x0 + wv - 1});
                }
                prev = wv;
            }
            cells.add(new int[]{x0 + prev + 1, x1 - 1});
            // pod najwyższymi stopniami zejścia pełny mur
            fill(c + 3, -4, b.z(1), c + 4, -1, b.z(2), cellar);
            int kx1 = c + 6;
            int kx2 = c + 12;
            boolean kanciapa = true;
            for (int[] cell : cells) {
                int ax = cell[0];
                int bx = cell[1];
                if (ax >= kx1 && bx <= kx2) {
                    if (kanciapa) {
                        kanciapa = false;
                        door(kx1 + 1, -4, b.z(7), "spruce_door", b.back(), "left", true);
                        bed(kx1, -4, b.z(2), b.fore());
                        prop(kx2, -4, b.z(1), SZAFA, b.back());
                        prop(kx2, -4, b.z(5), STOL, "south");
                        prop(kx2 - 1, -4, b.z(5), Furniture.KRZESLO, b.back());
                        set(kx1 + 3, -1, b.z(3), "lantern[hanging=true,waterlogged=false]");
                        set(kx2, -4, b.z(3), "sticky_piston[extended=false,facing=" + b.back() + "]");
                        crate(kx1 + 3, -4, b.z(1), b.back(), "piwnica");
                        sign(kx1 + 2, -2, b.z(8), b.back(), "DOZORCA", "", "Klucze do", "komórek");
                    }
                    continue;
                }
                int mid = (ax + bx) / 2;
                double r = rnd.nextDouble();
                if (r < 0.35) {
                    fill(mid, -4, b.z(7), mid, -3, b.z(7), "air");
                } else {
                    door(mid, -4, b.z(7), "spruce_door", b.back(), "left", r < 0.75);
                }
                if (chance(0.25)) {
                    set(mid, -2, b.z(7), "spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
                }
                cellContents(ax, bx, b);
            }
            // korytarz: lampy, rury, skrzynie
            for (int x = x0 + 3; x < x1; x += 8) {
                set(x, -1, b.z(9), chance(0.6) ? "lantern[hanging=true,waterlogged=false]" : "air");
            }
            for (int x = x0 + 1; x < x1; x++) {
                set(x, -1, b.z(10), "polished_andesite");
            }
            prop(x1 - 2, -4, b.z(10), Furniture.BEBEN_KABLA, b.fore());
            set(x0 + 2, -4, b.z(10), "sticky_piston[extended=false,facing=" + b.fore() + "]");
        }

        private void cellContents(int ax, int bx, Slab b) {
            double r = rnd.nextDouble();
            if (r < 0.55) {
                crate(ax, -4, b.z(1 + rnd.nextInt(3)), b.back(), "piwnica");
            }
            for (int i = 0; i < 2; i++) {
                int x = ax + rnd.nextInt(bx - ax + 1);
                int v = 1 + rnd.nextInt(4);
                if (air(x, -4, b.z(v)) && air(x, -3, b.z(v))) {
                    prop(x, -4, b.z(v), pick(KARTONY, KARTONY, OPONY, KOMODA, Furniture.SKRZYNKA_WARZYW), b.back());
                }
            }
            if (chance(0.3)) {
                set(bx, -4, b.z(5), "barrel[facing=up,open=false]");
            }
        }

        /** Sklep „SAM” na parterze drugiej klatki bloku 3, wejście od ulicy. */
        private void shop(Slab b) {
            int sx = b.x0() + SEGMENT;
            int xa = sx + 16;
            int xb = sx + 23;
            for (int x = xa; x <= xb; x++) {
                for (int v = 1; v <= 10; v++) {
                    set(x, 0, b.z(v), "white_terracotta");
                }
            }
            // zaplecze od podwórka (v1..3)
            for (int x = xa; x <= xb; x++) {
                fill(x, 1, b.z(4), x, 3, b.z(4), "white_concrete");
            }
            door(xa + 2, 1, b.z(4), "spruce_door", b.fore(), "left", true);
            // wejście od ulicy: witryna i drzwi
            for (int x = xa + 1; x <= xb - 1; x++) {
                set(x, 2, b.z(11), chance(0.4) ? "glass_pane" : "air");
                set(x, 3, b.z(11), chance(0.6) ? "glass_pane" : "air");
            }
            door(xa + 4, 1, b.z(11), "iron_door", b.back(), "left", true);
            sign(xa + 4, 4, b.z(12), b.back(), "SAM", "Społem", "", "czynne 6-18");
            // lada z kasą, regały, lodówki na napoje
            for (int x = xa + 2; x <= xa + 4; x++) {
                set(x, 1, b.z(8), "jack_o_lantern[facing=" + b.back() + "]");
            }
            set(xa + 3, 2, b.z(8), "ender_chest[facing=" + b.back() + ",waterlogged=false]");
            for (int v = 5; v <= 7; v++) {
                set(xb, 1, b.z(v), "bee_nest[facing=" + toward(false, 1) + ",honey_level=0]");
            }
            set(xa, 1, b.z(6), "calibrated_sculk_sensor[facing=east,power=0,sculk_sensor_phase=inactive,waterlogged=false]");
            set(xa, 2, b.z(6), "barrier");
            set(xa + 6, 1, b.z(10), "lodestone");
            crate(xa + 1, 1, b.z(8), b.back(), "lada");
            crate(xb, 1, b.z(9), b.fore(), "sklep");
            crate(xa + 5, 1, b.z(5), b.back(), "sklep");
            crate(xb, 1, b.z(1), b.back(), "zaplecze");
            crate(xa, 1, b.z(1), b.back(), "lodowki");
            prop(xa + 3, 1, b.z(2), KARTONY, b.back());
            prop(xb - 1, 1, b.z(2), Furniture.PALETA, b.back());
            traces(xa, b.z(10), xb, b.z(5), 1, 0, 4);
        }

        // ------------------------------------------------------------------ punktowiec i zawalony blok

        private void antenna(Slab b) {
            int x = b.x0() + 6;
            int z = b.z(6);
            int top = b.roof();
            fill(x, top + 1, z, x, top + 4, z, "iron_bars");
            for (int dx = -2; dx <= 2; dx++) {
                set(x + dx, top + 3, z, "iron_bars");
            }
            set(x, top + 5, z, "lightning_rod[facing=up,powered=false,waterlogged=false]");
            sign(b.x0() + 12, 13, b.z(-1), b.fore(), "BLOK 5", "", "", "");
        }

        /**
         * Wschodni koniec bloku 4: elewacja na 2 i 3 piętrze runęła na podwórko, strop 3 piętra i dach nad
         * mieszkaniem są zerwane. Gruzowisko od podwórka prowadzi na 2 piętro.
         */
        private void collapse(Slab b) {
            int xa = b.x1() - 6;
            int xb = b.x1() - 1;
            int top = b.roof();
            for (int x = xa; x <= xb; x++) {
                fill(x, 9, b.z(0), x, top + 1, b.z(0), "air");
                for (int v = 1; v <= 6; v++) {
                    if (chance(0.8)) {
                        set(x, top, b.z(v), "air");
                    }
                    if (v <= 4 && chance(0.7)) {
                        set(x, 12, b.z(v), "air");
                    }
                }
            }
            fill(b.x1(), 10, b.z(0), b.x1(), top + 1, b.z(4), "air");
            // gruzowisko: od y 1 (z 51) do y 8 (z 58-59)
            for (int x = xa - 1; x <= xb + 1; x++) {
                for (int i = 0; i <= 8; i++) {
                    int z = b.z(0) - 9 + i;
                    int h = Math.min(8, i + 1);
                    if (x == xa - 1 || x == xb + 1) {
                        h = Math.max(1, h - 2 - rnd.nextInt(2));
                    }
                    fill(x, 1, z, x, h, z, rubble);
                }
            }
            for (int i = 0; i < 6; i++) {
                int x = xa - 3 + rnd.nextInt(10);
                int z = b.z(0) - 12 + rnd.nextInt(4);
                if (air(x, 1, z)) {
                    set(x, 1, z, chance(0.5) ? slabState("cobblestone", "bottom") : "gravel");
                }
            }
            prop(xa - 2, 1, b.z(0) - 11, GRUZ, "north");
        }

        // ------------------------------------------------------------------ podwórko

        private void path(int x1, int z1, int x2, int z2) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    if (air(x, 1, z) || get(x, 1, z).contains("grass") || get(x, 1, z).contains("fern")
                            || get(x, 1, z).contains("dandelion") || get(x, 1, z).contains("poppy")) {
                        set(x, 1, z, "air");
                        set(x, 0, z, chance(0.85) ? "smooth_stone" : "cracked_stone_bricks");
                    }
                }
            }
        }

        private void courtyard() {
            // alejki
            path(29, 37, 94, 38);
            path(29, 27, 30, 46);
            path(14, 42, 30, 43);
            path(blok3.x0() + 12, 17, blok3.x0() + 12, 37);
            path(blok3.x0() + SEGMENT + 12, 17, blok3.x0() + SEGMENT + 12, 37);
            path(blok4.x0() + 12, 38, blok4.x0() + 12, 59);
            path(blok4.x0() + SEGMENT + 12, 38, blok4.x0() + SEGMENT + 12, 49);
            path(36, 38, 37, 72);
            path(16, 42, 16, 43);
            // piaskownica
            for (int x = 40; x <= 45; x++) {
                for (int z = 26; z <= 31; z++) {
                    boolean edge = x == 40 || x == 45 || z == 26 || z == 31;
                    set(x, 0, z, edge ? "oak_planks" : "sand");
                    set(x, 1, z, edge ? slabState("oak", "bottom") : "air");
                }
            }
            prop(43, 1, 28, ZABAWKI, "north");
            // huśtawka
            for (int x : new int[]{50, 54}) {
                fill(x, 1, 28, x, 3, 28, "iron_bars");
            }
            fill(51, 4, 28, 53, 4, 28, "iron_bars");
            for (int x : new int[]{51, 53}) {
                set(x, 3, 28, "chain[axis=y,waterlogged=false]");
                set(x, 2, 28, "chain[axis=y,waterlogged=false]");
                set(x, 1, 28, slabState("spruce", "top"));
            }
            // zjeżdżalnia
            fill(62, 1, 30, 62, 2, 30, "iron_bars");
            set(62, 3, 30, slabState("smooth_stone", "bottom"));
            set(61, 1, 30, ladder("east"));
            set(61, 2, 30, ladder("east"));
            fill(61, 0, 30, 61, 0, 30, "smooth_stone");
            set(63, 2, 30, slabState("smooth_stone", "bottom"));
            set(64, 1, 30, slabState("smooth_stone", "top"));
            set(65, 1, 30, slabState("smooth_stone", "bottom"));
            // trzepak
            for (int x : new int[]{72, 76}) {
                fill(x, 1, 31, x, 3, 31, "iron_bars");
            }
            fill(73, 3, 31, 75, 3, 31, "iron_bars");
            // karuzela (ruina)
            set(84, 1, 30, "lightning_rod[facing=up,powered=false,waterlogged=false]");
            set(84, 0, 30, "iron_block");
            // ławki przy alejce
            f.bench(48, 1, 36, 3, true, "north", "spruce");
            f.bench(66, 1, 36, 3, true, "north", "spruce");
            f.bench(52, 1, 39, 3, true, "south", "spruce");
            f.bench(78, 1, 39, 3, true, "south", "spruce");
            f.bench(31, 1, 40, 3, false, "west", "spruce");
            // altana śmietnikowa
            for (int x = 38; x <= 44; x++) {
                for (int z = 52; z <= 56; z++) {
                    boolean edge = x == 38 || x == 44 || z == 56 || z == 52;
                    set(x, 0, z, "smooth_stone");
                    if (edge && !(z == 52 && x >= 40 && x <= 42)) {
                        fill(x, 1, z, x, 2, z, "bricks");
                    } else {
                        fill(x, 1, z, x, 2, z, "air");
                    }
                    set(x, 3, z, slabState("smooth_stone", "bottom"));
                }
            }
            for (int x = 39; x <= 43; x += 2) {
                set(x, 1, 55, "green_terracotta");
            }
            crate(40, 1, 54, "north", "smietnik");
            crate(42, 1, 54, "north", "smietnik");
            prop(43, 1, 53, KARTONY, "north");
            // drzewa i suszarka
            int[][] trees = {{34, 22}, {52, 22}, {88, 23}, {32, 52}, {64, 48}, {86, 46}, {22, 50}, {8, 56},
                    {24, 64}, {10, 66}, {70, 23}, {50, 52}};
            for (int[] t : trees) {
                if (air(t[0], 1, t[1]) && !get(t[0], 0, t[1]).contains("smooth_stone")) {
                    tree(t[0], t[1], chance(0.5));
                }
            }
            for (int x : new int[]{68, 74}) {
                fill(x, 1, 46, x, 2, 46, "oak_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
            }
            fill(69, 2, 46, 73, 2, 46, "tripwire[attached=false,disarmed=false,east=true,north=false,powered=false,south=false,west=true]");
            for (int[] p : new int[][]{{40, 40}, {66, 34}, {90, 40}, {32, 34}}) {
                lampPost(p[0], p[1]);
            }
            crate(56, 1, 44, "north", "plac");
            crate(89, 1, 35, "west", "plac");
            set(70, 1, 42, "campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]");
            f.graffiti(blok5.x1() + 1, 30, blok5.x1() + 1, 41, 1, "SŁONECZNE", "RZĄDZI");
        }

        // ------------------------------------------------------------------ garaże

        private void garages() {
            for (int i = 0; i < 6; i++) {
                int gx = 2 + 6 * i;
                String sheet = pick("light_gray_terracotta", "light_gray_terracotta", "gray_terracotta", "brown_terracotta");
                for (int x = gx; x <= gx + 6; x++) {
                    for (int z = 78; z <= 83; z++) {
                        boolean edge = x == gx || x == gx + 6 || z == 78 || z == 83;
                        set(x, 0, z, "gray_concrete");
                        if (edge) {
                            fill(x, 1, z, x, 3, z, sheet);
                        } else {
                            fill(x, 1, z, x, 3, z, "air");
                        }
                        set(x, 4, z, slabState("smooth_stone", "bottom"));
                    }
                }
                double r = rnd.nextDouble();
                fill(gx + 2, 1, 78, gx + 4, 2, 78, "air");
                fill(gx + 2, 3, 78, gx + 4, 3, 78, r < 0.5 ? "air" : "iron_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]");
                set(gx + 1, 0, 77, "gray_concrete");
                set(gx + 5, 0, 77, "gray_concrete");
                int cx = gx + 3;
                switch (i) {
                    case 1 -> vehicle(cx, 1, 81, false, "wrak_fiat_126p");
                    case 3 -> {
                        // warsztat
                        prop(gx + 1, 1, 82, TOKARKA, "north");
                        set(gx + 2, 1, 82, "smithing_table");
                        set(gx + 5, 1, 82, "grindstone[face=floor,facing=north]");
                        prop(gx + 5, 1, 80, OPONY, "west");
                        crate(gx + 3, 1, 82, "north", "garaz");
                    }
                    case 4 -> vehicle(cx, 1, 81, false, "wrak_wsk");
                    default -> {
                        prop(gx + 1, 1, 82, chance(0.5) ? OPONY : KARTONY, "north");
                        crate(gx + 5, 1, 81, "west", "garaz");
                    }
                }
            }
            sign(3, 2, 77, "north", "GARAŻE", "Spółdzielnia", "Słoneczna", "");
            crate(45, 1, 76, "west", "plac");
        }

        // ------------------------------------------------------------------ mieszkańcy AxonNPC2

        private void npcs() {
            // dozorca w kanciapie w piwnicy bloku 3 (łóżko obok)
            int c = blok3.x0() + 10;
            marker(c + 8, -4, blok3.z(3), blok3.back(), "npc-dozorca");
            // emeryt w swoim pokoju na parterze bloku 4, pierwsza klatka (wersalka obok), w dzień na ławkach
            marker(ux(blok4.x0(), true, 2), 1, blok4.z(3), blok4.fore(), "npc-emeryt");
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
