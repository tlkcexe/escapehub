package gr.ihu.ict.escapehub.mission.engine;

import  java.util.List;

public class SequentialPuzzleEngine {

    public int applyAction(
            List<String> correctOrder,
            int currentStep,
            String action
    ) {
        if (correctOrder == null || correctOrder.isEmpty()) {
            throw new IllegalArgumentException("Invalid action sequence");
        }

        if (currentStep < 0 || currentStep > correctOrder.size()) {
            throw new IllegalArgumentException("Invalid puzzle progress");
        }

        if (currentStep == correctOrder.size()) {
            return currentStep;
        }

        if (correctOrder.get(currentStep).equals(action)) {
            return currentStep + 1;
        }

        return 0;
    }

    public boolean isCompleted(
            List<String> correctOrder,
            int currentStep
    ) {
        return correctOrder != null
                && !correctOrder.isEmpty()
                && currentStep == correctOrder.size();
    }
}