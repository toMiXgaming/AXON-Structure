package pl.axon.structure.settings;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.function.Function;

/**
 * Karta tego pluginu we wspólnym oknie {@code /ustawienia} (AxonItems).
 *
 * <p>Przez refleksję, bez zależności od AxonItems: kartę rejestrujemy w pierwszym ticku serwera
 * (wszystkie pluginy już działają) i jeszcze raz, gdy AxonItems włączy się później. Bez AxonItems
 * nic się nie dzieje, a {@link #open} zwraca {@code false}, więc plugin pokazuje swoje stare okno.</p>
 */
public final class AxonSettings implements Listener {

    private final Plugin plugin;
    private final String id;
    private final Map<String, Object> info;
    private final Function<Player, Map<String, Object>> builder;

    public AxonSettings(Plugin plugin, String id, Map<String, Object> info,
                        Function<Player, Map<String, Object>> builder) {
        this.plugin = plugin;
        this.id = id;
        this.info = info;
        this.builder = builder;
    }

    /** Rejestruje kartę teraz (gdy się da) i przy każdym włączeniu AxonItems. */
    public void enable() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getScheduler().runTask(plugin, this::push);
    }

    @EventHandler
    public void onEnable(PluginEnableEvent event) {
        if (event.getPlugin().getName().equals("AxonItems")) Bukkit.getScheduler().runTask(plugin, this::push);
    }

    private void push() {
        Object api = api();
        if (api == null) return;
        try {
            Method m = api.getClass().getMethod("registerSettingsTab", Plugin.class, String.class, Map.class, Function.class);
            Object ok = m.invoke(api, plugin, id, info, builder);
            if (!Boolean.TRUE.equals(ok)) plugin.getLogger().info("AxonItems nie ma jeszcze okna /ustawienia.");
        } catch (NoSuchMethodException old) {
            plugin.getLogger().info("AxonItems bez /ustawienia (starsza wersja), karta \"" + id + "\" pominięta.");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            plugin.getLogger().warning("Nie udało się dodać karty /ustawienia: " + e);
        }
    }

    /**
     * Otwiera {@code /ustawienia} na tej karcie (albo na {@code tab}, gdy podany).
     *
     * @return {@code false}, gdy AxonItems nie ma albo jest za stary
     */
    public boolean open(Player player, String tab) {
        Object api = api();
        if (api == null) return false;
        try {
            Method m = api.getClass().getMethod("openSettings", Player.class, String.class);
            return Boolean.TRUE.equals(m.invoke(api, player, tab == null ? id : tab));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return false;
        }
    }

    public boolean open(Player player) {
        return open(player, null);
    }

    private static Object api() {
        Plugin items = Bukkit.getPluginManager().getPlugin("AxonItems");
        if (items == null || !items.isEnabled()) return null;
        try {
            Class<?> type = Class.forName("pl.axonitems.api.AxonItemsApi", true, items.getClass().getClassLoader());
            RegisteredServiceProvider<?> rsp = Bukkit.getServicesManager().getRegistration(type);
            return rsp == null ? null : rsp.getProvider();
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }
}
