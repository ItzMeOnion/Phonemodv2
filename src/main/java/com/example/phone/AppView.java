package com.example.phone;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Every app on the phone implements this. Coordinates passed to click() are relative to the content area. */
public interface AppView {
    void draw(DrawContext c, TextRenderer t, int x, int y, int w, int h, long now);

    /** Returns true if the click was used. */
    boolean click(double px, double py, int w, int h);

    /** Key code (GLFW). Returns true if used. */
    default boolean key(int key) { return false; }

    /** Typed characters. Returns true if used. */
    default boolean type(String s) { return false; }

    /** Called when the app is opened from home. */
    default void onOpen() {}
}
