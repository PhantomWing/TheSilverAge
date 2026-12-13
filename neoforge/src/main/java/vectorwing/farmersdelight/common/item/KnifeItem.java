package vectorwing.farmersdelight.common.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

// Compile-time stub of Farmer's Delight's KnifeItem, supplying the constructors so SilverKnifeItem
// compiles. Stripped from the shipped jar (shadowJar excludes vectorwing/**). The unofficial NeoForge
// ports each have one of the two: on 26.3 jexxme's "Farmer's Delight Neoforged" the first, BuaichiZY's
// "Farmer's Delight 26 Neo Ver" the second. SilverKnifeItem.create asks which before calling it.
public class KnifeItem extends Item {
    public KnifeItem(Item.Properties properties) {
        super(properties);
    }

    public KnifeItem(ToolMaterial material, Item.Properties properties) {
        super(properties);
    }
}
