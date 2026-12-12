package com.mcaorigins.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mcaorigins.McaOriginsMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class McaOriginsConfig {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private static final String CONFIG_FILE_NAME = "mca_origins.json";
    private static McaOriginsConfig instance = new McaOriginsConfig();

    /**
     * Probability (0.0 - 100.0%) that a child inherits a parent's non-human Origin race.
     * Default: 50.0%
     */
    public double originInheritanceChance = 50.0;

    /**
     * Probability (0.0 - 100.0%) that each individual power/trait (advantage or disadvantage)
     * of the inherited Origin is passed on to the child.
     * Default: 50.0%
     */
    public double powerInheritanceChance = 50.0;

    /**
     * If true, children born to two MCA villagers (e.g. player's grandchildren) can also
     * inherit Origins and powers from their Origin-bearing villager parents.
     */
    public boolean allowSecondGenInheritance = true;

    /**
     * Behavior when BOTH parents have non-human Origins.
     */
    public TwoParentsMode twoOriginParentsMode = TwoParentsMode.SINGLE_PARENT;

    /**
     * If true, Enderian children can also independently roll a ~3-block tall stature trait
     * (mca_origins:enderian_tall_stature) at powerInheritanceChance when the Enderian origin
     * does not already provide a scale attribute power from another addon.
     */
    public boolean enableEnderianTallStature = true;

    /**
     * If true, MCA children with inherited active Origin powers (e.g., Enderian Teleport,
     * Elytrian Launch, Phantomize, Avian Lay Eggs) autonomously use them through NPC AI.
     */
    public boolean enableNpcActivePowers = true;

    /**
     * Cooldown multiplier for autonomous NPC active powers (higher = less frequent).
     */
    public double npcActivePowerCooldownMultiplier = 1.5;

    /**
     * If true, children also use Origin abilities casually while idling/wandering
     * (e.g. Enderman-style ambient teleporting, nighttime phantomizing, playful Elytrian hops).
     */
    public boolean enableIdleOriginBehaviors = true;

    /**
     * Average interval in seconds between casual Enderman-style ambient teleports (3 - 60s).
     */
    public int ambientTeleportIntervalSeconds = 10;

    /**
     * If true, renders distinctive Origin visual particle effects around children's bodies
     * (e.g. pink/purple Enderman portal shimmer, Blazeborn flames, Merling bubbles).
     */
    public boolean enableOriginVisualEffects = true;

    /**
     * Optional safety toggle: if true, environmental Origin disadvantages (water damage,
     * daylight burning, gill suffocation) will not reduce a child's health below 2 hearts.
     * Default: false (authentic Origins disadvantages).
     */
    public boolean protectChildrenFromLethalOriginHazards = false;

    /**
     * If true, MCA's Destiny screen skips spawn location selection/teleportation (keeping only
     * character customization) and waits until the player finishes choosing their Origin so
     * Origins always controls the player's starting dimension & spawn point (e.g., Blazeborn in Nether).
     */
    public boolean disableMcaDestinyTeleportation = true;

    /**
     * If true, parent players receive a chat summary when a child is placed/born showing
     * which Origin and powers were inherited.
     */
    public boolean announceInheritanceInChat = true;

    /**
     * If true, Baby items show their inherited Origin (and powers when holding Shift) in tooltips.
     */
    public boolean showOriginOnBabyTooltip = true;

    /**
     * If true, MCA's villager interaction screen displays the villager's Origin and a hover tooltip
     * detailing inherited powers.
     */
    public boolean showOriginInInteractScreen = true;

    /**
     * If true, Origin tooltips also show powers belonging to that Origin that were NOT inherited.
     */
    public boolean showMissingPowersInTooltip = true;

    public enum TwoParentsMode {
        SINGLE_PARENT,
        HYBRID
    }

    public static McaOriginsConfig get() {
        return instance;
    }

    public static void setInstanceForTest(McaOriginsConfig config) {
        instance = config;
        instance.sanitize();
    }

    public static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE_NAME);
    }

    public static void load() {
        Path path = getConfigPath();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                McaOriginsConfig loaded = GSON.fromJson(reader, McaOriginsConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    instance = loaded;
                    save(); // Persist any newly added default fields
                    return;
                }
            } catch (IOException | JsonParseException e) {
                McaOriginsMod.LOGGER.error("Failed to load {}, recreating defaults", path, e);
            }
        }
        instance = new McaOriginsConfig();
        instance.sanitize();
        save();
    }

    public static void save() {
        instance.sanitize();
        Path path = getConfigPath();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            McaOriginsMod.LOGGER.error("Failed to save {}", path, e);
        }
    }

    public void sanitize() {
        originInheritanceChance = clamp(originInheritanceChance, 0.0, 100.0);
        powerInheritanceChance = clamp(powerInheritanceChance, 0.0, 100.0);
        npcActivePowerCooldownMultiplier = clamp(npcActivePowerCooldownMultiplier, 0.25, 10.0);
        ambientTeleportIntervalSeconds = Math.max(3, Math.min(60, ambientTeleportIntervalSeconds));
        if (twoOriginParentsMode == null) {
            twoOriginParentsMode = TwoParentsMode.SINGLE_PARENT;
        }
    }

    private static double clamp(double value, double min, double max) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }
}
