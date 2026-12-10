package gr.ihu.ict.escapehub.external.openlibrary;

public class OpenLibraryClientException extends RuntimeException {

    public OpenLibraryClientException(String message) {
        super(message);
    }

    public OpenLibraryClientException(String message, Throwable cause) {
        super(message, cause);
    }
}
