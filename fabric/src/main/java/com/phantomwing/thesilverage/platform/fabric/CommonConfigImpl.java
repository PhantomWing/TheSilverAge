package com.phantomwing.thesilverage.platform.fabric;

import com.phantomwing.thesilverage.fabric.config.TheSilverAgeFabricConfig;

/**
 * Fabric implementation of {@link com.phantomwing.thesilverage.platform.CommonConfig}
 * (resolved by Architectury's {@code @ExpectPlatform} transformer).
 *
 * <p>Delegates to the Cloth/AutoConfig-backed {@link TheSilverAgeFabricConfig}
 * (Phase 5) — the parity twin of NeoForge's {@code ModConfigSpec}. The three
 * gates resolve from the same option ids and {@code true} defaults on both
 * loaders, so loot and recipe-override behaviour stays identical.</p>
 */
public final class CommonConfigImpl {
    private CommonConfigImpl() {
    }

    public static boolean generateStructureLoot() {
        return TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.GENERATE_STRUCTURE_LOOT_ID);
    }

    public static boolean silverfishDropSilver() {
        return TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.SILVERFISH_DROP_SILVER_ID);
    }

    public static boolean overrideVanillaRecipes() {
        return TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.OVERRIDE_VANILLA_RECIPES_ID);
    }

    public static boolean booleanSetting(String settingId) {
        return TheSilverAgeFabricConfig.getBooleanConfigurationValue(settingId);
    }

    public static int silverOreMinDrops() {
        return TheSilverAgeFabricConfig.get().oreMinDrops();
    }

    public static int silverOreMaxDrops() {
        return TheSilverAgeFabricConfig.get().oreMaxDrops();
    }

    public static boolean silverAffectsUndead() {
        return TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.SILVER_AFFECTS_UNDEAD_ID);
    }

    public static boolean silverSmite() {
        return silverAffectsUndead() && TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.ENABLE_SILVER_SMITE_ID);
    }

    public static float silverSmiteDamage() {
        return (float) TheSilverAgeFabricConfig.get().smiteDamage();
    }

    public static float silverArrowSmiteDamage() {
        return (float) TheSilverAgeFabricConfig.get().arrowSmiteDamage();
    }

    public static boolean silverThorns() {
        return silverAffectsUndead() && TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.ENABLE_SILVER_THORNS_ID);
    }

    public static float silverThornsChance() {
        return (float) TheSilverAgeFabricConfig.get().thornsChance();
    }

    public static boolean silverOxidation() {
        return TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.ENABLE_SILVER_OXIDATION_ID);
    }

    public static boolean silverGear() {
        return TheSilverAgeFabricConfig.getBooleanConfigurationValue(TheSilverAgeFabricConfig.ENABLE_SILVER_GEAR_ID);
    }

    public static boolean mobSilverEquipment() {
        return silverGear() && TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.ENABLE_MOB_SILVER_EQUIPMENT_ID);
    }

    public static boolean silverFloorDamage() {
        return silverAffectsUndead() && TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.ENABLE_SILVER_FLOOR_DAMAGE_ID);
    }

    public static boolean undeadAvoidSilverLight() {
        return silverAffectsUndead() && TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.UNDEAD_AVOID_SILVER_LIGHT_ID);
    }

    public static boolean silverArrows() {
        return TheSilverAgeFabricConfig.getBooleanConfigurationValue(
                TheSilverAgeFabricConfig.ENABLE_SILVER_ARROWS_ID);
    }

    public static boolean creativeTab() {
        return TheSilverAgeFabricConfig.getBooleanConfigurationValue(TheSilverAgeFabricConfig.ENABLE_CREATIVE_TAB_ID);
    }

    public static boolean vanillaCreativeTabs() {
        return TheSilverAgeFabricConfig.getBooleanConfigurationValue(TheSilverAgeFabricConfig.ENABLE_VANILLA_CREATIVE_TABS_ID);
    }
}
