package pl.axon.structure.oasis;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Automat w oknie {@code /ustawienia}: trzy bębny jako kafle, przycisk gry ze stawką, wynik i tabela wypłat.
 * Losuje i wypłaca {@link SlotMachine#spin}; okno tylko pokazuje klatki, które dostaje co 2 ticki.
 */
final class SlotPanel implements SlotMachine.SpinView {

    private final OasisService oasis;
    private final SlotMachine machine;
    private SlotMachine.Symbol[] shown;
    private boolean[] stopped = {true, true, true};
    private boolean spinning;
    /** Wynik ostatniej gry w tym oknie: -1 = jeszcze nie grał. */
    private double lastWin = -1;

    private SlotPanel(OasisService oasis, SlotMachine machine) {
        this.oasis = oasis;
        this.machine = machine;
    }

    /** Otwiera okno i od razu kręci (jak klik w automat). */
    static void open(OasisService oasis, SlotMachine machine, Player player) {
        SlotPanel panel = new SlotPanel(oasis, machine);
        if (OasisPanel.open(oasis.plugin(), player, panel::build, null, null)) {
            panel.play(player);
        }
    }

    private void play(Player player) {
        if (spinning) {
            return;
        }
        if (machine.spin(player, this) != null) {
            spinning = true;
        }
    }

    @Override
    public void frame(SlotMachine.Symbol[] shown, boolean[] stopped) {
        this.shown = shown.clone();
        this.stopped = stopped.clone();
    }

    @Override
    public void done(SlotMachine.Symbol[] result, double win) {
        shown = result.clone();
        stopped = new boolean[]{true, true, true};
        lastWin = win;
        spinning = false;
    }

    private Map<String, Object> build(Player player) {
        if (!player.isOnline()) {
            return null;
        }
        Vault vault = oasis.vault();
        Map<String, Object> spec = OasisPanel.spec("Automat", "Trzy takie same symbole wypłacają najwięcej");
        spec.put("refresh", 2);
        String result = spinning ? "bębny się kręcą" : lastWin < 0 ? "—" : lastWin > 0 ? "wygrana " + vault.format(lastWin) : "nic";
        spec.put("status", List.of(
                OasisPanel.stat("Stawka", vault.format(machine.cost()), "info", -1),
                OasisPanel.stat("Saldo", vault.format(vault.balance(player)), "info", -1),
                OasisPanel.stat("Wynik", result, lastWin > 0 && !spinning ? "ok" : "info", -1)));

        List<Map<String, Object>> blocks = new ArrayList<>();
        List<Map<String, Object>> reels = new ArrayList<>();
        for (int r = 0; r < 3; r++) {
            SlotMachine.Symbol s = shown == null ? null : shown[r];
            ItemStack icon = s == null ? null : new ItemStack(s.material());
            String name = icon == null ? "?" : stopped[r] ? OasisPanel.name(icon) : "…";
            reels.add(OasisPanel.tile(icon, name, "bęben " + (r + 1), null,
                    stopped[r] && !spinning && lastWin > 0 ? "selected" : "normal", null, null));
        }
        blocks.add(OasisPanel.tiles(reels, 3));
        blocks.add(OasisPanel.buttons(List.of(OasisPanel.button(spinning ? "Kręci się…" : "Zagraj",
                "stawka " + vault.format(machine.cost()), spinning ? "disabled" : "primary",
                spinning ? null : p -> play(player)))));

        List<Object> rows = new ArrayList<>();
        for (SlotMachine.Symbol s : machine.symbols()) {
            String pays = s.multiplier() <= 0 ? "pudło" : vault.format(machine.cost() * s.multiplier());
            rows.add(List.of("3× " + OasisPanel.name(new ItemStack(s.material())), pays));
        }
        if (machine.pairMultiplier() > 0) {
            rows.add(List.of("Para (2 takie same)", vault.format(machine.cost() * machine.pairMultiplier())));
        }
        blocks.add(OasisPanel.heading("Wypłaty", "Para pustych symboli nic nie płaci."));
        Map<String, Object> table = OasisPanel.block("table", "header", List.of("Układ", "Wypłata"));
        table.put("rows", rows);
        blocks.add(table);
        spec.put("blocks", blocks);
        return spec;
    }
}
