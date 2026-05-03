package net.ndgwebdesign.parkCore.audio;

import net.ndgwebdesign.parkCore.ParkCore;

import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.net.SocketTimeoutException;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class AudioManager {

    private static final Map<UUID, String> tokens = new ConcurrentHashMap<>();
    private static final Map<UUID, String> activeRegions = new ConcurrentHashMap<>();
    private static final String DIRECT_AUDIO_REGEX = ".*\\.(mp3|ogg|wav)(\\?.*)?$";

    public static String getToken(UUID uuid) {
        return tokens.computeIfAbsent(uuid, u -> UUID.randomUUID().toString());
    }

    public static String getWebBaseUrl() {
        String base = ParkCore.getInstance().getConfig().getString("audio.web_url", "http://localhost:3000");
        if (!base.endsWith("/")) {
            base += "/";
        }
        return base;
    }

    private static int getConnectTimeoutMs() {
        return ParkCore.getInstance().getConfig().getInt("audio.connect_timeout_ms", 3000);
    }

    private static int getReadTimeoutMs() {
        return ParkCore.getInstance().getConfig().getInt("audio.read_timeout_ms", 3000);
    }

    private static boolean isDebugEnabled() {
        return ParkCore.getInstance().getConfig().getBoolean("audio.debug", false);
    }

    private static void logAudioFailure(String action, Exception exception) {
        if (exception instanceof SocketTimeoutException) {
            if (isDebugEnabled()) {
                ParkCore.getInstance().getLogger().warning(action + " failed: timed out");
            }
            return;
        }

        ParkCore.getInstance().getLogger().warning(action + " failed: " + exception.getMessage());
    }

    public static CompletableFuture<Boolean> sendPlayToSiteAsync(UUID uuid, String audioUrl) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        ParkCore.getInstance().getServer().getScheduler().runTaskAsynchronously(ParkCore.getInstance(),
                () -> future.complete(sendPlayToSite(uuid, audioUrl)));
        return future;
    }

    public static CompletableFuture<Boolean> sendPlayToSiteAsync(UUID uuid, String audioUrl, boolean loop) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        ParkCore.getInstance().getServer().getScheduler().runTaskAsynchronously(ParkCore.getInstance(),
                () -> future.complete(sendPlayToSite(uuid, audioUrl, loop)));
        return future;
    }

    public static CompletableFuture<Boolean> stopPlayAtSiteAsync(UUID uuid) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        ParkCore.getInstance().getServer().getScheduler().runTaskAsynchronously(ParkCore.getInstance(),
                () -> future.complete(stopPlayAtSite(uuid)));
        return future;
    }

    public static boolean isAllowedAudioUrl(String audioUrl) {
        String lowered = audioUrl.toLowerCase(Locale.ROOT);

        if (lowered.matches(DIRECT_AUDIO_REGEX)) {
            return true;
        }

        return lowered.startsWith("https://youtube.com/")
                || lowered.startsWith("http://youtube.com/")
                || lowered.startsWith("https://www.youtube.com/")
                || lowered.startsWith("http://www.youtube.com/")
                || lowered.startsWith("https://m.youtube.com/")
                || lowered.startsWith("http://m.youtube.com/")
                || lowered.startsWith("https://youtu.be/")
                || lowered.startsWith("http://youtu.be/");
    }

    public static boolean sendPlayToSite(UUID uuid, String audioUrl) {
        return sendPlayToSite(uuid, audioUrl, false);
    }

    public static boolean sendPlayToSite(UUID uuid, String audioUrl, boolean loop) {
        try {
            String request = getWebBaseUrl() + "api/play.php?token="
                    + URLEncoder.encode(getToken(uuid), "UTF-8")
                    + "&url=" + URLEncoder.encode(audioUrl, "UTF-8")
                    + "&loop=" + (loop ? "1" : "0");

            HttpURLConnection conn = (HttpURLConnection) new URL(request).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(getConnectTimeoutMs());
            conn.setReadTimeout(getReadTimeoutMs());

            int code = conn.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception e) {
            logAudioFailure("Audio dispatch", e);
            return false;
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

    public static boolean stopPlayAtSite(UUID uuid) {
        try {
            String request = getWebBaseUrl() + "api/stop.php?token="
                    + URLEncoder.encode(getToken(uuid), "UTF-8");

            HttpURLConnection conn = (HttpURLConnection) new URL(request).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(getConnectTimeoutMs());
            conn.setReadTimeout(getReadTimeoutMs());

            int code = conn.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception e) {
            logAudioFailure("Audio stop", e);
            return false;
        }
    }
}