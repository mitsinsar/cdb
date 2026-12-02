import { SNAPSHOT_PATH, fetchJson } from "./api.js";
import { byId } from "./dom.js";
import { showFailure, showPanes, showState } from "./page-state.js";
import { renderPicture } from "./picture.js";
import { restoreSelection } from "./selection.js";
import { page } from "./state.js";
import { say } from "./templates.js";
import { renderTree } from "./tree.js";

function setCapturing(isCapturing) {
  page.isCapturing = isCapturing;
  byId("panes").classList.toggle("is-capturing", isCapturing);
  byId("panes").setAttribute("aria-busy", String(isCapturing));
}

export async function capture() {
  if (page.isCapturing) {
    return;
  }
  setCapturing(true);
  try {
    render(await fetchJson(SNAPSHOT_PATH));
  } catch (failure) {
    showFailure(failure);
  } finally {
    setCapturing(false);
  }
}

function render(view) {
  if (view.state === "captured") {
    renderCaptured(view);
    return;
  }
  if (view.state === "noWindow") {
    showState("state-no-window", { message: view.message });
    return;
  }
  showState("state-failed", { message: view.message });
}

function renderCaptured(view) {
  page.view = view;
  showPanes();
  byId("app-label").textContent = view.app;
  renderBanner(view.notes);
  renderPicture(view);
  renderTree(view.nodes);
  say("status-captured", { time: new Date().toLocaleTimeString(), ms: view.durationMs });
  restoreSelection();
}

function renderBanner(notes) {
  const banner = byId("banner");
  banner.textContent = notes.join(" ");
  banner.hidden = notes.length === 0;
}
