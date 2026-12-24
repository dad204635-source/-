package me.autoreplant;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public static boolean replant = true;
    public static int delay = 2;               // задержка посадки в тиках (20 тиков = 1 сек)
    public static boolean returnSlot = true;
    public static boolean protect = false;     // не ломать незрелые посевы

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("autoreplant.properties");
    }

    public static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
            replant = Boolean.parseBoolean(p.getProperty("replant", "true"));
            delay = Math.max(1, Math.min(20, Integer.parseInt(p.getProperty("delay", "2"))));
            returnSlot = Boolean.parseBoolean(p.getProperty("returnSlot", "true"));
            protect = Boolean.parseBoolean(p.getProperty("protect", "false"));
        } catch (IOException | RuntimeException ignored) {
            // настроек ещё нет
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("replant", String.valueOf(replant));
        p.setProperty("delay", String.valueOf(delay));
        p.setProperty("returnSlot", String.valueOf(returnSlot));
        p.setProperty("protect", String.valueOf(protect));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Auto Replant");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
