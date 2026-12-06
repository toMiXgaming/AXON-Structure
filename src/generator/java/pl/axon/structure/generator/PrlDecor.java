package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Wyposażenie PRL z paczki (assets/axon/models/prl, katalog /meble) rozstawione w strukturach jako wpisy
 * {@code modele:}. Modele PRL mają środek (8 8 8) w punkcie podparcia: na podłodze, na ścianie albo pod
 * stropem, tak jak stawia je katalog /meble. Każdy model ma wariant {@code _zniszczony}.
 * <ul>
 *     <li>{@code F} – na podłodze pod ścianą, tyłem do ściany; bariera w kratce daje kolizję,</li>
 *     <li>{@code T} – na blacie stołu, lady, komody albo stołu odpraw (bez bariery),</li>
 *     <li>{@code W} – na ścianie, na wysokości oczu,</li>
 *     <li>{@code C} – pod stropem (kosz łańcuszkowy w łaźni górniczej).</li>
 * </ul>
 */
final class PrlDecor {

    private record Kind(String model, char mount, double halfWidth, double back, double height) {
    }

    /** Wymiary z meble.tsv (w blokach): połowa szerokości, odległość tyłu od środka, wysokość. */
    private static final Map<String, Kind> KINDS = Map.ofEntries(
            kind("stolik_rtv", 'F', 0.66, 0.28, 0.63),
            kind("lawa_schowek", 'F', 0.72, 0.28, 0.94),
            kind("stojak_lamp", 'F', 0.53, 0.16, 1.06),
            kind("parawan", 'F', 0.78, 0.19, 1.43),
            kind("wozek_zabiegowy", 'F', 0.42, 0.23, 1.04),
            kind("wozek_tac", 'F', 0.42, 0.23, 0.92),
            kind("taboret", 'F', 0.25, 0.23, 0.5),
            kind("szafka_nocna", 'F', 0.27, 0.2, 0.6),
            kind("radio_lampowe", 'T', 0.32, 0.13, 0.41),
            kind("telefon_tarczowy", 'T', 0.23, 0.14, 0.24),
            kind("waga_sklepowa", 'T', 0.35, 0.17, 0.63),
            kind("mlynek_kawy", 'T', 0.14, 0.12, 0.39),
            kind("maszyna_szycia", 'T', 0.32, 0.13, 0.47),
            kind("projektor", 'T', 0.37, 0.13, 0.7),
            kind("wentylator", 'T', 0.2, 0.13, 0.51),
            kind("jadlospis", 'W', 0.47, 0, 1.0),
            kind("negatoskop", 'W', 0.47, 0, 0.69),
            kind("tablica_kluczy", 'W', 0.44, 0, 0.75),
            kind("zegar_kart", 'W', 0.3, 0, 0.63),
            kind("wieszak_lustro", 'W', 0.47, 0, 0.94),
            kind("kasownik", 'W', 0.13, 0, 0.38),
            kind("skrzynka_listowa", 'W', 0.22, 0, 0.63),
            kind("kosz_lancuszkowy", 'C', 0.31, 0.22, 1.31));

    private static Map.Entry<String, Kind> kind(String model, char mount, double halfWidth, double back, double height) {
        return Map.entry(model, new Kind(model, mount, halfWidth, back, height));
    }

    /** Blaty: nośnik mebla → wysokość blatu w blokach (z modeli wyposażenia v4). */
    private static final Map<String, Double> TABLES = Map.of(
            Furniture.STOL, 1.0, "jack_o_lantern", 0.95, Furniture.KOMODA, 0.94, Furniture.STOL_ODPRAW, 0.96);

    /** Obok czego stoi szafka nocna. */
    private static final Set<String> BEDS = Set.of(Furniture.LOZKO_SZPITALNE, Furniture.PRYCZA);

    private final Blueprint bp;
    private final Random rnd;
    private final double ruin;
    private final List<double[]> placed = new ArrayList<>();
    private final Set<Blueprint.Pos> taken = new HashSet<>();
    private List<int[]> floor;
    private int count;

    private PrlDecor(Blueprint bp, Random rnd, double ruin) {
        this.bp = bp;
        this.rnd = rnd;
        this.ruin = ruin;
    }

