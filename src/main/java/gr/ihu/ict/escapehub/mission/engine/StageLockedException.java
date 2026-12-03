package gr.ihu.ict.escapehub.mission.engine;

public class StageLockedException extends RuntimeException {

    public StageLockedException() {
        super("Το στάδιο είναι κλειδωμένο.");
    }
}