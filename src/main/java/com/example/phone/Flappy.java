package com.example.phone;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Flappy bird: a proper bird with wings and eye, sky gradient, clouds, capped pipes and ground. */
public class Flappy implements AppView {

    private static final int PW = 176, PH = 300, GROUND = 26;
    private static final int BIRD_X = 50;
    private static final double GRAV = 900, FLAP = -300, SPEED = 70;
    private static final int GAP = 88, SPACING = 118;
    private static final int PIPE_W = 28;

    private final Random rng = new Random();
    private final List<double[]> pipes = new ArrayList<>(); // x, gapTop
    private final double[][] clouds = {{30, 40}, {110, 70}, {150, 25}};
    private double birdY, vel, wing;
    private int score, best;
    private boolean dead = true;
    private long lastNow = 0;

    private void reset() {
        birdY = PH / 2.0;
        vel = 0;
        pipes.clear();
        score = 0;
        dead = false;
        pipes.add(new double[]{PW + 20, 90});
    }

    private void step(double dt) {
        vel += GRAV * dt;
        birdY += vel * dt;
        wing += dt * 18;
        for (double[] p : pipes) p[0] -= SPEED * dt;
        for (double[] cl : clouds) cl[0] -= 8 * dt;
        for (double[] cl : clouds) if (cl[0] < -30) cl[0] += PW + 60;
        if (!pipes.isEmpty() && pipes.get(0)[0] < -PIPE_W) pipes.remove(0);
        if (pipes.isEmpty() || pipes.get(pipes.size() - 1)[0] < PW - SPACING) {
            pipes.add(new double[]{PW + 10, 30 + rng.nextInt(PH - GROUND - GAP - 60)});
        }
        for (double[] p : pipes) {
            if (p[0] + PIPE_W < BIRD_X && !Double.isNaN(p[1]) && Math.abs(p[0] + PIPE_W - BIRD_X) < SPEED * dt + 0.5) {
                score++;
            }
            boolean overlapX = BIRD_X + 9 > p[0] && BIRD_X - 9 < p[0] + PIPE_W;
            if (overlapX && (birdY - 9 < p[1] || birdY + 9 > p[1] + GAP)) die();
        }
        if (birdY + 9 > PH - GROUND || birdY - 9 < 0) die();
    }

    private void die() {
        if (dead) return;
        dead = true;
        best = Math.max(best, score);
    }

    @Override
    public void draw(DrawContext c, TextRenderer t, int x, int y, int w, int h, long now) {
        if (lastNow == 0) lastNow = now;
        double dt = Math.min(0.05, (now - lastNow) / 1000.0);
        lastNow = now;
        if (!dead) step(dt);

        int ox = x + (w - PW) / 2, oy = y + 22;
        Draw.roundRectGradient(c, ox, oy, PW, PH, 12, 0xFF6EC6FF, 0xFFBDE9FF);
        for (double[] cl : clouds) {
            int cx = ox + (int) cl[0], cy = oy + (int) cl[1];
            Draw.circle(c, cx, cy, 7, 0xCCFFFFFF);
            Draw.circle(c, cx + 8, cy + 2, 6, 0xCCFFFFFF);
            Draw.circle(c, cx - 7, cy + 3, 5, 0xCCFFFFFF);
        }
        for (double[] p : pipes) {
            int px = ox + (int) p[0];
            int gt = (int) p[1];
            Draw.roundRectGradient(c, px, oy, PIPE_W, gt, 4, 0xFF5BBF4A, 0xFF2E7D32);
            Draw.roundRect(c, px - 3, oy + gt - 12, PIPE_W + 6, 12, 4, 0xFF43A047);
            int gb = gt + GAP;
            Draw.roundRectGradient(c, px, oy + gb, PIPE_W, PH - GROUND - gb, 4, 0xFF5BBF4A, 0xFF2E7D32);
            Draw.roundRect(c, px - 3, oy + gb, PIPE_W + 6, 12, 4, 0xFF43A047);
        }
        Draw.roundRect(c, ox, oy + PH - GROUND, PW, GROUND, 0, 0xFFDCC48A);
        Draw.roundRect(c, ox, oy + PH - GROUND, PW, 6, 0, 0xFF7CB342);
        for (int i = 0; i < PW; i += 12) Draw.roundRect(c, ox + i, oy + PH - GROUND + 12, 6, 2, 1, 0x22000000);

        drawBird(c, ox + BIRD_X, oy + (int) birdY, dead ? 0 : vel);

        c.drawCenteredTextWithShadow(t, String.valueOf(score), ox + PW / 2, oy + 10, 0xFFFFFFFF);
        if (dead) {
            Draw.roundRect(c, ox + PW / 2 - 56, oy + PH / 2 - 26, 112, 52, 10, 0xAA000000);
            c.drawCenteredTextWithShadow(t, "Flappy", ox + PW / 2, oy + PH / 2 - 18, 0xFFFFD21F);
            c.drawCenteredTextWithShadow(t, "best " + best, ox + PW / 2, oy + PH / 2 - 4, 0xFFFFFFFF);
            c.drawCenteredTextWithShadow(t, "tap to flap", ox + PW / 2, oy + PH / 2 + 10, 0xFFBBBBBB);
        }
    }

    private void drawBird(DrawContext c, int bx, int by, double v) {
        int tilt = (int) Math.max(-3, Math.min(3, v / 60));
        Draw.circle(c, bx, by, 10, 0xFFE8A800);      // outline/shadow ring
        Draw.circle(c, bx, by, 9, 0xFFFFD21F);       // body
        Draw.circle(c, bx - 1, by + 3, 5, 0xFFFFE97A); // belly highlight
        int wy = by + 1 + (int) (Math.sin(wing) * 2);
        Draw.circle(c, bx - 4, wy, 4, 0xFFF0B400);   // wing
        Draw.circle(c, bx - 3, wy - 1, 2, 0xFFFFD21F);
        Draw.circle(c, bx + 4, by - 3, 4, 0xFFFFFFFF); // eye white
        Draw.circle(c, bx + 5, by - 3, 2, 0xFF111111); // pupil
        Draw.circle(c, bx + 5, by - 4, 1, 0xFFFFFFFF); // glint
        int tip = bx + 13, bty = by + 1 + tilt;
        Draw.tri(c, bx + 8, by - 1, bx + 8, by + 4, tip, bty + 1, 0xFFFF7043); // beak
        Draw.line(c, bx + 8, by + 1, tip, bty + 1, 1, 0xFFD84315);
    }

    @Override
    public boolean click(double px, double py, int w, int h) {
        flap();
        return true;
    }

    @Override
    public boolean key(int key) {
        if (key == 32 || key == 265 || key == 87) { flap(); return true; }
        return false;
    }

    private void flap() {
        if (dead) reset();
        vel = FLAP;
    }
}
