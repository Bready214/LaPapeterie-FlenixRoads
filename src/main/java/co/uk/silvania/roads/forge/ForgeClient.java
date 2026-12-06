package co.uk.silvania.roads.forge;

import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import co.uk.silvania.roads.blocks.HeightBlock;
import co.uk.silvania.roads.client.ClientSetup;
import co.uk.silvania.roads.client.ScrollHandler;
import co.uk.silvania.roads.client.SurfaceModel;
import co.uk.silvania.roads.network.FRNetwork;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.IDynamicBakedModel;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public class ForgeClient {

    static void init(IEventBus bus) {
        FRNetwork.toServer = delta -> FlenixRoadsForge.CHANNEL.sendToServer(new FlenixRoadsForge.ChangeHeight(delta));
        bus.addListener((ModelEvent.ModifyBakingResult e) -> e.getModels().putAll(ClientSetup.replacements(Model::new)));
        bus.addListener((ModelEvent.BakingCompleted e) -> SurfaceModel.clearCaches());
        bus.addListener((RegisterColorHandlersEvent.Block e) -> e.register(ClientSetup.GRASS_BLOCK_COLOR, ClientSetup.grassBlocks()));
        bus.addListener((RegisterColorHandlersEvent.Item e) -> e.register(ClientSetup.GRASS_ITEM_COLOR, ClientSetup.grassBlocks()));
        MinecraftForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent e) -> {
            if (ScrollHandler.onScroll(e.getScrollDelta()))
                e.setCanceled(true);
        });
    }

    /** SurfaceModel fed with the world surface through Forge ModelData. */
    static class Model extends SurfaceModel implements IDynamicBakedModel {
        static final ModelProperty<Surface> SURFACE = new ModelProperty<>();
        static final ChunkRenderTypeSet CUTOUT = ChunkRenderTypeSet.of(RenderType.cutoutMipped());

        Model(HeightBlock block) {
            super(block);
        }

        @Override
        public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter level, @NotNull BlockPos pos,
            @NotNull BlockState state, @NotNull ModelData modelData)
        {
            return ModelData.builder().with(SURFACE, worldSurface(level, pos, state)).build();
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
            @NotNull RandomSource rand, @NotNull ModelData data, @Nullable RenderType renderType)
        {
            return quads(state, side, data.get(SURFACE));
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
            return quads(state, side, null);
        }

        @Override
        public @NotNull ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand,
            @NotNull ModelData data)
        {
            return CUTOUT;
        }
    }
}
