const createForm = document.getElementById("create-form");
const createBtn = document.getElementById("createBtn");
const createMessage = document.getElementById("create-message");
const createResult = document.getElementById("create-result");

const statsForm = document.getElementById("stats-form");
const statsBtn = document.getElementById("statsBtn");
const statsMessage = document.getElementById("stats-message");
const statsResult = document.getElementById("stats-result");

createForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  setMessage(createMessage, "Creating link...", "ok");
  createResult.classList.add("hidden");
  createBtn.disabled = true;

  const payload = buildCreatePayload();
  const apiKey = document.getElementById("apiKey").value.trim();
  const idemKey = document.getElementById("idempotencyKey").value.trim();

  try {
    const response = await fetch("/api/v1/links", {
      method: "POST",
      headers: buildHeaders(apiKey, idemKey),
      body: JSON.stringify(payload),
    });
    const data = await parseJsonSafe(response);
    if (!response.ok) {
      throw new Error(data?.message || `HTTP ${response.status}`);
    }
    renderCreateResult(data);
    setMessage(createMessage, "Short link created successfully.", "ok");
  } catch (error) {
    setMessage(createMessage, error.message || "Could not create link.", "bad");
  } finally {
    createBtn.disabled = false;
  }
});

statsForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  setMessage(statsMessage, "Fetching stats...", "ok");
  statsResult.classList.add("hidden");
  statsBtn.disabled = true;

  const apiKey = document.getElementById("statsApiKey").value.trim();
  const code = document.getElementById("statsCode").value.trim();
  if (!code) {
    setMessage(statsMessage, "Code is required.", "bad");
    statsBtn.disabled = false;
    return;
  }

  try {
    const response = await fetch(`/api/v1/links/${encodeURIComponent(code)}/stats`, {
      method: "GET",
      headers: buildHeaders(apiKey),
    });
    const data = await parseJsonSafe(response);
    if (!response.ok) {
      throw new Error(data?.message || `HTTP ${response.status}`);
    }
    renderStatsResult(data);
    setMessage(statsMessage, "Stats loaded.", "ok");
  } catch (error) {
    setMessage(statsMessage, error.message || "Could not load stats.", "bad");
  } finally {
    statsBtn.disabled = false;
  }
});

function buildCreatePayload() {
  const longUrl = document.getElementById("longUrl").value.trim();
  const customAlias = document.getElementById("customAlias").value.trim();
  const redirectStatus = Number(document.getElementById("redirectStatus").value);
  const expiresRaw = document.getElementById("expiresAt").value;

  const payload = {
    longUrl,
    redirectStatus,
  };
  if (customAlias) {
    payload.customAlias = customAlias;
  }
  if (expiresRaw) {
    payload.expiresAt = new Date(expiresRaw).toISOString();
  }
  return payload;
}

function buildHeaders(apiKey, idempotencyKey) {
  const headers = {
    "Content-Type": "application/json",
    "Accept": "application/json",
    "Authorization": `Bearer ${apiKey}`,
  };
  if (idempotencyKey) {
    headers["Idempotency-Key"] = idempotencyKey;
  }
  return headers;
}

async function parseJsonSafe(response) {
  const raw = await response.text();
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw);
  } catch (error) {
    return { message: raw };
  }
}

function setMessage(target, text, mode) {
  target.textContent = text;
  target.classList.remove("ok", "bad");
  if (mode) {
    target.classList.add(mode);
  }
}

function renderCreateResult(data) {
  const rows = [
    row("Code", data.code),
    row("Short URL", anchor(data.shortUrl)),
    row("Long URL", anchor(data.longUrl)),
    row("Status", String(data.redirectStatus)),
    row("Created", formatTimestamp(data.createdAt)),
    row("Expires", formatTimestamp(data.expiresAt)),
  ].join("");

  createResult.innerHTML = `
    ${rows}
    <div class="result-actions">
      <button class="secondary" id="copyBtn" type="button">Copy Short URL</button>
      <button class="secondary" id="openBtn" type="button">Open Short URL</button>
    </div>
  `;
  createResult.classList.remove("hidden");

  document.getElementById("copyBtn").addEventListener("click", async () => {
    await navigator.clipboard.writeText(data.shortUrl);
    setMessage(createMessage, "Copied short URL to clipboard.", "ok");
  });
  document.getElementById("openBtn").addEventListener("click", () => {
    window.open(data.shortUrl, "_blank", "noopener");
  });
}

function renderStatsResult(data) {
  const rows = [
    row("Code", data.code),
    row("Clicks Total", String(data.clicksTotal)),
    row("Last Click", formatTimestamp(data.lastClickedAt)),
  ].join("");

  statsResult.innerHTML = rows;
  statsResult.classList.remove("hidden");
}

function row(label, value) {
  return `<div class="result-row"><div class="result-key">${escapeHtml(label)}</div><div class="result-value">${value}</div></div>`;
}

function anchor(url) {
  if (!url) {
    return "n/a";
  }
  return `<a href="${escapeAttr(url)}" target="_blank" rel="noopener noreferrer">${escapeHtml(url)}</a>`;
}

function formatTimestamp(value) {
  if (!value) {
    return "n/a";
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return date.toLocaleString();
}

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll("\"", "&quot;")
    .replaceAll("'", "&#39;");
}

function escapeAttr(value) {
  return escapeHtml(value);
}
