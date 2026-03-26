package ai.openclaw.demo.freecamstream;

import ai.openclaw.demo.freecamstream.mixin.MinecraftAccessor;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public final class FreecamStreamRuntime {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static FreecamStreamRuntime INSTANCE;
    public static synchronized FreecamStreamRuntime get() {
        if (INSTANCE == null) INSTANCE = new FreecamStreamRuntime();
        return INSTANCE;
    }

    private final VirtualCameraConfig config = new VirtualCameraConfig();
    private final LatestFrameQueue queue = new LatestFrameQueue();
    private final CameraFrameStreamer frameStreamer = new CameraFrameStreamer(queue);
    private final CameraControlServer controlServer = new CameraControlServer(this);
    private final AtomicBoolean capturing = new AtomicBoolean(false);
    private final AtomicLong frameSequence = new AtomicLong();

    private long nextFrameAtNanos;
    private TextureTarget offscreenTarget;
    private GpuBuffer stagingBuffer;
    private int stagingWidth;
    private int stagingHeight;
    private FreecamCaptureEntity captureEntity;

    private FreecamStreamRuntime() {}

    public VirtualCameraConfig config() { return config; }
    public long lastFrameSequence() { return frameSequence.get(); }
    public boolean isCapturing() { return capturing.get(); }
    public boolean hasVideoClient() { return frameStreamer.hasClientConnection(); }

    public void initialize() {
        VirtualCameraConfig loaded = loadConfigFromDisk();
        applyConfig(loaded != null ? loaded : config.copy());
    }

    public synchronized void applyConfig(VirtualCameraConfig next) {
        next.clamp();
        boolean restartControl = next.controlPort != config.controlPort;
        boolean restartVideo = next.videoPort != config.videoPort || next.streamEnabled != config.streamEnabled;
        config.enabled = next.enabled;
        config.streamEnabled = next.streamEnabled;
        config.lookAtPlayer = next.lookAtPlayer;
        config.dx = next.dx;
        config.dy = next.dy;
        config.dz = next.dz;
        config.yaw = next.yaw;
        config.pitch = next.pitch;
        config.fps = next.fps;
        config.controlPort = next.controlPort;
        config.videoPort = next.videoPort;
        if (restartControl || !controlServer.isRunning()) controlServer.start(config.controlPort);
        if (config.streamEnabled) {
            if (restartVideo || !frameStreamer.isRunning()) frameStreamer.start(config.videoPort);
        } else {
            frameStreamer.stop();
        }
        saveConfigToDisk();
    }

    public boolean shouldScheduleFrame() {
        if (!config.enabled || !config.streamEnabled || !frameStreamer.hasClientConnection()) return false;
        long now = System.nanoTime();
        if (now < nextFrameAtNanos) return false;
        nextFrameAtNanos = now + (1_000_000_000L / Math.max(1, config.fps));
        return true;
    }

    public void captureFrame(GameRenderer gameRenderer, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (!capturing.compareAndSet(false, true)) return;
        try {
            ensureCaptureEntity(mc);
            updateCaptureEntityPose(mc, deltaTracker.getGameTimeDeltaPartialTick(true));
            ensureOffscreenTarget(mc);
            ensureStagingBuffer(mc.getMainRenderTarget().width, mc.getMainRenderTarget().height);

            Entity oldCameraEntity = mc.getCameraEntity();
            MinecraftAccessor accessor = (MinecraftAccessor) mc;
            var oldMainTarget = accessor.freecamstream$getMainRenderTarget();
            var oldColor = RenderSystem.outputColorTextureOverride;
            var oldDepth = RenderSystem.outputDepthTextureOverride;
            boolean oldSmartCull = mc.smartCull;
            boolean oldHideGui = mc.options.hideGui;

            accessor.freecamstream$setMainRenderTarget(offscreenTarget);
            RenderSystem.outputColorTextureOverride = offscreenTarget.getColorTextureView();
            RenderSystem.outputDepthTextureOverride = offscreenTarget.getDepthTextureView();
            mc.smartCull = false;
            mc.options.hideGui = true;
            mc.setCameraEntity(captureEntity);
            try {
                gameRenderer.render(deltaTracker, true);
                readback(offscreenTarget.width, offscreenTarget.height);
            } finally {
                mc.setCameraEntity(oldCameraEntity);
                mc.options.hideGui = oldHideGui;
                mc.smartCull = oldSmartCull;
                accessor.freecamstream$setMainRenderTarget(oldMainTarget);
                RenderSystem.outputColorTextureOverride = oldColor;
                RenderSystem.outputDepthTextureOverride = oldDepth;
            }
        } finally {
            capturing.set(false);
        }
    }

    private void ensureCaptureEntity(Minecraft mc) {
        if (captureEntity != null && captureEntity.level() == mc.level) return;
        if (captureEntity != null) captureEntity.despawn();
        captureEntity = new FreecamCaptureEntity(-1420);
        captureEntity.copyPosition(mc.player);
        captureEntity.spawn();
    }

    private void updateCaptureEntityPose(Minecraft mc, float partial) {
        var pose = CameraMath.computePose(mc.player.getEyePosition(partial), config);
        captureEntity.setPose(mc.player.getPose());
        captureEntity.snapTo(pose.position().x, pose.position().y, pose.position().z, pose.yaw(), pose.pitch());
        captureEntity.setYHeadRot(pose.yaw());
        captureEntity.setYBodyRot(pose.yaw());
    }

    private void ensureOffscreenTarget(Minecraft mc) {
        var src = mc.getMainRenderTarget();
        if (offscreenTarget == null) {
            offscreenTarget = new TextureTarget("freecamstream-offscreen", src.width, src.height, true);
            return;
        }
        if (offscreenTarget.width != src.width || offscreenTarget.height != src.height) {
            offscreenTarget.resize(src.width, src.height);
        }
    }

    private void ensureStagingBuffer(int width, int height) {
        if (stagingBuffer != null && stagingWidth == width && stagingHeight == height) return;
        if (stagingBuffer != null) stagingBuffer.close();
        stagingWidth = width;
        stagingHeight = height;
        stagingBuffer = RenderSystem.getDevice().createBuffer(() -> "freecamstream-staging", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ, width * height * 4);
    }

    private void readback(int width, int height) {
        int bytes = width * height * 4;
        try {
            CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();
            enc.copyTextureToBuffer(offscreenTarget.getColorTexture(), stagingBuffer, 0L, () -> {}, 0);
            byte[] raw = new byte[bytes];
            try (GpuBuffer.MappedView mapped = enc.mapBuffer(stagingBuffer, true, false)) {
                mapped.data().rewind();
                mapped.data().get(raw);
            }
            queue.offerLatest(new FramePacket(frameSequence.incrementAndGet(), System.nanoTime(), width, height, convertBgraToRgbaFlipped(raw, width, height)));
        } catch (Exception ignored) {
        }
    }

    private byte[] convertBgraToRgbaFlipped(byte[] bgra, int width, int height) {
        byte[] rgba = new byte[bgra.length];
        int rowBytes = width * 4;
        for (int y = 0; y < height; y++) {
            int srcOff = y * rowBytes;
            int dstOff = (height - 1 - y) * rowBytes;
            for (int x = 0; x < width; x++) {
                int s = srcOff + x * 4;
                int d = dstOff + x * 4;
                rgba[d] = bgra[s + 2];
                rgba[d + 1] = bgra[s + 1];
                rgba[d + 2] = bgra[s];
                rgba[d + 3] = bgra[s + 3];
            }
        }
        return rgba;
    }

    private Path configPath() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("freecamstream.json");
    }

    private VirtualCameraConfig loadConfigFromDisk() {
        Path path = configPath();
        if (!Files.exists(path)) return null;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
            VirtualCameraConfig c = config.copy();
            if (obj.has("enabled")) c.enabled = obj.get("enabled").getAsBoolean();
            if (obj.has("streamEnabled")) c.streamEnabled = obj.get("streamEnabled").getAsBoolean();
            if (obj.has("lookAtPlayer")) c.lookAtPlayer = obj.get("lookAtPlayer").getAsBoolean();
            if (obj.has("dx")) c.dx = obj.get("dx").getAsDouble();
            if (obj.has("dy")) c.dy = obj.get("dy").getAsDouble();
            if (obj.has("dz")) c.dz = obj.get("dz").getAsDouble();
            if (obj.has("yaw")) c.yaw = obj.get("yaw").getAsFloat();
            if (obj.has("pitch")) c.pitch = obj.get("pitch").getAsFloat();
            if (obj.has("fps")) c.fps = obj.get("fps").getAsInt();
            if (obj.has("controlPort")) c.controlPort = obj.get("controlPort").getAsInt();
            if (obj.has("videoPort")) c.videoPort = obj.get("videoPort").getAsInt();
            c.clamp();
            return c;
        } catch (Exception e) {
            return null;
        }
    }

    private void saveConfigToDisk() {
        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(config.copy().toJson(), writer);
            }
        } catch (IOException ignored) {}
    }
}
