package co.uk.silvania.roads.items;

import co.uk.silvania.roads.blocks.PaintBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** PaintItemBlock: one item per paint block, the old item damage is kept in the "PaintMeta" tag. */
public class PaintBlockItem extends BlockItem {

    public static final String TAG = "PaintMeta";

    public PaintBlockItem(Block block, Properties props) {
        super(block, props);
    }

    public static ItemStack stackFor(Block block, int meta) {
        ItemStack stack = new ItemStack(block);
        if (meta != 0)
            stack.getOrCreateTag().putInt(TAG, meta);
        return stack;
    }

    public static int baseMeta(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(15, tag.getInt(TAG)));
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return getDescriptionId() + "." + baseMeta(stack);
    }

    public PaintBlock paint() {
        return (PaintBlock) getBlock();
    }
}
