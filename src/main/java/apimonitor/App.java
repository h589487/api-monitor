package apimonitor;

import apimonitor.job.MonitorJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class App {

    private static final Logger log = LoggerFactory.getLogger(App.class);

    public static void main(String[] args) {
        log.info("API Monitor v1.0.0");

        String baseUrl = System.getenv("API_BASE_URL");
        String slackWebhook = System.getenv("SLACK_WEBHOOK_URL");
        String storageDir = System.getenv("STORAGE_DIR");

        if (storageDir == null || storageDir.isEmpty()) {
            storageDir = System.getProperty("user.home") + "/.api-monitor";
        }

        if (baseUrl == null || baseUrl.isEmpty()) {
            log.error("API_BASE_URL must be set.");
            System.exit(1);
        }

        log.info("Monitoring: {}", baseUrl);
        log.info("Storage: {}", storageDir);

        MonitorJob job = new MonitorJob(baseUrl, storageDir, slackWebhook);
        job.run();

        log.info("Done.");
    }
}