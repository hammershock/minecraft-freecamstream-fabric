package ai.openclaw.demo.freecamstream;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class CameraMath {
    private CameraMath() {}

    public static Pose computePose(Vec3 playerPos, VirtualCameraConfig config) {
        Vec3 cameraPos = playerPos.add(config.dx, config.dy, config.dz);
        if (config.lookAtPlayer) {
            Vec3 delta = playerPos.subtract(cameraPos);
            double horiz = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
            float yaw = (float) (Mth.atan2(delta.z, delta.x) * (180.0 / Math.PI)) - 90.0f;
            float pitch = (float) (-(Mth.atan2(delta.y, horiz) * (180.0 / Math.PI)));
            return new Pose(cameraPos, yaw, pitch);
        }
        return new Pose(cameraPos, config.yaw, config.pitch);
    }

    public record Pose(Vec3 position, float yaw, float pitch) {}
}
