const API_BASE = "/api";

const searchForm = document.getElementById("search-form");
const searchStatus = document.getElementById("search-status");
const favoritesStatus = document.getElementById("favorites-status");
const resultsEl = document.getElementById("results");
const favoritesEl = document.getElementById("favorites");
const favCountEl = document.getElementById("favCount");

document.querySelectorAll(".tab-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
        document.querySelectorAll(".tab-btn").forEach((b) => b.classList.remove("active"));
        document.querySelectorAll(".tab-panel").forEach((p) => p.classList.remove("active"));
        btn.classList.add("active");
        document.getElementById(`${btn.dataset.tab}-tab`).classList.add("active");
        if (btn.dataset.tab === "favorites") {
            loadFavorites();
        }
    });
});

document.getElementById("locate-btn").addEventListener("click", () => {
    if (!navigator.geolocation) {
        searchStatus.textContent = "Geolocation is not supported by this browser.";
        return;
    }
    navigator.geolocation.getCurrentPosition(
        (pos) => {
            document.getElementById("latitude").value = pos.coords.latitude.toFixed(6);
            document.getElementById("longitude").value = pos.coords.longitude.toFixed(6);
        },
        () => {
            searchStatus.textContent = "Could not read your location.";
        }
    );
});

searchForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const params = new URLSearchParams({
        latitude: document.getElementById("latitude").value,
        longitude: document.getElementById("longitude").value,
        radiusKm: document.getElementById("radiusKm").value,
        when: document.getElementById("when").value,
        limit: document.getElementById("limit").value
    });

    searchStatus.textContent = "Searching...";
    resultsEl.innerHTML = "";

    try {
        const res = await fetch(`${API_BASE}/events/search?${params.toString()}`);
        if (!res.ok) {
            throw new Error(`Search failed (HTTP ${res.status})`);
        }
        const data = await res.json();
        renderResults(data.events || []);
        searchStatus.textContent = `${data.events.length} event(s) found` +
            (data.total ? ` of ${data.total} total` : "");
    } catch (err) {
        searchStatus.textContent = err.message;
    }
});

function renderResults(events) {
    resultsEl.innerHTML = "";
    events.forEach((event) => resultsEl.appendChild(buildSearchCard(event)));
}

function buildSearchCard(event) {
    const card = document.createElement("div");
    card.className = "event-card";

    card.innerHTML = `
        ${event.imageUrl ? `<img class="thumb" src="${event.imageUrl}" alt="">` : ""}
        <div class="body">
            <h3>${escapeHtml(event.name)}</h3>
            <div class="meta">${formatDate(event.startsAt)}</div>
            <div class="meta">${escapeHtml(event.venueName || event.city || "")}</div>
            <div class="tag-row">
                ${event.categoryName ? `<span class="pill">${escapeHtml(event.categoryName)}</span>` : ""}
                ${event.isFree ? `<span class="pill free">Free</span>` : ""}
                ${event.distanceKm != null ? `<span class="pill">${event.distanceKm.toFixed(1)} km</span>` : ""}
            </div>
            <div class="card-actions">
                <button class="save-btn" ${event.alreadySaved ? "disabled" : ""}>
                    ${event.alreadySaved ? "Saved" : "Save to favorites"}
                </button>
            </div>
        </div>
    `;

    const saveBtn = card.querySelector(".save-btn");
    saveBtn.addEventListener("click", async () => {
        saveBtn.disabled = true;
        saveBtn.textContent = "Saving...";
        try {
            await saveFavorite(event);
            saveBtn.textContent = "Saved";
            refreshFavoriteCount();
        } catch (err) {
            saveBtn.disabled = false;
            saveBtn.textContent = "Save to favorites";
            alert(err.message);
        }
    });

    return card;
}

async function saveFavorite(event) {
    const res = await fetch(`${API_BASE}/favorites`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            externalEventId: event.externalEventId,
            name: event.name,
            startsAt: event.startsAt,
            endsAt: event.endsAt,
            venueName: event.venueName,
            city: event.city,
            categoryKey: event.categoryKey,
            categoryName: event.categoryName,
            imageUrl: event.imageUrl,
            latitude: event.latitude,
            longitude: event.longitude,
            isFree: event.isFree,
            currency: event.currency,
            minPriceMinor: event.minPriceMinor,
            notes: ""
        })
    });
    if (!res.ok) {
        const body = await res.json().catch(() => ({}));
        throw new Error(body.message || `Could not save event (HTTP ${res.status})`);
    }
}

async function loadFavorites() {
    favoritesStatus.textContent = "Loading...";
    favoritesEl.innerHTML = "";
    try {
        const res = await fetch(`${API_BASE}/favorites`);
        const favorites = await res.json();
        renderFavorites(favorites);
        favoritesStatus.textContent = `${favorites.length} saved event(s)`;
        favCountEl.textContent = favorites.length;
    } catch (err) {
        favoritesStatus.textContent = "Could not load favorites.";
    }
}

function refreshFavoriteCount() {
    fetch(`${API_BASE}/favorites`)
        .then((res) => res.json())
        .then((favorites) => (favCountEl.textContent = favorites.length))
        .catch(() => {});
}

function renderFavorites(favorites) {
    favoritesEl.innerHTML = "";
    favorites.forEach((fav) => favoritesEl.appendChild(buildFavoriteCard(fav)));
}

function buildFavoriteCard(fav) {
    const card = document.createElement("div");
    card.className = "event-card";

    card.innerHTML = `
        ${fav.imageUrl ? `<img class="thumb" src="${fav.imageUrl}" alt="">` : ""}
        <div class="body">
            <h3>${escapeHtml(fav.name)}</h3>
            <div class="meta">${formatDate(fav.startsAt)}</div>
            <div class="meta">${escapeHtml(fav.venueName || fav.city || "")}</div>
            <textarea class="notes-box" placeholder="Add a note...">${escapeHtml(fav.notes || "")}</textarea>
            <div class="card-actions">
                <button class="save-note-btn">Save note</button>
                <button class="remove-btn">Remove</button>
            </div>
        </div>
    `;

    card.querySelector(".save-note-btn").addEventListener("click", async (ev) => {
        const notes = card.querySelector(".notes-box").value;
        ev.target.textContent = "Saving...";
        try {
            await fetch(`${API_BASE}/favorites/${fav.id}`, {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ notes })
            });
            ev.target.textContent = "Saved";
            setTimeout(() => (ev.target.textContent = "Save note"), 1200);
        } catch (err) {
            ev.target.textContent = "Save note";
            alert("Could not save note.");
        }
    });

    card.querySelector(".remove-btn").addEventListener("click", async () => {
        if (!confirm(`Remove "${fav.name}" from favorites?`)) {
            return;
        }
        await fetch(`${API_BASE}/favorites/${fav.id}`, { method: "DELETE" });
        loadFavorites();
    });

    return card;
}

function formatDate(iso) {
    if (!iso) return "Date TBA";
    const d = new Date(iso);
    if (isNaN(d.getTime())) return iso;
    return d.toLocaleString(undefined, {
        weekday: "short", month: "short", day: "numeric", hour: "2-digit", minute: "2-digit"
    });
}

function escapeHtml(value) {
    if (value == null) return "";
    const div = document.createElement("div");
    div.textContent = value;
    return div.innerHTML;
}

refreshFavoriteCount();
