(function () {
  "use strict";

  const TOKEN_HEADER = "X-Cdb-Token";
  const SESSION_PATH = "/api/session";
  const SNAPSHOT_PATH = "/api/snapshot";
  const PICTURE_PREFIX = "data:image/png;base64,";
  const FORBIDDEN = 403;
  const PERCENT = 100;
  const PLACEHOLDER = /\{(\w+)\}/g;

  const page = {
    token: tokenFromAddress(),
    view: null,
    rowButtons: [],
    selectedPath: null,
    isCapturing: false,
  };

  function byId(id) {
    return document.getElementById(id);
  }

  function tokenFromAddress() {
    return new URLSearchParams(location.hash.slice(1)).get("token") || "";
  }

  function failureOf(templateId, values) {
    return { templateId: templateId, values: values };
  }

  async function fetchJson(path) {
    let response;
    try {
      response = await fetch(path, { headers: { [TOKEN_HEADER]: page.token }, cache: "no-store" });
    } catch (unreachable) {
      throw failureOf("state-stopped", {});
    }
    return readAnswer(response);
  }

  async function readAnswer(response) {
    if (response.status === FORBIDDEN) {
      throw failureOf("state-no-token", {});
    }
    const body = await response.json();
    if (!response.ok) {
      throw failureOf("state-failed", { message: body.error });
    }
    return body;
  }

  function fill(text, values) {
    return text.replace(PLACEHOLDER, function (placeholder, key) {
      return Object.prototype.hasOwnProperty.call(values, key) ? String(values[key]) : placeholder;
    });
  }

  function fillText(templateId, values) {
    return fill(byId(templateId).content.textContent.trim(), values);
  }

  function cloneTemplate(templateId, values) {
    const clone = byId(templateId).content.cloneNode(true);
    clone.querySelectorAll("[data-fill]").forEach(function (element) {
      element.textContent = fill(element.textContent, values);
    });
    clone.querySelectorAll("[data-action=refresh]").forEach(function (button) {
      button.addEventListener("click", capture);
    });
    return clone;
  }

  function say(templateId, values) {
    byId("status").textContent = fillText(templateId, values);
  }

  function showState(templateId, values) {
    const container = byId("page-state");
    container.replaceChildren(cloneTemplate(templateId, values));
    container.hidden = false;
    byId("panes").hidden = true;
    byId("banner").hidden = true;
    byId("status").textContent = "";
  }

  function showFailure(failure) {
    const known = failure && failure.templateId ? failure : failureOf("state-stopped", {});
    showState(known.templateId, known.values);
  }

  function setCapturing(isCapturing) {
    page.isCapturing = isCapturing;
    byId("panes").classList.toggle("is-capturing", isCapturing);
    byId("panes").setAttribute("aria-busy", String(isCapturing));
  }

  async function capture() {
    if (page.isCapturing) {
      return;
    }
    setCapturing(true);
    try {
      render(await fetchJson(SNAPSHOT_PATH));
    } catch (failure) {
      showFailure(failure);
    } finally {
      setCapturing(false);
    }
  }

  function render(view) {
    if (view.state === "captured") {
      renderCaptured(view);
      return;
    }
    if (view.state === "noWindow") {
      showState("state-no-window", { message: view.message });
      return;
    }
    showState("state-failed", { message: view.message });
  }

  function renderCaptured(view) {
    page.view = view;
    byId("page-state").hidden = true;
    byId("panes").hidden = false;
    byId("app-label").textContent = view.app;
    renderBanner(view.notes);
    renderPicture(view);
    renderTree(view.nodes);
    say("status-captured", { time: new Date().toLocaleTimeString(), ms: view.durationMs });
    restoreSelection();
  }

  function renderBanner(notes) {
    const banner = byId("banner");
    banner.textContent = notes.join(" ");
    banner.hidden = notes.length === 0;
  }

  function renderPicture(view) {
    const picture = byId("picture");
    picture.src = PICTURE_PREFIX + view.image.pngBase64;
    picture.alt = fillText("picture-alt", { window: view.window.title });
    outline(byId("outline-hover"), null);
  }

  function renderTree(rows) {
    const tree = byId("tree");
    page.rowButtons = rows.map(rowButton);
    if (rows.length === 0) {
      tree.replaceChildren(cloneTemplate("tree-empty", {}));
      return;
    }
    const fragment = document.createDocumentFragment();
    page.rowButtons.forEach(function (button) {
      fragment.appendChild(button);
    });
    tree.replaceChildren(fragment);
  }

  function rowButton(row) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "tree-row";
    button.textContent = row.line;
    button.setAttribute("role", "treeitem");
    button.setAttribute("aria-level", String(row.depth + 1));
    button.setAttribute("aria-selected", "false");
    button.style.setProperty("--depth", String(row.depth));
    button.classList.toggle("is-not-showing", !row.isShowing);
    button.classList.toggle("has-finding", row.problem !== null);
    listenToRow(button, row);
    return button;
  }

  function listenToRow(button, row) {
    const showHover = function () {
      outline(byId("outline-hover"), row.area);
    };
    const hideHover = function () {
      outline(byId("outline-hover"), null);
    };
    button.addEventListener("mouseenter", showHover);
    button.addEventListener("focus", showHover);
    button.addEventListener("mouseleave", hideHover);
    button.addEventListener("blur", hideHover);
    button.addEventListener("click", function () {
      selectAndSay(row);
    });
  }

  function outline(layer, area) {
    layer.hidden = area === null;
    if (area === null) {
      return;
    }
    layer.style.left = area.left + "%";
    layer.style.top = area.top + "%";
    layer.style.width = area.width + "%";
    layer.style.height = area.height + "%";
  }

  function select(row) {
    page.rowButtons.forEach(function (button) {
      button.setAttribute("aria-selected", "false");
    });
    page.selectedPath = row.path;
    page.rowButtons[row.id].setAttribute("aria-selected", "true");
    outline(byId("outline-selected"), row.area);
    renderProperties(row);
  }

  function selectAndSay(row) {
    select(row);
    say("status-selected", { element: row.line });
  }

  function clearSelection() {
    page.selectedPath = null;
    outline(byId("outline-selected"), null);
    renderProperties(null);
  }

  function restoreSelection() {
    if (page.selectedPath === null) {
      clearSelection();
      return;
    }
    const row = page.view.nodes.find(function (node) {
      return node.path === page.selectedPath;
    });
    if (row) {
      select(row);
      return;
    }
    clearSelection();
    say("status-gone", {});
  }

  function renderProperties(row) {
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

  function textElement(tagName, text) {
    const element = document.createElement(tagName);
    element.textContent = text;
    return element;
  }

  function renderFinding(row) {
    const finding = row === null ? undefined : page.view.findings.find(function (item) {
      return item.id === row.id;
    });
    const element = byId("properties-finding");
    element.hidden = finding === undefined;
    element.textContent = finding === undefined ? "" : finding.text;
  }

  function contains(area, left, top) {
    return area !== null &&
      left >= area.left && left <= area.left + area.width &&
      top >= area.top && top <= area.top + area.height;
  }

  function pick(event) {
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

  async function start() {
    byId("refresh-button").addEventListener("click", capture);
    byId("picture").addEventListener("click", pick);
    if (page.token === "") {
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
})();
