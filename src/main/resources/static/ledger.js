const element = id => document.getElementById(id);
const picker = element("accounts");
const number = new Intl.NumberFormat("fr-MA", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const time = new Intl.DateTimeFormat("fr-FR", { dateStyle: "short", timeStyle: "medium" });
const states = { ACTIVATED: "Compte actif", SUSPENDED: "Compte suspendu", CREATED: "Compte créé" };
let source;
let refreshVersion = 0;

function parseLedger(text) {
  return JSON.parse(text, (key, value, context) =>
    ["balance", "amount", "balanceAfter"].includes(key) ? (context?.source ?? value) : value);
}

async function read(path) {
  const response = await fetch(path, { cache: "no-store" });
  if (!response.ok) throw new Error("Lecture indisponible (HTTP " + response.status + ").");
  return parseLedger(await response.text());
}

function renderOperations(entries) {
  const sorted = [...entries.values()].sort((a, b) => b.sequence - a.sequence);
  element("empty").hidden = sorted.length > 0;
  element("entries").replaceChildren(...sorted.map(op => {
    const row = document.createElement("tr");
    const credit = op.type === "CREDIT";
    const values = [op.sequence, time.format(new Date(op.occurredAt)), credit ? "Crédit" : "Débit",
      (credit ? "+" : "−") + number.format(op.amount), number.format(op.balanceAfter)];
    values.forEach((value, i) => {
      const cell = row.insertCell();
      cell.textContent = value;
      if (i === 3) cell.className = credit ? "credit" : "debit";
    });
    return row;
  }));
  if (sorted.length) element("balance").textContent = number.format(sorted[0].balanceAfter);
}

function showError(error) {
  element("notice").hidden = false;
  element("notice").textContent = error.message;
}

function selectAccount() {
  source?.close();
  const id = picker.value;
  const stream = new EventSource("/query/account/watch/" + id);
  source = stream;
  const entries = new Map();
  let statementVersion = 0;
  async function loadStatement() {
    const version = ++statementVersion;
    try {
      const data = await read("/query/account/" + id + "/statement");
      if (source !== stream || version !== statementVersion) return;
      element("currency").textContent = data.account.currency;
      element("balance").textContent = number.format(data.account.balance);
      element("status").textContent = states[data.account.status];
      for (const op of data.operations) entries.set(op.eventId, op);
      renderOperations(entries);
      element("notice").hidden = true;
    } catch (error) {
      if (source === stream && version === statementVersion) showError(error);
    }
  }

  for (const field of ["entries", "balance", "currency", "status", "live"]) element(field).replaceChildren();
  element("notice").hidden = true;
  element("empty").hidden = true;
  element("connection").textContent = "Connexion…";
  element("connection").className = "";
  loadStatement();
  stream.onopen = () => {
    if (source !== stream) return;
    element("connection").textContent = "Flux SSE connecté";
    element("connection").className = "connected";
    // Reload the statement on reconnect to include operations missed while offline.
    loadStatement();
  };
  stream.addEventListener("operation", event => {
    if (source !== stream) return;
    const op = parseLedger(event.data);
    entries.set(op.eventId, op);
    element("live").textContent = "Dernière opération reçue en direct · séquence " + op.sequence;
    renderOperations(entries);
  });
  stream.onerror = () => {
    if (source !== stream) return;
    element("connection").textContent = "Reconnexion au flux…";
    element("connection").className = "";
  };
}

async function refresh() {
  const version = ++refreshVersion;
  let accounts;
  try {
    accounts = await read("/query/accounts");
  } catch (error) {
    if (version === refreshVersion) showError(error);
    return;
  }
  if (version !== refreshVersion) return;
  const selected = picker.value;
  picker.replaceChildren(...accounts.map(account => new Option(account.currency + " · " + account.id, account.id)));
  if (accounts.some(account => account.id === selected)) picker.value = selected;
  element("ledger").hidden = accounts.length === 0;
  element("notice").hidden = accounts.length > 0;
  if (accounts.length) selectAccount();
  else {
    source?.close();
    source = undefined;
    element("notice").textContent = "Aucun compte. Ouvrez un compte depuis l’API, puis actualisez le relevé.";
  }
}

picker.addEventListener("change", selectAccount);
element("refresh").addEventListener("click", () => refresh().catch(showError));
refresh().catch(showError);
