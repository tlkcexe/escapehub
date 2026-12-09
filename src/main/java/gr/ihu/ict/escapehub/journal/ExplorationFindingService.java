package gr.ihu.ict.escapehub.journal;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ExplorationFindingService {

    private final ExplorationFindingRepository repository;
    private final SharedJournalService journalService;

    @SuppressFBWarnings("EI_EXPOSE_REP2")
    public ExplorationFindingService(
            ExplorationFindingRepository repository,
            SharedJournalService journalService
    ) {
        this.repository = repository;
        this.journalService = journalService;
    }

    @Transactional
    public JournalEntryResponse saveFinding(
            Long sessionId,
            String sourceId,
            String title,
            String description
    ) {
        MissionSession session =
                journalService.getAuthorizedSession(sessionId);

        if (sourceId == null
                || !sourceId.matches("Q[0-9]{1,99}")
                || title == null
                || title.isBlank()
                || title.length() > 500) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Μη έγκυρο εύρημα."
            );
        }

        if (repository.existsBySessionIdAndSourceId(
                sessionId, sourceId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Το εύρημα έχει ήδη καταχωριστεί."
            );
        }

        ExplorationFinding finding =
                new ExplorationFinding(
                        session,
                        sourceId,
                        title,
                        description
                );

        ExplorationFinding saved =
                repository.saveAndFlush(finding);

        return new JournalEntryResponse(
                saved.getId(),
                null,
                saved.getTitle(),
                saved.getDescription(),
                saved.getCollectedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<JournalEntryResponse> getFindings(
            Long sessionId
    ) {
        journalService.getAuthorizedSession(sessionId);

        return repository
                .findBySessionIdOrderByCollectedAtAsc(sessionId)
                .stream()
                .map(finding -> new JournalEntryResponse(
                        finding.getId(),
                        null,
                        finding.getTitle(),
                        finding.getDescription(),
                        finding.getCollectedAt()
                ))
                .toList();
    }
}
