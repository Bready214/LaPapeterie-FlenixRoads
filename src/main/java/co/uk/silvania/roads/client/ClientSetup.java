package co.uk.silvania.roads.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import co.uk.silvania.roads.FlenixRoads;
import co.uk.silvania.roads.blocks.HeightBlock;
import co.uk.silvania.roads.blocks.PaintBlock;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Réglages client communs ; Forge et Fabric les branchent sur leurs propres événements. */
public class ClientSetup {

    static ModelResourceLocation inventory(Block block) {
        return new ModelResourceLocation(BuiltInRegistries.BLOCK.getKey(block), "inventory");
    }

    /** Every block drawn by a SurfaceModel. */
    public static List<HeightBlock> surfaceBlocks() {
        List<HeightBlock> out = new ArrayList<>();
        FlenixRoads.ROADS.values().forEach(r -> out.add(r.get()));
        FlenixRoads.MC_SURFACES.values().forEach(r -> out.add(r.get()));
        FlenixRoads.SIDEWALKS.values().forEach(r -> out.add(r.get()));
        out.add(FlenixRoads.SIDEWALK_GRASS.get());
        return out;
    }

    /**
     * Model replacements: every state and the inventory model of each surface block, plus paint items.
     * surfaceModel builds the loader's own SurfaceModel subclass.
     */
    public static Map<ResourceLocation, BakedModel> replacements(Function<HeightBlock, BakedModel> surfaceModel) {
        SurfaceModel.clearCaches();
        Map<ResourceLocation, BakedModel> models = new java.util.HashMap<>();
        for (HeightBlock block : surfaceBlocks()) {
            BakedModel model = surfaceModel.apply(block);
            for (BlockState state : block.getStateDefinition().getPossibleStates())
                models.put(BlockModelShaper.stateToModelLocation(state), model);
            models.put(inventory(block), model);
        }
        for (var r : FlenixRoads.PAINTS.values()) {
            PaintBlock paint = r.get();
            models.put(inventory(paint), new SurfaceModel.PaintItemModel(paint));
        }
        return models;
    }

    /** Blocks tinted with the grass colour (tint index 0). */
    public static Block[] grassBlocks() {
        return new Block[] {FlenixRoads.ROADS.get("road_block_grass").get(), FlenixRoads.SIDEWALK_GRASS.get()};
    }

    public static final BlockColor GRASS_BLOCK_COLOR = (state, level, pos, tint) -> {
        if (tint != 0)
            return -1;
        return level != null && pos != null ? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor();
    };

    public static final ItemColor GRASS_ITEM_COLOR = (stack, tint) -> tint == 0 ? GrassColor.get(0.5, 1.0) : -1;
}
