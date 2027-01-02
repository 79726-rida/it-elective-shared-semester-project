const API_BASE = "/api";

const searchForm = document.getElementById("search-form");
const searchStatus = document.getElementById("search-status");
const favoritesStatus = document.getElementById("favorites-status");
const resultsEl = document.getElementById("results");
const favoritesEl = document.getElementById("favorites");
const favCountEl = document.getElementById("favCount");

let currentUser = null;
let savedEventIds = new Set();
let savedFavorites = [];

async function api(path, method = "GET", body) {
    const res = await fetch(`${API_BASE}${path}`, {
        method,
        headers: body ? { "Content-Type": "application/json" } : {},
        body: body ? JSON.stringify(body) : undefined
    });
    const text = await res.text();
    let data = null;
    try {
        data = text ? JSON.parse(text) : null;
    } catch {
    }
    if (res.status === 401 && currentUser) {
        setUser(null);
    }
    if (!res.ok) {
        const fields = Object.entries(data?.fieldErrors || {});
        const details = fields.map(([field, message]) => `${field} ${message}`).join(", ");
        const error = new Error(details || data?.message || `Request failed (HTTP ${res.status})`);
        error.status = res.status;
        error.fieldErrors = data?.fieldErrors || {};
        throw error;
    }
    return data;
}

function showTab(name) {
    document.querySelectorAll(".tab-btn").forEach((btn) => {
        const active = btn.dataset.tab === name;
        btn.classList.toggle("active", active);
        if (active) {
            btn.setAttribute("aria-current", "page");
        } else {
            btn.removeAttribute("aria-current");
        }
    });
    document.querySelectorAll(".tab-panel").forEach((panel) => {
        panel.classList.toggle("active", panel.id === `${name}-tab`);
    });
    if (name === "favorites") {
        loadFavorites();
    }
}

document.querySelectorAll(".tab-btn").forEach((btn) => {
    btn.addEventListener("click", () => showTab(btn.dataset.tab));
});

document.querySelectorAll("[data-go]").forEach((link) => {
    link.addEventListener("click", () => {
        showTab(link.dataset.go);
        window.scrollTo(0, 0);
    });
});

const MY_LOCATION = "me";
const PAGE_SIZE = 20;
const locationSelect = document.getElementById("location");
const locateBtn = document.getElementById("locate-btn");
const searchBtn = document.getElementById("search-btn");
let lastCity = locationSelect.value;
let myPosition = null;

locationSelect.addEventListener("change", () => {
    if (locationSelect.value === MY_LOCATION) {
        useMyLocation();
    } else {
        lastCity = locationSelect.value;
    }
});

locateBtn.addEventListener("click", useMyLocation);

async function useMyLocation() {
    locationSelect.value = MY_LOCATION;
    searchBtn.disabled = true;
    locateBtn.disabled = true;
    searchStatus.textContent = "Finding your location...";
    try {
        myPosition = await currentPosition();
        startSearch();
    } catch (err) {
        locationSelect.value = lastCity;
        searchStatus.textContent = `${err.message} Please choose a city instead.`;
    } finally {
        searchBtn.disabled = false;
        locateBtn.disabled = false;
    }
}

function currentPosition() {
    return new Promise((resolve, reject) => {
        if (!navigator.geolocation) {
            reject(new Error("This browser cannot share your location."));
            return;
        }
        navigator.geolocation.getCurrentPosition(
            (pos) => resolve({ latitude: pos.coords.latitude.toFixed(4), longitude: pos.coords.longitude.toFixed(4) }),
            (err) => reject(new Error(err.code === err.PERMISSION_DENIED
                ? "Location access is blocked."
                : "Your location could not be found.")),
            { timeout: 10000 }
        );
    });
}

function selectedPlace() {
    if (locationSelect.value === MY_LOCATION) {
        return { ...myPosition, label: "you" };
    }
    const [latitude, longitude] = locationSelect.value.split(",");
    return { latitude, longitude, label: locationSelect.selectedOptions[0].textContent };
}

