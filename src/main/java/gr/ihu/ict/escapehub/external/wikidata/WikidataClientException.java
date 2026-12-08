package gr.ihu.ict.escapehub.external.wikidata;

public class WikidataClientException extends RuntimeException {

    public WikidataClientException(String message) {
        super(message);
    }

    public WikidataClientException(String message, Throwable cause) {
        super(message, cause);
    }
}