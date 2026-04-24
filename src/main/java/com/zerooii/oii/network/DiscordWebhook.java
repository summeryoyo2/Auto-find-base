package com.zerooii.oii.network;

import com.zerooii.oii.OiiClient;
import com.zerooii.oii.config.OiiConfig;
import net.minecraft.util.math.BlockPos;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class DiscordWebhook {

    public static void sendBaseAlert(BlockPos pos, String blockCounts, String serverName) {
        OiiConfig config = OiiConfig.getInstance();
        if (!config.discordEnabled) return;
        String webhookUrl = config.discordWebhookUrl;
        if (webhookUrl == null || webhookUrl.isBlank()) return;

        String json = buildEmbedJson(pos, blockCounts, serverName, config.discordUserId);

        Thread thread = new Thread(() -> {
            try {
                URL url = URI.create(webhookUrl).toURL();
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.getBytes(StandardCharsets.UTF_8));
                }
                int code = conn.getResponseCode();
                if (code != 204 && code != 200) {
                    OiiClient.LOGGER.warn("[0ii] Discord webhook returned code: {}", code);
                }
                conn.disconnect();
            } catch (Exception e) {
                OiiClient.LOGGER.error("[0ii] Failed to send Discord webhook", e);
            }
        }, "0ii-Discord");
        thread.setDaemon(true);
        thread.start();
    }

    private static String buildEmbedJson(BlockPos pos, String blockCounts, String serverName, String discordUserId) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        if (discordUserId != null && !discordUserId.isBlank()) {
            sb.append("\"content\": \"<@").append(esc(discordUserId.trim())).append(">\",");
        }
        sb.append("\"embeds\": [{");
        sb.append("\"title\": \"Found base???\",");
        sb.append("\"color\": 16744576,");
        sb.append("\"fields\": [");
        sb.append("{\"name\": \"Coordinates\", \"value\": \"X: ").append(pos.getX())
          .append("  Y: ").append(pos.getY()).append("  Z: ").append(pos.getZ())
          .append("\", \"inline\": true},");
        sb.append("{\"name\": \"Blocks Found\", \"value\": \"").append(esc(blockCounts))
          .append("\", \"inline\": true},");
        sb.append("{\"name\": \"Server\", \"value\": \"").append(esc(serverName))
          .append("\", \"inline\": true}");
        sb.append("],");
        sb.append("\"footer\": {\"text\": \"0ii v1.7.2\"}");
        sb.append("}]}");
        return sb.toString();
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
