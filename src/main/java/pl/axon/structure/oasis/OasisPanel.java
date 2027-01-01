package pl.axon.structure.oasis;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Okna oazy w stylu {@code /ustawienia}: otwiera je AxonItems ({@code AxonItemsApi#openPanel}, przez refleksję),
 * a tu są wspólne klocki opisu okna. Okien skrzyni nie ma: bez AxonItems, paczki albo nakładki gracz dostaje
 * tylko komunikat.
 */
public final class OasisPanel {

    static final String NO_WINDOW = "§cTo okno wymaga paczki zasobów AxonCore i nakładki. Wejdź ponownie na serwer z paczką.";

    private OasisPanel() {
    }

    /**
     * Otwiera okno; false = AxonItems go nie pokaże (gracz dostaje {@link #NO_WINDOW}). {@code onClosed} (może być
     * null) woła się raz po zamknięciu okna przez gracza; {@code alive} mówi, kiedy przestać pilnować okna.
     */
    public static boolean open(Plugin plugin, Player player, Function<Player, Map<String, Object>> builder,
                        Consumer<Player> onClosed, BooleanSupplier alive) {
        Object api = api();
        boolean shown = false;
        if (api != null) {
            try {
                Method m = api.getClass().getMethod("openPanel", Player.class, Function.class);
                shown = Boolean.TRUE.equals(m.invoke(api, player, builder));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                shown = false;
            }
        }
        if (!shown) {
            player.sendMessage(NO_WINDOW);
            return false;
        }
        if (onClosed != null) {
            watch(plugin, api, player, onClosed, alive);
        }
        return true;
    }

    private static Object api() {
        Plugin items = Bukkit.getPluginManager().getPlugin("AxonItems");
        if (items == null || !items.isEnabled()) {
            return null;
        }
        try {
            Class<?> type = Class.forName("pl.axonitems.api.AxonItemsApi", true, items.getClass().getClassLoader());
            RegisteredServiceProvider<?> rsp = Bukkit.getServicesManager().getRegistration(type);
            return rsp == null ? null : rsp.getProvider();
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    /** Co pół sekundy sprawdza, czy okno jest jeszcze otwarte; gdy zniknęło, woła {@code onClosed}. */
    private static void watch(Plugin plugin, Object api, Player player, Consumer<Player> onClosed, BooleanSupplier alive) {
        Method isOpen;
        try {
            isOpen = api.getClass().getMethod("isPanelOpen", Player.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            return;
        }
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if ((alive != null && !alive.getAsBoolean()) || !player.isOnline()) {
                task.cancel();
                return;
            }
            try {
                if (!Boolean.TRUE.equals(isOpen.invoke(api, player))) {
                    task.cancel();
                    onClosed.accept(player);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                task.cancel();
            }
        }, 20L, 10L);
    }

    // ------------------------------------------------------------------ klocki opisu

    /** Nazwa przedmiotu bez kodów kolorów. */
    static String name(ItemStack item) {
        return Items.name(item).replaceAll("§[0-9a-fk-orx]", "").replaceAll("&[0-9a-fk-or]", "");
    }

    public static Map<String, Object> spec(String title, String subtitle) {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("title", title);
        spec.put("subtitle", subtitle);
        return spec;
    }

    public static Map<String, Object> tile(ItemStack item, String title, String sub, String note, String state,
                                    Consumer<Player> action, Consumer<Player> right) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("title", title);
        t.put("sub", sub);
        if (note != null) {
            t.put("note", note);
        }
        if (state != null) {
            t.put("state", state);
        }
        if (item != null) {
            t.put("item", item.clone());
        }
        if (action != null) {
            t.put("action", action);
        }
        if (right != null) {
            t.put("rightAction", right);
        }
        return t;
    }

    public static Map<String, Object> tiles(List<Map<String, Object>> items, int columns) {
        Map<String, Object> b = block("tiles", "items", items);
        b.put("columns", columns);
        return b;
    }

    static Map<String, Object> button(String label, String sub, String style, Consumer<Player> action) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("label", label);
        b.put("sub", sub);
        b.put("style", style);
        if (action != null) {
            b.put("action", action);
        }
        return b;
    }

    static Map<String, Object> buttons(List<Map<String, Object>> items) {
        return block("buttons", "items", items);
    }

    static Map<String, Object> heading(String text, String sub) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("type", "heading");
        b.put("text", text);
        b.put("sub", sub);
        return b;
    }

    public static Map<String, Object> text(String... lines) {
        return block("text", "lines", List.of(lines));
    }

    static Map<String, Object> block(String type, String key, Object value) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("type", type);
        b.put(key, value);
        return b;
    }

    static Map<String, Object> stat(String label, String value, String state, double fill) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("label", label);
        s.put("value", value);
        s.put("state", state);
        if (fill >= 0) {
            s.put("fill", Math.max(0, Math.min(1, fill)));
        }
        return s;
    }

    static Map<String, Object> tab(String label, String icon, String note, boolean active, Consumer<Player> action) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("label", label);
        t.put("icon", icon);
        t.put("note", note);
        t.put("active", active);
        t.put("action", action);
        return t;
    }
}
