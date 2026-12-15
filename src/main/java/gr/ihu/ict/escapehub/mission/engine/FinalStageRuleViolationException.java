package gr.ihu.ict.escapehub.mission.engine;

import java.util.List;


public class FinalStageRuleViolationException extends RuntimeException {

    private final List<String> missingPrerequisites;

    public FinalStageRuleViolationException(String message) {
        this(message, List.of());
    }

    public FinalStageRuleViolationException(String message, List<String> missingPrerequisites) {
        super(message);
        this.missingPrerequisites = missingPrerequisites != null
                ? List.copyOf(missingPrerequisites)
                : List.of();
    }

    public List<String> getMissingPrerequisites() {
        return missingPrerequisites;
    }
}
