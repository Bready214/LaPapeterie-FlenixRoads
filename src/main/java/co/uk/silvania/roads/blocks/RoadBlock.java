package co.uk.silvania.roads.blocks;

import org.jetbrains.annotations.Nullable;

import co.uk.silvania.roads.FlenixRoads;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * RoadBlock / VanillaRoadBlock / GrassRoadBlock. Paint blocks can sit on top of these.
 * Tarmac roads also get the (unfinished in 0.10.0) TarmacBlock behaviour:
 * left click with the tarmac cutter lowers the road and gives tarmac fragments,
 * right click with the impact wrench uses fragments to raise it again.
 */
public class RoadBlock extends HeightBlock {

    public enum Style { TEXTURED, VANILLA, GRASS }

    public final Style style;
    /** Texture name (flenixroads:block/...) or full sprite id for vanilla textures. */
    public final String texture;
    public final boolean tarmac;
    /** Side and bottom textures (same as {@link #texture} unless the vanilla block has distinct faces). */
    public final String sideTexture, bottomTexture;
    /** Vanilla block this surface copies (named "Route : <block>"), or null. */
    @Nullable
    public final Block source;

    public RoadBlock(Properties props, Style style, String texture, boolean tarmac) {
        this(props, style, texture, texture, texture, tarmac, null);
    }

    public RoadBlock(Properties props, Style style, String texture, String sideTexture, String bottomTexture,
        boolean tarmac, @Nullable Block source)
    {
        super(props, Family.ROAD);
        this.style = style;
        this.texture = texture;
        this.sideTexture = sideTexture;
        this.bottomTexture = bottomTexture;
        this.tarmac = tarmac;
        this.source = source;
    }

    @Override
    public MutableComponent getName() {
        if (source != null)
            return Component.translatable("block.flenixroads.mc_surface", source.getName());
        return super.getName();
    }

    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide || !tarmac)
            return;
        int h = state.getValue(HEIGHT);
        if (h > 0 && player.getMainHandItem().is(FlenixRoads.TARMAC_CUTTER.get())) {
            level.setBlock(pos, state.setValue(HEIGHT, h - 1), 3);
            level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1f, 1.2f);
            ItemStack frag = new ItemStack(FlenixRoads.TARMAC_FRAGMENTS.get());
            if (!player.getInventory().add(frag))
                player.drop(frag, false);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit)
    {
        if (!tarmac || !player.getItemInHand(hand).is(FlenixRoads.IMPACT_WRENCH.get()))
            return InteractionResult.PASS;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        int slot = findFragments(player);
        if (slot < 0 && !player.getAbilities().instabuild)
            return InteractionResult.FAIL;
        int h = state.getValue(HEIGHT);
        BlockPos above = pos.above();
        if (h < 15) {
            level.setBlock(pos, state.setValue(HEIGHT, h + 1), 3);
        } else if (level.getBlockState(above).canBeReplaced()) {
            level.setBlock(above, defaultBlockState().setValue(HEIGHT, 0), 3);
        } else {
            return InteractionResult.FAIL;
        }
        if (slot >= 0 && !player.getAbilities().instabuild)
            player.getInventory().getItem(slot).shrink(1);
        level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1f, 1f);
        return InteractionResult.CONSUME;
    }

    static int findFragments(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++)
            if (inv.getItem(i).is(FlenixRoads.TARMAC_FRAGMENTS.get()))
                return i;
        return -1;
    }
}
