package gr.ihu.ict.escapehub.external.service;

import com.fasterxml.jackson.databind.JsonNode;
import gr.ihu.ict.escapehub.external.wikidata.WikidataClient;
import gr.ihu.ict.escapehub.external.wikidata.WikidataClientException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/wikidata")
public class WikidataSearchController {

    private final WikidataClient wikidataClient;

    public WikidataSearchController(
            WikidataClient wikidataClient
    ) {
        this.wikidataClient = wikidataClient;
    }

    @GetMapping("/search")
    public JsonNode search(
            @RequestParam String query
    ) {
        if (query.isBlank() || query.length() > 200) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Μη έγκυρη αναζήτηση"
            );
        }

        try {
            JsonNode response =
                    wikidataClient.searchEntities(
                            query.trim(), "en"
                    );

            if (response == null || response.has("error")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Αποτυχία αναζήτησης στο Wikidata"
                );
            }

            return response.path("search");

        } catch (WikidataClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Το Wikidata δεν είναι διαθέσιμο",
                    exception
            );
        }
    }
}
