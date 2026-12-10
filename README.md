# EscapeHub

Πλατφόρμα συνεργατικών αποστολών μυστηρίου (escape-room) με ανοιχτά δεδομένα.

Οι παίκτες, μόνοι ή σε ομάδα, εξερευνούν μη γραμμικές διαδρομές, συλλέγουν στοιχεία σε κοινό
ημερολόγιο και λύνουν γρίφους χρησιμοποιώντας πραγματικά δεδομένα από δημόσια APIs
(Wikidata, Open Library). Πρώτη αποστολή: **«Το μυστήριο της Villa Diodati»**.

> **Κατάσταση:** Sprint 2 ολοκληρώθηκε. Τρέχουσα έκδοση: **v0.3.0**. Λειτουργούν οι λογαριασμοί,
> οι ομάδες, η έναρξη και συνέχιση αποστολής, η εξερεύνηση διαδρομών, το κοινό ημερολόγιο και οι
> γρίφοι (μέσω REST API). Το UI επίλυσης γρίφων είναι στα επόμενα sprints.

## Τι υπάρχει σήμερα

| Τομέας | Κατάσταση |
|---|---|
| Εγγραφή, είσοδος, έξοδος χρηστών | Έτοιμο (API και UI) |
| Ομάδες με κωδικό πρόσκλησης, ρόλοι `CREATOR`/`MEMBER` | Έτοιμο (API και UI) |
| Κατάλογος αποστολών, έναρξη και συνέχιση αποστολής | Έτοιμο (API και UI) |
| Διαδρομές, στάδια, κοινό ημερολόγιο και ευρήματα | Έτοιμο (API και UI) |
| Αναζήτηση στο Wikidata | Έτοιμο (API και UI) |
| Διαδοχικοί γρίφοι και γρίφος εξωτερικών δεδομένων | Έτοιμο στο API, χωρίς UI |
| Λειτουργία `LIVE`/`SNAPSHOT` εξωτερικών APIs | Έτοιμο |
| Open Library | Υπάρχει client και mapper, δεν έχει συνδεθεί ακόμα στο παιχνίδι |

## Τεχνολογίες

| Τομέας | Επιλογή |
|---|---|
| Backend | Java 21 + Spring Boot 3.4 (Maven) |
| Βάση δεδομένων | PostgreSQL (Flyway migrations) |
| Frontend | Στατικό HTML/CSS/JavaScript μέσα στην εφαρμογή |
| Tests | JUnit, Mockito, Spring Boot Test, PIT (mutation testing) |
| Στατική ανάλυση | Checkstyle, SpotBugs, PMD |
| CI/CD | GitHub Actions |
| Containers | Docker, Docker Compose |
| Εξωτερικά APIs | Wikidata, Open Library |

## Εγκατάσταση και εκτέλεση

### Εκτέλεση με Docker

Απαιτείται Docker (π.χ. Docker Desktop). Η εφαρμογή μαζί με τη βάση PostgreSQL εκτελείται με:

```bash
docker compose up
```

Για συγκεκριμένη έκδοση (το image κατεβαίνει από το GitHub Container Registry):

```bash
IMAGE_TAG=v0.3.0 docker compose up
```

Στα Windows PowerShell: `$env:IMAGE_TAG="v0.3.0"; docker compose up`.

Μετά την εκκίνηση:

- Εφαρμογή (web UI): <http://localhost:8080>
- Έλεγχος υγείας: <http://localhost:8080/actuator/health>
- Έκδοση και commit της εφαρμογής που εκτελείται: <http://localhost:8080/actuator/info>

Για τερματισμό:

```bash
docker compose down
```

Για να μηδενίσεις και τη βάση δεδομένων, πρόσθεσε `-v`.

### Εκτέλεση του τρέχοντος κώδικα (χωρίς release)

Το image `latest` ενημερώνεται μόνο όταν γίνεται tag. Για να τρέξεις τον κώδικα που έχεις στον φάκελο:

```bash
docker build -t ghcr.io/tlkcexe/escapehub:latest .
docker compose up --pull never
```

