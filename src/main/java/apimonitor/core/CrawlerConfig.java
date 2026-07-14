package apimonitor.core;

public class CrawlerConfig {
    private final String baseUrl;
    private final int maxConcurrentRequests;
    private final int connectTimeoutSeconds;
    private final int requestTimeoutSeconds;
    private final int timeoutMinutes;

    private CrawlerConfig(Builder builder) {
        this.baseUrl = builder.baseUrl;
        this.maxConcurrentRequests = builder.maxConcurrentRequests;
        this.connectTimeoutSeconds = builder.connectTimeoutSeconds;
        this.requestTimeoutSeconds = builder.requestTimeoutSeconds;
        this.timeoutMinutes = builder.timeoutMinutes;
    }

    public String getBaseUrl() { return baseUrl; }
    public int getMaxConcurrentRequests() { return maxConcurrentRequests; }
    public int getConnectTimeoutSeconds() { return connectTimeoutSeconds; }
    public int getRequestTimeoutSeconds() { return requestTimeoutSeconds; }
    public int getTimeoutMinutes() { return timeoutMinutes; }

    public static class Builder {
        private final String baseUrl;
        private int maxConcurrentRequests = 10;
        private int connectTimeoutSeconds = 5;
        private int requestTimeoutSeconds = 10;
        private int timeoutMinutes = 2;

        public Builder(String baseUrl) {
            this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        }

        public Builder withMaxConcurrentRequests(int val) { this.maxConcurrentRequests = val; return this; }
        public Builder withConnectTimeoutSeconds(int val) { this.connectTimeoutSeconds = val; return this; }
        public Builder withRequestTimeoutSeconds(int val) { this.requestTimeoutSeconds = val; return this; }
        public Builder withTimeoutMinutes(int val) { this.timeoutMinutes = val; return this; }

        public CrawlerConfig build() {
            return new CrawlerConfig(this);
        }
    }
}