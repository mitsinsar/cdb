import { SESSION_PATH, fetchJson, token } from "./api.js";
import { sayShown } from "./announce.js";
import { byId } from "./dom.js";
import { captureShownWindow } from "./follow-window.js";
import { followVisibility, restartLive, setLive } from "./live.js";
import { showFailure, showState } from "./page-state.js";
import { pick } from "./picture.js";
import { page } from "./state.js";
import { listenToTabs } from "./tabs.js";
import { say } from "./templates.js";
import { chooseWindow, loadWindows } from "./windows.js";

async function refresh() {
  sayShown(await captureShownWindow());
  restartLive();
  await loadWindows();
}

function refreshFromState(event) {
  if (event.target.closest("[data-action=refresh]")) {
    refresh();
  }
}

async function switchWindow(event) {
  chooseWindow(Number(event.target.value));
  const shown = await captureShownWindow();
  restartLive();
  if (shown.outcome.state === "captured" && !shown.hasFallenBack) {
    say("status-window", { index: shown.outcome.window.index, title: shown.outcome.window.title });
  }
}

function listen() {
  byId("refresh-button").addEventListener("click", refresh);
  byId("page-state").addEventListener("click", refreshFromState);
  byId("picture").addEventListener("click", pick);
  byId("window-picker").addEventListener("change", switchWindow);
  byId("live-toggle").addEventListener("change", function (event) {
    setLive(event.target.checked);
  });
  document.addEventListener("visibilitychange", followVisibility);
  window.addEventListener("hashchange", reloadWithNewToken);
  listenToTabs();
}

function reloadWithNewToken() {
  location.reload();
}

function sayIfWindowsUnavailable(listing) {
  if (listing.state === "unavailable") {
    say("status-windows-unavailable", { message: listing.message });
  }
}

async function start() {
  listen();
  if (token === "") {
    showState("state-no-token", {});
    return;
  }
  try {
    const session = await fetchJson(SESSION_PATH);
    page.liveIntervalMs = session.liveIntervalMs;
    page.liveInterval = session.liveInterval;
    byId("app-label").textContent = session.app;
    showState("state-loading", { app: session.app });
    sayShown(await captureShownWindow());
    sayIfWindowsUnavailable(await loadWindows());
  } catch (failure) {
    showFailure(failure);
  }
}

start();
