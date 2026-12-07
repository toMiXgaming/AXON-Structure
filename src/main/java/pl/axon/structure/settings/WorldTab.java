package pl.axon.structure.settings;

import org.bukkit.entity.Player;
import pl.axon.structure.loot.AirdropService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Karta „Świat” w /ustawienia (AxonItems): ogłoszenia zrzutów i powiadomienia Oazy. */
public final class WorldTab {

    private WorldTab() {
    }

    public static Map<String, Object> info() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", "Świat");
        info.put("material", "GRASS_BLOCK");
        info.put("ikona", "FLAG");
        info.put("order", 35);
        info.put("description", List.of("&7Zrzuty i Oaza:", "&7ogłoszenia, napisy i dźwięki."));
        info.put("reset", (Consumer<Player>) PlayerPrefs::reset);
        return info;
    }

    public static Map<String, Object> build(AirdropService airdrops, Player p) {
        List<Map<String, Object>> buttons = new ArrayList<>();

        buttons.add(toggle("Ogłoszenia zrzutów", PlayerPrefs.airdrops(p), "FLAG", "Zrzuty", List.of(
                "&7Wiadomość na czacie, gdy zrzut leci, ląduje i znika.",
                "&7Wyłączone: zrzuty dalej spadają, tylko o nich nie słyszysz.", "", "&8Domyślnie: tak"),
                pl -> PlayerPrefs.airdrops(pl, !PlayerPrefs.airdrops(pl))));

        String spot = airdrops == null ? null : airdrops.activeSpot();
        Map<String, Object> now = tile("Zrzut teraz: " + (spot == null ? "brak" : spot), List.of(
                spot == null ? "&7Teraz nie ma żadnego zrzutu." : "&7Zrzut jest w okolicy &f" + spot + "&7 (x, z).",
                "&8Odświeża się sam, gdy okno jest otwarte."), null, "MAP");
        now.put("section", "Zrzuty");
        buttons.add(now);

        buttons.add(toggle("Napis przy Oazie", PlayerPrefs.oasisTitle(p), "EYE", "Oaza", List.of(
                "&7Duży napis na środku ekranu, gdy wchodzisz do bezpiecznej Oazy i z niej wychodzisz.",
                "", "&8Domyślnie: tak"), pl -> PlayerPrefs.oasisTitle(pl, !PlayerPrefs.oasisTitle(pl))));

        buttons.add(toggle("Dźwięk przy Oazie", PlayerPrefs.oasisSound(p), "PLAY", "Oaza", List.of(
                "&7Dźwięk bramy przy wejściu do Oazy i wyjściu z niej.", "", "&8Domyślnie: tak"),
                pl -> PlayerPrefs.oasisSound(pl, !PlayerPrefs.oasisSound(pl))));

        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("heading", "Świat · zrzuty i Oaza");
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
