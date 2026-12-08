package gr.ihu.ict.escapehub.external.wikidata;

import java.util.List;

public record WikidataPerson(
        String id,
        String name,
        String description,
        String birthDate,
        List<String> spouseIds,
        List<String> fatherIds,
        List<String> motherIds
) {
    public WikidataPerson {
        spouseIds = spouseIds == null ? List.of() : List.copyOf(spouseIds);
        fatherIds = fatherIds == null ? List.of() : List.copyOf(fatherIds);
        motherIds = motherIds == null ? List.of() : List.copyOf(motherIds);
    }
}