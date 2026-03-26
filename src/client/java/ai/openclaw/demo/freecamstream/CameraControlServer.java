package ai.openclaw.demo.freecamstream;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public final class CameraControlServer implements AutoCloseable {
    private static final Gson GSON = new Gson();
    private final FreecamStreamRuntime runtime;
    private HttpServer server;
    private int port = -1;

    public CameraControlServer(FreecamStreamRuntime runtime) { this.runtime = runtime; }
    public boolean isRunning() { return server != null; }

    public synchronized void start(int port) {
        if (server != null && this.port == port) return;
        stop();
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
            s.createContext("/state", this::handleState);
            s.createContext("/config", this::handleConfig);
            s.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            s.start();
            server = s;
            this.port = port;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public synchronized void stop() { if (server != null) server.stop(0); server = null; }

    private void handleState(HttpExchange exchange) throws IOException {
        JsonObject root = new JsonObject();
        root.add("config", runtime.config().copy().toJson());
        root.addProperty("frameSequence", runtime.lastFrameSequence());
        root.addProperty("capturing", runtime.isCapturing());
        root.addProperty("videoClientConnected", runtime.hasVideoClient());
        sendJson(exchange, 200, root);
    }

    private void handleConfig(HttpExchange exchange) throws IOException {
        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 200, runtime.config().copy().toJson());
            return;
        }
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }
        JsonObject body = JsonParser.parseReader(new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8)).getAsJsonObject();
        VirtualCameraConfig next = runtime.config().copy();
        if (body.has("enabled")) next.enabled = body.get("enabled").getAsBoolean();
        if (body.has("streamEnabled")) next.streamEnabled = body.get("streamEnabled").getAsBoolean();
        if (body.has("lookAtPlayer")) next.lookAtPlayer = body.get("lookAtPlayer").getAsBoolean();
        if (body.has("dx")) next.dx = body.get("dx").getAsDouble();
        if (body.has("dy")) next.dy = body.get("dy").getAsDouble();
        if (body.has("dz")) next.dz = body.get("dz").getAsDouble();
        if (body.has("yaw")) next.yaw = body.get("yaw").getAsFloat();
        if (body.has("pitch")) next.pitch = body.get("pitch").getAsFloat();
        if (body.has("fps")) next.fps = body.get("fps").getAsInt();
        if (body.has("controlPort")) next.controlPort = body.get("controlPort").getAsInt();
        if (body.has("videoPort")) next.videoPort = body.get("videoPort").getAsInt();
        runtime.applyConfig(next);
        sendJson(exchange, 200, runtime.config().copy().toJson());
    }

    private void sendJson(HttpExchange exchange, int code, JsonObject body) throws IOException {
        byte[] bytes = GSON.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    @Override
    public void close() { stop(); }
}
