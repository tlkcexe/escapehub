package gr.ihu.ict.escapehub.external.openlibrary;

import java.util.List;

public record OpenLibraryBookSearchResult(
        String workId,
        String title,
        List<String> authorNames,
        List<String> authorIds,
        Integer firstPublishYear
) {
    public OpenLibraryBookSearchResult {
        authorNames = authorNames == null ? List.of() : List.copyOf(authorNames);
        authorIds = authorIds == null ? List.of() : List.copyOf(authorIds);
    }
}
