package com.example.phone;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The phone: a rounded case with a notch, side buttons, a status bar with a fake battery,
 * and a home screen of draggable app icons. Drawn on the right-hand side of the screen.
 * The game keeps running behind it.
 */
public class PhoneScreen extends Screen {

    // ---- size and shape ----
    private static final int W = 200, H = 410, BEZEL = 9;
    private static final int CASE_R = 36, SCREEN_R = 26;
    private static final int GRID_PITCH_X = 46, GRID_PITCH_Y = 62, TILE = 40;

    // ---- apps ----
    private enum App {
        CALC("Calc", 0xFF546E7A, 0xFF90A4AE),
        SNAKE("Snake", 0xFF2E7D32, 0xFF81C784),
        FLAPPY("Flappy", 0xFFFFA000, 0xFFFFE082),
        CHESS("Chess", 0xFF5D4037, 0xFFBCAAA4),
        MESSAGES("Messages", 0xFF1565C0, 0xFF64B5F6),
        CALLS("Calls", 0xFF00897B, 0xFF69F0AE),
        SETTINGS("Settings", 0xFF424242, 0xFF9E9E9E);

        final String label; final int top, bot;
        App(String label, int top, int bot) { this.label = label; this.top = top; this.bot = bot; }
    }

    // ---- customisation ----
    // {top, bottom, glow} for each wallpaper
    private static final int[][] WALLPAPERS = {
            {0xFF1B2A4A, 0xFF060A16, 0xFF5C7CFA}, // night
            {0xFFFF9A76, 0xFF6A1B9A, 0xFFFFD180}, // sunset
            {0xFF2E7D5B, 0xFF04160E, 0xFF69F0AE}, // forest
            {0xFF3A3F4B, 0xFF0A0B0F, 0xFFB0BEC5}, // graphite
            {0xFFF48FB1, 0xFF4A148C, 0xFFFCE4EC}, // pink dusk
    };
    private static final String[] WALLPAPER_NAMES = {"Night", "Sunset", "Forest", "Graphite", "Pink dusk"};
    // {top, bottom} gradient for the case
    private static final int[][] CASES = {
            {0xFF4A4A52, 0xFF0B0B0E}, // black
            {0xFFF7F7FA, 0xFFC9CAD2}, // white
            {0xFF5AAEFF, 0xFF1565C0}, // blue
            {0xFFFF7A7A, 0xFFB71C1C}, // red
            {0xFF7EEFB0, 0xFF1B5E20}, // green
            {0xFFFFE28A, 0xFFB8860B}, // gold
    };
    private static final String[] CASE_NAMES = {"Black", "White", "Blue", "Red", "Green", "Gold"};

    private int wallpaper = 0;
    private int caseColour = 0;

    // ---- state ----
    private App app = App.SETTINGS; // placeholder, set to HOME below
    private boolean atHome = true;
    private final Map<App, AppView> views = new EnumMap<>(App.class);
    private final List<App> order = new ArrayList<>(List.of(App.values()));
    private int dragIdx = -1;
    private boolean dragging = false;
    private double dragX, dragY, pressX, pressY;

    // geometry, refreshed every frame so mouse handling matches what is drawn
    private int sx, sy, sw, sh, cx, cy, cw, ch;

