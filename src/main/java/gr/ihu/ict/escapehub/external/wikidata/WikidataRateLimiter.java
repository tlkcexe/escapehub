
package gr.ihu.ict.escapehub.external.wikidata;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Component
public class WikidataRateLimiter {

    private static final long MIN_REQUEST_INTERVAL_NANOS =
            Duration.ofSeconds(1).toNanos();

    private long nextAllowedRequestTime;

    public void acquire() {
        long waitNanos;

        synchronized (this) {
            long currentTime = System.nanoTime();
            long scheduledTime = Math.max(currentTime, nextAllowedRequestTime);

            waitNanos = scheduledTime - currentTime;
            nextAllowedRequestTime = scheduledTime + MIN_REQUEST_INTERVAL_NANOS;
        }

        if (waitNanos > 0) {
            try {
                TimeUnit.NANOSECONDS.sleep(waitNanos);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(
                        "Η αναμονή για το Wikidata rate limit διακόπηκε.",
                        exception
                );
            }
        }
    }
}
