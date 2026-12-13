package com.phantomwing.thesilverage.neoforge.compat.farmersdelight;

import com.phantomwing.thesilverage.TheSilverAge;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import vectorwing.farmersdelight.common.item.KnifeItem;

// FD KnifeItem subclass, only classloaded when Farmer's Delight is present. FD has no NeoForge build
// past 1.21.1, and the unofficial ports' KnifeItem constructors needn't agree (FD's own took a tool
// tier; on 26.3 one port takes the properties alone, another the tool material too): calling the one a
// port lacks throws NoSuchMethodError at item registration, which stops the game, so create() calls the
// one it has.
public class SilverKnifeItem extends KnifeItem {
    private static final TagKey<Block> MINEABLE_WITH_KNIFE = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("farmersdelight", "mineable/knife"));

    private SilverKnifeItem(ToolMaterial material, Item.Properties properties) {
        super(material, properties);
    }

    private SilverKnifeItem(Item.Properties properties) {
        super(properties);
    }

    // The `new SilverKnifeItem` MUST stay here, not inline in the caller: the verifier would otherwise
    // force-load the FD-only KnifeItem superclass even when FD is absent. Returns Item to keep it out of the caller's descriptor.
    public static Item create(ToolMaterial material, Item.Properties properties) {
        // A port's constructor may apply the knife's tool and attack properties from the material, as a
        // DiggerItem knife does, or ignore the material, so they go on here first; a port applying its
        // own only replaces them.
        Item.Properties knife = material.applyToolProperties(properties, MINEABLE_WITH_KNIFE, 0.5F, -2.0F);
        if (hasConstructor(ToolMaterial.class, Item.Properties.class)) {
            return new SilverKnifeItem(material, knife);
        }
        if (hasConstructor(Item.Properties.class)) {
            return new SilverKnifeItem(knife);
        }
        TheSilverAge.LOGGER.warn("This Farmer's Delight's knife can't be built on, so the Silver Knife is a plain knife item");
        return new Item(knife);
    }

    // Only the constructor that is called is ever linked, so asking first is all it takes.
    private static boolean hasConstructor(Class<?>... parameters) {
        try {
            KnifeItem.class.getConstructor(parameters);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
