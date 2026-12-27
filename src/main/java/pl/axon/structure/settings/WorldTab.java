package pl.axon.structure.settings;

import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Karta „Świat” w /ustawienia (AxonItems): powiadomienia Oazy. */
public final class WorldTab {

    private WorldTab() {
    }

    public static Map<String, Object> info() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", "Świat");
        info.put("material", "GRASS_BLOCK");
        info.put("ikona", "FLAG");
        info.put("order", 35);
        info.put("description", List.of("&7Oaza:", "&7napisy i dźwięki."));
        info.put("reset", (Consumer<Player>) PlayerPrefs::reset);
        return info;
    }

    public static Map<String, Object> build(Player p) {
        List<Map<String, Object>> buttons = new ArrayList<>();

        buttons.add(toggle("Napis przy Oazie", PlayerPrefs.oasisTitle(p), "EYE", "Oaza", List.of(
                "&7Duży napis na środku ekranu, gdy wchodzisz do bezpiecznej Oazy i z niej wychodzisz.",
                "", "&8Domyślnie: tak"), pl -> PlayerPrefs.oasisTitle(pl, !PlayerPrefs.oasisTitle(pl))));

        buttons.add(toggle("Dźwięk przy Oazie", PlayerPrefs.oasisSound(p), "PLAY", "Oaza", List.of(
                "&7Dźwięk bramy przy wejściu do Oazy i wyjściu z niej.", "", "&8Domyślnie: tak"),
                pl -> PlayerPrefs.oasisSound(pl, !PlayerPrefs.oasisSound(pl))));

        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("heading", "Świat · Oaza");
        spec.put("count", String.valueOf(buttons.size()));
        spec.put("empty", "");
        spec.put("buttons", buttons);
        return spec;
    }

    private static Map<String, Object> toggle(String name, boolean on, String icon, String section, List<String> lore,
                                              Consumer<Player> flip) {
        Map<String, Object> b = tile(name + ": " + (on ? "tak" : "nie"), lore, flip, icon);
        b.put("active", on);
        b.put("section", section);
        return b;
    }

    private static Map<String, Object> tile(String label, List<String> lore, Consumer<Player> lpm, String icon) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("role", "TILE");
        b.put("material", "PAPER");
        b.put("label", label);
        b.put("lore", lore);
        if (lpm != null) b.put("lpm", lpm);
        else b.put("enabled", false);
        b.put("ikona", icon);
        return b;
    }
}
