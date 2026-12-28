package pl.axon.structure.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import pl.axon.structure.AxonStructurePlugin;

import java.util.List;
import java.util.Locale;

/**
 * Komenda dla graczy: {@code /oaza} (co jest w oazie), i {@code /oaza ranking} (strzelnica).
 */
public final class OazaCommand implements CommandExecutor, TabCompleter {

    private final AxonStructurePlugin plugin;

    public OazaCommand(AxonStructurePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].toLowerCase(Locale.ROOT).equals("ranking")) {
            plugin.oasis().showRanking(sender);
            return true;
        }
        sender.sendMessage("§a§lOaza Świt §7– strefa bez przemocy");
        sender.sendMessage("§eStanowiska wymiany §7– kliknij ladę, drugi gracz klika tę samą; wymiana rusza, gdy obaj zatwierdzą");
        sender.sendMessage("§eSklep §7– kliknij ladę albo handlarza (wybierz towar, potem kup albo sprzedaj)");
        sender.sendMessage("§eDepozyt §7– zamknięty; przy ladzie zabierzesz rzeczy, które w nim zostały");
        sender.sendMessage("§eTablica zleceń §7– przynieś towar, dostaniesz zapłatę");
        sender.sendMessage("§eAutomaty §7w barze – jednoręki bandyta");
        sender.sendMessage("§eStrzelnica §7– strzelaj w tarcze z linii ognia; §e/" + label + " ranking §7– najlepsi w tygodniu");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String typed = args[0].toLowerCase(Locale.ROOT);
        return List.of("ranking").stream().filter(s -> s.startsWith(typed)).toList();
    }
}
