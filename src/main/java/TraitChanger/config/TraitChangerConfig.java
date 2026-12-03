package thealmightylootius.traitchanger.config;

import java.io.File;
import java.math.BigDecimal;
import necesse.engine.GlobalData;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;

/**
 * Loaded once per process in TraitChangerMod.init(). On a dedicated server this
 * is the server's own copy — since PacketReassignTrait.computeCost runs
 * server-side for the actual charge, the server's config.txt is what's
 * authoritative. A connecting client's local config only affects the price tags
 * TraitChangerForm shows in its own preview; it isn't synced over the network.
 */
public class TraitChangerConfig {
    public static final double MIN_COST_MULTIPLIER = 0.0001;
    public static final double MAX_COST_MULTIPLIER = 1000.0;
    public static final double DEFAULT_COST_MULTIPLIER = 0.5;

    /**
     * Multiplies the base trait-reassignment cost. Default 0.5 matches the
     * behavior before this was configurable (the old formula divided by 2).
     */
    public static double costMultiplier = DEFAULT_COST_MULTIPLIER;

    private static File getConfigFile() {
        String userDataPath = GlobalData.appDataPath();
        File configDir = new File(userDataPath + "mods/TraitChanger");
        return new File(configDir, "config.txt");
    }

    public static void load() {
        try {
            File configFile = getConfigFile();
            if (configFile.exists()) {
                LoadData loadData = new LoadData(configFile);
                costMultiplier = clamp(loadData.getFloat("costMultiplier", (float) DEFAULT_COST_MULTIPLIER));
            } else {
                save();
            }
        } catch (Exception e) {
            System.err.println("[TraitChanger] Failed to load config, using defaults: " + e.getMessage());
        }
    }

    public static void save() {
        try {
            File configFile = getConfigFile();
            File configDir = configFile.getParentFile();
            if (!configDir.exists()) {
                configDir.mkdirs();
            }
            SaveData saveData = new SaveData("TraitChangerConfig");
            saveData.addFloat("costMultiplier", (float) costMultiplier,
                "Multiplies the trait reassignment cost. Default 0.5. Allowed range: "
                    + plain(MIN_COST_MULTIPLIER) + " to " + plain(MAX_COST_MULTIPLIER) + ".");
            saveData.saveScript(configFile);
        } catch (Exception e) {
            System.err.println("[TraitChanger] Failed to save config: " + e.getMessage());
        }
    }

    private static double clamp(double value) {
        return Math.max(MIN_COST_MULTIPLIER, Math.min(MAX_COST_MULTIPLIER, value));
    }

    private static String plain(double value) {
        return BigDecimal.valueOf(value).toPlainString();
    }
}