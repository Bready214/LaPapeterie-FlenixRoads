package co.uk.silvania.roads.client;

import co.uk.silvania.roads.items.HeightBlockItem;
import co.uk.silvania.roads.network.FRNetwork;
import net.minecraft.client.Minecraft;

/** Sneak + mouse wheel with a surface block in the main hand: height +1/16 (wheel up) or -1/16 (wheel down). */
public class ScrollHandler {

    /** Returns true if the scroll was used (the caller then cancels the vanilla hotbar scroll). */
    public static boolean onScroll(double scrollDelta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !mc.player.isShiftKeyDown())
            return false;
        var stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof HeightBlockItem) || scrollDelta == 0)
            return false;
        int delta = scrollDelta > 0 ? 1 : -1;
        // Predict client side so the item updates immediately; the server applies and syncs the same change.
        FRNetwork.applyDelta(stack, delta);
        FRNetwork.toServer.accept(delta);
        return true;
    }
}
