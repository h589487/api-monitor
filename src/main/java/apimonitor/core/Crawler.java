package apimonitor.core;

import apimonitor.util.JsonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

public class Crawler {

    private static final Logger log = LoggerFactory.getLogger(Crawler.class);

    private final HttpClient client;
    private final CrawlerConfig config;

    public Crawler(CrawlerConfig config) {
        this.config = config;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(config.getConnectTimeoutSeconds()))
                .executor(Executors.newFixedThreadPool(config.getMaxConcurrentRequests()))
                .build();
    }

    public List<ApiEndpoint> crawl() {
        String baseUrl = config.getBaseUrl();
        log.info("Starting crawl on {}", baseUrl);

        Set<String> visited = ConcurrentHashMap.newKeySet();
        Queue<String> queue = new ConcurrentLinkedQueue<>();
        Map<String, ApiEndpoint> endpoints = new ConcurrentHashMap<>();

        queue.add(baseUrl);

        ExecutorService executor = Executors.newFixedThreadPool(config.getMaxConcurrentRequests());

        try {
            while (!queue.isEmpty()) {
                String url = queue.poll();
                if (visited.contains(url)) continue;
                visited.add(url);

                executor.submit(() -> {
                    try {
                        fetchAndProcess(url, endpoints, queue);
                    } catch (Exception e) {
                        log.error("Error processing {}: {}", url, e.getMessage());
                    }
                });
            }

            executor.shutdown();
            try {
                boolean finished = executor.awaitTermination(config.getTimeoutMinutes(), TimeUnit.MINUTES);
                if (!finished) {
                    log.warn("Crawl did not complete within timeout window.");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Crawl interrupted.");
            }
        } finally {
            if (!executor.isShutdown()) {
                executor.shutdownNow();
            }
        }

        log.info("Crawl finished. Found {} unique endpoints.", endpoints.size());
        return new ArrayList<>(endpoints.values());
    }

    private void fetchAndProcess(String url, Map<String, ApiEndpoint> endpoints, Queue<String> queue) {
        try {
            log.debug("Fetching {}", url);

            var request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(config.getRequestTimeoutSeconds()))
                    .header("Accept", "application/json")
                    .header("User-Agent", "APIMonitor/1.0")
                    .GET()
                    .build();

            var response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 429) {
                log.warn("Rate limited on {}, backing off", url);
                handleRateLimit(response);
                queue.add(url);
                return;
            }

            if (response.statusCode() != 200) {
                log.debug("Skipping {}: HTTP {}", url, response.statusCode());
                return;
            }

            var body = response.body().trim();
            if (!isJson(body)) {
                log.debug("Skipping non-JSON response from {}", url);
                return;
            }

            var root = JsonUtils.parse(body);
            String path = URI.create(url).getPath().replaceAll("/\\d+$", "/{id}");

            ApiEndpoint existing = endpoints.get(path);
            if (existing == null) {
                existing = new ApiEndpoint(path);
                endpoints.put(path, existing);
            }

            collectFields(root, existing);
            collectLinks(root, url, queue);

        } catch (Exception e) {
            log.error("Error fetching {}: {}", url, e.getMessage());
        }
    }

    private void collectFields(JsonNode node, ApiEndpoint endpoint) {
        if (node.isObject()) {
            node.fieldNames().forEachRemaining(endpoint::withField);
            node.fields().forEachRemaining(entry -> {
                if (entry.getValue().isObject() || entry.getValue().isArray()) {
                    collectFields(entry.getValue(), endpoint);
                }
            });
        } else if (node.isArray()) {
            for (JsonNode item : node) {
                collectFields(item, endpoint);
            }
        }
    }

    private void collectLinks(JsonNode node, String currentUrl, Queue<String> queue) {
        if (node.isObject()) {
            node.fields().forEachRemaining(entry -> {
                if (entry.getValue().isTextual()) {
                    String val = entry.getValue().asText();
                    if (isLink(val)) {
                        String resolved = resolve(val, currentUrl);
                        if (resolved != null) queue.add(resolved);
                    }
                } else if (entry.getValue().isObject() || entry.getValue().isArray()) {
                    collectLinks(entry.getValue(), currentUrl, queue);
                }
            });
        } else if (node.isArray()) {
            for (JsonNode item : node) {
                collectLinks(item, currentUrl, queue);
            }
        }
    }

    private boolean isJson(String body) {
        body = body.trim();
        return body.startsWith("{") || body.startsWith("[");
    }

    private boolean isLink(String value) {
        return value.startsWith("http") || value.startsWith("/");
    }

    private String resolve(String url, String current) {
        if (url.startsWith("http")) {
            return url.startsWith(config.getBaseUrl()) ? url : null;
        }
        if (url.startsWith("/")) {
            return config.getBaseUrl().replaceAll("/$", "") + url;
        }
        return null;
    }

    private void handleRateLimit(HttpResponse<String> response) {
        response.headers().firstValue("Retry-After").ifPresent(val -> {
            try {
                long seconds = Long.parseLong(val);
                log.info("Waiting {} seconds as requested by Retry-After", seconds);
                Thread.sleep(seconds * 1000L);
            } catch (NumberFormatException | InterruptedException ignored) {}
        });
    }
}