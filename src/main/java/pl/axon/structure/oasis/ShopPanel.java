package pl.axon.structure.oasis;

import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Sklep oazy w oknie {@code /ustawienia}: kafle z towarami (klik wybiera), a nad nimi wybrany towar
 * z przyciskami kupna i sprzedaży ×1 i ×4. Kupuje i sprzedaje {@link ShopService}.
 */
final class ShopPanel {

    private final OasisService oasis;
    private final ShopService shop;
    private final List<ShopService.Offer> offers;
    private int selected;

    private ShopPanel(OasisService oasis, ShopService shop, List<ShopService.Offer> offers) {
        this.oasis = oasis;
        this.shop = shop;
        this.offers = offers;
    }

    static void open(OasisService oasis, ShopService shop, Player player, List<ShopService.Offer> offers) {
        ShopPanel panel = new ShopPanel(oasis, shop, offers);
        OasisPanel.open(oasis.plugin(), player, panel::build, null, null);
    }

    private Map<String, Object> build(Player player) {
        if (!player.isOnline()) {
            return null;
        }
        Vault vault = oasis.vault();
        Map<String, Object> spec = OasisPanel.spec(plain(shop.title()), "Wybierz towar, potem kup albo sprzedaj");
        spec.put("status", List.of(
                OasisPanel.stat("Saldo", vault.format(vault.balance(player)), "info", -1),
                OasisPanel.stat("Towary", String.valueOf(offers.size()), "info", -1)));

        List<Map<String, Object>> blocks = new ArrayList<>();
        selected = Math.max(0, Math.min(offers.size() - 1, selected));
        ShopService.Offer o = offers.get(selected);
        int have = Items.count(player, o.item()) / Math.max(1, o.amount());
        blocks.add(OasisPanel.heading(OasisPanel.name(o.item()) + (o.amount() > 1 ? "  x" + o.amount() : ""),
                "Kupno " + price(o.buy()) + " · skup " + price(o.sell()) + " · masz " + have));
        List<Map<String, Object>> buttons = new ArrayList<>();
        boolean canBuy = o.buy() > 0;
        boolean canSell = o.sell() > 0;
        buttons.add(OasisPanel.button("Kup ×1", canBuy ? vault.format(o.buy()) : "nie na sprzedaż",
                canBuy ? "primary" : "disabled", canBuy ? p -> shop.buy(player, o, 1) : null));
        buttons.add(OasisPanel.button("Kup ×4", canBuy ? vault.format(o.buy() * 4) : "nie na sprzedaż",
                canBuy ? "normal" : "disabled", canBuy ? p -> shop.buy(player, o, 4) : null));
        buttons.add(OasisPanel.button("Sprzedaj ×1", canSell ? vault.format(o.sell()) : "nie skupuje",
                canSell && have > 0 ? "normal" : "disabled", canSell ? p -> shop.sell(player, o, 1) : null));
        buttons.add(OasisPanel.button("Sprzedaj ×4", canSell ? vault.format(o.sell() * 4) : "nie skupuje",
                canSell && have > 0 ? "normal" : "disabled", canSell ? p -> shop.sell(player, o, 4) : null));
        blocks.add(OasisPanel.buttons(buttons));

        List<Map<String, Object>> tiles = new ArrayList<>();
        for (int i = 0; i < offers.size(); i++) {
            ShopService.Offer offer = offers.get(i);
            int index = i;
            String sub = (offer.buy() > 0 ? vault.format(offer.buy()) : "—")
                    + " / " + (offer.sell() > 0 ? vault.format(offer.sell()) : "—");
            tiles.add(OasisPanel.tile(offer.item(), OasisPanel.name(offer.item()), sub,
                    offer.amount() > 1 ? "x" + offer.amount() : null, i == selected ? "selected" : "normal",
                    p -> selected = index, null));
        }
        blocks.add(OasisPanel.tiles(tiles, 4));
        spec.put("blocks", blocks);
        return spec;
    }

    private String price(double value) {
        return value > 0 ? oasis.vault().format(value) : "—";
    }

    private static String plain(String raw) {
        return raw.replaceAll("[&§][0-9a-fk-orx]", "");
    }
}
