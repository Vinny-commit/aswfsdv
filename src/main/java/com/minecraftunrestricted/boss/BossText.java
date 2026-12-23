package com.minecraftunrestricted.boss;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Text styling shared by the boss name, boss bar and spawn egg. */
public final class BossText {
    private BossText() {
    }

    public static MutableComponent name(BossDefinition definition) {
        Style style = Style.EMPTY.withBold(definition.nameBold).withItalic(false);
        ChatFormatting color = color(definition.nameColor);
        if (color != null) {
            style = style.withColor(color);
        }
        return Component.literal(definition.name).setStyle(style);
    }

    /** Looks up one of the 16 chat colours by name, or null. Uses only the enum itself. */
    public static ChatFormatting color(String name) {
        if (name == null) {
            return null;
        }
        switch (name.toLowerCase(java.util.Locale.ROOT)) {
            case "black": return ChatFormatting.BLACK;
            case "dark_blue": return ChatFormatting.DARK_BLUE;
            case "dark_green": return ChatFormatting.DARK_GREEN;
            case "dark_aqua": return ChatFormatting.DARK_AQUA;
            case "dark_red": return ChatFormatting.DARK_RED;
            case "dark_purple": return ChatFormatting.DARK_PURPLE;
            case "gold": return ChatFormatting.GOLD;
            case "gray": return ChatFormatting.GRAY;
            case "dark_gray": return ChatFormatting.DARK_GRAY;
            case "blue": return ChatFormatting.BLUE;
            case "green": return ChatFormatting.GREEN;
            case "aqua": return ChatFormatting.AQUA;
            case "red": return ChatFormatting.RED;
            case "light_purple": return ChatFormatting.LIGHT_PURPLE;
            case "yellow": return ChatFormatting.YELLOW;
            case "white": return ChatFormatting.WHITE;
            default: return null;
        }
    }

    public static MutableComponent plain(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color));
    }
}
