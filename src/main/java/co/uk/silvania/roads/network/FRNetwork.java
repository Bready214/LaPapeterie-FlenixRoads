package co.uk.silvania.roads.network;

import java.util.function.IntConsumer;

import co.uk.silvania.roads.FlenixRoads;
import co.uk.silvania.roads.items.HeightBlockItem;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Sneak + mouse wheel: changes the height (1/16 to 16/16) of the surface block held in the main hand.
 * Un seul paquet client -> serveur (un octet : +1 ou -1) ; chaque loader fournit le transport.
 */
public class FRNetwork {

    public static final String VERSION = "1";
    public static final ResourceLocation CHANNEL = new ResourceLocation(FlenixRoads.MODID, "main");

    /** Envoi du paquet ChangeHeight au serveur, branché par le loader côté client. */
    public static IntConsumer toServer = delta -> {};

    /** Applies a height change to a held stack; returns the new height (0-15) or -1 if not a height item. */
    public static int applyDelta(ItemStack stack, int delta) {
        if (!(stack.getItem() instanceof HeightBlockItem))
            return -1;
        int h = Math.max(0, Math.min(15, HeightBlockItem.heightOf(stack) + Integer.signum(delta)));
        HeightBlockItem.setHeight(stack, h);
        return h;
    }

    /** Réception côté serveur (thread principal). */
    public static void handleChangeHeight(ServerPlayer player, int delta) {
        if (player == null)
            return;
        int h = applyDelta(player.getMainHandItem(), delta);
        if (h >= 0)
            player.displayClientMessage(Component.translatable("message.flenixroads.height", h + 1), true);
    }
}
