package com.example.phone;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Messages and Calls apps, both backed by one editable contact list.
 * Contacts start empty. Add them with the + button, type a name, press Save.
 */
public class People implements AppView {

    /** A chat bubble. mine = true for sent messages. */
    static final class Msg {
        final boolean mine; final String text;
        Msg(boolean mine, String text) { this.mine = mine; this.text = text; }
    }

    static final class Contact {
        String name;
        final List<Msg> chat = new ArrayList<>();
        Contact(String name) { this.name = name; }
    }

    /** Shared between Messages and Calls, lives for the whole game session. */
    static final List<Contact> CONTACTS = new ArrayList<>();

    private enum Mode { LIST, THREAD, NEW, IN_CALL }

    private final boolean calls;
    private Mode mode = Mode.LIST;
    private int open = -1;          // index into CONTACTS
    private String draft = "";      // message draft or new-contact name
    private long callStart = 0;

    public People(boolean calls) { this.calls = calls; }

    @Override
    public void onOpen() {
        mode = Mode.LIST;
        open = -1;
    }

    private static int ax(int w) { return w - 12; }

    @Override
    public void draw(DrawContext c, TextRenderer t, int x, int y, int w, int h, long now) {
        switch (mode) {
            case LIST -> drawList(c, t, x, y, w, h);
            case THREAD -> drawThread(c, t, x, y, w, h);
            case NEW -> drawNew(c, t, x, y, w, h);
            case IN_CALL -> drawCall(c, t, x, y, w, h, now);
        }
    }

    private void header(DrawContext c, TextRenderer t, int x, int y, int w, String title, boolean back, String right) {
        Draw.roundRect(c, x + 6, y + 2, w - 12, 18, 8, 0x66000000);
        if (back) c.drawText(t, "<", x + 12, y + 7, 0xFFFFFFFF, false);
        c.drawText(t, title, x + (back ? 24 : 14), y + 7, 0xFFFFFFFF, false);
        if (right != null) {
            Draw.roundRect(c, x + w - 46, y + 4, 36, 14, 6, 0xFF1E88E5);
            c.drawCenteredTextWithShadow(t, right, x + w - 28, y + 7, 0xFFFFFFFF);
        }
    }

    private void drawList(DrawContext c, TextRenderer t, int x, int y, int w, int h) {
        header(c, t, x, y, w, calls ? "Calls" : "Messages", false, "+ New");
        if (CONTACTS.isEmpty()) {
            c.drawCenteredTextWithShadow(t, "No contacts yet", x + w / 2, y + h / 2 - 10, 0xFFBBBBBB);
            c.drawCenteredTextWithShadow(t, "tap + New to add one", x + w / 2, y + h / 2 + 2, 0xFF888888);
            return;
        }
        for (int i = 0; i < CONTACTS.size() && i < 8; i++) {
            Contact k = CONTACTS.get(i);
            int ry = y + 26 + i * 36;
            Draw.roundRect(c, x + 6, ry, w - 12, 32, 10, 0x55000000);
            Draw.circle(c, x + 24, ry + 16, 11, colourOf(k.name));
            c.drawCenteredTextWithShadow(t, initial(k.name), x + 24, ry + 12, 0xFFFFFFFF);
            c.drawText(t, trim(k.name, 14), x + 42, ry + 6, 0xFFFFFFFF, false);
            String sub = calls ? "tap to call" : (k.chat.isEmpty() ? "no messages" : trim(k.chat.get(k.chat.size() - 1).text, 18));
            c.drawText(t, sub, x + 42, ry + 17, 0xFF9E9E9E, false);
            if (calls) {
                Draw.circle(c, x + w - 22, ry + 16, 8, 0xFF00C853);
            }
        }
    }

    private void drawThread(DrawContext c, TextRenderer t, int x, int y, int w, int h) {
        Contact k = CONTACTS.get(open);
        header(c, t, x, y, w, trim(k.name, 12), true, null);
        Draw.roundRect(c, x + w - 84, y + 4, 36, 14, 6, 0xFF00C853);
        c.drawCenteredTextWithShadow(t, "Call", x + w - 66, y + 7, 0xFFFFFFFF);
        Draw.roundRect(c, x + w - 42, y + 4, 36, 14, 6, 0xFFE53935);
        c.drawCenteredTextWithShadow(t, "Del", x + w - 24, y + 7, 0xFFFFFFFF);

        int bottom = y + h - 30;
        int by = bottom;
        for (int i = k.chat.size() - 1; i >= 0 && by > y + 24; i--) {
            Msg m = k.chat.get(i);
            String shown = trim(m.text, 22);
            int bw = Math.min(w - 36, t.getWidth(shown) + 14);
            by -= 18;
            int bx = m.mine ? x + w - bw - 8 : x + 8;
            Draw.roundRect(c, bx, by, bw, 15, 7, m.mine ? 0xFF1E88E5 : 0xFF3A3A44);
            c.drawText(t, shown, bx + 7, by + 4, 0xFFFFFFFF, false);
        }
        if (k.chat.isEmpty()) c.drawCenteredTextWithShadow(t, "Say hi", x + w / 2, y + h / 2 - 20, 0xFF888888);

        Draw.roundRect(c, x + 6, y + h - 26, w - 46, 20, 9, 0xFF262630);
        c.drawText(t, draft.isEmpty() ? "type a message" : trim(draft, 22), x + 12, y + h - 20,
                draft.isEmpty() ? 0xFF777777 : 0xFFFFFFFF, false);
        Draw.circle(c, x + w - 20, y + h - 16, 10, 0xFF1E88E5);
        c.drawCenteredTextWithShadow(t, ">", x + w - 20, y + h - 19, 0xFFFFFFFF);
    }

