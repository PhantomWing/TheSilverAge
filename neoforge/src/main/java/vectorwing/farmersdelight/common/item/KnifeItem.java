package vectorwing.farmersdelight.common.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

// Compile-time stub of Farmer's Delight's KnifeItem, supplying the constructors so SilverKnifeItem
// compiles. Stripped from the shipped jar (shadowJar excludes vectorwing/**). The unofficial NeoForge
// ports needn't agree: FD's own took a tool tier, and on 26.3 one port has the first and another the
// second. SilverKnifeItem.create asks which before calling it.
public class KnifeItem extends Item {
    public KnifeItem(ToolMaterial material, Item.Properties properties) {
        super(properties);
    }

    public KnifeItem(Item.Properties properties) {
        super(properties);
    }
}
