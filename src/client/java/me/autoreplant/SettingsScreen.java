package me.autoreplant;

import java.util.function.Supplier;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
    private static final int[] DELAYS = {1, 2, 5, 10, 20};
    private int row;

    public SettingsScreen() {
        super(Component.literal("Настройки Auto Replant"));
    }

    private static String onOff(boolean v) {
        return v ? "§aВКЛ" : "§cВЫКЛ";
    }

    private void option(Supplier<String> label, Runnable click) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            click.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 110, 40 + row++ * 24, 220, 20).build());
    }

    @Override
    protected void init() {
        row = 0;
        option(() -> "Авто-посадка: " + onOff(Config.replant), () -> Config.replant = !Config.replant);
        option(() -> "Задержка посадки: " + Config.delay + " тик.", () -> {
            int next = DELAYS[0];
            for (int d : DELAYS) {
                if (d > Config.delay) {
                    next = d;
                    break;
                }
            }
            Config.delay = next;
        });
        option(() -> "Возвращать прежний слот: " + onOff(Config.returnSlot), () -> Config.returnSlot = !Config.returnSlot);
        option(() -> "Защита незрелых посевов: " + onOff(Config.protect), () -> Config.protect = !Config.protect);
        option(() -> "Готово", this::onClose);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 20, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        Config.save();
        super.onClose();
    }

    @Override
    public void removed() {
        Config.save();
    }
}
