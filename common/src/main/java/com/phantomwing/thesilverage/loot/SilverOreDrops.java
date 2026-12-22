package com.phantomwing.thesilverage.loot;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.phantomwing.thesilverage.TheSilverAge;
import com.phantomwing.thesilverage.platform.CommonConfig;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;

/**
 * {@code thesilverage:silver_ore_drops}: gives a silver ore's Raw Silver a count between the
 * {@code silver_ore_min_drops} and {@code silver_ore_max_drops} options, read as the ore is mined, so a change to them
 * takes without a reload. It stands where the ores' loot tables set a count of their own, so Fortune and
 * explosions still apply after it. Both are 1 by default, as an iron or gold ore drops.
 */
public final class SilverOreDrops implements LootItemFunction {
    public static final int DEFAULT_MIN = 1;
    public static final int DEFAULT_MAX = 1;
    public static final int MOST = 64;

    public static final SilverOreDrops INSTANCE = new SilverOreDrops();

    private static final DeferredRegister<LootItemFunctionType> FUNCTIONS =
            DeferredRegister.create(TheSilverAge.MOD_ID, Registries.LOOT_FUNCTION_TYPE);

    public static final RegistrySupplier<LootItemFunctionType> TYPE =
            FUNCTIONS.register("silver_ore_drops", () -> new LootItemFunctionType(new Serializer<SilverOreDrops>() {
                @Override
                public void serialize(JsonObject json, SilverOreDrops value, JsonSerializationContext context) {
                }

                @Override
                public SilverOreDrops deserialize(JsonObject json, JsonDeserializationContext context) {
                    return INSTANCE;
                }
            }));

    private SilverOreDrops() {
    }

    @Override
    public LootItemFunctionType getType() {
        return TYPE.get();
    }

    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {
        int min = CommonConfig.silverOreMinDrops();
        int max = CommonConfig.silverOreMaxDrops();
        // Set the other way round, the two still name a range.
        int fewest = Math.min(min, max);
        int most = Math.max(min, max);
        stack.setCount(fewest + context.getRandom().nextInt(most - fewest + 1));
        return stack;
    }

    public static void register() {
        FUNCTIONS.register();
    }
}