const loadMoreBtn = document.getElementById("load-more-btn");
let searchParams = null;
let nextCursor = null;
let searchPlace = "";

searchForm.addEventListener("submit", (e) => {
    e.preventDefault();
    startSearch();
});

function startSearch() {
    const place = selectedPlace();
    searchPlace = place.label;
    searchParams = new URLSearchParams({
        latitude: place.latitude,
        longitude: place.longitude,
        radiusKm: document.getElementById("radiusKm").value,
        when: document.getElementById("when").value,
        limit: PAGE_SIZE
    });
    nextCursor = null;
    resultsEl.innerHTML = "";
    loadPage();
}

loadMoreBtn.addEventListener("click", loadPage);

async function loadPage() {
    const params = new URLSearchParams(searchParams);
    if (nextCursor) {
        params.set("cursor", nextCursor);
    }
    const requestedSearch = searchParams;

    searchStatus.textContent = "Searching...";
    loadMoreBtn.hidden = true;
    showSkeletons(resultsEl);
    try {
        const data = await api(`/events/search?${params}`);
        if (requestedSearch !== searchParams) {
            return;
        }
        removeSkeletons(resultsEl);
        nextCursor = data.nextCursor;
        data.events.forEach((event) => resultsEl.appendChild(buildSearchCard(event)));
        const shown = resultsEl.children.length;
        searchStatus.textContent = shown === 0
            ? `No events found near ${searchPlace}. Try a larger radius or another time.`
            : `Showing ${shown}` + (data.total ? ` of ${data.total}` : "") + ` events near ${searchPlace}`;
    } catch (err) {
        if (requestedSearch !== searchParams) {
            return;
        }
        removeSkeletons(resultsEl);
        searchStatus.textContent = `Search failed: ${err.message}`;
    }
    loadMoreBtn.hidden = !nextCursor;
}

function showSkeletons(container) {
    removeSkeletons(container);
    for (let i = 0; i < 4; i++) {
        const skeleton = document.createElement("div");
        skeleton.className = "event-card skeleton";
        skeleton.setAttribute("aria-hidden", "true");
        container.appendChild(skeleton);
    }
}

function removeSkeletons(container) {
    container.querySelectorAll(".skeleton").forEach((el) => el.remove());
}

const PLACEHOLDER_IMAGE = "img/event-placeholder.svg";

function thumbnail(imageUrl) {
    return `<img class="thumb" src="${escapeHtml(imageUrl || PLACEHOLDER_IMAGE)}" alt="">`;
}

function replaceBrokenImage(card) {
    const image = card.querySelector(".thumb");
    image.addEventListener("error", () => (image.src = PLACEHOLDER_IMAGE), { once: true });
}

function buildSearchCard(event) {
    const card = document.createElement("div");
    card.className = "event-card";

    card.innerHTML = `
        ${thumbnail(event.imageUrl)}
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
                <button class="save-btn"></button>
            </div>
            <p class="field-error" role="alert"></p>
        </div>
    `;

    replaceBrokenImage(card);
    const saveBtn = card.querySelector(".save-btn");
    const errorEl = card.querySelector(".field-error");
    saveBtn.dataset.eventId = event.externalEventId;
    if (event.alreadySaved) {
        savedEventIds.add(event.externalEventId);
    }
    updateSaveButton(saveBtn);

    saveBtn.addEventListener("click", () => requireLogin(async () => {
        errorEl.textContent = "";
        saveBtn.disabled = true;
        saveBtn.textContent = "Saving...";
        try {
            await saveFavorite(event);
        } catch (err) {
            if (err.status !== 409) {
                errorEl.textContent = err.message;
            }
        }
        await refreshSavedEvents();
        updateSaveButton(saveBtn);
    }));

    return card;
}

