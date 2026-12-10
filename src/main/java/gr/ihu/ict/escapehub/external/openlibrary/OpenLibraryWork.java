package gr.ihu.ict.escapehub.external.openlibrary;

import java.util.List;

public record OpenLibraryWork(
        String workId,
        String title,
        String description,
        List<String> subjects,
        List<String> authorIds,
        String wikidataId
) {
    public OpenLibraryWork {
        subjects = subjects == null ? List.of() : List.copyOf(subjects);
        authorIds = authorIds == null ? List.of() : List.copyOf(authorIds);
    }
}
