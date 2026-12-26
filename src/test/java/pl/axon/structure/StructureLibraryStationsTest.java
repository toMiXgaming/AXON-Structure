package pl.axon.structure;

import org.junit.jupiter.api.Test;
import pl.axon.structure.core.Blueprint;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StructureLibraryStationsTest {

    @Test
    void podmieniaTylkoSekcjeStanowisk() {
        List<String> file = List.of("# AXON-Structure v1", "id: hala", "bezpieczna: tak", "paleta:", "0 minecraft:air",
                "warstwy:", "0 0: 0*4", "stanowiska:", "1 1 1 north recykler", "napisy:", "1 2 3|A||");
        List<Blueprint.StationSpec> stations = List.of(
                new Blueprint.StationSpec(new Blueprint.Pos(1, 1, 1), "north", "recykler"),
                new Blueprint.StationSpec(new Blueprint.Pos(9, 1, 9), "east", "recykler"));
        List<String> out = StructureLibrary.withStations(file, stations);
        assertEquals(List.of("# AXON-Structure v1", "id: hala", "bezpieczna: tak", "paleta:", "0 minecraft:air",
                "warstwy:", "0 0: 0*4", "napisy:", "1 2 3|A||", "stanowiska:", "1 1 1 north recykler",
                "9 1 9 east recykler"), out);
    }
}
