[Docs](../README.md) › [Commands](README.md) › Inspecting

# Inspecting

Look at the tree and the window together, or check which controls a screen reader cannot name.

- [`cdb inspect`](#cdb-inspect): a live inspector in your browser, the UI tree beside a picture of the window
- [`cdb accessibility`](#cdb-accessibility): list the controls and elements a screen reader cannot name, for people and for CI

Both read the app and never act on it: nothing in the inspector can press anything in the app.

---

## `cdb inspect`

Open a live inspector in your browser: the app's UI tree beside a picture of its window.

```
cdb inspect [-a <app>] [-w <window>] [--no-open] [--json]
```

```bash
cdb inspect
cdb inspect -a MyApp
cdb inspect -a MyApp -w Settings
cdb inspect --no-open
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-a <app>` | App to inspect, by name or pid | the only running app |
| `-w`, `--window <title or index>` | Window to show first. A number is an index. The page can switch windows | the first showing window |
| `--no-open` | Print the address without opening a browser | opens the default browser |
| `--json` | Print the address and the app as JSON | |

### What happens, in order

1. cdb picks the app and checks that its agent can send a picture of a window with its tree. An older agent is refused: `The agent in MyApp (pid 4812) is older and doesn't support inspect; relaunch it with cdb launch`.
2. It starts a small web server on `127.0.0.1`, on a free port, with a new random token.
3. It prints the page's address on stdout:

   ```
   http://127.0.0.1:53121/#token=Qx3…
   ```

   With `--json`:

   ```json
   {"url":"http://127.0.0.1:53121/#token=Qx3…","port":53121,"app":"MyApp","pid":4812}
   ```

4. Unless `--no-open`, it opens the address in your default browser (`open` on macOS, `rundll32 url.dll,FileProtocolHandler` on Windows, `xdg-open` elsewhere). If that fails, it says so on stderr and carries on: `Could not open a browser (<reason>). Open the address above yourself.`
5. stderr: `Inspecting MyApp (pid 4812). Press Ctrl-C to stop.`
6. It serves the page until you press Ctrl-C.

The app is remembered by the name you gave with `-a`, or by the name of the app it picked. Every capture finds the app again by that name, so the inspector keeps working across a `cdb restart` (which changes the pid). When the app exits, the page shows why the capture failed; Refresh once the app is back.

### The page

A toolbar (the app, the window picker, Refresh, Live, and a status line), then three panes:

- **Window:** the picture of the window, scaled to fit.
- **Tree:** one row per element, exactly as `cdb dump` prints it, indented by depth. Rows of elements that are not showing are dimmed; rows with an accessibility finding carry `no label` or `no name`.
- **Properties** and **Accessibility**, as two tabs.

A short walk-through:

1. Hover a row in the tree: its element is outlined on the picture.
2. Click a row, or move to it and press Enter: the outline stays, Properties lists its role, name, description, value, test tag, states, bounds, visible part, window and, inside a popup or dialog, its layer, and the status says `Selected push button "Increment" 10,20 80x30 enabled showing`.
3. Click the picture: the topmost element under the pointer is selected (an open popup's or dialog's element before anything beneath it; beside a popup, the content there, not the popup's root that spans the window) and its row scrolls into view. Where there is none, the status says `No element there.`
4. Open the Accessibility tab: the same summary and findings as [`cdb accessibility`](#cdb-accessibility) for this window. Click a finding to select its element.

After each refresh, the element at the same place in the tree is selected again. If there is none, the selection clears and the status says `The selected element is gone.`

**Refresh** captures the window again. The status says `Captured 14:02:31 in 118 ms`. While a capture runs, the last picture and tree stay, dimmed. A Refresh or a window chosen while a capture runs is captured once that one ends.

**Live** captures again one second after each answer: `Live: a new capture every second`. There is never more than one capture at a time, and live pauses while the browser tab is hidden (`Live paused while this tab is hidden`). Refresh works in both modes. The status keeps saying Live is on rather than announcing every capture; it says `Captured …` again when a live capture ends a failure. The hovered row keeps its outline and a focused row keeps its focus from one capture to the next. Turning Live off says `Live off`. Live also stops while the page says the inspector has stopped or the token is missing, since asking again cannot fix either; it starts again once a Refresh shows the window.

**The window picker** lists the app's windows (`0 cdb sample`, `1 Dialog`) and shows the one being captured. It is hidden when the app has one window. Choosing a window captures it, `Showing window 1 "Dialog"`, and clears the selection. When the window being shown closes (the one chosen here or with `-w`), the page lists the windows again, shows the first one and says `The chosen window is gone. Showing window 0 "cdb sample"`; while no window shows, the picker stays visible even for one window. A window that opens while Live is on reaches the picker on the next Refresh. The windows are listed once when the page enters the no-window state, not on every live capture; when none is left, the page follows whichever window shows first. An agent too old to list windows hides the picker, and the status says `Windows can't be listed: <message>` once, when the page opens; capture still works, and when the shown window closes the page follows whichever window shows first.

A partial tree, or a picture taken from the screen because the window could not draw itself, shows its warning in a banner above the panes.

### States

| What the page shows | When |
| --- | --- |
| `Capturing MyApp…` | The first capture is running |
| The app's message, and Refresh | No window of the app is showing |
| The app's message, and Retry | The capture failed: no app, several apps, the app unreachable, or the agent refused or hit an error. The message is the one the same `cdb` command prints |
| `The inspector sent an answer that is not JSON (HTTP status <code>). Refresh to try again.`, and Retry | An answer the page cannot read |
| `The inspector has stopped. Run cdb inspect again.` | The `cdb inspect` process is gone |
| `This address is missing its token or has an old one. Open the address cdb inspect printed.` | The address has no token, or one from an earlier run |
| `The window has no elements.` | The captured window's tree is empty |
| `Select an element in the tree or on the picture.` | Properties, before anything is selected |
| `Every control and element in this window has a name a screen reader can read.` | Accessibility, with no findings. With findings, the panel starts with the summary `cdb accessibility` prints |

### Security

The inspector shows your app's contents, so only the page cdb printed can read them:

- The server listens on `127.0.0.1` only, never on another address.
- The address carries a random token after `#`. A browser never sends that part to a server or in a `Referer`; the page reads it and sends it with every request for app data. A request without it, or with another, is refused. The token changes on every run.
- Requests must name `127.0.0.1:<port>` or `localhost:<port>` as their host, which stops other web pages from reaching the server through a DNS trick.
- The server answers no other website: it sends no cross-origin headers, answers only GET, and every answer carries a strict content security policy. The page loads nothing from another host.
- The token is printed once, on stdout, and never logged. While the browser command starts, it is visible in the process list, as the address passed to that command.
- Ctrl-C stops the server, and the port closes.

### Exit codes

| Code | When |
| --- | --- |
| 2 | Bad usage, or the app rejected the request at the start |
| 3 | No app, several apps, the app unreachable, or its agent too old, at the start |
| 4 | The web server could not start (`Could not start the inspector's web server on 127.0.0.1: <reason>.`), or the agent hit an internal error at the start |

Otherwise `cdb inspect` runs until Ctrl-C, and exits as any program stopped by Ctrl-C does (130 on macOS and Linux). It cannot run as a step of [`cdb run`](scripting.md#cdb-run) or inside [`cdb shell`](scripting.md#cdb-shell), and there is no MCP tool for it: it is for people.

### Not verified yet

- The page's script has no automated test; it was checked by hand in one Chromium-based browser on macOS. Other browsers, and Linux and Windows, are untested, including whether `open` on macOS, `xdg-open` and `rundll32` keep the token after `#`. If a browser drops it, the page says the token is missing; paste the printed address, in the same tab or a new one.
- Outlines line up with the picture for undecorated windows at scale 2. Decorated windows and scales other than 1 and 2 are untested.
- Popups and in-window dialogs are in the tree and on the picture. A click on the picture picks the topmost layer first, so a click on an open menu's item selects the item, not the button beneath. A popup counts as on top only inside the area the numbered screenshots treat as covered: a click beside an open menu or tooltip selects the content there, and the popup's root, which spans the window, comes after it. Properties shows a `Layer` row (`popup layer 1`) after `Window` for an element inside a layer. Two layers open at once have not been tried.

---

## `cdb accessibility`

List the controls and elements a screen reader cannot name.

```
cdb accessibility [-a <app>] [-w <window>] [--json]
```

```bash
cdb accessibility
cdb accessibility -w 0
cdb accessibility --json > build/accessibility.json
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-a <app>` | App to audit, by name or pid | the only running app |
| `-w`, `--window <title or index>` | Window to audit. A number is an index | all windows |
| `--json` | Print the report as JSON | |

### The rules

A screen reader reads an element's name first. The name is what `cdb dump` shows in quotes: Compose's content description, or else the element's text. A test tag is not a name, and neither is a description: a screen reader does not announce a test tag.

| Problem | An element is reported when |
| --- | --- |
| `unlabelled control` | It is showing (or only scrolled out of view), people act on it, and it has no name. People act on these roles: push button, toggle button, check box, radio button, text, password text, combo box, slider, spin box, menu item, page tab, hyperlink |
| `unnamed element` | It is showing (or only scrolled out of view), has no children, takes up space, is not a window, is not a control, and has no name |

Only an unlabelled control fails the report. An unnamed element is a prompt to look: Compose's own guidance is that a purely decorative image has no content description, so failing on it would fail correct code.

**A clickable element without a role is only an unnamed element.** Compose gives `Modifier.clickable { … }` with no `role` no role at all, so it reads as `unknown`, and the report lists it as an unnamed element, not as an unlabelled control. Give such an element a role (below) and the report checks it as a control.

### Text output

One block per window with findings, each finding as its problem and the element as `dump` prints it, then a summary:

```
$ cdb accessibility
window 0 "cdb sample"
  unnamed element  unknown [tag=logo] 0,169 24x24 enabled showing
  unnamed element  unknown 0,193 40x40 enabled showing
Every control has a label. 2 elements have no name, which is fine if they are only decorative.
```

(Shortened: on the sample app the main window lists seven unnamed elements, eight on Compose 1.12.2, and the summary counts them all.)

```
$ cdb accessibility -w Dialog
window 1 "Dialog"
  unlabelled control  push button 12,77 24x24 enabled showing
1 control has no label.
```

With nothing found: `Every control and element in MyApp (pid 4812) has a name a screen reader can read.`

### JSON output

```json
{"windows":[{"index":1,"title":"Dialog","findings":[
  {"problem":"unlabelledControl","node":{"role":"push button","states":["enabled","showing"],"bounds":{"x":12,"y":77,"width":24,"height":24},"windowIndex":1,"children":[]}}]}],
 "unlabelledControls":1,"unnamedElements":0,"isComplete":true}
```

(Printed on one line; wrapped here.) The fields are a contract: added, never renamed.

| Field | Meaning |
| --- | --- |
| `windows` | Every audited window, also those with no findings: `index`, `title`, `findings` |
| `findings[].problem` | `unlabelledControl` or `unnamedElement` |
| `findings[].node` | The element, as `find --json` writes it |
| `unlabelledControls`, `unnamedElements` | The counts over all windows |
| `isComplete` | `false` when the tree was too large or the app too busy to read it all |

### Notes on stderr

- No window showing: `No window of MyApp (pid 4812) is showing.`, exit 0.
- A partial tree: `Warning: the tree was too large or the app too busy to read it all in time, so this report may miss elements. Select one window with -w, or retry.`, followed by the findings that were read.

### Exit codes

| Code | When |
| --- | --- |
| 0 | No unlabelled control. Unnamed elements may be listed |
| 1 | At least one unlabelled control, or the window was not found |
| 2 | Bad usage, or the app rejected the request |
| 3 | No app found, or the app could not be reached |
| 4 | The agent hit an internal error |

The MCP tool [`accessibility`](../mcp.md#reading) answers the same report.

### In CI

```bash
cdb launch --jar build/compose/jars/MyApp.jar --name MyApp
cdb wait "Welcome" -a MyApp
cdb accessibility -a MyApp --json > build/accessibility.json
status=$?
cdb kill -a MyApp --force || true
exit $status
```

The job fails when a control has no label, and the report names it. The audit includes controls a scroll pane has scrolled out of view, so one pass covers a long scrolling column; a lazy list's rows that were never composed are not in the tree, so scroll to reach them. Audit each screen the job reaches, for example as steps of a [`cdb run` script](scripting.md) after the taps that open it.

### Fixing what it finds, in Compose

| Finding | Fix |
| --- | --- |
| An icon-only button | `IconButton(onClick = onSettings) { Icon(painter, contentDescription = "Settings") }` |
| A custom clickable | `Modifier.semantics { contentDescription = "Close" }`, and a role so it is checked as a control: `Modifier.clickable(role = Role.Button) { … }` |
| A text field | A `label`: `TextField(value, onValueChange, label = { Text("Search") })` |
| A check box or switch beside its text | Make the row toggleable, so the row is one control named by its text: `Row(Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = onChecked)) { Checkbox(checked, onCheckedChange = null); Text("Remember me") }` |
| A decorative image | Nothing: `contentDescription = null` is right. It stays listed as an unnamed element and does not fail |

That `Modifier.clickable(role = Role.Button)` reads as `push button` is inferred from `IconButton`, which does; it has not been seen on a sample app.

On Compose 1.5 to 1.10, when the agent cannot read an element's semantics, a text field has no name (the agent never reads typed text as a name), so the report lists it as an unlabelled control even when it has a label. This has not been seen on the sample apps.

Next: [Client library](../client-library.md)
