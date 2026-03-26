package ai.openclaw.demo.freecamstream;

public record FramePacket(long sequence, long timestampNanos, int width, int height, byte[] rgba) {}
