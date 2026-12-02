package pl.axon.structure.util;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;

/**
 * Bronie AxonGuns po id, przez AxonAPI ({@code AxonApi.guns()}). W configu broń to {@code ag:<id>}, np.
 * {@code ag:ak47}. Stary zapis {@code qa:<id>} z dawnych configów serwera też działa i wskazuje tę samą broń AxonGuns.
 * Bez pluginów AxonAPI i AxonGuns na serwerze broni po prostu nie ma.
 */
public final class AxonGunsItems {

    private AxonGunsItems() {
    }

    /** Czy opis przedmiotu wskazuje broń AxonGuns ({@code ag:} albo stary {@code qa:}). */
    public static boolean isGunSpec(String spec) {
        if (spec == null) {
            return false;
        }
        String lower = spec.toLowerCase(Locale.ROOT);
        return lower.startsWith("ag:") || lower.startsWith("qa:");
    }

    /** Id broni z opisu {@code ag:<id>}. */
    public static String gunId(String spec) {
        return spec.substring(3).trim();
    }

    /** AxonAPI musi być włączone, zanim dotkniemy jego klas (bez niego Java nie znajdzie {@code AxonApi}). */
    private static boolean apiPresent() {
        return Bukkit.getPluginManager().isPluginEnabled("AxonAPI");
    }

    /** Nowy przedmiot broni AxonGuns o tym id (albo aliasie) albo null, gdy AxonGuns jej nie zna (albo go nie ma). */
    public static ItemStack find(String id) {
        if (id == null || id.isBlank() || !apiPresent()) {
            return null;
        }
        return Api.create(id);
    }

    /** Id wszystkich broni AxonGuns (do komunikatów, gdy id z configu nie pasuje). */
    public static List<String> names() {
        return apiPresent() ? Api.names() : List.of();
    }

    /** Osobna klasa: ładuje się dopiero, gdy AxonAPI jest na serwerze. */
    private static final class Api {
        static ItemStack create(String id) {
            return pl.axoncore.api.AxonApi.guns().flatMap(g -> g.createGun(id)).orElse(null);
        }

        static List<String> names() {
            return pl.axoncore.api.AxonApi.guns().map(g -> List.copyOf(g.gunIds())).orElse(List.of());
        }
    }
}
