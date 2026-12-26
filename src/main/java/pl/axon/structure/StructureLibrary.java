package pl.axon.structure;

import pl.axon.structure.api.StructureTemplate;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.StructureFile;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/** Struktury wczytane z plików {@code .axs} w folderze {@code struktury/}. */
public final class StructureLibrary {

    private final File folder;
    private final Logger logger;
    private final Map<String, Blueprint> structures = new LinkedHashMap<>();
    private final Map<String, File> files = new LinkedHashMap<>();
    /** Niemutowalne kopie do odczytu z innych wątków (generator chunków). Podmieniane w całości przy reload. */
    private volatile Map<String, StructureTemplate> templates = Map.of();

    public StructureLibrary(File folder, Logger logger) {
        this.folder = folder;
        this.logger = logger;
    }

    public File folder() {
        return folder;
    }

    public void reload() {
        structures.clear();
        files.clear();
        loadFiles();
        Map<String, StructureTemplate> snapshot = new LinkedHashMap<>();
        for (Blueprint bp : structures.values()) {
            snapshot.put(bp.id().toLowerCase(Locale.ROOT), StructureTemplate.snapshot(bp));
        }
        templates = Collections.unmodifiableMap(snapshot);
    }

    /**
     * Zapisuje sekcję {@code stanowiska:} struktury w jej pliku. Reszta pliku zostaje słowo w słowo
     * (bloki, skrzynie, nagłówek), podmieniamy tylko tę jedną sekcję.
     *
     * @return czy się udało
     */
    public boolean save(Blueprint bp) {
        File file = files.get(bp.id().toLowerCase(Locale.ROOT));
        if (file == null || !file.isFile()) {
            logger.warning("Nie znam pliku struktury " + bp.id() + ", stanowiska nie zostały zapisane.");
            return false;
        }
        try {
            java.util.List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            java.nio.file.Path backup = file.toPath().resolveSibling(file.getName() + ".bak");
            if (!Files.exists(backup)) {
                Files.copy(file.toPath(), backup);
            }
            Files.write(file.toPath(), withStations(lines, bp.stations()), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            logger.severe("Nie udało się zapisać " + file.getName() + ": " + e);
            return false;
        }
    }

    /** Plik z podmienioną sekcją {@code stanowiska:} (bez sekcji, gdy lista jest pusta). */
    static java.util.List<String> withStations(java.util.List<String> lines, java.util.List<Blueprint.StationSpec> stations) {
        java.util.List<String> out = new java.util.ArrayList<>();
        boolean skipping = false;
        for (String line : lines) {
            boolean header = line.endsWith(":") && !line.contains(" ") && !line.startsWith("#");
            if (header) {
                skipping = line.equals("stanowiska:");
                if (skipping) continue;
            }
            if (!skipping) out.add(line);
        }
        if (!stations.isEmpty()) {
            out.add("stanowiska:");
            for (Blueprint.StationSpec station : stations) {
                out.add(station.pos().x() + " " + station.pos().y() + " " + station.pos().z() + " "
                        + station.facing() + " " + station.type());
            }
        }
        return out;
    }

    private void loadFiles() {
        if (!folder.isDirectory() && !folder.mkdirs()) {
            logger.warning("Nie udało się utworzyć folderu " + folder);
            return;
        }
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(StructureFile.EXTENSION));
        if (files == null) {
            return;
        }
        for (File file : files) {
            try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                Blueprint bp = StructureFile.read(reader);
                structures.put(bp.id().toLowerCase(Locale.ROOT), bp);
                this.files.put(bp.id().toLowerCase(Locale.ROOT), file);
                logger.info("Wczytano strukturę '" + bp.id() + "' z " + file.getName() + " ("
                        + bp.width() + "×" + bp.depth() + "×" + bp.height() + ", "
                        + bp.spawnPoints().size() + " punktów)");
            } catch (IOException | RuntimeException e) {
                // zły plik nie może zablokować wczytania reszty struktur
                logger.severe("Błąd w pliku " + file.getName() + ": " + e);
            }
        }
    }

    public Blueprint get(String id) {
        return structures.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<Blueprint> all() {
        return structures.values();
    }

    /** Niemutowalne szablony; bezpieczne do odczytu z dowolnego wątku. */
    public Collection<StructureTemplate> templates() {
        return templates.values();
    }

    public StructureTemplate template(String id) {
        return templates.get(id.toLowerCase(Locale.ROOT));
    }
}
