package co.uk.silvania.roads.fabric;

import java.util.function.Supplier;

import co.uk.silvania.roads.FlenixRoads;
import co.uk.silvania.roads.network.FRNetwork;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;

/** Entrée Fabric : registres directs et réception du paquet ChangeHeight. */
public class FlenixRoadsFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        FlenixRoads.init(new FlenixRoads.Registrar() {
            @Override
            @SuppressWarnings("unchecked")
            public <T, R extends T> Supplier<R> register(ResourceKey<? extends Registry<T>> registry, String name,
                Supplier<R> factory)
            {
                Registry<T> reg = (Registry<T>) BuiltInRegistries.REGISTRY.get(registry.location());
                R obj = Registry.register(reg, new ResourceLocation(FlenixRoads.MODID, name), factory.get());
                return () -> obj;
            }

            @Override
            public CreativeModeTab.Builder tabBuilder() {
                return FabricItemGroup.builder();
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(FRNetwork.CHANNEL, (server, player, handler, buf, sender) -> {
            int delta = buf.readByte();
            server.execute(() -> FRNetwork.handleChangeHeight(player, delta));
        });
    }
}
