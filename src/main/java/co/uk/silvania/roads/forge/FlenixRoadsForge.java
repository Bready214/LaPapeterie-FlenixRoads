package co.uk.silvania.roads.forge;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import co.uk.silvania.roads.FlenixRoads;
import co.uk.silvania.roads.network.FRNetwork;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;

/** Entrée Forge : DeferredRegister, canal réseau, événements client. */
@Mod(FlenixRoads.MODID)
public class FlenixRoadsForge {

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(FRNetwork.CHANNEL,
        () -> FRNetwork.VERSION, FRNetwork.VERSION::equals, FRNetwork.VERSION::equals);

    /** Paquet ChangeHeight : un octet (+1 / -1). */
    public record ChangeHeight(int delta) {}

    public FlenixRoadsForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        Map<ResourceKey<?>, DeferredRegister<?>> registers = new HashMap<>();
        FlenixRoads.init(new FlenixRoads.Registrar() {
            @Override
            @SuppressWarnings("unchecked")
            public <T, R extends T> Supplier<R> register(ResourceKey<? extends Registry<T>> registry, String name,
                Supplier<R> factory)
            {
                DeferredRegister<T> dr = (DeferredRegister<T>) registers.computeIfAbsent(registry, k -> {
                    DeferredRegister<T> d = DeferredRegister.create(registry, FlenixRoads.MODID);
                    d.register(bus);
                    return d;
                });
                return dr.register(name, factory);
            }

            @Override
            public CreativeModeTab.Builder tabBuilder() {
                return CreativeModeTab.builder();
            }
        });

        CHANNEL.messageBuilder(ChangeHeight.class, 0, NetworkDirection.PLAY_TO_SERVER)
            .encoder((m, buf) -> buf.writeByte(m.delta()))
            .decoder((FriendlyByteBuf buf) -> new ChangeHeight(buf.readByte()))
            .consumerMainThread((m, ctx) -> FRNetwork.handleChangeHeight(ctx.get().getSender(), m.delta()))
            .add();

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ForgeClient.init(bus));
    }
}
