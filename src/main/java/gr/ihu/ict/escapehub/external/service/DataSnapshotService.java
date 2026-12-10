
package gr.ihu.ict.escapehub.external.service;

import gr.ihu.ict.escapehub.external.data.DataSnapshotRepository;
import gr.ihu.ict.escapehub.external.domain.DataSnapshot;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DataSnapshotService {

    private final DataSnapshotRepository dataSnapshotRepository;

    public DataSnapshotService(DataSnapshotRepository dataSnapshotRepository) {
        this.dataSnapshotRepository = dataSnapshotRepository;
    }

    @Transactional
    public DataSnapshot saveSnapshot(
            Long puzzleId,
            String source,
            String sourceReference,
            String payload
    ) {
        DataSnapshot snapshot = new DataSnapshot(
                puzzleId,
                source,
                sourceReference,
                payload
        );

        return dataSnapshotRepository.save(snapshot);
    }

    @Transactional(readOnly = true)
    public DataSnapshot getLatestSnapshot(
            Long puzzleId,
            String source,
            String sourceReference
    ) {
        return dataSnapshotRepository
                .findFirstByPuzzleIdAndSourceAndSourceReferenceOrderByCapturedAtDesc(
                        puzzleId,
                        source,
                        sourceReference
                )
                .orElseThrow(() -> new IllegalStateException(
                        "No snapshot found for puzzle " + puzzleId
                                + ", source " + source
                                + " and reference " + sourceReference
                ));
    }

    @Transactional(readOnly = true)
    public DataSnapshot getSnapshotById(Long snapshotId) {
        return dataSnapshotRepository.findById(snapshotId)
                .orElseThrow(() -> new IllegalStateException(
                        "Snapshot not found with ID: " + snapshotId
                ));
    }

}