### Εκτέλεση για ανάπτυξη

Απαιτούνται Java 21, Maven και μια PostgreSQL (οι προεπιλεγμένες ρυθμίσεις βρίσκονται στο
`src/main/resources/application.yml` και αλλάζουν με τις μεταβλητές `DB_URL`, `DB_USER`, `DB_PASSWORD`).
Μια έτοιμη βάση ξεκινά με `docker compose up db`.

```bash
mvn spring-boot:run
```

Μεταγλώττιση, tests και στατική ανάλυση (όπως στο CI):

```bash
mvn -B verify
```

### Ρυθμίσεις εξωτερικών APIs

| Μεταβλητή | Προεπιλογή | Περιγραφή |
|---|---|---|
| `EXTERNAL_API_MODE` | `SNAPSHOT` | `SNAPSHOT`: σταθερές αποκρίσεις από αποθηκευμένα snapshots. `LIVE`: κλήσεις στα πραγματικά APIs. |

Η απόφαση περιγράφεται στο [ADR-0001](docs/adr/ADR-0001-snapshot-strategy.md).

## Βασικά endpoints

Όλα τα endpoints εκτός από τα `register`/`login` απαιτούν σύνδεση.

| Μέθοδος | Διαδρομή | Σκοπός |
|---|---|---|
| POST | `/api/v1/auth/register`, `/login`, `/logout` | Λογαριασμός και session |
| POST | `/api/v1/teams`, `/api/v1/teams/join` | Δημιουργία και συμμετοχή σε ομάδα |
| GET | `/api/v1/missions` | Κατάλογος αποστολών |
| POST | `/api/v1/teams/{teamId}/missions/{missionId}/start` | Έναρξη αποστολής (μόνο `CREATOR`) |
| GET | `/api/v1/teams/{teamId}/missions/{missionId}/active` | Ενεργή session της ομάδας |
| GET | `/api/v1/sessions/{sessionId}/routes`, `/progress` | Διαδρομές και πρόοδος |
| POST | `/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/actions` | Ενέργεια σε διαδοχικό γρίφο |
| POST | `/api/v1/sessions/{sessionId}/puzzles/{puzzleId}/answer` | Απάντηση σε γρίφο εξωτερικών δεδομένων |
| GET | `/api/v1/wikidata/search?query=...` | Αναζήτηση στο Wikidata |

## Εκδόσεις

Οι εκδόσεις ακολουθούν Semantic Versioning και κάθε Sprint Review αντιστοιχεί σε tag και GitHub release.
Σε κάθε push tag της μορφής `v*.*.*`, το workflow `release.yml` εκτελεί `mvn verify`, δημοσιεύει το Docker
image στο `ghcr.io/tlkcexe/escapehub` με το ίδιο tag και δημιουργεί το GitHub Release με το `.jar`.
Οι αλλαγές κάθε έκδοσης περιγράφονται στο [CHANGELOG](CHANGELOG.md).

## Τεκμηρίωση

- [Πώς δουλεύουμε (CONTRIBUTING)](CONTRIBUTING.md)
- [Ομάδα και Scrum Master](docs/TEAM.md)
- [Definition of Done](docs/DEFINITION_OF_DONE.md)
- [AI usage log](docs/AI_USAGE_LOG.md)
- [Αρχιτεκτονική](docs/architecture.md) και [αποφάσεις αρχιτεκτονικής (ADR)](docs/adr/)
- [Μοντέλο δεδομένων](docs/data-model.md)
- [Περίγραμμα αποστολής Villa Diodati](docs/mission-outline.md)
- Έρευνα APIs: [Wikidata](docs/apis/Wikidata_API_Research.md), [Open Library](docs/apis/OpenLibrary_API_Research.md)
- [Docker και διαδικασία release](docs/docker-release.md)
- [Αναφορά PIT (Sprint 1)](docs/sprint1-pit-report.md)
- [Ιστορικό εκδόσεων (CHANGELOG)](CHANGELOG.md)

## Ομάδα

Βλ. [docs/TEAM.md](docs/TEAM.md).
 
