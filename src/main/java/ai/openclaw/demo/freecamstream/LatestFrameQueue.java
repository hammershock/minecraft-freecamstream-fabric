package ai.openclaw.demo.freecamstream;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class LatestFrameQueue {
    private final ArrayBlockingQueue<FramePacket> queue = new ArrayBlockingQueue<>(1);

    public void offerLatest(FramePacket frame) {
        queue.poll();
        queue.offer(frame);
    }

    public FramePacket poll(long timeoutMillis) throws InterruptedException {
        return queue.poll(timeoutMillis, TimeUnit.MILLISECONDS);
    }
}
