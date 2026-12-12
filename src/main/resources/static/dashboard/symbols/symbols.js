"use strict";

const state = { symbols: [] };

const elements = {
    search: document.querySelector("#symbolSearch"),
    count: document.querySelector("#symbolCount"),
    body: document.querySelector("#symbolsBody"),
    status: document.querySelector("#status"),
    dialog: document.querySelector("#createDialog"),
    form: document.querySelector("#createSymbolForm"),
    openCreate: document.querySelector("#openCreateButton"),
    closeDialog: document.querySelector("#closeDialogButton"),
    cancel: document.querySelector("#cancelButton"),
    create: document.querySelector("#createButton")
};

async function fetchJson(url, options = {}) {
    const response = await fetch(url, {
        ...options,
        headers: { Accept: "application/json", ...(options.body ? { "Content-Type": "application/json" } : {}), ...(options.headers || {}) }
    });

    if (!response.ok) {
        let message = `Erreur HTTP ${response.status}`;
        try {
            const body = await response.json();
            message = body.error || message;
        } catch (_) { }
        throw new Error(message);
    }

    if (response.status === 204) return null;
    return response.json();
}

function setStatus(message = "", isError = false) {
    elements.status.hidden = !message;
    elements.status.className = isError ? "status error" : "status";
    elements.status.textContent = message;
}

function escapeHtml(value) {
    const span = document.createElement("span");
    span.textContent = value ?? "";
    return span.innerHTML;
}

function renderSymbols() {
    const query = elements.search.value.trim().toLowerCase();
    const matches = state.symbols.filter(symbol => [
        symbol.code, symbol.name, symbol.country, symbol.exchange,
        symbol.currency, symbol.type, symbol.isin
    ].some(value => String(value ?? "").toLowerCase().includes(query)));

    elements.count.textContent = `${matches.length} instrument${matches.length > 1 ? "s" : ""}`;
    elements.body.replaceChildren();

    if (matches.length === 0) {
        elements.body.innerHTML = `<tr><td colspan="8" class="muted">${query ? "Aucun instrument ne correspond à la recherche." : "Aucun instrument configuré."}</td></tr>`;
        return;
    }

    for (const symbol of matches) {
        const row = document.createElement("tr");
        row.innerHTML = `
            <td><strong>${escapeHtml(symbol.code)}</strong></td>
            <td>${escapeHtml(symbol.name)}</td>
            <td>${escapeHtml(symbol.country)}</td>
            <td>${escapeHtml(symbol.exchange)}</td>
            <td>${escapeHtml(symbol.currency)}</td>
            <td>${escapeHtml(symbol.type)}</td>
            <td><code>${escapeHtml(symbol.isin)}</code></td>
            <td class="action-cell">
                <a class="secondary-link" href="/dashboard/symbols/${symbol.id}/evolution">Évolution</a>
                <button class="danger-button" type="button" data-delete-id="${symbol.id}">Supprimer</button>
            </td>`;
        elements.body.append(row);
    }
}

async function loadSymbols() {
    setStatus("Chargement des instruments…");
    try {
        state.symbols = await fetchJson("/api/symbols");
        renderSymbols();
        setStatus("");
    } catch (error) {
        setStatus(error.message, true);
        elements.body.innerHTML = `<tr><td colspan="8" class="muted">Impossible de charger les instruments.</td></tr>`;
    }
}

function openCreateDialog() {
    elements.form.reset();
    elements.dialog.showModal();
    elements.form.elements.code.focus();
}

function closeCreateDialog() {
    if (elements.dialog.open) elements.dialog.close();
}

async function createSymbol(event) {
    event.preventDefault();

    const formData = new FormData(elements.form);
    const payload = Object.fromEntries([...formData.entries()].map(([key, value]) => [key, String(value).trim()]));

    elements.create.disabled = true;
    setStatus("Création de l’instrument…");

    try {
        await fetchJson("/api/symbols", { method: "POST", body: JSON.stringify(payload) });
        closeCreateDialog();
        await loadSymbols();
        setStatus(`L’instrument ${payload.code.toUpperCase()} a été ajouté.`);
    } catch (error) {
        setStatus(error.message, true);
    } finally {
        elements.create.disabled = false;
    }
}

async function deleteSymbol(button) {
    const id = Number(button.dataset.deleteId);
    const symbol = state.symbols.find(item => item.id === id);
    if (!symbol) return;

    const confirmed = window.confirm(
        `Supprimer ${symbol.code} — ${symbol.name} ?\n\nSes cours historiques seront également supprimés.`
    );
    if (!confirmed) return;

    button.disabled = true;
    setStatus(`Suppression de ${symbol.code}…`);

    try {
        await fetchJson(`/api/symbols/${id}`, { method: "DELETE" });
        state.symbols = state.symbols.filter(item => item.id !== id);
        renderSymbols();
        setStatus(`${symbol.code} a été supprimé.`);
    } catch (error) {
        setStatus(error.message, true);
        button.disabled = false;
    }
}

elements.search.addEventListener("input", renderSymbols);
elements.openCreate.addEventListener("click", openCreateDialog);
elements.closeDialog.addEventListener("click", closeCreateDialog);
elements.cancel.addEventListener("click", closeCreateDialog);
elements.form.addEventListener("submit", createSymbol);
elements.body.addEventListener("click", event => {
    const button = event.target.closest("[data-delete-id]");
    if (button) deleteSymbol(button);
});

elements.dialog.addEventListener("click", event => {
    if (event.target === elements.dialog) closeCreateDialog();
});

loadSymbols();
