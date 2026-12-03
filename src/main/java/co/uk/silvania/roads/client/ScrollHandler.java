package co.uk.silvania.roads.client;

import co.uk.silvania.roads.items.HeightBlockItem;
import co.uk.silvania.roads.network.FRNetwork;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.InputEvent;

/** Sneak + mouse wheel with a surface block in the main hand: height +1/16 (wheel up) or -1/16 (wheel down). */
public class ScrollHandler {

    public static void onScroll(InputEvent.MouseScrollingEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !mc.player.isShiftKeyDown())
            return;
        var stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof HeightBlockItem) || e.getScrollDelta() == 0)
            return;
        e.setCanceled(true);
        int delta = e.getScrollDelta() > 0 ? 1 : -1;
        // Predict client side so the item updates immediately; the server applies and syncs the same change.
        FRNetwork.applyDelta(stack, delta);
        FRNetwork.CHANNEL.sendToServer(new FRNetwork.ChangeHeight(delta));
    }
}
