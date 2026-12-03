package co.uk.silvania.roads.network;

import java.util.function.Supplier;

import co.uk.silvania.roads.FlenixRoads;
import co.uk.silvania.roads.items.HeightBlockItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** Sneak + mouse wheel: changes the height (1/16 to 16/16) of the surface block held in the main hand. */
public class FRNetwork {

    private static final String VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(FlenixRoads.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.messageBuilder(ChangeHeight.class, 0, NetworkDirection.PLAY_TO_SERVER)
            .encoder(ChangeHeight::encode)
            .decoder(ChangeHeight::decode)
            .consumerMainThread(ChangeHeight::handle)
            .add();
    }

    /** Applies a height change to a held stack; returns the new height (0-15) or -1 if not a height item. */
    public static int applyDelta(ItemStack stack, int delta) {
        if (!(stack.getItem() instanceof HeightBlockItem))
            return -1;
        int h = Math.max(0, Math.min(15, HeightBlockItem.heightOf(stack) + Integer.signum(delta)));
        HeightBlockItem.setHeight(stack, h);
        return h;
    }

    public record ChangeHeight(int delta) {
        void encode(FriendlyByteBuf buf) {
            buf.writeByte(delta);
        }

        static ChangeHeight decode(FriendlyByteBuf buf) {
            return new ChangeHeight(buf.readByte());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player == null)
                return;
            int h = applyDelta(player.getMainHandItem(), delta);
            if (h >= 0)
                player.displayClientMessage(Component.translatable("message.flenixroads.height", h + 1), true);
        }
    }
}
