package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;

import java.util.List;
import java.util.Map;

/**
 * Recyklery AxonItems w strukturach (jak w monumentach Rusta). Wołane z {@link StructureExporter} na samym końcu,
 * więc współrzędne to współrzędne gotowego pliku {@code .axs} (przed obrotem przy stawianiu).
 *
 * <p>W kratce stawiany jest blok bazowy stanowiska (stół kowalski), a w sekcji {@code stanowiska:} wpis, z którego
 * AXON-Structure przy stawianiu rejestruje publiczny Recykler w AxonItems. Model ma 1 kratkę (ok. 1,25 wysokości),
 * przód w stronę {@code facing}, a koło zamachowe wystaje na zachód modelu, więc miejsca mają wolne powietrze nad,
 * przed recyklerem i po jego zachodniej stronie.</p>
 */
final class Recyclers {

    static final String TYPE = "recykler";
    static final String BASE_BLOCK = "minecraft:smithing_table";

    record Spot(int x, int y, int z, String facing, String where) {
    }

    static final Map<String, List<Spot>> SPOTS = Map.of(
            "oilen", List.of(new Spot(38, 2, 34, "south", "magazyn za sklepem, przy północnej ścianie obok drzwi")),
            "galeria", List.of(new Spot(75, 10, 45, "south", "hol wejściowy od parkingu, na prawo od wejścia")),
            "zajezdnia", List.of(new Spot(32, 4, 9, "south", "warsztat kolejowy, północno-zachodni róg")),
            "oaza", List.of(new Spot(117, 7, 77, "south", "warsztat, koniec rzędu stół-kowadło-szlifierka-piec")),
            "czarny-rynek", List.of(new Spot(9, 2, 10, "south", "piwnica pasera, przy lewym końcu lady od strony klientów")),
            // Stół kowalski (69 4 21) to ławka NPC od kabli (AxonNPC2), więc recykler stoi obok, w rzędzie maszyn.
            "kombinat", List.of(new Spot(67, 4, 17, "south", "baza maszynowa, rząd maszyn przy północnej ścianie")),
            "jednostka", List.of(new Spot(30, 15, 59, "south", "hala WARSZTATY, na prawo od wejścia")));

    private Recyclers() {
    }

    /** @return liczba postawionych recyklerów */
    static int apply(String id, Blueprint bp) {
        List<Spot> spots = SPOTS.get(id);
        if (spots == null) {
            return 0;
        }
        for (Spot spot : spots) {
            check(id, bp, spot);
            bp.set(spot.x(), spot.y(), spot.z(), BASE_BLOCK);
            bp.station(spot.x(), spot.y(), spot.z(), spot.facing(), TYPE);
        }
        return spots.size();
    }

    /** Miejsce musi być wolne (powietrze, bez skrzyni i modelu) i stać na pełnym bloku, a przód nie może być zastawiony. */
    private static void check(String id, Blueprint bp, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();
        int[] front = switch (spot.facing()) {
            case "north" -> new int[]{x, z - 1};
            case "east" -> new int[]{x + 1, z};
            case "west" -> new int[]{x - 1, z};
            default -> new int[]{x, z + 1};
        };
        String problem = null;
        if (!bp.isAir(x, y, z)) {
            problem = "w kratce stoi " + bp.get(x, y, z);
        } else if (!bp.isAir(x, y + 1, z)) {
            problem = "nad nim stoi " + bp.get(x, y + 1, z);
        } else if (bp.isAir(x, y - 1, z)) {
            problem = "pod nim jest powietrze";
        } else if (!bp.isAir(front[0], y, front[1])) {
            problem = "przód zastawia " + bp.get(front[0], y, front[1]);
        } else if (occupied(bp, x, y, z) || occupied(bp, front[0], y, front[1])) {
            problem = "w miejscu albo przed nim jest skrzynia lub model";
        }
        if (problem != null) {
            throw new IllegalStateException(id + ": recykler w " + x + " " + y + " " + z + " (" + spot.where()
                    + ") nie pasuje – " + problem);
        }
    }

    private static boolean occupied(Blueprint bp, int x, int y, int z) {
        Blueprint.Pos pos = new Blueprint.Pos(x, y, z);
        for (Blueprint.SpawnPoint point : bp.spawnPoints()) {
            if (point.pos().equals(pos)) {
                return true;
            }
        }
        for (Blueprint.PropSpec prop : bp.props()) {
            if ((int) Math.floor(prop.x()) == x && (int) Math.floor(prop.y()) == y && (int) Math.floor(prop.z()) == z) {
                return true;
            }
        }
        return false;
    }
}