    /** Liczba postawionych modeli. */
    static int apply(String id, Blueprint bp, Random rnd) {
        PrlDecor d = new PrlDecor(bp, rnd, id.equals("oaza") ? 0 : 0.4);
        switch (id) {
            case "szpital" -> d.put("szafka_nocna", 14).put("parawan", 10).put("wozek_zabiegowy", 8).put("wozek_tac", 6)
                    .put("negatoskop", 6).put("taboret", 6).put("wieszak_lustro", 4).put("telefon_tarczowy", 4)
                    .put("wentylator", 3).put("radio_lampowe", 2).put("tablica_kluczy", 1).put("zegar_kart", 1);
            case "osiedle" -> d.put("stolik_rtv", 8).put("lawa_schowek", 6).put("szafka_nocna", 8).put("wieszak_lustro", 8)
                    .put("radio_lampowe", 6).put("telefon_tarczowy", 6).put("maszyna_szycia", 4).put("mlynek_kawy", 4)
                    .put("wentylator", 4).put("skrzynka_listowa", 8).put("taboret", 6);
            case "galeria" -> d.put("waga_sklepowa", 6).put("stojak_lamp", 6).put("jadlospis", 4).put("radio_lampowe", 4)
                    .put("telefon_tarczowy", 4).put("taboret", 6).put("zegar_kart", 2).put("tablica_kluczy", 2)
                    .put("wentylator", 3).put("kasownik", 2);
            case "kopalnia" -> d.put("kosz_lancuszkowy", 14).put("zegar_kart", 2).put("tablica_kluczy", 2).put("taboret", 6)
                    .put("radio_lampowe", 2).put("telefon_tarczowy", 2).put("wieszak_lustro", 2);
            case "zajezdnia" -> d.put("kasownik", 3).put("zegar_kart", 2).put("tablica_kluczy", 2).put("telefon_tarczowy", 2)
                    .put("radio_lampowe", 2).put("taboret", 4).put("wentylator", 1);
            case "osrodek" -> d.put("szafka_nocna", 12).put("wieszak_lustro", 6).put("radio_lampowe", 4).put("jadlospis", 2)
                    .put("telefon_tarczowy", 2).put("tablica_kluczy", 1).put("taboret", 6).put("wentylator", 3)
                    .put("stolik_rtv", 2);
            case "elektrownia" -> d.put("zegar_kart", 2).put("tablica_kluczy", 2).put("telefon_tarczowy", 3)
                    .put("radio_lampowe", 2).put("taboret", 4).put("wentylator", 2);
            case "kombinat" -> d.put("zegar_kart", 2).put("tablica_kluczy", 1).put("taboret", 4).put("radio_lampowe", 2)
                    .put("telefon_tarczowy", 2).put("waga_sklepowa", 2);
            case "jednostka" -> d.put("projektor", 2).put("telefon_tarczowy", 4).put("radio_lampowe", 4).put("taboret", 8)
                    .put("wentylator", 2).put("tablica_kluczy", 2).put("szafka_nocna", 8).put("wieszak_lustro", 2)
                    .put("zegar_kart", 1);
            case "gospodarstwo" -> d.put("maszyna_szycia", 1).put("mlynek_kawy", 1).put("radio_lampowe", 1)
                    .put("telefon_tarczowy", 1).put("taboret", 3).put("wieszak_lustro", 1).put("waga_sklepowa", 1);
            case "oilen" -> d.put("telefon_tarczowy", 1).put("radio_lampowe", 1).put("taboret", 2).put("wentylator", 1)
                    .put("zegar_kart", 1).put("tablica_kluczy", 1).put("stojak_lamp", 1).put("jadlospis", 1);
            case "czarny-rynek" -> d.put("radio_lampowe", 1).put("telefon_tarczowy", 1).put("taboret", 2)
                    .put("mlynek_kawy", 1).put("wentylator", 1);
            case "oaza" -> d.put("taboret", 6).put("szafka_nocna", 6).put("jadlospis", 2).put("tablica_kluczy", 1)
                    .put("wieszak_lustro", 2).put("stojak_lamp", 2);
            default -> {
            }
        }
        return d.count;
    }

    private PrlDecor put(String model, int wanted) {
        Kind k = KINDS.get(model);
        int done = switch (k.mount()) {
            case 'F' -> floor(k, wanted);
            case 'T' -> tables(k, wanted);
            case 'W' -> walls(k, wanted);
            default -> ceiling(k, wanted);
        };
        count += done;
        return this;
    }

    private String variant(Kind k) {
        return "axon:prl/" + k.model() + (rnd.nextDouble() < ruin ? "_zniszczony" : "");
    }

