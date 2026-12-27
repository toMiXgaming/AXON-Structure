package pl.axon.structure.oasis;

import org.bukkit.Material;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Przedmioty z configu ({@code bread}, {@code ag:ak47}) i liczenie ich w ekwipunku gracza. */
final class Items {

    private Items() {
    }

    /** Przedmiot z opisu: nazwa z Minecrafta, {@code ag:<id>} z AxonGuns albo {@code axon:<id>} (AxonItems, AxonArmor); null, gdy nie istnieje. */
    static ItemStack create(String spec, int amount) {
        if (spec == null || spec.isBlank()) {
            return null;
        }
        ItemStack item = null;
        if (pl.axon.structure.util.AxonGunsItems.isGunSpec(spec)) {
            ItemStack stack = pl.axon.structure.util.AxonGunsItems.find(pl.axon.structure.util.AxonGunsItems.gunId(spec));
            if (stack == null) {
                return null;
            }
            item = stack;
        } else if (spec.toLowerCase(Locale.ROOT).startsWith(pl.axon.structure.loot.AxonItemsBridge.PREFIX)) {
            // przedmioty AxonCore (AxonItems) i pancerze (AxonArmor): axon:<id>
            item = pl.axon.structure.loot.AxonItemsBridge.create(
                    spec.substring(pl.axon.structure.loot.AxonItemsBridge.PREFIX.length()).toLowerCase(Locale.ROOT), 1);
        } else {
            Material material = Material.matchMaterial(spec);
            if (material != null && material.isItem() && material != Material.AIR) {
                item = new ItemStack(material);
            }
        }
        if (item != null) {
            item.setAmount(Math.max(1, Math.min(amount, item.getMaxStackSize())));
        }
        return item;
    }

    /**
     * Czy przedmiot z ekwipunku to ten sam towar. Zwykłe przedmioty muszą być identyczne (bez zaklęć, uszkodzeń,
     * nazw i zawartości), żeby nie dało się sprzedać zaklętego miecza albo pełnej skrzynki jako zwykłego towaru.
     * Bronie z pluginów różnią się nazwą, a ich amunicja i zużycie siedzą w danych, więc dla nich liczy się typ,
     * nazwa, model i zaklęcia.
     */
    @SuppressWarnings("deprecation")
    static boolean same(ItemStack have, ItemStack wanted) {
        if (have == null || wanted == null || have.getType() != wanted.getType()) {
            return false;
        }
        ItemMeta b = wanted.getItemMeta();
        if (b == null || !b.hasDisplayName()) {
            return have.isSimilar(wanted);
        }
        ItemMeta a = have.getItemMeta();
        if (a == null || !a.hasDisplayName() || !a.getDisplayName().equals(b.getDisplayName())) {
            return false;
        }
        if (a.hasCustomModelData() != b.hasCustomModelData()
                || (a.hasCustomModelData() && a.getCustomModelData() != b.getCustomModelData())) {
            return false;
        }
        return a.getEnchants().equals(b.getEnchants());
    }

    static int count(Player player, ItemStack wanted) {
        int n = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (same(item, wanted)) {
                n += item.getAmount();
            }
        }
        return n;
    }

    /** Zabiera {@code amount} sztuk towaru (wywołuj po sprawdzeniu {@link #count}). */
    static void take(Player player, ItemStack wanted, int amount) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getStorageContents();
        for (int i = 0; i < contents.length && amount > 0; i++) {
            ItemStack item = contents[i];
            if (!same(item, wanted)) {
                continue;
            }
            int used = Math.min(amount, item.getAmount());
            amount -= used;
            if (used == item.getAmount()) {
                contents[i] = null;
            } else {
                item.setAmount(item.getAmount() - used);
            }
        }
        inv.setStorageContents(contents);
    }

    // AxonItems trzyma stan broni w danych przedmiotu (broń nie ma zwykłej trwałości).
    private static final NamespacedKey CONDITION = new NamespacedKey("axonitems", "condition");
    private static final NamespacedKey MAX_CONDITION = new NamespacedKey("axonitems", "max_condition");

    /** Ile zostało z przedmiotu (0–1): pancerz i narzędzia z trwałości, broń z zapisu AxonItems. */
    static double left(ItemStack item) {
        ItemMeta meta = item == null ? null : item.getItemMeta();
        if (meta == null) {
            return 1;
        }
        if (meta instanceof Damageable damageable && damageable.hasDamage()) {
            int max = damageable.hasMaxDamage() ? damageable.getMaxDamage() : item.getType().getMaxDurability();
            if (max > 0) {
                return share(max - damageable.getDamage(), max);
            }
        }
        Integer condition = meta.getPersistentDataContainer().get(CONDITION, PersistentDataType.INTEGER);
        if (condition == null) {
            return 1;
        }
        Integer max = meta.getPersistentDataContainer().get(MAX_CONDITION, PersistentDataType.INTEGER);
        return share(condition, max == null || max < 1 ? 100 : max);
    }

    static double share(int left, int max) {
        return Math.max(0, Math.min(1, left / (double) max));
    }

    /**
     * Zabiera {@code amount} sztuk towaru, najbardziej zużyte najpierw, i zwraca ich łączną wartość w sztukach
     * (nowa = 1, zniszczona w połowie = 0,5). Wywołuj po sprawdzeniu {@link #count}.
     */
    static double takeWorn(Player player, ItemStack wanted, int amount) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getStorageContents();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < contents.length; i++) {
            if (same(contents[i], wanted)) {
                slots.add(i);
            }
        }
        slots.sort(Comparator.comparingDouble(i -> left(contents[i])));
        double value = 0;
        for (int i : slots) {
            if (amount <= 0) {
                break;
            }
            ItemStack item = contents[i];
            int used = Math.min(amount, item.getAmount());
            amount -= used;
            value += used * left(item);
            if (used == item.getAmount()) {
                contents[i] = null;
            } else {
                item.setAmount(item.getAmount() - used);
            }
        }
        inv.setStorageContents(contents);
        return value;
    }

    /** Towar w ilości {@code total} rozłożony na pełne stosy (np. 128 strzał to dwa stosy po 64). */
    static ItemStack[] stacks(ItemStack proto, int total) {
        int max = Math.max(1, proto.getMaxStackSize());
        List<ItemStack> out = new ArrayList<>();
        for (int left = Math.max(1, total); left > 0; left -= max) {
            ItemStack item = proto.clone();
            item.setAmount(Math.min(max, left));
            out.add(item);
        }
        return out.toArray(new ItemStack[0]);
    }

    /** Daje przedmioty, a to, co się nie zmieści, wyrzuca pod nogi. */
    static void give(Player player, ItemStack... items) {
        for (ItemStack item : items) {
            if (item == null || item.getType().isAir()) {
                continue;
            }
            Map<Integer, ItemStack> left = player.getInventory().addItem(item);
            for (ItemStack rest : left.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), rest);
            }
        }
    }

    /** Ładna nazwa towaru do opisów. */
    @SuppressWarnings("deprecation")
    static String name(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return meta.getDisplayName();
        }
        String raw = item.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }
}
