# Changelog

Όλες οι αξιοσημείωτες αλλαγές του EscapeHub καταγράφονται εδώ.
Η μορφή βασίζεται στο [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) και οι εκδόσεις
ακολουθούν [Semantic Versioning](https://semver.org/lang/el/).

Κάθε Sprint Review = ένα tag + ένα GitHub release. Πριν το tag, μεταφέρουμε το περιεχόμενο
του `[Unreleased]` κάτω από τη νέα έκδοση.

## [Unreleased]

## [0.3.0] - 10-12-2026

Sprint 2: γρίφοι, εξωτερικά δεδομένα (Wikidata, Open Library), σταθερότητα μέσω snapshots και αποθήκευση προόδου. Το backend των γρίφων είναι διαθέσιμο μέσω REST API· το UI επίλυσης γρίφων δεν περιλαμβάνεται ακόμα.

### Added
- Διαδοχικοί γρίφοι (sequential puzzles): ενέργειες που πρέπει να εκτελεστούν με συγκεκριμένη σειρά, αποθήκευση προόδου (migration `V7`) και endpoint `POST /api/v1/sessions/{sessionId}/puzzles/{puzzleId}/actions` (US-40).
- Γρίφος εξωτερικών δεδομένων με επικύρωση απάντησης μέσω Wikidata και endpoint `POST /api/v1/sessions/{sessionId}/puzzles/{puzzleId}/answer` (migration `V9`).
- Wikidata client με cache, rate limiter και mapper, και endpoint αναζήτησης `GET /api/v1/wikidata/search`.
- Open Library client με rate limiter, χειρισμό σφαλμάτων και mapper αποκρίσεων (US-30, US-31). Δεν είναι ακόμα συνδεδεμένος με endpoint ή γρίφο.
- Λειτουργία `LIVE`/`SNAPSHOT` για τα εξωτερικά APIs μέσω `escapehub.external-api.mode` (μεταβλητή `EXTERNAL_API_MODE`, προεπιλογή `SNAPSHOT`), πίνακας `data_snapshot` (`V8`), pinned snapshots και εργαλείο λήψης Wikidata fixtures με metadata (US-34).
- ADR-0001 για τη στρατηγική snapshots (US-35).
- Αποθήκευση και συνέχιση προόδου: `GET /api/v1/teams/{teamId}/missions/{missionId}/active` και `GET /api/v1/sessions/{sessionId}/progress` (US-37).
- Ευρήματα εξερεύνησης (`exploration_findings`, `V11`), αποστολή εξερεύνησης (`V12`) και UI εξερεύνησης/αναζήτησης (US-39).
- Αυτοματοποιημένα tests για μεταβάσεις κατάστασης, αποτυχίες API, μη έγκυρο JSON και snapshot fallback, χωρίς πραγματικές κλήσεις σε εξωτερικά APIs (US-41).

### Changed
- Το `GET .../missions/{missionId}/active` επιστρέφει πλέον `id`, `sessionId`, `teamId`, `missionId`, `status` και `startedAt` (πριν μόνο `id`).
- Η μέθοδος `MissionSessionService.findActiveSession` μετονομάστηκε σε `getActiveSession`.

### Known limitations
- Το web UI δεν καλεί ακόμα τα endpoints επίλυσης γρίφων (`/actions`, `/answer`) ούτε το `/progress`.
- Η επικύρωση απαντήσεων χρησιμοποιεί τα snapshots μόνο στον γρίφο εξωτερικών δεδομένων· η πλήρης ενσωμάτωση παραμένει εκκρεμής (βλ. ADR-0001).
- Το Open Library δεν χρησιμοποιείται ακόμα από την ροή του παιχνιδιού.

## [0.2.0] - 03-12-2026

Πρώτη εκτελέσιμη έκδοση (Sprint 1): χρήστες, ασφάλεια, ομάδες παικτών, κατάλογος αποστολών, βασικός μηχανισμός σταδίων/στοιχείων και web UI.

### Added
- Εγγραφή, είσοδος, έξοδος χρηστών με BCrypt hashing και session authentication (US-14).
- Έλεγχος πρόσβασης πόρων ομάδας (`401`/`403`), `TeamAccessService` και security integration tests (US-15).
- Δημιουργία ομάδων με κωδικό πρόσκλησης, συμμετοχή μελών και διάκριση `CREATOR`/`MEMBER` (US-16, US-17).
- Domain model, Flyway migrations `V1`–`V6` και αποθήκευση προόδου σε PostgreSQL (US-19, US-20).
- Κοινό ημερολόγιο στοιχείων ομάδας (US-21).
- State machine σταδίων, backend validation πρόσβασης κλειδωμένων σταδίων και PIT mutation testing 100% (US-22, US-23, US-27).
- Web UI για εγγραφή/είσοδο, διαχείριση ομάδων και κατάλογο αποστολών από JSON (US-24, US-25, US-26).

### Fixed
- Προσθήκη PostgreSQL service στο workflow `release.yml` ώστε τα integration tests να εκτελούνται επιτυχώς κατά τη δημιουργία έκδοσης.

## [0.1.0] - 26-11-2026

Πρώτη έκδοση (Sprint 0): υποδομή έργου, project skeleton, CI/CD και τεκμηρίωση ανάλυσης και σχεδίασης.
Δεν περιλαμβάνει ακόμα λειτουργικότητα παιχνιδιού.

### Added

**Αποθετήριο και διαδικασία (US-01, US-02)**
- Αρχικά αρχεία αποθετηρίου: `README.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, `.gitignore`.
- Templates για issues (user story, technical task, bug report) και για pull requests, με πεδίο δήλωσης χρήσης AI.
- Branch protection στον `main`: αλλαγές μόνο με pull request, επιτυχές CI και έγκριση από άλλο μέλος.
- Definition of Done (`docs/DEFINITION_OF_DONE.md`) και AI-usage log (`docs/AI_USAGE_LOG.md`).
- Σύνθεση ομάδας και πρόγραμμα εναλλαγής Scrum Master (`docs/TEAM.md`).
  **Project skeleton και CI (US-03, US-04)**
- Project σε Java 21 και Spring Boot 3.4 με Maven, με πακέτα ανά τομέα (`common`, `external`, `journal`, `mission.domain`, `mission.engine`, `user`).
- `StatusController` (βασικό endpoint ελέγχου λειτουργίας) και `StageState` (καταστάσεις σταδίου αποστολής).
- Ρυθμίσεις `application.yml` και προφίλ δοκιμών `application-test.yml` (βάση H2 στα tests).
- Πρώτα unit tests: `EscapeHubApplicationTests` και `StageStateTest`.
- GitHub Actions: `ci.yml` (μεταγλώττιση, tests και στατική ανάλυση με Checkstyle, SpotBugs και PMD μέσω `mvn verify`) και `pr-checks.yml` (έλεγχος ότι κάθε PR συνδέεται με issue).
- Κανόνες στυλ κώδικα στο `config/checkstyle/checkstyle.xml`.
- Προετοιμασία mutation testing με PIT στο module κανόνων αποστολής (`mission.engine`).
  **Docker και εκδόσεις (US-05)**
- `Dockerfile` με multi-stage build (Maven και JDK 21 για το build, JRE 21 για την εκτέλεση), χρήστη χωρίς δικαιώματα root και healthcheck στο `/actuator/health`.
- `.dockerignore` και `docker-compose.yml` με PostgreSQL 16 και την εφαρμογή, που αναφέρεται μόνο στο image του registry.
- Workflow `release.yml`: σε κάθε tag `v*.*.*` εκτελεί `mvn verify`, δημοσιεύει το Docker image στο GitHub Container Registry (`ghcr.io/tlkcexe/escapehub`) με το ίδιο version tag και δημιουργεί GitHub Release με το `.jar`.
- Τεκμηρίωση της διαδικασίας στο `docs/docker-release.md`.
  **Ορατή έκδοση (US-06)**
- `VersionInfoContributor`: το `/actuator/info` επιστρέφει την έκδοση της εφαρμογής και το Git commit.
- `ActuatorInfoTest`: έλεγχος του endpoint σε κάθε εκτέλεση του CI.
  **Ανάλυση και σχεδίαση (US-07 έως US-13)**
- Θέμα και περίγραμμα της πρώτης αποστολής «Το μυστήριο της Villa Diodati»: τρεις ανεξάρτητες διαδρομές, τέσσερις γρίφοι και τελικό βήμα με συνδυασμό ευρημάτων (`docs/mission-outline.md`).
- Έρευνα των δημόσιων APIs: `docs/apis/Wikidata_API_Research.md` και `docs/apis/OpenLibrary_API_Research.md` (δυνατότητες, όρια χρήσης, User-Agent, μορφή αποκρίσεων).
- Αρχιτεκτονικό σχέδιο (`docs/architecture.md`), πρότυπο ADR (`docs/adr/0000-template.md`) και ADR-0003 για την επιλογή αρχιτεκτονικής.
- Μοντέλο δεδομένων με οντότητες, πεδία και σχέσεις (`docs/data-model.md`).
- Ιεραρχημένο product backlog 63 στοιχείων σε 14 θέματα (epics) για τα Sprints 1–4.
- Τεκμηρίωση παραδοτέων του Sprint 0 και αναφορά ολοκλήρωσης.
<!-- Προγραμματισμένες εκδόσεις: v0.2.0 (Sprint 1), v0.3.0 (Sprint 2),
     v0.4.0 (Sprint 3), v1.0.0 (Sprint 4) -->

[Unreleased]: https://github.com/tlkcexe/escapehub/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/tlkcexe/escapehub/releases/tag/v0.1.0
 
