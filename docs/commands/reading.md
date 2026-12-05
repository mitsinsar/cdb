[Docs](../README.md) › [Commands](README.md) › Reading the screen

# Reading the screen

See what is in the app's windows: the whole tree, the elements that match a selector, or a picture.

- [`cdb dump`](#cdb-dump): print the UI tree
- [`cdb find`](#cdb-find): list the elements that match a selector
- [`cdb screenshot`](#cdb-screenshot): save a window as a PNG, with [numbered elements](#numbered-screenshots), or [compared with a baseline](#comparing-with-a-baseline)
- [`cdb record`](#cdb-record): record a window as an animated GIF or PNG frames

The line format, roles, states and coordinates are explained in [Concepts: Elements and the tree](../concepts.md#elements-and-the-tree).

---

## `cdb dump`

Print the UI tree of the app's windows.

```
cdb dump [-a <app>] [-w <window>] [--compact [--max-depth <n>]] [--filter <text>] [--json]
```

```bash
cdb dump
cdb dump --compact
cdb dump --compact --filter Settings --max-depth 4
cdb dump --json --filter Search
cdb dump -w 1
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-a <app>` | App to act on, by name or pid | the only running app |
| `-w`, `--window <title or index>` | Window to dump. A number is an index | all windows |
| `--compact` | A short tree for reading: named nodes only, one per line | |
| `--filter <text>` | Keep only nodes whose name, test tag or value contains this text (any case), and their ancestors | |
| `--max-depth <n>` | With `--compact`, cut nodes deeper than this, counting the window root as 1 | |
| `--json` | Print the tree as JSON | |

Rules: `--compact` cannot be combined with `--json`. `--max-depth` needs `--compact`. `--filter` needs `--compact` or `--json`.

### Output

The full tree lists every element, including the Swing containers Compose sits in:

```
window 0 "cdb sample"
  frame "cdb sample" 0,0 900x400 enabled showing
    root pane 0,0 900x400 enabled showing
      panel 0,0 0x0 enabled
      layered pane 0,0 900x400 enabled showing
        …
                groupbox 0,0 900x400 enabled showing
                  push button "Increment" [tag=increment] 0,6 112x36 enabled showing
                  label "Count: 0" 0,48 57x17 enabled showing
                  text "Search" 0,65 280x56 enabled showing
```

An element inside a scroll pane that the pane does not show, such as a row scrolled out of a list, is listed with `scrolled_out` instead of `showing`, and commands that look for elements skip it. An element that was not showing for another reason gets no `scrolled_out` ([Concepts](../concepts.md#elements-and-the-tree)). One the pane shows in part keeps `showing`. Every element of a menu bar is listed with `in menu bar`, in the window or not. With the macOS screen menu bar it is not in the window, so `tap` refuses it and points at [`cdb menu`](input.md#cdb-menu).

`--compact` skips nodes that have no name, tag or value and no named descendant, and folds the containers:

```
$ cdb dump --compact
window 0 "cdb sample"
  frame "cdb sample" 0,0 900x400 enabled showing
    groupbox 0,0 900x400 enabled showing
      push button "Increment" [tag=increment] 0,6 112x36 enabled showing
      label "Count: 0" 0,48 57x17 enabled showing
      text "Search" 0,65 280x56 enabled showing
      push button "Settings" 12,133 24x24 enabled showing
      unknown [tag=logo] 0,169 24x24 enabled showing
      password text "Password" value="***" 0,233 280x56 enabled showing
      check box "Remember me" value="0" [tag=remember] 500,220 120x24 enabled showing
      push button "Locked" 500,250 89x36 showing
      label "Picked" [tag=picked] 500,292 45x17 enabled selected showing
```

`--max-depth` replaces what it cuts with a count:

```
      scroll pane [tag=rows] 440,48 120x155 enabled showing
        … 11 more
```

`--filter` keeps the matches and the path to them:

```
$ cdb dump --compact --filter Increment
window 0 "cdb sample"
  frame "cdb sample" 0,0 900x400 enabled showing
    push button "Increment" [tag=increment] 0,6 112x36 enabled showing
```

An open popup or in-window dialog is part of the window's tree, after the content, and each of its elements carries its [layer](../concepts.md#layers). The sample with its `Actions` menu open (Compose 1.12.2, `--compact`, shortened):

```
$ cdb dump --compact
window 0 "cdb sample"
  frame "cdb sample" 0,0 900x400 enabled showing
    …
        push button "Actions" 770,6 92x36 enabled focused showing
        label "Last action: none" 770,48 114x17 enabled showing
        push button "Remove item" 770,65 130x48 enabled showing
        label "Not removed" 770,113 85x17 enabled showing
      scroll pane [tag=actions-menu] [popup layer 1] 770,48 112x112 enabled showing
        label "Rename" [popup layer 1] 770,56 112x48 enabled showing
        label "Archive" [popup layer 1] 770,104 112x48 enabled showing
        scroll bar value="0.0" [popup layer 1] 0,0 0x0 enabled
```

The full tree shows the layer's root too, which spans the window: `unknown [popup layer 1] 0,0 900x400 enabled showing`. With a dialog open, its elements read `[dialog layer 1]`:

```
      groupbox [dialog layer 1] 290,111 320x178 enabled showing
        label "Remove the item?" [dialog layer 1] 314,133 137x24 enabled showing
        text "Reason" [dialog layer 1] 314,153 272x56 enabled showing
        push button "Keep" [dialog layer 1] 430,245 71x36 enabled showing
        push button "Remove" [dialog layer 1] 509,245 94x36 enabled showing
```

Where the layer sits in the tree differs between Compose versions (on 1.5.12 the popup comes before the content); the layer numbers do not.

`--json` prints the agent's tree result: `windows` (each with its title, index and root node), `hasTestTags` and `isComplete`. Each node has `role`, `name`, `description`, `states`, `value`, `bounds` (`x`, `y`, `width`, `height`), `testTag`, `windowIndex`, `layer` (`index` and `kind`, only inside a layer) and `children`; empty fields are left out.

### Notes on stderr

- No window showing (for example, right after start-up): nothing on stdout, a note on stderr, exit 0.
- A filter that matches nothing: `No element contains "<text>" in its name, test tag or value.`, exit 0.
- A tree too large or an app too busy to read it all in time: the dump is printed, marked partial, with exit 0: `Warning: the tree was too large or the app too busy to read it all in time, so this dump is partial. Select one window with -w, or retry.`

**Exit codes:** 0 printed (even an empty or partial tree); 1 the window was not found or the app was too busy; 2 bad usage; 3 no app; 4 agent error.

---

## `cdb find`

List the elements that match a text, a test tag or a role, or that are under a point.

```
cdb find [<text>] [--contains | --regex] [--tag <tag>] [--role <role>] [--index <n>] [--value] [-w <window>] [-a <app>] [--json]
cdb find --mark <n> [--value] [-a <app>] [--json]
cdb find --at <x,y> [--value] [-w <window>] [-a <app>] [--json]
```

```bash
cdb find --role "check box"
cdb find "Volume" --value
cdb find "Item" --contains --role text
cdb find --json --tag increment
cdb find --mark 12
cdb find --at 56,24
```

| Flag | Meaning |
| --- | --- |
| `<text>` | Text of the elements to find: an exact match on their name, unless `--contains` is given |
| `--contains` | Match the text anywhere in the element's name |
| `--regex` | Read the text as a regular expression that may match anywhere in the name |
| `--tag <tag>` | Test tag of the elements to find |
| `--role <role>` | Role as `dump` prints it, for example `"push button"`. With a text or tag it narrows that match |
| `--index <n>` | Print only this match, counting from 0 |
| `--mark <n>` | The element numbered `n` on the last [numbered screenshot](#numbered-screenshots) |
| `--at <x,y>` | Window point to list the showing elements under, topmost first, in the coordinates `dump` prints |
| `--value` | Print only each match's value, one per line, empty when it has none. Not with `--json` |
| `-w`, `--window` | Window to search. All windows by default |

`find` returns every match in tree order, across the selected windows, and never complains that several match. A match inside a popup or dialog shows its [layer](../concepts.md#layers): `window 0 label "Rename" [popup layer 1] 770,56 112x48 enabled showing`. It sees only elements that are showing, so a row scrolled out of its list is not found ([Concepts](../concepts.md#elements-and-the-tree)). When an exact text matches no showing element but matches elements scrolled out of a scroll pane, the miss adds a line saying how many: `3 matches are scrolled out of view; bring one in with cdb scroll --to "Save"`. Give one of a text, `--tag`, `--role`, `--mark` or `--at`.

### What is at a point: `--at`

`find --at x,y` lists every showing element whose visible part holds the point, topmost first: the element drawn on top is the first line, and the lines after it are what it sits in. The window itself (frame, root pane and the like) is left out. Edges count, so a point on an element's border finds it. An element scrolled out of its pane, or clipped by its pane's edge where the point is, is not listed.

```
$ cdb find --at 56,24
window 0 push button "Increment" [tag=increment] 0,6 112x36 enabled showing
window 0 groupbox 0,0 900x400 enabled showing
window 0 unknown 0,0 900x400 enabled showing
…
```

When a popup or dialog is open, its elements come first, topmost layer first, before anything deeper in the content beneath. A popup counts as on top only inside its area, the one [numbered screenshots](#numbered-screenshots) treat as covered: its root spans the window, so the root comes after the content, and beside an open menu or tooltip the content's element is still the first line. With the sample's menu open, at the middle of `Rename` (Compose 1.12.2):

```
$ cdb find --at 826,80
window 0 label "Rename" [popup layer 1] 770,56 112x48 enabled showing
window 0 scroll pane [tag=actions-menu] [popup layer 1] 770,48 112x112 enabled showing
window 0 groupbox [popup layer 1] 770,48 112x112 enabled showing
window 0 push button "Remove item" 770,65 130x48 enabled showing
window 0 groupbox 0,0 900x400 enabled showing
…
window 0 unknown [popup layer 1] 0,0 900x400 enabled showing
```

The lines after the first differ between Compose versions. `--value` and `--json` work as for any `find` (`.nodes[0]` is the topmost element). cdb reads the window's tree with `dump` and finds the point itself, so this works with any agent version; a tree too large to read in time gives the [partial-tree warning](#notes-on-stderr) on stderr.

| Case | Message | Exit |
| --- | --- | --- |
| Nothing but the window under the point, or the point is outside it | `Nothing at 5000,5 in window 0 "cdb sample" of Demo (pid 4812); the window is 900x400.` | 1 |
| Several windows showing and no `-w` | `Several windows are showing in Demo (pid 4812): 0 "cdb sample", 1 "Dialog". Pick one with -w to find at 56,24.` | 2 |
| No window showing | `No window of Demo (pid 4812) is showing.` | 1 |
| With a text or `--tag` | `Give exactly one of a text, --tag, --at or --mark.` | 2 |
| With `--index` | `--index picks among matching elements, so it does not go with --at.` | 2 |

### A numbered element: `--mark`

`find --mark 12` prints the element numbered 12 on the last numbered screenshot, if it is still there, as one dump line. The number keeps its meaning: the same role, name, test tag and window, within one logical pixel of the same place ([the validity rule](#numbered-screenshots)). If the element moved or changed, `find` exits 1 naming what is there now, and never prints another element. `-w` naming another window is refused with exit 2.

### Output

One dump line per match, prefixed with its window, without children:

```
$ cdb find "Row" --contains --role label --index 0
window 0 label "Row 1" 440,48 39x17 enabled showing

$ cdb find "Remember me" --value
0
```

`--json`:

```json
{"kind":"found","nodes":[{"role":"push button","name":"Increment","states":["enabled","focused","showing"],"bounds":{"x":0,"y":6,"width":112,"height":36},"testTag":"increment","windowIndex":0,"children":[]}]}
```

A match inside a layer has a `layer` field after `windowIndex`:

```json
{"kind":"found","nodes":[{"role":"label","name":"Rename","states":["enabled","showing"],"bounds":{"x":770,"y":56,"width":112,"height":48},"windowIndex":0,"layer":{"index":1,"kind":"popup"},"children":[]}]}
```

No match exits 1 with the closest matches on stderr, as `grep` does: `No element "Volme" in MyApp (pid 4812). Closest: "Volume"`.

**Exit codes:** 0 at least one match; 1 no match; 2 bad usage (including `--index` out of range); 3 no app; 4 agent error.

---

## `cdb screenshot`

Save a screenshot of the app's window as a PNG. Give a text, `--tag`, `--role` or `--mark` to save only one element.

```
cdb screenshot [-o <file>] [-w <window>] [-a <app>] [--json]
               [--marks]
               [--compare <baseline> [--diff <file>] [--threshold <0-255>] [--tolerance <percent>]
                [--mask <x,y,width,height>]... [--mask-tag <tag>]...]
cdb screenshot [<text>] [--contains | --regex] [--tag <tag>] [--role <role>] [--index <n>] [--mark <n>]
               [-o <file>] [-w <window>] [-a <app>] [--json]
cdb screenshot --all-windows [-o <file>] [-a <app>] [--json]
```

```bash
cdb screenshot -o shot.png
cdb screenshot --marks -o shot.png
cdb screenshot --compare baseline.png --mask-tag clock
cdb screenshot --tag card -o card.png
cdb screenshot --mark 12 -o save-button.png
cdb screenshot --all-windows -o shots/app.png
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-o`, `--output <path>` | File to write the PNG to. An existing file is overwritten | `cdb-screenshot.png` |
| `-w`, `--window <title or index>` | Window to capture | the first showing window |
| `--marks` | Draw a numbered box around each element, print the list, and remember the numbers for `--mark` | off |
| `--compare <file>` | Compare with this PNG; exit 1 when they differ | off |
| `--diff <file>` | Where to write the difference image when they differ | `<output name>-diff.png` next to the output |
| `--threshold <n>` | A pixel differs when a colour channel differs by more than this, 0 to 255 | `8` |
| `--tolerance <p>` | Share of compared pixels that may differ, as a percentage such as `0.5%` | `0%` |
| `--mask <x,y,width,height>` | Leave this rectangle out, in window coordinates. Repeatable | none |
| `--mask-tag <tag>` | Leave out every element with this test tag. Repeatable | none |
| `<text>`, `--contains`, `--regex`, `--tag`, `--role`, `--index` | The one element to capture, as `find` and `tap` read them | the whole window |
| `--mark <n>` | The element numbered `n` on the last numbered screenshot, to capture alone | |
| `--all-windows` | Save one PNG per showing window, named from `-o` with the window's index before the extension | off |

`--marks` and `--compare` do not go together. With `--marks` the file written is the numbered picture; with `--compare` it is the plain screenshot.

The image covers the whole window at physical pixels. On a Retina display a 900x400 window gives an 1800x800 image at scale 2. Divide a pixel position by the scale to get the coordinates `tap --at` takes.

### Output

The file's absolute path:

```
$ cdb screenshot -o shot.png
/Users/me/shot.png
```

`--json` (never the image itself):

```json
{"path":"/Users/me/shot.png","width":1800,"height":800,"scale":2,"method":"skiko_snapshot"}
```

### One element

With a text, `--tag`, `--role` or `--mark`, `screenshot` saves only that element. cdb finds the element (as `find` does, or from the mark file for `--mark`), captures its window with the window's tree, finds the element again in that tree by the [mark rule](#numbered-screenshots) (same role, name, test tag and place), and crops the picture to the element's visible part: the part its scroll panes show, times the scale, rounded outwards and clipped to the image.

```
$ cdb screenshot --tag card -o card.png
/Users/me/card.png
```

`--json` adds the element and its window to the screenshot fields; `width` and `height` are the crop's, in pixels:

```json
{"path":"/Users/me/card.png","width":80,"height":80,"scale":2,"method":"skiko_snapshot","window":0,"element":{"role":"unknown","states":["enabled","showing"],"bounds":{"x":620,"y":233,"width":40,"height":40},"testTag":"card","windowIndex":0,"children":[]}}
```

| Case | Message | Exit |
| --- | --- | --- |
| Several elements match | the list `tap` prints: `10 elements match in Demo (pid 4812); use --index to pick one:` and one line per match | 1 |
| No element matches | `No element "Crad" in Demo (pid 4812). Closest: "Card"` | 1 |
| The element moved or changed between finding it and the capture | `The element unknown moved or changed between finding it and taking the picture. Run the command again.` | 1 |
| The element is showing but none of it is visible | `label "Row 30" is not visible in window 0 "cdb sample" (scrolled out of view or covered by its container's edge).` | 1 |
| A number that moved, or from another window than `-w` | as for [`--mark`](#numbered-screenshots) on any command | 1, 2 |
| With `--marks` | `A screenshot of one element takes no --marks; --marks numbers the elements of a whole window.` | 2 |
| With `--compare` | `A screenshot of one element takes no --compare; compare a whole window instead.` | 2 |
| An agent too old to send a window's tree | `The agent in Demo (pid 4812) is older and doesn't support a screenshot of one element; relaunch it with cdb launch` | 3 |

An element of an open popup or in-window dialog is cropped from the window's picture, which holds the popup, so the crop shows the element. A popup of an app started with `compose.layers.type=WINDOW` is a window of its own: name it with `-w <index>` ([Layers](../concepts.md#layers)).

### Every window: `--all-windows`

`--all-windows` saves one PNG per showing window of the app. The files are named from `-o` with the window's index before the extension: `-o shots/app.png` writes `shots/app-0.png`, `shots/app-1.png`, …; a name with no extension gets `.png`. The windows are not stitched into one picture: their places on the screen and their order are not known well enough.

```
$ cdb screenshot --all-windows -o shots/app.png
/Users/me/shots/app-0.png
/Users/me/shots/app-1.png
```

```json
{"windows":[{"window":0,"title":"cdb sample","path":"/Users/me/shots/app-0.png","width":1800,"height":800,"scale":2,"method":"skiko_snapshot"},{"window":1,"title":"Dialog","path":"/Users/me/shots/app-1.png","width":600,"height":400,"scale":2,"method":"skiko_snapshot"}]}
```

A minimised window is skipped, and so is a window that closes before its picture is taken, each with a note on stderr: `Skipped window 1 "Dialog": it is minimised.` or `Skipped window 1 "Dialog": it closed before its picture was taken.` When no window could be captured: `No window of Demo (pid 4812) could be captured.`, exit 1. Any other failure stops at that window, without asking for the rest. If a later file cannot be written, the error names the files already written on its last line: `Already written: /Users/me/shots/app-0.png.`

| With | Message | Exit |
| --- | --- | --- |
| `-w` | `--all-windows captures every window, so it takes no -w.` | 2 |
| An element (text, `--tag`, `--role`, `--mark`) | `--all-windows captures whole windows, so it takes no element to capture.` | 2 |
| `--marks` | `--all-windows takes no --marks; number one window at a time.` | 2 |
| `--compare` | `--all-windows takes no --compare; compare one window at a time.` | 2 |

### How it captures

The agent tries these in order and uses the first that gives a non-blank image:

| `method` | How | Needs |
| --- | --- | --- |
| `skiko_snapshot` | Renders the window's Compose surface inside the app | Nothing |
| `paint` | Paints the window into an image | Nothing; blank for Compose content, so useful only for plain Swing windows |
| `screen_capture` | Captures the screen where the window is | macOS Screen Recording permission, and a visible, uncovered window. The only method for a plain AWT window, such as a `java.awt.Dialog`, whose components draw only on screen |

When the screen capture is used, cdb warns on stderr: `Warning: the window could not draw itself to an image, so this is a capture of the screen. It shows whatever covers the window, and on macOS needs Screen Recording permission.`

Popups (menus, tooltips) and in-window dialogs are drawn on the window's surface, so `skiko_snapshot` holds them: an open menu is in the picture. Two cases differ:

- An app started with `compose.layers.type=WINDOW` shows each popup in a window of its own. The owner's picture does not hold it; capture it with `screenshot -w <index>` (its index from `cdb windows`).
- A window with two Compose panels: only the first panel's surface is captured.

### Numbered screenshots

`--marks` draws a numbered, coloured box around each element worth acting on in the window, saves that picture, prints the list that maps each number to its element, and remembers the numbers for the app. Then `--mark <n>` on any input command acts on that element: `cdb tap --mark 12`.

```
$ cdb screenshot --marks -o shot.png
/Users/me/shot.png
 1  push button "Increment" [tag=increment] 0,6 112x36 enabled showing
 2  label "Count: 0" 0,48 57x17 enabled showing
 3  text "Search" 0,65 280x56 enabled showing
 4  push button "Settings" 12,133 24x24 enabled showing
 5  unknown [tag=logo] 0,169 24x24 enabled showing
 6  password text "Password" value="***" 0,233 280x56 enabled showing
 …
44  check box "Remember me" value="0" [tag=remember] 500,220 120x24 enabled showing
45  push button "Locked" 500,250 89x36 showing
46  label "Picked" [tag=picked] 500,292 45x17 enabled selected showing
47  push button "Copy link" 500,315 106x36 enabled showing

$ cdb tap --mark 1
Tapped push button "Increment" at 56,24

$ cdb type hello --into-mark 3
Typed 5 characters into text "Search"
```

Each line is the number, right-aligned, two spaces, then the element as `dump` prints it. The picture is the screenshot with a box along each element's visible part, in one of eight dark colours by number, and the number on a filled label near the box's top-left corner.

`--json` adds the window and the list, each mark with the fields `find --json` writes plus `number`:

```json
{"path":"/Users/me/shot.png","width":1800,"height":800,"scale":2,"method":"skiko_snapshot","window":0,"marks":[{"number":1,"role":"push button","name":"Increment","states":["enabled","showing"],"bounds":{"x":0,"y":6,"width":112,"height":36},"testTag":"increment","windowIndex":0,"children":[]},…]}
```

Which elements get a number: those that are showing, inside the window and their scroll panes (rows scrolled out of a list get none), at least 4 logical pixels wide and high, and that have a name or a test tag or an actionable role (`push button`, `check box`, `text`, `slider`, `menu item`, `scroll pane` and the like). A wrapper with the same bounds as its numbered parent, and a button's own text, get no extra number. Numbers count from 1, topmost layer first, then in tree order, at most 150; past that a note says how many have none. So the items of an open menu or dialog are numbered first and never cut by the cap. Passwords show as `***`, as in `dump`.

When a popup or dialog is open ([Layers](../concepts.md#layers)):

- **Covered elements get no number.** An element whose visible part lies wholly inside a higher layer's area is left out, because a click there reaches the layer. A popup's area is the smallest box around the visible parts of its showing elements other than its root (the root spans the window): a row its list has scrolled out of view, and an element whose bounds could not be read, add nothing to it. An element whose centre lies inside a higher layer's area is left out too, because a tap on a number goes to the element's centre. An element only partly covered, with its centre outside the layer, keeps its number.
- **A dialog covers the whole window.** An in-window dialog is modal, so while one is open only its own elements are numbered.

The sample with its menu open (Compose 1.12.2, shortened):

```
$ cdb screenshot --marks -o shot.png
/Users/me/shot.png
 1  scroll pane [tag=actions-menu] [popup layer 1] 770,48 112x112 enabled showing
 2  label "Rename" [popup layer 1] 770,56 112x48 enabled showing
 3  label "Archive" [popup layer 1] 770,104 112x48 enabled showing
 4  push button "Increment" [tag=increment] 0,6 112x36 enabled showing
 …
51  push button "Actions" 770,6 92x36 enabled focused showing
```

`Not removed` (770,113 85x17) lies wholly under the menu and has no number. `Last action: none` (770,48 114x17) and `Remove item` (770,65 130x48) are wider than the menu (770,48 112x112), but their centres lie on it, so they have none either. With the dialog open:

```
1  label "Remove the item?" [dialog layer 1] 314,133 137x24 enabled showing
2  text "Reason" [dialog layer 1] 314,153 272x56 enabled showing
3  push button "Keep" [dialog layer 1] 430,245 71x36 enabled showing
4  push button "Remove" [dialog layer 1] 509,245 94x36 enabled showing
```

A menu animates as it opens; run `cdb wait --idle` before a numbered screenshot so the numbers match where the items come to rest.

Notes go to stderr: no element to number (exit 0, the picture has no boxes), the cap of 150, and a tree too large to read in time.

When the numbers cannot be saved, the picture is still written (exit 0) and cdb removes the earlier numbers of that app, so `--mark` refuses rather than act on a picture you no longer see: `Could not save the numbers of SampleAppKt (pid 19487) (<reason>), so --mark will not find them.` If even that removal fails, the note says so: `… or remove the earlier ones (<reason>), so --mark may still use the numbers of an earlier screenshot.`

**The validity rule.** A number is safe to use only while it names the same thing:

- A number belongs to the last numbered screenshot of that app: the last `cdb screenshot --marks` from any terminal (MCP sessions keep their own, see [MCP](../mcp.md#numbered-screenshots)). A new numbered screenshot replaces all numbers.
- It is accepted only while its element is still there: the same role, name, test tag and window, within one logical pixel of the same place. Otherwise the command is refused with exit 1, naming what is there now. It never acts on another element.
- It dies with the app process: a restarted app has no numbers until a new numbered screenshot.

The numbers are kept in `~/.cdb/marks/<pid>.json`, readable only by you.

Failures of `--mark` (on any input command):

| Case | Message | Exit |
| --- | --- | --- |
| No numbers for this app | `There are no numbered elements for SampleAppKt (pid 19487) yet. Take a numbered screenshot first: cdb screenshot --marks` | 2 |
| Number not in the set | `There is no element 999 in the last numbered screenshot of SampleAppKt (pid 19487); it has 1 to 47.` | 2 |
| Mark file unreadable | `Could not read the numbered elements of SampleAppKt (pid 19487) from <file>: <reason>. Take a new numbered screenshot.` | 2 |
| Element changed or moved | `Element 2 (label "Count: 0") is no longer where the numbered screenshot showed it in SampleAppKt (pid 19487): the screen changed. Now there: "Count: 1", "groupbox", "unknown". Take a new numbered screenshot: cdb screenshot --marks` | 1 |
| Nothing there now | the same, with `Nothing is there now.` | 1 |
| With another selector flag | `Give exactly one of a text, --tag, --at or --mark.` | 2 |
| With `-w` naming another window by index | `Element 2 (label "Count: 0") is in window 0 of the numbered screenshot, but -w names window 1. Leave out -w: the number already names its window.` | 2 |
| With `--index` | `--index picks one of several matches, and --mark already names one element; leave out --index.` | 2 |

"Now there" lists what is at the element's centre now, innermost first.

### Comparing with a baseline

`--compare <baseline>` takes the screenshot, writes it to `-o` as usual, and compares it pixel by pixel with a PNG saved earlier. It exits 1 when they differ, for CI.

- A pixel differs when its alpha, red, green or blue differs by more than `--threshold` (8 by default, of 255).
- They match when the share of differing pixels is at most `--tolerance` (`0%` by default: no pixel may differ).
- `--mask x,y,width,height` leaves out a rectangle in window coordinates; `--mask-tag <tag>` leaves out every element with that test tag in this screenshot's tree. Both repeat. A tag that matches nothing is exit 2.
- Images of different pixel sizes are not compared (exit 1): a baseline belongs to one window size and one display scale.
- When they differ, cdb writes a difference image (`<output name>-diff.png` by default, or `--diff`): unchanged pixels faded towards white, differing pixels red, masked pixels grey. When they match, cdb removes a difference image an earlier run left at that path, so the file never outlives the difference it shows.

```bash
cdb screenshot -o baseline.png                  # once, on a known-good build
cdb screenshot --compare baseline.png           # in CI
```

```
$ cdb screenshot -o baseline.png
/Users/me/baseline.png

$ cdb screenshot --compare baseline.png
/Users/me/cdb-screenshot.png matches /Users/me/baseline.png: 0 of 1440000 pixels differ.

$ cdb tap Increment
Tapped push button "Increment" at 56,24

$ cdb wait --idle
Idle after 0.3s

$ cdb screenshot --compare baseline.png
/Users/me/cdb-screenshot.png differs from /Users/me/baseline.png: 167 of 1440000 pixels differ (0.012%), more than the tolerance of 0%. Difference: /Users/me/cdb-screenshot-diff.png

$ cdb screenshot --compare baseline.png --mask 0,46,61,21
/Users/me/cdb-screenshot.png matches /Users/me/baseline.png: 0 of 1434876 pixels differ.
```

A match prints on stdout; a difference prints on stderr and exits 1. The counts are of compared pixels, so masked pixels are left out of both numbers.

`--json` (on stdout, also when they differ) adds a `compare` object. For the difference above:

```json
{"path":"/Users/me/cdb-screenshot.png","width":1800,"height":800,"scale":2,"method":"skiko_snapshot","compare":{"baseline":"/Users/me/baseline.png","matches":false,"baselineWidth":1800,"baselineHeight":800,"comparedPixels":1440000,"maskedPixels":0,"differentPixels":167,"differentRatio":1.1597222222222223E-4,"threshold":8,"tolerance":0,"diffPath":"/Users/me/cdb-screenshot-diff.png"}}
```

`tolerance` and `differentRatio` are fractions (`0.005` for `0.5%`). On a size mismatch the pixel counts and `differentRatio` are null; `diffPath` is null when no difference image was written.

A tap leaves the pointer over what it tapped, and a pressed button animates for a moment, so in a script take both pictures after `cdb wait --idle`. A focused text field may show a blinking caret in a real window: mask it.

Failures of `--compare`:

| Case | Message | Exit |
| --- | --- | --- |
| They differ | the line above | 1 |
| Different sizes | `<shot> is 1800x800 pixels and <baseline> is 900x400, so they cannot be compared. This screenshot is at scale 2: take the baseline with the same window size on a display of the same scale.` | 1 |
| No baseline file | `The baseline nothere.png does not exist. Save one first with cdb screenshot -o nothere.png.` | 2 |
| Not a PNG | `Could not read the baseline bad.png as a PNG image: the file is not an image.` | 2 |
| `-o` (or the default `cdb-screenshot.png`) is the baseline | `The screenshot would be written over the baseline cdb-screenshot.png, so it would always match. Write it to another file with -o, such as -o current.png.` | 2 |
| `--diff` (or the default `<output name>-diff.png`) is the baseline | `The difference image would be written over the baseline shot-diff.png. Give another file with --diff, such as --diff diff.png.` | 2 |
| `--diff` is the same file as `-o` | `The difference image would be written over the screenshot shot.png, so the screenshot would be lost. Give another file with --diff or -o, such as --diff diff.png.` | 2 |
| A mask tag matches nothing | `No element in window 0 of SampleAppKt has the test tag "nothere", so it cannot be masked. Run cdb dump --compact to see the tags.` | 2 |
| They match, but the old difference image cannot be removed | `The screenshot matches, but the difference image of an earlier run at /Users/me/cdb-screenshot-diff.png could not be removed: <reason>` | 2 |
| A mask tag not in the part of the tree read in time | `No element with the test tag "clock" was found in window 0 of SampleAppKt, but the tree was too large or the app too busy to read it all in time, so it may be there. Try again, or mask its area with --mask x,y,width,height.` | 2 |
| Bad tolerance | `--tolerance needs a percentage from 0% to 100%, such as 0.5%, not "0.5".` | 2 |
| Bad mask | `--mask needs x,y,width,height in window coordinates, such as 10,20,200,30, not "10,20".` | 2 |
| A compare flag without `--compare` | `--tolerance needs --compare.` | 2 |
| With `--marks` | `--marks draws boxes on the screenshot, so it cannot be compared with a baseline. Leave out one of them.` | 2 |

### Failures

| Case | Message | Exit |
| --- | --- | --- |
| Output is a folder | `<path> is a folder. Give a file path with -o, for example -o shot.png.` | 2 |
| Folder does not exist | `The folder <folder> does not exist. Create it, or pick another path with -o.` | 2 |
| Write failed | `Could not write the screenshot to <path>: <reason>` | 2 |
| Every method came back blank | `The cdb agent in <app> failed: screenshot blank; on macOS grant Screen Recording to the app's process` | 4 |
| A plain AWT window (no Swing or Compose content) that the screen capture cannot see | `<app> rejected the request: The window is a plain AWT window, which cannot draw itself into an image, and capturing the screen where it sits came back blank. …` | 2 |

**Exit codes:** 0 saved, or saved and matched; 1 window not found or app busy, or the comparison differs or the sizes do not match; 2 bad usage, a plain AWT window that cannot be captured, a write failure, a bad compare flag, a missing or unreadable baseline, a mask tag that matches nothing, or no font to draw numbers; 3 no app, or the agent is too old for `--marks`, `--mask-tag` or a screenshot of one element; 4 agent error.

---

## `cdb record`

Record a window as an animated GIF, or as PNG frames, until the timeout or Ctrl-C.

```
cdb record (-o <file.gif> | --frames <folder>) [-w <window>] [-a <app>] [--fps <n>] [--timeout <duration>] [--json]
```

```bash
cdb record -o demo.gif --timeout 20s
cdb record --frames frames --fps 20 --timeout 5s
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-o`, `--output <file>` | The GIF to write; must end in `.gif`. An existing file is replaced when the recording ends | |
| `--frames <folder>` | Write each frame as `frame-00001.png` … into this folder, created if missing; it must be empty | |
| `-w`, `--window <title or index>` | Window to record | the first showing window |
| `--fps <n>` | Frames a second to try for, 1 to 30 | `10` |
| `--timeout <duration>` | Stop after this long, at most `10m` | `30s` |

Give exactly one of `-o` and `--frames`.

### How it records

- cdb asks the app for a screenshot every `1000 / fps` ms, one at a time, counted from the start of the previous request. A slow app or a large window lowers the frame rate instead of piling up requests. Each request is one short step on the app's UI thread, as every screenshot is.
- A frame identical to the one before is not kept; the one before is shown longer.
- **GIF:** frames are scaled to the window's logical size (a 900x400 window on a Retina display gives a 900x400 GIF) and written one at a time. Each frame lasts until the next kept one, at least 20 ms. The GIF loops forever. If the window is resized, frames are cropped or padded to the first frame's size. The file is written next to its target and moved into place when the recording ends.
- **Frames:** each kept frame's PNG is written as the app sent it, at full resolution, numbered from 1.
- Memory holds at most the frame being written and the one before, however long the recording.
- When the window cannot draw itself and frames come from a capture of the screen, cdb warns once on stderr, as `screenshot` does.
- A screenshot that fails during the recording (the app busy, or a capture error) is skipped: the frame before it is shown longer and the recording goes on. The summary on stderr says how many failed and why the first one did; `failedFrames` in `--json` counts them.
- It stops at the timeout, on Ctrl-C or SIGTERM (the file is finished first, waiting at most 5 s; a GIF not finished by then is dropped, with no temporary file left behind), when the window closes, or when the app stops answering. The last two keep what was recorded and say so on stderr.

When stderr is a terminal, cdb says what it records: `Recording the first showing window of SampleAppKt at 10 frames a second for 30s. Press Ctrl-C to stop.`

### Output

The file's path and what was recorded:

```
$ cdb record -o demo.gif --timeout 3s
/Users/me/demo.gif: 9 frames over 3s (3 a second).
```

The rate counts kept frames, so a window that did not change records few. `--json`:

```json
{"path":"/Users/me/demo.gif","format":"gif","frames":9,"durationMs":3004,"width":900,"height":400,"scale":2,"stoppedBy":"timeout","failedFrames":0}
```

`format` is `gif` or `frames`; `width` and `height` are the written frames' size; `stoppedBy` is `timeout`, `signal`, `windowGone` or `appGone`; `failedFrames` counts the screenshots that failed during the recording (see below). With `--frames`, the path is the folder's:

```
$ cdb record --frames frames --timeout 1s
/Users/me/frames: 1 frame over 1s (1 a second).
```

### Recording a script

`record` does not run a command; record in the background and stop it when the script is done, as `adb shell screenrecord` is used:

```bash
cdb record -o run.gif --timeout 2m & recorder=$!
cdb tap "Save" && cdb wait "Saved"
kill -INT $recorder; wait $recorder
```

Stopped this way, the file is complete and the exit status is the shell's usual 130 (143 for SIGTERM), with the summary already printed.

For a video, record frames and hand them to a video tool. cdb does not run one itself:

```bash
cdb record --frames frames --timeout 10s
ffmpeg -framerate 10 -i frames/frame-%05d.png -pix_fmt yuv420p demo.mp4
```

Identical frames are merged, so `-framerate` gives the pace only roughly when the window was still for a while.

### Failures

| Case | Message | Exit |
| --- | --- | --- |
| Both or neither of `-o` and `--frames` | `Give exactly one of -o and --frames.` | 2 |
| `-o` not a GIF | `cdb record writes GIF files, so -o needs a name ending in .gif, such as demo.gif. For other formats, record PNG frames with --frames.` | 2 |
| `-o` is a folder | `/Users/me/out.gif is a folder. Give a GIF file with -o, for example -o demo.gif.` | 2 |
| `--frames` is a file | `notes.txt is a file, not a folder. Give a new or empty folder with --frames.` | 2 |
| `--frames` cannot be read | `Could not read the folder frames: AccessDeniedException. Give a folder cdb can read with --frames.` | 2 |
| Frames folder not empty | `The folder frames is not empty. Give a new or empty folder, so the frames of two recordings do not mix.` | 2 |
| `--fps` out of range | `--fps needs a frame rate from 1 to 30, not 31.` | 2 |
| `--timeout` out of range | `--timeout needs a duration above 0 and at most 10m.` | 2 |
| Window closed while recording | `Window "Main" of SampleAppKt closed after 4.2s; the recording stops there.` (stderr, the file is kept) | 0 |
| App stopped answering | `SampleAppKt (pid 19487) stopped answering after 4.2s; the recording stops there.` (stderr, the file is kept) | 0 |
| Some screenshots failed | `3 screenshots failed during the recording; the frame before each one is shown longer. First failure: <message>` (stderr, the file is kept) | 0 |
| Every screenshot after the first failed | `Every screenshot after the first failed (29 screenshots), so /Users/me/demo.gif holds only the first frame. First failure: <message>` (stderr, the file is kept) | 1 |

**Exit codes:** 0 saved (also when the window closed or the app stopped answering after the first frame, or when some screenshots failed); 1 the window was not found at the start, or every screenshot after the first failed; 2 bad usage or the file could not be written; 3 no app, or not reachable at the start; 4 agent error. `stoppedBy` in `--json` tells a timeout from a closed window or a stopped app. When every screenshot after the first failed, the exit is 1 whatever `stoppedBy` says, also `windowGone` or `appGone`: an app that hangs and then quits ends with exit 1. The summary, or the `--json` with `failedFrames`, is still printed on stdout before that exit.

Next: [Input](input.md)
