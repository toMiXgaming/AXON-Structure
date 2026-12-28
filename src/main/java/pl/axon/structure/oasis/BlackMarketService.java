package pl.axon.structure.oasis;

import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.logging.Logger;

/**
 * Paser w kryjówkach czarnego rynku (struktura {@code czarny-rynek}): kilka drogich towarów losowanych z listy
 * {@code czarny-rynek.lista} co {@code odswiezanie-godzin}, opcjonalnie z limitem sztuk na okres (wspólnym dla
 * wszystkich kryjówek). Tylko kupno, za pieniądze z Vaulta. Losowanie jest zapisane w oaza.yml, więc restart
 * serwera go nie zmienia. Własnego okna nie ma: towar pokazuje i sprzedaje okno handlu pasera z AxonNPC2
 * ({@link #rows}, {@link #buyCurrent}), także po kliknięciu lady.
 */
final class BlackMarketService {

    record Offer(String spec, int amount, double price, int stock) {
    }

    private final OasisService oasis;
    private final Random random = new Random();
    private final List<Offer> pool = new ArrayList<>();
    private boolean enabled = true;
    private int shown = 4;
    private long periodMillis = 3 * 3_600_000L;

    BlackMarketService(OasisService oasis) {
        this.oasis = oasis;
    }

    void configure(ConfigurationSection section, Logger logger) {
        pool.clear();
        if (section == null) {
            return;
        }
        enabled = section.getBoolean("wlaczony", true);
        shown = Math.max(1, Math.min(9, section.getInt("ile", 4)));
        periodMillis = Math.max(1, section.getLong("odswiezanie-godzin", 3)) * 3_600_000L;
        for (Map<?, ?> map : section.getMapList("lista")) {
            String spec = String.valueOf(map.get("przedmiot"));
            int amount = map.get("ilosc") instanceof Number n ? n.intValue() : 1;
            double price = map.get("cena") instanceof Number n ? n.doubleValue() : 0;
            int stock = map.get("sztuk") instanceof Number n ? n.intValue() : 0;
            if (spec.isBlank() || amount <= 0 || price <= 0) {
                logger.warning("Czarny rynek: pomijam ofertę '" + spec + "' (zła ilość albo cena).");
                continue;
            }
            // przedmiot sprawdzamy dopiero przy otwarciu: bronie AxonGuns wczytują się po naszym pluginie
            pool.add(new Offer(spec, amount, price, Math.max(0, stock)));
        }
    }

    int size() {
        return pool.size();
    }

    Offer offer(int index) {
        return pool.get(index);
    }

    /** Ile milisekund do nowego towaru. */
    long untilRefresh() {
        return periodMillis - System.currentTimeMillis() % periodMillis;
    }

    /** Oferty w bieżącym okresie (indeksy listy), losowane na nowo po jego końcu. */
    private List<Integer> current() {
        long period = System.currentTimeMillis() / periodMillis;
        List<Integer> chosen = oasis.data().getIntegerList("czarny-rynek.aktywne");
        boolean valid = oasis.data().getLong("czarny-rynek.okres", -1) == period && !chosen.isEmpty();
        for (int index : chosen) {
            valid &= index >= 0 && index < pool.size();
        }
        if (!valid) {
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < pool.size(); i++) {
                all.add(i);
            }
            Collections.shuffle(all, random);
            chosen = new ArrayList<>(all.subList(0, Math.min(shown, all.size())));
            oasis.data().set("czarny-rynek.okres", period);
            oasis.data().set("czarny-rynek.aktywne", chosen);
            oasis.data().set("czarny-rynek.sprzedane", null);
            oasis.markDirty();
        }
        return chosen;
    }

    int sold(int index) {
        return oasis.data().getInt("czarny-rynek.sprzedane." + index, 0);
    }

    /**
     * Towar spod lady do okna handlu pasera z AxonNPC2. Każdy wiersz: {indeks oferty (Integer), przedmiot
     * (ItemStack, w ilości paczki), cena (String, sformatowana), zostało sztuk (Integer, -1 = bez limitu), ms do
     * nowego towaru (Long)}. Pusta lista, gdy paser spod lady jest wyłączony albo nie ma Vaulta.
     */
    List<Object[]> rows() {
        List<Object[]> out = new ArrayList<>();
        if (!enabled || pool.isEmpty() || !oasis.vault().available()) {
            return out;
        }
        for (int index : current()) {
            Offer offer = pool.get(index);
            ItemStack item = Items.create(offer.spec(), offer.amount());
            if (item == null) {
                continue;
            }
            int left = offer.stock() <= 0 ? -1 : Math.max(0, offer.stock() - sold(index));
            out.add(new Object[]{index, item, oasis.vault().format(offer.price()), left, untilRefresh()});
        }
        return out;
    }

    /** Kupno spod lady z okna AxonNPC2: tylko oferta z bieżącego okresu. */
    boolean buyCurrent(Player player, int index) {
        if (!enabled || !oasis.vault().available() || !current().contains(index)) {
            player.sendMessage("§8Paser: §7Tego już nie mam. Wróć, jak przyjdzie nowy towar.");
            return false;
        }
        return buy(player, index);
    }

    boolean buy(Player player, int index) {
        Offer offer = pool.get(index);
        if (offer.stock() > 0 && sold(index) >= offer.stock()) {
            player.sendMessage("§8Paser: §7Tego już nie mam. Wróć, jak przyjdzie nowy towar.");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 0.8f);
            return false;
        }
        ItemStack item = Items.create(offer.spec(), offer.amount());
        if (item == null) {
            player.sendMessage("§cTego towaru nie da się dziś kupić.");
            return false;
        }
        if (!oasis.vault().withdraw(player, offer.price())) {
            player.sendMessage("§8Paser: §7Za mało kasy. To kosztuje §f" + oasis.vault().format(offer.price()) + "§7.");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 0.8f);
            return false;
        }
        Items.give(player, Items.stacks(item, offer.amount()));
        if (offer.stock() > 0) {
            oasis.data().set("czarny-rynek.sprzedane." + index, sold(index) + 1);
        }
        oasis.markDirty();
        player.sendMessage("§8Paser: §7Interes ubity. §f" + Items.name(item) + " §7jest twój.");
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_TRADE, 0.7f, 0.8f);
        return true;
    }
}
