package gr.ihu.ict.escapehub.external.openlibrary;

public record OpenLibraryAuthorSearchResult(
        String authorId,
        String name,
        String birthDate,
        String deathDate
) {
}
