/* Copyright (c) 2026 MotionBlur. All rights reserved. */
package dev.motionblur;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class MotionBlurSeller {

    private record Step(Runnable action, int delay, boolean click) {}

    // последние значения из меню
    public static String lastAmount = "1";
    public static String lastPrice = "";
    public static String lastLots = "1";

    public static boolean running;

    private static Item item;
    private static int amount;
    private static int lots;
    private static long pricePerUnit;

    private static final ArrayDeque<Step> queue = new ArrayDeque<>();
    /** Индексы слотов хотбара (0-8), в которые мы уже положили лоты. */
    private static final LinkedHashSet<Integer> staged = new LinkedHashSet<>();
    private static long tickNow;
    private static long nextCycleAt;
    private static int waitTicks;
    private static boolean stopAfter;

    private MotionBlurSeller() {}

    public static void start(Item it, int amountPerLot, long price, int lotCount) {
        item = it;
        amount = amountPerLot;
        pricePerUnit = price;
        lots = lotCount;
        queue.clear();
        staged.clear();
        waitTicks = 0;
        stopAfter = false;
        nextCycleAt = tickNow + (Config.startImmediately ? 0 : Config.cycleTicks());
        running = true;
        msg("Запущено: " + new ItemStack(it).getName().getString() + " x" + amountPerLot
                + ", лотов: " + lotCount + ", цена лота: " + (price * amountPerLot));
    }

    public static void stop(String reason) {
        boolean was = running;
        running = false;
        queue.clear();
        staged.clear();
        if (was) msg(reason);
    }

    private static void msg(String s) {
        if (!Config.chatMessages) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("[MotionBlur] " + s), false);
    }

    private static ClientPlayerEntity player(MinecraftClient mc) {
        if (mc.player == null || mc.interactionManager == null) {
            throw new IllegalStateException("Нет игрока");
        }
        return mc.player;
    }

    public static void tick(MinecraftClient mc) {
        tickNow++;
        if (!running) return;
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            stop("Остановлено: вы вышли из мира.");
            return;
        }
        // если открыт чужой экран (чат, меню) — ставим на паузу
        if (mc.currentScreen != null && !(mc.currentScreen instanceof InventoryScreen)) return;

        try {
            if (queue.isEmpty()) {
                if (tickNow >= nextCycleAt) beginCycle(mc);
                return;
            }
            if (waitTicks > 0) {
                waitTicks--;
                return;
            }
            int budget = Config.clicksPerTick();
            while (budget-- > 0 && !queue.isEmpty() && waitTicks == 0) {
                Step s = queue.poll();
                s.action().run();
                waitTicks = s.delay();
                if (!s.click()) break;
            }
        } catch (Exception e) {
            stop("Ошибка: " + e);
        }
    }

    private static int handlerSlot(int invIndex) {
        return invIndex < 9 ? 36 + invIndex : invIndex;
    }

    private static void click(MinecraftClient mc, int slot, int button) {
        queue.add(new Step(() -> {
            ClientPlayerEntity p = player(mc);
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, button,
                    SlotActionType.PICKUP, p);
        }, 0, true));
    }

    private static void beginCycle(MinecraftClient mc) {
        ClientPlayerEntity p = player(mc);
        PlayerInventory inv = p.getInventory();
        nextCycleAt = tickNow + Config.cycleTicks();

        if (!Config.retryUnsold) staged.clear();
        // лоты, которые уже купили (или которые мы изменили) — убираем из списка
        staged.removeIf(i -> {
            ItemStack s = inv.getStack(i);
            return !(s.isOf(item) && s.getCount() == amount);
        });

        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (inv.getStack(i).isEmpty()) free.add(i);
        }

        int[] counts = new int[36];
        int supply = 0;
        for (int s = 9; s < 36; s++) {
            ItemStack st = inv.getStack(s);
            if (st.isOf(item)) {
                counts[s] = st.getCount();
                supply += counts[s];
            }
        }

        int want = Math.max(0, lots - staged.size());
        int possible = supply / amount;
        int place = Math.min(Math.min(want, free.size()), possible);

        stopAfter = want > 0 && possible == 0;

        if (staged.isEmpty() && place == 0) {
            if (possible == 0) stop("Предметы закончились (меньше " + amount + " шт.). Остановлено.");
            else stop("Нет свободных слотов в хотбаре. Остановлено.");
            return;
        }

        // раскладка в хотбар
        if (place > 0) {
            queue.add(new Step(() -> mc.setScreen(new InventoryScreen(player(mc))), Config.screenDelay(), false));
            for (int k = 0; k < place; k++) {
                int target = free.get(k);
                int tSlot = handlerSlot(target);
                int need = amount;
                for (int s = 9; s < 36 && need > 0; s++) {
                    int n = counts[s];
                    if (n == 0) continue;
                    if (n <= need) {
                        click(mc, s, 0);       // взять весь стак
                        click(mc, tSlot, 0);   // положить в слот хотбара
                        counts[s] = 0;
                        need -= n;
                    } else {
                        click(mc, s, 0);       // взять весь стак
                        for (int j = 0; j < need; j++) click(mc, tSlot, 1); // по одному
                        click(mc, s, 0);       // вернуть остаток
                        counts[s] = n - need;
                        need = 0;
                    }
                }
                staged.add(target);
            }
            queue.add(new Step(() -> player(mc).closeHandledScreen(), Config.screenDelay(), false));
        }

        // продажа с каждого слота
        long total = pricePerUnit * amount;
        String cmdTmp = Config.command.replace("{price}", String.valueOf(Config.pricePerLot ? total : pricePerUnit));
        final String cmd = cmdTmp.startsWith("/") ? cmdTmp.substring(1) : cmdTmp;
        List<Integer> toSell = new ArrayList<>(staged);
        for (int slot : toSell) {
            queue.add(new Step(() -> player(mc).getInventory().setSelectedSlot(slot), Config.slotDelay(), false));
            queue.add(new Step(() -> player(mc).networkHandler.sendChatCommand(cmd),
                    Config.cmdDelay(), false));
        }

        final int count = toSell.size();
        queue.add(new Step(() -> {
            msg("Отправлено команд: " + count);
            if (stopAfter) stop("Предметы закончились. Остановлено.");
        }, 0, false));
    }
}
