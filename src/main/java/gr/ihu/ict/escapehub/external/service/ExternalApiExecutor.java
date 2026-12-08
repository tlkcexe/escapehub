
package gr.ihu.ict.escapehub.external.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.concurrent.Callable;

@Component
public class ExternalApiExecutor {

    private static final int MAX_RETRIES = 2;

    private final DataSnapshotService dataSnapshotService;
    private final ObjectMapper objectMapper;

    public ExternalApiExecutor(
            DataSnapshotService dataSnapshotService,
            ObjectMapper objectMapper
    ) {
        this.dataSnapshotService = dataSnapshotService;
        this.objectMapper = objectMapper.copy();
    }

    public String executeWithFallback(
            Callable<String> apiCall,
            Long puzzleId,
            String source,
            String sourceReference
    ) {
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
                    .getLatestSnapshot(puzzleId, source, sourceReference)
                    .getPayload();

        } catch (Exception snapshotException) {
            throw new ExternalApiUnavailableException(
                    "External API failed and no snapshot is available",
                    lastException
            );
        }
    }
}
