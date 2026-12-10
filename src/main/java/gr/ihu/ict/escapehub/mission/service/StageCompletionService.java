package gr.ihu.ict.escapehub.mission.service;

import gr.ihu.ict.escapehub.mission.data.PuzzleRepository;
import gr.ihu.ict.escapehub.mission.data.PuzzleProgressRepository;
import gr.ihu.ict.escapehub.mission.data.StageProgressRepository;
import gr.ihu.ict.escapehub.mission.domain.StageProgress;
import gr.ihu.ict.escapehub.mission.engine.StageState;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StageCompletionService {

    private final PuzzleRepository puzzleRepository;
    private final PuzzleProgressRepository puzzleProgressRepository;
    private final StageProgressRepository stageProgressRepository;

    public StageCompletionService(
            PuzzleRepository puzzleRepository,
            PuzzleProgressRepository puzzleProgressRepository,
            StageProgressRepository stageProgressRepository) {
        this.puzzleRepository = puzzleRepository;
        this.puzzleProgressRepository = puzzleProgressRepository;
        this.stageProgressRepository = stageProgressRepository;
    }

    @Transactional
    public void updateStageProgress(Long sessionId, Long stageId) {

        StageProgress progress = stageProgressRepository
                .findBySessionIdAndStageId(sessionId, stageId)
                .orElseThrow();

        if (progress.getAccessState() != StageState.AVAILABLE) {
            return;
        }

        int totalPuzzles =
                puzzleRepository.findByStageId(stageId).size();

        if (totalPuzzles == 0) {
            return;
        }

        long solvedPuzzles = puzzleProgressRepository
                .countBySessionIdAndPuzzleStageIdAndSolvedTrue(
                        sessionId, stageId);

        progress.start();

        if (solvedPuzzles == totalPuzzles) {
            progress.complete();
        }

        stageProgressRepository.save(progress);
    }
}