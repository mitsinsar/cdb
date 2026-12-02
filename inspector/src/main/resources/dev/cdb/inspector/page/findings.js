import { byId, textElement } from "./dom.js";
import { selectAndReveal } from "./selection.js";

export function renderFindings(view) {
  const list = byId("findings");
  list.replaceChildren(...view.findings.map(function (finding) {
    return findingItem(finding, view.nodes[finding.id]);
  }));
  list.hidden = view.findings.length === 0;
  byId("findings-empty").hidden = view.findings.length !== 0;
}

function findingItem(finding, row) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = "finding-item";
  button.appendChild(textElement("span", finding.text));
  button.appendChild(textElement("code", row.line));
  button.addEventListener("click", function () {
    selectAndReveal(row);
  });
  const item = document.createElement("li");
  item.appendChild(button);
  return item;
}
