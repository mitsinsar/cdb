[Docs](../README.md) › [Commands](README.md) › Reading the screen

# Reading the screen

See what is in the app's windows: the whole tree, the elements that match a selector, or a picture.

- [`cdb dump`](#cdb-dump): print the UI tree
- [`cdb find`](#cdb-find): list the elements that match a selector
- [`cdb screenshot`](#cdb-screenshot): save a window as a PNG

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

`--json` prints the agent's tree result: `windows` (each with its title, index and root node), `hasTestTags` and `isComplete`. Each node has `role`, `name`, `description`, `states`, `value`, `bounds` (`x`, `y`, `width`, `height`), `testTag`, `windowIndex` and `children`; empty fields are left out.

### Notes on stderr

- No window showing (for example, right after start-up): nothing on stdout, a note on stderr, exit 0.
- A filter that matches nothing: `No element contains "<text>" in its name, test tag or value.`, exit 0.
- A tree too large or an app too busy to read it all in time: the dump is printed, marked partial, with exit 0: `Warning: the tree was too large or the app too busy to read it all in time, so this dump is partial. Select one window with -w, or retry.`

**Exit codes:** 0 printed (even an empty or partial tree); 1 the window was not found or the app was too busy; 2 bad usage; 3 no app; 4 agent error.

---

## `cdb find`

List the elements that match a text, a test tag or a role.

```
cdb find [<text>] [--contains | --regex] [--tag <tag>] [--role <role>] [--index <n>] [--value] [-w <window>] [-a <app>] [--json]
```

```bash
cdb find --role "check box"
cdb find "Volume" --value
cdb find "Item" --contains --role text
cdb find --json --tag increment
```

| Flag | Meaning |
| --- | --- |
| `<text>` | Text of the elements to find: an exact match on their name, unless `--contains` is given |
| `--contains` | Match the text anywhere in the element's name |
| `--regex` | Read the text as a regular expression that may match anywhere in the name |
| `--tag <tag>` | Test tag of the elements to find |
| `--role <role>` | Role as `dump` prints it, for example `"push button"`. With a text or tag it narrows that match |
| `--index <n>` | Print only this match, counting from 0 |
| `--value` | Print only each match's value, one per line, empty when it has none. Not with `--json` |
| `-w`, `--window` | Window to search. All windows by default |

`find` returns every match in tree order, across the selected windows, and never complains that several match.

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

No match exits 1 with the closest matches on stderr, as `grep` does: `No element "Volme" in MyApp (pid 4812). Closest: "Volume"`.

**Exit codes:** 0 at least one match; 1 no match; 2 bad usage (including `--index` out of range); 3 no app; 4 agent error.

---

## `cdb screenshot`

Save a screenshot of the app's window as a PNG.

```
cdb screenshot [-o <file>] [-w <window>] [-a <app>] [--json]
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-o`, `--output <path>` | File to write the PNG to. An existing file is overwritten | `cdb-screenshot.png` |
| `-w`, `--window <title or index>` | Window to capture | the first showing window |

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

### How it captures

The agent tries these in order and uses the first that gives a non-blank image:

| `method` | How | Needs |
| --- | --- | --- |
| `skiko_snapshot` | Renders the window's Compose layer inside the app | Nothing |
| `paint` | Paints the window into an image | Nothing; blank for Compose content, so useful only for plain Swing windows |
| `screen_capture` | Captures the screen where the window is | macOS Screen Recording permission, and a visible, uncovered window |

When the screen capture is used, cdb warns on stderr: `Warning: the window could not draw itself to an image, so this is a capture of the screen. It shows whatever covers the window, and on macOS needs Screen Recording permission.`

Only the first Compose layer of a window is captured. A popup drawn in its own layer is missing from the image.

### Failures

| Case | Message | Exit |
| --- | --- | --- |
| Output is a folder | `<path> is a folder. Give a file path with -o, for example -o shot.png.` | 2 |
| Folder does not exist | `The folder <folder> does not exist. Create it, or pick another path with -o.` | 2 |
| Write failed | `Could not write the screenshot to <path>: <reason>` | 2 |
| Every method came back blank | `The cdb agent in <app> failed: screenshot blank; on macOS grant Screen Recording to the app's process` | 4 |

**Exit codes:** 0 saved; 1 window not found or app busy; 2 bad usage or write failure; 3 no app; 4 agent error.

Next: [Input](input.md)
