package co.uk.silvania.roads.client;

import java.util.Map;

import co.uk.silvania.roads.FlenixRoads;
import co.uk.silvania.roads.blocks.HeightBlock;
import co.uk.silvania.roads.blocks.PaintBlock;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ClientSetup {

    public static void init(IEventBus bus) {
        bus.addListener(ClientSetup::modifyBakingResult);
        bus.addListener(ClientSetup::bakingCompleted);
        bus.addListener(ClientSetup::blockColors);
        bus.addListener(ClientSetup::itemColors);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ScrollHandler::onScroll);
    }

    static ModelResourceLocation inventory(Block block) {
        return new ModelResourceLocation(ForgeRegistries.BLOCKS.getKey(block), "inventory");
    }

    static void surface(Map<net.minecraft.resources.ResourceLocation, BakedModel> models, HeightBlock block) {
        SurfaceModel model = new SurfaceModel(block);
        for (BlockState state : block.getStateDefinition().getPossibleStates())
            models.put(BlockModelShaper.stateToModelLocation(state), model);
        models.put(inventory(block), model);
    }

    static void modifyBakingResult(ModelEvent.ModifyBakingResult e) {
        var models = e.getModels();
        FlenixRoads.ROADS.values().forEach(r -> surface(models, r.get()));
        FlenixRoads.MC_SURFACES.values().forEach(r -> surface(models, r.get()));
        FlenixRoads.SIDEWALKS.values().forEach(r -> surface(models, r.get()));
        surface(models, FlenixRoads.SIDEWALK_GRASS.get());
        for (RegistryObject<PaintBlock> r : FlenixRoads.PAINTS.values())
            models.put(inventory(r.get()), new SurfaceModel.PaintItemModel(r.get()));
        SurfaceModel.clearCaches();
    }

    static void bakingCompleted(ModelEvent.BakingCompleted e) {
        SurfaceModel.clearCaches();
    }

    static void blockColors(RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, tint) -> {
            if (tint != 0)
                return -1;
            return level != null && pos != null ? BiomeColors.getAverageGrassColor(level, pos)
                : GrassColor.getDefaultColor();
        }, FlenixRoads.ROADS.get("road_block_grass").get(), FlenixRoads.SIDEWALK_GRASS.get());
    }

    static void itemColors(RegisterColorHandlersEvent.Item e) {
        e.register((stack, tint) -> tint == 0 ? GrassColor.get(0.5, 1.0) : -1,
            FlenixRoads.ROADS.get("road_block_grass").get(), FlenixRoads.SIDEWALK_GRASS.get());
    }
}
