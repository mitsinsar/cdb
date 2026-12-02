import { byId } from "./dom.js";
import { hideHover } from "./outline.js";
import { selectAndSay } from "./selection.js";
import { page } from "./state.js";
import { fillText, say } from "./templates.js";

const PICTURE_PREFIX = "data:image/png;base64,";
const PERCENT = 100;

export function renderPicture(view) {
  const picture = byId("picture");
  picture.src = PICTURE_PREFIX + view.image.pngBase64;
  picture.alt = fillText("picture-alt", { window: view.window.title });
  hideHover();
}

function contains(area, left, top) {
  return area !== null &&
    left >= area.left && left <= area.left + area.width &&
    top >= area.top && top <= area.top + area.height;
}

export function pick(event) {
  if (page.view === null) {
    return;
  }
  const bounds = event.currentTarget.getBoundingClientRect();
  const left = (event.clientX - bounds.left) / bounds.width * PERCENT;
  const top = (event.clientY - bounds.top) / bounds.height * PERCENT;
  const id = page.view.hitOrder.find(function (candidate) {
    return contains(page.view.nodes[candidate].area, left, top);
  });
  if (id === undefined) {
    say("status-no-element", {});
    return;
  }
  selectAndSay(page.view.nodes[id]);
  page.rowButtons[id].scrollIntoView({ block: "nearest" });
}
