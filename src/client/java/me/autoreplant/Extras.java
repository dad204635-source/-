package me.autoreplant;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class Extras implements ClientModInitializer {
    public static boolean highlight = false;

    public static boolean allowed(Minecraft mc) {
        return mc.player != null && (mc.hasSingleplayerServer() || mc.player.hasPermissions(2));
    }

    private static KeyMapping key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.autoreplant." + name, InputConstants.Type.KEYSYM, code, KeyMapping.Category.MISC));
    }

    @Override
    public void onInitializeClient() {
        KeyMapping glowKey = key("highlight", GLFW.GLFW_KEY_H);
        KeyMapping menuKey = key("settings", GLFW.GLFW_KEY_O);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (glowKey.consumeClick()) {
                if (mc.player == null) continue;
                highlight = !highlight && allowed(mc);
                String msg = !allowed(mc) ? "Подсветка только для операторов"
                        : highlight ? "Подсветка включена" : "Подсветка выключена";
                mc.player.displayClientMessage(Component.literal(msg), true);
            }
            while (menuKey.consumeClick()) mc.setScreen(new SettingsScreen());
            if (!allowed(mc)) highlight = false;
        });
    }
}
