import { sayShown } from "./announce.js";
import { captureShownWindow } from "./follow-window.js";
import { page } from "./state.js";
import { say } from "./templates.js";

const live = { isOn: false, timer: null };

function isPageHidden() {
  return document.visibilityState === "hidden";
}

function isPolling() {
  return live.isOn && !page.isHalted;
}

export function restartLive() {
  clearTimeout(live.timer);
  live.timer = null;
  if (isPolling() && !isPageHidden()) {
    live.timer = setTimeout(captureLive, page.liveIntervalMs);
  }
}

async function captureLive() {
  live.timer = null;
  const wasShowingState = page.shownState !== null;
  const shown = await captureShownWindow();
  if (wasShowingState) {
    sayShown(shown);
  }
  restartLive();
}

function sayLiveState() {
  if (isPageHidden()) {
    say("status-live-paused", {});
    return;
  }
  say("status-live", { interval: page.liveInterval });
}

export function setLive(isOn) {
  live.isOn = isOn;
  restartLive();
  if (!isOn) {
    say("status-live-off", {});
    return;
  }
  if (isPolling()) {
    sayLiveState();
  }
}

export function followVisibility() {
  restartLive();
  if (isPolling()) {
    sayLiveState();
  }
}
