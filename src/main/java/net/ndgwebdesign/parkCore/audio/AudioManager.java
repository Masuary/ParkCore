package net.ndgwebdesign.parkCore.audio;

import net.ndgwebdesign.parkCore.ParkCore;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AudioManager {

    private static final Map<UUID, String> tokens = new ConcurrentHashMap<>();
    private static final Map<UUID, String> activeRegions = new ConcurrentHashMap<>();
    private static final Set<String> YOUTUBE_HOSTS = Set.of(
            "youtube.com",
            "www.youtube.com",
            "m.youtube.com",
            "youtu.be"
    );
    private static final AtomicBoolean audioServerDown = new AtomicBoolean(false);

    private static volatile HttpClient httpClient;
    private static volatile int configuredConnectTimeoutMs = -1;

    private AudioManager() {
    }

    public static String getToken(UUID uuid) {
        return tokens.computeIfAbsent(uuid, u -> UUID.randomUUID().toString());
    }

    public static String getClientUrl(UUID uuid) {
        return getWebBaseUrl() + "?token=" + URLEncoder.encode(getToken(uuid), StandardCharsets.UTF_8);
    }

    public static String getWebBaseUrl() {
        String base = ParkCore.getInstance().getConfig().getString("audio.web_url", "http://localhost:3000");
        if (base == null || base.isBlank()) {
            base = "http://localhost:3000";
        }
        if (!base.endsWith("/")) {
            base += "/";
        }
        return base;
    }

    private static String getApiKey() {
        String key = ParkCore.getInstance().getConfig().getString("audio.api_key", "");
        return key == null ? "" : key.trim();
    }

    private static int getConnectTimeoutMs() {
        return Math.max(500, ParkCore.getInstance().getConfig().getInt("audio.connect_timeout_ms", 3000));
    }

    private static int getReadTimeoutMs() {
        return Math.max(500, ParkCore.getInstance().getConfig().getInt("audio.read_timeout_ms", 10000));
    }

    private static boolean isDebugEnabled() {
        return ParkCore.getInstance().getConfig().getBoolean("audio.debug", false);
    }

    private static HttpClient getHttpClient() {
        int timeoutMs = getConnectTimeoutMs();
        HttpClient current = httpClient;
        if (current != null && configuredConnectTimeoutMs == timeoutMs) {
            return current;
        }
        HttpClient created = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        httpClient = created;
        configuredConnectTimeoutMs = timeoutMs;
        return created;
    }

    public static boolean isAllowedAudioUrl(String audioUrl) {
        if (audioUrl == null || audioUrl.isBlank()) {
            return false;
        }
        URI uri;
        try {
            uri = URI.create(audioUrl.trim());
        } catch (IllegalArgumentException e) {
            return false;
        }

        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            return false;
        }
        String host = uri.getHost();
        if (host == null || host.isBlank() || uri.getUserInfo() != null) {
            return false;
        }

        String lowerHost = host.toLowerCase(Locale.ROOT);
        if (YOUTUBE_HOSTS.contains(lowerHost)) {
            return true;
        }

        String path = uri.getPath();
        if (path == null) {
            return false;
        }
        String lowerPath = path.toLowerCase(Locale.ROOT);
        return lowerPath.endsWith(".mp3") || lowerPath.endsWith(".ogg") || lowerPath.endsWith(".wav");
    }

    public static CompletableFuture<Boolean> sendPlayToSiteAsync(UUID uuid, String audioUrl) {
        return sendPlayToSiteAsync(uuid, audioUrl, false);
    }

    public static CompletableFuture<Boolean> sendPlayToSiteAsync(UUID uuid, String audioUrl, boolean loop) {
        String requestUrl = getWebBaseUrl() + "api/play.php?token="
                + URLEncoder.encode(getToken(uuid), StandardCharsets.UTF_8)
                + "&url=" + URLEncoder.encode(audioUrl, StandardCharsets.UTF_8)
                + "&loop=" + (loop ? "1" : "0");
        return dispatchRequestAsync("Audio dispatch", requestUrl);
    }

    public static CompletableFuture<Boolean> stopPlayAtSiteAsync(UUID uuid) {
        String token = tokens.get(uuid);
        if (token == null) {
            return CompletableFuture.completedFuture(true);
        }
        String requestUrl = getWebBaseUrl() + "api/stop.php?token="
                + URLEncoder.encode(token, StandardCharsets.UTF_8);
        return dispatchRequestAsync("Audio stop", requestUrl);
    }

    private static CompletableFuture<Boolean> dispatchRequestAsync(String action, String requestUrl) {
        ParkCore plugin = ParkCore.getInstance();
        if (plugin == null || !plugin.isEnabled()) {
            return CompletableFuture.completedFuture(false);
        }

        String apiKey = getApiKey();
        int readTimeoutMs = getReadTimeoutMs();

        HttpRequest.Builder builder;
        try {
            builder = HttpRequest.newBuilder(URI.create(requestUrl))
                    .timeout(Duration.ofMillis(readTimeoutMs))
                    .GET();
        } catch (IllegalArgumentException e) {
            logAudioFailure(action, e);
            return CompletableFuture.completedFuture(false);
        }

        if (!apiKey.isEmpty()) {
            builder.header("X-API-Key", apiKey);
        }

        return getHttpClient().sendAsync(builder.build(), HttpResponse.BodyHandlers.discarding())
                .thenApply(response -> {
                    boolean ok = response.statusCode() >= 200 && response.statusCode() < 300;
                    if (ok && audioServerDown.compareAndSet(true, false)) {
                        ParkCore active = ParkCore.getInstance();
                        if (active != null) {
                            active.getLogger().info("Audio server connection recovered.");
                        }
                    } else if (!ok) {
                        logAudioFailure(action, new IllegalStateException("HTTP " + response.statusCode()));
                    }
                    return ok;
                })
                .exceptionally(throwable -> {
                    logAudioFailure(action, throwable);
                    return false;
                });
    }

    private static void logAudioFailure(String action, Throwable exception) {
        ParkCore plugin = ParkCore.getInstance();
        if (plugin == null) {
            return;
        }
        Throwable cause = exception.getCause() != null ? exception.getCause() : exception;
        if (isDebugEnabled()) {
            plugin.getLogger().warning(action + " failed: " + cause.getMessage());
            return;
        }
        if (audioServerDown.compareAndSet(false, true)) {
            plugin.getLogger().warning("Audio server unreachable (" + action + ": " + cause.getMessage() + "). Suppressing further errors until recovery.");
        }
    }

    public static String getActiveRegion(UUID uuid) {
        return activeRegions.get(uuid);
    }

    public static void setActiveRegion(UUID uuid, String regionName) {
        activeRegions.put(uuid, regionName);
    }

    public static void clearActiveRegion(UUID uuid) {
        activeRegions.remove(uuid);
    }

    public static void handleQuit(UUID uuid) {
        String active = activeRegions.remove(uuid);
        if (active != null) {
            stopPlayAtSiteAsync(uuid);
        }
        tokens.remove(uuid);
    }

    public static void shutdown() {
        activeRegions.clear();
        tokens.clear();
        audioServerDown.set(false);
        httpClient = null;
        configuredConnectTimeoutMs = -1;
    }
}
