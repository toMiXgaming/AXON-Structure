package pl.axon.structure.oasis;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Depozytu w oazie już nie ma i nowe pliki struktury nie mają lady depozytu. Lada w już postawionej
 * oazie pozwala tylko zabrać rzeczy, które w nim zostały (z {@code oaza.yml}); nic nie da się włożyć.
 * Okno jest w stylu {@code /ustawienia}: kafel na przedmiot, klik przenosi go do ekwipunku.
 */
final class StashService {

    private final OasisService oasis;

    StashService(OasisService oasis) {
        this.oasis = oasis;
    }

    void open(Player player) {
        if (section(player.getUniqueId()) == null) {
            player.sendActionBar(Component.text("Depozytu już nie ma i nic tu nie czeka", NamedTextColor.GRAY));
            return;
        }
        if (OasisPanel.open(oasis.plugin(), player, this::build, null, null)) {
            player.playSound(player.getLocation(), Sound.BLOCK_IRON_DOOR_OPEN, 0.5f, 1.3f);
        }
    }

    private ConfigurationSection section(UUID id) {
        ConfigurationSection saved = oasis.data().getConfigurationSection("depozyt." + id);
        return saved == null || saved.getKeys(false).isEmpty() ? null : saved;
    }

    private Map<String, Object> build(Player player) {
        if (!player.isOnline()) {
            return null;
        }
        ConfigurationSection saved = section(player.getUniqueId());
        List<Map<String, Object>> tiles = new ArrayList<>();
        if (saved != null) {
            for (String key : saved.getKeys(false)) {
                ItemStack item = saved.getItemStack(key);
                if (item == null || item.getType().isAir()) {
                    continue;
                }
                tiles.add(OasisPanel.tile(item, OasisPanel.name(item), "x" + item.getAmount(), "LPM zabierz", null,
                        p -> take(player, key), null));
            }
        }
        Map<String, Object> spec = OasisPanel.spec("Depozyt", "Depozyt jest zamknięty: zabierz swoje rzeczy");
        spec.put("status", List.of(OasisPanel.stat("Czeka", tiles.size() + " przedm.", tiles.isEmpty() ? "ok" : "info", -1)));
        List<Map<String, Object>> blocks = new ArrayList<>();
        blocks.add(tiles.isEmpty() ? OasisPanel.text("Wszystko zabrane. Depozyt jest pusty.") : OasisPanel.tiles(tiles, 4));
        spec.put("blocks", blocks);
        return spec;
    }

    /** Przenosi przedmiot do ekwipunku; co się nie mieści, zostaje w depozycie (nic nie spada na ziemię). */
    private void take(Player player, String key) {
        String path = "depozyt." + player.getUniqueId() + "." + key;
        ItemStack item = oasis.data().getItemStack(path);
        if (item == null || item.getType().isAir()) {
            return;
        }
        Map<Integer, ItemStack> left = player.getInventory().addItem(item.clone());
        ItemStack rest = left.isEmpty() ? null : left.values().iterator().next();
        oasis.data().set(path, rest);
        if (rest != null) {
            player.sendActionBar(Component.text("Brak miejsca w ekwipunku", NamedTextColor.GRAY));
        }
        if (section(player.getUniqueId()) == null) {
            oasis.data().set("depozyt." + player.getUniqueId(), null);
        }
        oasis.markDirty();
        oasis.flush();
    }
}
