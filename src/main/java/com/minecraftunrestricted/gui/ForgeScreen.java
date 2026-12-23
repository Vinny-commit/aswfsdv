package com.minecraftunrestricted.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Shared dark panel, labels, status line and widget helpers for the mod's screens. */
public abstract class ForgeScreen extends Screen {
    public static final int BG = 0xF0181820;
    public static final int HEADER = 0xFF20202B;
    public static final int BORDER = 0xFF3A3A4E;
    public static final int ACCENT = 0xFF3FBF6F;
    public static final int TEXT = 0xFFE8E8F0;
    public static final int DIM = 0xFF9A9AB0;
    public static final int OK = 0xFF66E08A;
    public static final int ERR = 0xFFFF6B6B;

    private static String status = "";
    private static boolean statusError;

    private record Label(int x, int y, Component text, int color) {
    }

    private final List<Label> labels = new ArrayList<>();
    protected int px;
    protected int py;
    protected int pw;
    protected int ph;

    protected ForgeScreen(String title) {
        super(Component.literal(title));
    }

    public static void setStatus(String message, boolean error) {
        status = message;
        statusError = error;
    }

    protected abstract void initContent();

    @Override
    protected void init() {
        labels.clear();
        pw = Math.min(width - 12, 470);
        ph = Math.min(height - 12, 310);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        initContent();
    }

    protected void rebuild() {
        rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xB0080810);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        extractBackground(graphics, mouseX, mouseY, delta);
        graphics.fill(px, py, px + pw, py + ph, BG);
        graphics.fill(px, py, px + pw, py + 14, HEADER);
        graphics.fill(px, py + 14, px + pw, py + 15, ACCENT);
        graphics.fill(px, py, px + pw, py + 1, BORDER);
        graphics.fill(px, py + ph - 1, px + pw, py + ph, BORDER);
        graphics.fill(px, py, px + 1, py + ph, BORDER);
        graphics.fill(px + pw - 1, py, px + pw, py + ph, BORDER);
        graphics.text(font, "Minecraft Unrestricted", px + 6, py + 3, ACCENT, false);
        graphics.text(font, getTitle().getString(), px + pw - 6 - font.width(getTitle().getString()), py + 3, DIM, false);
        for (Label label : labels) {
            graphics.text(font, label.text().getString(), label.x(), label.y(), label.color(), false);
        }
        extractExtra(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (!status.isEmpty()) {
            String shown = status.length() > 90 ? status.substring(0, 90) : status;
            graphics.text(font, shown, px + 6, py + ph - 11, statusError ? ERR : OK, false);
        }
    }

    protected void extractExtra(GuiGraphicsExtractor graphics) {
    }

    protected void label(int x, int y, String text) {
        labels.add(new Label(x, y, Component.literal(text), DIM));
    }

    protected void drawText(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        graphics.text(font, text, x, y, color, false);
    }

    protected Button button(int x, int y, int w, int h, String text, Consumer<Button> action) {
        return button(x, y, w, h, Component.literal(text), action);
    }

    protected Button button(int x, int y, int w, int h, Component text, Consumer<Button> action) {
        return addRenderableWidget(Button.builder(text, b -> action.accept(b)).pos(x, y).size(w, h).build());
    }

    protected EditBox field(int x, int y, int w, int h, String value, Predicate<String> allowed,
                            Consumer<String> onChange) {
        EditBox box = new EditBox(font, x, y, w, h, Component.empty());
        box.setMaxLength(256);
        box.setValue(value == null ? "" : value);
        if (allowed != null) {
            String[] last = {box.getValue()};
            boolean[] busy = {false};
            box.setResponder(text -> {
                if (busy[0]) {
                    return;
                }
                if (allowed.test(text)) {
                    last[0] = text;
                    onChange.accept(text);
                } else {
                    busy[0] = true;
                    box.setValue(last[0]);
                    busy[0] = false;
                }
            });
        } else {
            box.setResponder(onChange);
        }
        return addRenderableWidget(box);
    }

    /** The four main tabs shared by the library, item and tools screens. */
    protected void tabs(int active) {
        String[] names = {"Bosses", "Kits", "Items", "Tools"};
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            Button b = button(px + 8 + i * 70, py + 20, 66, 16, names[i], x -> {
                switch (index) {
                    case 0 -> open(LibraryScreen.tab(false));
                    case 1 -> open(LibraryScreen.tab(true));
                    case 2 -> open(new ItemsScreen());
                    default -> open(new ToolsScreen());
                }
            });
            b.active = index != active;
        }
    }

    protected void open(Screen screen) {
        minecraft.gui.setScreen(screen);
    }
}
