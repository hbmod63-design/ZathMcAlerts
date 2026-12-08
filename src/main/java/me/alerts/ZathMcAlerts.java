package me.alerts;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class ZathMcAlerts extends JavaPlugin {

    private boolean discordTurn = false;
    private HealStrCommand heal;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        heal = new HealStrCommand(this);
        getCommand("healstr").setExecutor(heal);
        getCommand("report").setExecutor(new ReportCommand(this));
        getServer().getPluginManager().registerEvents(heal, this);
        Bukkit.getOnlinePlayers().forEach(heal::apply);

        long period = Math.max(1, getConfig().getLong("alert-interval-minutes", 6)) * 60 * 20;
        Bukkit.getScheduler().runTaskTimer(this, this::sendNextAlert, period, period);
    }

    @Override
    public void onDisable() {
        if (heal != null) Bukkit.getOnlinePlayers().forEach(heal::reset);
    }

    public Component color(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text == null ? "" : text);
    }

    public Component msg(String key) {
        return color(getConfig().getString("messages." + key));
    }

    private void sendNextAlert() {
        if (discordTurn) {
            String p = "alerts.discord.";
            Component button = color(getConfig().getString(p + "button"))
                    .clickEvent(ClickEvent.openUrl(getConfig().getString(p + "link", "https://discord.gg/zmc")))
                    .hoverEvent(HoverEvent.showText(color(getConfig().getString(p + "hover"))));
            Component message = color(getConfig().getString(p + "title"))
                    .append(Component.newline())
                    .append(color(getConfig().getString(p + "text")))
                    .append(button);
            for (Player player : Bukkit.getOnlinePlayers()) player.sendMessage(message);
        } else {
            for (Player player : Bukkit.getOnlinePlayers()) {
                getConfig().getStringList("alerts.report")
                        .forEach(line -> player.sendMessage(color(line)));
            }
        }
        discordTurn = !discordTurn;
    }
}
