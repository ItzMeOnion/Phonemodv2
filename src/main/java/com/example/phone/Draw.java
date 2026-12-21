package com.example.phone;

import net.minecraft.client.gui.DrawContext;

/** Shape helpers: rounded rects, circles, polygons, gradients and soft shadows. */
public final class Draw {
    private Draw() {}

    public static int lerp(int a, int b, float t) {
        int aa = (a >>> 24) & 255, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = (b >>> 24) & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        int A = (int) (aa + (ba - aa) * t), R = (int) (ar + (br - ar) * t);
        int G = (int) (ag + (bg - ag) * t), B = (int) (ab + (bb - ab) * t);
        return (A << 24) | (R << 16) | (G << 8) | B;
    }

    public static int alpha(int col, int a) {
        return (a << 24) | (col & 0xFFFFFF);
    }

    /** Horizontal inset of a rounded rect at row i (0..h-1) for corner radius r. */
    private static int inset(int i, int h, int r) {
        if (r <= 0) return 0;
        double d;
        if (i < r) d = r - (i + 0.5);
        else if (i >= h - r) d = (i + 0.5) - (h - r);
        else return 0;
        double dx = Math.sqrt(Math.max(0, (double) r * r - d * d));
        return (int) Math.round(r - dx);
    }

    public static void roundRect(DrawContext c, int x, int y, int w, int h, int r, int col) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < h; i++) {
            int in = inset(i, h, r);
            c.fill(x + in, y + i, x + w - in, y + i + 1, col);
        }
    }

    public static void roundRectGradient(DrawContext c, int x, int y, int w, int h, int r, int top, int bot) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < h; i++) {
            int in = inset(i, h, r);
            c.fill(x + in, y + i, x + w - in, y + i + 1, lerp(top, bot, i / (float) Math.max(1, h - 1)));
        }
    }

    /** Rounded rect with a 1px outline. */
    public static void roundRectOutlined(DrawContext c, int x, int y, int w, int h, int r, int fill, int edge) {
        roundRect(c, x, y, w, h, r, edge);
        roundRect(c, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fill);
    }

    public static void circle(DrawContext c, int cx, int cy, int r, int col) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            c.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, col);
        }
    }

    /** Filled polygon via scanline. */
    public static void poly(DrawContext c, int[] xs, int[] ys, int col) {
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (int y : ys) { minY = Math.min(minY, y); maxY = Math.max(maxY, y); }
        int n = xs.length;
        for (int y = minY; y <= maxY; y++) {
            double yc = y + 0.5;
            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                double y1 = ys[i], y2 = ys[j];
                if ((y1 <= yc && y2 > yc) || (y2 <= yc && y1 > yc)) {
                    double x = xs[i] + (yc - y1) * (xs[j] - xs[i]) / (y2 - y1);
                    lo = Math.min(lo, x);
                    hi = Math.max(hi, x);
                }
            }
            if (lo <= hi) c.fill((int) Math.round(lo), y, (int) Math.round(hi), y + 1, col);
        }
    }

    public static void tri(DrawContext c, int x1, int y1, int x2, int y2, int x3, int y3, int col) {
        poly(c, new int[]{x1, x2, x3}, new int[]{y1, y2, y3}, col);
    }

    /** Thick line made of overlapping circles. */
    public static void line(DrawContext c, int x1, int y1, int x2, int y2, int thick, int col) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int s = 0; s <= steps; s++) {
            int x = x1 + (x2 - x1) * s / Math.max(1, steps);
            int y = y1 + (y2 - y1) * s / Math.max(1, steps);
            circle(c, x, y, Math.max(1, thick / 2), col);
        }
    }

    /** Soft drop shadow: stacked, fading rounded rects around the shape. */
    public static void shadow(DrawContext c, int x, int y, int w, int h, int r, int spread, int maxAlpha) {
        for (int k = spread; k >= 1; k--) {
            int a = maxAlpha * (spread - k + 1) / (spread * 2);
            roundRect(c, x - k, y - k + 3, w + 2 * k, h + 2 * k, r + k, alpha(0x000000, a));
        }
    }
}
