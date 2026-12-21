package com.example.phone;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Snake with rounded segments, a head with eyes, a glowing apple and round D-pad buttons. */
public class Snake implements AppView {

    private static final int GRID = 12, CELL = 12;
    private static final int BOARD = GRID * CELL;

    private final Random rng = new Random();
    private final List<int[]> snake = new ArrayList<>();
    private int[] food = {5, 5};
    private int dir = 1; // 0 up, 1 right, 2 down, 3 left
    private int nextDir = 1;
    private int score;
    private boolean dead = true;
    private long nextStep;

    private void reset() {
        snake.clear();
        snake.add(new int[]{6, 6});
        snake.add(new int[]{5, 6});
        snake.add(new int[]{4, 6});
        dir = nextDir = 1;
        score = 0;
        dead = false;
        placeFood();
        nextStep = System.currentTimeMillis() + 180;
    }

    private void placeFood() {
        do food = new int[]{rng.nextInt(GRID), rng.nextInt(GRID)};
        while (onSnake(food[0], food[1]));
    }

    private boolean onSnake(int x, int y) {
        for (int[] s : snake) if (s[0] == x && s[1] == y) return true;
        return false;
    }

    private void step() {
        dir = nextDir;
        int[] head = snake.get(0);
        int nx = head[0] + (dir == 1 ? 1 : dir == 3 ? -1 : 0);
        int ny = head[1] + (dir == 2 ? 1 : dir == 0 ? -1 : 0);
        if (nx < 0 || ny < 0 || nx >= GRID || ny >= GRID || onSnake(nx, ny)) {
            dead = true;
            return;
        }
        snake.add(0, new int[]{nx, ny});
        if (nx == food[0] && ny == food[1]) {
            score++;
            placeFood();
        } else {
            snake.remove(snake.size() - 1);
        }
    }

    @Override
    public void draw(DrawContext c, TextRenderer t, int x, int y, int w, int h, long now) {
        if (!dead && now >= nextStep) {
            step();
            nextStep = now + Math.max(70, 180 - score * 6);
        }
        int ox = x + (w - BOARD) / 2, oy = y + 22;

        Draw.roundRectGradient(c, ox - 4, oy - 4, BOARD + 8, BOARD + 8, 10, 0xFF1F3A1F, 0xFF0C1A0C);
        Draw.roundRectGradient(c, ox, oy, BOARD, BOARD, 7, 0xFF2B4D2B, 0xFF162A16);
        for (int i = 1; i < GRID; i++) {
            Draw.roundRect(c, ox + i * CELL, oy + 2, 1, BOARD - 4, 0, 0x14FFFFFF);
            Draw.roundRect(c, ox + 2, oy + i * CELL, BOARD - 4, 1, 0, 0x14FFFFFF);
        }

        // glowing apple
        int fx = ox + food[0] * CELL + CELL / 2, fy = oy + food[1] * CELL + CELL / 2;
        Draw.circle(c, fx, fy, 6, 0x44FF5252);
        Draw.circle(c, fx, fy, 4, 0xFFFF5252);
        Draw.circle(c, fx - 1, fy - 2, 1, 0xFFFFCDD2);

        // body segments, tail to head, each a rounded tile
        for (int i = snake.size() - 1; i >= 0; i--) {
            int[] s = snake.get(i);
            int sx = ox + s[0] * CELL + 1, sy = oy + s[1] * CELL + 1;
            float k = i / (float) Math.max(1, snake.size());
            int col = Draw.lerp(0xFF7BD389, 0xFF2E7D32, k);
            Draw.roundRect(c, sx, sy, CELL - 2, CELL - 2, 4, col);
        }
        int[] head = snake.get(0);
        int hx = ox + head[0] * CELL + CELL / 2, hy = oy + head[1] * CELL + CELL / 2;
        int ex = dir == 3 ? -2 : dir == 1 ? 2 : 0, ey = dir == 0 ? -2 : dir == 2 ? 2 : 0;
        Draw.circle(c, hx - 2 + ex, hy - 2 + ey, 2, 0xFFFFFFFF);
        Draw.circle(c, hx + 2 + ex, hy - 2 + ey, 2, 0xFFFFFFFF);
        Draw.circle(c, hx - 2 + ex, hy - 2 + ey, 1, 0xFF111111);
        Draw.circle(c, hx + 2 + ex, hy - 2 + ey, 1, 0xFF111111);

        c.drawText(t, "Score " + score, ox, oy - 14, 0xFFFFFFFF, false);
        if (dead) {
            Draw.roundRect(c, ox + BOARD / 2 - 56, oy + BOARD / 2 - 22, 112, 40, 10, 0xAA000000);
            c.drawCenteredTextWithShadow(t, "Game over", ox + BOARD / 2, oy + BOARD / 2 - 14, 0xFFFF5252);
            c.drawCenteredTextWithShadow(t, "tap to restart", ox + BOARD / 2, oy + BOARD / 2 + 2, 0xFFFFFFFF);
        }

        // round D-pad
        int dx = x + w / 2, dy = oy + BOARD + 38;
        dpad(c, t, dx, dy - 22, "^");
        dpad(c, t, dx - 22, dy, "<");
        dpad(c, t, dx + 22, dy, ">");
        dpad(c, t, dx, dy + 22, "v");
    }

    private void dpad(DrawContext c, TextRenderer t, int cx, int cy, String s) {
        Draw.circle(c, cx, cy, 9, 0xFF3A3A44);
        Draw.circle(c, cx, cy, 8, 0xFF4A4A56);
        c.drawCenteredTextWithShadow(t, s, cx, cy - 3, 0xFFFFFFFF);
    }

    @Override
    public boolean click(double px, double py, int w, int h) {
        int ox = (w - BOARD) / 2, oy = 22;
        int dx = w / 2, dy = oy + BOARD + 38;
        if (dead) { reset(); return true; }
        if (inCircle(px, py, dx, dy - 22)) { if (dir != 2) nextDir = 0; return true; }
        if (inCircle(px, py, dx - 22, dy)) { if (dir != 1) nextDir = 3; return true; }
        if (inCircle(px, py, dx + 22, dy)) { if (dir != 3) nextDir = 1; return true; }
        if (inCircle(px, py, dx, dy + 22)) { if (dir != 0) nextDir = 2; return true; }
        return true;
    }

    @Override
    public boolean key(int key) {
        if (dead && (key == 82 || key == 32)) { reset(); return true; }
        if (key == 265 && dir != 2) nextDir = 0;
        if (key == 264 && dir != 0) nextDir = 2;
        if (key == 263 && dir != 1) nextDir = 3;
        if (key == 262 && dir != 3) nextDir = 1;
        return false;
    }

    private static boolean inCircle(double px, double py, int cx, int cy) {
        double dx = px - cx, dy = py - cy;
        return dx * dx + dy * dy <= 10 * 10;
    }
}
