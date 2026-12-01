package co.uk.silvania.roads.blocks;

import java.util.List;

import co.uk.silvania.roads.items.HeightBlockItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block whose height is (HEIGHT + 1) / 16 (the old metadata). Roads, sidewalks and grass kerbs.
 * Rendering (slopes towards higher neighbours, paint, connected kerb overlays) lives in client.SurfaceModel.
 */
public abstract class HeightBlock extends Block {

    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 0, 15);

    /** Which neighbours this block slopes / connects to. */
    public enum Family { ROAD, SIDEWALK, KERB }

    private static final VoxelShape[] SHAPES = new VoxelShape[16];
    static {
        for (int i = 0; i < 16; i++)
            SHAPES[i] = Block.box(0, 0, 0, 16, i + 1, 16);
    }

    public final Family family;

    protected HeightBlock(Properties props, Family family) {
        super(props);
        this.family = family;
        registerDefaultState(stateDefinition.any().setValue(HEIGHT, 15));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(HEIGHT);
    }

    public static float height(BlockState state) {
        return (state.getValue(HEIGHT) + 1) / 16f;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(HEIGHT)];
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(HeightBlockItem.stackFor(this, state.getValue(HEIGHT)));
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return HeightBlockItem.stackFor(this, state.getValue(HEIGHT));
    }
}
