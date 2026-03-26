package ai.openclaw.demo.freecamstream;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SimpleFreecamConfigScreen extends Screen {
    private final Screen parent;

    private CycleButton<Boolean> enabledButton;
    private CycleButton<Boolean> streamButton;
    private CycleButton<Boolean> lookAtButton;
    private EditBox dxBox;
    private EditBox dyBox;
    private EditBox dzBox;
    private EditBox yawBox;
    private EditBox pitchBox;
    private EditBox fpsBox;
    private EditBox controlPortBox;
    private EditBox videoPortBox;

    public SimpleFreecamConfigScreen(Screen parent) {
        super(Component.literal("Freecam Stream Config"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        VirtualCameraConfig cfg = FreecamStreamRuntime.get().config().copy();
        int left = this.width / 2 - 155;
        int right = left + 160;
        int top = 34;
        int row = 22;
        int boxW = 150;

        enabledButton = addRenderableWidget(CycleButton.onOffBuilder(cfg.enabled)
                .create(left, top, boxW, 20, Component.literal("Enabled"), (b, v) -> {}));
        streamButton = addRenderableWidget(CycleButton.onOffBuilder(cfg.streamEnabled)
                .create(right, top, boxW, 20, Component.literal("Stream"), (b, v) -> {}));
        lookAtButton = addRenderableWidget(CycleButton.onOffBuilder(cfg.lookAtPlayer)
                .create(left, top + row, boxW, 20, Component.literal("Look At Player"), (b, v) -> {}));

        dxBox = box(left, top + row * 2, boxW, Double.toString(cfg.dx));
        dyBox = box(right, top + row * 2, boxW, Double.toString(cfg.dy));
        dzBox = box(left, top + row * 3, boxW, Double.toString(cfg.dz));
        fpsBox = box(right, top + row * 3, boxW, Integer.toString(cfg.fps));
        yawBox = box(left, top + row * 4, boxW, Float.toString(cfg.yaw));
        pitchBox = box(right, top + row * 4, boxW, Float.toString(cfg.pitch));
        controlPortBox = box(left, top + row * 5, boxW, Integer.toString(cfg.controlPort));
        videoPortBox = box(right, top + row * 5, boxW, Integer.toString(cfg.videoPort));

        addRenderableWidget(Button.builder(Component.literal("Save"), b -> saveAndClose())
                .bounds(left, top + row * 7, boxW, 20)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                .bounds(right, top + row * 7, boxW, 20)
                .build());
    }

    private EditBox box(int x, int y, int width, String value) {
        EditBox b = new EditBox(this.font, x, y, width, 20, Component.empty());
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
        graphics.fill(0, 0, this.width, this.height, 0xB0101010);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);

        int left = this.width / 2 - 155;
        int right = left + 160;
        int top = 34;
        int row = 22;
        int labelColor = 0xA0A0A0;

        graphics.drawString(this.font, "offset dx", left, top + row * 2 - 10, labelColor);
        graphics.drawString(this.font, "offset dy", right, top + row * 2 - 10, labelColor);
        graphics.drawString(this.font, "offset dz", left, top + row * 3 - 10, labelColor);
        graphics.drawString(this.font, "fps", right, top + row * 3 - 10, labelColor);
        graphics.drawString(this.font, "yaw (fixed mode)", left, top + row * 4 - 10, labelColor);
        graphics.drawString(this.font, "pitch (fixed mode)", right, top + row * 4 - 10, labelColor);
        graphics.drawString(this.font, "control port", left, top + row * 5 - 10, labelColor);
        graphics.drawString(this.font, "video port", right, top + row * 5 - 10, labelColor);

        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
