import { byId, textElement } from "./dom.js";
import { focusedPathIn, refocus } from "./focus.js";
import { selectAndReveal } from "./selection.js";

export function renderFindings(view) {
  const list = byId("findings");
  const focusedPath = focusedPathIn(list);
  list.replaceChildren(...view.findings.map(function (finding) {
    return findingItem(finding, view.nodes[finding.id]);
  }));
  refocus(list, focusedPath);
  list.hidden = view.findings.length === 0;
  byId("findings-empty").hidden = view.findings.length !== 0;
}

function findingItem(finding, row) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = "finding-item";
  button.dataset.path = row.path;
  button.appendChild(textElement("span", finding.text));
  button.appendChild(textElement("code", row.line));
  button.addEventListener("click", function () {
    selectAndReveal(row);
  });
  const item = document.createElement("li");
  item.appendChild(button);
  return item;
}
