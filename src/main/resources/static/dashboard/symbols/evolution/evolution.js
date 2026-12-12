"use strict";

const state = {
    symbolId: null,
    chart: null,
    response: null
};

const elements = {
    title: document.querySelector("#symbolTitle"),
    subtitle: document.querySelector("#symbolSubtitle"),
    fromDate: document.querySelector("#fromDate"),
    toDate: document.querySelector("#toDate"),
    loadButton: document.querySelector("#loadButton"),
    status: document.querySelector("#status"),
    periodLabel: document.querySelector("#periodLabel"),
    firstPrice: document.querySelector("#firstPrice"),
    lastPrice: document.querySelector("#lastPrice"),
    priceChange: document.querySelector("#priceChange"),
    pointCount: document.querySelector("#pointCount"),
    legend: document.querySelector("#legend"),
    canvas: document.querySelector("#evolutionChart"),
    chartEmpty: document.querySelector("#chartEmpty"),
    pointsBody: document.querySelector("#pointsBody")
};

async function fetchJson(url) {
    const response = await fetch(url, { headers: { Accept: "application/json" } });
    if (!response.ok) {
        let message = `Erreur HTTP ${response.status}`;
        try {
            const body = await response.json();
            message = body.error || message;
        } catch (_) { }
        throw new Error(message);
    }
    return response.json();
}

function setStatus(message = "", isError = false) {
    elements.status.hidden = !message;
    elements.status.className = isError ? "status error" : "status";
    elements.status.textContent = message;
}

function formatNumber(value) {
    if (value === null || value === undefined) return "—";
    return Number(value).toLocaleString("fr-FR", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 6
    });
}

function formatDate(date) {
    return new Date(`${date}T00:00:00`).toLocaleDateString("fr-FR", {
        day: "2-digit",
        month: "short",
        year: "numeric"
    });
}

function getSymbolId() {
    const match = window.location.pathname.match(/\/dashboard\/symbols\/([1-9]\d*)\/evolution\/?$/);
    return match ? Number(match[1]) : null;
}

function setDefaultDates() {
    const params = new URLSearchParams(window.location.search);
    const today = new Date();
    const oneYearAgo = new Date(today);
    oneYearAgo.setFullYear(today.getFullYear() - 1);

    elements.fromDate.value = params.get("from") || oneYearAgo.toISOString().slice(0, 10);
    elements.toDate.value = params.get("to") || today.toISOString().slice(0, 10);
}

function syncUrl() {
    const url = new URL(window.location.href);
    url.searchParams.set("from", elements.fromDate.value);
    url.searchParams.set("to", elements.toDate.value);
    window.history.replaceState({}, "", url);
}

function validateDates() {
    if (!elements.fromDate.value || !elements.toDate.value) {
        throw new Error("Veuillez renseigner les deux dates.");
    }
    if (elements.fromDate.value > elements.toDate.value) {
        throw new Error("La date de début doit précéder la date de fin.");
    }
}

function renderSummary(response) {
    elements.title.textContent = `${response.symbolCode} — ${response.name}`;
    elements.subtitle.textContent = `${response.exchange || "Bourse non renseignée"} · ${response.currency || "Devise non renseignée"}`;
    elements.periodLabel.textContent = `${formatDate(response.from)} – ${formatDate(response.to)}`;

    const points = response.points;
    elements.pointCount.textContent = String(points.length);

    if (points.length === 0) {
        elements.firstPrice.textContent = "—";
        elements.lastPrice.textContent = "—";
        elements.priceChange.textContent = "—";
        return;
    }

    const first = Number(points[0].adjustedClose);
    const last = Number(points[points.length - 1].adjustedClose);
    const change = first !== 0 ? ((last - first) / first) * 100 : null;

    elements.firstPrice.textContent = `${formatNumber(first)} ${response.currency || ""}`;
    elements.lastPrice.textContent = `${formatNumber(last)} ${response.currency || ""}`;

    if (change === null) {
        elements.priceChange.textContent = "—";
    } else {
        elements.priceChange.textContent = `${change >= 0 ? "+" : ""}${change.toLocaleString("fr-FR", { maximumFractionDigits: 2 })} %`;
        elements.priceChange.className = change >= 0 ? "positive-change" : "negative-change";
    }
}

function renderLegend(datasets) {
    elements.legend.replaceChildren();

    for (const dataset of datasets) {
        const item = document.createElement("button");
        item.type = "button";
        item.className = "legend-item";
        item.dataset.datasetIndex = String(dataset.index);

        const dot = document.createElement("span");
        dot.className = "legend-dot";
        dot.style.background = dataset.borderColor;

        item.append(dot, document.createTextNode(dataset.label));
        elements.legend.append(item);
    }
}

