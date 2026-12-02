import { failureOf } from "./api.js";
import { byId } from "./dom.js";
import { page } from "./state.js";
import { cloneTemplate } from "./templates.js";

const HALTING_STATES = new Set(["state-stopped", "state-no-token"]);

export function showState(templateId, values) {
  const container = byId("page-state");
  container.replaceChildren(cloneTemplate(templateId, values));
  container.hidden = false;
  page.isHalted = HALTING_STATES.has(templateId);
  byId("panes").hidden = true;
  byId("banner").hidden = true;
  byId("status").textContent = "";
}

export function showFailure(failure) {
  const known = failure && failure.templateId ? failure : failureOf("state-stopped", {});
  showState(known.templateId, known.values);
}

export function showPanes() {
  page.isHalted = false;
  byId("page-state").hidden = true;
  byId("panes").hidden = false;
}
