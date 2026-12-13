package com.phantomwing.thesilverage.neoforge.compat.farmersdelight;

import com.phantomwing.thesilverage.TheSilverAge;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import vectorwing.farmersdelight.common.item.KnifeItem;

// FD KnifeItem subclass, only classloaded when Farmer's Delight is present. FD has no NeoForge build
// past 1.21.1, and the unofficial ports' KnifeItem constructors differ (on 26.3 jexxme's takes the
// properties, BuaichiZY's "26 Neo Ver" the tool material too): calling the one a port lacks throws
// NoSuchMethodError at item registration, which stops the game, so create() calls the one it has.
public class SilverKnifeItem extends KnifeItem {
    private SilverKnifeItem(Item.Properties properties) {
        super(properties);
    }

    private SilverKnifeItem(ToolMaterial material, Item.Properties properties) {
        super(material, properties);
    }

    // The `new SilverKnifeItem` MUST stay here, not inline in the caller: the verifier would otherwise
    // force-load the FD-only KnifeItem superclass even when FD is absent. Returns Item to keep it out of the caller's descriptor.
    public static Item create(Item.Properties properties, ToolMaterial material) {
        if (hasConstructor(Item.Properties.class)) {
            return new SilverKnifeItem(properties);
        }
        if (hasConstructor(ToolMaterial.class, Item.Properties.class)) {
            return new SilverKnifeItem(material, properties);
        }
        TheSilverAge.LOGGER.warn("This Farmer's Delight's knife can't be built on, so the Silver Knife is a plain knife item");
        return new Item(properties);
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
