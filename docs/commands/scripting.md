[Docs](../README.md) › [Commands](README.md) › Scripting

# Scripting

Run a flow of cdb commands as one thing with `cdb run`, or try commands against one app at a prompt with `cdb shell`. Both run each line exactly as the same `cdb` command would: same flags, same output, same exit codes. For tests written in Kotlin or Java, see the [client library](../client-library.md).

## The script format

A script is a plain text file with one cdb command per line. The extension `.cdb` is a good habit; any name works.

```
# Sign in and check the greeting
launch --jar build/libs/demo.jar --name Demo
wait "Sign in"
type "ada@example.com" --into Email
type 'pa$$word' --into Password
tap "Sign in"
wait "Welcome, Ada" --timeout 15s
screenshot -o build/shots/welcome.png
logcat --uncaught --expect-none
quit
```

- One step per line. Blank lines and lines whose first word starts with `#` are skipped. A `#` that starts a later word, outside quotes, ends the line: `tap Save  # the toolbar one`.
- Words are split as a shell splits them. Spaces and tabs separate words. `"…"` keeps spaces, and inside it `\"`, `\\` and `\$` are the only escapes. `'…'` keeps everything as written. Outside quotes, `\` makes the next character literal. `""` and `''` are empty words (`type "" --clear`). `${NAME}` is a [variable](#variables), replaced in plain words and inside `"…"`. Nothing else is special: a `$` not followed by `{` is an ordinary character (`pa$$word` stays as written), and there are no globs, `~`, pipes or redirection.
- **Quote text that holds spaces:** `tap "Sign in"`, not `tap Sign in`. Unquoted, `Sign` and `in` are two words, and the step fails as `cdb tap Sign in` would.
- A leading `cdb` is dropped, so `cdb tap Save` and `tap Save` are the same step.
- A step is any cdb command except `run`, `shell`, `mcp` and `inspect`. Root options work as on the command line: `-a Demo tap Save` and `tap Save -a Demo`.
- `launch --attach` cannot be a step: it hands the terminal to the app. Use `launch`, then `wait` for what the script needs.
- `kill --all` is refused under `run -a` and in the shell, because both pass `-a` to every step: `--all stops every app, so it cannot be combined with -a.` Kill the app by name there, or run `cdb kill --all` outside.
- The file is read as UTF-8. Relative paths in steps are read from the folder you started `cdb run` in, as in a shell script, not from the script's folder.

## Variables

A step can hold `${NAME}`, where `NAME` is letters, digits and `_`, not starting with a digit. `cdb run` replaces it with a value before anything runs:

```
launch --jar build/libs/demo.jar --name Demo
type ${EMAIL} --into Email
type "${PASSWORD}" --into Password
tap "Sign in"
wait "Welcome, ${USER_NAME}"
```

```bash
PASSWORD=… cdb run login.cdb --var EMAIL=ada@example.com --var USER_NAME=Ada --secret PASSWORD
```

- **Where it is replaced:** in plain words and inside `"…"`. Inside `'…'` it stays as written: `'${EMAIL}'` is the text `${EMAIL}`.
- **A literal `${`:** write `\${` outside quotes, `"\${"` inside double quotes, or `'${'`. A `$` not followed by `{` needs no escape.
- **Where the value comes from**, in this order:
  1. `--var NAME=VALUE` on the command line (repeatable; `--var NAME=` gives the empty string).
  2. `--secret NAME`: the environment variable `NAME`, marked secret.
  3. The environment variable `NAME`, as a plain value.
- **Secrets come only from the environment**, so they never show in cdb's own entry in the process list or in the shell history. A name given both as `--var` and `--secret` is refused, and so is a `--secret` given twice. A `--var` or `--secret` name that does not fit the name rule is refused, since no `${NAME}` could use it.
- **A secret passed to a program `launch` starts is that program's argument.** `launch -- java -Dpass=${PASSWORD} …` or `launch --env TOKEN=${TOKEN}` puts the value on the started process's command line or into its environment, where the system can show it; cdb does not hide it there.
- **Secrets are never printed.** A step's place line, the JSON report's `step` field and the stop line show a secret as `${NAME}`. Everything a step prints (its stdout and stderr, and the captured lines in the JSON report) has every occurrence of a secret's value replaced by `${NAME}`: the value as it is, as cdb quotes it for people (`\"` for `"`, `\\` for `\`), and as JSON escapes it. Where two secrets overlap, both names are shown. A step's output is held line by line until the line ends, so a value written in two pieces is still replaced and `logcat --follow` still streams. An empty secret is not replaced. A secret holding a tab, line break or other control character is refused before any step runs, since such a value could not be kept out of every line. A plain variable (from `--var` or the environment without `--secret`) shows its value.
- A value is put in as it is: its spaces, quotes and `${` are not split or replaced again. `tap ${BUTTON}` with `--var BUTTON="Sign in"` taps `Sign in`.
- **Every line is replaced when the file is read**, so the check before running sees the steps with their values, and a missing value fails before line 1 runs.

On Linux and macOS, environment variable names are case-sensitive; on Windows they are not.

`cdb shell` splits lines with the same rules (`\$` is an escape inside double quotes, and a broken `${` is refused) but replaces nothing: `${NAME}` reaches the command as written.

## `cdb run`

Run a file of cdb commands, one per line, and stop at the first that fails.

```
cdb run <file> [--var NAME=VALUE]... [--secret NAME]... [-a <app>] [--json]
```

```bash
cdb run login.cdb
cdb run login.cdb -a Demo
cdb run login.cdb --json > report.json
cdb run login.cdb --var EMAIL=ada@example.com --secret PASSWORD
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `<file>` | The script | |
| `-a <app>` | App for every step, by name or pid, as `cdb -a <app> <step>`. It need not be running when the run starts: the script may launch it. A step's own `-a` wins | each step picks the only running app |
| `--json` | Run every step with `--json` and print one report at the end | |
| `--var NAME=VALUE` | The value of `${NAME}` in the script. Repeatable, once per name | |
| `--secret NAME` | `${NAME}` takes the value of the environment variable `NAME`, and that value is never printed. Repeatable | |

### What happens, in order

1. The file is read, every line is split, and its variables are replaced.
2. Every step is checked without running anything: the command name, its flags, and their values. A typo on line 30 fails at once, naming the line, before line 1 runs.
3. The steps run in order, in cdb's own process. The first step that does not exit 0 stops the run.

The check in step 2 catches what the command line parser sees: an unknown command, an unknown flag, a value that does not convert (`--timeout abc`), a missing argument. A rule a command checks only when it runs, such as `tap` with no target ("Give exactly one of a text, --tag, --at or --mark."), shows up only when that step runs, with that step's exit code.

`run` never cleans up on its own. A failed run leaves its app running; add `cdb kill` after it (see [In CI](#in-ci)).

### Text output

Before each step, its place and the step go to stderr. The step's own output passes through unchanged. After the last step, a summary goes to stdout:

```
$ cdb run login.cdb
login.cdb:2  launch --jar build/libs/demo.jar --name Demo
Launched Demo (pid 4812). Log: /Users/ada/.cdb/logs/…
login.cdb:3  wait "Sign in"
Found push button "Sign in" after 0.3s
login.cdb:4  type (text hidden)
Typed 15 characters into text "Email"
…
Ran 9 steps from login.cdb in 6.4s.
```

The text of `type`, `paste` and `clipboard set` is never shown: their steps read `type (text hidden)`, here and in the JSON report.

A failing step's own message is on stderr; `run` adds one line after it and exits with that step's code:

```
login.cdb:7  wait "Welcome, Ada" --timeout 15s
Gave up after 15s waiting for "Welcome, Ada" in Demo (pid 4812). Closest: "Welcome"
Stopped at login.cdb:7, step 6 of 9: exit 1, the check failed: no match, several matches, or a timeout.
```

### JSON output

With `--json`, each step runs with `--json`. Its stdout is captured, its stderr is passed through and captured, and one report goes to stdout at the end, with no step lines on stderr:

```json
{"file":"login.cdb","stepCount":9,"exitCode":1,"durationMs":19340,"steps":[
 {"line":2,"step":"launch --jar build/libs/demo.jar --name Demo","exitCode":0,"durationMs":2104,"output":[{"name":"Demo","pid":4812,"launchId":"…","logFile":"…","agentVersion":"0.1.0-SNAPSHOT"}],"stderr":[]},
 …,
 {"line":4,"step":"type (text hidden)","exitCode":0,"durationMs":96,"output":[{…}],"stderr":[]},
 …,
 {"line":7,"step":"wait \"Welcome, Ada\" --timeout 15s","exitCode":1,"durationMs":15012,"output":[],"stderr":["Gave up after 15s waiting for \"Welcome, Ada\" in Demo (pid 4812). Closest: \"Welcome\""]}
]}
```

(Printed on one line; wrapped here, with the steps on lines 3, 5 and 6 left out as `…`.) The fields are a contract: added, never renamed.

| Field | Meaning |
| --- | --- |
| `file` | The file as given |
| `stepCount` | Steps in the file: lines that are not blank or comments |
| `exitCode` | `run`'s exit code |
| `durationMs` | From the first step's start to the last step's end |
| `steps` | The steps that ran, in order. Steps after a failure are not listed |
| `steps[].line` | Line number, from 1 |
| `steps[].step` | The step with its variables replaced, typed text hidden, and secrets shown as `${NAME}` |
| `steps[].exitCode`, `steps[].durationMs` | The step's own |
| `steps[].output` | Each line the step printed on stdout, parsed as JSON; a line that is not JSON is kept as a string. Most commands print one value; `logcat --json` prints one per log line |
| `steps[].stderr` | Each line the step wrote to stderr: warnings, notes, its error message |

A few warnings cdb writes straight to stderr (a port file it skipped, a launch record it could not write) are not in `steps[].stderr`; they still show on the real stderr. Inside a step, cdb acts as if stdout were a terminal and stderr were not, so a step's output is the same on a terminal and in CI: `clipboard get` always ends its line, `wait`, and an element command waiting for its target (`tap --wait`), show no progress line, and notes such as `quit`'s "Waiting for … to exit" are left out.

### Failures before any step runs

These print to stderr only, with nothing on stdout (also with `--json`), and exit 2:

| Case | Message |
| --- | --- |
| The file cannot be read | `Could not read the script login.cdb: no such file.` (or `permission denied`, `it is not UTF-8 text`) |
| An unclosed quote | `login.cdb:4: the quote opened at column 12 is never closed.` |
| A trailing backslash | `login.cdb:4: the line ends with a \ that escapes nothing. Write \\ for a backslash.` |
| A `${` that is never closed | `login.cdb:4:12: ${ is not closed; write \${ for a literal ${.` |
| A variable name that does not fit the rule | `login.cdb:4:12: ${1x} is not a variable name: use letters, digits and _ , not starting with a digit.` |
| A variable with no value | `login.cdb:4: ${EMAIL} has no value. Pass --var EMAIL=… or set the environment variable EMAIL.` |
| `--var` without `=` | `--var needs NAME=VALUE, not "EMAIL". Write --var EMAIL= for an empty value.` |
| The same `--var` or `--secret` twice | `--var EMAIL is given twice; give each name once.` (or `--secret PASSWORD …`) |
| A `--var` or `--secret` name that does not fit the rule | `--var "1x" is not a variable name: use letters, digits and _ , not starting with a digit.` |
| A `--secret` that is not set | `--secret PASSWORD needs the environment variable PASSWORD, which is not set.` |
| A `--secret` holding a tab, line break or other control character | `--secret PASSWORD holds a tab, line break or other control character, which cdb cannot keep out of everything it prints. Remove it from the environment variable PASSWORD.` |
| A name given as `--var` and `--secret` | `PASSWORD is given as both --var and --secret. A secret comes only from the environment, so it never shows in the process list or the shell history.` |
| No steps | `login.cdb has no steps: every line is blank or a comment.` |
| `run`, `shell`, `mcp` or `inspect` as a step | `login.cdb:4: shell cannot run as a step of a script.` |
| `launch --attach` as a step | `login.cdb:4: launch --attach hands the terminal to the app, so it cannot run as a step of a script. Use launch, then wait for what the script needs.` |
| A step's command, flag or value is wrong | `login.cdb:4: ` followed by cdb's own usage and error for that step, exactly as `cdb <step>` prints it, for example `Error: no such option --att. (Possible options: --at, --tag, -a, --app)` |

If checking a step itself breaks (a bug in cdb), the message is `login.cdb:4: cdb hit an internal error while checking this step:` with the stack trace, and the exit code is 4.

### Exit codes

| Code | When |
| --- | --- |
| 0 | Every step exited 0 |
| 1, 2, 3, 4 | The failing step's code: 1 a check or wait failed, 2 bad usage or the app rejected the request, 3 no app or not reachable, 4 an internal error in the agent or in cdb |
| 2 | The file cannot be read, a value is missing or refused, or a line fails the check before anything runs |

A step that waits until Ctrl-C (`logcat --follow` or `record` without `--timeout`) waits the same way inside a script. Ctrl-C ends the whole run.

### In CI

```bash
cdb run e2e/login.cdb --json > build/cdb-report.json
status=$?
cdb kill -a Demo --force || true
exit $status
```

`run` exits with the failing step's code, so the job fails on the right step, and the report names it. `kill` afterwards stops the app whether the run passed or failed. To start the app in the script, put `launch` on its first line; to start it yourself, pass `-a`.

## `cdb shell`

Type cdb commands at a prompt, run against one app.

```
cdb shell [-a <app>] [--json]
```

```bash
cdb shell
cdb shell -a Demo
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-a <app>` | App for every line, by name or pid, used as given. It need not be running yet: a `launch --name Demo` line can start it | the name of the only running app |
| `--json` | Run every line with `--json`. `help` and `history` stay text | |

**Choosing the app.** With `-a`, the shell uses it as given. If no app matches yet, it says so and starts anyway: `No app matches "Demo" yet; each line runs as cdb -a Demo <line>.` Without `-a`, exactly one app must be running, and the shell uses its name, so a `restart` (which changes the pid) keeps working. With none or several running, it prints the same message as any app command and exits 3 without a prompt.

```
$ cdb shell
cdb shell for Demo. Type help for commands, exit to leave.
cdb Demo> tap Increment
Tapped push button "Increment" at 56,24
cdb Demo> tap Incremnt
No element "Incremnt" in Demo (pid 4812). Closest: "Increment"
cdb Demo (exit 1)> history
  1  tap Increment
  2  tap Incremnt
cdb Demo> exit
```

The prompt goes to stderr, and only when stdin and stdout are a terminal, so piped input stays clean. After a line that exited non-zero, the prompt shows its code until the next line.

| Line | What happens |
| --- | --- |
| Empty, or a comment | Nothing |
| `exit`, or end of input (Ctrl-D) | The shell ends with exit 0. On a terminal, end of input first ends the prompt's line, so your own prompt starts on a line of its own |
| `help` | cdb's help, then the shell's own words |
| `help <command>` | The command's `--help` |
| `history` | Every line entered, numbered from 1, on stdout, with typed text hidden: `  3  type (text hidden)`. A line cdb could not read (a mistyped command or flag) shows as `unusable line (hidden)`, since which of its words are typed text cannot be told |
| `!<n>` | Runs history line `n` again, after printing it on stderr |
| `run …`, `shell …`, `mcp …`, `inspect …` | `shell cannot run inside the shell.` |
| A line with an unclosed quote | `The quote opened at column 12 is never closed.` |
| A line with a broken `${` | `Column 12: ${ is not closed; write \${ for a literal ${.` (or `Column 12: ${1x} is not a variable name: …`) |
| `!<n>` with no such line | `No line 9 in the history; it has 4.` |
| Anything else | Runs as `cdb -a <app> [--json] <line>`, with its output passed through |

Text with spaces is quoted as in a script: `type "Ada Lovelace" --into Name`. A failing or broken line never ends the shell: its message is printed, and the next prompt shows its exit code. A line with a wrong flag prints cdb's own usage error, as `cdb` would.

`launch --attach` works in the shell: the app shares the terminal until it exits, as after `cdb launch --attach`.

History is kept in memory only. Nothing is written to disk, and it ends with the shell. Every line entered is added, including a line the shell refused, such as `run …`; lines that did not split, and the shell's own words, are not.

**What is missing without a line-editing library:** arrow keys (they print `^[[A`), recalling a line except with `!<n>`, moving the cursor within a line, completion and reverse search. What the terminal itself gives still works: backspace, Ctrl-U to erase the line, Ctrl-W to erase a word. Ctrl-C ends the shell, as it ends any cdb command.

**Exit codes:** 0 when the shell ends by `exit` or end of input, whatever the lines did; 2 bad usage of `shell` itself; 3 no app could be chosen at the start.

## Not verified yet

- Variables and secrets are checked on macOS only. On Windows the JDK reads environment variable names without regard to case, which has not been tried.
- Ctrl-C inside `run` and the shell has not been tried by hand.
- Terminal behaviour (the prompt check, Ctrl-D as end of input, line editing) is checked on macOS only. On Windows, end of input is normally Ctrl-Z then Enter, which has not been tried.

Next: [Inspecting](inspecting.md)
