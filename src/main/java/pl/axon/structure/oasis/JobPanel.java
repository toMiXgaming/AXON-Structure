package pl.axon.structure.oasis;

import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Tablica zleceń w oknie {@code /ustawienia}: wiersz na zlecenie (co przynieść, nagroda, ile masz) i przycisk
 * oddania. Oddaje {@link JobBoard#complete}, więc zasady (raz na okres, pełna ilość) się nie zmieniają.
 */
final class JobPanel {

    private final OasisService oasis;
    private final JobBoard board;
    private final List<Integer> jobs;

    private JobPanel(OasisService oasis, JobBoard board, List<Integer> jobs) {
        this.oasis = oasis;
        this.board = board;
        this.jobs = jobs;
    }

    static void open(OasisService oasis, JobBoard board, Player player, List<Integer> jobs) {
        JobPanel panel = new JobPanel(oasis, board, jobs);
        OasisPanel.open(oasis.plugin(), player, panel::build, null, null);
    }

    private Map<String, Object> build(Player player) {
        if (!player.isOnline()) {
            return null;
        }
        long left = board.untilRefresh();
        int doneCount = 0;
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int index : jobs) {
            JobBoard.Job job = board.job(index);
            boolean done = board.done(player, index);
            int have = Items.count(player, job.item());
            boolean ready = !done && have >= job.amount();
            if (done) {
                doneCount++;
            }
            Map<String, Object> row = new java.util.LinkedHashMap<>();
            row.put("title", job.amount() + "× " + OasisPanel.name(job.item()));
            row.put("sub", "Nagroda: " + board.rewardText(job));
            row.put("item", job.item().clone());
            row.put("value", done ? "wykonane" : "masz " + Math.min(have, 9999) + "/" + job.amount());
            row.put("valueState", done ? "ok" : ready ? "ok" : "warn");
            row.put("bar", done ? 1.0 : Math.min(1.0, have / (double) job.amount()));
            row.put("barState", done || ready ? "ok" : "warn");
            if (done) {
                row.put("state", "off");
            } else {
                row.put("button", "Oddaj");
                row.put("style", ready ? "primary" : "disabled");
                if (ready) {
                    row.put("action", (java.util.function.Consumer<Player>) p -> board.complete(player, index));
                }
            }
            rows.add(row);
        }

        Map<String, Object> spec = OasisPanel.spec("Tablica zleceń", "Przynieś towar i odbierz nagrodę");
        spec.put("status", List.of(
                OasisPanel.stat("Wykonane", doneCount + "/" + jobs.size(), doneCount == jobs.size() ? "ok" : "info",
                        jobs.isEmpty() ? -1 : doneCount / (double) jobs.size()),
                OasisPanel.stat("Nowe zlecenia", "za " + left / 3_600_000L + " h " + left / 60_000L % 60 + " min", "info", -1),
                OasisPanel.stat("Saldo", oasis.vault().format(oasis.vault().balance(player)), "info", -1)));
        List<Map<String, Object>> blocks = new ArrayList<>();
        if (rows.isEmpty()) {
            blocks.add(OasisPanel.text("Na tablicy nie ma dziś żadnych zleceń."));
        } else {
            blocks.add(OasisPanel.block("rows", "items", rows));
        }
        spec.put("blocks", blocks);
        return spec;
    }
}
