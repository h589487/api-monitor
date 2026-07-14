package apimonitor.alert;

import apimonitor.diff.Differ;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class SlackNotifier {

    private static final Logger log = LoggerFactory.getLogger(SlackNotifier.class);
    private final String webhookUrl;

    public SlackNotifier(String webhookUrl) {
        this.webhookUrl = webhookUrl;
    }

    public void notify(Differ.DiffResult diff, String baseUrl) {
        if (webhookUrl == null || webhookUrl.isEmpty()) {
            log.info("Slack webhook not configured. Skipping notification.");
            return;
        }

        String message = buildMessage(diff, baseUrl);
        send(message);
    }

    private String buildMessage(Differ.DiffResult diff, String baseUrl) {
        var sb = new StringBuilder();
        sb.append("API Monitor Report: ").append(baseUrl).append("\n");

        if (!diff.hasChanges()) {
            sb.append("Status: No changes detected.");
            return sb.toString();
        }

        if (!diff.added().isEmpty()) {
            sb.append("\nAdded endpoints:\n");
            diff.added().forEach(p -> sb.append("  + ").append(p).append("\n"));
        }

        if (!diff.removed().isEmpty()) {
            sb.append("\nRemoved endpoints:\n");
            diff.removed().forEach(p -> sb.append("  - ").append(p).append("\n"));
        }

        if (!diff.fieldChanges().isEmpty()) {
            sb.append("\nField changes:\n");
            diff.fieldChanges().forEach((path, fd) -> {
                fd.added().forEach(f -> sb.append("  + ").append(path).append(" -> ").append(f).append("\n"));
                fd.removed().forEach(f -> sb.append("  - ").append(path).append(" -> ").append(f).append("\n"));
            });
        }

        return sb.toString();
    }

    private void send(String message) {
        try {
            String payload = "{\"text\": \"" + message.replace("\"", "\\\"") + "\"}";

            var request = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            var client = HttpClient.newHttpClient();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.warn("Slack notification failed: HTTP {}", response.statusCode());
            }

        } catch (Exception e) {
            log.error("Failed to send Slack notification: {}", e.getMessage());
        }
    }
}