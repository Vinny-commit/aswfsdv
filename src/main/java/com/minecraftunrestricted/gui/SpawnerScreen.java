package com.minecraftunrestricted.gui;

import com.minecraftunrestricted.client.ClientNetworking;
import com.minecraftunrestricted.network.SpawnerState;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Timer settings of a Boss Spawner block. */
public class SpawnerScreen extends ForgeScreen {
    private final SpawnerState state;

    public SpawnerScreen(SpawnerState state) {
        super("Boss Spawner");
        this.state = state;
    }

    private static boolean digits(String text) {
        return text.matches("\\d{0,6}");
    }

    private static int parse(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static Component onOff(boolean value) {
        return value ? Component.literal("ON").withStyle(ChatFormatting.GREEN) : Component.literal("OFF").withStyle(ChatFormatting.RED);
    }

    @Override
    protected void initContent() {
        int lx = px + 12;
        int cx = px + 270;
        int cw = pw - 270 - 12;
        int y = py + 44;
        label(lx, y + 4, "Seconds until the boss spawns");
        field(cx, y, cw, 16, String.valueOf(state.delaySeconds), SpawnerScreen::digits, t -> state.delaySeconds = parse(t, 1));
        y += 22;
        label(lx, y + 4, "Repeat after the boss spawned");
        button(cx, y, cw, 16, onOff(state.repeat), b -> {
            state.repeat = !state.repeat;
            b.setMessage(onOff(state.repeat));
        });
        y += 22;
        label(lx, y + 4, "Seconds between repeats");
        field(cx, y, cw, 16, String.valueOf(state.repeatSeconds), SpawnerScreen::digits, t -> state.repeatSeconds = parse(t, 1));
        y += 22;
        label(lx, y + 4, "Count down only with a player within (blocks, 0 = always)");
        field(cx, y, cw, 16, String.valueOf(state.activationRange), SpawnerScreen::digits, t -> state.activationRange = parse(t, 0));
        y += 22;
        label(lx, y + 4, "Wait for the last boss to die first");
        button(cx, y, cw, 16, onOff(state.waitForDeath), b -> {
            state.waitForDeath = !state.waitForDeath;
            b.setMessage(onOff(state.waitForDeath));
        });
        y += 30;
        int half = (pw - 32) / 2;
        Button start = button(lx, y, half, 20, Component.literal("Save & Start timer").withStyle(ChatFormatting.GREEN),
                b -> send(true, false));
        start.active = state.hasEgg;
        button(lx + half + 8, y, half, 20, "Save & Stop", b -> send(false, false));
        y += 24;
        Button take = button(lx, y, half, 20, "Take egg out", b -> send(false, true));
        take.active = state.hasEgg;
        button(lx + half + 8, y, half, 20, "Close", b -> onClose());
    }

    private void send(boolean armed, boolean takeEgg) {
        state.armed = armed;
        state.takeEgg = takeEgg;
        ClientNetworking.configureSpawner(state);
        onClose();
    }

    @Override
    protected void extractExtra(GuiGraphicsExtractor graphics) {
        String egg = state.hasEgg ? "Egg: " + state.eggName : "No egg loaded. Right-click the block holding a boss egg.";
        drawText(graphics, egg, px + 12, py + 22, state.hasEgg ? TEXT : ERR);
        String timer = state.armed ? "Running, " + Math.max(0, state.secondsLeft) + "s left when opened" : "Not running";
        drawText(graphics, timer, px + 12, py + 32, DIM);
    }
}
