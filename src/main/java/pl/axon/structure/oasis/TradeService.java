package pl.axon.structure.oasis;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bezpieczna wymiana na stanowisku w oazie. Pierwszy gracz klika ladę i czeka, drugi klika tę samą ladę: obaj
 * widzą jedno okno, każdy kładzie towar po swojej stronie. Wymiana rusza dopiero, gdy obaj zatwierdzą, a każda
 * zmiana w ofercie kasuje oba zatwierdzenia i odliczanie, więc nie da się podmienić towaru w ostatniej chwili.
 Obaj mają okno {@link TradePanel} i przekładają towar metodami {@link Trade#offer}, {@link Trade#withdraw}
 * i {@link Trade#toggleConfirm}. Bez okna (brak paczki albo nakładki) wymiana się nie zaczyna.
 */
final class TradeService {

    private static final long WAIT_MS = 60_000;
    private static final int COUNTDOWN_TICKS = 3 * 20;
    private static final double MAX_DISTANCE = 8;

    private record Waiting(UUID player, long since) {
    }

    private final OasisService oasis;
    /** Stanowisko (klucz punktu) → gracz, który czeka na drugą stronę. */
    private final Map<String, Waiting> waiting = new HashMap<>();
    private final List<Trade> trades = new ArrayList<>();

    TradeService(OasisService oasis) {
        this.oasis = oasis;
    }

    void use(Player player, OasisService.Point station) {
        if (busy(player)) {
            return;
        }
        String key = station.key();
        Waiting w = waiting.get(key);
        long now = System.currentTimeMillis();
        Player other = w == null ? null : Bukkit.getPlayer(w.player());
        if (other == null || now - w.since() > WAIT_MS || other.equals(player)
                || !other.getWorld().equals(player.getWorld())
                || other.getLocation().distance(station.center()) > MAX_DISTANCE) {
            waiting.put(key, new Waiting(player.getUniqueId(), now));
            player.sendMessage("§aStanowisko wymiany zajęte. §7Drugi gracz musi kliknąć tę samą ladę (masz minutę).");
            return;
        }
        waiting.remove(key);
        if (busy(other)) {
            player.sendMessage("§cTen gracz jest teraz zajęty.");
            return;
        }
        Trade trade = new Trade(other, player);
        trades.add(trade);
        trade.open();
    }

    private boolean busy(Player player) {
        for (Trade trade : trades) {
            if (trade.left.equals(player) || trade.right.equals(player)) {
                return true;
            }
        }
        return false;
    }

    /** Przy wyłączaniu pluginu: oddaje towar z otwartych wymian. */
    void cancelAll() {
        for (Trade trade : new ArrayList<>(trades)) {
            trade.cancel("§cWymiana przerwana.");
        }
        waiting.clear();
    }

    private static boolean leftSlot(int slot) {
        return slot < 45 && slot % 9 < 4;
    }

    private static boolean rightSlot(int slot) {
        return slot < 45 && slot % 9 > 4;
    }

    final class Trade {
        final Player left;
        final Player right;
        /** Lada: lewa strona (kolumny 0-3) i prawa (5-8) w niewidocznym ekwipunku 54 slotów. */
        final Inventory inv;
        boolean leftOk;
        boolean rightOk;
        boolean finished;
        BukkitTask countdown;
        /** Ile sekund zostało do wymiany (dla ekranu GUI); -1, gdy odliczanie nie trwa. */
        int secondsLeft = -1;

        Trade(Player left, Player right) {
            this.left = left;
            this.right = right;
            inv = Bukkit.createInventory(null, 54);
            refresh();
        }

        void open() {
            for (Player p : List.of(left, right)) {
                if (!TradePanel.open(oasis, this, p)) {
                    cancel("§cWymiana przerwana: §f" + p.getName() + " §cnie ma okna wymiany (paczka i nakładka AxonCore).");
                    return;
                }
                p.playSound(p.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.6f, 1.2f);
            }
        }

        boolean involves(Player who) {
            return left.equals(who) || right.equals(who);
        }

        Player partner(Player who) {
            return left.equals(who) ? right : left;
        }

        boolean confirmed(Player who) {
            return left.equals(who) ? leftOk : rightOk;
        }

        /** Sloty okna wymiany z towarem po stronie gracza (lewa albo prawa). */
        List<Integer> slots(boolean me) {
            List<Integer> out = new ArrayList<>();
            for (int slot = 0; slot < 45; slot++) {
                if (me ? leftSlot(slot) : rightSlot(slot)) {
                    ItemStack item = inv.getItem(slot);
                    if (item != null && !item.getType().isAir()) {
                        out.add(slot);
                    }
                }
            }
            return out;
        }

        /**
         * Z okna: kładzie stos z ekwipunku gracza (slot 0-35) na jego stronę;
         * {@code one} = tylko jedną sztukę. Co się nie zmieści, zostaje w ekwipunku.
         */
        void offer(Player who, int invSlot, boolean one) {
            if (finished || !involves(who) || invSlot < 0 || invSlot >= 36) {
                return;
            }
            ItemStack moving = who.getInventory().getItem(invSlot);
            if (moving == null || moving.getType().isAir()) {
                return;
            }
            boolean me = isLeft(who);
            if (one) {
                ItemStack single = moving.clone();
                single.setAmount(1);
                if (putOnSide(me, single) != null) {
                    return; // strona pełna
                }
                ItemStack rest = moving.clone();
                rest.setAmount(moving.getAmount() - 1);
                who.getInventory().setItem(invSlot, rest.getAmount() > 0 ? rest : null);
            } else {
                ItemStack rest = putOnSide(me, moving.clone());
                who.getInventory().setItem(invSlot, rest);
            }
            changed();
        }

        /** Z okna: zabiera stos ze swojej strony do ekwipunku; co się nie zmieści, zostaje na ladzie. */
        void withdraw(Player who, int tradeSlot) {
            if (finished || !involves(who) || tradeSlot < 0 || !(isLeft(who) ? leftSlot(tradeSlot) : rightSlot(tradeSlot))) {
                return;
            }
            ItemStack item = inv.getItem(tradeSlot);
            if (item == null || item.getType().isAir()) {
                return;
            }
            Map<Integer, ItemStack> rest = who.getInventory().addItem(item.clone());
            inv.setItem(tradeSlot, rest.isEmpty() ? null : rest.values().iterator().next());
            changed();
        }

        /** Z okna: zatwierdza albo cofa zatwierdzenie. */
        void toggleConfirm(Player who) {
            if (finished || !involves(who)) {
                return;
            }
            if (isLeft(who)) {
                leftOk = !leftOk;
            } else {
                rightOk = !rightOk;
            }
            refresh();
        }

        boolean isLeft(Object who) {
            return left.equals(who);
        }

        /** Kładzie przedmiot na stronie gracza; zwraca to, co się nie zmieściło (albo null). */
        ItemStack putOnSide(boolean me, ItemStack item) {
            for (int slot = 0; slot < 45 && item != null; slot++) {
                if (!(me ? leftSlot(slot) : rightSlot(slot))) {
                    continue;
                }
                ItemStack there = inv.getItem(slot);
                if (there == null || there.getType().isAir()) {
                    inv.setItem(slot, item);
                    return null;
                }
                if (there.isSimilar(item) && there.getAmount() < there.getMaxStackSize()) {
                    int moved = Math.min(item.getAmount(), there.getMaxStackSize() - there.getAmount());
                    there.setAmount(there.getAmount() + moved);
                    item.setAmount(item.getAmount() - moved);
                    if (item.getAmount() <= 0) {
                        return null;
                    }
                }
            }
            return item;
        }

        /** Ktoś ruszył towar: zatwierdzenia i odliczanie od nowa (po ticku, gdy zmiana już się wykona). */
        void changed() {
            leftOk = false;
            rightOk = false;
            Bukkit.getScheduler().runTask(oasis.plugin(), this::refresh);
        }

        void refresh() {
            if (finished) {
                return;
            }
            if (leftOk && rightOk) {
                if (countdown == null) {
                    startCountdown();
                }
            } else {
                if (countdown != null) {
                    countdown.cancel();
                    countdown = null;
                }
                secondsLeft = -1;
            }
        }

        void startCountdown() {
            final int[] left3 = {COUNTDOWN_TICKS / 20};
            countdown = Bukkit.getScheduler().runTaskTimer(oasis.plugin(), () -> {
                if (!leftOk || !rightOk) {
                    // zmiana w ofercie w tym samym ticku – odświeżenie zaraz skasuje odliczanie
                    return;
                }
                if (left3[0] <= 0) {
                    countdown.cancel();
                    countdown = null;
                    complete();
                    return;
                }
                secondsLeft = left3[0];
                for (Player p : List.of(this.left, right)) {
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.8f, 1.5f);
                }
                left3[0]--;
            }, 0L, 20L);
        }

        List<ItemStack> side(boolean me) {
            List<ItemStack> items = new ArrayList<>();
            for (int slot = 0; slot < 45; slot++) {
                if (me ? leftSlot(slot) : rightSlot(slot)) {
                    ItemStack item = inv.getItem(slot);
                    if (item != null && !item.getType().isAir()) {
                        items.add(item);
                    }
                }
            }
            return items;
        }

        void complete() {
            if (finished) {
                return;
            }
            List<ItemStack> fromLeft = side(true);
            List<ItemStack> fromRight = side(false);
            finish();
            Items.give(right, fromLeft.toArray(new ItemStack[0]));
            Items.give(left, fromRight.toArray(new ItemStack[0]));
            for (Player p : List.of(left, right)) {
                p.sendMessage("§aWymiana zakończona.");
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.4f);
            }
            oasis.plugin().getLogger().info("Wymiana w oazie: " + left.getName() + " " + describe(fromLeft) + " ⇄ "
                    + right.getName() + " " + describe(fromRight));
        }

        String describe(List<ItemStack> items) {
            List<String> parts = new ArrayList<>();
            for (ItemStack item : items) {
                parts.add(item.getAmount() + "x " + item.getType().name().toLowerCase(java.util.Locale.ROOT));
            }
            return parts.isEmpty() ? "(nic)" : parts.toString();
        }

        void cancel(String message) {
            if (finished) {
                return;
            }
            List<ItemStack> fromLeft = side(true);
            List<ItemStack> fromRight = side(false);
            finish();
            Items.give(left, fromLeft.toArray(new ItemStack[0]));
            Items.give(right, fromRight.toArray(new ItemStack[0]));
            left.sendMessage(message);
            right.sendMessage(message);
        }

        /** Zamyka wymianę: czyści ladę (przedmioty są już skopiowane). */
        void finish() {
            finished = true;
            trades.remove(this);
            if (countdown != null) {
                countdown.cancel();
                countdown = null;
            }
            // przedmioty są już skopiowane; okna TradePanel zamykają się same przy następnym odświeżeniu
            inv.clear();
        }
    }
}
