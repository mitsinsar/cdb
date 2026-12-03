import { byId } from "./dom.js";

function tabs() {
  return [
    { tab: byId("properties-tab"), panel: byId("properties-panel") },
    { tab: byId("accessibility-tab"), panel: byId("accessibility-panel") },
  ];
}

function showTab(chosen) {
  tabs().forEach(function (pair) {
    const isChosen = pair.tab === chosen.tab;
    pair.tab.setAttribute("aria-selected", String(isChosen));
    pair.panel.hidden = !isChosen;
  });
}

export function listenToTabs() {
  tabs().forEach(function (pair) {
    pair.tab.addEventListener("click", function () {
      showTab(pair);
    });
  });
}
