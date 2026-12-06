package co.uk.silvania.roads.fabric;

import java.util.function.Supplier;

import co.uk.silvania.roads.blocks.HeightBlock;
import co.uk.silvania.roads.client.SurfaceModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/** SurfaceModel fed with the world surface through the Fabric renderer API. */
public class FabricSurfaceModel extends SurfaceModel {

    public FabricSurfaceModel(HeightBlock block) {
        super(block);
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter level, BlockState state, BlockPos pos,
        Supplier<RandomSource> random, RenderContext ctx)
    {
        Surface s = worldSurface(level, pos, state);
        var emitter = ctx.getEmitter();
        for (int i = 0; i <= 6; i++) {
            Direction side = i < 6 ? Direction.from3DDataValue(i) : null;
            for (BakedQuad q : quads(state, side, s)) {
                emitter.fromVanilla(q, null, side);
                emitter.emit();
            }
        }
    }
}