    public PhoneScreen() {
        super(Text.literal("Phone"));
        views.put(App.CALC, new Calc());
        views.put(App.SNAKE, new Snake());
        views.put(App.FLAPPY, new Flappy());
        views.put(App.CHESS, new AppView() {
            private final Chess chess = new Chess();
            @Override public void draw(DrawContext c, TextRenderer t, int x, int y, int w, int h, long now) {
                chess.draw(c, t, x, y, w, h, now);
            }
            @Override public boolean click(double px, double py, int w, int h) {
                // leave the top-left corner free so the back gesture works
                if (py < 16 && px < 40) return false;
                chess.click(px, py, w);
                return true;
            }
        });
        views.put(App.MESSAGES, new People(false));
        views.put(App.CALLS, new People(true));
        views.put(App.SETTINGS, new SettingsView());
        app = App.CALC;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // =====================================================================
    // Rendering
    // =====================================================================

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        int x0 = width - W - 20;
        int y0 = (height - H) / 2;

        // soft shadow behind the phone
        Draw.shadow(c, x0, y0, W, H, CASE_R, 14, 110);

        // side buttons
        int[] side = CASES[caseColour];
        Draw.roundRect(c, x0 - 3, y0 + 92, 4, 26, 2, side[1]);      // volume up
        Draw.roundRect(c, x0 - 3, y0 + 124, 4, 40, 2, side[1]);     // volume down
        Draw.roundRect(c, x0 + W - 1, y0 + 110, 4, 56, 2, side[1]); // power

        // case
        Draw.roundRectGradient(c, x0, y0, W, H, CASE_R, side[0], side[1]);
        Draw.roundRect(c, x0 + 2, y0 + 2, W - 4, H - 4, CASE_R - 2, 0xFF000000);

        // screen
        sx = x0 + BEZEL; sy = y0 + BEZEL; sw = W - 2 * BEZEL; sh = H - 2 * BEZEL;
        int[] wp = WALLPAPERS[wallpaper];
        Draw.roundRectGradient(c, sx, sy, sw, sh, SCREEN_R, wp[0], wp[1]);
        Draw.circle(c, sx + sw - 44, sy + sh / 3, 36, Draw.alpha(wp[2], 40));
        Draw.circle(c, sx + 36, sy + sh - 90, 30, Draw.alpha(wp[2], 30));

        // notch
        Draw.roundRect(c, sx + sw / 2 - 36, sy + 5, 72, 18, 9, 0xFF000000);

        // status bar: time, signal, fake battery
        TextRenderer t = textRenderer;
        c.drawText(t, "9:41", sx + 18, sy + 10, 0xFFFFFFFF, false);
        for (int i = 0; i < 4; i++) {
            Draw.roundRect(c, sx + sw - 62 + i * 4, sy + 14 - i * 2, 2, 2 + i * 2, 0, 0xFFFFFFFF);
        }
        Icons.battery(c, sx + sw - 34, sy + 10, 78, 0xFFFFFFFF);

        // content area
        cx = sx + 6; cy = sy + 28; cw = sw - 12; ch = sh - 28 - 16;

        if (atHome) {
            drawHome(c, t, now);
        } else {
            AppView v = views.get(app);
            if (v != null) v.draw(c, t, cx, cy, cw, ch, now);
        }

        // home bar
        Draw.roundRect(c, sx + sw / 2 - 34, sy + sh - 9, 68, 4, 2, atHome ? 0xAAFFFFFF : 0xFFFFFFFF);

        if (dragging && dragIdx >= 0) {
            drawTile(c, t, order.get(dragIdx), (int) dragX - TILE / 2, (int) dragY - TILE / 2, true);
        }
    }

    private void drawHome(DrawContext c, TextRenderer t, long now) {
        c.drawCenteredTextWithShadow(t, "Tuesday 9:41", cx + cw / 2, cy + 6, 0xFFFFFFFF);
        int gx0 = gridX0();
        for (int i = 0; i < order.size(); i++) {
            if (dragging && i == dragIdx) continue;
            int tx = cx + gx0 + (i % 4) * GRID_PITCH_X;
            int ty = cy + 40 + (i / 4) * GRID_PITCH_Y;
            drawTile(c, t, order.get(i), tx, ty, false);
        }
    }

    private void drawTile(DrawContext c, TextRenderer t, App a, int tx, int ty, boolean lifted) {
        if (lifted) Draw.shadow(c, tx, ty, TILE, TILE, 12, 6, 120);
        Draw.roundRectGradient(c, tx, ty, TILE, TILE, 12, a.top, a.bot);
        Draw.roundRect(c, tx + 1, ty + 1, TILE - 2, 1, 0, 0x33FFFFFF);
        Icons.app(c, a.name(), tx + TILE / 2, ty + TILE / 2);
        c.drawCenteredTextWithShadow(t, a.label, tx + TILE / 2, ty + TILE + 4, 0xFFFFFFFF);
    }

    private int gridX0() {
        return (cw - (3 * GRID_PITCH_X + TILE)) / 2;
    }

    // =====================================================================
    // Mouse
    // =====================================================================

    @Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (!inside(mx, my, sx, sy, sw, sh)) return super.mouseClicked(click, doubled);

        if (atHome) {
            int gx0 = gridX0();
            for (int i = 0; i < order.size(); i++) {
                int tx = cx + gx0 + (i % 4) * GRID_PITCH_X;
                int ty = cy + 40 + (i / 4) * GRID_PITCH_Y;
                if (inside(mx, my, tx, ty, TILE, TILE)) {
                    dragIdx = i;
                    pressX = mx; pressY = my;
                    dragX = mx; dragY = my;
                    dragging = false;
                    return true;
                }
            }
            return true;
        }

        // home bar goes back to the home screen
        if (inside(mx, my, sx + sw / 2 - 34, sy + sh - 14, 68, 12)) { goHome(); return true; }

