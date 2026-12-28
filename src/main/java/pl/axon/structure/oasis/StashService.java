package pl.axon.structure.oasis;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;

/**
 * Depozytu w oazie już nie ma i nowe pliki struktury nie mają lady depozytu. Lada w już postawionej
 * oazie pozwala tylko zabrać rzeczy, które w nim zostały (z {@code oaza.yml}); nic nie da się włożyć.
 */
final class StashService {

    private static final int SIZE = 54;

    private final OasisService oasis;

    StashService(OasisService oasis) {
        this.oasis = oasis;
    }

    void open(Player player) {
        UUID id = player.getUniqueId();
        ConfigurationSection saved = oasis.data().getConfigurationSection("depozyt." + id);
        if (saved == null || saved.getKeys(false).isEmpty()) {
            player.sendActionBar(Component.text("Depozytu już nie ma i nic tu nie czeka", NamedTextColor.GRAY));
            return;
        }
        Menu menu = new Menu(SIZE / 9, "&8Depozyt zamknięty: zabierz swoje");
        int slot = 0;
        for (String key : saved.getKeys(false)) {
            ItemStack item = saved.getItemStack(key);
            if (item != null && slot < SIZE) {
                menu.getInventory().setItem(slot++, item);
            }
        }
        // klik przenosi przedmiot do ekwipunku; każde inne ruszanie przedmiotów jest zablokowane
        menu.onClick(event -> {
            event.setCancelled(true);
            if (event.getClickedInventory() != menu.getInventory()) {
                return;
            }
            ItemStack item = event.getCurrentItem();
            if (item == null || item.getType().isAir()) {
                return;
            }
            // to, co się nie mieści w ekwipunku, zostaje w depozycie (nic nie spada na ziemię)
            Map<Integer, ItemStack> left = player.getInventory().addItem(item.clone());
            ItemStack rest = left.isEmpty() ? null : left.values().iterator().next();
            menu.getInventory().setItem(event.getSlot(), rest);
            if (rest != null) {
                player.sendActionBar(Component.text("Brak miejsca w ekwipunku", NamedTextColor.GRAY));
            }
            save(id, menu);
        });
        player.openInventory(menu.getInventory());
        player.playSound(player.getLocation(), Sound.BLOCK_IRON_DOOR_OPEN, 0.5f, 1.3f);
    }

    private void save(UUID id, Menu menu) {
        ItemStack[] contents = menu.getInventory().getContents();
        oasis.data().set("depozyt." + id, null);
        for (int slot = 0; slot < contents.length; slot++) {
            if (contents[slot] != null && !contents[slot].getType().isAir()) {
                oasis.data().set("depozyt." + id + "." + slot, contents[slot]);
            }
        }
        oasis.markDirty();
        oasis.flush();
    }
}
