package dev.lumenmc.totemrefill;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** config/lumentotemrefill.json. Read when the server starts. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("lumentotemrefill.json");
    public static final Config INSTANCE = load();

    /** Master switch. */
    public boolean enabled = true;
    /** Show "Totem refilled (N left)" above the hotbar. */
    public boolean notify = true;
    /** Use loose totems before totems in shulker boxes (false = shulker boxes first). */
    public boolean looseFirst = true;

    private static Config load() {
        boolean[] broken = {false};
        Config c = ConfigReader.read(PATH, broken);
        if (!broken[0]) c.save();
        return c;
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this));
        } catch (Exception e) {
            System.err.println("[LumenTotemRefill] could not save config: " + e);
        }
    }
}
