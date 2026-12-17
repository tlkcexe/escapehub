const missionList = document.getElementById("mission-list");
const missionCount = document.getElementById("mission-count");

const authSection = document.getElementById("auth-section");
const userSection = document.getElementById("user-section");
const missionSection = document.getElementById("mission-section");
const authMessage = document.getElementById("auth-message");
const teamSection = document.getElementById("team-section");
const teamList = document.getElementById("team-list");
const teamMessage = document.getElementById("team-message");


// US-24: Επικοινωνία με το backend

async function apiRequest(url, method = "GET", data = null) {

    const options = {
        method: method,
        credentials: "same-origin",
        headers: {
            "Content-Type": "application/json"
        }
    };

    if (data !== null) {
        options.body = JSON.stringify(data);
    }

    const response = await fetch(url, options);

    const result = await response.json().catch(() => null);

    if (!response.ok) {
        const error = new Error(
            result?.message || "Η ενέργεια απέτυχε."
        );

        error.status = response.status;
        throw error;
    }

    return result;
}


function showMessage(message, success = false) {

    authMessage.textContent = message;

    authMessage.style.color = success
        ? "#65e0b0"
        : "#ff7777";
}


// Εγγραφή χρήστη

document.getElementById("register-form")
    .addEventListener("submit", async (event) => {

        event.preventDefault();

        const username = document
            .getElementById("register-username").value;

        const email = document
            .getElementById("register-email").value;

        const password = document
            .getElementById("register-password").value;

        try {

            await apiRequest("/api/v1/auth/register", "POST", {
                username,
                email,
                password
            });

            showMessage(
                "Η εγγραφή ολοκληρώθηκε. Μπορείς να συνδεθείς.",
                true
            );

            event.target.reset();

        } catch (error) {
            showMessage(error.message);
        }
    });


// Σύνδεση χρήστη

document.getElementById("login-form")
    .addEventListener("submit", async (event) => {

        event.preventDefault();

        const identifier = document
            .getElementById("login-identifier").value;

        const password = document
            .getElementById("login-password").value;

        try {

            const user = await apiRequest(
                "/api/v1/auth/login",
                "POST",
                { identifier, password }
            );

            showMessage("Επιτυχής σύνδεση!", true);

            event.target.reset();

            showLoggedIn(user);

        } catch (error) {
            showMessage(error.message);
        }
    });


// Εμφάνιση συνδεδεμένου χρήστη
function showLoggedIn(user) {

    document.getElementById("username").textContent =
        user.username;

    authSection.hidden = true;
    userSection.hidden = false;
    missionSection.hidden = false;
    teamSection.hidden = false;

    loadMissions();
    loadTeams();
}

function showLoggedOut() {

    authSection.hidden = false;
    userSection.hidden = true;
    missionSection.hidden = true;
    teamSection.hidden = true;

    missionList.replaceChildren();
    missionCount.textContent = "0";

    teamList.replaceChildren();
    teamMessage.textContent = "";

    document.getElementById("create-team-form").reset();
    document.getElementById("join-team-form").reset();

    document.getElementById("username").textContent = "";
}


// Αποσύνδεση

document.getElementById("logout-button")
    .addEventListener("click", async () => {

        try {

            await apiRequest("/api/v1/auth/logout", "POST");

            showLoggedOut();

            showMessage("Αποσυνδέθηκες επιτυχώς.", true);

        } catch (error) {
            showMessage(error.message);
        }
    });


// Έλεγχος ενεργής σύνδεσης

async function checkCurrentUser() {

    try {

        const user = await apiRequest("/api/v1/auth/me");

        showLoggedIn(user);

    } catch (error) {

        showLoggedOut();

        if (error.status !== 401) {
            showMessage(error.message);
        }
    }
}


// US-25: Κατάλογος αποστολών

