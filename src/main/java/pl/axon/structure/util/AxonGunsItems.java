package pl.axon.structure.util;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Bronie AxonGuns po id, przez refleksję (AxonGuns jest opcjonalny). W configu broń to {@code ag:<id>}, np.
 * {@code ag:ak47}. Stary zapis {@code qa:<id>} z dawnych configów serwera też działa i wskazuje tę samą broń AxonGuns.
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

    private static Plugin plugin() {
        Plugin guns = Bukkit.getPluginManager().getPlugin("AxonGuns");
        return guns != null && guns.isEnabled() ? guns : null;
    }

    /** Nowy przedmiot broni AxonGuns o tym id (albo aliasie) albo null, gdy AxonGuns jej nie zna (albo go nie ma). */
    public static ItemStack find(String id) {
        Plugin guns = plugin();
        if (guns == null || id == null || id.isBlank()) {
            return null;
        }
        try {
            Object def = guns.getClass().getMethod("gun", String.class).invoke(guns, id);
            if (def == null) {
                return null;
            }
            Object items = guns.getClass().getMethod("gunItems").invoke(guns);
            Object stack = items.getClass().getMethod("create", def.getClass()).invoke(items, def);
            return stack instanceof ItemStack s && !s.getType().isAir() ? s : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Bukkit.getLogger().warning("[AXON-Structure] Nie udało się zbudować broni AxonGuns '" + id + "': " + e);
            return null;
        }
    }

    /** Id wszystkich broni AxonGuns (do komunikatów, gdy id z configu nie pasuje). */
    public static List<String> names() {
        Plugin guns = plugin();
        if (guns == null) {
            return List.of();
        }
        try {
            Object engine = guns.getClass().getMethod("engine").invoke(guns);
            Object map = engine.getClass().getMethod("guns").invoke(engine);
            return map instanceof Map<?, ?> m ? m.keySet().stream().map(String::valueOf).sorted().toList() : List.of();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return List.of();
        }
    }
}
