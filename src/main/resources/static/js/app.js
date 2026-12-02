
const missionList = document.getElementById("mission-list");
const missionCount = document.getElementById("mission-count");

async function loadMissions() {
    try {
        const response = await fetch("/api/v1/missions");

        if (!response.ok) {
            throw new Error("Αποτυχία φόρτωσης αποστολών");
        }

        const missions = await response.json();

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

            const button = document.createElement("button");
            button.textContent = "Επιλογή αποστολής";

            button.addEventListener("click", () => {
                alert("Επέλεξες: " + mission.title);
            });

            const sources = document.createElement("p");
            sources.textContent =
                "Πηγές: " + (mission.sources || []).join(", ");

            card.append(title, description, routes, sources, button);

            card.append(title, description, routes, button);
            missionList.appendChild(card);
        });

    } catch (error) {
        missionList.textContent = error.message;
        console.error(error);
    }
}

document.addEventListener("DOMContentLoaded", loadMissions);