async function loadMissions() {

    try {

        const response = await fetch("/api/v1/missions");

        if (!response.ok) {
            throw new Error("Αποτυχία φόρτωσης αποστολών");
        }

        const missions = await response.json();

        if (missionSection.hidden) {
            return;
        }

        missionCount.textContent = missions.length;

        missionList.innerHTML = "";

        missions.forEach(mission => {

            const card = document.createElement("div");
            card.className = "mission-card";

            const title = document.createElement("h3");
            title.textContent = mission.title;

            const description = document.createElement("p");
            description.textContent = mission.description;

            const routes = document.createElement("p");
            routes.textContent =
                "Διαδρομές: " + mission.routeCount;

            const sources = document.createElement("p");
            sources.textContent =
                "Πηγές: " + (mission.sources || []).join(", ");

            const button = document.createElement("button");
            button.textContent = "Επιλογή αποστολής";

            button.addEventListener("click", () => {
                openExploration(mission);
            });

            card.append(
                title,
                description,
                routes,
                sources,
                button
            );

            missionList.appendChild(card);
        });

    } catch (error) {

        missionList.textContent = error.message;

        console.error(error);
    }
}


document.addEventListener(
    "DOMContentLoaded",
    checkCurrentUser
);

// US-24: Διαχείριση ομάδων

function showTeamMessage(message, success = false) {

    teamMessage.textContent = message;

    teamMessage.style.color = success
        ? "#65e0b0"
        : "#ff7777";
}


// UC-03: Δημιουργία ομάδας

document.getElementById("create-team-form")
    .addEventListener("submit", async (event) => {

        event.preventDefault();

        const name = document
            .getElementById("team-name")
            .value.trim();

        if (name.length < 3 || name.length > 100) {
            showTeamMessage(
                "Το όνομα πρέπει να έχει 3 έως 100 χαρακτήρες."
            );
            return;
        }

        try {

            const team = await apiRequest(
                "/api/v1/teams",
                "POST",
                { name }
            );

            showTeamMessage(
                "Η ομάδα δημιουργήθηκε επιτυχώς! " +
                "Κωδικός πρόσκλησης: " + team.inviteCode,
                true
            );

            event.target.reset();

            await loadTeams();

        } catch (error) {
            showTeamMessage(error.message);
        }
    });


// UC-04: Συμμετοχή σε ομάδα

document.getElementById("join-team-form")
    .addEventListener("submit", async (event) => {

        event.preventDefault();

        const inviteCode = document
            .getElementById("invite-code")
            .value.trim().toUpperCase();

        if (inviteCode.length < 4 ||
            inviteCode.length > 16) {

            showTeamMessage(
                "Μη έγκυρος κωδικός πρόσκλησης."
            );
            return;
        }

        try {

            const team = await apiRequest(
                "/api/v1/teams/join",
                "POST",
                { inviteCode }
            );

            showTeamMessage(
                "Έγινες μέλος της ομάδας: " + team.name,
                true
            );

            event.target.reset();

            await loadTeams();

        } catch (error) {
            showTeamMessage(error.message);
        }
    });


// Εμφάνιση ομάδων και μελών

async function loadTeams() {

    try {

        const teams = await apiRequest("/api/v1/teams");

        if (teamSection.hidden) {
            return;
        }

        teamList.replaceChildren();

        if (teams.length === 0) {

            teamList.textContent =
                "Δεν συμμετέχεις σε κάποια ομάδα.";

            return;
        }

        teams.forEach(team => {

            const card = document.createElement("div");
            card.className = "team-card";

            const title = document.createElement("h3");
            title.textContent = team.name;

            const code = document.createElement("p");
            code.textContent =
                "Κωδικός πρόσκλησης: " + team.inviteCode;

            const role = document.createElement("p");
            role.textContent = "Ρόλος: " +
                (team.myRole === "CREATOR"
                    ? "Δημιουργός"
                    : "Μέλος");

            const membersTitle = document.createElement("h4");
            membersTitle.textContent =
                "Μέλη ομάδας: " + team.members.length;

            const membersList = document.createElement("ul");
            membersList.className = "team-members";

            team.members.forEach(member => {

                const item = document.createElement("li");

                const memberRole =
                    member.role === "CREATOR"
                        ? "Δημιουργός"
                        : "Μέλος";

                item.textContent =
                    member.username + " - " + memberRole;

                membersList.appendChild(item);
            });

            card.append(
                title,
                code,
                role,
                membersTitle,
                membersList
            );

            teamList.appendChild(card);
        });

    } catch (error) {

        if (!teamSection.hidden) {
            showTeamMessage(error.message);
        }
    }
}


