[Docs](../README.md) › [Commands](README.md) › Logs

# Logs

## `cdb logcat`

Print the app's output, logging records and uncaught exceptions.

```
cdb logcat [-a <app>] [--level <level>] [--grep <text> [--regex]] [--uncaught] [--tail <n>] [--follow [--timeout <duration>]] [--expect | --expect-none] [--json]
```

```bash
cdb logcat
cdb logcat --tail 20
cdb logcat -a MyApp --level warn --follow
cdb logcat --uncaught
cdb logcat --grep "cache miss"
cdb logcat --grep "^ERROR .*timeout" --regex
cdb logcat --follow --tail 0 --timeout 30s
cdb logcat --uncaught --expect-none
cdb logcat --grep Saved --follow --tail 0 --timeout 5s --expect
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-a <app>` | App by name or pid; a launch id also matches a launch record | the only running app |
| `--level <level>` | Lowest level shown: `trace`, `debug`, `info`, `warn` or `error` | `trace` (everything) |
| `--grep <text>` | Only lines containing this text (case-sensitive) | all lines |
| `--regex` | Read `--grep` as a regular expression that may match anywhere in a line | |
| `--uncaught` | Only uncaught exceptions | |
| `--tail <n>` | Start with only the last `n` matching lines. `0` with `--follow` shows only new ones | all kept lines |
| `--follow` | Keep printing new lines until interrupted, until the timeout, or until the app exits | |
| `--timeout <duration>` | Stop following after this long. Needs `--follow` | until interrupted |
| `--expect` | Exit 1 unless a line passes the filters. With `--follow`, stop at the first line that does | |
| `--expect-none` | Exit 1 when a line passes the filters. With `--follow`, stop at the first line that does | |
| `--json` | One JSON object per line | |

Without `--follow`, `logcat` prints what is kept and exits.

### Where the lines come from

| The app | Read from | What you get |
| --- | --- | --- |
| Started with `cdb launch` | Its launch log, `~/.cdb/logs/<launch id>.log` (or `--log`) | Everything it printed, from the first byte, including start-up and the JVM's own crash output. Survives the process |
| Started any other way (attached, Gradle plugin, `-javaagent`) | The agent in the app | Standard output, standard error, `java.util.logging` records and uncaught exceptions, from the first `logcat` on |
| Started with `cdb launch --attach` and no `--log` | The agent, while it runs | Its output went to its terminal, so there is no launch log |

**After a launched app has died**, `logcat` still shows its last launch, with a note on stderr. This is how you read a crash after the fact:

```
$ cdb logcat
SampleAppKt is not running. Showing the log of its last launch (9a23e734-2065-46ac-b3d9-7c24bf1cd65e): /Users/me/.cdb/logs/9a23e734-2065-46ac-b3d9-7c24bf1cd65e.log
I cdb-sample: ready
```

**Reading from the agent**, the agent records nothing until the first `logcat`, and says so:

```
Recording SampleAppKt's output from now on: the agent keeps nothing from before the first logcat. Apps started with cdb launch keep everything in their launch log.
```

The agent keeps the last 2,000 lines (at most 1 MiB), and stops recording five minutes after the last `logcat`, removing everything it installed. If lines were dropped between two reads, `logcat` says how many on stderr. The host's own output is never changed: the agent copies it after it has been written.

An app that sets its own `java.util.logging` manager with `-Djava.util.logging.manager=…` keeps it. An app that sets that property from its code only after the first `logcat` ends up with the JDK's default `LogManager`, because the first `logcat` already created the manager; set the property on the command line instead.

Logging libraries such as Logback, Log4j and SLF4J are not hooked. Their console output is captured as standard output or error, and its level is read from the text (below). What they write only to a file is not seen.

### Levels

Every line gets one level:

| Line | Level |
| --- | --- |
| A `java.util.logging` record | From the record: `SEVERE` error, `WARNING` warn, `INFO` info, `CONFIG` and `FINE` debug, `FINER` and `FINEST` trace |
| An uncaught exception, or a line starting with `Exception in thread "` | error, marked uncaught |
| A stack-trace line (`at …`, `Caused by: …`, `Suppressed: …`, `... n more`) | The level of the line it continues |
| A line with an upper-case level word in its first 120 characters: `TRACE` `FINEST` `FINER`, `DEBUG` `FINE` `CONFIG`, `INFO`, `WARN` `WARNING`, `ERROR` `SEVERE` `FATAL` | That level. This reads the default patterns of Logback, Log4j 2 and slf4j-simple |
| Any other standard output line | info |
| Any other standard error line | warn |
| Any other launch-log line (both streams are merged there) | info |

A stack-trace line is shown when the line it continues is shown, so a matching exception keeps its whole trace.

### Output

Text, one line per entry, stack traces below it as the JVM printed them:

```
$ cdb logcat --tail 4
15:12:06.706 I cdb-sample: tick 51
15:12:06.911 I cdb-sample: tick 52
15:12:07.112 I cdb-sample: tick 53
15:12:07.317 I cdb-sample: tick 54

$ cdb logcat --level warn --tail 2
15:12:06.499 W cdb.sample: cdb-sample: warning 50
15:12:07.523 W cdb.sample: cdb-sample: warning 55
```