    private void drawNew(DrawContext c, TextRenderer t, int x, int y, int w, int h) {
        header(c, t, x, y, w, "New contact", true, null);
        c.drawCenteredTextWithShadow(t, "Name", x + w / 2, y + 40, 0xFFBBBBBB);
        Draw.roundRect(c, x + 14, y + 52, w - 28, 22, 10, 0xFF262630);
        c.drawText(t, draft.isEmpty() ? "type a name" : trim(draft, 18) + "|", x + 20, y + 58,
                draft.isEmpty() ? 0xFF777777 : 0xFFFFFFFF, false);
        Draw.roundRect(c, x + 14, y + 88, w - 28, 22, 11, draft.isEmpty() ? 0xFF3A3A44 : 0xFF00C853);
        c.drawCenteredTextWithShadow(t, "Save contact", x + w / 2, y + 94, 0xFFFFFFFF);
    }

    private void drawCall(DrawContext c, TextRenderer t, int x, int y, int w, int h, long now) {
        Contact k = CONTACTS.get(open);
        header(c, t, x, y, w, "Calling", true, null);
        Draw.circle(c, x + w / 2, y + 70, 30, colourOf(k.name));
        c.drawCenteredTextWithShadow(t, initial(k.name), x + w / 2, y + 66, 0xFFFFFFFF);
        c.drawCenteredTextWithShadow(t, trim(k.name, 16), x + w / 2, y + 108, 0xFFFFFFFF);
        long secs = (now - callStart) / 1000;
        c.drawCenteredTextWithShadow(t, String.format("%d:%02d", secs / 60, secs % 60), x + w / 2, y + 122, 0xFFBBBBBB);
        Draw.roundRect(c, x + w / 2 - 40, y + h - 60, 80, 26, 13, 0xFFE53935);
        c.drawCenteredTextWithShadow(t, "End call", x + w / 2, y + h - 52, 0xFFFFFFFF);
    }

    // ---- input ----

    @Override
    public boolean click(double px, double py, int w, int h) {
        switch (mode) {
            case LIST -> {
                if (inside(px, py, w - 52, 4, 44, 16)) { mode = Mode.NEW; draft = ""; return true; }
                for (int i = 0; i < CONTACTS.size() && i < 8; i++) {
                    int ry = 26 + i * 36;
                    if (calls && inside(px, py, w - 30, ry + 8, 16, 16)) { startCall(i); return true; }
                    if (inside(px, py, 6, ry, w - 12, 32)) {
                        open = i;
                        if (calls) startCall(i); else { mode = Mode.THREAD; draft = ""; }
                        return true;
                    }
                }
            }
            case THREAD -> {
                if (inside(px, py, 4, 4, 16, 16)) { mode = Mode.LIST; return true; }
                if (inside(px, py, w - 84, 4, 36, 14)) { startCall(open); return true; }
                if (inside(px, py, w - 42, 4, 36, 14)) {
                    CONTACTS.remove(open); mode = Mode.LIST; open = -1; return true;
                }
                if (inside(px, py, w - 30, h - 26, 22, 20) && !draft.isEmpty()) {
                    CONTACTS.get(open).chat.add(new Msg(true, draft));
                    draft = "";
                    // a fake reply after a short pause, from the contact
                    CONTACTS.get(open).chat.add(new Msg(false, "lol ok"));
                    return true;
                }
            }
            case NEW -> {
                if (inside(px, py, 4, 4, 16, 16)) { mode = Mode.LIST; return true; }
                if (inside(px, py, 14, 88, w - 28, 22) && !draft.isEmpty()) {
                    CONTACTS.add(new Contact(draft.trim()));
                    draft = "";
                    mode = Mode.LIST;
                    return true;
                }
            }
            case IN_CALL -> {
                if (inside(px, py, w / 2 - 40, h - 60, 80, 26)) { mode = calls ? Mode.LIST : Mode.THREAD; return true; }
                if (inside(px, py, 4, 4, 16, 16)) { mode = calls ? Mode.LIST : Mode.THREAD; return true; }
            }
        }
        return false;
    }

    @Override
    public boolean type(String s) {
        if (mode == Mode.THREAD && draft.length() < 60) { draft += s; return true; }
        if (mode == Mode.NEW && draft.length() < 16) { draft += s; return true; }
        return false;
    }

    @Override
    public boolean key(int key) {
        if ((mode == Mode.THREAD || mode == Mode.NEW) && key == 259 && !draft.isEmpty()) {
            draft = draft.substring(0, draft.length() - 1);
            return true;
        }
        if (mode == Mode.THREAD && key == 257 && !draft.isEmpty()) {
            CONTACTS.get(open).chat.add(new Msg(true, draft));
            draft = "";
            return true;
        }
        return false;
    }

    private void startCall(int i) {
        open = i;
        mode = Mode.IN_CALL;
        callStart = System.currentTimeMillis();
    }

    // ---- helpers ----

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static String initial(String name) {
        return name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
    }

    private static int colourOf(String name) {
        int[] cols = {0xFFE53935, 0xFF8E24AA, 0xFF1E88E5, 0xFF00897B, 0xFFF4511E, 0xFF3949AB};
        return cols[Math.abs(name.hashCode()) % cols.length];
    }

    private static String trim(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
