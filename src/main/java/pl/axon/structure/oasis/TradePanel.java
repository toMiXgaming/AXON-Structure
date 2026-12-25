package pl.axon.structure.oasis;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Wymiana w oknie UI v2 z AxonItems (ten sam wygląd co {@code /ustawienia}): pasek stanu z zatwierdzeniami
 * i odliczaniem, po lewej karty „Lada” (obie oferty) i „Ekwipunek” (własne przedmioty jako kafle). LPM kładzie
 * cały stos, PPM jedną sztukę, klik w swoją ofertę zabiera ją z lady. Każdy ruch idzie przez metody
 * {@link TradeService.Trade}, więc zasady są te same co w oknie skrzyni. AxonItems wołamy przez refleksję
 * ({@code AxonItemsApi#openPanel}); gdy go nie ma albo gracz nie może dostać okna, zostaje stary ekran
 * albo skrzynia.
 */
final class TradePanel {

    private static final int COLUMNS = 4;
    /** Co ile ticków okno pyta o nowy stan (zmiany robi też drugi gracz). */
    private static final int REFRESH_TICKS = 4;

    private final OasisService oasis;
    private final TradeService.Trade trade;
    private final Player player;
    private boolean inventoryTab;
    private boolean toChest;
    private boolean handled;

    private TradePanel(OasisService oasis, TradeService.Trade trade, Player player) {
        this.oasis = oasis;
        this.trade = trade;
        this.player = player;
    }

    /** Otwiera okno wymiany v2; false = AxonItems go nie pokaże (stary ekran albo skrzynia). */
    static boolean open(OasisService oasis, TradeService.Trade trade, Player player) {
        Object api = api();
        if (api == null) {
            return false;
        }
        TradePanel panel = new TradePanel(oasis, trade, player);
        try {
            Method m = api.getClass().getMethod("openPanel", Player.class, Function.class);
            Function<Player, Map<String, Object>> builder = panel::build;
            if (!Boolean.TRUE.equals(m.invoke(api, player, builder))) {
                return false;
            }
            panel.watch(api);
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return false;
        }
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

    /**
     * Zapas dla AxonItems bez klucza {@code onClose}: co pół sekundy sprawdzamy, czy okno jest jeszcze otwarte,
     * i gdy zniknęło, robimy to samo co po zamknięciu.
     */
    private void watch(Object api) {
        Method isOpen;
        try {
            isOpen = api.getClass().getMethod("isPanelOpen", Player.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            return;
        }
        Bukkit.getScheduler().runTaskTimer(oasis.plugin(), task -> {
            if (handled || trade.finished || !player.isOnline()) {
                task.cancel();
                return;
            }
            try {
                if (!Boolean.TRUE.equals(isOpen.invoke(api, player))) {
                    task.cancel();
                    closed(player);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                task.cancel();
            }
        }, 20L, 10L);
    }

    // ------------------------------------------------------------------ opis okna

    /** Opis okna dla AxonItems; null zamyka okno (wymiana skończona albo przejście do skrzyni). */
    private Map<String, Object> build(Player viewer) {
        if (trade.finished || toChest || !viewer.isOnline()) {
            return null;
        }
        Player partner = trade.partner(player);
        boolean me = trade.isLeft(player);
        boolean meOk = trade.confirmed(player);
        boolean themOk = trade.confirmed(partner);
        List<Integer> mine = trade.slots(me);
        List<Integer> theirs = trade.slots(!me);

        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("title", "Wymiana");
        spec.put("badge", partner.getName());
        spec.put("subtitle", "Punkt wymiany");
        spec.put("refresh", REFRESH_TICKS);
        spec.put("closeOnDamage", true);
        Consumer<Player> onClose = this::closed;
        spec.put("onClose", onClose);

        List<Map<String, Object>> status = new ArrayList<>();
        status.add(stat("Ty", meOk ? "zatwierdzone" : "nie zatwierdzone", meOk ? "ok" : "warn", -1));
        status.add(stat(partner.getName(), themOk ? "zatwierdzone" : "nie zatwierdzone", themOk ? "ok" : "warn", -1));
        if (trade.secondsLeft >= 0) {
            status.add(stat("Wymiana", "za " + trade.secondsLeft + " s", "ok", trade.secondsLeft / 3.0));
        } else {
            status.add(stat("Wymiana", meOk && !themOk ? "czeka na " + partner.getName() : "czeka na obu", "info", -1));
        }
        status.add(stat("Na ladzie", mine.size() + " : " + theirs.size(), "info", -1));
        spec.put("status", status);

        List<Map<String, Object>> tabs = new ArrayList<>();
        tabs.add(tab("Lada", "FLAG", mine.size() + " : " + theirs.size(), !inventoryTab, p -> inventoryTab = false));
        tabs.add(tab("Ekwipunek", "SHIELD", "dodaj towar", inventoryTab, p -> inventoryTab = true));
        spec.put("tabs", tabs);

        List<Map<String, Object>> blocks = new ArrayList<>();
        blocks.add(confirmBlock(meOk));
        if (inventoryTab) {
            inventoryBlocks(blocks);
        } else {
            counterBlocks(blocks, partner, mine, theirs);
        }
        spec.put("blocks", blocks);
        return spec;
    }

    private Map<String, Object> confirmBlock(boolean meOk) {
        List<Map<String, Object>> buttons = new ArrayList<>();
        Map<String, Object> confirm = new LinkedHashMap<>();
        confirm.put("label", meOk ? "Cofnij zatwierdzenie" : "Zatwierdź");
        confirm.put("sub", trade.secondsLeft >= 0 ? "zmień coś, żeby przerwać" : "każda zmiana kasuje zatwierdzenia");
        confirm.put("style", meOk ? "normal" : "primary");
        confirm.put("action", (Consumer<Player>) p -> trade.toggleConfirm(player));
        buttons.add(confirm);
        Map<String, Object> chest = new LinkedHashMap<>();
        chest.put("label", "Tryb skrzyni");
        chest.put("sub", "zwykłe okno skrzyni");
        chest.put("style", "normal");
        chest.put("action", (Consumer<Player>) p -> toChest = true);
        buttons.add(chest);
        return block("buttons", "items", buttons);
    }

    private void counterBlocks(List<Map<String, Object>> blocks, Player partner, List<Integer> mine, List<Integer> theirs) {
        blocks.add(heading("Oferta: " + partner.getName(), theirs.isEmpty() ? partner.getName() + " nic jeszcze nie dał."
                : "To dostaniesz po wymianie."));
        List<Map<String, Object>> their = new ArrayList<>();
        for (int slot : theirs) {
            ItemStack item = trade.inv.getItem(slot);
            if (item != null) {
                their.add(tile(item, "", null, null));
            }
        }
        if (!their.isEmpty()) {
            blocks.add(tiles(their));
        }

        blocks.add(heading("Twoja oferta", mine.isEmpty() ? "Pusto. Dodaj towar w karcie Ekwipunek." : "Kliknij, żeby zabrać z lady."));
        List<Map<String, Object>> own = new ArrayList<>();
        for (int slot : mine) {
            ItemStack item = trade.inv.getItem(slot);
            if (item != null) {
                own.add(tile(item, "LPM zabierz", p -> trade.withdraw(player, slot), null));
            }
        }
        if (!own.isEmpty()) {
            blocks.add(tiles(own));
        }
    }

    private void inventoryBlocks(List<Map<String, Object>> blocks) {
        blocks.add(heading("Twój ekwipunek", "LPM kładzie cały stos na ladę, PPM jedną sztukę."));
        List<Map<String, Object>> own = new ArrayList<>();
        ItemStack[] storage = player.getInventory().getStorageContents();
        for (int slot = 0; slot < storage.length && slot < 36; slot++) {
            ItemStack item = storage[slot];
            if (item == null || item.getType().isAir()) {
                continue;
            }
            int s = slot;
            own.add(tile(item, "LPM stos · PPM 1", p -> trade.offer(player, s, false), p -> trade.offer(player, s, true)));
        }
        if (own.isEmpty()) {
            blocks.add(text("Pusty ekwipunek."));
        } else {
            blocks.add(tiles(own));
        }
    }

    /** Okno się zamknęło: Shift albo obrażenia przerywają wymianę, „Tryb skrzyni” otwiera ją w skrzyni. */
    private void closed(Player who) {
        if (handled || trade.finished) {
            return;
        }
        handled = true;
        if (toChest) {
            Bukkit.getScheduler().runTask(oasis.plugin(), () -> {
                if (!trade.finished && player.isOnline()) {
                    player.openInventory(trade.inv);
                }
            });
            return;
        }
        trade.cancel("§cWymiana przerwana: §f" + player.getName() + " §czamknął okno.");
    }

    // ------------------------------------------------------------------ klocki opisu

    private static Map<String, Object> tile(ItemStack item, String note, Consumer<Player> action, Consumer<Player> right) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("title", OasisScreen.name(item));
        t.put("sub", "x" + item.getAmount() + (item.getEnchantments().isEmpty() ? "" : " · zaklęty"));
        t.put("note", note);
        t.put("item", item.clone());
        if (action != null) {
            t.put("action", action);
        }
        if (right != null) {
            t.put("rightAction", right);
        }
        return t;
    }

    private static Map<String, Object> tiles(List<Map<String, Object>> items) {
        Map<String, Object> b = block("tiles", "items", items);
        b.put("columns", COLUMNS);
        return b;
    }

    private static Map<String, Object> heading(String text, String sub) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("type", "heading");
        b.put("text", text);
        b.put("sub", sub);
        return b;
    }

    private static Map<String, Object> text(String line) {
        return block("text", "lines", List.of(line));
    }

    private static Map<String, Object> block(String type, String key, Object value) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("type", type);
        b.put(key, value);
        return b;
    }

    private static Map<String, Object> stat(String label, String value, String state, double fill) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("label", label);
        s.put("value", value);
        s.put("state", state);
        if (fill >= 0) {
            s.put("fill", Math.max(0, Math.min(1, fill)));
        }
        return s;
    }

    private static Map<String, Object> tab(String label, String icon, String note, boolean active, Consumer<Player> action) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("label", label);
        t.put("icon", icon);
        t.put("note", note);
        t.put("active", active);
        t.put("action", action);
        return t;
    }
}
