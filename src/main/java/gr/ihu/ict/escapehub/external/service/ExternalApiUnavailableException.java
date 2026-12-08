
package gr.ihu.ict.escapehub.external.service;

public class ExternalApiUnavailableException extends RuntimeException {

    public ExternalApiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
