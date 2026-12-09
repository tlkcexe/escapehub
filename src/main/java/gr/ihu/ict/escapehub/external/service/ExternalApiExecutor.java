package gr.ihu.ict.escapehub.external.service;

import java.util.Objects;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.Callable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import gr.ihu.ict.escapehub.mission.domain.Puzzle;

@Component
public class ExternalApiExecutor {

    private static final int MAX_RETRIES = 2;

    private final DataSnapshotService dataSnapshotService;
    private final ObjectMapper objectMapper;
    private final ExternalApiMode mode;

    public ExternalApiExecutor(
            DataSnapshotService dataSnapshotService,
            ObjectMapper objectMapper,
            @Value("${escapehub.external-api.mode:SNAPSHOT}")
            ExternalApiMode mode
    ) {
        this.dataSnapshotService = dataSnapshotService;
        this.objectMapper = objectMapper.copy();
        this.mode = mode;

    }

    public String executeWithPinnedSnapshot(
            Long snapshotId,
            Long puzzleId,
            String source,
            String sourceReference
    ) {
        if (mode != ExternalApiMode.SNAPSHOT) {
            throw new IllegalStateException(
                    "Pinned snapshots require SNAPSHOT mode"
            );
        }

        if (snapshotId == null) {
            throw new IllegalArgumentException(
                    "Snapshot ID is required"
            );
        }

        var snapshot = dataSnapshotService.getSnapshotById(snapshotId);

        if (!Objects.equals(snapshot.getPuzzleId(), puzzleId)
                || !Objects.equals(snapshot.getSource(), source)
                || !Objects.equals(
                snapshot.getSourceReference(),
                sourceReference
        )) {
            throw new IllegalArgumentException(
                    "Snapshot does not match the requested puzzle and source"
            );
        }

        return snapshot.getPayload();
    }

    public String executeWithFallback(
            Callable<String> apiCall,
            Long puzzleId,
            String source,
            String sourceReference
    ) {

        // SNAPSHOT: No external API requests
        if (mode == ExternalApiMode.SNAPSHOT) {
            return dataSnapshotService
                    .getLatestSnapshot(
                            puzzleId,
                            source,
                            sourceReference
                    )
                    .getPayload();
        }

        // LIVE: External API with retries and snapshot fallback
        Exception lastException = null;

        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                String response = apiCall.call();

                if (response == null || response.isBlank()) {
                    throw new IllegalStateException(
                            "External API returned an empty response"
                    );
                }

                JsonNode jsonNode = objectMapper.readTree(response);

                if (jsonNode == null || jsonNode.isNull()) {
                    throw new IllegalStateException(
                            "External API returned invalid JSON"
                    );
                }

                dataSnapshotService.saveSnapshot(
                        puzzleId,
                        source,
                        sourceReference,
                        response
                );

                return response;

            } catch (Exception exception) {
                lastException = exception;
            }
        }

        try {
            return dataSnapshotService
                    .getLatestSnapshot(
                            puzzleId,
                            source,
                            sourceReference
                    )
                    .getPayload();

        } catch (Exception snapshotException) {
            throw new ExternalApiUnavailableException(
                    "External API failed and no snapshot is available",
                    lastException
            );
        }
    }

    public String executeForPuzzle(
            Callable<String> apiCall,
            Puzzle puzzle,
            String source,
            String sourceReference
    ) {
        if (puzzle == null || puzzle.getId() == null) {
            throw new IllegalArgumentException(
                    "A persisted puzzle is required"
            );
        }

        Long snapshotId = puzzle.getSnapshotId();

        if (mode == ExternalApiMode.SNAPSHOT && snapshotId != null) {
            return executeWithPinnedSnapshot(
                    snapshotId,
                    puzzle.getId(),
                    source,
                    sourceReference
            );
        }

        return executeWithFallback(
                apiCall,
                puzzle.getId(),
                source,
                sourceReference
        );
    }

    public String executeForValidation(
            Puzzle puzzle,
            String source,
            String sourceReference
    ) {
        if (mode != ExternalApiMode.SNAPSHOT) {
            throw new IllegalStateException(
                    "Stable answer validation requires SNAPSHOT mode"
            );
        }

        if (puzzle == null || puzzle.getId() == null) {
            throw new IllegalArgumentException(
                    "A persisted puzzle is required"
            );
        }

        Long snapshotId = puzzle.getSnapshotId();

        if (snapshotId == null) {
            throw new IllegalStateException(
                    "A pinned snapshot is required for answer validation"
            );
        }

        return executeWithPinnedSnapshot(
                snapshotId,
                puzzle.getId(),
                source,
                sourceReference
        );
    }

}
