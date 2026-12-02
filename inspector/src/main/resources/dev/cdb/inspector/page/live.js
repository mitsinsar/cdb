import { capture } from "./capture.js";
import { page } from "./state.js";
import { say } from "./templates.js";

const live = { isOn: false, timer: null };

function isPageHidden() {
  return document.visibilityState === "hidden";
}

export function restartLive() {
  clearTimeout(live.timer);
  live.timer = null;
  if (live.isOn && !isPageHidden()) {
    live.timer = setTimeout(captureLive, page.liveIntervalMs);
  }
}

async function captureLive() {
  live.timer = null;
  await capture();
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
  if (isOn) {
    sayLiveState();
  }
}

export function followVisibility() {
  restartLive();
  if (live.isOn) {
    sayLiveState();
  }
}
