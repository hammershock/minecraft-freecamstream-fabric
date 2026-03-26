package ai.openclaw.demo.freecamstream.mixin;

import ai.openclaw.demo.freecamstream.FreecamStreamRuntime;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void freecamstream$captureAtTail(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        if (!renderLevel) return;
        FreecamStreamRuntime runtime = FreecamStreamRuntime.get();
        if (runtime.isCapturing()) return;
        if (!runtime.shouldScheduleFrame()) return;
        runtime.captureFrame((GameRenderer) (Object) this, deltaTracker);
    }
}
