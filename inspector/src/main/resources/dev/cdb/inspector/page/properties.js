import { byId, textElement } from "./dom.js";
import { page } from "./state.js";

export function renderProperties(row) {
  const list = byId("properties");
  byId("properties-empty").hidden = row !== null;
  list.hidden = row === null;
  list.replaceChildren();
  if (row !== null) {
    row.properties.forEach(function (property) {
      list.appendChild(textElement("dt", property[0]));
      list.appendChild(textElement("dd", property[1]));
    });
  }
  renderFinding(row);
}

function renderFinding(row) {
  const finding = row === null ? undefined : page.view.findings.find(function (item) {
    return item.id === row.id;
  });
  const element = byId("properties-finding");
  element.hidden = finding === undefined;
  element.textContent = finding === undefined ? "" : finding.text;
}
