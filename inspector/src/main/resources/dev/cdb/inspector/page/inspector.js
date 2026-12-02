import { SESSION_PATH, fetchJson, token } from "./api.js";
import { capture } from "./capture.js";
import { byId } from "./dom.js";
import { showFailure, showState } from "./page-state.js";
import { pick } from "./picture.js";

function refreshFromState(event) {
  if (event.target.closest("[data-action=refresh]")) {
    capture();
  }
}

async function start() {
  byId("refresh-button").addEventListener("click", capture);
  byId("page-state").addEventListener("click", refreshFromState);
  byId("picture").addEventListener("click", pick);
  if (token === "") {
    showState("state-no-token", {});
    return;
  }
  try {
    const session = await fetchJson(SESSION_PATH);
    byId("app-label").textContent = session.app;
    showState("state-loading", { app: session.app });
    await capture();
  } catch (failure) {
    showFailure(failure);
  }
}

start();