        AppView v = views.get(app);
        if (v != null && inside(mx, my, cx, cy, cw, ch)) {
            if (v.click(mx - cx, my - cy, cw, ch)) return true;
        }
        // top-left back gesture when the app did not use the click
        if (inside(mx, my, cx, cy, 40, 16)) { goHome(); return true; }
        return true;
    }

    @Override
    public boolean mouseDragged(net.minecraft.client.gui.Click click, double dx, double dy) {
        if (dragIdx >= 0) {
            dragX = click.x();
            dragY = click.y();
            if (!dragging && Math.hypot(dragX - pressX, dragY - pressY) > 4) dragging = true;
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(net.minecraft.client.gui.Click click) {
        if (dragIdx >= 0) {
            if (dragging) {
                // drop: move the app to the grid cell nearest the release point
                int ci = (int) Math.round((dragX - (cx + gridX0()) - TILE / 2.0) / GRID_PITCH_X);
                int ri = (int) Math.round((dragY - (cy + 40) - TILE / 2.0) / GRID_PITCH_Y);
                ci = Math.max(0, Math.min(3, ci));
                ri = Math.max(0, ri);
                int target = Math.min(order.size() - 1, ri * 4 + ci);
                App moved = order.remove(dragIdx);
                order.add(Math.max(0, Math.min(order.size(), target)), moved);
            } else {
                openApp(order.get(dragIdx));
            }
            dragIdx = -1;
            dragging = false;
            return true;
        }
        return super.mouseReleased(click);
    }

    // =====================================================================
    // Keyboard
    // =====================================================================

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        int key = input.key();
        if (key == 256) { // Esc: back to home first, then close the phone
            if (!atHome) { goHome(); return true; }
            return super.keyPressed(input);
        }
        if (!atHome) {
            AppView v = views.get(app);
            if (v != null && v.key(key)) return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharInput input) {
        if (!atHome) {
            AppView v = views.get(app);
            String s = new String(Character.toChars(input.codepoint()));
            if (v != null && v.type(s)) return true;
        }
        return super.charTyped(input);
    }

    // =====================================================================
    // Navigation
    // =====================================================================

    private void openApp(App a) {
        app = a;
        atHome = false;
        AppView v = views.get(a);
        if (v != null) v.onOpen();
    }

    private void goHome() {
        atHome = true;
    }

    // =====================================================================
    // Settings app: wallpaper, case, bot ELO
    // =====================================================================

    private final class SettingsView implements AppView {
        @Override
        public void draw(DrawContext c, TextRenderer t, int x, int y, int w, int h, long now) {
            c.drawText(t, "Settings", x + 6, y + 2, 0xFFFFFFFF, false);

            // wallpaper row
            Draw.roundRect(c, x + 4, y + 22, w - 8, 26, 10, 0x55000000);
            c.drawText(t, "Wallpaper", x + 12, y + 30, 0xFFFFFFFF, false);
            int[] wp = WALLPAPERS[wallpaper];
            Draw.roundRectGradient(c, x + w - 46, y + 26, 34, 16, 6, wp[0], wp[1]);

            // case row
            Draw.roundRect(c, x + 4, y + 54, w - 8, 26, 10, 0x55000000);
            c.drawText(t, "Case", x + 12, y + 62, 0xFFFFFFFF, false);
            int[] cs = CASES[caseColour];
            Draw.roundRectGradient(c, x + w - 46, y + 58, 34, 16, 6, cs[0], cs[1]);

            // ELO row
            Draw.roundRect(c, x + 4, y + 86, w - 8, 40, 10, 0x55000000);
            c.drawText(t, "Chess bot", x + 12, y + 92, 0xFFFFFFFF, false);
            c.drawText(t, "ELO " + Chess.botElo, x + 12, y + 108, 0xFFBBBBBB, false);
            Draw.roundRect(c, x + w - 80, y + 96, 32, 20, 8, 0xFF3A3A44);
            c.drawCenteredTextWithShadow(t, "-", x + w - 64, y + 102, 0xFFFFFFFF);
            Draw.roundRect(c, x + w - 42, y + 96, 32, 20, 8, 0xFF00A152);
            c.drawCenteredTextWithShadow(t, "+", x + w - 26, y + 102, 0xFFFFFFFF);

            c.drawCenteredTextWithShadow(t, "tap a row to change it", x + w / 2, y + h - 14, 0xFF9E9E9E);
        }

        @Override
        public boolean click(double px, double py, int w, int h) {
            if (py >= 22 && py < 48) { wallpaper = (wallpaper + 1) % WALLPAPERS.length; return true; }
            if (py >= 54 && py < 80) { caseColour = (caseColour + 1) % CASES.length; return true; }
            if (py >= 96 && py < 116) {
                if (px >= w - 80 && px < w - 48) { Chess.changeElo(-Chess.ELO_STEP); return true; }
                if (px >= w - 42 && px < w - 10) { Chess.changeElo(Chess.ELO_STEP); return true; }
            }
            return false;
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
