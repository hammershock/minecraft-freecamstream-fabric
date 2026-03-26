package ai.openclaw.demo.freecamstream;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.ServerLinks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collections;
import java.util.UUID;

public final class FreecamCaptureEntity extends LocalPlayer {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ClientPacketListener NETWORK_HANDLER = new ClientPacketListener(
            MC,
            new net.minecraft.network.Connection(PacketFlow.CLIENTBOUND),
            new CommonListenerCookie(
                    new LevelLoadTracker(),
                    new GameProfile(UUID.randomUUID(), "FreecamCapture"),
                    MC.getTelemetryManager().createWorldSessionManager(false, null, null),
                    MC.player.registryAccess().freeze(),
                    FeatureFlagSet.of(),
                    null,
                    null,
                    null,
                    Collections.emptyMap(),
                    null,
                    Collections.emptyMap(),
                    ServerLinks.EMPTY,
                    Collections.emptyMap(),
                    false)) {
        @Override public void send(Packet<?> packet) {}
    };

    public FreecamCaptureEntity(int id) {
        super(MC, MC.level, NETWORK_HANDLER, MC.player.getStats(), MC.player.getRecipeBook(), Input.EMPTY, false);
        setId(id);
        setPose(MC.player.getPose());
        getAbilities().flying = true;
        input = new KeyboardInput(MC.options);
        noPhysics = true;
    }

    public void copyPosition(Entity entity) {
        snapTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
        if (entity instanceof LocalPlayer player) {
            super.setPose(player.getPose());
        }
        xBob = getXRot();
        yBob = getYRot();
        xBobO = xBob;
        yBobO = yBob;
    }

    public void spawn() { ((ClientLevel) level()).addEntity(this); }
    public void despawn() { ((ClientLevel) level()).removeEntity(getId(), RemovalReason.DISCARDED); }

    @Override protected void checkFallDamage(double heightDifference, boolean onGround, BlockState landedState, net.minecraft.core.BlockPos landedPosition) {}
    @Override public boolean onClimbable() { return false; }
    @Override public boolean isInWater() { return false; }
    @Override public boolean isMovingSlowly() { return false; }
    @Override public void setPose(Pose pose) { super.setPose(pose == null ? Pose.STANDING : pose); }
}