    private boolean crowded(double x, double y, double z) {
        for (double[] p : placed) {
            if (Math.abs(p[0] - x) < 3 && Math.abs(p[2] - z) < 3 && Math.abs(p[1] - y) < 2) {
                return true;
            }
        }
        return false;
    }

    private void add(double x, double y, double z, Kind k, String front) {
        bp.prop(new Blueprint.PropSpec(x, y, z, variant(k), 1f, yaw(front)));
        placed.add(new double[]{x, y, z});
    }

    /** Obrót jak PropService.yawOf: przód modelu (+z) w stronę {@code front}. */
    private static float yaw(String front) {
        return switch (front) {
            case "west" -> 90f;
            case "north" -> 180f;
            case "east" -> 270f;
            default -> 0f;
        };
    }

    private boolean marker(int x, int y, int z) {
        Blueprint.Pos pos = new Blueprint.Pos(x, y, z);
        return bp.spawnPoints().stream().anyMatch(p -> p.pos().equals(pos));
    }

    private boolean covered(int x, int y, int z) {
        for (int dy = 2; dy <= 10 && y + dy < bp.height(); dy++) {
            if (!bp.isAir(x, y + dy, z)) {
                return true;
            }
        }
        return false;
    }

    private boolean free(int x, int y, int z) {
        return bp.inBounds(x, y, z) && bp.isAir(x, y, z) && bp.isAir(x, y + 1, z)
                && Weathering.isFullBlock(bp.get(x, y - 1, z)) && !marker(x, y, z) && !marker(x, y - 1, z)
                && !taken.contains(new Blueprint.Pos(x, y, z));
    }

    private boolean solid(int x, int y, int z) {
        String s = bp.get(x, y, z);
        return Weathering.isFullBlock(s) && !Furniture.isCarrier(s) && !s.contains("barrier");
    }

