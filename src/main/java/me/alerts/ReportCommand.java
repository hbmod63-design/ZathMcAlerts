package me.alerts;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

public class ReportCommand implements CommandExecutor {

    private final ZathMcAlerts plugin;
    private final HttpClient http = HttpClient.newHttpClient();
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public ReportCommand(ZathMcAlerts plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        if (args.length == 0) {
            player.sendMessage(plugin.msg("usage"));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            player.sendMessage(plugin.msg("not-found"));
            return true;
        }
        if (target.equals(player)) {
            player.sendMessage(plugin.msg("self"));
            return true;
        }

        long now = System.currentTimeMillis();
        long wait = plugin.getConfig().getLong("report-cooldown-seconds", 60) * 1000;
        if (now - cooldowns.getOrDefault(player.getUniqueId(), 0L) < wait) {
            player.sendMessage(plugin.msg("cooldown"));
            return true;
        }
        cooldowns.put(player.getUniqueId(), now);

        String reason = args.length > 1
                ? String.join(" ", Arrays.copyOfRange(args, 1, args.length))
                : "No reason given";
        send(player, target.getName(), reason);
        return true;
    }

    private void send(Player reporter, String target, String reason) {
        JsonObject embed = new JsonObject();
        embed.addProperty("title", "🚨 New Report");
        embed.addProperty("color", 0x3498DB);
        embed.addProperty("description",
                "**Reporter:** `" + reporter.getName() + "`\n" +
                "**Reported player:** `" + target + "`\n" +
                "**Reason:** " + (reason.length() > 500 ? reason.substring(0, 500) : reason));

        JsonArray embeds = new JsonArray();
        embeds.add(embed);
        JsonObject mentions = new JsonObject();
        mentions.add("parse", new JsonArray()); // blocks @everyone

        JsonObject body = new JsonObject();
        body.add("embeds", embeds);
        body.add("allowed_mentions", mentions);

        String token = plugin.getConfig().getString("discord.token", "").trim();
        String channel = plugin.getConfig().getString("discord.channel-id", "").trim();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://discord.com/api/v10/channels/" + channel + "/messages"))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bot " + token)
                .header("Content-Type", "application/json")
                .header("User-Agent", "DiscordBot (https://discord.gg/zmc, 1.0)")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .whenComplete((response, error) -> {
                    boolean ok = error == null && response.statusCode() / 100 == 2;
                    if (!ok) {
                        plugin.getLogger().warning("Discord error: " +
                                (error != null ? error.getMessage() : response.statusCode() + " " + response.body()));
                    }
                    Bukkit.getScheduler().runTask(plugin,
                            () -> reporter.sendMessage(plugin.msg(ok ? "sent" : "failed")));
                });
    }
}
