const form = document.getElementById("quotaForm");
const messageEl = document.getElementById("message");
const resultCard = document.getElementById("resultCard");

const refreshBtn = document.getElementById("refreshBtn");

const el = {
  namespace: document.getElementById("rNamespace"),
  cpuLimit: document.getElementById("rCpuLimit"),
  memoryLimit: document.getElementById("rMemoryLimit"),
  podsAllowed: document.getElementById("rPodsAllowed"),
  podsRunning: document.getElementById("rPodsRunning"),
};

function setMessage(text, isError) {
  messageEl.textContent = text || "";
  messageEl.classList.toggle("message--error", Boolean(isError));
}

function readForm() {
  return {
    namespace: document.getElementById("namespace").value.trim(),
    cpuLimit: document.getElementById("cpuLimit").value.trim(),
    memoryLimit: document.getElementById("memoryLimit").value.trim(),
    podLimit: Number(document.getElementById("podLimit").value),
  };
}

async function postQuota(payload) {
  const res = await fetch("/api/quotas", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });

  // If quota already exists, fall back to PUT to make the UI behave like an "upsert".
  if (res.status === 409) {
    const namespace = payload.namespace;
    const body = {
      cpuLimit: payload.cpuLimit,
      memoryLimit: payload.memoryLimit,
      podLimit: payload.podLimit,
    };
    const putRes = await fetch(`/api/quotas/${encodeURIComponent(namespace)}`, {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    });

    if (!putRes.ok) {
      const data = await putRes.json().catch(() => null);
      const statusCodeSuffix = data?.statusCode ? ` (status ${data.statusCode})` : "";
      const msg = data?.message ? `${data.message}${statusCodeSuffix}` : `PUT failed with ${putRes.status}`;
      throw new Error(msg);
    }

    return putRes.json();
  }

  if (!res.ok) {
    const data = await res.json().catch(() => null);
    const statusCodeSuffix = data?.statusCode ? ` (status ${data.statusCode})` : "";
    const msg = data?.message ? `${data.message}${statusCodeSuffix}` : `Request failed with ${res.status}`;
    throw new Error(msg);
  }

  return res.json();
}

async function fetchUsage(namespace) {
  const res = await fetch(`/api/usage/${encodeURIComponent(namespace)}`);
  if (!res.ok) {
    const data = await res.json().catch(() => null);
    const statusCodeSuffix = data?.statusCode ? ` (status ${data.statusCode})` : "";
    const msg = data?.message ? `${data.message}${statusCodeSuffix}` : `Usage fetch failed with ${res.status}`;
    throw new Error(msg);
  }
  return res.json();
}

function renderUsage(usage) {
  el.namespace.textContent = usage.namespace ?? "-";
  el.cpuLimit.textContent = usage.cpuLimit ?? "-";
  el.memoryLimit.textContent = usage.memoryLimit ?? "-";
  el.podsAllowed.textContent = usage.podsAllowed ?? "-";
  el.podsRunning.textContent = usage.podsRunning ?? "-";

  resultCard.hidden = false;
}

async function applyAndRefresh() {
  setMessage("", false);
  const payload = readForm();

  if (!payload.namespace || !payload.cpuLimit || !payload.memoryLimit || Number.isNaN(payload.podLimit)) {
    setMessage("Please fill all fields correctly.", true);
    return;
  }

  try {
    await postQuota(payload);
    const usage = await fetchUsage(payload.namespace);
    renderUsage(usage);
    setMessage("Quota applied and usage loaded successfully.", false);
  } catch (err) {
    setMessage(err.message || String(err), true);
  }
}

form.addEventListener("submit", (e) => {
  e.preventDefault();
  applyAndRefresh();
});

refreshBtn.addEventListener("click", async () => {
  setMessage("", false);
  const { namespace } = readForm();
  if (!namespace) {
    setMessage("Enter a namespace first.", true);
    return;
  }

  try {
    const usage = await fetchUsage(namespace);
    renderUsage(usage);
    setMessage("Usage refreshed successfully.", false);
  } catch (err) {
    setMessage(err.message || String(err), true);
  }
});