- `<local time> <level letter> <message>`, with letters `T D I W E` (and `?` for a level a newer agent sends that this cdb does not know).
- `java.util.logging` lines put the logger name before the message (`cdb.sample:` above).
- Launch-log lines have no time: `I cdb-sample: ready`.

`--json` prints one object per line. It is a contract: fields are added, never renamed.

```json
{"seq":16,"time":"2026-12-01T12:12:08.547227Z","level":"warn","source":"jul","thread":"cdb-sample-chatter","logger":"cdb.sample","message":"cdb-sample: warning 60","stackTrace":null,"uncaught":false}
{"seq":1,"time":null,"level":"info","source":"log","thread":null,"logger":null,"message":"cdb-sample: ready","stackTrace":null,"uncaught":false}
```

| Field | Meaning |
| --- | --- |
| `seq` | Sequence number: per capture for the agent, the line number for a launch log |
| `time`, `thread` | `null` for launch-log lines |
| `level` | Always set: `trace`, `debug`, `info`, `warn`, `error` |
| `source` | `stdout`, `stderr`, `jul`, `uncaught`, `log` (launch log) or `unknown` |
| `logger` | The `java.util.logging` logger, else `null` |
| `stackTrace` | For `jul` records with an exception, and for uncaught exceptions |
| `uncaught` | Whether the line is, or continues, an uncaught exception |

Notes such as "not running" or "lines were not kept" go to stderr in both modes.

### Following

`--follow` checks for new lines every 250 ms. It ends:

- at `--timeout`, with exit 0;
- on Ctrl-C;
- when the app exits, after printing what is left, with `SampleAppKt (pid 4812) exited.` on stderr and exit 0;
- with `--expect` or `--expect-none`, at the first matching line (see [Checking the log](#checking-the-log)).

### Checking the log

`--expect` and `--expect-none` turn `logcat` into a check, for scripts and CI. The filters are `--level`, `--grep` (with `--regex`) and `--uncaught`; every other flag works with them as usual, and the lines are printed as without them.

| Flag | Without `--follow` | With `--follow` |
| --- | --- | --- |
| `--expect` | Exit 1 when no printed line passes the filters (after `--tail`) | Stops after printing the first matching line, exit 0; exit 1 at the timeout, or when the app exits first |
| `--expect-none` | Exit 1 when a line passes the filters (all are printed first) | Stops after printing the first matching line, with the stack-trace lines read with it, exit 1; exit 0 at the timeout, or when the app exits |

When the first lines already decide it (with `--tail`, or a log that already has a match), `logcat` does not start following. The message goes to stderr after the lines, also with `--json`. It names the filters as they were given, or `anything` with no filter:

| Case | Message | Exit |
| --- | --- | --- |
| `--expect`, nothing matched | `No line of the log of Demo (pid 4812) matches --grep "Saved".` | 1 |
| `--expect --follow`, timed out | `No line of the log of Demo (pid 4812) matched --grep "Saved" within 5s.` | 1 |
| `--expect --follow`, the app exited | `Demo (pid 4812) exited before a line matching --grep "Saved" was logged.` | 1 |
| `--expect-none`, lines matched | `2 lines of the log of Demo (pid 4812) match --uncaught.` (or `1 line … matches`) | 1 |
| `--expect-none --follow`, a line matched | `A line of the log of Demo (pid 4812) matches --uncaught.` | 1 |
| Both flags | `--expect and --expect-none ask opposite things; pass one.` | 2 |

The line count of `--expect-none` counts every printed line, so one uncaught exception with one stack frame is 2 lines.

Two recipes:

```bash
cdb logcat --uncaught --expect-none                                # no crash so far
cdb logcat --grep Saved --follow --tail 0 --timeout 5s --expect    # wait for a new log line
```

In a [script](scripting.md), the first is a good last step before `quit`.

### Errors

| Case | Message | Exit |
| --- | --- | --- |
| `--regex` without `--grep` | `--regex reads the text of --grep as a pattern, so it needs --grep.` | 2 |
| `--timeout` without `--follow` | `--timeout limits --follow, so it needs --follow.` | 2 |
| Negative `--tail` | `--tail needs 0 or more lines, not -3.` | 2 |
| Pattern too expensive | `The pattern "<p>" is too expensive: matching the log with it took more than 10000000 character reads. Simplify it, or anchor it with ^ and $.` | 2 |
| Nothing matches | `No running app and no launch matches "Nope". Launched before: SampleAppKt (d38aa749-…).` | 3 |
| Launch log unreadable | `Could not read the launch log <file> of SampleAppKt: <reason>.` | 3 |

**Exit codes:** 0 printed, or following ended; 1 only with `--expect` or `--expect-none`, when the check fails; 2 bad usage; 3 no app or launch matches, the agent cannot be reached or is too old, or the launch log cannot be read; 4 agent error. Without those two flags, `logcat` never exits 1: it checks nothing.

### Privacy

The agent records only what the app itself writes. cdb never logs what it types or pastes, so a password typed with `cdb type` appears in no log entry.

Next: [Scripting](scripting.md)
