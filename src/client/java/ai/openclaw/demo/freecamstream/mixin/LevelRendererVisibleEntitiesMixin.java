package ai.openclaw.demo.freecamstream.mixin;

import ai.openclaw.demo.freecamstream.FreecamStreamRuntime;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererVisibleEntitiesMixin {
    @Shadow
    protected abstract EntityRenderState extractEntity(Entity entity, float partialTick);

    @Inject(method = "extractVisibleEntities", at = @At("RETURN"))
    private void freecamstream$addLocalPlayerDuringCapture(
            Camera camera,
            Frustum frustum,
            DeltaTracker deltaTracker,
            LevelRenderState renderState,
            CallbackInfo ci) {
        if (!FreecamStreamRuntime.get().isCapturing()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);

        EntityRenderState entityRenderState = this.extractEntity(mc.player, partialTick);
        renderState.entityRenderStates.add(entityRenderState);
    }
}
