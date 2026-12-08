package me.alerts;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public class HealStrCommand implements CommandExecutor, Listener {

    private final ZathMcAlerts plugin;

    public HealStrCommand(ZathMcAlerts plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        int level;
        try {
            level = Integer.parseInt(args[0]);
        } catch (ArrayIndexOutOfBoundsException | NumberFormatException e) {
            level = -1;
        }
        if (level < 0 || level > 10) {
            sender.sendMessage(plugin.msg("heal-usage"));
            return true;
        }

        plugin.getConfig().set("heal-level", level);
        plugin.saveConfig();
        Bukkit.getOnlinePlayers().forEach(this::apply);
        sender.sendMessage(plugin.color(plugin.getConfig()
                .getString("messages.heal-set", "")
                .replace("%level%", String.valueOf(level))));
        return true;
    }

    public void apply(Player player) {
        int factor = 1 + plugin.getConfig().getInt("heal-level", 0);
        player.setSaturatedRegenRate(10 * factor);   // default: 10 ticks
        player.setUnsaturatedRegenRate(80 * factor); // default: 80 ticks
    }

    public void reset(Player player) {
        player.setSaturatedRegenRate(10);
        player.setUnsaturatedRegenRate(80);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        apply(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> apply(event.getPlayer()));
    }
}
