package gr.ihu.ict.escapehub.mission.engine;

public class StageStateMachine {

    public boolean canTransition(StageState current, StageState next) {
        return (current == StageState.LOCKED
                && next == StageState.AVAILABLE)
                || (current == StageState.AVAILABLE
                && next == StageState.COMPLETED);
    }

    public StageState transition(StageState current, StageState next) {
        if (!canTransition(current, next)) {
            throw new IllegalStateException(
                    "Invalid transition: " + current + " -> " + next);
        }

        return next;
    }
}