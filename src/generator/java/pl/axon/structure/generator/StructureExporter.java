package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.StructureFile;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

/**
 * Zapisuje struktury zdefiniowane w kodzie do plików {@code .axs}.
 * Uruchomienie: {@code ./gradlew generujStruktury} (pliki trafią do build/struktury).
 */
public final class StructureExporter {

    private static final List<StructureDefinition> STRUCTURES = List.of(new OilenStructure(), new FarmStructure(), new CollectiveFarmStructure(),
            new MineStructure(), new MilitaryBaseStructure(), new HospitalStructure(), new PrisonStructure(), new OasisStructure(),
            new BlackMarketStructure(), new PowerPlantStructure(), new HousingEstateStructure(), new RailDepotStructure(), new MallStructure(),
            new HolidayResortStructure());

    private StructureExporter() {
    }

    public static void main(String[] args) throws IOException {
        Path out = Path.of(args.length > 0 ? args[0] : "build/struktury");
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 1L;
        Files.createDirectories(out);
        for (StructureDefinition definition : STRUCTURES) {
            Blueprint bp = definition.build(new Random(seed))
                    .meta(definition.id(), definition.displayName(), definition.description());
            Furnishing.apply(definition.id(), bp, new Random(seed * 17 + definition.id().hashCode()));
            Weathering.apply(bp, new Random(seed * 31 + definition.id().hashCode()));
            int orphans = Furnishing.removeOrphanBarriers(bp);
            if (orphans > 0) {
                System.out.println("  " + definition.id() + ": usunięto " + orphans + " barier bez mebla pod spodem");
            }
            // po barierach-sierotach: PRL dodaje wpisy modele: (a z nimi removeOrphanBarriers by się wyłączyło)
            int prl = PrlDecor.apply(definition.id(), bp, new Random(seed * 41 + definition.id().hashCode()));
            Retrofit.apply(definition.id(), bp);
            int barrels = removeVanillaBarrels(bp);
            if (barrels > 0) {
                System.out.println("  " + definition.id() + ": usunięto " + barrels + " beczek Minecrafta");
            }
            if (prl > 0) {
                System.out.println("  " + definition.id() + ": wyposażenie PRL " + prl);
            }
            // na końcu: współrzędne recyklerów to współrzędne gotowego pliku
            int recyclers = Recyclers.apply(definition.id(), bp);
            if (recyclers > 0) {
                System.out.println("  " + definition.id() + ": recykler " + recyclers);
            }
            Path file = out.resolve(definition.id() + StructureFile.EXTENSION);
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                StructureFile.write(bp, writer);
            }
            System.out.println("Zapisano " + file + " (" + Files.size(file) / 1024 + " KB)");
        }
    }

    /**
     * Usuwa ze struktury wszystkie zwykłe beczki Minecrafta ({@code minecraft:barrel}), także te
     * dokładane przez meble i postarzanie. Drobiazg stojący na beczce (świeczka, dywan, doniczka,
     * płytka naciskowa, stojąca latarnia) znika razem z nią, żeby nie wisiał w powietrzu.
     * Skrzynie z lootem nie są tu blokami, tylko punktami {@code crate(...)}, więc tego nie dotyczy.
     * Zostają beczki stojące na znacznikach {@code punkt-*} (lady i stanowiska z GUI).
     *
     * @return liczba usuniętych beczek
     */
    static int removeVanillaBarrels(Blueprint bp) {
        // Beczka będąca blokiem-znacznikiem punktu (np. lada pasera, punkt-czarny-rynek-lada) jest
        // częścią mechaniki: klik w nią otwiera GUI, więc zostaje.
        java.util.Set<Blueprint.Pos> markers = new java.util.HashSet<>();
        for (Blueprint.SpawnPoint point : bp.spawnPoints()) {
            if (point.pool().toLowerCase(java.util.Locale.ROOT).startsWith("punkt-")) {
                markers.add(point.pos());
            }
        }
        List<Blueprint.Pos> barrels = new java.util.ArrayList<>();
        for (java.util.Map.Entry<Blueprint.Pos, String> e : bp.blocks().entrySet()) {
            if (isVanillaBarrel(e.getValue()) && !markers.contains(e.getKey())) {
                barrels.add(e.getKey());
            }
        }
        for (Blueprint.Pos p : barrels) {
            bp.set(p.x(), p.y(), p.z(), Blueprint.AIR);
        }
        for (Blueprint.Pos p : barrels) {
            String above = bp.get(p.x(), p.y() + 1, p.z());
            if (needsSupport(above)) {
                bp.set(p.x(), p.y() + 1, p.z(), Blueprint.AIR);
            }
        }
        return barrels.size();
    }

    static boolean isVanillaBarrel(String state) {
        String n = state.startsWith("minecraft:") ? state.substring("minecraft:".length()) : state;
        return n.equals("barrel") || n.startsWith("barrel[");
    }

    private static boolean needsSupport(String state) {
        String n = state.replace("minecraft:", "");
        return n.contains("candle") || n.contains("carpet") || n.contains("pressure_plate") || n.startsWith("flower_pot")
                || n.startsWith("potted_") || (n.contains("lantern") && n.contains("hanging=false"));
    }
}
