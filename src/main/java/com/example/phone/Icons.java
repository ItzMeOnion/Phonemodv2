package com.example.phone;

import net.minecraft.client.gui.DrawContext;

/** Hand-drawn vector-ish icons: app icons, chess pieces, battery. All drawn with Draw helpers. */
public final class Icons {
    private Icons() {}

    private static final int WHITE = 0xFFFFFFFF;

    /** Draws the icon for an app, centred at (cx, cy), roughly 40px across. */
    public static void app(DrawContext c, String name, int cx, int cy) {
        switch (name) {
            case "CALC" -> {
                Draw.roundRect(c, cx - 14, cy - 16, 28, 32, 6, 0xFF2B2B2B);
                Draw.roundRect(c, cx - 11, cy - 13, 22, 7, 2, 0xFF9CE37D);
                for (int r = 0; r < 3; r++) for (int k = 0; k < 3; k++)
                    Draw.circle(c, cx - 7 + k * 7, cy - 1 + r * 7, 2, r == 2 && k == 2 ? 0xFFFF9800 : WHITE);
            }
            case "SNAKE" -> {
                Draw.line(c, cx - 10, cy + 8, cx - 10, cy - 2, 7, 0xFF2E7D32);
                Draw.line(c, cx - 10, cy - 2, cx + 4, cy - 2, 7, 0xFF43A047);
                Draw.line(c, cx + 4, cy - 2, cx + 4, cy - 12, 7, 0xFF66BB6A);
                Draw.circle(c, cx + 4, cy - 12, 5, 0xFF81C784);
                Draw.circle(c, cx + 6, cy - 13, 1, 0xFF000000);
                Draw.circle(c, cx + 11, cy + 10, 4, 0xFFFF5252);
            }
            case "FLAPPY" -> {
                Draw.circle(c, cx, cy + 1, 13, 0xFFFFD21F);
                Draw.circle(c, cx + 4, cy - 3, 4, WHITE);
                Draw.circle(c, cx + 5, cy - 3, 2, 0xFF000000);
                Draw.tri(c, cx + 11, cy - 1, cx + 11, cy + 4, cx + 18, cy + 1, 0xFFFF7043);
                Draw.tri(c, cx - 8, cy + 3, cx - 1, cy + 3, cx - 6, cy + 11, 0xFFE8A800);
            }
            case "CHESS" -> piece(c, 'P', cx - 12, cy - 13, 24, true);
            case "MESSAGES" -> {
                Draw.roundRect(c, cx - 16, cy - 13, 32, 22, 9, WHITE);
                Draw.tri(c, cx - 8, cy + 7, cx - 2, cy + 7, cx - 10, cy + 14, WHITE);
                Draw.circle(c, cx - 8, cy - 2, 2, 0xFF1E88E5);
                Draw.circle(c, cx, cy - 2, 2, 0xFF1E88E5);
                Draw.circle(c, cx + 8, cy - 2, 2, 0xFF1E88E5);
            }
            case "CALLS" -> {
                Draw.circle(c, cx - 10, cy - 10, 5, WHITE);
                Draw.circle(c, cx + 10, cy + 10, 5, WHITE);
                Draw.line(c, cx - 10, cy - 10, cx + 10, cy + 10, 8, WHITE);
                Draw.line(c, cx - 4, cy - 3, cx + 3, cy + 4, 3, 0xFF00C853);
            }
            case "SETTINGS" -> {
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    Draw.circle(c, cx + (int) (Math.cos(a) * 15), cy + (int) (Math.sin(a) * 15), 3, WHITE);
                }
                Draw.circle(c, cx, cy, 11, WHITE);
                Draw.circle(c, cx, cy, 5, 0xFF555555);
            }
            default -> Draw.circle(c, cx, cy, 12, WHITE);
        }
    }

    /**
     * Chess piece drawn in a box of size s at (x, y). Light pieces are cream with a dark
     * outline, dark pieces are charcoal with a light rim, so both read on either square colour.
     */
    public static void piece(DrawContext c, char type, int x, int y, int s, boolean light) {
        int fill = light ? 0xFFF5EFE0 : 0xFF2E2E36;
        int edge = light ? 0xFF3B2F1E : 0xFFB8B8C4;
        int cx = x + s / 2;
        // outline pass: draw the shape in the edge colour, shifted, then the body on top
        body(c, type, cx, y, s, edge, 1);
        body(c, type, cx, y, s, fill, 0);
    }

    private static void body(DrawContext c, char type, int cx, int y, int s, int col, int grow) {
        int base = y + s - 3;
        int w = s - 6;
        switch (Character.toLowerCase(type)) {
            case 'p' -> {
                Draw.circle(c, cx, y + s / 3, s / 6 + grow, col);
                Draw.tri(c, cx - w / 4 - grow, base - 3, cx + w / 4 + grow, base - 3, cx, y + s / 3 + s / 6, col);
                Draw.roundRect(c, cx - w / 3 - grow, base - 3, 2 * w / 3 + 2 * grow, 4, 2, col);
            }
            case 'r' -> {
                Draw.roundRect(c, cx - w / 3 - grow, y + s / 4, 2 * w / 3 + 2 * grow, s / 2, 2, col);
                for (int i = 0; i < 3; i++)
                    Draw.roundRect(c, cx - w / 2 + i * (w / 3) - grow, y + 2 - grow, w / 5 + 2 * grow, 5 + grow, 1, col);
                Draw.roundRect(c, cx - w / 2 - grow, base - 3, w + 2 * grow, 4, 2, col);
            }
            case 'n' -> {
                Draw.tri(c, cx - w / 2 - grow, base - 3, cx + w / 2 + grow, base - 3, cx - 1, y + 3 - grow, col);
                Draw.poly(c, new int[]{cx - w / 4, cx + w / 4, cx + w / 3, cx - w / 3 + 1, cx - w / 2}, new int[]{y + 4, y + 2, base - 3, base - 3, base - 6}, col);
                Draw.roundRect(c, cx - w / 2 - grow, base - 3, w + 2 * grow, 4, 2, col);
            }
            case 'b' -> {
                Draw.circle(c, cx, y + 7, 3 + grow, col);
                Draw.poly(c, new int[]{cx, cx + w / 3 + grow, cx - w / 3 - grow}, new int[]{y + 3, base - 3, base - 3}, col);
                Draw.roundRect(c, cx - w / 2 - grow, base - 3, w + 2 * grow, 4, 2, col);
            }
            case 'q' -> {
                for (int i = 0; i < 5; i++) Draw.circle(c, cx - w / 2 + i * (w / 4), y + 4 + (i % 2) * 2, 2 + grow, col);
                Draw.tri(c, cx - w / 2, y + 6, cx + w / 2, y + 6, cx, base - 3, col);
                Draw.roundRect(c, cx - w / 2 - grow, base - 3, w + 2 * grow, 4, 2, col);
            }
            case 'k' -> {
                Draw.roundRect(c, cx - 1 - grow, y + 1 - grow, 3 + 2 * grow, 9 + 2 * grow, 1, col);
                Draw.roundRect(c, cx - 5 - grow, y + 4 - grow, 11 + 2 * grow, 3 + 2 * grow, 1, col);
                Draw.tri(c, cx - w / 3, y + 9, cx + w / 3, y + 9, cx, base - 3, col);
                Draw.roundRect(c, cx - w / 2 - grow, base - 3, w + 2 * grow, 4, 2, col);
            }
            default -> Draw.circle(c, cx, y + s / 2, s / 4, col);
        }
    }

    /** Battery at (x, y), 24x11 px, charge 0..100, cosmetic. */
    public static void battery(DrawContext c, int x, int y, int pct, int textCol) {
        Draw.roundRect(c, x, y, 22, 11, 3, textCol & 0x66FFFFFF);
        Draw.roundRect(c, x + 2, y + 2, 18, 7, 2, 0x00000000);
        int fillW = Math.max(1, (18 * pct) / 100);
        int col = pct <= 20 ? 0xFFFF5252 : 0xFF66E07A;
        Draw.roundRect(c, x + 2, y + 2, fillW, 7, 1, col);
        Draw.roundRect(c, x + 23, y + 3, 2, 5, 1, textCol & 0x66FFFFFF);
    }
}
