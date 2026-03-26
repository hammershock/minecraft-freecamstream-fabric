package ai.openclaw.demo.freecamstream;

import com.google.gson.JsonObject;

public final class VirtualCameraConfig {
    public volatile boolean enabled = false;
    public volatile boolean streamEnabled = true;
    public volatile boolean lookAtPlayer = true;
    public volatile double dx = 0.0;
    public volatile double dy = 2.5;
    public volatile double dz = -4.0;
    public volatile float yaw = 180.0f;
    public volatile float pitch = 15.0f;
    public volatile int fps = 20;
    public volatile int controlPort = 9011;
    public volatile int videoPort = 9012;

    public VirtualCameraConfig copy() {
        VirtualCameraConfig c = new VirtualCameraConfig();
        c.enabled = enabled;
        c.streamEnabled = streamEnabled;
        c.lookAtPlayer = lookAtPlayer;
        c.dx = dx;
        c.dy = dy;
        c.dz = dz;
        c.yaw = yaw;
        c.pitch = pitch;
        c.fps = fps;
        c.controlPort = controlPort;
        c.videoPort = videoPort;
        return c;
    }

    public void clamp() {
        fps = Math.max(1, Math.min(fps, 60));
        controlPort = Math.max(1024, Math.min(controlPort, 65535));
        videoPort = Math.max(1024, Math.min(videoPort, 65535));
    }

    public JsonObject toJson() {
        JsonObject obj = new JsonObject();
        obj.addProperty("enabled", enabled);
        obj.addProperty("streamEnabled", streamEnabled);
        obj.addProperty("lookAtPlayer", lookAtPlayer);
        obj.addProperty("dx", dx);
        obj.addProperty("dy", dy);
        obj.addProperty("dz", dz);
        obj.addProperty("yaw", yaw);
        obj.addProperty("pitch", pitch);
        obj.addProperty("fps", fps);
        obj.addProperty("controlPort", controlPort);
        obj.addProperty("videoPort", videoPort);
        return obj;
    }
}