function updateSaveButton(button) {
    const saved = savedEventIds.has(button.dataset.eventId);
    button.disabled = saved;
    button.textContent = saved ? "Saved" : "Save to favorites";
}

function saveFavorite(event) {
    return api("/favorites", "POST", {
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
    });
}

const favoritesFilter = document.getElementById("favorites-filter");
const categorySelect = document.getElementById("fav-category");
const statsEl = document.getElementById("favorites-stats");
let filterTimer = null;
let favoritesRequest = 0;

favoritesFilter.addEventListener("submit", (e) => e.preventDefault());
favoritesFilter.addEventListener("input", () => {
    clearTimeout(filterTimer);
    filterTimer = setTimeout(loadFavorites, 250);
});

async function loadFavorites() {
    const request = ++favoritesRequest;
    favoritesFilter.hidden = !currentUser || savedFavorites.length === 0;
    if (!currentUser) {
        favoritesEl.innerHTML = "";
        statsEl.innerHTML = "";
        favoritesStatus.textContent = "Log in to see the events you saved.";
        return;
    }
    const params = new URLSearchParams({
        q: document.getElementById("fav-q").value,
        category: categorySelect.value,
        sort: document.getElementById("fav-sort").value,
        upcomingOnly: document.getElementById("fav-upcoming").checked
    });
    favoritesStatus.textContent = "Loading...";
    try {
        const [favorites, stats] = await Promise.all([api(`/favorites?${params}`), api("/favorites/stats")]);
        if (request !== favoritesRequest) {
            return;
        }
        renderFavorites(favorites);
        renderStats(stats);
        favoritesStatus.textContent = savedFavorites.length === 0
            ? "Nothing saved yet. Search for events and save the ones you like."
            : `${favorites.length} of ${savedFavorites.length} saved event(s) shown`;
    } catch (err) {
        if (request === favoritesRequest && currentUser) {
            favoritesStatus.textContent = `Could not load favorites: ${err.message}`;
        }
    }
}

function renderStats(stats) {
    statsEl.innerHTML = stats.map((row) => `
        <span class="pill">${escapeHtml(row.categoryName)}: ${row.total}
            (${row.sharePercent}%), ${row.upcoming} upcoming</span>
    `).join("");
}

function updateCategoryOptions() {
    const selected = categorySelect.value;
    const categories = new Map(savedFavorites
        .filter((fav) => fav.categoryKey)
        .map((fav) => [fav.categoryKey, fav.categoryName || fav.categoryKey]));
    categorySelect.innerHTML = `<option value="">All</option>` + [...categories]
        .map(([key, name]) => `<option value="${escapeHtml(key)}">${escapeHtml(name)}</option>`)
        .join("");
    categorySelect.value = categories.has(selected) ? selected : "";
}

async function refreshSavedEvents() {
    try {
        savedFavorites = currentUser ? await api("/favorites") : [];
        savedEventIds = new Set(savedFavorites.map((fav) => fav.externalEventId));
    } catch {
        return;
    }
    favCountEl.textContent = savedEventIds.size;
    updateCategoryOptions();
    document.querySelectorAll(".save-btn").forEach(updateSaveButton);
}

function renderFavorites(favorites) {
    favoritesEl.innerHTML = "";
    favorites.forEach((fav) => favoritesEl.appendChild(buildFavoriteCard(fav)));
}

