
package gr.ihu.ict.escapehub.external.data;

import gr.ihu.ict.escapehub.external.domain.DataSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DataSnapshotRepository extends JpaRepository<DataSnapshot, Long> {

    Optional<DataSnapshot> findFirstByPuzzleIdAndSourceAndSourceReferenceOrderByCapturedAtDesc(
            Long puzzleId,
            String source,
            String sourceReference
    );
}
