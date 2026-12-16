/* Copyright (c) 2026 MotionBlur. All rights reserved. */
package dev.motionblur;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class SettingsScreen extends Screen {
    private final Screen parent;

    private TextFieldWidget fCycle, fScreen, fSlot, fCmd, fClicks, fLots, fCommand;
    private boolean pricePerLot, retryUnsold, chatMessages, startImmediately;
    private ButtonWidget bPrice, bRetry, bChat, bStart;
    private int colL, colR, w;

    private static final int Y0 = 36, STEP = 34;

    public SettingsScreen(Screen parent) {
        super(Text.literal("Настройки MotionBlur"));
        this.parent = parent;
        pricePerLot = Config.pricePerLot;
        retryUnsold = Config.retryUnsold;
        chatMessages = Config.chatMessages;
        startImmediately = Config.startImmediately;
    }

    @Override
    protected void init() {
        w = 170;
        colL = width / 2 - w - 10;
        colR = width / 2 + 10;

        fCycle = num(colL, Y0, Config.cycleSeconds);
        fScreen = num(colL, Y0 + STEP, Config.screenDelayMs);
        fSlot = num(colL, Y0 + 2 * STEP, Config.slotDelayMs);
        fCmd = num(colL, Y0 + 3 * STEP, Config.cmdDelayMs);
        fClicks = num(colL, Y0 + 4 * STEP, Config.clicksPerTick);
        fLots = num(colL, Y0 + 5 * STEP, Config.maxLots);

        fCommand = new TextFieldWidget(textRenderer, colR, Y0, w, 18, Text.literal(""));
        fCommand.setMaxLength(120);
        fCommand.setText(Config.command);
        addDrawableChild(fCommand);

        bPrice = toggle(colR, Y0 + STEP, () -> pricePerLot = !pricePerLot);
        bRetry = toggle(colR, Y0 + STEP + 26, () -> retryUnsold = !retryUnsold);
        bChat = toggle(colR, Y0 + STEP + 52, () -> chatMessages = !chatMessages);
        bStart = toggle(colR, Y0 + STEP + 78, () -> startImmediately = !startImmediately);
        refreshToggles();

        int by = Math.min(height - 28, Y0 + 6 * STEP + 6);
        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить"), b -> save())
                .dimensions(width / 2 - w - 10, by, w, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Отмена"), b -> close())
                .dimensions(width / 2 + 10, by, w, 20).build());
    }

    private TextFieldWidget num(int x, int y, int value) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 18, Text.literal(""));
        f.setTextPredicate(s -> s.matches("\\d{0,6}"));
        f.setText(String.valueOf(value));
        addDrawableChild(f);
        return f;
    }

    private ButtonWidget toggle(int x, int y, Runnable flip) {
        ButtonWidget b = ButtonWidget.builder(Text.literal(""), btn -> {
            flip.run();
            refreshToggles();
        }).dimensions(x, y, w, 20).build();
        addDrawableChild(b);
        return b;
    }

    private static String onOff(boolean v) {
        return v ? "ВКЛ" : "ВЫКЛ";
    }

    private void refreshToggles() {
        bPrice.setMessage(Text.literal("В команду: " + (pricePerLot ? "цена лота" : "цена за 1 шт.")));
        bRetry.setMessage(Text.literal("Повтор непроданных: " + onOff(retryUnsold)));
        bChat.setMessage(Text.literal("Сообщения в чат: " + onOff(chatMessages)));
        bStart.setMessage(Text.literal("Первый запуск сразу: " + onOff(startImmediately)));
    }

    private static int parse(TextFieldWidget f, int def) {
        try {
            return Integer.parseInt(f.getText());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private void save() {
        Config.cycleSeconds = parse(fCycle, Config.cycleSeconds);
        Config.screenDelayMs = parse(fScreen, Config.screenDelayMs);
        Config.slotDelayMs = parse(fSlot, Config.slotDelayMs);
        Config.cmdDelayMs = parse(fCmd, Config.cmdDelayMs);
        Config.clicksPerTick = parse(fClicks, Config.clicksPerTick);
        Config.maxLots = parse(fLots, Config.maxLots);
        Config.command = fCommand.getText().trim();
        Config.pricePerLot = pricePerLot;
        Config.retryUnsold = retryUnsold;
        Config.chatMessages = chatMessages;
        Config.startImmediately = startImmediately;
        Config.save();
        close();
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "Настройки MotionBlur", width / 2, 12, 0xFFFFFF);

        ctx.drawTextWithShadow(textRenderer, "Пауза между выставлениями (сек)", colL, Y0 - 10, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Задержка инвентаря (мс)", colL, Y0 + STEP - 10, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Задержка смены слота (мс)", colL, Y0 + 2 * STEP - 10, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Задержка между командами (мс)", colL, Y0 + 3 * STEP - 10, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Кликов по слотам за тик (1-20)", colL, Y0 + 4 * STEP - 10, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Макс. лотов (1-9)", colL, Y0 + 5 * STEP - 10, 0xFFFFFF);

        ctx.drawTextWithShadow(textRenderer, "Команда ({price} = цена, без /)", colR, Y0 - 10, 0xFFFFFF);
    }
}
