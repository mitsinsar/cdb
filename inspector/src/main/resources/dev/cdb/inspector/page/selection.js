import { byId } from "./dom.js";
import { outline } from "./outline.js";
import { renderProperties } from "./properties.js";
import { page } from "./state.js";
import { say } from "./templates.js";

function select(row) {
  page.rowButtons.forEach(function (button) {
    button.setAttribute("aria-selected", "false");
  });
  page.selectedPath = row.path;
  page.rowButtons[row.id].setAttribute("aria-selected", "true");
  outline(byId("outline-selected"), row.area);
  renderProperties(row);
}

export function selectAndSay(row) {
  select(row);
  say("status-selected", { element: row.line });
}

export function selectAndReveal(row) {
  selectAndSay(row);
  page.rowButtons[row.id].scrollIntoView({ block: "nearest" });
}

function clearSelection() {
  page.selectedPath = null;
  outline(byId("outline-selected"), null);
  renderProperties(null);
}

export function restoreSelection() {
  page.isSelectionGone = false;
  if (page.selectedPath === null) {
    clearSelection();
    return;
  }
  const row = page.view.nodes.find(function (node) {
    return node.path === page.selectedPath;
  });
  if (row) {
    select(row);
    return;
  }
  clearSelection();
  page.isSelectionGone = true;
  say("status-gone", {});
}
