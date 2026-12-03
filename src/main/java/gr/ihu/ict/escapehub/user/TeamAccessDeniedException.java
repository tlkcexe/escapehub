package gr.ihu.ict.escapehub.user;

public class TeamAccessDeniedException extends RuntimeException {
    public TeamAccessDeniedException(String message) {
        super(message);
    }
}