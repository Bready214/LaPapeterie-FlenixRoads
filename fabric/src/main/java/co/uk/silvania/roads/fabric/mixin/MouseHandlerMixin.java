package co.uk.silvania.roads.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import co.uk.silvania.roads.client.ScrollHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;

/** Sneak + mouse wheel (Forge: InputEvent.MouseScrollingEvent). */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void flenixroads$onScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (window != mc.getWindow().getWindow())
            return;
        double delta = (mc.options.discreteMouseScroll().get() ? Math.signum(yOffset) : yOffset)
            * mc.options.mouseWheelSensitivity().get();
        if (ScrollHandler.onScroll(delta))
            ci.cancel();
    }
}
