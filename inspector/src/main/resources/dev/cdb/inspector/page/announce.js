import { page } from "./state.js";
import { say } from "./templates.js";

export function sayShown(shown) {
  if (shown.outcome.state !== "captured" || shown.hasFallenBack || page.isSelectionGone) {
    return;
  }
  say("status-captured", { time: new Date().toLocaleTimeString(), ms: shown.outcome.durationMs });
}
