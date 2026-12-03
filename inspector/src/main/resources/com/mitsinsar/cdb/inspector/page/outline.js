import { byId } from "./dom.js";

export function outline(layer, area) {
  layer.hidden = area === null;
  if (area === null) {
    return;
  }
  layer.style.left = area.left + "%";
  layer.style.top = area.top + "%";
  layer.style.width = area.width + "%";
  layer.style.height = area.height + "%";
}

export function showHover(area) {
  outline(byId("outline-hover"), area);
}

export function hideHover() {
  outline(byId("outline-hover"), null);
}
