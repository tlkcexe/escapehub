package gr.ihu.ict.escapehub.journal;

import gr.ihu.ict.escapehub.mission.data.EvidenceRepository;
import gr.ihu.ict.escapehub.mission.data.MissionSessionRepository;
import gr.ihu.ict.escapehub.mission.domain.Evidence;
import gr.ihu.ict.escapehub.mission.domain.MissionSession;
import gr.ihu.ict.escapehub.team.data.TeamMembershipRepository;
import gr.ihu.ict.escapehub.user.AuthService;
import gr.ihu.ict.escapehub.user.User;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SharedJournalService {

    private final MissionSessionRepository sessionRepository;
    private final EvidenceRepository evidenceRepository;
    private final CollectedEvidenceRepository collectedEvidenceRepository;
    private final TeamMembershipRepository membershipRepository;
    private final AuthService authService;

    public SharedJournalService(
            MissionSessionRepository sessionRepository,
            EvidenceRepository evidenceRepository,
            CollectedEvidenceRepository collectedEvidenceRepository,
            TeamMembershipRepository membershipRepository,
            AuthService authService
    ) {
        this.sessionRepository = sessionRepository;
        this.evidenceRepository = evidenceRepository;
        this.collectedEvidenceRepository = collectedEvidenceRepository;
        this.membershipRepository = membershipRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public MissionSession getAuthorizedSession(Long sessionId) {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Απαιτείται σύνδεση."
            );
        }

        User user = authService.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Ο χρήστης δεν βρέθηκε."
                ));

        MissionSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Η συνεδρία δεν βρέθηκε."
                ));

        boolean isMember = membershipRepository.existsMembership(
                session.getTeam().getId(),
                user.getId()
        );

        if (!isMember) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Δεν είστε μέλος της ομάδας."
            );
        }

        return session;
    }

    @Transactional
    public JournalEntryResponse addEvidence(Long sessionId, Long evidenceId) {
        getAuthorizedSession(sessionId);

        // Lock the session row until this transaction completes. This makes
        // the duplicate check and insert serial for a shared journal.
        MissionSession session = sessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Η συνεδρία δεν βρέθηκε."
                ));

        Evidence evidence = evidenceRepository.findById(evidenceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Το στοιχείο δεν βρέθηκε."
                ));

        Long sessionMissionId = session.getMission().getId();
        Long evidenceMissionId = evidence.getStage().getMission().getId();

        if (!Objects.equals(sessionMissionId, evidenceMissionId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Το στοιχείο δεν ανήκει στην αποστολή της συνεδρίας."
            );
        }

        boolean alreadyCollected =
                collectedEvidenceRepository.existsBySessionAndEvidence(
                        sessionId, evidenceId
                );

        if (alreadyCollected) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Το στοιχείο έχει ήδη καταχωριστεί."
            );
        }

        CollectedEvidence collectedEvidence =
                new CollectedEvidence(session, evidence);

        return JournalEntryResponse.from(
                collectedEvidenceRepository.saveAndFlush(collectedEvidence)
        );
    }

    @Transactional(readOnly = true)
    public List<JournalEntryResponse> getCollectedEvidence(Long sessionId) {
        getAuthorizedSession(sessionId);

        return collectedEvidenceRepository.findBySessionId(sessionId)
                .stream()
                .map(JournalEntryResponse::from)
                .toList();
    }
}
