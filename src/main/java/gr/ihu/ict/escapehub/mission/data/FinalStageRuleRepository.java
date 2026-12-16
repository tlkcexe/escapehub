package gr.ihu.ict.escapehub.mission.data;

import gr.ihu.ict.escapehub.mission.domain.FinalStageRule;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinalStageRuleRepository extends JpaRepository<FinalStageRule, Long> {

    Optional<FinalStageRule> findByFinalStageIdAndActiveTrue(Long finalStageId);
}
