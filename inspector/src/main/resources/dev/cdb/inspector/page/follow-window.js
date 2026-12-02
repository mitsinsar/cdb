import { capture } from "./capture.js";
import { page } from "./state.js";
import { say } from "./templates.js";
import { chooseWindow, loadWindows } from "./windows.js";

export async function captureShownWindow() {
  const outcome = await capture();
  if (outcome.state !== "noWindow") {
    return { outcome: outcome, hasFallenBack: false };
  }
  const fallback = fallbackWindowOf(await loadWindows());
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

function fallbackWindowOf(listing) {
  if (listing.state !== "listed" || listing.windows.length === 0) {
    return null;
  }
  const first = listing.windows[0];
  if (first.index === page.windowIndex) {
    return null;
  }
  return first;
}