function renderChart(response) {
    const points = response.points;
    elements.chartEmpty.hidden = points.length !== 0;

    if (state.chart) {
        state.chart.destroy();
        state.chart = null;
    }
    if (points.length === 0) {
        elements.legend.replaceChildren();
        return;
    }

    const datasets = [
        { key: "adjustedClose", label: "Cours ajusté", borderColor: "#6ee7c3", backgroundColor: "rgba(110,231,195,.08)", borderWidth: 2.2, fill: false },
        { key: "ma20", label: "MA20", borderColor: "#60a5fa", backgroundColor: "transparent", borderWidth: 1.6, fill: false },
        { key: "ma50", label: "MA50", borderColor: "#fbbf24", backgroundColor: "transparent", borderWidth: 1.6, fill: false },
        { key: "ma100", label: "MA100", borderColor: "#c084fc", backgroundColor: "transparent", borderWidth: 1.6, fill: false },
        { key: "ma200", label: "MA200", borderColor: "#fb7185", backgroundColor: "transparent", borderWidth: 1.6, fill: false }
    ].map((dataset, index) => ({
        ...dataset,
        index,
        data: points.map(point => point[dataset.key] === null ? null : Number(point[dataset.key])),
        pointRadius: 0,
        tension: 0.15
    }));

    state.chart = new window.Chart(elements.canvas, {
        type: "line",
        data: {
            labels: points.map(point => point.date),
            datasets
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            interaction: { mode: "index", intersect: false },
            plugins: {
                legend: { display: false },
                tooltip: {
                    callbacks: {
                        title: items => items.length ? formatDate(items[0].label) : "",
                        label: context => `${context.dataset.label} : ${formatNumber(context.parsed.y)} ${response.currency || ""}`
                    }
                }
            },
            scales: {
                x: {
                    ticks: { maxTicksLimit: 10, color: "#9aabc2" },
                    grid: { color: "rgba(38,54,80,.65)" }
                },
                y: {
                    ticks: { color: "#9aabc2" },
                    grid: { color: "rgba(38,54,80,.65)" }
                }
            }
        }
    });

    renderLegend(datasets);
}

function renderPoints(response) {
    elements.pointsBody.replaceChildren();

    if (response.points.length === 0) {
        elements.pointsBody.innerHTML = '<tr><td colspan="6" class="muted">Aucun cours disponible pour cette période.</td></tr>';
        return;
    }

    for (const point of [...response.points].reverse().slice(0, 20)) {
        const row = document.createElement("tr");
        row.innerHTML = `
            <td>${formatDate(point.date)}</td>
            <td><strong>${formatNumber(point.adjustedClose)}</strong></td>
            <td>${formatNumber(point.ma20)}</td>
            <td>${formatNumber(point.ma50)}</td>
            <td>${formatNumber(point.ma100)}</td>
            <td>${formatNumber(point.ma200)}</td>`;
        elements.pointsBody.append(row);
    }
}

async function loadEvolution() {
    if (!state.symbolId) {
        setStatus("Identifiant du symbol invalide.", true);
        return;
    }

    try {
        validateDates();
        syncUrl();
        elements.loadButton.disabled = true;
        setStatus("Chargement de l’évolution…");

        const url = `/api/symbols/${state.symbolId}/evolution?from=${encodeURIComponent(elements.fromDate.value)}&to=${encodeURIComponent(elements.toDate.value)}`;
        const response = await fetchJson(url);
        state.response = response;
        renderSummary(response);
        renderChart(response);
        renderPoints(response);
        setStatus(response.points.length ? "" : "Aucun cours disponible pour cette période.", response.points.length === 0);
    } catch (error) {
        setStatus(error.message, true);
    } finally {
        elements.loadButton.disabled = false;
    }
}

function loadChartLibrary() {
    if (window.Chart) return Promise.resolve();
    return new Promise((resolve, reject) => {
        const script = document.createElement("script");
        script.src = "https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js";
        script.onload = resolve;
        script.onerror = () => reject(new Error("Impossible de charger la bibliothèque graphique."));
        document.head.append(script);
    });
}

elements.loadButton.addEventListener("click", loadEvolution);
elements.legend.addEventListener("click", event => {
    const item = event.target.closest("[data-dataset-index]");
    if (!item || !state.chart) return;

    const index = Number(item.dataset.datasetIndex);
    const visible = state.chart.isDatasetVisible(index);
    state.chart.setDatasetVisibility(index, !visible);
    state.chart.update();
    item.classList.toggle("hidden-series", visible);
});

state.symbolId = getSymbolId();
setDefaultDates();

loadChartLibrary()
    .then(loadEvolution)
    .catch(error => setStatus(error.message, true));