// Ανανέωση ομάδων

document.getElementById("refresh-teams")
    .addEventListener("click", loadTeams);
let explorationMission = null;
let explorationSessionId = null;

function openExploration(mission) {
    explorationMission = mission;
    explorationSessionId = null;

    const section = document.getElementById(
        "exploration-section"
    );

    section.hidden = false;

    section.querySelector("h2").textContent =
        "Εξερεύνηση: " + mission.title;

    document.getElementById(
        "exploration-routes"
    ).replaceChildren();

    document.getElementById(
        "exploration-results"
    ).replaceChildren();

    document.getElementById(
        "exploration-journal"
    ).replaceChildren();

    document.getElementById(
        "exploration-message"
    ).textContent = "";

    section.scrollIntoView({
        behavior: "smooth"
    });
    loadExplorationTeams();
}
async function loadExplorationTeams() {
    const select = document.getElementById(
        "exploration-team"
    );

    const message = document.getElementById(
        "exploration-message"
    );

    select.replaceChildren();

    try {
        const teams = await apiRequest("/api/v1/teams");

        if (teams.length === 0) {
            message.textContent =
                "Πρέπει πρώτα να δημιουργήσεις ή να συμμετάσχεις σε ομάδα.";
            return;
        }

        teams.forEach(team => {
            const option = document.createElement("option");

            option.value = team.id;
            option.textContent = team.name;

            select.appendChild(option);
        });

    } catch (error) {
        message.textContent = error.message;
    }
}
async function startExploration() {
    const teamId = document.getElementById(
        "exploration-team"
    ).value;

    const message = document.getElementById(
        "exploration-message"
    );

    if (!teamId || !explorationMission) {
        message.textContent =
            "Επίλεξε ομάδα και αποστολή.";
        return;
    }

    const missionId = explorationMission.databaseId;

    if (!missionId) {
        message.textContent =
            "Η αποστολή δεν είναι διαθέσιμη στη βάση.";
        return;
    }

    try {
        let session;

        try {
            session = await apiRequest(
                `/api/v1/teams/${teamId}/missions/${missionId}/active`
            );
        } catch (error) {
            if (error.status !== 404) {
                throw error;
            }

            session = await apiRequest(
                `/api/v1/teams/${teamId}/missions/${missionId}/start`,
                "POST"
            );
        }

        explorationSessionId = session.id;

        message.textContent =
            "Η εξερεύνηση ξεκίνησε!";

        await loadExplorationRoutes();
        await loadExplorationJournal();

    } catch (error) {
        message.textContent = error.message;
    }
}
async function openExplorationStage(stageId) {
    const container = document.getElementById(
        "exploration-stages"
    );

    try {
        const stage = await apiRequest(
            `/api/v1/sessions/${explorationSessionId}/stages/${stageId}`
        );
        // US-50: Εμφάνιση συνεργατικού γρίφου

        const collaborativePuzzles = stage.collaborativePuzzles || [];

        if (collaborativePuzzles.length > 0) {

            await loadCollaborativePuzzle(
                collaborativePuzzles[0].id
            );

        } else {

            collaborativePuzzleId = null;

            document.getElementById(
                "collaborative-puzzle-section"
            ).hidden = true;
        }

        let details = document.getElementById(
            "exploration-stage-details"
        );

        if (!details) {
            details = document.createElement("div");
            details.id = "exploration-stage-details";
            container.appendChild(details);
        }

        details.innerHTML = "";
        details.className = "exploration-result";

        const title = document.createElement("h4");
        title.textContent = stage.title;

        const description = document.createElement("p");
        description.textContent = stage.description || "";

        details.appendChild(title);
        details.appendChild(description);

    } catch (error) {
        document.getElementById(
            "exploration-message"
        ).textContent = error.message;
    }
}
async function loadExplorationStages(routeId) {
    const container = document.getElementById(
        "exploration-stages"
    );

    container.textContent = "Φόρτωση σταδίων...";

    try {
        const stages = await apiRequest(
            `/api/v1/sessions/${explorationSessionId}/routes/${routeId}/stages`
        );

        container.innerHTML = "";

        if (stages.length === 0) {
            container.textContent =
                "Δεν υπάρχουν προσβάσιμα στάδια.";
            return;
        }

        stages.forEach(stage => {
            const button = document.createElement("button");

            button.type = "button";
            button.textContent = stage.title;

            button.addEventListener("click", () => {
                openExplorationStage(stage.id);
            });

            container.appendChild(button);
        });

    } catch (error) {
        container.textContent = error.message;
    }
}
async function loadExplorationRoutes() {
    const container = document.getElementById(
        "exploration-routes"
    );

    const routes = await apiRequest(
        `/api/v1/sessions/${explorationSessionId}/routes`
    );

    container.innerHTML = "";

    if (routes.length === 0) {
        container.textContent =
            "Δεν υπάρχουν διαθέσιμες διαδρομές.";
        return;
    }

    routes.forEach(route => {
        const button = document.createElement("button");

        button.type = "button";
        button.textContent =
            route.title + " - " + route.state;

        button.addEventListener("click", () => {
            loadExplorationStages(route.id);
        });

        container.appendChild(button);
    });

    const stages = document.createElement("div");
    stages.id = "exploration-stages";
    container.appendChild(stages);
}

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById(
        "start-exploration"
    ).addEventListener("click", startExploration);
});
async function searchExploration(event) {
    event.preventDefault();

    const query = document.getElementById(
        "exploration-query"
    ).value.trim();

    const results = document.getElementById(
        "exploration-results"
    );

    if (!query) {
        return;
    }

    results.textContent = "Αναζήτηση...";

    try {
        const response = await fetch(
            "/api/v1/wikidata/search?query=" +
            encodeURIComponent(query)
        );

        if (!response.ok) {
            throw new Error("Αποτυχία αναζήτησης.");
        }

        const data = await response.json();

        results.replaceChildren();

        if (data.length === 0) {
            results.textContent =
                "Δεν βρέθηκαν αποτελέσματα.";
            return;
        }

        data.forEach(item => {
            const card = document.createElement("div");
            card.className = "exploration-result";

            const title = document.createElement("h4");
            title.textContent = item.label || item.id;

            const description = document.createElement("p");
            description.textContent =
                item.description || "Χωρίς περιγραφή";

            card.appendChild(title);
            card.appendChild(description);
            const saveButton = document.createElement("button");

            saveButton.type = "button";
            saveButton.textContent = "Καταχώριση στο ημερολόγιο";

            saveButton.addEventListener("click", () => {
                saveExplorationFinding(item);
            });

            card.appendChild(saveButton);

            results.appendChild(card);
        });

    } catch (error) {
        results.textContent = error.message;
    }
}

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById(
        "exploration-search-form"
    ).addEventListener("submit", searchExploration);
});
async function loadExplorationJournal() {
    const container = document.getElementById(
        "exploration-journal"
    );

    if (!explorationSessionId) {
        return;
    }

    try {
        const evidence = await apiRequest(
            `/api/v1/sessions/${explorationSessionId}/journal`
        );

        const findings = await apiRequest(
            `/api/v1/sessions/${explorationSessionId}/journal/findings`
        );

        const entries = [...evidence, ...findings];

        entries.sort((a, b) =>
            new Date(a.collectedAt) - new Date(b.collectedAt)
        );

        container.replaceChildren();

        if (entries.length === 0) {
            container.textContent =
                "Δεν υπάρχουν καταχωρισμένα ευρήματα.";
            return;
        }

        entries.forEach(entry => {
            const item = document.createElement("p");

            item.className = "exploration-result";

            const title = document.createElement("h4");
            title.textContent = entry.title;

            const description = document.createElement("p");
            description.textContent = entry.description || "";

            const date = document.createElement("small");
            date.textContent = new Date(
                entry.collectedAt
            ).toLocaleString("el-GR");

            item.appendChild(title);
            item.appendChild(description);
            item.appendChild(date);

            container.appendChild(item);
        });

    } catch (error) {
        container.textContent = error.message;
    }
}
async function saveExplorationFinding(item) {
    const message = document.getElementById(
        "exploration-message"
    );

    if (!explorationSessionId) {
        message.textContent =
            "Πρέπει πρώτα να ξεκινήσεις την εξερεύνηση.";
        return;
    }

    try {
        await apiRequest(
            `/api/v1/sessions/${explorationSessionId}/journal/findings`,
            "POST",
            {
                sourceId: item.id,
                title: item.label || item.id,
                description: item.description || ""
            }
        );

        message.textContent =
            "Το εύρημα καταχωρίστηκε επιτυχώς!";

        await loadExplorationJournal();

    } catch (error) {
        if (error.status === 409) {
            message.textContent =
                "Το εύρημα έχει ήδη καταχωριστεί.";
        } else {
            message.textContent = error.message;
        }
    }
}
// US-50: Ανανέωση κοινού ημερολογίου

