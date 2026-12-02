import { UNREACHED, WINDOWS_PATH, fetchJson } from "./api.js";
import { byId } from "./dom.js";
import { page } from "./state.js";
import { fillText } from "./templates.js";

const NO_WINDOW_STATE = "state-no-window";
const FEWEST_WINDOWS_TO_SWITCH = 2;
const FEWEST_WINDOWS_TO_PICK = 1;

export async function loadWindows() {
  const loading = byId("windows-loading");
  loading.hidden = false;
  byId("window-picker").hidden = true;
  try {
    const listing = await fetchJson(WINDOWS_PATH);
    renderListing(listing);
    return listing;
  } catch (unreachable) {
    return UNREACHED;
  } finally {
    loading.hidden = true;
  }
}

function renderListing(listing) {
  if (listing.state !== "listed") {
    return;
  }
  byId("window-picker").replaceChildren(...listing.windows.map(windowOption));
  markCurrentWindow();
}

function windowOption(listed) {
  const option = document.createElement("option");
  option.value = String(listed.index);
  option.textContent = fillText("window-option", { index: listed.index, title: listed.title });
  return option;
}

export function chooseWindow(index) {
  page.windowIndex = index;
  page.selectedPath = null;
}

export function markCurrentWindow() {
  const picker = byId("window-picker");
  picker.hidden = picker.options.length < fewestWindowsToShowPicker();
  picker.value = shownWindowValue();
}

function isShowingNoWindow() {
  return page.shownState !== null && page.shownState.id === NO_WINDOW_STATE;
}

function fewestWindowsToShowPicker() {
  if (isShowingNoWindow()) {
    return FEWEST_WINDOWS_TO_PICK;
  }
  return FEWEST_WINDOWS_TO_SWITCH;
}

function shownWindowValue() {
  if (page.shownState !== null || page.view === null) {
    return "";
  }
  return String(page.view.window.index);
}
