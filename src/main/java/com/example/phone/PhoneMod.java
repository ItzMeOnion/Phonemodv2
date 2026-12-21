package com.example.phone;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class PhoneMod implements ClientModInitializer {

    public static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("hand_phone", "main"));

    // Default bind: P. Rebind under Controls > Hand Phone.
    public static final KeyBinding TOGGLE_PHONE = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.hand_phone.toggle", Type.KEYSYM, GLFW.GLFW_KEY_P, CATEGORY));

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TOGGLE_PHONE.wasPressed()) {
                if (client.currentScreen instanceof PhoneScreen) {
                    client.setScreen(null);
                } else if (client.currentScreen == null) {
                    client.setScreen(new PhoneScreen());
                }
            }
        });
    }
}