document.getElementById("refresh-journal")
    .addEventListener("click", async () => {

        if (!explorationSessionId) {
            document.getElementById(
                "exploration-journal"
            ).textContent =
                "Ξεκίνησε πρώτα την εξερεύνηση.";
            return;
        }

        await loadExplorationJournal();
    });
// US-50: Συνεργατικός γρίφος

let collaborativePuzzleId = null;

async function loadCollaborativePuzzle(puzzleId) {

    collaborativePuzzleId = puzzleId;

    const section = document.getElementById(
        "collaborative-puzzle-section"
    );

    const message = document.getElementById(
        "collaborative-puzzle-message"
    );

    section.hidden = false;

    try {
        const data = await apiRequest(
            `/api/v1/sessions/${explorationSessionId}/puzzles/${puzzleId}/contributions`
        );

        renderCollaborativePuzzle(data);

    } catch (error) {
        message.textContent = error.message;
    }
}

function renderCollaborativePuzzle(data) {

    document.getElementById(
        "collaborative-puzzle-status"
    ).textContent = data.solved
        ? "Ο γρίφος ολοκληρώθηκε!"
        : "Ο γρίφος βρίσκεται σε εξέλιξη.";

    document.getElementById(
        "collaborative-puzzle-pending"
    ).textContent =
        "Εκκρεμούν: " +
        (data.pendingParts.join(", ") || "Κανένα μέρος");

    const select = document.getElementById(
        "collaborative-part"
    );

    select.replaceChildren();

    data.pendingParts.forEach(part => {

        const option = document.createElement("option");

        option.value = part;
        option.textContent = part;

        select.appendChild(option);
    });

    document.getElementById(
        "collaborative-puzzle-form"
    ).hidden = data.solved;

    document.getElementById(
        "collaborative-puzzle-message"
    ).textContent = data.clue
        ? data.message + " Στοιχείο: " + data.clue
        : data.message;
}
// US-50: Υποβολή απάντησης

document.getElementById("collaborative-puzzle-form")
    .addEventListener("submit", async (event) => {

        event.preventDefault();

        if (!explorationSessionId || !collaborativePuzzleId) {
            return;
        }

        const message = document.getElementById(
            "collaborative-puzzle-message"
        );

        try {
            const data = await apiRequest(
                `/api/v1/sessions/${explorationSessionId}/puzzles/${collaborativePuzzleId}/contributions`,
                "POST",
                {
                    partKey: document.getElementById(
                        "collaborative-part"
                    ).value,

                    answer: document.getElementById(
                        "collaborative-answer"
                    ).value.trim()
                }
            );

            renderCollaborativePuzzle(data);

            document.getElementById(
                "collaborative-answer"
            ).value = "";

        } catch (error) {
            message.textContent = error.message;
        }
    })
// US-50: Ανανέωση συνεργατικού γρίφου

document.getElementById("refresh-collaborative-puzzle")
    .addEventListener("click", async () => {

        if (explorationSessionId && collaborativePuzzleId) {
            await loadCollaborativePuzzle(collaborativePuzzleId);
        }
    });