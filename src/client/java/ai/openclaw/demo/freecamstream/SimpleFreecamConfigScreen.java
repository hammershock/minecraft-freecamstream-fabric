package ai.openclaw.demo.freecamstream;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SimpleFreecamConfigScreen extends Screen {
    private static final int BG_COLOR = 0xC0101010;

    private final Screen parent;

    private CycleButton<Boolean> enabledButton;
    private CycleButton<Boolean> streamButton;
    private CycleButton<Boolean> lookAtButton;
    private EditBox dxBox;
    private EditBox dyBox;
    private EditBox dzBox;
    private EditBox fpsBox;
    private EditBox yawBox;
    private EditBox pitchBox;
    private EditBox controlPortBox;
    private EditBox videoPortBox;

    public SimpleFreecamConfigScreen(Screen parent) {
        super(Component.literal("Freecam Stream 设置"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        VirtualCameraConfig cfg = FreecamStreamRuntime.get().config().copy();

        int left = this.width / 2 - 150;
        int labelX = left;
        int inputX = left + 132;
        int top = 28;
        int row = 18;
        int labelW = 124;
        int inputW = 168;

        enabledButton = addRenderableWidget(CycleButton.onOffBuilder(cfg.enabled)
                .create(left, top, 145, 20, Component.literal("第二相机"), (b, v) -> {}));
        streamButton = addRenderableWidget(CycleButton.onOffBuilder(cfg.streamEnabled)
                .create(left + 155, top, 145, 20, Component.literal("视频推流"), (b, v) -> {}));
        lookAtButton = addRenderableWidget(CycleButton.onOffBuilder(cfg.lookAtPlayer)
                .create(left, top + 22, 300, 20, Component.literal("自动朝向玩家"), (b, v) -> {}));

        label(labelX, top + 50 + row * 0, labelW, "dx 左右偏移");
        label(labelX, top + 50 + row * 1, labelW, "dy 上下偏移");
        label(labelX, top + 50 + row * 2, labelW, "dz 前后偏移");
        label(labelX, top + 50 + row * 3, labelW, "FPS 推流帧率");
        label(labelX, top + 50 + row * 4, labelW, "yaw 水平朝向");
        label(labelX, top + 50 + row * 5, labelW, "pitch 俯仰角");
        label(labelX, top + 50 + row * 6, labelW, "control 控制端口");
        label(labelX, top + 50 + row * 7, labelW, "video 视频端口");

        dxBox = box(inputX, top + 50 + row * 0, inputW, Double.toString(cfg.dx));
        dyBox = box(inputX, top + 50 + row * 1, inputW, Double.toString(cfg.dy));
        dzBox = box(inputX, top + 50 + row * 2, inputW, Double.toString(cfg.dz));
        fpsBox = box(inputX, top + 50 + row * 3, inputW, Integer.toString(cfg.fps));
        yawBox = box(inputX, top + 50 + row * 4, inputW, Float.toString(cfg.yaw));
        pitchBox = box(inputX, top + 50 + row * 5, inputW, Float.toString(cfg.pitch));
        controlPortBox = box(inputX, top + 50 + row * 6, inputW, Integer.toString(cfg.controlPort));
        videoPortBox = box(inputX, top + 50 + row * 7, inputW, Integer.toString(cfg.videoPort));

        addRenderableWidget(Button.builder(Component.literal("保存"), b -> saveAndClose())
                .bounds(left, this.height - 24, 145, 20)
                .build());
        addRenderableWidget(Button.builder(Component.literal("取消"), b -> onClose())
                .bounds(left + 155, this.height - 24, 145, 20)
                .build());
    }

    private void label(int x, int y, int width, String text) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> {})
                .bounds(x, y, width, 16)
                .build());
    }

    private EditBox box(int x, int y, int width, String value) {
        EditBox b = new EditBox(this.font, x, y, width, 16, Component.empty());
        b.setValue(value);
        addRenderableWidget(b);
        return b;
    }

    private void saveAndClose() {
        VirtualCameraConfig cfg = FreecamStreamRuntime.get().config().copy();
        cfg.enabled = enabledButton.getValue();
        cfg.streamEnabled = streamButton.getValue();
        cfg.lookAtPlayer = lookAtButton.getValue();
        cfg.dx = parse(dxBox.getValue(), cfg.dx);
        cfg.dy = parse(dyBox.getValue(), cfg.dy);
        cfg.dz = parse(dzBox.getValue(), cfg.dz);
        cfg.fps = (int) parse(fpsBox.getValue(), cfg.fps);
        cfg.yaw = (float) parse(yawBox.getValue(), cfg.yaw);
        cfg.pitch = (float) parse(pitchBox.getValue(), cfg.pitch);
        cfg.controlPort = (int) parse(controlPortBox.getValue(), cfg.controlPort);
        cfg.videoPort = (int) parse(videoPortBox.getValue(), cfg.videoPort);
        FreecamStreamRuntime.get().applyConfig(cfg);
        onClose();
    }

    private double parse(String text, double fallback) {
        try {
            return Double.parseDouble(text);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, BG_COLOR);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);
    }
}
