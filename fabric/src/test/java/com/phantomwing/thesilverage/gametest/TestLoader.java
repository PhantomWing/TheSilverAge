package com.phantomwing.thesilverage.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

import com.phantomwing.thesilverage.fabric.config.TheSilverAgeFabricConfig;

/**
 * The calls a test makes that each modloader answers its own way, each behind a signature both share. NeoForge's
 * and Fabric's test source sets each have this class, so a test body compiles on both unchanged.
 */
public final class TestLoader {
    private TestLoader() {
    }

    /**
     * Sets a boolean option by its id, in memory only, and gives back what it was. Each option is the
     * {@link TheSilverAgeFabricConfig} field named as its id.
     */
    public static boolean setBooleanSetting(String id, boolean value) {
        try {
            var field = TheSilverAgeFabricConfig.class.getField(id);
            TheSilverAgeFabricConfig config = TheSilverAgeFabricConfig.get();
            boolean was = field.getBoolean(config);
            field.setBoolean(config, value);
            return was;
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("No option " + id, e);
        }
    }

    /** Sets a whole-number option by its id, as {@link #setBooleanSetting} does a boolean one. */
    public static int setIntSetting(String id, int value) {
        try {
            var field = TheSilverAgeFabricConfig.class.getField(id);
            TheSilverAgeFabricConfig config = TheSilverAgeFabricConfig.get();
            int was = field.getInt(config);
            field.setInt(config, value);
            return was;
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("No option " + id, e);
        }
    }

    /** A player in the test's level, who clicks blocks as a real one does. Vanilla's mock player, on Fabric. */
    public static ServerPlayer mockServerPlayer(GameTestHelper helper) {
        return helper.makeMockServerPlayerInLevel();
    }
}
