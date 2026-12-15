package gr.ihu.ict.escapehub.mission.engine;


public enum StageState {
    LOCKED,
    AVAILABLE,
    COMPLETED;

    public boolean isAccessible() {
        return this == AVAILABLE || this == COMPLETED;
    }
}
