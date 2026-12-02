import { failureOf } from "./api.js";
import { byId } from "./dom.js";
import { cloneTemplate } from "./templates.js";

export function showState(templateId, values) {
  const container = byId("page-state");
  container.replaceChildren(cloneTemplate(templateId, values));
  container.hidden = false;
  byId("panes").hidden = true;
  byId("banner").hidden = true;
  byId("status").textContent = "";
}

export function showFailure(failure) {
  const known = failure && failure.templateId ? failure : failureOf("state-stopped", {});
  showState(known.templateId, known.values);
}

export function showPanes() {
  byId("page-state").hidden = true;
  byId("panes").hidden = false;
}
