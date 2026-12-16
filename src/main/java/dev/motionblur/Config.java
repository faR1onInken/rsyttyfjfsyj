/* Copyright (c) 2026 MotionBlur. All rights reserved. */
package dev.motionblur;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
    public static int cycleSeconds = 120;     // пауза между выставлениями
    public static int screenDelayMs = 300;    // после открытия/закрытия инвентаря
    public static int slotDelayMs = 150;      // после переключения слота
    public static int cmdDelayMs = 300;       // после отправки команды
    public static int clicksPerTick = 2;      // кликов по слотам за тик
    public static int maxLots = 9;            // максимум лотов (слотов хотбара)
    public static String command = "ah sell {price}";
    public static boolean pricePerLot = true;       // true: в команду идёт цена лота, false: цена за 1 шт.
    public static boolean retryUnsold = true;       // повторно выставлять непроданные
    public static boolean chatMessages = true;      // сообщения мода в чат
    public static boolean startImmediately = true;  // первый запуск сразу

    private Config() {}

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("motionblur.json");
    }

    public static int cycleTicks() { return Math.max(1, cycleSeconds * 20); }
    public static int screenDelay() { return ticks(screenDelayMs); }
    public static int slotDelay() { return ticks(slotDelayMs); }
    public static int cmdDelay() { return ticks(cmdDelayMs); }
    public static int clicksPerTick() { return Math.max(1, clicksPerTick); }

    private static int ticks(int ms) {
        return (ms + 49) / 50;
    }

    public static void clamp() {
        cycleSeconds = Math.max(1, Math.min(86400, cycleSeconds));
        screenDelayMs = Math.max(0, Math.min(5000, screenDelayMs));
        slotDelayMs = Math.max(0, Math.min(5000, slotDelayMs));
        cmdDelayMs = Math.max(0, Math.min(5000, cmdDelayMs));
        clicksPerTick = Math.max(1, Math.min(20, clicksPerTick));
        maxLots = Math.max(1, Math.min(9, maxLots));
        if (command == null || command.isBlank()) command = "ah sell {price}";
    }

    public static void load() {
        try {
            Path p = path();
            if (!Files.exists(p)) {
                save();
                return;
            }
            JsonObject o = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            if (o.has("cycleSeconds")) cycleSeconds = o.get("cycleSeconds").getAsInt();
            if (o.has("screenDelayMs")) screenDelayMs = o.get("screenDelayMs").getAsInt();
            if (o.has("slotDelayMs")) slotDelayMs = o.get("slotDelayMs").getAsInt();
            if (o.has("cmdDelayMs")) cmdDelayMs = o.get("cmdDelayMs").getAsInt();
            if (o.has("clicksPerTick")) clicksPerTick = o.get("clicksPerTick").getAsInt();
            if (o.has("maxLots")) maxLots = o.get("maxLots").getAsInt();
            if (o.has("command")) command = o.get("command").getAsString();
            if (o.has("pricePerLot")) pricePerLot = o.get("pricePerLot").getAsBoolean();
            if (o.has("retryUnsold")) retryUnsold = o.get("retryUnsold").getAsBoolean();
            if (o.has("chatMessages")) chatMessages = o.get("chatMessages").getAsBoolean();
            if (o.has("startImmediately")) startImmediately = o.get("startImmediately").getAsBoolean();
        } catch (Exception ignored) {
        }
        clamp();
    }

    public static void save() {
        clamp();
        try {
            JsonObject o = new JsonObject();
            o.addProperty("cycleSeconds", cycleSeconds);
            o.addProperty("screenDelayMs", screenDelayMs);
            o.addProperty("slotDelayMs", slotDelayMs);
            o.addProperty("cmdDelayMs", cmdDelayMs);
            o.addProperty("clicksPerTick", clicksPerTick);
            o.addProperty("maxLots", maxLots);
            o.addProperty("command", command);
            o.addProperty("pricePerLot", pricePerLot);
            o.addProperty("retryUnsold", retryUnsold);
            o.addProperty("chatMessages", chatMessages);
            o.addProperty("startImmediately", startImmediately);
            Files.writeString(path(), new GsonBuilder().setPrettyPrinting().create().toJson(o));
        } catch (Exception ignored) {
        }
    }
}
