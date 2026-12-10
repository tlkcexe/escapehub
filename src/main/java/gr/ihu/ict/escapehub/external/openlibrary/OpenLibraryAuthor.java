package gr.ihu.ict.escapehub.external.openlibrary;

public record OpenLibraryAuthor(
        String authorId,
        String name,
        String birthDate,
        String deathDate,
        String bio,
        String wikidataId
) {
}
