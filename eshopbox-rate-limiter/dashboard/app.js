const statusElement = document.querySelector("#load-status");
const overviewGrid = document.querySelector("#overview-grid");
const channelGrid = document.querySelector("#channel-grid");
const isDashboardSubdirectory = /\/dashboard\/(?:index\.html)?$/.test(
  window.location.pathname,
);
const summaryUrl = new URL(
  isDashboardSubdirectory
    ? "../load-tests/all-channels-summary.json"
    : "load-tests/all-channels-summary.json",
  window.location.href,
);

function getMetricValue(metrics, metricName, valueName) {
  const value = metrics[metricName]?.values?.[valueName];
  return Number.isFinite(value) ? value : null;
}

function formatCount(value) {
  return value === null ? "—" : new Intl.NumberFormat().format(value);
}

function formatRate(value) {
  return value === null
    ? "—"
    : new Intl.NumberFormat(undefined, { maximumFractionDigits: 2 }).format(
        value,
      );
}

function createElement(tagName, className, text) {
  const element = document.createElement(tagName);
  if (className) {
    element.className = className;
  }
  if (text !== undefined) {
    element.textContent = text;
  }
  return element;
}

function renderOverview(summary) {
  const metrics = summary.metrics;
  const durationMs = summary.state?.testRunDurationMs;
  const durationSeconds = Number.isFinite(durationMs)
    ? `${(durationMs / 1000).toFixed(1)} s`
    : "—";
  const checks = getMetricValue(metrics, "checks", "passes");
  const checkRate = getMetricValue(metrics, "checks", "rate");
  const checkDetail =
    checkRate === null ? "Checks passed" : `${(checkRate * 100).toFixed(1)}% passed`;

  const cards = [
    ["Test duration", durationSeconds, "Recorded run time"],
    ["Virtual users", formatCount(getMetricValue(metrics, "vus", "max")), "Peak active VUs"],
    ["HTTP requests", formatCount(getMetricValue(metrics, "http_reqs", "count")), "Total requests"],
    [
      "Avg. response time",
      `${formatRate(getMetricValue(metrics, "http_req_duration", "avg"))} ms`,
      "HTTP request duration",
    ],
    [
      "P95 response time",
      `${formatRate(getMetricValue(metrics, "http_req_duration", "p(95)"))} ms`,
      "HTTP request duration",
    ],
    ["Checks passed", formatCount(checks), checkDetail],
  ];

  overviewGrid.replaceChildren(
    ...cards.map(([label, value, detail]) => {
      const card = createElement("article", "overview-card");
      card.append(
        createElement("p", "card-label", label),
        createElement("p", "card-value", value),
        createElement("p", "card-detail", detail),
      );
      return card;
    }),
  );
}

function findChannels(metrics) {
  const channels = new Set();
  for (const metricName of Object.keys(metrics)) {
    const match = metricName.match(/^(.+)_(accepted|rejected|unexpected)$/);
    if (match) {
      channels.add(match[1]);
    }
  }
  return [...channels].sort();
}

function createChannelStat(metrics, channel, kind, label) {
  const metric = metrics[`${channel}_${kind}`];
  const count = getMetricValue(metrics, `${channel}_${kind}`, "count");
  const rate = getMetricValue(metrics, `${channel}_${kind}`, "rate");
  const stat = createElement("div", `channel-stat channel-stat-${kind}`);
  stat.append(
    createElement("span", "stat-label", label),
    createElement("strong", "stat-count", formatCount(count)),
    createElement(
      "span",
      "stat-rate",
      metric
        ? `${formatRate(rate)} requests/s`
        : "Not reported",
    ),
  );
  return stat;
}

function renderChannels(metrics) {
  const channels = findChannels(metrics);
  if (channels.length === 0) {
    throw new Error("The summary contains no per-channel result metrics.");
  }

  channelGrid.replaceChildren(
    ...channels.map((channel) => {
      const card = createElement("article", "channel-card");
      const heading = createElement("h3", "channel-name", channel);
      const stats = createElement("div", "channel-stats");
      stats.append(
        createChannelStat(metrics, channel, "accepted", "Accepted"),
        createChannelStat(metrics, channel, "rejected", "Rejected"),
        createChannelStat(metrics, channel, "unexpected", "Unexpected"),
      );
      card.append(heading, stats);
      return card;
    }),
  );
}

async function loadSummary() {
  try {
    const response = await fetch(summaryUrl);
    if (!response.ok) {
      throw new Error(`Could not load the summary (HTTP ${response.status}).`);
    }

    const summary = await response.json();
    if (!summary || typeof summary.metrics !== "object" || !summary.metrics) {
      throw new Error("The summary JSON does not contain a metrics object.");
    }

    renderOverview(summary);
    renderChannels(summary.metrics);
    statusElement.textContent = "Summary loaded successfully.";
    statusElement.classList.add("load-status-success");
  } catch (error) {
    statusElement.textContent = `${error.message} Serve the project directory over HTTP (for example, with python3 -m http.server) and open /dashboard/.`;
    statusElement.classList.add("load-status-error");
  }
}

loadSummary();