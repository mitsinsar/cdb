[Docs](../README.md) › [Commands](README.md) › Waiting and checking

# Waiting and checking

Wait for the app to reach a state, or check that it is in one. Both exit 1 when the answer is no, so they work as steps in scripts and CI.

- [`cdb wait`](#cdb-wait): block until something is true, or time runs out
- [`cdb assert`](#cdb-assert): check once, now

Both take the shared selector from [Concepts: Selectors](../concepts.md#selectors), and the same checks:

| Check flag | Passes when |
| --- | --- |
| *(none)* | At least one element matches |
| `--gone` | No showing element matches. A row scrolled out of its list counts as gone |
| `--value <text>` | The element's value is exactly this text |
| `--value-contains <text>` | The element's value contains this text |
| `--value-regex <pattern>` | The pattern occurs anywhere in the element's value |
| `--enabled` / `--disabled` | The element is enabled / disabled |
| `--focused` | The element has keyboard focus |
| `--checked` / `--unchecked` | The element is checked / not checked. Covers Compose check boxes, switches, tri-state boxes and radio buttons. A tri-state box in its mixed state is not checked, so `--unchecked` passes on it |
| `--selected` | The element is selected |

Checks see only elements that are showing ([Concepts](../concepts.md#elements-and-the-tree)): scroll a row into view with `scroll --until` before checking it. Give at most one check. `--contains` and `--regex` apply to the selector, never to the value: the value has its own flags. A value or state check needs exactly one element, so with several matches give `--index`.

### A number in a check: `--mark`

Instead of a selector, both take `--mark <n>`: the element numbered `n` on the last [numbered screenshot](reading.md#numbered-screenshots). A number means "this role, name and test tag, in this window, at this place" in checks too, as on input commands:

```bash
cdb screenshot --marks -o shot.png
cdb assert --mark 1 --enabled
cdb wait --mark 4 --gone
```

- `assert --mark 1` passes only if that element is still where the picture showed it. If it moved or changed, the check fails (exit 1) with the "no longer where the numbered screenshot showed it" message, naming what is there now.
- `wait --mark 2` waits for the element to be there: the same role, name and tag at the same place. `wait --mark 2 --gone` passes when it is not, for example when its name changed. The give-up line names the element by its number: `Gave up after 1s waiting for element 2 (label "Count: 0") in Demo (pid 4812). Closest: "Count: 1", "groupbox", "unknown"`.
- `--changes --mark` cannot see a change of name or place, since that element no longer matches the number; it sees a change of value or states.
- A number from another window than `-w` names is refused with exit 2. `--mark` takes no text, `--tag` or `--index`.

---

## `cdb wait`

Wait until an element appears, disappears, changes or has a value or state, or until the app is idle.

```
cdb wait [selector | --mark <n>] [check | --changes | --idle] [--timeout <duration>] [--poll <duration>] [--quiet-for <duration>] [--quiet] [-w <window>]
```

```bash
cdb wait "Saved" --timeout 30s
cdb wait "Saving…" --gone
cdb wait "Save" --enabled
cdb wait "Count" --contains --changes
cdb wait --tag spinner --gone
cdb wait "^Saved" --regex --role label
cdb wait --idle
```

| Flag | Meaning | Default |
| --- | --- | --- |
| Selector | `<text>`, `--contains`, `--regex`, `--tag`, `--role`, `--index` | |
| `--mark <n>` | The numbered element, instead of a selector | |
| Checks | As in the table above | appears |
| `--changes` | Wait until the matched element's name, value or states change | |
| `--idle` | Wait until the app has nothing left to recompose or animate | |
| `--timeout <duration>` | Give up after this long | `10s` |
| `--poll <duration>` | Shortest time between checks | `100ms` |
| `--quiet-for <duration>` | How long the app must stay quiet to count as idle | `300ms` |
| `--quiet` | Show no progress line, even in a terminal | |
| `-w`, `--window` | Window to watch | all windows |

### The conditions

- **Appears** (the default): at least one element matches.
- **`--gone`:** no element matches. Passes at once if none ever matched. Takes no `--index`.
- **`--changes`:** cdb takes a snapshot of the element when the wait starts, and passes when its name, value or states differ. Position is not compared. Nothing matching at the start exits 1 at once.
- **A value or state check:** the element exists and the check holds.
- **`--idle`:** every running Compose recomposer has no pending work, and nothing has recomposed for `--quiet-for`. An endless animation never goes idle; the timeout says what kept it busy. `--idle` keeps waiting until a Compose window appears.

When the `-w` window does not exist yet, the wait keeps waiting, for example for a dialog that has not opened. With `--gone`, a missing window counts as gone.

### How it waits

The whole wait runs in the agent, as one request: the CLI sends the condition and the timeout once, and the agent answers when the condition holds or time runs out. Between checks the agent skips reading the tree when nothing has recomposed, and it keeps the app's UI thread busy at most about a fifth of the time, whatever `--poll` asks. A tree that could only be read in part never makes it conclude that something is gone.

When stderr is a terminal, a progress line shows the wait (`waiting for "Saved"… 4s`), unless `--quiet`. If the app quits during the wait, cdb exits 3 at once.

### Output

```
$ cdb wait "Count: 2"
Found label "Count: 2" after 0.0s

$ cdb wait --idle
Idle after 0.3s
```

Other successes read `Gone after 0.4s` and `Changed <role> "<name>" after 3.0s`. `--json` is the agent's result plus `elapsedMs`:

```json
{"kind":"waited","outcome":{"kind":"found","node":{"role":"label","name":"Count: 2","states":["enabled","showing"],"bounds":{"x":0,"y":48,"width":57,"height":17},"windowIndex":0,"children":[]}},"elapsedMs":20}
```

The outcome `kind` is `found`, `gone`, `changed` or `idle`.

### When it gives up

```
$ cdb wait "Nope" --timeout 1s
Gave up after 1s waiting for "Nope" in SampleAppKt (pid 59267). Closest: "Locked", "Row 1", "Row 2"

$ cdb wait --gone "Hide me" --timeout 1s
Gave up after 1s waiting for "Hide me" to disappear from SampleAppKt (pid 59267).

$ cdb wait Search --changes --timeout 1s
Gave up after 1s waiting for "Search" to change in SampleAppKt (pid 59267).
```

An `--idle` timeout says what was still busy instead. An agent serves at most two waits at once; a third is turned away with a timeout that says so.

**Exit codes:** 0 the condition held; 1 timed out, nothing to watch for `--changes`, or several matches without `--index`; 2 bad usage (for example `--gone` with `--index`, or a `--poll` below 1 ms); 3 no app, the app went away, or the agent is too old; 4 agent error.

---

## `cdb assert`

Check that an element exists, is gone, or has a value or a state.

```
cdb assert [selector | --mark <n>] [check] [-w <window>]
```

```bash
cdb assert "Saved"
cdb assert "Locked" --disabled
cdb assert "Volume" --value 50
cdb assert --tag remember --checked
cdb assert "Spinner" --gone
```

Selector and checks as above. `assert` reads the tree once and answers.

- With no check, it passes when at least one element matches, and reports the one at `--index`, or the first.
- `--gone` fails when any element matches, and takes no `--index`. It never passes on a tree that could only be read in part.
- An element with no value fails `--value` and says it has none.
- An `--index` out of range counts as not found.

### Output

```
$ cdb assert "Locked" --disabled
Asserted push button "Locked" is disabled

$ cdb assert "Count: 2"
Asserted label "Count: 2" exists
```

`--json`:

```json
{"kind":"asserted","node":{"role":"push button","name":"Locked","states":["showing"],"bounds":{"x":500,"y":250,"width":89,"height":36},"windowIndex":0,"children":[]}}
```

### When the check fails

The message says what was expected and what was found:

```
$ cdb assert "Remember me" --checked
Expected check box "Remember me" in SampleAppKt (pid 59267) to be checked, but it is unchecked

$ cdb assert --tag remember --value 1
Expected check box "Remember me" in SampleAppKt (pid 59267) to have value "1", found "0"
```

No element at all fails like `tap`, with the closest matches.

**Exit codes:** 0 the check passed; 1 it failed, nothing matched, several matched, or the tree could not be read in time; 2 bad usage; 3 no app or agent too old; 4 agent error.

Next: [Logs](logs.md)
