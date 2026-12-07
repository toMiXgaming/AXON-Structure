package pl.axon.structure.settings;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

/** Ustawienia gracza z karty „Świat” w /ustawienia, zapisane w jego danych (PDC). Wszystko domyślnie włączone. */
public final class PlayerPrefs {

    private static final NamespacedKey NO_AIRDROP = new NamespacedKey("axonstructure", "bez_zrzutow");
    private static final NamespacedKey NO_OASIS_TITLE = new NamespacedKey("axonstructure", "bez_napisu_oazy");
    private static final NamespacedKey NO_OASIS_SOUND = new NamespacedKey("axonstructure", "bez_dzwieku_oazy");

    private PlayerPrefs() {
    }

    /** Ogłoszenia zrzutów na czacie. */
    public static boolean airdrops(Player p) {
        return !p.getPersistentDataContainer().has(NO_AIRDROP, PersistentDataType.BYTE);
    }

    public static void airdrops(Player p, boolean on) {
        flag(p, NO_AIRDROP, !on);
    }

    /** Napis na środku ekranu przy wejściu do Oazy i wyjściu z niej. */
    public static boolean oasisTitle(Player p) {
        return !p.getPersistentDataContainer().has(NO_OASIS_TITLE, PersistentDataType.BYTE);
    }

    public static void oasisTitle(Player p, boolean on) {
        flag(p, NO_OASIS_TITLE, !on);
    }

    /** Dźwięk przy wejściu do Oazy i wyjściu z niej. */
    public static boolean oasisSound(Player p) {
        return !p.getPersistentDataContainer().has(NO_OASIS_SOUND, PersistentDataType.BYTE);
    }

    public static void oasisSound(Player p, boolean on) {
        flag(p, NO_OASIS_SOUND, !on);
    }

    public static void reset(Player p) {
        p.getPersistentDataContainer().remove(NO_AIRDROP);
        p.getPersistentDataContainer().remove(NO_OASIS_TITLE);
        p.getPersistentDataContainer().remove(NO_OASIS_SOUND);
    }

    private static void flag(Player p, NamespacedKey key, boolean set) {
        if (set) p.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        else p.getPersistentDataContainer().remove(key);
    }
}