function buildFavoriteCard(fav) {
    const card = document.createElement("div");
    card.className = "event-card";

    card.innerHTML = `
        ${thumbnail(fav.imageUrl)}
        <div class="body">
            <h3>${escapeHtml(fav.name)}</h3>
            <div class="meta">${formatDate(fav.startsAt)}</div>
            <div class="meta">${escapeHtml(fav.venueName || fav.city || "")}</div>
            ${fav.startsAt ? `<a class="calendar-link" href="${API_BASE}/favorites/${fav.id}/calendar">Add to calendar</a>` : ""}
            <textarea class="notes-box" maxlength="1000" aria-label="Note" placeholder="Add a note...">${escapeHtml(fav.notes || "")}</textarea>
            <div class="card-actions">
                <button class="save-note-btn">Save note</button>
                <button class="remove-btn">Remove</button>
            </div>
            <p class="field-error" role="alert"></p>
        </div>
    `;

    replaceBrokenImage(card);
    const errorEl = card.querySelector(".field-error");

    card.querySelector(".save-note-btn").addEventListener("click", async (ev) => {
        const button = ev.target;
        errorEl.textContent = "";
        button.textContent = "Saving...";
        try {
            await api(`/favorites/${fav.id}`, "PUT", { notes: card.querySelector(".notes-box").value });
            button.textContent = "Saved";
            setTimeout(() => (button.textContent = "Save note"), 1200);
        } catch (err) {
            button.textContent = "Save note";
            errorEl.textContent = `Could not save the note: ${err.message}`;
        }
    });

    card.querySelector(".remove-btn").addEventListener("click", async () => {
        if (!confirm(`Remove "${fav.name}" from favorites?`)) {
            return;
        }
        try {
            await api(`/favorites/${fav.id}`, "DELETE");
            await refreshSavedEvents();
            loadFavorites();
        } catch (err) {
            errorEl.textContent = `Could not remove the event: ${err.message}`;
        }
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
    return div.innerHTML.replaceAll('"', "&quot;");
}

const authDialog = document.getElementById("auth-dialog");
const authForm = document.getElementById("auth-form");
const usernameInput = document.getElementById("username");
const passwordInput = document.getElementById("password");
let registering = false;
let afterLogin = null;

async function setUser(user) {
    currentUser = user;
    favoritesFilter.reset();
    document.getElementById("account-name").textContent = user ? user.username : "";
    document.getElementById("login-btn").hidden = Boolean(user);
    document.getElementById("logout-btn").hidden = !user;
    await refreshSavedEvents();
    loadFavorites();
}

function requireLogin(action) {
    if (currentUser) {
        action();
    } else {
        openAuthDialog(action);
    }
}

function openAuthDialog(action = null) {
    afterLogin = action;
    authForm.reset();
    setRegistering(false);
    authDialog.showModal();
}

function setRegistering(value) {
    registering = value;
    const title = registering ? "Create account" : "Log in";
    document.getElementById("auth-title").textContent = title;
    document.getElementById("auth-submit").textContent = title;
    document.getElementById("auth-switch").textContent =
        registering ? "Already have an account? Log in" : "No account yet? Create one";
    passwordInput.autocomplete = registering ? "new-password" : "current-password";
    showAuthErrors({});
}

function showAuthErrors(fieldErrors, message = "") {
    document.getElementById("username-error").textContent = fieldErrors.username ? `Username ${fieldErrors.username}` : "";
    document.getElementById("password-error").textContent = fieldErrors.password ? `Password ${fieldErrors.password}` : "";
    document.getElementById("auth-error").textContent = message;
}

document.getElementById("login-btn").addEventListener("click", () => openAuthDialog());
document.getElementById("auth-cancel").addEventListener("click", () => authDialog.close());
document.getElementById("auth-switch").addEventListener("click", () => setRegistering(!registering));

document.getElementById("logout-btn").addEventListener("click", async () => {
    await api("/auth/logout", "POST").catch(() => {});
    setUser(null);
});

authForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    showAuthErrors({});
    try {
        const user = await api(registering ? "/auth/register" : "/auth/login", "POST", {
            username: usernameInput.value.trim(),
            password: passwordInput.value
        });
        const action = afterLogin;
        authDialog.close();
        await setUser(user);
        if (action) {
            action();
        }
    } catch (err) {
        const hasFieldErrors = Object.keys(err.fieldErrors || {}).length > 0;
        showAuthErrors(err.fieldErrors || {}, hasFieldErrors ? "" : err.message);
    }
});

api("/auth/me").then(setUser).catch(() => setUser(null));
startSearch();
