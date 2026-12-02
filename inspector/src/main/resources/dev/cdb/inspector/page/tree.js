import { byId } from "./dom.js";
import { focusedPathIn, refocus } from "./focus.js";
import { hideHover, showHover } from "./outline.js";
import { selectAndSay } from "./selection.js";
import { page } from "./state.js";
import { cloneTemplate, fillText } from "./templates.js";

export function renderTree(rows) {
  const tree = byId("tree");
  const focusedPath = focusedPathIn(tree);
  const hoveredPath = page.hoveredPath;
  page.rowButtons = rows.map(rowButton);
  hideHover();
  if (rows.length === 0) {
    page.hoveredPath = null;
    tree.replaceChildren(cloneTemplate("tree-empty", {}));
    return;
  }
  const fragment = document.createDocumentFragment();
  page.rowButtons.forEach(function (button) {
    fragment.appendChild(button);
  });
  tree.replaceChildren(fragment);
  refocus(tree, focusedPath);
  restoreHover(rows, hoveredPath);
}

function restoreHover(rows, hoveredPath) {
  const row = rows.find(function (candidate) {
    return candidate.path === hoveredPath;
  });
  page.hoveredPath = row ? row.path : null;
  if (row) {
    showHover(row.area);
  }
}

function rowButton(row) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = "tree-row";
  button.textContent = row.line;
  button.dataset.path = row.path;
  button.setAttribute("role", "treeitem");
  button.setAttribute("aria-level", String(row.depth + 1));
  button.setAttribute("aria-selected", "false");
  button.style.setProperty("--depth", String(row.depth));
  button.classList.toggle("is-not-showing", !row.isShowing);
  button.classList.toggle("has-finding", row.problem !== null);
  if (row.problem !== null) {
    button.appendChild(findingMarker(row.problem));
  }
  listenToRow(button, row);
  return button;
}

const MARKER_TEMPLATES = {
  unlabelledControl: "marker-unlabelledControl",
  unnamedElement: "marker-unnamedElement",
};

function findingMarker(problem) {
  const marker = document.createElement("span");
  marker.className = "finding-marker";
  marker.textContent = fillText(MARKER_TEMPLATES[problem], {});
  return marker;
}

function listenToRow(button, row) {
  button.addEventListener("mouseenter", function () {
    page.hoveredPath = row.path;
    showHover(row.area);
  });
  button.addEventListener("mouseleave", function () {
    page.hoveredPath = null;
    hideHover();
  });
  button.addEventListener("focus", function () {
    showHover(row.area);
  });
  button.addEventListener("blur", hideHover);
  button.addEventListener("click", function () {
    selectAndSay(row);
  });
}
