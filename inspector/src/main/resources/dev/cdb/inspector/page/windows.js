import { WINDOWS_PATH, fetchJson } from "./api.js";
import { byId } from "./dom.js";
import { page } from "./state.js";
import { fillText, say } from "./templates.js";

const ONE_WINDOW = 1;

export async function loadWindows() {
  const loading = byId("windows-loading");
  loading.hidden = false;
  byId("window-picker").hidden = true;
  try {
    renderListing(await fetchJson(WINDOWS_PATH));
  } catch (unreachable) {
    byId("window-picker").hidden = true;
  } finally {
    loading.hidden = true;
  }
}

function renderListing(listing) {
  if (listing.state !== "listed") {
    say("status-windows-unavailable", { message: listing.message });
    return;
  }
  const picker = byId("window-picker");
  picker.replaceChildren(...listing.windows.map(windowOption));
  picker.hidden = listing.windows.length <= ONE_WINDOW;
  if (page.view !== null) {
    markCurrentWindow(page.view.window.index);
  }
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

export function markCurrentWindow(index) {
  byId("window-picker").value = String(index);
}
