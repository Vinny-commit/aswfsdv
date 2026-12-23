package com.minecraftunrestricted.gui;

import com.google.gson.JsonObject;
import com.minecraftunrestricted.client.ClientNetworking;
import com.minecraftunrestricted.network.ToolActions;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Player utilities: flight, invincibility, time, weather, XP, effects and attribute changes. */
public class ToolsScreen extends ForgeScreen {
    private static final List<String> TIMES = List.of("day", "noon", "night", "midnight");
    private static final List<String> WEATHER = List.of("clear", "rain", "thunder");
    private static final List<String> MODES = List.of("survival", "creative", "adventure", "spectator");

    private static boolean flight;
    private static boolean invincible;
    private static int timeIdx;
    private static int weatherIdx;
    private static int modeIdx;
    private static int effectIdx;
    private static int effectLevel = 1;
    private static int attrIdx;
    private static String attrValue = "1.0";
    private static String xp = "10";

    public ToolsScreen() {
        super("Tools");
    }

    private static JsonObject act(String name) {
        JsonObject o = new JsonObject();
        o.addProperty("action", name);
        return o;
    }

    private static Component onOff(boolean v) {
        return Component.literal(v ? "ON" : "OFF");
    }

    @Override
    protected void initContent() {
        tabs(3);
        int lx = px + 12;
        int cx = px + 230;
        int cw = pw - 230 - 12;
        int y = py + 44;

        label(lx, y + 4, "Flight");
        button(cx, y, cw, 16, onOff(flight), b -> {
            flight = !flight;
            JsonObject o = act("flight");
            o.addProperty("on", flight);
            ClientNetworking.tool(o);
            b.setMessage(onOff(flight));
        });
        y += 18;
        label(lx, y + 4, "Invincibility");
        button(cx, y, cw, 16, onOff(invincible), b -> {
            invincible = !invincible;
            JsonObject o = act("invincible");
            o.addProperty("on", invincible);
            ClientNetworking.tool(o);
            b.setMessage(onOff(invincible));
        });
        y += 18;
        label(lx, y + 4, "Game mode (click to apply)");
        button(cx, y, cw, 16, MODES.get(modeIdx) + "  >", b -> {
            JsonObject o = act("gamemode");
            o.addProperty("value", MODES.get(modeIdx));
            ClientNetworking.tool(o);
            modeIdx = (modeIdx + 1) % MODES.size();
            b.setMessage(Component.literal(MODES.get(modeIdx) + "  >"));
        });
        y += 18;
        label(lx, y + 4, "Time");
        button(cx, y, cw, 16, "Set " + TIMES.get(timeIdx), b -> {
            JsonObject o = act("time");
            o.addProperty("value", TIMES.get(timeIdx));
            ClientNetworking.tool(o);
            timeIdx = (timeIdx + 1) % TIMES.size();
            b.setMessage(Component.literal("Set " + TIMES.get(timeIdx)));
        });
        y += 18;
        label(lx, y + 4, "Weather");
        button(cx, y, cw, 16, "Set " + WEATHER.get(weatherIdx), b -> {
            JsonObject o = act("weather");
            o.addProperty("value", WEATHER.get(weatherIdx));
            ClientNetworking.tool(o);
            weatherIdx = (weatherIdx + 1) % WEATHER.size();
            b.setMessage(Component.literal("Set " + WEATHER.get(weatherIdx)));
        });
        y += 18;
        label(lx, y + 4, "XP levels to add (negative removes)");
        field(cx, y, 60, 16, xp, t -> t.matches("-?\\d{0,5}"), t -> xp = t);
        button(cx + 64, y, cw - 64, 16, "Apply", b -> {
            JsonObject o = act("xp");
            try {
                o.addProperty("amount", Integer.parseInt(xp.trim()));
            } catch (NumberFormatException e) {
                return;
            }
            ClientNetworking.tool(o);
        });
        y += 18;
        label(lx, y + 4, "Heal and feed");
        button(cx, y, cw, 16, "Heal", b -> ClientNetworking.tool(act("heal")));
        y += 20;

        label(lx, y + 4, "Effect (infinite, any level 0-255)");
        button(cx, y, cw, 16, ToolActions.EFFECTS.get(effectIdx) + "  >", b -> {
            effectIdx = (effectIdx + 1) % ToolActions.EFFECTS.size();
            b.setMessage(Component.literal(ToolActions.EFFECTS.get(effectIdx) + "  >"));
        });
        y += 18;
        label(lx, y + 4, "Effect level");
        field(cx, y, 40, 16, String.valueOf(effectLevel), t -> t.matches("\\d{0,3}"), t -> {
            try {
                effectLevel = Integer.parseInt(t.trim());
            } catch (NumberFormatException e) {
                effectLevel = 0;
            }
        });
        button(cx + 44, y, (cw - 44) / 2 - 2, 16, "Give", b -> {
            JsonObject o = act("effect");
            o.addProperty("id", ToolActions.EFFECTS.get(effectIdx));
            o.addProperty("level", effectLevel);
            ClientNetworking.tool(o);
        });
        button(cx + 44 + (cw - 44) / 2, y, (cw - 44) / 2, 16, "Clear all", b -> ClientNetworking.tool(act("clear_effects")));
        y += 20;

        label(lx, y + 4, "Attribute (speed, damage, health, scale...)");
        button(cx, y, cw, 16, ToolActions.ATTRIBUTES.get(attrIdx) + "  >", b -> {
            attrIdx = (attrIdx + 1) % ToolActions.ATTRIBUTES.size();
            b.setMessage(Component.literal(ToolActions.ATTRIBUTES.get(attrIdx) + "  >"));
        });
        y += 18;
        label(lx, y + 4, "Value");
        field(cx, y, 50, 16, attrValue, t -> t.matches("\\d{0,4}(\\.\\d{0,3})?"), t -> attrValue = t);
        button(cx + 54, y, (cw - 54) / 2 - 2, 16, "Set", b -> {
            JsonObject o = act("attribute");
            o.addProperty("id", ToolActions.ATTRIBUTES.get(attrIdx));
            try {
                o.addProperty("value", Double.parseDouble(attrValue));
            } catch (NumberFormatException e) {
                return;
            }
            ClientNetworking.tool(o);
        });
        button(cx + 54 + (cw - 54) / 2, y, (cw - 54) / 2, 16, "Reset", b -> {
            JsonObject o = act("attribute");
            o.addProperty("id", ToolActions.ATTRIBUTES.get(attrIdx));
            o.addProperty("reset", true);
            ClientNetworking.tool(o);
        });
        button(px + pw - 68, py + ph - 24, 60, 16, "Close", b -> onClose());
    }
}
