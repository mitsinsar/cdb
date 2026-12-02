import { byId } from "./dom.js";
import { hideHover, showHover } from "./outline.js";
import { selectAndSay } from "./selection.js";
import { page } from "./state.js";
import { cloneTemplate, fillText } from "./templates.js";

export function renderTree(rows) {
  const tree = byId("tree");
  page.rowButtons = rows.map(rowButton);
  if (rows.length === 0) {
    tree.replaceChildren(cloneTemplate("tree-empty", {}));
    return;
  }
  const fragment = document.createDocumentFragment();
  page.rowButtons.forEach(function (button) {
    fragment.appendChild(button);
  });
  tree.replaceChildren(fragment);
}

function rowButton(row) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = "tree-row";
  button.textContent = row.line;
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
  const showRowHover = function () {
    showHover(row.area);
  };
  button.addEventListener("mouseenter", showRowHover);
  button.addEventListener("focus", showRowHover);
  button.addEventListener("mouseleave", hideHover);
  button.addEventListener("blur", hideHover);
  button.addEventListener("click", function () {
    selectAndSay(row);
  });
}
