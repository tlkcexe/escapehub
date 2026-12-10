package gr.ihu.ict.escapehub.external.openlibrary;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Component
public class OpenLibraryRateLimiter {

    private final long minRequestIntervalNanos;
    private long nextAllowedRequestTime;

    @Autowired
    public OpenLibraryRateLimiter() {
        this(Duration.ofSeconds(1));
    }

    OpenLibraryRateLimiter(Duration minInterval) {
        this.minRequestIntervalNanos = minInterval.toNanos();
    }

    public void acquire() {
        long waitNanos;

        synchronized (this) {
            long currentTime = System.nanoTime();
            long scheduledTime = Math.max(currentTime, nextAllowedRequestTime);

            waitNanos = scheduledTime - currentTime;
            nextAllowedRequestTime = scheduledTime + minRequestIntervalNanos;
        }

        if (waitNanos > 0) {
            try {
                TimeUnit.NANOSECONDS.sleep(waitNanos);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(
                        "Η αναμονή για το Open Library rate limit διακόπηκε.",
                        exception
                );
            }
        }
    }
}
