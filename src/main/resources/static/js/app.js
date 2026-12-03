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
                alert("Επέλεξες: " + mission.title);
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