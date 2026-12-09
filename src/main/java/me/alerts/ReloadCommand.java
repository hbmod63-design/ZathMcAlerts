package me.alerts;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class ReloadCommand implements CommandExecutor {

    private final ZathMcAlerts plugin;

    public ReloadCommand(ZathMcAlerts plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        plugin.reload();
        sender.sendMessage(plugin.color(plugin.getConfig()
                .getString("messages.reload", "&aZathMcAlerts config reloaded.")));
        return true;
    }
}
