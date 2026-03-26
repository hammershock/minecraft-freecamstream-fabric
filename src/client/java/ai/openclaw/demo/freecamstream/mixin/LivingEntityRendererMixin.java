package ai.openclaw.demo.freecamstream.mixin;

import ai.openclaw.demo.freecamstream.FreecamStreamRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void freecamstream$forceLocalPlayerVisibleDuringCapture(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        if (FreecamStreamRuntime.get().isCapturing() && entity == Minecraft.getInstance().player) {
            state.isInvisibleToPlayer = false;
        }
    }
}
