[Docs](../README.md) › [Commands](README.md) › Input

# Input

Send pointer gestures, text and keys into the app, and use its clipboard.

- Pointer: [`tap`](#cdb-tap), [`double-tap`, `right-click`, `hover`](#cdb-double-tap-cdb-right-click-cdb-hover), [`long-press`](#cdb-long-press), [`scroll`](#cdb-scroll), [`drag`](#cdb-drag)
- Keyboard: [`type`](#cdb-type), [`key`](#cdb-key), [`paste`](#cdb-paste)
- Menu bar: [`menu`](#cdb-menu)
- Clipboard: [`clipboard get` and `clipboard set`](#cdb-clipboard)

All of them send events into the app's windows from inside its process. Your real mouse does not move, and no window takes focus. The app does not need to be the active application.

Every command here selects its element with the shared selector described in [Concepts: Selectors](../concepts.md#selectors). Each command answers once the app has received the input. It does not wait for the app to react: follow it with [`cdb wait`](checking.md#cdb-wait) for that.

## Waiting for the target

A command that names an element first waits up to 2 seconds for it to appear, then acts in the same request, so `cdb tap "Get started"` followed straight away by `cdb tap "Continue"` works while the next screen is still coming in. `--wait <duration>` changes how long (at most `60s`); `--wait 0` fails at once. The wait covers a missing element, a missing window named with `-w`, and no window showing yet. It does not cover a numbered element (`--mark`): a number points into a past screenshot, so waiting cannot bring it back. Waits longer than a second show a `waiting for …` line on stderr when stderr is a terminal.

`--wait` takes effect only when there is an element to wait for. `type`, `key` and `paste` without a target, and `scroll` without `--in` or `--to`, or with `--until` (which has its own `--timeout`), refuse a wait above 0 with exit 2, naming the flag to add. Without a target, `type`, `key` and `paste` still look for the focused element for up to a second before saying nothing has focus, since Compose can show the focus a tap moved a moment after the tap. `--wait 0` is accepted everywhere, since it asks for no wait:

```
$ cdb type hello --wait 5s
Error: --wait needs a target: add --into, --into-tag or --into-mark
```

## Scrolling the target into view

An element that sits in a scroll pane but is scrolled out of it is not showing. `tap`, `double-tap`, `right-click`, `hover`, `long-press`, `drag` (both ends), and `type`, `key` and `paste` with a target scroll the nearest scroll pane first, one wheel step at a time, until the element is fully inside the pane, then act on it in the same request. The result says so: `Tapped push button "Save" at 40,515 after scrolling 6 steps`, and `--json` gains `scrolledSteps` (written only when above 0). `--no-scroll` skips this and acts where the element is, which for an element that is not showing is a miss.

- If the element is still scrolled out after up to 50 steps, or the pane stops moving, nothing is pressed and the command exits 1: `"Save" is scrolled out and 50 steps did not bring it into view`.
- When no match is showing but some are scrolled out, `--index` counts among the scrolled-out matches, so `--index 1` is the second of them in tree order.
- A numbered element (`--mark`) that has scrolled out is never scrolled for: the number points into a past screenshot. Take a new one, or use the element's text.
- An element that is not in the tree at all, as in a lazy list far from the viewport, cannot be scrolled to this way. Use [`scroll --until`](#cdb-scroll).
- An agent from before this feature ignores `--no-scroll` and does not scroll.

---

## `cdb tap`

Tap an element by its text, its test tag or window coordinates.

```
cdb tap <text> [--contains | --regex] [--role <role>] [--index <n>] [-w <window>] [--wait <duration>] [--no-scroll]
cdb tap --tag <tag> [--role <role>] [--index <n>] [-w <window>] [--wait <duration>] [--no-scroll]
cdb tap --role <role> [--index <n>] [-w <window>] [--wait <duration>] [--no-scroll]
cdb tap --at <x>,<y> [-w <window>] [--wait <duration>]
cdb tap --mark <n> [-w <window>] [--wait <duration>] [--no-scroll]
```

```bash
cdb tap "Settings"
cdb tap "^Save" --regex --role "push button"
cdb tap --tag increment
cdb tap --at 50,20
cdb tap --mark 12
```

| Flag | Meaning |
| --- | --- |
| `<text>` | Text of the element to tap: an exact match on its name, unless `--contains` is given |
| `--contains` | Match the text anywhere in the element's name |
| `--regex` | Read the text as a regular expression that may match anywhere in the name. Anchor it with `^` and `$` |
| `--tag <tag>` | Test tag of the element to tap |
| `--role <role>` | Role as `dump` prints it, for example `"push button"`. With a text or tag it narrows that match |
| `--at <x>,<y>` | Window coordinates to tap, as in `dump` |
| `--index <n>` | Which match to tap when several match, counting from 0. Not with `--at` or `--mark` |
| `--mark <n>` | Number of the element to tap, from the last numbered screenshot ([`cdb screenshot --marks`](reading.md#numbered-screenshots)) |
| `-w`, `--window` | Window to act on, by title or index. All windows by default |
| `--wait <duration>` | Wait up to this long for the element to appear (default 2s; 0 to fail at once). At most `60s`. See [Waiting for the target](#waiting-for-the-target) |
| `--no-scroll` | Do not scroll a scrolled-out element into view first. See [Scrolling the target into view](#scrolling-the-target-into-view) |

Give exactly one of a text, `--tag`, `--role` alone, `--at`, or `--mark`. The tap lands at the centre of the element: a press, a release and a click, from one read of the tree, so the element cannot move in between.

### Output

```
$ cdb tap Increment
Tapped push button "Increment" at 56,24

$ cdb tap --at 50,20
Tapped at 50,20

$ cdb tap --mark 1
Tapped push button "Increment" at 56,24
```

`--json`:

```json
{"kind":"tapped","node":{"role":"push button","name":"Increment","states":["enabled","focused","showing"],"bounds":{"x":0,"y":6,"width":112,"height":36},"testTag":"increment","windowIndex":0,"children":[]}}
```

### Failures

```
$ cdb tap Incremnt
No element "Incremnt" in SampleAppKt (pid 59267). Closest: "Increment", "Animate", "Line 1"

$ cdb tap --tag nope
No element tagged "nope" in SampleAppKt (pid 59267). Closest: "logo", "rows", "card"

$ cdb tap --contains Row
10 elements match in SampleAppKt (pid 59267); use --index to pick one:
  0  label "Row 1" at 459.5,56.5
  1  label "Row 2" at 460.5,73.5
  …
```

When the element is still missing after the wait, the message says how long cdb waited:

```
$ cdb tap Continue
No element "Continue" in SampleAppKt (pid 59267) after waiting 2s. Closest: "Get started"
```

An agent older than the wait ignores it and answers at once. After such a miss, cdb asks the agent what it supports, and if it cannot wait, prints the miss without the wait and a note on stderr:

```
No element "Continue" in SampleAppKt (pid 59267). Closest: "Get started"
SampleAppKt (pid 59267)'s agent cannot wait for elements; ran without waiting. Update cdb in the app to wait.
```

cdb asks only after a miss, so a command that succeeds costs no extra request.

Coordinates outside the window, or an `--index` out of range, are refused with exit 2.

**Exit codes, for all pointer commands:** 0 done; 1 no match, several matches, a numbered element that changed, an element still scrolled out after scrolling, or the app was too busy; 2 bad usage, including a `--wait` above 0 with nothing to wait for, or above `60s`, a number when the app has no numbers, a number outside the last numbered screenshot, `-w` naming another window than the number's, or an unreadable mark file; 3 no app, or the agent is too old for the command; 4 agent error. The `--mark` refusals and their messages are listed under [Numbered screenshots](reading.md#numbered-screenshots).

---

## `cdb double-tap`, `cdb right-click`, `cdb hover`

The other single-point gestures. Same selector and flags as `tap`, including `--mark` and `--wait`.

```
cdb double-tap | right-click | hover <element, as for tap> [-w <window>] [--wait <duration>] [--no-scroll]
```

```bash
cdb double-tap "Item 3"
cdb double-tap "^Row [0-9]+$" --regex --index 2
cdb right-click --tag file-row --index 2
cdb right-click --role image --index 0
cdb hover --tag settings-button
cdb hover "Help" --role "push button"
```

| Command | What it sends |
| --- | --- |
| `double-tap` | Two clicks with click counts 1 and 2, timestamped 50 ms apart, well inside Compose's double-tap timeout |
| `right-click` | A secondary-button click, marked as the popup trigger, so a `ContextMenuArea` opens |
| `hover` | The pointer enters and moves to the element. It stays there, so a tooltip stays up |

A context menu and a tooltip show up in `dump` once open, so you can read and tap them.

```
$ cdb double-tap --tag double-target
Double-tapped unknown at 640,20

$ cdb right-click "Right-click me"
Right-clicked label "Right-click me" at 668,88.5

$ cdb hover --tag hover-target
Hovered over unknown at 640,117
```

`--json` result kinds: `doubleTapped`, `rightClicked`, `hovered`, each with the `node` (absent for `--at`).

---

## `cdb long-press`

Press and hold an element.

```
cdb long-press <element, as for tap> [--hold <duration>] [-w <window>] [--wait <duration>] [--no-scroll]
```

```bash
cdb long-press "Photo" --hold 2s
cdb long-press "^Photo" --regex --role image
```

Same selector and flags as `tap` (including `--mark` and `--wait`), plus:

| Flag | Meaning | Default |
| --- | --- | --- |
| `--hold <duration>` | How long to hold, from `600ms` to `30s` | `1s` |

The minimum is above Compose's 500 ms long-press timeout. The release is always sent, even when cdb is interrupted, so no button is left held down.

```
$ cdb long-press --tag long-target --hold 700ms
Long-pressed unknown at 640,60
```

`--json` result kind: `longPressed`.

---

## `cdb scroll`

Scroll the window, an element in it, or what is under a point, by wheel steps, until an element shows, or to bring one into view.

```
cdb scroll [up|down|left|right] [--in <text> | --in-tag <tag> | --in-role <role>] [--steps <n>] [--wait <duration>]
cdb scroll [up|down|left|right] --at <x,y> [--steps <n>] [-w <window>] [--wait <duration>]
cdb scroll --to <text> [--to-contains | --to-regex] | --to-tag <tag> | --to-role <role> | --to-mark <n> [--to-index <n>] [--max-steps <n>] [-w <window>] [--wait <duration>]
cdb scroll [direction] --until <text> | --until-tag <tag> [--max-steps <n>] [--timeout <duration>] [container flags]
```

The container flags include `--in-mark <n>`, also with `--until`: `cdb scroll --until "Row 40" --in-mark 7` scrolls inside the element numbered 7 until `Row 40` shows. The element to scroll until takes no number: scrolling moves it, so after one step it would no longer be where the picture showed it.

`--to` finds the element, finds the nearest scroll pane around it, and wheels that pane, vertically first and then horizontally, until the element is fully inside the pane. No container needs naming. It takes no direction, `--until`, `--until-tag`, `--in…`, `--steps` or `--timeout`; each exits 2 naming the flag as typed. The bare `--contains`, `--regex` and `--role` belong to `--until`, so with `--to` they exit 2 and point to the `--to-` form: `--role does not go with --to; use --to-role`. `--to-contains`, `--to-regex`, `--to-role` and `--to-index` narrow it as the `--in…` flags do. `--to-index` counts among the scrolled-out matches when none show. A `--to-mark` whose element is not fully in view is refused with `Marked element <n> is not fully in view, and a mark can't be followed while scrolling. Use its text instead: "<name>"`.

```bash
cdb scroll --to "Save"
cdb scroll down --in-tag results --steps 5
cdb scroll up --at 400,300
cdb scroll --until "Item 80" --in-tag results
cdb scroll --until "^Item 8[0-9]$" --regex --in-role list
cdb scroll right --in-tag columns
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `<direction>` | `up`, `down`, `left` or `right` | `down` |
| `--in <text>` | Text of the element to scroll inside: exact, unless `--in-contains` | the window's content |
| `--in-contains`, `--in-regex` | How `--in` matches | |
| `--in-tag <tag>` | Test tag of the element to scroll inside | |
| `--in-role <role>` | Role of the element to scroll inside, or narrows `--in`/`--in-tag` | |
| `--in-index <n>` | Which container when several match | |
| `--in-mark <n>` | Number of the element to scroll inside, from the last numbered screenshot | |
| `--at <x,y>` | Window point to scroll at, whatever is under it. Does not go with `--in…`, `--to…` or `--until…`; each exits 2 naming the flag as typed | |
| `--steps <n>` | Wheel steps to scroll, 1 to 100 | `3` |
| `--until <text>` | Scroll until the element with this text shows: exact, unless `--contains` | |
| `--contains`, `--regex` | How `--until` matches | |
| `--until-tag <tag>` | Scroll until the element with this test tag shows | |
| `--role <role>` | Role of the element to scroll to; narrows `--until`/`--until-tag` | |
| `--to <text>` | Scroll the element with this text into view: exact, unless `--to-contains`. Also `--to-tag`, `--to-role`, `--to-regex`, `--to-index`, `--to-mark` | |
| `--max-steps <n>` | Most wheel steps with `--until` or `--to`, 1 to 500 | `50` |
| `--timeout <duration>` | Give up `--until` after this long | `10s` |
| `-w`, `--window` | Window to act on | all windows |
| `--wait <duration>` | Wait up to this long for the `--in` or `--to` element to appear; `0` fails at once. Above 0, needs a container, `--at` or `--to` and does not go with `--until` | `2s` |

- One step is one wheel event that moves about 50 points: 5 wheel notches on macOS and 4 on Linux. On Windows, where Compose scrolls a twentieth of the pane per notch, the number of notches comes from the height (or width) of the container you scroll, or of the window when you name none. `left` and `right` are wheel events with Shift held, which Compose reads as horizontal.
- With `--until`, cdb reads the tree, and scrolls one step at a time until the element is shown inside the container (or the window). "Shown" means its bounds lie inside the container's, give or take one point, so an element that exists but is off screen in a long column does not count. It stops at the first shown match; `--index` is not accepted.
- When two steps in a row change nothing inside the container, it has reached the end.

### Output

```
$ cdb scroll down --in-tag rows --steps 2
Scrolled down 2 steps in scroll pane "rows"

$ cdb scroll --to "Save"
Scrolled "Save" into view (6 steps)

$ cdb scroll --to "Save"
"Save" was already in view

$ cdb scroll --until "Row 40" --in-tag rows
Scrolled to label "Row 40" in 6 steps

$ cdb scroll --until "Row 999" --in-tag rows
Scrolled to the end of the element with tag "rows" in 4 steps without finding text "Row 999" in SampleAppKt (pid 59267). Closest: "Row 39", "Row 49", "Row 37"
```

A numbered container is named by its number: `Scrolled to the end of element 9 (list "Rows") in 3 steps without finding tag "save" in …`.

`--json` result kinds: `scrolled` (`container` node when one was given, `steps`) and `scrolledTo` (`node`, `steps`, also the answer to `--to`, with `steps` 0 when the element was already in view):

```json
{"kind":"scrolledTo","node":{"role":"label","name":"Row 45","states":["enabled","showing"],"bounds":{"x":440,"y":174,"width":50,"height":17},"windowIndex":0,"children":[]},"steps":1}
```

`scroll --to` with no such element exits 1 with the closest matches and a hint: `If it is in a lazy list, try cdb scroll --until "Save"`. With an element that stays scrolled out, it exits 1 with `"Save" is scrolled out and 50 steps did not bring it into view`.

`scroll --until` that does not find the element, at the end of the list or at `--max-steps` or `--timeout`, exits 1 with the closest matches seen along the way.

`--until` looks only at rows the scroll pane shows. Rows it does not show, including those Compose 1.12.2 keeps laid out just past the visible end, are in the tree as `scrolled_out` rather than `showing`, and cdb skips them, as every command does.

---

## `cdb drag`

Drag from an element or window coordinates to another, with the mouse button held down, optionally through points on the way.

```
cdb drag <start, as for tap> <end: --to <text> | --to-tag <tag> | --to-role <role> | --to-at <x>,<y> | --to-mark <n>> [--via <x>,<y>]... [--steps <n>] [--duration <duration>] [-w <window>] [--wait <duration>] [--no-scroll]
```

```bash
cdb drag "Card A" --to "Done column"
cdb drag "Card A" --to-role list --to-index 1
cdb drag --at 120,300 --to-at 480,300 --steps 20 --duration 500ms
cdb drag --tag card --via 300,80 --to-at 40,80
```

The start takes the shared selector (`<text>`, `--contains`, `--regex`, `--tag`, `--role`, `--index`, `--at`, `--mark`) and `--wait`, which waits until both ends are there; a drag with a numbered (`--mark` or `--to-mark`) end does not wait. The end has its own:

| Flag | Meaning | Default |
| --- | --- | --- |
| `--to <text>` | Text of the element to drag to: exact, unless `--to-contains` | |
| `--to-contains`, `--to-regex` | How `--to` matches | |
| `--to-tag <tag>` | Test tag of the element to drag to | |
| `--to-role <role>` | Role of the element to drag to, or narrows `--to`/`--to-tag` | |
| `--to-index <n>` | Which end element when several match | |
| `--to-at <x>,<y>` | Window coordinates to drag to | |
| `--to-mark <n>` | Number of the element to drag to, from the last numbered screenshot | |
| `--via <x>,<y>` | Window point the pointer passes through on its way to the end. Repeat it for a path of up to 20 points | none |
| `--steps <n>` | Pointer moves the drag takes, 1 to 200 | `10` |
| `--duration <duration>` | How long the drag takes, at most `30s` | `300ms` |

cdb presses at the start, moves in a straight line in `--steps` even steps over `--duration`, and releases at the end. Both ends are found in one read of the tree. An end element that moves during the drag is not followed. The release is always sent.

**A path: `--via`.** With `--via`, the pointer goes from the start through each via point in order, then to the end, in straight segments. `--steps` is the total over the whole path: each segment gets a share by its length, and at least one step. The path may turn back on itself (a drag through a drop zone and back to the start works on Compose 1.5.12 and 1.12.2). Via points are window coordinates, as `dump` prints them; the start and end keep every selector and number they take.

| Case | Message | Exit |
| --- | --- | --- |
| Fewer steps than segments | `--steps 2 is fewer than the 3 segments of the path; give at least 3.` | 2 |
| More than 20 via points | `--via gives 21 points; a path takes at most 20.` | 2 |
| A via point outside the window | `Demo (pid 4812) rejected the request: The via point 9000,253 is outside the window "cdb sample"`. Nothing is pressed | 2 |
| An end outside the window | `Demo (pid 4812) rejected the request: The point 9000,253 is outside the window "cdb sample"`. Nothing is pressed | 2 |
| An agent older than the path | `The agent in Demo (pid 4812) is older and doesn't support --via; relaunch it with cdb launch` | 3 |

A drag without `--via` is sent exactly as before, so it works with older agents.

```
$ cdb drag --tag card --to "Drop zone"
Dragged unknown at 640,253 to label "Drop zone" at 794,241.5
```

`--json` result kind `dragged`, with `from` and `to` nodes; an end given as a point is left out.

When an end matches nothing, the message names both selectors, since the agent cannot tell which end missed. When both ends are numbers, it says an end is no longer where the numbered screenshot showed it, lists what is there now, and asks for a new numbered screenshot (exit 1); when one end is a number, the usual message adds `If the screen changed, take a new numbered screenshot: cdb screenshot --marks`.

---

## `cdb type`

Type text into the element that has keyboard focus, or into one you name.

```
cdb type <text> [--into <text> [--contains | --regex] | --into-tag <tag> | --into-mark <n>] [--role <role>] [--index <n>] [--clear] [-w <window>] [--wait <duration>] [--no-scroll]
```

```bash
cdb type "hello world" --into "Search"
cdb type "secret" --into-tag password --clear
cdb type "more"                                   # into whatever has focus
cdb type -- "-starts with a dash"
cdb type "" --clear --into "Search"                # only clear the field
```

| Flag | Meaning |
| --- | --- |
| `<text>` | Text to type, as one argument. A newline is pressed as Enter and a tab as Tab. Put `--` before a text that starts with `-` |
| `--into <text>` | Text of the element to tap before typing: exact, unless `--contains` |
| `--contains`, `--regex` | How `--into` matches |
| `--into-tag <tag>` | Test tag of the element to tap before typing |
| `--role <role>` | Role of the element, or narrows `--into`/`--into-tag` |
| `--index <n>` | Which match when several match |
| `--into-mark <n>` | Number of the element to tap before typing, from the last numbered screenshot |
| `--clear` | Select everything in the element and delete it before typing. With an empty text, only clear it |
| `-w`, `--window` | Window to act on |
| `--wait <duration>` | Wait up to this long for the `--into` element to appear (default 2s; 0 to fail at once). Above 0, needs `--into`, `--into-tag` or `--into-mark` |

`type` uses `--help` only, without `-h`, so `-h` stays usable as text after `--`.

- **Focus.** With `--into`, cdb taps the element first and checks that it took keyboard focus. Without it, the keys go to the element that has focus (the `focused` state in `dump`). Keys never go to another window.
- **Text.** Up to 10,000 characters (UTF-16 units) per command, sent in small steps so the UI thread is never held for long. Accented letters and emoji arrive intact.
- **Passwords.** The typed text never appears in cdb's output, errors or logs. Only the character count is reported.

```
$ cdb type hello --into Search
Typed 5 characters into text "Search"

$ cdb type abc
Typed 3 characters

$ cdb type "" --clear --into Search
Cleared text "Search"
```

Without `--into`, clearing says `Cleared the focused element`. `--json` is the same as for typing, with `characterCount` 0.

`--json`: kind `typed`, with `node` (when `--into` was used) and `characterCount`.

| Case | Message | Exit |
| --- | --- | --- |
| Nothing has focus | `SampleAppKt (pid 59267) rejected the request: No element has keyboard focus; name an element to type into` | 2 |
| Nothing has focus and a file dialog is open | `No focused element in SampleAppKt (pid 59267).`, then the file dialog hint ([A file dialog is open](../troubleshooting.md#a-file-dialog-is-open)) | 1 |
| Empty text without `--clear` | `The text to type is empty. To only clear a field, add --clear.` | 2 |
| Empty text, older agent | `The agent in SampleAppKt (pid 59267) is older and doesn't support --clear with an empty text; relaunch it with cdb launch` | 3 |
| The element did not take focus | `SampleAppKt (pid 59267) rejected the request: The <role> "<name>" did not take keyboard focus` | 2 |

`key` says the same, ending in "to press the keys on".

---

## `cdb key`

Press keys in order on the element that has keyboard focus, or on one you name.

```
cdb key <keys>... [--on <text> [--contains | --regex] | --on-tag <tag> | --on-mark <n>] [--role <role>] [--index <n>] [-w <window>] [--wait <duration>] [--no-scroll]
```

```bash
cdb key enter
cdb key tab tab enter
cdb key cmd+a backspace --on "Search"
cdb key ctrl+shift+k
cdb key enter --on "Search" --role text
```

Each key is modifiers and a key joined by `+`. Case does not matter.

| | Names |
| --- | --- |
| Keys | `a`–`z`, `0`–`9`, `enter` (alias `return`), `tab`, `escape` (alias `esc`), `backspace`, `delete`, `space`, `up`, `down`, `left`, `right`, `home`, `end`, `page_up`, `page_down`, `f1`–`f12` |
| Modifiers | `shift`, `ctrl` (alias `control`), `alt` (aliases `option`, `opt`), `meta` (aliases `cmd`, `command`) |

The element flags (`--on`, `--on-tag`, `--on-mark`, `--contains`, `--regex`, `--role`, `--index`, `-w`, `--wait`) work as `type --into` does.

Letters, space and unshifted digits also type their character, as a real keyboard does, unless `ctrl`, `alt` or `meta` is held. Every key and modifier pressed is released, even on failure. On macOS the usual shortcuts use `cmd`: `cmd+a`, `cmd+c`.

```
$ cdb key enter
Pressed enter

$ cdb key cmd+a backspace --on Search
Pressed cmd+a backspace on text "Search"
```

`--json`: kind `pressed`, with `node` when `--on` was used, and `menuItems`, present only when the keys chose menu items: their paths, in press order.

With the macOS screen menu bar, a key event sent to the window never reaches the native menu's shortcuts, so cdb chooses the enabled item that has that shortcut itself, and says so:

```
$ cdb key meta+3
Pressed meta+3 (chose View > Work)
```

An item an earlier key disabled is not chosen: that key is refused with `"Work" is disabled` and exits 2; the keys before it have already been pressed.

With a menu bar inside the window, keys are sent as usual and the app's own bindings act. A shortcut on a key `cdb key` has no name for, such as punctuation, is shown by `cdb menu` as `meta+comma` and is never chosen by `key`; use `cdb menu` for that item.

An unknown name exits 2 and lists the valid ones:

```
Error: invalid value for <keys>: "foo" is not a key. Keys: a, b, c, …, f12, return, esc.
```

---

## `cdb menu`

List the app's menu bar, or choose an item by its menu path.

```
cdb menu [<name>...] [-w <window>]
```

```bash
cdb menu
cdb menu "View" "Work"
cdb menu "File" "Export…" -w "Main"
```

With no names it lists the menu bar of the window that has one (`-w` picks the window). With names it chooses the item at that path: the menus by name, then the item. It works with the macOS screen menu bar, which `tap` cannot reach, and with a menu bar inside the window. The item runs as a click on it would run, once, on the app's UI thread. cdb never opens a menu, so menus an app fills only when opened list as empty and cannot be chosen from.

A name matches exactly, or else ignoring case and a trailing `…`. The Java `java.awt.MenuBar` and the application menu macOS adds (About, Quit, Hide) are not covered.

```
$ cdb menu
View
  Work       meta+3
  Export…            disabled
  Dark mode  meta+d  checked
Help
  About

$ cdb menu "View" "Work"
Chose View > Work in SampleAppKt (pid 59267)
```

Each level is indented two spaces, and the shortcut and `disabled` or `checked` columns line up within a menu. A shortcut is written as `cdb key` takes it, so it can be passed on unchanged.

`--json`, listing: `{"name", "pid", "window", "menus"}`; choosing: `{"name", "pid", "window", "path", "item"}`. Each entry has `name`, `kind` (`menu`, `item`, `check_item`, `radio_item`, `unknown`), `shortcut`, `isEnabled`, `isChecked` and `children`.

### Failures

```
$ cdb menu "View" "Wrk"
No menu entry "View > Wrk" in SampleAppKt (pid 59267). Closest: "Work", "Export…"

$ cdb menu
No menu bar in SampleAppKt (pid 59267)

$ cdb menu "View" "Export…"
SampleAppKt (pid 59267) rejected the request: "Export…" is disabled

$ cdb menu "View"
SampleAppKt (pid 59267) rejected the request: "View" is a menu; name one of its items: "Work", "Export…"

$ cdb menu "View" "Work" "Now"
SampleAppKt (pid 59267) rejected the request: "Work" is an item, not a menu
```

A name below a menu cdb cannot read, one the app fills only when opened, is refused the same way: `"Help" has no items cdb can read; menus the app fills only when opened can't be read`.

**Exit codes:** 0 done; 1 no such menu or item (with the closest names at the level that failed), or no menu bar; 2 a disabled item, a path that ends on a menu or goes on past an item or an unreadable menu, or bad usage; 3 no app, or the agent is too old for `menu`; 4 agent error.

---

## `cdb paste`

Paste text into the element that has keyboard focus, or into one you name, through the clipboard. The clipboard is put back afterwards.

```
cdb paste <text> [--into <text> [--contains | --regex] | --into-tag <tag> | --into-mark <n>] [--role <role>] [--index <n>] [--no-restore] [-w <window>] [--wait <duration>] [--no-scroll]
```

```bash
cdb paste "hello world" --into "Search"
cdb paste "hello world" --into "^Search" --regex --role text
cdb paste "https://example.com" --no-restore
```

The element flags are those of `type` (`--into`, `--into-tag`, `--into-mark`, `--contains`, `--regex`, `--role`, `--index`, `-w`, `--wait`), plus:

| Flag | Meaning |
| --- | --- |
| `--no-restore` | Leave the pasted text on the clipboard instead of putting back what was there |

How it works: cdb saves everything on the clipboard (every format it offers: text, rich text, images, files), puts the text there, presses the paste shortcut (`cmd+v` on macOS, `ctrl+v` elsewhere), waits for the app to read it, and restores what was saved. This exercises the app's own paste handling, unlike `type`.

```
Pasted 5 characters into text "Search"
```

`--json`: kind `pasted`, with `node` and `characterCount`, never the text.

- A clipboard format that cannot be read, or a clipboard over 64 MB, is refused before anything changes (exit 2). The message suggests `--no-restore`.
- A restore that fails after a successful paste exits 4 and says that the text was pasted but the clipboard could not be put back.

`paste` touches your real system clipboard, briefly.

---

## `cdb clipboard`

Read or write the app's clipboard, which is the system clipboard.

```bash
cdb clipboard get
cdb clipboard set "https://example.com"
cdb -a MyApp clipboard get
```

| Command | What it does |
| --- | --- |
| `clipboard get` | Print the text on the clipboard exactly as it is. A newline is added only when stdout is a terminal. Prints nothing when the clipboard holds no text |
| `clipboard set <text>` | Put text on the clipboard. Put `--` before a text that starts with `-` |

Both take `-a` and `--json`. `--json` for `get` is `{"kind":"clipboard","text":"…"}`, with `text` left out when there is no text. `set` prints `Set the clipboard (<n> characters)`. Only text is supported.

Clipboard calls run off the app's UI thread and give up after 2 seconds.

Next: [Waiting and checking](checking.md)
