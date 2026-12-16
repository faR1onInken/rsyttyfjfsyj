/* Copyright (c) 2026 MotionBlur. All rights reserved. */
package dev.motionblur;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public class MotionBlurClient implements ClientModInitializer {
    private static KeyBinding stopKey;
    private static boolean openNext;

    @Override
    public void onInitializeClient() {
        Config.load();
        stopKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motionblur.stop", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.motionblur"));

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String m = message.trim().toLowerCase(Locale.ROOT);
            if (m.equals(".ahsell")) {
                openNext = true;
                return false;
            }
            if (m.equals(".ahstop") || m.equals(".ahsell stop")) {
                MotionBlurSeller.stop("Остановлено.");
                return false;
            }
            return true;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (openNext && mc.player != null) {
                openNext = false;
                mc.setScreen(new MotionBlurScreen());
            }
            while (stopKey.wasPressed()) {
                MotionBlurSeller.stop("Остановлено (клавиша).");
            }
            MotionBlurSeller.tick(mc);
        });
    }
}
