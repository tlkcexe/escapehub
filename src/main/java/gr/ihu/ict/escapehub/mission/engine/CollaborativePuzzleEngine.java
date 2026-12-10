package gr.ihu.ict.escapehub.mission.engine;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CollaborativePuzzleEngine {

    public boolean evaluateContribution(
            Map<String, String> expectedParts,
            Map<String, Long> completedPartOwners,
            Long userId,
            String partKey,
            String answer
    ) {
        validateConfiguration(expectedParts);

        if (userId == null) {
            throw new IllegalArgumentException("User ID is required");
        }

        if (partKey == null || partKey.isBlank() || !expectedParts.containsKey(partKey)) {
            throw new IllegalArgumentException("Invalid collaborative puzzle part");
        }

        Map<String, Long> owners = completedPartOwners == null
                ? Map.of()
                : completedPartOwners;

        if (owners.containsKey(partKey)) {
            throw new CollaborativeRuleException(
                    "Αυτό το μέρος του γρίφου έχει ήδη υποβληθεί."
            );
        }

        if (owners.containsValue(userId)) {
            throw new CollaborativeRuleException(
                    "Ένας χρήστης δεν μπορεί να υποβάλει και τα δύο μέρη του γρίφου."
            );
        }

        if (answer == null || answer.isBlank()) {
            return false;
        }

        String expectedAnswer = expectedParts.get(partKey);
        return expectedAnswer.trim().equalsIgnoreCase(answer.trim());
    }

    public boolean isCompleted(
            Map<String, String> expectedParts,
            Map<String, Long> completedPartOwners
    ) {
        if (expectedParts == null || expectedParts.size() < 2 || completedPartOwners == null) {
            return false;
        }

        Set<Long> distinctUsers = new HashSet<>();
        for (String partKey : expectedParts.keySet()) {
            Long ownerId = completedPartOwners.get(partKey);
            if (ownerId == null) {
                return false;
            }
            distinctUsers.add(ownerId);
        }

        return distinctUsers.size() >= 2 && distinctUsers.size() == expectedParts.size();
    }

    public List<String> getPendingParts(
            Map<String, String> expectedParts,
            Map<String, Long> completedPartOwners
    ) {
        validateConfiguration(expectedParts);
        Map<String, Long> owners = completedPartOwners == null
                ? Map.of()
                : completedPartOwners;

        return expectedParts.keySet().stream()
                .filter(partKey -> !owners.containsKey(partKey))
                .toList();
    }

    private void validateConfiguration(Map<String, String> expectedParts) {
        if (expectedParts == null || expectedParts.size() < 2) {
            throw new IllegalArgumentException(
                    "Collaborative puzzle requires at least two parts"
            );
        }
    }
}