package net.ndgwebdesign.parkCore.api;

import com.google.gson.Gson;
import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.api.dto.AttractionDTO;
import net.ndgwebdesign.parkCore.managers.AttractionManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

public class ApiServer {

    private static final int MAX_LINE_BYTES = 4096;
    private static final Set<String> FORBIDDEN_DEFAULT_KEYS = Set.of(
            "",
            "CHANGE-ME",
            "your-api-key-here",
            "secret"
    );

    private final ParkCore plugin;
    private final String host;
    private final int port;
    private final byte[] expectedKeyBytes;
    private final int maxConnections;
    private final int socketTimeoutMs;
    private final Gson gson = new Gson();
    private final Set<Socket> activeSockets = ConcurrentHashMap.newKeySet();

    private volatile boolean running;
    private volatile ServerSocket serverSocket;
    private ExecutorService clientPool;
    private Thread acceptThread;

    public ApiServer(ParkCore plugin, String host, int port, String apiKey, int maxConnections, int socketTimeoutMs) {
        this.plugin = plugin;
        this.host = (host == null || host.isBlank()) ? "127.0.0.1" : host.trim();
        this.port = port;
        String key = apiKey == null ? "" : apiKey.trim();
        this.expectedKeyBytes = key.getBytes(StandardCharsets.UTF_8);
        this.maxConnections = Math.max(1, Math.min(maxConnections, 64));
        this.socketTimeoutMs = Math.max(500, socketTimeoutMs);
    }

    public boolean start() {
        if (running) {
            return true;
        }

        String keyString = new String(expectedKeyBytes, StandardCharsets.UTF_8);
        if (FORBIDDEN_DEFAULT_KEYS.contains(keyString)) {
            plugin.getLogger().warning("[API] Refusing to start ApiServer: configure a strong non-default 'api.key' in config.yml first.");
            return false;
        }

        try {
            InetAddress bindAddress = InetAddress.getByName(host);
            serverSocket = new ServerSocket(port, maxConnections, bindAddress);
        } catch (IOException e) {
            plugin.getLogger().severe("[API] Failed to bind " + host + ":" + port + " - " + e.getMessage());
            return false;
        }

        running = true;
        clientPool = Executors.newFixedThreadPool(maxConnections, runnable -> {
            Thread thread = new Thread(runnable, "ParkCore-ApiClient");
            thread.setDaemon(true);
            return thread;
        });

        acceptThread = new Thread(this::acceptLoop, "ParkCore-ApiServer");
        acceptThread.setDaemon(true);
        acceptThread.start();

        plugin.getLogger().info("[API] Server started on " + host + ":" + port);
        return true;
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket client = serverSocket.accept();
                if (!running) {
                    closeQuietly(client);
                    break;
                }
                try {
                    clientPool.execute(() -> handleClient(client));
                } catch (RejectedExecutionException e) {
                    closeQuietly(client);
                }
            } catch (IOException e) {
                if (running) {
                    plugin.getLogger().severe("[API] Accept error: " + e.getMessage());
                }
            }
        }
    }

    public void stop() {
        running = false;

        ServerSocket ss = serverSocket;
        serverSocket = null;
        if (ss != null && !ss.isClosed()) {
            try {
                ss.close();
            } catch (IOException e) {
                plugin.getLogger().warning("[API] Error closing server socket: " + e.getMessage());
            }
        }

        for (Socket socket : activeSockets) {
            closeQuietly(socket);
        }
        activeSockets.clear();

        if (clientPool != null) {
            clientPool.shutdownNow();
            try {
                clientPool.awaitTermination(2, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            clientPool = null;
        }

        if (acceptThread != null) {
            acceptThread.interrupt();
            acceptThread = null;
        }

        plugin.getLogger().info("[API] Server stopped.");
    }

    private void handleClient(Socket socket) {
        activeSockets.add(socket);
        try (socket;
             InputStream in = socket.getInputStream();
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            socket.setSoTimeout(socketTimeoutMs);

            String apiKey = readBoundedLine(in);
            if (apiKey == null || !MessageDigest.isEqual(apiKey.getBytes(StandardCharsets.UTF_8), expectedKeyBytes)) {
                out.println("ERROR Invalid API key");
                return;
            }

            String input = readBoundedLine(in);
            if (input == null || input.isBlank()) {
                out.println("ERROR No command");
                return;
            }

            String[] args = input.trim().split("\\s+");
            String command = args[0].toUpperCase(Locale.ROOT);

            switch (command) {
                case "PING" -> out.println("OK PONG");
                case "GET_ATTRACTIONS" -> handleGetAttractions(out);
                default -> out.println("ERROR Unknown command");
            }
        } catch (IOException e) {
            if (running) {
                plugin.getLogger().fine("[API] Client connection closed: " + e.getMessage());
            }
        } finally {
            activeSockets.remove(socket);
        }
    }

    private void handleGetAttractions(PrintWriter out) {
        List<AttractionDTO> dtoList = AttractionManager.getAllAttractions()
                .stream()
                .map(AttractionDTO::from)
                .toList();
        out.println("OK " + gson.toJson(dtoList));
    }

    private static String readBoundedLine(InputStream in) throws IOException {
        byte[] buffer = new byte[MAX_LINE_BYTES];
        int length = 0;
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') {
                break;
            }
            if (b == '\r') {
                continue;
            }
            if (length >= MAX_LINE_BYTES) {
                throw new IOException("Line length exceeded " + MAX_LINE_BYTES + " bytes");
            }
            buffer[length++] = (byte) b;
        }
        if (b == -1 && length == 0) {
            return null;
        }
        return new String(buffer, 0, length, StandardCharsets.UTF_8);
    }

    private static void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
