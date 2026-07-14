package apimonitor.job;

import apimonitor.alert.SlackNotifier;
import apimonitor.core.ApiEndpoint;
import apimonitor.core.Crawler;
import apimonitor.core.CrawlerConfig;
import apimonitor.diff.Differ;
import apimonitor.storage.SnapshotStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;

public class MonitorJob {

    private static final Logger log = LoggerFactory.getLogger(MonitorJob.class);

    private final Crawler crawler;
    private final SnapshotStore store;
    private final SlackNotifier notifier;
    private final String baseUrl;

    public MonitorJob(String baseUrl, String storageDir, String slackWebhook) {
        this.baseUrl = baseUrl;
        this.crawler = new Crawler(new CrawlerConfig.Builder(baseUrl).build());
        this.store = new SnapshotStore(storageDir);
        this.notifier = new SlackNotifier(slackWebhook);
    }

    public void run() {
        log.info("Running monitor job at {}", LocalDateTime.now());
        log.info("Target: {}", baseUrl);

        List<ApiEndpoint> current = crawler.crawl();
        log.info("Discovered {} endpoints.", current.size());

        List<ApiEndpoint> previous = store.load(baseUrl);

        if (previous.isEmpty()) {
            log.info("First run – saving baseline.");
            store.save(baseUrl, current);
            return;
        }

        var diff = Differ.diff(current, previous);

        if (diff.hasChanges()) {
            log.warn("Changes detected! Added: {}, Removed: {}, Modified: {}",
                    diff.added().size(),
                    diff.removed().size(),
                    diff.fieldChanges().size());
            notifier.notify(diff, baseUrl);
        } else {
            log.info("No changes detected.");
        }

        store.save(baseUrl, current);
        log.info("Snapshot updated.");
    }
}