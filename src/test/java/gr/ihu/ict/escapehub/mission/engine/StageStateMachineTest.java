package gr.ihu.ict.escapehub.mission.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StageStateMachineTest {

    private final StageStateMachine machine = new StageStateMachine();

    @Test
    void lockedStageCanBecomeAvailable() {
        assertTrue(machine.canTransition(
                StageState.LOCKED, StageState.AVAILABLE));

        assertEquals(StageState.AVAILABLE, machine.transition(
                StageState.LOCKED, StageState.AVAILABLE));
    }

    @Test
    void availableStageCanBecomeCompleted() {
        assertTrue(machine.canTransition(
                StageState.AVAILABLE, StageState.COMPLETED));

        assertEquals(StageState.COMPLETED, machine.transition(
                StageState.AVAILABLE, StageState.COMPLETED));
    }

    @Test
    void invalidTransitionsAreRejected() {
        assertInvalidTransition(StageState.LOCKED, StageState.COMPLETED);
        assertInvalidTransition(StageState.AVAILABLE, StageState.LOCKED);
        assertInvalidTransition(StageState.COMPLETED, StageState.LOCKED);
        assertInvalidTransition(StageState.COMPLETED, StageState.AVAILABLE);
    }

    @Test
    void sameStateTransitionsAreRejected() {
        assertInvalidTransition(StageState.LOCKED, StageState.LOCKED);
        assertInvalidTransition(StageState.AVAILABLE, StageState.AVAILABLE);
        assertInvalidTransition(StageState.COMPLETED, StageState.COMPLETED);
    }

    @Test
    void nullTransitionsAreRejected() {
        assertInvalidTransition(null, StageState.AVAILABLE);
        assertInvalidTransition(StageState.LOCKED, null);
        assertInvalidTransition(null, null);
    }

    private void assertInvalidTransition(StageState current, StageState next) {
        assertFalse(machine.canTransition(current, next));

        assertThrows(IllegalStateException.class,
                () -> machine.transition(current, next));
    }
}