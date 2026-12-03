package dev.forgotten.depths;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class ForgottenCommand implements CommandExecutor, TabCompleter {
    private static final List<String> ITEMS = List.of("rod", "unforgotten", "pearl", "key", "fragment", "journal");
    private final ForgottenDepths plugin;

    public ForgottenCommand(ForgottenDepths plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (a.length == 0) { s.sendMessage("/forgotten <give|enter|exit> ..."); return true; }
        switch (a[0].toLowerCase()) {
            case "give" -> {
                if (a.length < 2) { s.sendMessage("/forgotten give <" + String.join("|", ITEMS) + "> [amount|volume] [player]"); return true; }
                int n = a.length > 2 ? parse(a[2], 1) : 1;
                Player target = a.length > 3 ? Bukkit.getPlayerExact(a[3]) : (s instanceof Player p ? p : null);
                if (target == null) { s.sendMessage("No target player."); return true; }
                Items it = plugin.items();
                ItemStack stack = switch (a[1].toLowerCase()) {
                    case "rod" -> it.forgottenRod();
                    case "unforgotten" -> it.unforgottenRod();
                    case "pearl" -> it.abyssalPearl(n);
                    case "key" -> it.keyOfTheLost(n);
                    case "fragment" -> it.fragment(target.getName());
                    case "journal" -> it.journal(n);
                    default -> null;
                };
                if (stack == null) { s.sendMessage("Unknown item."); return true; }
                target.getInventory().addItem(stack);
                s.sendMessage("Gave " + a[1] + " to " + target.getName());
            }
            case "enter", "exit" -> {
                Player target = a.length > 1 ? Bukkit.getPlayerExact(a[1]) : (s instanceof Player p ? p : null);
                if (target == null) { s.sendMessage("No target player."); return true; }
                if (a[0].equalsIgnoreCase("enter")) plugin.depths().sendIn(target);
                else plugin.depths().sendOut(target);
            }
            default -> s.sendMessage("/forgotten <give|enter|exit> ...");
        }
        return true;
    }

    private int parse(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        if (a.length == 1) return List.of("give", "enter", "exit");
        if (a.length == 2 && a[0].equalsIgnoreCase("give")) return ITEMS;
        return null;
    }
}
