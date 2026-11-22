package com.phantomwing.thesilverage.neoforge.datagen;

import com.phantomwing.thesilverage.neoforge.Configuration;
import com.phantomwing.thesilverage.compat.ModIds;
import com.phantomwing.thesilverage.TheSilverAge;
import com.phantomwing.thesilverage.neoforge.condition.ConfigBooleanCondition;
import com.phantomwing.thesilverage.item.ModItems;
import com.phantomwing.thesilverage.tags.CommonTags;
import com.phantomwing.thesilverage.tags.ModTags;
import com.phantomwing.thesilverage.utils.ItemUtils;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.MultiRegistryBootstrap;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import com.phantomwing.thesilverage.recipe.RecipeOverride;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.conditions.AndCondition;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import org.jetbrains.annotations.NotNull;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public class ModRecipeProvider extends RecipeProvider {
    private static final float XP_TINY = 0.1f;
    private static final float XP_MEDIUM = 1f;

    // Recipes that use silver take the c: tags, so another mod's silver works in them too. The
    // storage block and nugget conversions and the smelting keep this mod's own items: other
    // silver mods have the same recipes for theirs, and two recipes matching one grid clash.
    private static final TagKey<Item> SILVER_INGOTS = CommonTags.Items.INGOTS_SILVER;

    // 26.3: RecipeProvider owns `output`; the recipe context is kept for registry lookups.
    private final BootstrapContext<Recipe<?>> recipeContext;
    private static final TagKey<Item> SILVER_NUGGETS = CommonTags.Items.NUGGETS_SILVER;

    protected ModRecipeProvider(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        super(recipes, advancements);
        this.recipeContext = recipes;
    }

    @Override
    protected void buildRecipes() {
        buildCraftingRecipes(this.output);
        buildRecipeOverrides(this.output);
    }

    /** 26.3 wires recipes through a multi-registry bootstrap: recipes plus their unlock advancements. */
    public static MultiRegistryBootstrap create() {
        return new MultiRegistryBootstrap() {
            @Override
            public Set<ResourceKey<? extends Registry<?>>> requestedRegistries() {
                return Set.of(Registries.RECIPE, Registries.ADVANCEMENT);
            }

            @Override
            public void run(BootstrapGetter getter) {
                new ModRecipeProvider(getter.get(Registries.RECIPE), getter.get(Registries.ADVANCEMENT)).buildRecipes();
            }
        };
    }

    private void buildCraftingRecipes(@NotNull RecipeOutput output) {
        oreSmeltingRecipes(output, ModItems.RAW_SILVER.get(), ModItems.SILVER_INGOT.get(), XP_MEDIUM);
        oreSmeltingRecipes(output, ModItems.SILVER_ORE.get(), ModItems.SILVER_INGOT.get(), XP_MEDIUM);
        oreSmeltingRecipes(output, ModItems.DEEPSLATE_SILVER_ORE.get(), ModItems.SILVER_INGOT.get(), XP_MEDIUM);

        // NOTE: Create is not yet available past MC 1.21.1, so the crushed_raw_silver
        // -> silver_ingot smelting bridge is dropped on this branch.


        // Every recipe producing a weathered or waxed variant is gated on
        // enable_silver_oxidation: with oxidation off those variants are
        // unobtainable, so their recipes would only clutter the recipe book / JEI.
        var oxidationGated = output.withConditions(new ConfigBooleanCondition(Configuration.ENABLE_SILVER_OXIDATION_ID));

        // Storage item recipes
        storageItemRecipes(output, RecipeCategory.MISC, ModItems.SILVER_NUGGET.get(), ModItems.SILVER_INGOT.get());
        storageItemRecipes(output, RecipeCategory.MISC, ModItems.RAW_SILVER.get(), ModItems.RAW_SILVER_BLOCK.get());

        // Caverns & Chasms crafts its own silver tools and armor from the same grids and tag, so a pack can turn ours off.
        var gearGated = output.withConditions(new ConfigBooleanCondition(Configuration.ENABLE_SILVER_GEAR_ID));

        // Tools
        sword(gearGated, ModItems.SILVER_SWORD.get(), SILVER_INGOTS);
        pickaxe(gearGated, ModItems.SILVER_PICKAXE.get(), SILVER_INGOTS);
        axe(gearGated, ModItems.SILVER_AXE.get(), SILVER_INGOTS);
        hoe(gearGated, ModItems.SILVER_HOE.get(), SILVER_INGOTS);
        shovel(gearGated, ModItems.SILVER_SHOVEL.get(), SILVER_INGOTS);
        spear(gearGated, ModItems.SILVER_SPEAR.get(), SILVER_INGOTS);

        // Farmer's Delight compat: Silver Knife (silver ingot over a stick).
        // Gated on FD being present — without FD the item is a hidden fallback,
        // so it has no recipe. It is gear too, whose grid another mod's silver knife takes.
        var fdGated = output.withConditions(new ModLoadedCondition(ModIds.FARMERS_DELIGHT),
                new ConfigBooleanCondition(Configuration.ENABLE_SILVER_GEAR_ID));
        shaped(RecipeCategory.TOOLS, ModItems.SILVER_KNIFE.get(), 1)
                .pattern("X")
                .pattern("I")
                .define('X', SILVER_INGOTS)
                .define('I', Items.STICK)
                .unlockedBy(getHasName(SILVER_INGOTS), has(SILVER_INGOTS))
                .save(fdGated);

        // Armor
        helmet(gearGated, ModItems.SILVER_HELMET.get(), SILVER_INGOTS);
        chestplate(gearGated, ModItems.SILVER_CHESTPLATE.get(), SILVER_INGOTS);
        leggings(gearGated, ModItems.SILVER_LEGGINGS.get(), SILVER_INGOTS);
        boots(gearGated, ModItems.SILVER_BOOTS.get(), SILVER_INGOTS);

        // Smelting tools/armor into nuggets
        oreSmeltingRecipes(output, ModItems.SILVER_SWORD.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_PICKAXE.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_AXE.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_HOE.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_SHOVEL.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_SPEAR.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_HELMET.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_CHESTPLATE.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_LEGGINGS.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_BOOTS.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_HORSE_ARMOR.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);
        oreSmeltingRecipes(output, ModItems.SILVER_NAUTILUS_ARMOR.get(), ModItems.SILVER_NUGGET.get(), XP_TINY);

        // Silver Arrows: eight arrows around an ingot, as tipped arrows are made around a potion.
        shaped(RecipeCategory.COMBAT, ModItems.SILVER_ARROW.get(), 8)
                .pattern("AAA")
                .pattern("AIA")
                .pattern("AAA")
                .define('A', Items.ARROW)
                .define('I', SILVER_INGOTS)
                .unlockedBy(getHasName(SILVER_INGOTS), has(SILVER_INGOTS))
                .save(output.withConditions(new ConfigBooleanCondition(Configuration.ENABLE_SILVER_ARROWS_ID)));

        // Silver Bulb
        bulb(output, ModItems.SILVER_BLOCK.get(), ModItems.SILVER_BULB.get());
        bulb(oxidationGated, ModItems.EXPOSED_SILVER.get(), ModItems.EXPOSED_SILVER_BULB.get());
        bulb(oxidationGated, ModItems.WEATHERED_SILVER.get(), ModItems.WEATHERED_SILVER_BULB.get());
        bulb(oxidationGated, ModItems.OXIDIZED_SILVER.get(), ModItems.OXIDIZED_SILVER_BULB.get());
        bulb(oxidationGated, ModItems.WAXED_SILVER_BLOCK.get(), ModItems.WAXED_SILVER_BULB.get());
        bulb(oxidationGated, ModItems.WAXED_EXPOSED_SILVER.get(), ModItems.WAXED_EXPOSED_SILVER_BULB.get());
        bulb(oxidationGated, ModItems.WAXED_WEATHERED_SILVER.get(), ModItems.WAXED_WEATHERED_SILVER_BULB.get());
        bulb(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER.get(), ModItems.WAXED_OXIDIZED_SILVER_BULB.get());
        waxable(oxidationGated, ModItems.SILVER_BULB.get(), ModItems.WAXED_SILVER_BULB.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_BULB.get(), ModItems.WAXED_EXPOSED_SILVER_BULB.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_BULB.get(), ModItems.WAXED_WEATHERED_SILVER_BULB.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_BULB.get(), ModItems.WAXED_OXIDIZED_SILVER_BULB.get());

        // Moon Dial
        shaped(RecipeCategory.TOOLS, ModItems.MOON_DIAL.get(), 1)
                .pattern(" S ")
                .pattern("SRS")
                .pattern(" S ")
                .define('R', Items.REDSTONE)
                .define('S', SILVER_INGOTS)
                .unlockedBy(getHasName(Items.REDSTONE), has(Items.REDSTONE))
                .save(output);

        // Moon Phase Detector
        shaped(RecipeCategory.REDSTONE, ModItems.MOON_PHASE_DETECTOR.get(), 1)
                .pattern("GGG")
                .pattern("AAA")
                .pattern("SSS")
                .define('G', Items.GLASS)
                .define('A', Items.AMETHYST_SHARD)
                .define('S', SILVER_INGOTS)
                .unlockedBy(getHasName(Items.AMETHYST_SHARD), has(Items.AMETHYST_SHARD))
                .save(output);
        
        // Block of Silver
        storageItemRecipes(output, RecipeCategory.MISC, ModItems.SILVER_INGOT.get(), ModItems.SILVER_BLOCK.get());
        waxable(oxidationGated, ModItems.SILVER_BLOCK.get(), ModItems.WAXED_SILVER_BLOCK.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER.get(), ModItems.WAXED_EXPOSED_SILVER.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER.get(), ModItems.WAXED_WEATHERED_SILVER.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER.get(), ModItems.WAXED_OXIDIZED_SILVER.get());

        // Cut Silver
        twoBytwo(output, RecipeCategory.BUILDING_BLOCKS, ModItems.CUT_SILVER.get(), ModItems.SILVER_BLOCK.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.EXPOSED_CUT_SILVER.get(), ModItems.EXPOSED_SILVER.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WEATHERED_CUT_SILVER.get(), ModItems.WEATHERED_SILVER.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.OXIDIZED_CUT_SILVER.get(), ModItems.OXIDIZED_SILVER.get(), 4);

        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_CUT_SILVER.get(), ModItems.WAXED_SILVER_BLOCK.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_EXPOSED_CUT_SILVER.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_WEATHERED_CUT_SILVER.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_OXIDIZED_CUT_SILVER.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 4);

        stoneCutting(output, ModItems.CUT_SILVER.get(), ModItems.SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.EXPOSED_CUT_SILVER.get(), ModItems.EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WEATHERED_CUT_SILVER.get(), ModItems.WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_CUT_SILVER.get(), ModItems.OXIDIZED_SILVER.get(), 4);

        stoneCutting(oxidationGated, ModItems.WAXED_CUT_SILVER.get(), ModItems.WAXED_SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_CUT_SILVER.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_CUT_SILVER.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_CUT_SILVER.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 4);

        waxable(oxidationGated, ModItems.CUT_SILVER.get(), ModItems.WAXED_CUT_SILVER.get());
        waxable(oxidationGated, ModItems.EXPOSED_CUT_SILVER.get(), ModItems.WAXED_EXPOSED_CUT_SILVER.get());
        waxable(oxidationGated, ModItems.WEATHERED_CUT_SILVER.get(), ModItems.WAXED_WEATHERED_CUT_SILVER.get());
        waxable(oxidationGated, ModItems.OXIDIZED_CUT_SILVER.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER.get());

        // Silver Bricks, at every stage, waxed or not:
        //   - Crafting table: 2x2 of the matching Cut Silver -> 4, as stone
        //     bricks from stone. Not from ingots: 2x2 Silver Ingots is the
        //     Silver Trapdoor's grid.
        //   - Stonecutter: 1 of the matching Silver Block -> 4. Mirrors the
        //     Cut Silver pattern.
        // Waxed brick variants are additionally obtainable via Honeycomb on
        // the matching unwaxed one (the waxable() chain below); placed
        // silver_bricks also still oxidize naturally over time.
        twoBytwo(output, RecipeCategory.BUILDING_BLOCKS, ModItems.SILVER_BRICKS.get(), ModItems.CUT_SILVER.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.EXPOSED_SILVER_BRICKS.get(), ModItems.EXPOSED_CUT_SILVER.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WEATHERED_SILVER_BRICKS.get(), ModItems.WEATHERED_CUT_SILVER.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.OXIDIZED_SILVER_BRICKS.get(), ModItems.OXIDIZED_CUT_SILVER.get(), 4);

        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_SILVER_BRICKS.get(), ModItems.WAXED_CUT_SILVER.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_EXPOSED_SILVER_BRICKS.get(), ModItems.WAXED_EXPOSED_CUT_SILVER.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_WEATHERED_SILVER_BRICKS.get(), ModItems.WAXED_WEATHERED_CUT_SILVER.get(), 4);
        twoBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_OXIDIZED_SILVER_BRICKS.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER.get(), 4);

        stoneCutting(output, ModItems.SILVER_BRICKS.get(), ModItems.SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICKS.get(), ModItems.EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICKS.get(), ModItems.WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICKS.get(), ModItems.OXIDIZED_SILVER.get(), 4);

        stoneCutting(oxidationGated, ModItems.WAXED_SILVER_BRICKS.get(), ModItems.WAXED_SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICKS.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICKS.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICKS.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 4);

        // The brick set from Cut Silver too, one for one as the 2x2 craft gives, as vanilla cuts stone bricks from stone.
        stoneCutting(output, ModItems.SILVER_BRICKS.get(), ModItems.CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICKS.get(), ModItems.EXPOSED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICKS.get(), ModItems.WEATHERED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICKS.get(), ModItems.OXIDIZED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_SILVER_BRICKS.get(), ModItems.WAXED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICKS.get(), ModItems.WAXED_EXPOSED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICKS.get(), ModItems.WAXED_WEATHERED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICKS.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER.get(), 1);
        stoneCutting(output, ModItems.SILVER_BRICK_SLAB.get(), ModItems.CUT_SILVER.get(), 2);
        stoneCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_SLAB.get(), ModItems.EXPOSED_CUT_SILVER.get(), 2);
        stoneCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_SLAB.get(), ModItems.WEATHERED_CUT_SILVER.get(), 2);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_SLAB.get(), ModItems.OXIDIZED_CUT_SILVER.get(), 2);
        stoneCutting(oxidationGated, ModItems.WAXED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_CUT_SILVER.get(), 2);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_EXPOSED_CUT_SILVER.get(), 2);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_WEATHERED_CUT_SILVER.get(), 2);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER.get(), 2);
        stoneCutting(output, ModItems.SILVER_BRICK_STAIRS.get(), ModItems.CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_STAIRS.get(), ModItems.EXPOSED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_STAIRS.get(), ModItems.WEATHERED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_STAIRS.get(), ModItems.OXIDIZED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_EXPOSED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_WEATHERED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER.get(), 1);
        stoneCutting(output, ModItems.SILVER_BRICK_WALL.get(), ModItems.CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_WALL.get(), ModItems.EXPOSED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_WALL.get(), ModItems.WEATHERED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_WALL.get(), ModItems.OXIDIZED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_SILVER_BRICK_WALL.get(), ModItems.WAXED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICK_WALL.get(), ModItems.WAXED_EXPOSED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICK_WALL.get(), ModItems.WAXED_WEATHERED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICK_WALL.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER.get(), 1);

        waxable(oxidationGated, ModItems.SILVER_BRICKS.get(), ModItems.WAXED_SILVER_BRICKS.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_BRICKS.get(), ModItems.WAXED_EXPOSED_SILVER_BRICKS.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_BRICKS.get(), ModItems.WAXED_WEATHERED_SILVER_BRICKS.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_BRICKS.get(), ModItems.WAXED_OXIDIZED_SILVER_BRICKS.get());

        // Silver Brick Stairs — three paths per variant:
        //   1) Crafting-table stair shape from the matching Silver Bricks (4)
        //   2) Stonecutter from the matching Silver Bricks (1 -> 1)
        //   3) Stonecutter from the matching Silver Block (1 -> 4)
        // Paths 1+2 come from stairsWithCutting; path 3 is the extra
        // stoneCutting block below. Mirrors the Cut Silver Stairs pattern.
        // Silver Brick Wall
        wallWithCutting(output, ModItems.SILVER_BRICK_WALL.get(), ModItems.SILVER_BRICKS.get());
        wallWithCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_WALL.get(), ModItems.EXPOSED_SILVER_BRICKS.get());
        wallWithCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_WALL.get(), ModItems.WEATHERED_SILVER_BRICKS.get());
        wallWithCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_WALL.get(), ModItems.OXIDIZED_SILVER_BRICKS.get());
        wallWithCutting(oxidationGated, ModItems.WAXED_SILVER_BRICK_WALL.get(), ModItems.WAXED_SILVER_BRICKS.get());
        wallWithCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICK_WALL.get(), ModItems.WAXED_EXPOSED_SILVER_BRICKS.get());
        wallWithCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICK_WALL.get(), ModItems.WAXED_WEATHERED_SILVER_BRICKS.get());
        wallWithCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICK_WALL.get(), ModItems.WAXED_OXIDIZED_SILVER_BRICKS.get());

        stoneCutting(output, ModItems.SILVER_BRICK_WALL.get(), ModItems.SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_WALL.get(), ModItems.EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_WALL.get(), ModItems.WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_WALL.get(), ModItems.OXIDIZED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_SILVER_BRICK_WALL.get(), ModItems.WAXED_SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICK_WALL.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICK_WALL.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICK_WALL.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 4);

        waxable(oxidationGated, ModItems.SILVER_BRICK_WALL.get(), ModItems.WAXED_SILVER_BRICK_WALL.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_WALL.get(), ModItems.WAXED_EXPOSED_SILVER_BRICK_WALL.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_WALL.get(), ModItems.WAXED_WEATHERED_SILVER_BRICK_WALL.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_WALL.get(), ModItems.WAXED_OXIDIZED_SILVER_BRICK_WALL.get());

        stairsWithCutting(output, ModItems.SILVER_BRICK_STAIRS.get(), ModItems.SILVER_BRICKS.get());
        stairsWithCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_STAIRS.get(), ModItems.EXPOSED_SILVER_BRICKS.get());
        stairsWithCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_STAIRS.get(), ModItems.WEATHERED_SILVER_BRICKS.get());
        stairsWithCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_STAIRS.get(), ModItems.OXIDIZED_SILVER_BRICKS.get());

        stairsWithCutting(oxidationGated, ModItems.WAXED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_SILVER_BRICKS.get());
        stairsWithCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_EXPOSED_SILVER_BRICKS.get());
        stairsWithCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_WEATHERED_SILVER_BRICKS.get());
        stairsWithCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_OXIDIZED_SILVER_BRICKS.get());

        stoneCutting(output, ModItems.SILVER_BRICK_STAIRS.get(), ModItems.SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_STAIRS.get(), ModItems.EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_STAIRS.get(), ModItems.WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_STAIRS.get(), ModItems.OXIDIZED_SILVER.get(), 4);

        stoneCutting(oxidationGated, ModItems.WAXED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 4);

        waxable(oxidationGated, ModItems.SILVER_BRICK_STAIRS.get(), ModItems.WAXED_SILVER_BRICK_STAIRS.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_EXPOSED_SILVER_BRICK_STAIRS.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_WEATHERED_SILVER_BRICK_STAIRS.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_STAIRS.get(), ModItems.WAXED_OXIDIZED_SILVER_BRICK_STAIRS.get());

        // Silver Brick Slab — three paths per variant:
        //   1) Crafting-table slab shape from the matching Silver Bricks (6)
        //   2) Stonecutter from the matching Silver Bricks (1 -> 2)
        //   3) Stonecutter from the matching Silver Block (1 -> 8)
        // Paths 1+2 come from slabWithCutting; path 3 is the extra
        // stoneCutting block below. Mirrors the Cut Silver Slab pattern.
        slabWithCutting(output, ModItems.SILVER_BRICK_SLAB.get(), ModItems.SILVER_BRICKS.get());
        slabWithCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_SLAB.get(), ModItems.EXPOSED_SILVER_BRICKS.get());
        slabWithCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_SLAB.get(), ModItems.WEATHERED_SILVER_BRICKS.get());
        slabWithCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_SLAB.get(), ModItems.OXIDIZED_SILVER_BRICKS.get());

        slabWithCutting(oxidationGated, ModItems.WAXED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_SILVER_BRICKS.get());
        slabWithCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_EXPOSED_SILVER_BRICKS.get());
        slabWithCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_WEATHERED_SILVER_BRICKS.get());
        slabWithCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_OXIDIZED_SILVER_BRICKS.get());

        stoneCutting(output, ModItems.SILVER_BRICK_SLAB.get(), ModItems.SILVER_BLOCK.get(), 8);
        stoneCutting(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_SLAB.get(), ModItems.EXPOSED_SILVER.get(), 8);
        stoneCutting(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_SLAB.get(), ModItems.WEATHERED_SILVER.get(), 8);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_SLAB.get(), ModItems.OXIDIZED_SILVER.get(), 8);

        stoneCutting(oxidationGated, ModItems.WAXED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_SILVER_BLOCK.get(), 8);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 8);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 8);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 8);

        waxable(oxidationGated, ModItems.SILVER_BRICK_SLAB.get(), ModItems.WAXED_SILVER_BRICK_SLAB.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_EXPOSED_SILVER_BRICK_SLAB.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_WEATHERED_SILVER_BRICK_SLAB.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_BRICK_SLAB.get(), ModItems.WAXED_OXIDIZED_SILVER_BRICK_SLAB.get());

        // Cut Silver Stairs
        stairsWithCutting(output, ModItems.CUT_SILVER_STAIRS.get(), ModItems.CUT_SILVER.get());
        stairsWithCutting(oxidationGated, ModItems.EXPOSED_CUT_SILVER_STAIRS.get(), ModItems.EXPOSED_CUT_SILVER.get());
        stairsWithCutting(oxidationGated, ModItems.WEATHERED_CUT_SILVER_STAIRS.get(), ModItems.WEATHERED_CUT_SILVER.get());
        stairsWithCutting(oxidationGated, ModItems.OXIDIZED_CUT_SILVER_STAIRS.get(), ModItems.OXIDIZED_CUT_SILVER.get());

        stairsWithCutting(oxidationGated, ModItems.WAXED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_CUT_SILVER.get());
        stairsWithCutting(oxidationGated, ModItems.WAXED_EXPOSED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_EXPOSED_CUT_SILVER.get());
        stairsWithCutting(oxidationGated, ModItems.WAXED_WEATHERED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_WEATHERED_CUT_SILVER.get());
        stairsWithCutting(oxidationGated, ModItems.WAXED_OXIDIZED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER.get());

        stoneCutting(output, ModItems.CUT_SILVER_STAIRS.get(), ModItems.SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.EXPOSED_CUT_SILVER_STAIRS.get(), ModItems.EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WEATHERED_CUT_SILVER_STAIRS.get(), ModItems.WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_CUT_SILVER_STAIRS.get(), ModItems.OXIDIZED_SILVER.get(), 4);

        stoneCutting(oxidationGated, ModItems.WAXED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 4);

        waxable(oxidationGated, ModItems.CUT_SILVER_STAIRS.get(), ModItems.WAXED_CUT_SILVER_STAIRS.get());
        waxable(oxidationGated, ModItems.EXPOSED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_EXPOSED_CUT_SILVER_STAIRS.get());
        waxable(oxidationGated, ModItems.WEATHERED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_WEATHERED_CUT_SILVER_STAIRS.get());
        waxable(oxidationGated, ModItems.OXIDIZED_CUT_SILVER_STAIRS.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER_STAIRS.get());

        // Cut Silver Slab
        slabWithCutting(output, ModItems.CUT_SILVER_SLAB.get(), ModItems.CUT_SILVER.get());
        slabWithCutting(oxidationGated, ModItems.EXPOSED_CUT_SILVER_SLAB.get(), ModItems.EXPOSED_CUT_SILVER.get());
        slabWithCutting(oxidationGated, ModItems.WEATHERED_CUT_SILVER_SLAB.get(), ModItems.WEATHERED_CUT_SILVER.get());
        slabWithCutting(oxidationGated, ModItems.OXIDIZED_CUT_SILVER_SLAB.get(), ModItems.OXIDIZED_CUT_SILVER.get());

        slabWithCutting(oxidationGated, ModItems.WAXED_CUT_SILVER_SLAB.get(), ModItems.WAXED_CUT_SILVER.get());
        slabWithCutting(oxidationGated, ModItems.WAXED_EXPOSED_CUT_SILVER_SLAB.get(), ModItems.WAXED_EXPOSED_CUT_SILVER.get());
        slabWithCutting(oxidationGated, ModItems.WAXED_WEATHERED_CUT_SILVER_SLAB.get(), ModItems.WAXED_WEATHERED_CUT_SILVER.get());
        slabWithCutting(oxidationGated, ModItems.WAXED_OXIDIZED_CUT_SILVER_SLAB.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER.get());

        stoneCutting(output, ModItems.CUT_SILVER_SLAB.get(), ModItems.SILVER_BLOCK.get(), 8);
        stoneCutting(oxidationGated, ModItems.EXPOSED_CUT_SILVER_SLAB.get(), ModItems.EXPOSED_SILVER.get(), 8);
        stoneCutting(oxidationGated, ModItems.WEATHERED_CUT_SILVER_SLAB.get(), ModItems.WEATHERED_SILVER.get(), 8);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_CUT_SILVER_SLAB.get(), ModItems.OXIDIZED_SILVER.get(), 8);

        stoneCutting(oxidationGated, ModItems.WAXED_CUT_SILVER_SLAB.get(), ModItems.WAXED_SILVER_BLOCK.get(), 8);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_CUT_SILVER_SLAB.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 8);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_CUT_SILVER_SLAB.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 8);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_CUT_SILVER_SLAB.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 8);

        waxable(oxidationGated, ModItems.CUT_SILVER_SLAB.get(), ModItems.WAXED_CUT_SILVER_SLAB.get());
        waxable(oxidationGated, ModItems.EXPOSED_CUT_SILVER_SLAB.get(), ModItems.WAXED_EXPOSED_CUT_SILVER_SLAB.get());
        waxable(oxidationGated, ModItems.WEATHERED_CUT_SILVER_SLAB.get(), ModItems.WAXED_WEATHERED_CUT_SILVER_SLAB.get());
        waxable(oxidationGated, ModItems.OXIDIZED_CUT_SILVER_SLAB.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER_SLAB.get());

        // Chiseled Silver
        oneBytwo(output, RecipeCategory.BUILDING_BLOCKS, ModItems.CHISELED_SILVER.get(), ModItems.CUT_SILVER_SLAB.get(), 1);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.EXPOSED_CHISELED_SILVER.get(), ModItems.EXPOSED_CUT_SILVER_SLAB.get(), 1);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WEATHERED_CHISELED_SILVER.get(), ModItems.WEATHERED_CUT_SILVER_SLAB.get(), 1);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.OXIDIZED_CHISELED_SILVER.get(), ModItems.OXIDIZED_CUT_SILVER_SLAB.get(), 1);

        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_CHISELED_SILVER.get(), ModItems.WAXED_CUT_SILVER_SLAB.get(), 1);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_EXPOSED_CHISELED_SILVER.get(), ModItems.WAXED_EXPOSED_CUT_SILVER_SLAB.get(), 1);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_WEATHERED_CHISELED_SILVER.get(), ModItems.WAXED_WEATHERED_CUT_SILVER_SLAB.get(), 1);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_OXIDIZED_CHISELED_SILVER.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER_SLAB.get(), 1);

        stoneCutting(output, ModItems.CHISELED_SILVER.get(), ModItems.CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.EXPOSED_CHISELED_SILVER.get(), ModItems.EXPOSED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WEATHERED_CHISELED_SILVER.get(), ModItems.WEATHERED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_CHISELED_SILVER.get(), ModItems.OXIDIZED_CUT_SILVER.get(), 1);

        stoneCutting(oxidationGated, ModItems.WAXED_CHISELED_SILVER.get(), ModItems.WAXED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_CHISELED_SILVER.get(), ModItems.WAXED_EXPOSED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_CHISELED_SILVER.get(), ModItems.WAXED_WEATHERED_CUT_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_CHISELED_SILVER.get(), ModItems.WAXED_OXIDIZED_CUT_SILVER.get(), 1);

        stoneCutting(output, ModItems.CHISELED_SILVER.get(), ModItems.SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.EXPOSED_CHISELED_SILVER.get(), ModItems.EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WEATHERED_CHISELED_SILVER.get(), ModItems.WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_CHISELED_SILVER.get(), ModItems.OXIDIZED_SILVER.get(), 4);

        stoneCutting(oxidationGated, ModItems.WAXED_CHISELED_SILVER.get(), ModItems.WAXED_SILVER_BLOCK.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_CHISELED_SILVER.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_CHISELED_SILVER.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 4);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_CHISELED_SILVER.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 4);

        waxable(oxidationGated, ModItems.CHISELED_SILVER.get(), ModItems.WAXED_CHISELED_SILVER.get());
        waxable(oxidationGated, ModItems.EXPOSED_CHISELED_SILVER.get(), ModItems.WAXED_EXPOSED_CHISELED_SILVER.get());
        waxable(oxidationGated, ModItems.WEATHERED_CHISELED_SILVER.get(), ModItems.WAXED_WEATHERED_CHISELED_SILVER.get());
        waxable(oxidationGated, ModItems.OXIDIZED_CHISELED_SILVER.get(), ModItems.WAXED_OXIDIZED_CHISELED_SILVER.get());

        // Silver Pillar — three obtainment paths per variant (mirrors vanilla quartz_pillar):
        //   1) Crafting table 1x2 vertical of Silver Block (2 -> 2)
        //   2) Stonecutter from Silver Block (1 -> 1)
        //   3) Honeycomb waxing (unwaxed -> waxed)
        oneBytwo(output, RecipeCategory.BUILDING_BLOCKS, ModItems.SILVER_PILLAR.get(), ModItems.SILVER_BLOCK.get(), 2);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.EXPOSED_SILVER_PILLAR.get(), ModItems.EXPOSED_SILVER.get(), 2);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WEATHERED_SILVER_PILLAR.get(), ModItems.WEATHERED_SILVER.get(), 2);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.OXIDIZED_SILVER_PILLAR.get(), ModItems.OXIDIZED_SILVER.get(), 2);

        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_SILVER_PILLAR.get(), ModItems.WAXED_SILVER_BLOCK.get(), 2);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_EXPOSED_SILVER_PILLAR.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 2);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_WEATHERED_SILVER_PILLAR.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 2);
        oneBytwo(oxidationGated, RecipeCategory.BUILDING_BLOCKS, ModItems.WAXED_OXIDIZED_SILVER_PILLAR.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 2);

        stoneCutting(output, ModItems.SILVER_PILLAR.get(), ModItems.SILVER_BLOCK.get(), 1);
        stoneCutting(oxidationGated, ModItems.EXPOSED_SILVER_PILLAR.get(), ModItems.EXPOSED_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WEATHERED_SILVER_PILLAR.get(), ModItems.WEATHERED_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.OXIDIZED_SILVER_PILLAR.get(), ModItems.OXIDIZED_SILVER.get(), 1);

        stoneCutting(oxidationGated, ModItems.WAXED_SILVER_PILLAR.get(), ModItems.WAXED_SILVER_BLOCK.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_PILLAR.get(), ModItems.WAXED_EXPOSED_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_PILLAR.get(), ModItems.WAXED_WEATHERED_SILVER.get(), 1);
        stoneCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_PILLAR.get(), ModItems.WAXED_OXIDIZED_SILVER.get(), 1);

        waxable(oxidationGated, ModItems.SILVER_PILLAR.get(), ModItems.WAXED_SILVER_PILLAR.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_PILLAR.get(), ModItems.WAXED_EXPOSED_SILVER_PILLAR.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_PILLAR.get(), ModItems.WAXED_WEATHERED_SILVER_PILLAR.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_PILLAR.get(), ModItems.WAXED_OXIDIZED_SILVER_PILLAR.get());

        // Silver Grate
        grateWithCutting(output, ModItems.SILVER_GRATE.get(), ModItems.SILVER_BLOCK.get());
        grateWithCutting(oxidationGated, ModItems.EXPOSED_SILVER_GRATE.get(), ModItems.EXPOSED_SILVER.get());
        grateWithCutting(oxidationGated, ModItems.WEATHERED_SILVER_GRATE.get(), ModItems.WEATHERED_SILVER.get());
        grateWithCutting(oxidationGated, ModItems.OXIDIZED_SILVER_GRATE.get(), ModItems.OXIDIZED_SILVER.get());

        grateWithCutting(oxidationGated, ModItems.WAXED_SILVER_GRATE.get(), ModItems.WAXED_SILVER_BLOCK.get());
        grateWithCutting(oxidationGated, ModItems.WAXED_EXPOSED_SILVER_GRATE.get(), ModItems.WAXED_EXPOSED_SILVER.get());
        grateWithCutting(oxidationGated, ModItems.WAXED_WEATHERED_SILVER_GRATE.get(), ModItems.WAXED_WEATHERED_SILVER.get());
        grateWithCutting(oxidationGated, ModItems.WAXED_OXIDIZED_SILVER_GRATE.get(), ModItems.WAXED_OXIDIZED_SILVER.get());

        waxable(oxidationGated, ModItems.SILVER_GRATE.get(), ModItems.WAXED_SILVER_GRATE.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_GRATE.get(), ModItems.WAXED_EXPOSED_SILVER_GRATE.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_GRATE.get(), ModItems.WAXED_WEATHERED_SILVER_GRATE.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_GRATE.get(), ModItems.WAXED_OXIDIZED_SILVER_GRATE.get());

        // Silver Door
        door(output, ModItems.SILVER_DOOR.get(), SILVER_INGOTS);
        waxable(oxidationGated, ModItems.SILVER_DOOR.get(), ModItems.WAXED_SILVER_DOOR.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_DOOR.get(), ModItems.WAXED_EXPOSED_SILVER_DOOR.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_DOOR.get(), ModItems.WAXED_WEATHERED_SILVER_DOOR.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_DOOR.get(), ModItems.WAXED_OXIDIZED_SILVER_DOOR.get());

        // Silver Trapdoor
        trapdoor(output, ModItems.SILVER_TRAPDOOR.get(), SILVER_INGOTS);
        waxable(oxidationGated, ModItems.SILVER_TRAPDOOR.get(), ModItems.WAXED_SILVER_TRAPDOOR.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_TRAPDOOR.get(), ModItems.WAXED_EXPOSED_SILVER_TRAPDOOR.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_TRAPDOOR.get(), ModItems.WAXED_WEATHERED_SILVER_TRAPDOOR.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_TRAPDOOR.get(), ModItems.WAXED_OXIDIZED_SILVER_TRAPDOOR.get());

        // Silver Pressure Plate - two ingots side by side, as vanilla's weighted plates
        pressurePlate(output, ModItems.SILVER_PRESSURE_PLATE.get(), SILVER_INGOTS);
        waxable(oxidationGated, ModItems.SILVER_PRESSURE_PLATE.get(), ModItems.WAXED_SILVER_PRESSURE_PLATE.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_PRESSURE_PLATE.get(), ModItems.WAXED_EXPOSED_SILVER_PRESSURE_PLATE.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_PRESSURE_PLATE.get(), ModItems.WAXED_WEATHERED_SILVER_PRESSURE_PLATE.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_PRESSURE_PLATE.get(), ModItems.WAXED_OXIDIZED_SILVER_PRESSURE_PLATE.get());

        // Silver Torch — mirrors the vanilla Copper Torch shape (nugget over coal over stick).
        silverTorch(output, ModItems.SILVER_TORCH.get(), SILVER_NUGGETS);

        // Silver Lantern
        lantern(output, ModItems.SILVER_LANTERN.get(), SILVER_NUGGETS, ModItems.SILVER_TORCH.get());
        waxable(oxidationGated, ModItems.SILVER_LANTERN.get(), ModItems.WAXED_SILVER_LANTERN.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_LANTERN.get(), ModItems.WAXED_EXPOSED_SILVER_LANTERN.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_LANTERN.get(), ModItems.WAXED_WEATHERED_SILVER_LANTERN.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_LANTERN.get(), ModItems.WAXED_OXIDIZED_SILVER_LANTERN.get());

        // Silver Chain
        chain(output, ModItems.SILVER_CHAIN.get(), SILVER_INGOTS, SILVER_NUGGETS);
        waxable(oxidationGated, ModItems.SILVER_CHAIN.get(), ModItems.WAXED_SILVER_CHAIN.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_CHAIN.get(), ModItems.WAXED_EXPOSED_SILVER_CHAIN.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_CHAIN.get(), ModItems.WAXED_WEATHERED_SILVER_CHAIN.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_CHAIN.get(), ModItems.WAXED_OXIDIZED_SILVER_CHAIN.get());

        // Silver Bars
        bars(output, ModItems.SILVER_BARS.get(), SILVER_INGOTS);
        waxable(oxidationGated, ModItems.SILVER_BARS.get(), ModItems.WAXED_SILVER_BARS.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_BARS.get(), ModItems.WAXED_EXPOSED_SILVER_BARS.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_BARS.get(), ModItems.WAXED_WEATHERED_SILVER_BARS.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_BARS.get(), ModItems.WAXED_OXIDIZED_SILVER_BARS.get());

        // Silver Lightning Rod
        lightningRod(output, ModItems.SILVER_LIGHTNING_ROD.get(), SILVER_INGOTS);
        waxable(oxidationGated, ModItems.SILVER_LIGHTNING_ROD.get(), ModItems.WAXED_SILVER_LIGHTNING_ROD.get());
        waxable(oxidationGated, ModItems.EXPOSED_SILVER_LIGHTNING_ROD.get(), ModItems.WAXED_EXPOSED_SILVER_LIGHTNING_ROD.get());
        waxable(oxidationGated, ModItems.WEATHERED_SILVER_LIGHTNING_ROD.get(), ModItems.WAXED_WEATHERED_SILVER_LIGHTNING_ROD.get());
        waxable(oxidationGated, ModItems.OXIDIZED_SILVER_LIGHTNING_ROD.get(), ModItems.WAXED_OXIDIZED_SILVER_LIGHTNING_ROD.get());
    }

    /** Torch: nugget over coal/charcoal over a stick, yields 4 (vanilla Copper Torch shape). */
    private void silverTorch(RecipeOutput output, ItemLike result, TagKey<Item> nugget) {
        shaped(RecipeCategory.DECORATIONS, result, 4)
                .pattern("N")
                .pattern("X")
                .pattern("#")
                .define('N', nugget)
                .define('X', Ingredient.of(Items.COAL, Items.CHARCOAL))
                .define('#', Items.STICK)
                .unlockedBy(getHasName(nugget), has(nugget))
                .save(output);
    }

    /** Lantern: 8 nuggets around a torch (vanilla lantern shape). */
    private void lantern(RecipeOutput output, ItemLike result, TagKey<Item> nugget, ItemLike torch) {
        shaped(RecipeCategory.DECORATIONS, result, 1)
                .pattern("XXX")
                .pattern("X#X")
                .pattern("XXX")
                .define('X', nugget)
                .define('#', torch)
                .unlockedBy(getHasName(nugget), has(nugget))
                .save(output);
    }

    /** Chain: nugget / ingot / nugget vertically (vanilla chain shape). */
    private void chain(RecipeOutput output, ItemLike result, TagKey<Item> ingot, TagKey<Item> nugget) {
        shaped(RecipeCategory.DECORATIONS, result, 1)
                .pattern("N")
                .pattern("I")
                .pattern("N")
                .define('I', ingot)
                .define('N', nugget)
                .unlockedBy(getHasName(ingot), has(ingot))
                .save(output);
    }

    /** Lightning rod: 3 ingots in a column (vanilla lightning rod shape). */
    private void lightningRod(RecipeOutput output, ItemLike result, TagKey<Item> ingot) {
        shaped(RecipeCategory.REDSTONE, result, 1)
                .pattern("I")
                .pattern("I")
                .pattern("I")
                .define('I', ingot)
                .unlockedBy(getHasName(ingot), has(ingot))
                .save(output);
    }

    /** Bars: 6 ingots in a 3x2, yields 16 (vanilla iron/copper bars shape). */
    private void bars(RecipeOutput output, ItemLike result, TagKey<Item> ingot) {
        shaped(RecipeCategory.DECORATIONS, result, 16)
                .pattern("###")
                .pattern("###")
                .define('#', ingot)
                .unlockedBy(getHasName(ingot), has(ingot))
                .save(output);
    }

    /**
     * Overrides for vanilla recipes, saved under the vanilla recipe's own id so they replace it. Each
     * applies while the master switch and its own option are both on; otherwise its {@code _fallback},
     * the vanilla recipe as it was, takes its place, since the override's file hides vanilla's either way.
     */
    private void buildRecipeOverrides(@NotNull RecipeOutput output) {
        ICondition master = new ConfigBooleanCondition(Configuration.OVERRIDE_VANILLA_RECIPES_ID);

        // Glistering Melon Slice
        shaped(RecipeCategory.MISC, Items.GLISTERING_MELON_SLICE, 1)
                .pattern("###")
                .pattern("#M#")
                .pattern("###")
                .define('#', ModTags.Items.GLISTERING_NUGGETS)
                .define('M', Items.MELON_SLICE)
                .unlockedBy(getHasName(Items.MELON_SLICE), has(Items.MELON_SLICE))
                .save(overrideOutput(output, master, RecipeOverride.GLISTERING_MELON));
        shaped(RecipeCategory.MISC, Items.GLISTERING_MELON_SLICE, 1)
                .pattern("###")
                .pattern("#M#")
                .pattern("###")
                // c:nuggets/gold, as NeoForge's own copy of the recipe, which the override hides, takes other mods' gold.
                .define('#', Tags.Items.NUGGETS_GOLD)
                .define('M', Items.MELON_SLICE)
                .unlockedBy(getHasName(Items.MELON_SLICE), has(Items.MELON_SLICE))
                .save(fallbackOutput(output, master, RecipeOverride.GLISTERING_MELON), "minecraft:" + ItemUtils.getName(Items.GLISTERING_MELON_SLICE) + "_fallback");

        // Lodestone
        RecipeOutput conditionalOutput = overrideOutput(output, master, RecipeOverride.LODESTONE);
        RecipeOutput fallbackOutput = fallbackOutput(output, master, RecipeOverride.LODESTONE);
        shaped(RecipeCategory.MISC, Items.LODESTONE, 1)
                .pattern("###")
                .pattern("#S#")
                .pattern("###")
                .define('#', Items.CHISELED_STONE_BRICKS)
                .define('S', SILVER_INGOTS)
                .unlockedBy(getHasName(SILVER_INGOTS), has(SILVER_INGOTS))
                .save(conditionalOutput);
        shaped(RecipeCategory.MISC, Items.LODESTONE, 1)
                .pattern("###")
                .pattern("#S#")
                .pattern("###")
                .define('#', Items.CHISELED_STONE_BRICKS)
                // 26.1 makes the Lodestone of an Iron Ingot; c:ingots/iron, as NeoForge's own copy of the recipe,
                // which the fallback's id hides, takes it.
                .define('S', Tags.Items.INGOTS_IRON)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(fallbackOutput, "minecraft:" + ItemUtils.getName(Items.LODESTONE) + "_fallback"); // Original recipe if override is disabled

        // Brewing Stand
        conditionalOutput = overrideOutput(output, master, RecipeOverride.BREWING_STAND);
        fallbackOutput = fallbackOutput(output, master, RecipeOverride.BREWING_STAND);
        shaped(RecipeCategory.MISC, Items.BREWING_STAND, 1)
                .pattern(" B ")
                .pattern("SSS")
                .define('B', Items.BLAZE_ROD)
                .define('S', SILVER_INGOTS)
                .unlockedBy(getHasName(Items.BLAZE_ROD), has(Items.BLAZE_ROD))
                .save(conditionalOutput);
        shaped(RecipeCategory.MISC, Items.BREWING_STAND, 1)
                .pattern(" B ")
                .pattern("SSS")
                .define('B', Items.BLAZE_ROD)
                .define('S', ItemTags.STONE_CRAFTING_MATERIALS)
                .unlockedBy(getHasName(Items.BLAZE_ROD), has(Items.BLAZE_ROD))
                .save(fallbackOutput, "minecraft:" + ItemUtils.getName(Items.BREWING_STAND) + "_fallback");  // Original recipe if override is disabled

        // The Name Tag needs no override from 26.1: vanilla's takes #minecraft:metal_nuggets, which holds the Silver Nugget.

        // Redstone Comparator
        // The S slot accepts any item in the #thesilverage:redstone_silver_components tag.
        // Currently populated with silver_ingot + silver_sheet (sheet is Create-only, but the
        // ingot path always works). Addons may contribute extra silver forms to the tag.
        conditionalOutput = overrideOutput(output, master, RecipeOverride.COMPARATOR);
        fallbackOutput = fallbackOutput(output, master, RecipeOverride.COMPARATOR);
        shaped(RecipeCategory.REDSTONE, Items.COMPARATOR, 1)
                .pattern(" T ")
                .pattern("TQT")
                .pattern("SSS")
                .define('T', Items.REDSTONE_TORCH)
                .define('Q', Items.QUARTZ)
                .define('S', ModTags.Items.REDSTONE_SILVER_COMPONENTS)
                .unlockedBy(getHasName(Items.REDSTONE_TORCH), has(Items.REDSTONE_TORCH))
                .save(conditionalOutput);
        shaped(RecipeCategory.REDSTONE, Items.COMPARATOR, 1)
                .pattern(" T ")
                .pattern("TQT")
                .pattern("SSS")
                .define('T', Items.REDSTONE_TORCH)
                .define('Q', Items.QUARTZ)
                .define('S', Items.STONE)
                .unlockedBy(getHasName(Items.REDSTONE_TORCH), has(Items.REDSTONE_TORCH))
                .save(fallbackOutput, "minecraft:" + ItemUtils.getName(Items.COMPARATOR) + "_fallback");  // Original recipe if override is disabled

        // Redstone Repeater
        // Same tag-based S slot as the Comparator override — see above.
        conditionalOutput = overrideOutput(output, master, RecipeOverride.REPEATER);
        fallbackOutput = fallbackOutput(output, master, RecipeOverride.REPEATER);
        shaped(RecipeCategory.REDSTONE, Items.REPEATER, 1)
                .pattern("TRT")
                .pattern("SSS")
                .define('R', Items.REDSTONE)
                .define('T', Items.REDSTONE_TORCH)
                .define('S', ModTags.Items.REDSTONE_SILVER_COMPONENTS)
                .unlockedBy(getHasName(Items.REDSTONE), has(Items.REDSTONE))
                .save(conditionalOutput);
        shaped(RecipeCategory.REDSTONE, Items.REPEATER, 1)
                .pattern("TRT")
                .pattern("SSS")
                .define('R', Items.REDSTONE)
                .define('T', Items.REDSTONE_TORCH)
                .define('S', Items.STONE)
                .unlockedBy(getHasName(Items.REDSTONE), has(Items.REDSTONE))
                .save(fallbackOutput, "minecraft:" + ItemUtils.getName(Items.REPEATER) + "_fallback");  // Original recipe if override is disabled

        // Firework Star: from 26.1 its shapes are the recipe's data, so the Silver Nugget's star is an override too,
        // under the master switch alone (it has no option of its own, and changes no look).
        fireworkStarOverride(withoutUnlocks(output.withConditions(master)), withoutUnlocks(output.withConditions(new NotCondition(master))));
    }

    /** Saves through {@code output} without the unlock advancement RecipeBuilder makes for each recipe. */
    private static RecipeOutput withoutUnlocks(RecipeOutput output) {
        return new RecipeOutput() {
            @Override
            public void accept(ResourceKey<Recipe<?>> key, Recipe<?> recipe, AdvancementHolder advancement, ICondition... conditions) {
                output.accept(key, recipe, null, conditions);
            }

            @Override
            public Advancement.Builder advancement() {
                return output.advancement();
            }

            @Override
            public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> registry) {
                return output.lookup(registry);
            }

            @Override
            public <S> Stream<Holder.Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> registry) {
                return output.listContextElements(registry);
            }
        };
    }

    /** Firework star override: conditional STAR = gold or silver nugget, plus a vanilla _fallback. */
    private void fireworkStarOverride(RecipeOutput conditionalOutput, RecipeOutput fallbackOutput) {
        HolderGetter<Item> items = this.recipeContext.lookup(Registries.ITEM);
        // Ingredient.of has no TagKey overload — resolve tags to HolderSets.
        Ingredient dye = Ingredient.of(items.getOrThrow(ItemTags.DYES));
        Ingredient skulls = Ingredient.of(items.getOrThrow(ItemTags.SKULLS));
        Ingredient fuel = Ingredient.of(Items.GUNPOWDER);
        Ingredient trail = Ingredient.of(Items.DIAMOND);
        Ingredient twinkle = Ingredient.of(Items.GLOWSTONE_DUST);
        ItemStackTemplate result = new ItemStackTemplate(Items.FIREWORK_STAR);

        // FireworkStarRecipe constructor order is (shapes, trail, twinkle, fuel, dye, result).
        Ingredient burst = Ingredient.of(Items.FEATHER);
        Ingredient largeBall = Ingredient.of(Items.FIRE_CHARGE);

        // Override ON: STAR accepts gold + silver nugget.
        Map<FireworkExplosion.Shape, Ingredient> silverShapes = Map.of(
                FireworkExplosion.Shape.BURST, burst,
                FireworkExplosion.Shape.CREEPER, skulls,
                FireworkExplosion.Shape.LARGE_BALL, largeBall,
                FireworkExplosion.Shape.STAR, Ingredient.of(Items.GOLD_NUGGET, ModItems.SILVER_NUGGET.get()));
        SpecialRecipeBuilder.special(() -> new FireworkStarRecipe(silverShapes, trail, twinkle, fuel, dye, result))
                .save(conditionalOutput, "minecraft:" + ItemUtils.getName(Items.FIREWORK_STAR));

        // Override OFF: vanilla recipe, STAR = gold nugget only.
        Map<FireworkExplosion.Shape, Ingredient> vanillaShapes = Map.of(
                FireworkExplosion.Shape.BURST, burst,
                FireworkExplosion.Shape.CREEPER, skulls,
                FireworkExplosion.Shape.LARGE_BALL, largeBall,
                FireworkExplosion.Shape.STAR, Ingredient.of(Items.GOLD_NUGGET));
        SpecialRecipeBuilder.special(() -> new FireworkStarRecipe(vanillaShapes, trail, twinkle, fuel, dye, result))
                .save(fallbackOutput, "minecraft:" + ItemUtils.getName(Items.FIREWORK_STAR) + "_fallback");
    }

    private static ICondition overrideCondition(ICondition master, RecipeOverride override) {
        return new AndCondition(List.of(master, new ConfigBooleanCondition(override.settingId())));
    }

    // The overrides' unlock advancements are ModAdvancementProvider's, at vanilla's ids, which the ones RecipeBuilder
    // makes would collide with.
    private static RecipeOutput overrideOutput(RecipeOutput output, ICondition master, RecipeOverride override) {
        return withoutUnlocks(output.withConditions(overrideCondition(master, override)));
    }

    private static RecipeOutput fallbackOutput(RecipeOutput output, ICondition master, RecipeOverride override) {
        return withoutUnlocks(output.withConditions(new NotCondition(overrideCondition(master, override))));
    }

    private void stairsWithCutting(RecipeOutput recipeOutput, ItemLike item, ItemLike material) {
        stoneCutting(recipeOutput, item, material, 1);
        stairs(recipeOutput, item, material);
    }

    private void stairs(RecipeOutput recipeOutput, ItemLike item, ItemLike material) {
        stairBuilder(item, Ingredient.of(material))
                .group(ItemUtils.getName(material))
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput);
    }

    /** Wall: 6 from a 3x2 of the material, plus a 1:1 stonecutting shortcut. */
    private void wallWithCutting(RecipeOutput recipeOutput, ItemLike item, ItemLike material) {
        stoneCutting(recipeOutput, item, material, 1);
        wall(recipeOutput, item, material);
    }

    private void wall(RecipeOutput recipeOutput, ItemLike item, ItemLike material) {
        wallBuilder(RecipeCategory.BUILDING_BLOCKS, item, Ingredient.of(material))
                .group(ItemUtils.getName(material))
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput);
    }

    private void slabWithCutting(RecipeOutput recipeOutput, ItemLike item, ItemLike material) {
        stoneCutting(recipeOutput, item, material, 2);
        slab(recipeOutput, item, material);
    }

    private void slab(RecipeOutput recipeOutput, ItemLike item, ItemLike material) {
        slabBuilder(RecipeCategory.BUILDING_BLOCKS, item, Ingredient.of(material))
                .group(ItemUtils.getName(material))
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput);
    }

    private void door(RecipeOutput recipeOutput, ItemLike item, TagKey<Item> material) {
        doorBuilder(item, tag(material))
                .group(ItemUtils.getName(ModItems.SILVER_INGOT.get()))
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput);
    }

    private void pressurePlate(RecipeOutput recipeOutput, ItemLike item, TagKey<Item> material) {
        pressurePlateBuilder(RecipeCategory.REDSTONE, item, tag(material))
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput);
    }

    // Four ingots in a square, as vanilla's iron and copper trapdoors: a wooden trapdoor's two rows of three are the bars' recipe.
    private void trapdoor(RecipeOutput recipeOutput, ItemLike item, TagKey<Item> material) {
        shaped(RecipeCategory.REDSTONE, item)
                .pattern("##")
                .pattern("##")
                .define('#', material)
                .group(ItemUtils.getName(ModItems.SILVER_INGOT.get()))
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput);
    }

    protected void oneToOne(RecipeOutput recipeOutput, RecipeCategory category, ItemLike result, ItemLike material, int count) {
        shapeless(category, result, count)
                .requires(material)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput, getRecipeName(material, result));
    }

    protected void horizontalRecipe(RecipeOutput recipeOutput, RecipeCategory category, ItemLike result, ItemLike material, int count) {
        shaped(category, result, count)
                .pattern("###")
                .define('#', material)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput, getRecipeName(material, result));
    }

    private void twoBytwo(RecipeOutput recipeOutput, RecipeCategory category, ItemLike result, ItemLike material, int count) {
        shaped(category, result, count)
                .pattern("##")
                .pattern("##")
                .define('#', material)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput, getRecipeName(material, result));
    }

    private void oneBytwo(RecipeOutput recipeOutput, RecipeCategory category, ItemLike result, ItemLike material, int count) {
        shaped(category, result, count)
                .pattern("#")
                .pattern("#")
                .define('#', material)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput, getRecipeName(material, result));
    }

    private void grateWithCutting(RecipeOutput recipeOutput, ItemLike result, ItemLike material) {
        shaped(RecipeCategory.BUILDING_BLOCKS, result, 4)
                .pattern(" # ")
                .pattern("# #")
                .pattern(" # ")
                .define('#', material)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput, getRecipeName(material, result));

        stoneCutting(recipeOutput, result, material, 4);
    }

    private void bulb(RecipeOutput output, ItemLike block, ItemLike result) {
        // Yields 4, matching vanilla's Copper Bulb.
        shaped(RecipeCategory.REDSTONE, result, 4)
                .pattern(" S ")
                .pattern("SBS")
                .pattern(" R ")
                .define('R', Items.REDSTONE)
                .define('S', block)
                .define('B', Items.BLAZE_ROD)
                .unlockedBy(getHasName(block), has(block))
                .save(output);
    }

    private void storageItemRecipes(RecipeOutput recipeOutput, RecipeCategory category, ItemLike item, ItemLike storageItem) {
        // From item to storageItem
        shaped(category, storageItem)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', item)
                .unlockedBy(getHasName(item), has(item))
                .save(recipeOutput, getRecipeName(item, storageItem));

        // From storageItem to item
        shapeless(category, item, 9)
                .requires(storageItem)
                .unlockedBy(getHasName(storageItem), has(storageItem))
                .save(recipeOutput, getRecipeName(storageItem, item));
    }

    protected void waxable(RecipeOutput recipeOutput, ItemLike item, ItemLike result) {
        shapeless(RecipeCategory.BUILDING_BLOCKS, result, 1)
                .requires(item)
                .requires(Items.HONEYCOMB)
                .unlockedBy(getHasName(item), has(item))
                .save(recipeOutput, getRecipeName(item, result));
    }

    protected void sword(RecipeOutput recipeOutput, ItemLike tool, TagKey<Item> material) {
        shaped(RecipeCategory.COMBAT, tool)
            .pattern("#")
            .pattern("#")
            .pattern("S")
            .define('#', material)
            .define('S', Items.STICK)
            .unlockedBy(getHasName(material), has(material))
            .save(recipeOutput);
    }

    protected void spear(RecipeOutput recipeOutput, ItemLike tool, TagKey<Item> material) {
        // Diagonal: one material at top-right + two sticks (mirrors vanilla copper_spear).
        shaped(RecipeCategory.COMBAT, tool)
            .pattern("  #")
            .pattern(" S ")
            .pattern("S  ")
            .define('#', material)
            .define('S', Items.STICK)
            .unlockedBy(getHasName(material), has(material))
            .save(recipeOutput);
    }

    protected void pickaxe(RecipeOutput recipeOutput, ItemLike tool, TagKey<Item> material) {
        shaped(RecipeCategory.TOOLS, tool)
            .pattern("###")
            .pattern(" S ")
            .pattern(" S ")
            .define('#', material)
            .define('S', Items.STICK)
            .unlockedBy(getHasName(material), has(material))
            .save(recipeOutput);
    }
    protected void axe(RecipeOutput recipeOutput, ItemLike tool, TagKey<Item> material) {
        shaped(RecipeCategory.TOOLS, tool)
            .pattern("##")
            .pattern("#S")
            .pattern(" S")
            .define('#', material)
            .define('S', Items.STICK)
            .unlockedBy(getHasName(material), has(material))
            .save(recipeOutput);
    }

    protected void hoe(RecipeOutput recipeOutput, ItemLike tool, TagKey<Item> material) {
        shaped(RecipeCategory.TOOLS, tool)
            .pattern("##")
            .pattern(" S")
            .pattern(" S")
            .define('#', material)
            .define('S', Items.STICK)
            .unlockedBy(getHasName(material), has(material))
            .save(recipeOutput);
    }

    protected void shovel(RecipeOutput recipeOutput, ItemLike tool, TagKey<Item> material) {
        shaped(RecipeCategory.TOOLS, tool)
            .pattern("#")
            .pattern("S")
            .pattern("S")
            .define('#', material)
            .define('S', Items.STICK)
            .unlockedBy(getHasName(material), has(material))
            .save(recipeOutput);
    }

    protected void helmet(RecipeOutput recipeOutput, ItemLike helmet, TagKey<Item> material) {
        shaped(RecipeCategory.COMBAT, helmet)
                .pattern("###")
                .pattern("# #")
                .define('#', material)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput);
    }

    protected void chestplate(RecipeOutput recipeOutput, ItemLike chestplate, TagKey<Item> material) {
        shaped(RecipeCategory.COMBAT, chestplate)
                .pattern("# #")
                .pattern("###")
                .pattern("###")
                .define('#', material)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput);
    }

    protected void leggings(RecipeOutput recipeOutput, ItemLike leggings, TagKey<Item> material) {
        shaped(RecipeCategory.COMBAT, leggings)
                .pattern("###")
                .pattern("# #")
                .pattern("# #")
                .define('#', material)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput);
    }

    protected void boots(RecipeOutput recipeOutput, ItemLike boots, TagKey<Item> material) {
        shaped(RecipeCategory.COMBAT, boots)
                .pattern("# #")
                .pattern("# #")
                .define('#', material)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput);
    }

    /**
     * Vanilla's own blasting and smoking time from 26.3, where the blast furnace and smoker cook twice as fast
     * as the recipe says ({@code cooking/speed_default}); the 100 of the versions before cooked in half of iron's time.
     */
    static final int FAST_COOKING_TIME = 200;

    protected void oreSmeltingRecipes(@NotNull RecipeOutput recipeOutput, @NotNull ItemLike material, @NotNull ItemLike result, float experience) {
        smelting(recipeOutput, RecipeCategory.MISC, material, result, experience, 200);
        blasting(recipeOutput, RecipeCategory.MISC, material, result, experience, FAST_COOKING_TIME);
    }

    protected void foodCookingRecipes(@NotNull RecipeOutput recipeOutput, @NotNull ItemLike material, @NotNull ItemLike result, float experience) {
        smelting(recipeOutput, RecipeCategory.FOOD, material, result, experience, 200);
        smoking(recipeOutput, RecipeCategory.FOOD, material, result, experience, FAST_COOKING_TIME);
        campfireCooking(recipeOutput, RecipeCategory.FOOD, material, result, experience, 600); // Campfire cooking takes three times longer
    }

    private static CookingBookCategory cookingBookCategory(RecipeCategory category) {
        return category == RecipeCategory.FOOD ? CookingBookCategory.FOOD : CookingBookCategory.MISC;
    }

    protected void smelting(@NotNull RecipeOutput recipeOutput, RecipeCategory category, @NotNull ItemLike material, @NotNull ItemLike result, float experience, int cookingTime) {
        SimpleCookingRecipeBuilder
                .smelting(Ingredient.of(material), category, cookingBookCategory(category), result, experience, cookingTime)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput, ItemUtils.getNameWithNamespace(result) + "_from_" + ItemUtils.getName(material) + "_smelting");
    }

    protected void blasting(@NotNull RecipeOutput recipeOutput, RecipeCategory category, @NotNull ItemLike material, @NotNull ItemLike result, float experience, int cookingTime) {
        SimpleCookingRecipeBuilder
                .blasting(Ingredient.of(material), category, cookingBookCategory(category), result, experience, cookingTime)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput, ItemUtils.getNameWithNamespace(result) + "_from_" + ItemUtils.getName(material) + "_blasting");
    }

    protected void smoking(@NotNull RecipeOutput recipeOutput, RecipeCategory category, @NotNull ItemLike material, @NotNull ItemLike result, float experience, int cookingTime) {
        SimpleCookingRecipeBuilder
                .smoking(Ingredient.of(material), category, result, experience, cookingTime)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput, ItemUtils.getNameWithNamespace(result) + "_from_smoking");
    }

    protected void stoneCutting(@NotNull RecipeOutput recipeOutput, @NotNull ItemLike result, @NotNull ItemLike material, int count) {
        SingleItemRecipeBuilder.stonecutting(Ingredient.of(material), RecipeCategory.BUILDING_BLOCKS, result, count)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput, ItemUtils.getNameWithNamespace(result) + "_from_" + ItemUtils.getName(material) + "_stonecutting");
    }

    protected void campfireCooking(@NotNull RecipeOutput recipeOutput, RecipeCategory category, @NotNull ItemLike material, @NotNull ItemLike result, float experience, int cookingTime) {
        SimpleCookingRecipeBuilder
                .campfireCooking(Ingredient.of(material), category, result, experience, cookingTime)
                .unlockedBy(getHasName(material), has(material))
                .save(recipeOutput, ItemUtils.getNameWithNamespace(result) + "_from_campfire_cooking");
    }

    protected String getRecipeName(ItemLike item, ItemLike result) {
        return TheSilverAge.MOD_ID + ":" + getConversionRecipeName(result, item);
    }

    protected static String getHasName(TagKey<Item> tag) {
        return "has_" + tag.location().getPath().replace('/', '_');
    }
}
