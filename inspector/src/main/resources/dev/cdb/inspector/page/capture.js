import { SNAPSHOT_PATH, fetchJson } from "./api.js";
import { byId } from "./dom.js";
import { renderFindings } from "./findings.js";
import { showFailure, showPanes, showState } from "./page-state.js";
import { renderPicture } from "./picture.js";
import { restoreSelection } from "./selection.js";
import { page } from "./state.js";
import { say } from "./templates.js";
import { renderTree } from "./tree.js";
import { markCurrentWindow } from "./windows.js";

function setCapturing(isCapturing) {
  page.isCapturing = isCapturing;
  byId("panes").classList.toggle("is-capturing", isCapturing);
  byId("panes").setAttribute("aria-busy", String(isCapturing));
}

function snapshotPath() {
  if (page.windowIndex === null) {
    return SNAPSHOT_PATH;
  }
  return SNAPSHOT_PATH + "?window=" + page.windowIndex;
}

export async function capture() {
  if (page.isCapturing) {
    return null;
  }
  setCapturing(true);
  try {
    return render(await fetchJson(snapshotPath()));
  } catch (failure) {
    showFailure(failure);
    return null;
  } finally {
    setCapturing(false);
  }
}

function render(view) {
  if (view.state === "captured") {
    renderCaptured(view);
    return view;
  }
  if (view.state === "noWindow") {
    showState("state-no-window", { message: view.message });
    return null;
  }
  showState("state-failed", { message: view.message });
  return null;
}

function renderCaptured(view) {
  page.view = view;
  showPanes();
  byId("app-label").textContent = view.app;
  renderBanner(view.notes);
  renderPicture(view);
  renderTree(view.nodes);
  renderFindings(view);
  markCurrentWindow(view.window.index);
  say("status-captured", { time: new Date().toLocaleTimeString(), ms: view.durationMs });
  restoreSelection();
}

function renderBanner(notes) {
  const banner = byId("banner");
  banner.textContent = notes.join(" ");
  banner.hidden = notes.length === 0;
}
