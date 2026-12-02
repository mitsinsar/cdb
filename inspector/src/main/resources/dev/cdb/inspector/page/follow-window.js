import { capture } from "./capture.js";
import { page } from "./state.js";
import { say } from "./templates.js";
import { chooseWindow, loadWindows } from "./windows.js";

const FIRST_WINDOW_INDEX = 0;
const FIRST_SHOWING_WINDOW = null;

export async function captureShownWindow() {
  const stateBefore = page.shownState;
  const outcome = await capture();
  if (outcome.state !== "noWindow" || page.shownState === stateBefore) {
    return { outcome: outcome, hasFallenBack: false };
  }
  const fallback = fallbackOf(await loadWindows());
  if (fallback === null) {
    return { outcome: outcome, hasFallenBack: false };
  }
  chooseWindow(fallback.index);
  return { outcome: await captureFallback(), hasFallenBack: true };
}

async function captureFallback() {
  const outcome = await capture();
  if (outcome.state === "captured") {
    say("status-window-gone", { index: outcome.window.index, title: outcome.window.title });
  }
  return outcome;
}

function fallbackOf(listing) {
  if (listing.state !== "listed") {
    return choiceOtherThanCurrent(FIRST_WINDOW_INDEX);
  }
  if (listing.windows.length === 0) {
    return choiceOtherThanCurrent(FIRST_SHOWING_WINDOW);
  }
  return choiceOtherThanCurrent(listing.windows[0].index);
}

function choiceOtherThanCurrent(index) {
  if (index === page.windowIndex) {
    return null;
  }
  return { index: index };
}
