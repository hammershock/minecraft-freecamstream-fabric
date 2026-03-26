package ai.openclaw.demo.freecamstream.mixin;

import ai.openclaw.demo.freecamstream.FreecamStreamRuntime;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererPlayerRedirectMixin {
    @Redirect(
            method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;entity()Lnet/minecraft/world/entity/Entity;"),
            require = 0
    )
    private Entity freecamstream$redirectFocusedEntity(Camera camera) {
        if (FreecamStreamRuntime.get().isCapturing() && Minecraft.getInstance().player != null) {
            return Minecraft.getInstance().player;
        }
        return camera.entity();
    }
}
