import { failureOf } from "./api.js";
import { byId } from "./dom.js";
import { page } from "./state.js";
import { cloneTemplate } from "./templates.js";

const HALTING_STATES = new Set(["state-stopped", "state-no-token"]);
const LIVE_REGION_FILL_DELAY_MS = 100;

export function showState(templateId, values) {
  page.isHalted = HALTING_STATES.has(templateId);
  byId("panes").hidden = true;
  byId("banner").hidden = true;
  const key = templateId + JSON.stringify(values);
  if (page.shownState !== null && page.shownState.key === key) {
    return;
  }
  page.shownState = { id: templateId, key: key };
  announceState(templateId, values);
}

// Screen readers announce changes only in a live region already shown, so the region is filled a moment later.
function announceState(templateId, values) {
  const container = byId("page-state");
  const shownState = page.shownState;
  container.hidden = false;
  container.replaceChildren();
  byId("status").textContent = "";
  setTimeout(function () {
    if (page.shownState === shownState) {
      container.replaceChildren(cloneTemplate(templateId, values));
    }
  }, LIVE_REGION_FILL_DELAY_MS);
}

export function showFailure(failure) {
  const known = failure && failure.templateId ? failure : failureOf("state-stopped", {});
  showState(known.templateId, known.values);
}

export function showPanes() {
  page.isHalted = false;
  page.shownState = null;
  byId("page-state").hidden = true;
  byId("panes").hidden = false;
}
