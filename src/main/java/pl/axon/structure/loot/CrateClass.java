package pl.axon.structure.loot;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Klasa skrzyni z configu: jaki blok, jaka nazwa i jaki loot. {@code model} to klucz modelu przedmiotu
 * z paczki zasobów (np. {@code axon:zrzut}), rysowanego w miejscu bloku; pusty = zwykły blok.
 * Dla {@link Kind#MODEL} nie ma bloku wcale: model to cały pojemnik, a {@code container} mówi, jak się zachowuje.
 */
public record CrateClass(String id, String displayName, Kind kind, String decoration, String model, int minItems,
                         List<LootEntry> loot, ContainerSpec container) {

    /** Id Stali wojskowej (HQM) w AxonItems. */
    static final String HQM = "hqm";

    public enum Kind {
        CHEST, BARREL, FRAME, MODEL;

        public static Kind parse(String value) {
            return switch (value.toLowerCase(java.util.Locale.ROOT)) {
                case "chest", "skrzynia" -> CHEST;
                case "barrel", "beczka" -> BARREL;
                case "frame", "item_frame", "ramka" -> FRAME;
                case "model", "pojemnik" -> MODEL;
                default -> throw new IllegalArgumentException("nieznany blok '" + value
                        + "' (dozwolone: skrzynia, beczka, ramka, model)");
            };
        }
    }

    /**
     * Pojemnik-model (ItemDisplay + Interaction, bez bloku).
     *
     * @param brokenModel   model po rozbiciu; pusty = pojemnik się nie rozbija, PPM od razu go otwiera
     * @param hp            punkty życia beczki; każde uderzenie zabiera tyle, ile daje przedmiot w ręce
     *                      ({@code pojemniki.niszczenie}, patrz {@link BarrelMath})
     * @param respawnMillis po jakim czasie pojemnik wraca; -1 = wartość z {@code pojemniki.odnowienie-minut}
     * @param announce      komunikat na czacie, gdy pojemnik się odnowi; pusty = bez komunikatu
     * @param length        ile bloków zajmuje wzdłuż swojej osi x (skrzynia wojskowa: 2)
     * @param width         szerokość encji Interaction (klikalny obszar)
     * @param height        wysokość encji Interaction
     * @param lockMinutes   ile minut po odnowieniu pojemnik jest zablokowany (odliczanie nad modelem); 0 = bez
     */
    public record ContainerSpec(String brokenModel, double hp, long respawnMillis, String announce,
                                int length, float width, float height, int lockMinutes) {

        public boolean breakable() {
            return !brokenModel.isBlank();
        }
    }

    /**
     * Pozycja lootu: przedmiot z Minecrafta ({@code material}) albo przedmiot AxonCore ({@code axonId},
     * np. {@code scrap} z wpisu {@code axon:scrap}) tworzony przez plugin AxonItems.
     */
    public record LootEntry(Material material, String axonId, int min, int max, double chance, String name,
                            List<String> lore, String table, int fromDay) {

        public LootEntry(Material material, String axonId, int min, int max, double chance, String name,
                         List<String> lore, String table) {
            this(material, axonId, min, max, chance, name, lore, table, 0);
        }

        public LootEntry(Material material, String axonId, int min, int max, double chance, String name,
                         List<String> lore) {
            this(material, axonId, min, max, chance, name, lore, null);
        }

        /** Wpis {@code tabela:<id>}: cała tabela z loot.yml w AxonItems. */
        public static LootEntry table(String table, double chance) {
            return new LootEntry(null, null, 1, 1, chance, null, List.of(), table);
        }

        /** Nowy przedmiot albo null, gdy to przedmiot AxonCore, a AxonItems nie działa albo nie zna tego id. */
        @SuppressWarnings("deprecation")
        public ItemStack create(Random random) {
            int amount = min + (max > min ? random.nextInt(max - min + 1) : 0);
            if (axonId != null) {
                // AxonItems sam nadaje nazwę, opis, model i PDC; nazwa z configu tylko by to zasłoniła
                return AxonItemsBridge.create(axonId, Math.max(1, amount));
            }
            ItemStack item = new ItemStack(material, Math.max(1, amount));
            if (name != null || !lore.isEmpty()) {
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    if (name != null) {
                        meta.setDisplayName(name);
                    }
                    if (!lore.isEmpty()) {
                        meta.setLore(lore);
                    }
                    item.setItemMeta(meta);
                }
            }
            return item;
        }
    }

    /** Losuje przedmioty: każdy wpis ma własną szansę, a gdy wypadnie za mało, dobiera do {@code minItems}. */
    public List<ItemStack> roll(Random random) {
        return roll(random, TierConfig.Tier.NONE);
    }

    /**
     * Jak {@link #roll(Random)}, a potem tier struktury: stosy mnożone przez {@code ilosc} tieru (pojedyncze
     * przedmioty bez zmian) i dodatki tieru, każdy z własną szansą i dniem wipe'u.
     */
    public List<ItemStack> roll(Random random, TierConfig.Tier tier) {
        return roll(random, tier, 1);
    }

    /**
     * Jak {@link #roll(Random, TierConfig.Tier)} z mnożnikiem łupu ({@code loot.mnoznik}): szansa pozycji ×boost,
     * a nadmiar ponad 100% daje więcej sztuk. Tabele AxonItems dostają ten sam mnożnik do swoich pozycji.
     */
    public List<ItemStack> roll(Random random, TierConfig.Tier tier, double boost) {
        List<ItemStack> items = rollBase(random, boost);
        if (tier.amount() != 1.0) {
            for (ItemStack item : items) {
                item.setAmount(tier.scale(item.getAmount(), item.getMaxStackSize(), random));
            }
        }
        for (LootEntry extra : tier.extras()) {
            addByChance(items, extra, random, boost);
        }
        if (tier.hqmPerStructure()) {
            // HQM tej struktury przydziela Rzut (tiery.poziomy.N.hqm-na-rzut), więc z tabel nie wypada
            ItemStack hqm = AxonItemsBridge.create(HQM, 1);
            if (hqm != null) {
                items.removeIf(hqm::isSimilar);
            }
        }
        return items;
    }

    private List<ItemStack> rollBase(Random random, double boost) {
        List<ItemStack> items = new ArrayList<>();
        for (LootEntry entry : loot) {
            addByChance(items, entry, random, boost);
        }
        int guard = 0;
        while (items.size() < minItems && !loot.isEmpty() && guard++ < 32) {
            add(items, pickByChance(random), random, 1, boost);
        }
        return items;
    }

    /** Losuje pozycję. Tabela ma swoją szansę, a mnożnik idzie do jej pozycji. */
    private static void addByChance(List<ItemStack> items, LootEntry entry, Random random, double boost) {
        double chance = entry.table() != null ? entry.chance() : entry.chance() * boost;
        if (random.nextDouble() * 100.0 < chance) {
            add(items, entry, random, entry.table() != null ? 1 : Math.max(1, chance / 100.0), boost);
        }
    }

    /** Ilość × mnożnik; ułamek dolosowuje sztukę. */
    static int multiplied(int amount, double factor, Random random) {
        double value = amount * factor;
        int whole = (int) Math.floor(value);
        if (random.nextDouble() < value - whole) {
            whole++;
        }
        return Math.max(1, whole);
    }

    /** Tabele planów (plany_*) losują się raz; nie dobieramy nimi do minimum przedmiotów. */
    private static double refillWeight(LootEntry entry) {
        return entry.table() != null && entry.table().startsWith("plany_") ? 0 : Math.max(0, entry.chance());
    }

    /**
     * Pozycja do dobrania do {@code minItems}, losowana proporcjonalnie do szansy. Przy równym losowaniu
     * dobieranie robiło rzadkie przedmioty częstszymi (korpus z szansą 5% wypadał w praktyce w ok. 10%).
     */
    LootEntry pickByChance(Random random) {
        double total = 0;
        for (LootEntry entry : loot) {
            total += refillWeight(entry);
        }
        if (total <= 0) {
            return loot.get(random.nextInt(loot.size()));
        }
        double pick = random.nextDouble() * total;
        for (LootEntry entry : loot) {
            pick -= refillWeight(entry);
            if (pick < 0) {
                return entry;
            }
        }
        return loot.get(loot.size() - 1);
    }

    private static void add(List<ItemStack> items, ItemStack item) {
        if (item != null) {
            items.add(item);
        }
    }

    private static void add(List<ItemStack> items, LootEntry entry, Random random, double amount, double boost) {
        if (entry.fromDay() > 0 && AxonItemsBridge.unlockDay() < entry.fromDay()) {
            return; // jak od-dnia w loot.yml AxonItems: za wcześnie w wipe'ie
        }
        if (entry.table() != null) {
            items.addAll(AxonItemsBridge.rollTable(entry.table(), boost));
            return;
        }
        ItemStack item = entry.create(random);
        if (item != null && amount > 1) {
            item.setAmount(Math.min(item.getMaxStackSize(), multiplied(item.getAmount(), amount, random)));
        }
        add(items, item);
    }

    public void fill(Inventory inventory, Random random) {
        fill(inventory, random, TierConfig.Tier.NONE);
    }

    /** Wkłada wylosowany loot (z tierem struktury) w losowe sloty. */
    public void fill(Inventory inventory, Random random, TierConfig.Tier tier) {
        fill(inventory, random, tier, 0);
    }

    /** Jak wyżej, plus {@code hqm} sztuk HQM, które ten pojemnik dostał w Rzucie struktury. */
    public void fill(Inventory inventory, Random random, TierConfig.Tier tier, int hqm) {
        fill(inventory, random, tier, hqm, 1);
    }

    /** Jak wyżej z mnożnikiem łupu. */
    public void fill(Inventory inventory, Random random, TierConfig.Tier tier, int hqm, double boost) {
        List<ItemStack> items = roll(random, tier, boost);
        if (hqm > 0) {
            add(items, AxonItemsBridge.create(HQM, hqm));
        }
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inventory.getSize(); i++) {
            slots.add(i);
        }
        Collections.shuffle(slots, random);
        int slot = 0;
        for (ItemStack item : items) {
            if (slot >= slots.size()) {
                break;
            }
            inventory.setItem(slots.get(slot++), item);
        }
    }
}
