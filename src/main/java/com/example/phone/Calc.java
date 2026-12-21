package com.example.phone;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Working calculator: + - * / with chained operators, decimals, C to clear, keyboard support. */
public class Calc implements AppView {

    private static final String[] KEYS = {
            "C", "/", "*", "-",
            "7", "8", "9", "+",
            "4", "5", "6", "=",
            "1", "2", "3", "0",
            ".", "<"
    };

    private String display = "0";
    private double acc = 0;
    private char op = 0;
    private boolean newEntry = true;

    @Override
    public void draw(DrawContext c, TextRenderer t, int x, int y, int w, int h, long now) {
        Draw.roundRectGradient(c, x + 6, y + 22, w - 12, 44, 12, 0xFF1C1C22, 0xFF0A0A0E);
        String shown = trim(display, 13);
        c.drawText(t, shown, x + w - 14 - t.getWidth(shown), y + 40, 0xFFFFFFFF, false);
        if (op != 0) c.drawText(t, String.valueOf(op), x + 12, y + 28, 0xFFFF9800, false);

        int cols = 4, gap = 4;
        int bw = (w - 12 - gap * (cols - 1)) / cols;
        int bh = 22;
        for (int i = 0; i < KEYS.length; i++) {
            int col = i % cols, row = i / cols;
            int bx = x + 6 + col * (bw + gap);
            int by = y + 72 + row * (bh + gap);
            String k = KEYS[i];
            int fill = isOp(k) ? 0xFFFF9800 : k.equals("C") || k.equals("<") ? 0xFF5C5C66 : 0xFF2E2E36;
            Draw.roundRectGradient(c, bx, by, bw, bh, 9, Draw.lerp(fill, 0xFFFFFFFF, 0.08f), fill);
            c.drawCenteredTextWithShadow(t, k.equals("<") ? "DEL" : k, bx + bw / 2, by + 7, 0xFFFFFFFF);
        }
    }

    private static boolean isOp(String k) {
        return k.equals("+") || k.equals("-") || k.equals("*") || k.equals("/") || k.equals("=");
    }

    @Override
    public boolean click(double px, double py, int w, int h) {
        int cols = 4, gap = 4;
        int bw = (w - 12 - gap * (cols - 1)) / cols;
        int bh = 22;
        for (int i = 0; i < KEYS.length; i++) {
            int col = i % cols, row = i / cols;
            int bx = 6 + col * (bw + gap);
            int by = 72 + row * (bh + gap);
            if (px >= bx && px < bx + bw && py >= by && py < by + bh) {
                press(KEYS[i]);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean type(String s) {
        if (s.matches("[0-9.+\\-*/=]")) { press(s); return true; }
        return false;
    }

    @Override
    public boolean key(int key) {
        if (key == 259) { backspace(); return true; }
        if (key == 257) { press("="); return true; }
        if (key == 256) { press("C"); return true; }
        return false;
    }

    private void backspace() {
        if (newEntry) return;
        display = display.length() > 1 ? display.substring(0, display.length() - 1) : "0";
    }

    private void press(String k) {
        if (k.equals("C")) {
            display = "0"; acc = 0; op = 0; newEntry = true;
        } else if (k.equals("<")) {
            backspace();
        } else if (k.matches("[0-9.]")) {
            if (newEntry) {
                display = k.equals(".") ? "0." : k;
                newEntry = false;
            } else if (!(k.equals(".") && display.contains("."))) {
                display += k;
            }
        } else {
            double cur = Double.parseDouble(display);
            if (op != 0) cur = apply(acc, cur, op);
            if (k.equals("=")) {
                display = fmt(cur);
                op = 0;
                acc = 0;
            } else {
                acc = cur;
                op = k.charAt(0);
                display = fmt(cur);
                newEntry = true;
            }
        }
    }

    private static double apply(double a, double b, char o) {
        return switch (o) {
            case '+' -> a + b;
            case '-' -> a - b;
            case '*' -> a * b;
            case '/' -> b == 0 ? 0 : a / b;
            default -> b;
        };
    }

    private static String fmt(double d) {
        if (d == Math.floor(d) && Math.abs(d) < 1e12) return String.valueOf((long) d);
        return String.format("%.6f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static String trim(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
