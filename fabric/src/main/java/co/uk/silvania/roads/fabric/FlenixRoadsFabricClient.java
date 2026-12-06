package co.uk.silvania.roads.fabric;

import java.util.Map;

import co.uk.silvania.roads.FlenixRoads;
import co.uk.silvania.roads.blocks.HeightBlock;
import co.uk.silvania.roads.client.ClientSetup;
import co.uk.silvania.roads.network.FRNetwork;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public class FlenixRoadsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FRNetwork.toServer = delta -> {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            buf.writeByte(delta);
            ClientPlayNetworking.send(FRNetwork.CHANNEL, buf);
        };

        // Même couche que sous Forge (cutout mipped) ; elle sert aussi au rendu des objets.
        for (HeightBlock b : ClientSetup.surfaceBlocks())
            BlockRenderLayerMap.INSTANCE.putBlock(b, RenderType.cutoutMipped());
        FlenixRoads.PAINTS.values().forEach(p -> BlockRenderLayerMap.INSTANCE.putBlock(p.get(), RenderType.cutout()));

        ColorProviderRegistry.BLOCK.register(ClientSetup.GRASS_BLOCK_COLOR, ClientSetup.grassBlocks());
        ColorProviderRegistry.ITEM.register(ClientSetup.GRASS_ITEM_COLOR, ClientSetup.grassBlocks());

        // Appelé à chaque rechargement des modèles : la table (et les caches) sont refaits à chaque fois.
        ModelLoadingPlugin.register(ctx -> {
            Map<ResourceLocation, BakedModel> replaced = ClientSetup.replacements(FabricSurfaceModel::new);
            ctx.modifyModelAfterBake().register((model, context) -> {
                BakedModel r = replaced.get(context.id());
                return r != null ? r : model;
            });
        });
    }
}