    private boolean blocked(int x, int y, int z) {
        for (String d : new String[]{"north", "south", "east", "west"}) {
            for (int dy = -1; dy <= 1; dy++) {
                String n = bp.get(x + Furniture.dx(d), y + dy, z + Furniture.dz(d));
                if (n.contains("door") || n.contains("ladder") || n.contains("rail") || n.contains("stairs")) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Wolne kratki podłogi pod dachem (pomieszane), liczone raz. */
    private List<int[]> floorCells() {
        if (floor == null) {
            floor = new ArrayList<>();
            for (int y = 1; y < bp.height() - 2; y++) {
                for (int x = 1; x < bp.width() - 1; x++) {
                    for (int z = 1; z < bp.depth() - 1; z++) {
                        if (free(x, y, z) && covered(x, y, z)) {
                            floor.add(new int[]{x, y, z});
                        }
                    }
                }
            }
            Collections.shuffle(floor, rnd);
        }
        return floor;
    }

    /** Jedyna ściana kratki (pełne bloki na dwóch wysokościach) albo null. */
    private String wallOf(int x, int y, int z) {
        String wall = null;
        for (String d : new String[]{"north", "south", "east", "west"}) {
            int nx = x + Furniture.dx(d);
            int nz = z + Furniture.dz(d);
            if (solid(nx, y, nz) && solid(nx, y + 1, nz)) {
                if (wall != null) {
                    return null;
                }
                wall = d;
            }
        }
        return wall;
    }

    private boolean nearBed(int x, int y, int z) {
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                String s = bp.get(x + ox, y, z + oz);
                String n = Retrofit.name(s);
                if (n.endsWith("_bed") || BEDS.contains(n)) {
                    return true;
                }
            }
        }
        return false;
    }

    private int floor(Kind k, int wanted) {
        int done = 0;
        for (int[] c : floorCells()) {
            if (done >= wanted) {
                break;
            }
            int x = c[0];
            int y = c[1];
            int z = c[2];
            if (!free(x, y, z) || blocked(x, y, z)) {
                continue;
            }
            String wall = wallOf(x, y, z);
            if (wall == null) {
                continue;
            }
            if (k.model().equals("szafka_nocna") && !nearBed(x, y, z)) {
                continue;
            }
            String front = Furniture.opposite(wall);
            // przed meblem dwie wolne kratki: nie zastawia wąskich korytarzy
            if (!bp.isAir(x + Furniture.dx(front), y, z + Furniture.dz(front))
                    || !bp.isAir(x + 2 * Furniture.dx(front), y, z + 2 * Furniture.dz(front))) {
                continue;
            }
            if (k.height() > 0.95 && !bp.isAir(x, y + 1, z)) {
                continue;
            }
            // szeroki model: kratki po bokach (wzdłuż ściany) też wolne
            int sx = Furniture.dz(wall) != 0 ? 1 : 0;
            int sz = 1 - sx;
            if (k.halfWidth() > 0.55 && (!free(x + sx, y, z + sz) || !free(x - sx, y, z - sz))) {
                continue;
            }
            double cx = x + 0.5 + Furniture.dx(wall) * (0.5 - k.back() - 0.01);
            double cz = z + 0.5 + Furniture.dz(wall) * (0.5 - k.back() - 0.01);
            if (crowded(cx, y, cz)) {
                continue;
            }
            add(cx, y, cz, k, front);
            bp.set(x, y, z, "barrier");
            taken.add(new Blueprint.Pos(x, y, z));
            if (k.halfWidth() > 0.55) {
                taken.add(new Blueprint.Pos(x + sx, y, z + sz));
                taken.add(new Blueprint.Pos(x - sx, y, z - sz));
            }
            done++;
        }
        return done;
    }

    private int tables(Kind k, int wanted) {
        List<Blueprint.Pos> tops = new ArrayList<>();
        for (Map.Entry<Blueprint.Pos, String> e : bp.blocks().entrySet()) {
            String n = Retrofit.name(e.getValue());
            Blueprint.Pos p = e.getKey();
            if (TABLES.containsKey(n) && bp.isAir(p.x(), p.y() + 1, p.z())
                    && !taken.contains(new Blueprint.Pos(p.x(), p.y() + 1, p.z())) && !marker(p.x(), p.y() + 1, p.z())) {
                tops.add(p);
            }
        }
        tops.sort((a, b) -> a.y() != b.y() ? a.y() - b.y() : a.x() != b.x() ? a.x() - b.x() : a.z() - b.z());
        Collections.shuffle(tops, rnd);
        int done = 0;
        for (Blueprint.Pos p : tops) {
            if (done >= wanted) {
                break;
            }
            String s = bp.get(p.x(), p.y(), p.z());
            String f = Retrofit.facing(s);
            double y = p.y() + TABLES.get(Retrofit.name(s));
            if (f == null || crowded(p.x() + 0.5, y, p.z() + 0.5)) {
                continue;
            }
            add(p.x() + 0.5, y, p.z() + 0.5, k, f);
            taken.add(new Blueprint.Pos(p.x(), p.y() + 1, p.z()));
            done++;
        }
        return done;
    }

    private int walls(Kind k, int wanted) {
        double lift = k.height() < 0.7 ? 0.85 : 0.75;
        int done = 0;
        for (int[] c : floorCells()) {
            if (done >= wanted) {
                break;
            }
            int x = c[0];
            int y = c[1];
            int z = c[2];
            if (!bp.isAir(x, y, z) || !bp.isAir(x, y + 1, z) || blocked(x, y, z)) {
                continue;
            }
            String wall = wallOf(x, y, z);
            if (wall == null) {
                continue;
            }
            double cx = x + 0.5 + Furniture.dx(wall) * 0.498;
            double cz = z + 0.5 + Furniture.dz(wall) * 0.498;
            if (crowded(cx, y + lift, cz)) {
                continue;
            }
            add(cx, y + lift, cz, k, Furniture.opposite(wall));
            done++;
        }
        return done;
    }

    private int ceiling(Kind k, int wanted) {
        int done = 0;
        List<int[]> cells = new ArrayList<>();
        for (int[] c : floorCells()) {
            int x = c[0];
            int y = c[1];
            int z = c[2];
            // strop 3 kratki nad podłogą: kosz wisi nad głową, a pod nim da się przejść
            if (bp.isAir(x, y + 2, z) && Weathering.isFullBlock(bp.get(x, y + 3, z)) && !blocked(x, y, z)) {
                cells.add(c);
            }
        }
        // kosze wiszą rzędami: bierzemy kratki parami obok siebie
        for (int[] c : cells) {
            if (done >= wanted) {
                break;
            }
            double cx = c[0] + 0.5;
            double cz = c[2] + 0.5;
            boolean near = false;
            for (double[] p : placed) {
                if (Math.abs(p[0] - cx) < 1.5 && Math.abs(p[2] - cz) < 1.5 && Math.abs(p[1] - (c[1] + 3)) < 1) {
                    near = true;
                }
            }
            if (near) {
                continue;
            }
            add(cx, c[1] + 3, cz, k, "south");
            done++;
        }
        return done;
    }
}
