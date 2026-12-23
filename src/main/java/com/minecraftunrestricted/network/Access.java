package com.minecraftunrestricted.network;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Who may create boss eggs, kits and configure spawners. Creative mode (which needs
 * operator rights on servers) always works; in a single-player world the only player is
 * allowed in any game mode so the mod is usable in survival too.
 */
public final class Access {
    private Access() {
    }

    public static boolean isAllowed(ServerPlayer player) {
        if (player.isCreative()) {
            return true;
        }
        MinecraftServer server = player.level().getServer();
        return server != null && !server.isDedicatedServer() && server.getPlayerCount() <= 1;
    }

    public static boolean checkAndNotify(ServerPlayer player) {
        if (isAllowed(player)) {
            return true;
        }
        player.sendSystemMessage(Component.literal("Switch to creative mode to do that.").withStyle(ChatFormatting.RED), true);
        return false;
    }
}
