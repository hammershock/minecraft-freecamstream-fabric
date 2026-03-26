package ai.openclaw.demo.freecamstream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.atomic.AtomicBoolean;

public final class CameraFrameStreamer implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger("freecamstream-stream");
    private static final int MAGIC = 0x43414D31;

    private final LatestFrameQueue queue;
    private volatile boolean running;
    private volatile int port;
    private final AtomicBoolean clientConnected = new AtomicBoolean(false);
    private Thread acceptThread;
    private ServerSocket serverSocket;

    public CameraFrameStreamer(LatestFrameQueue queue) {
        this.queue = queue;
    }

    public synchronized void start(int port) {
        if (running && this.port == port) return;
        stop();
        this.port = port;
        this.running = true;
        this.acceptThread = Thread.ofVirtual().name("freecamstream-video-server").start(this::runServer);
    }

    public synchronized void stop() {
        running = false;
        clientConnected.set(false);
        if (serverSocket != null) try { serverSocket.close(); } catch (IOException ignored) {}
        serverSocket = null;
        if (acceptThread != null) acceptThread.interrupt();
        acceptThread = null;
    }

    public boolean isRunning() { return running; }
    public boolean hasClientConnection() { return clientConnected.get(); }

    private void runServer() {
        try (ServerSocket server = new ServerSocket(port, 1, InetAddress.getByName("127.0.0.1"))) {
            serverSocket = server;
            LOGGER.info("Freecam stream raw frame server listening on 127.0.0.1:{}", port);
            while (running) {
                try (Socket socket = server.accept()) {
                    socket.setTcpNoDelay(true);
                    clientConnected.set(true);
                    streamFrames(socket);
                } catch (SocketException e) {
                    if (running) LOGGER.warn("Video socket error", e);
                } finally {
                    clientConnected.set(false);
                }
            }
        } catch (IOException e) {
            if (running) LOGGER.error("Failed to start video server on {}", port, e);
        } finally {
            serverSocket = null;
        }
    }

    private void streamFrames(Socket socket) throws IOException {
        DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        while (running && !socket.isClosed()) {
            FramePacket frame;
            try {
                frame = queue.poll(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            if (frame == null) continue;
            out.writeInt(MAGIC);
            out.writeLong(frame.sequence());
            out.writeLong(frame.timestampNanos());
            out.writeInt(frame.width());
            out.writeInt(frame.height());
            out.writeInt(frame.rgba().length);
            out.write(frame.rgba());
            out.flush();
        }
    }

    @Override
    public void close() { stop(); }
}
