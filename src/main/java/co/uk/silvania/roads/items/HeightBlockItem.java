package co.uk.silvania.roads.items;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import co.uk.silvania.roads.blocks.HeightBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** RoadItemBlock: the height is stored in the vanilla BlockStateTag, so placement keeps it. */
public class HeightBlockItem extends BlockItem {

    public HeightBlockItem(Block block, Properties props) {
        super(block, props);
    }

    public static ItemStack stackFor(Block block, int height) {
        ItemStack stack = new ItemStack(block);
        CompoundTag bs = new CompoundTag();
        bs.putString(HeightBlock.HEIGHT.getName(), Integer.toString(height));
        stack.getOrCreateTag().put(BLOCK_STATE_TAG, bs);
        return stack;
    }

    public static void setHeight(ItemStack stack, int height) {
        stack.getOrCreateTagElement(BLOCK_STATE_TAG).putString(HeightBlock.HEIGHT.getName(), Integer.toString(height));
    }

    @Override
    public Component getName(ItemStack stack) {
        return getBlock().getName();
    }

    public static int heightOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(BLOCK_STATE_TAG)) {
            try {
                int h = Integer.parseInt(tag.getCompound(BLOCK_STATE_TAG).getString(HeightBlock.HEIGHT.getName()));
                if (h >= 0 && h <= 15)
                    return h;
            } catch (NumberFormatException ignored) {
            }
        }
        return 15;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.flenixroads.height", heightOf(stack) + 1).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.flenixroads.scroll").withStyle(ChatFormatting.DARK_GRAY));
    }
}
