package org.purpurmc.purpur.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.Collection;

public class AFKCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("afk")
            .requires((listener) -> listener.hasPermission(Permissions.COMMANDS_GAMEMASTER, "bukkit.command.afk"))
            .executes((context) -> executeSelf(context.getSource().getPlayerOrException()))
            .then(Commands.argument("targets", EntityArgument.players())
                .requires(listener -> listener.hasPermission(Permissions.COMMANDS_GAMEMASTER, "bukkit.command.afk.other"))
                .executes((context) -> execute(context.getSource(), EntityArgument.getPlayers(context, "targets")))
            )
        );
    }

    private static int executeSelf(ServerPlayer player) {
        long seconds = org.purpurmc.purpur.PurpurConfig.afkCommandCooldown;
        if (seconds > 0) {
            var cooldowns = net.minecraft.server.network.ServerGamePacketListenerImpl.afkCooldown;
            long now = System.nanoTime();
            long interval = java.util.concurrent.TimeUnit.SECONDS.toNanos(seconds);
            long remaining;
            synchronized (cooldowns) {
                long elapsed = cooldowns.containsKey(player.getUUID()) ? now - cooldowns.getLong(player.getUUID()) : interval;
                remaining = interval - elapsed;
                if (remaining <= 0) {
                    cooldowns.put(player.getUUID(), now);
                }
            }
            if (remaining > 0) {
                String msg = org.purpurmc.purpur.PurpurConfig.afkCooldown;
                if (msg != null && !msg.isEmpty()) {
                    long remainingSeconds = (remaining + 999_999_999L) / 1_000_000_000L;
                    player.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                        .deserialize(msg.replace("%time%", Long.toString(remainingSeconds))));
                }
                return 0;
            }
        }
        player.setAfk(!player.isAfk());
        return 1;
    }

    private static int execute(CommandSourceStack sender, Collection<ServerPlayer> targets) {
        for (ServerPlayer player : targets) {
            // 26.4 uses the authoritative Purpur AFK API; the older
            // transient commandAfkStatus flags no longer exist.
            // Toggle both directions, including returning from AFK.
            player.setAfk(!player.isAfk());
        }

        return targets.size();
    }
}
