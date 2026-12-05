[cdb](../README.md) › Docs

# cdb documentation

cdb is an adb-like tool for Compose Desktop apps: inspect and drive a running app from the command line, a script, or an AI agent. Start with Getting started, then use the rest as a reference.

## Learn

| Page | What it covers |
| --- | --- |
| [Getting started](getting-started.md) | Build the CLI, load the agent into your app four ways, and run your first commands |
| [Concepts](concepts.md) | Agent, CLI and MCP; how apps are found; selectors, windows, output and exit codes |

## Reference

| Page | What it covers |
| --- | --- |
| [Command reference](commands/README.md) | Every command, grouped, with links |
| [Apps and lifecycle](commands/apps-and-lifecycle.md) | `devices`, `info`, `launch`, `attach`, `quit`, `kill`, `restart` |
| [Windows and environment](commands/windows-and-environment.md) | `windows`, `window`, and launching in another locale, time zone or scale |
| [Reading the screen](commands/reading.md) | `dump`, `find`, `screenshot`, `record` |
| [Input](commands/input.md) | `tap`, `double-tap`, `right-click`, `long-press`, `hover`, `scroll`, `drag`, `type`, `key`, `paste`, `clipboard` |
| [Waiting and checking](commands/checking.md) | `wait`, `assert` |
| [Logs](commands/logs.md) | `logcat`, and checking the log with `--expect` and `--expect-none` |
| [State and routes](commands/state-and-routes.md) | `state` and `open`: read the app's registered state, open its pages and deep links |
| [Scripting](commands/scripting.md) | `run` for a file of steps, `shell` for a prompt against one app |
| [Inspecting](commands/inspecting.md) | `inspect` for a live inspector in the browser, `accessibility` for missing labels |
| [App hooks](hooks.md) | Adding `cdb-hooks` to an app to expose state, routes and deep links |
| [Usage tips for AI agents](agents.md) | A block to paste into an agent's instructions, and what `cdb mcp` sends on its own |
| [Client library](client-library.md) | Driving an app from a Kotlin or Java test in another JVM |
| [MCP server](mcp.md) | Setting up `cdb mcp` for Claude Code and other clients, and every tool |
| [Gradle plugin](gradle-plugin.md) | Applying `com.mitsinsar.cdb`, the `cdb { }` block, and what it changes |

## Help

| Page | What it covers |
| --- | --- |
| [Troubleshooting](troubleshooting.md) | Common failures, their exact messages, and what to do |

## Inside cdb

| Page | What it covers |
| --- | --- |
| [Architecture](architecture.md) | Modules, the protocol, how the agent stays a safe guest |
| [Contributing](contributing.md) | Building, running the checks, invisible tests, commit format and coding rules |
| [Releasing](releasing.md) | The owner's release steps: accounts, keys, the dry run, the uploads, the GitHub release and the Homebrew tap |

## Quick answers

- **How do I get my app under cdb?** [Load the agent](getting-started.md#load-the-agent-into-your-app).
- **How do I pick an element?** [Selectors](concepts.md#selectors).
- **What do the exit codes mean?** [Exit codes](concepts.md#exit-codes).
- **Where are cdb's files?** [The cdb home](concepts.md#the-cdb-home).
- **How do I run a flow of steps?** [Write a script and `cdb run` it](commands/scripting.md).
- **How do I find what is at a point?** [`cdb find --at x,y`](commands/reading.md#what-is-at-a-point---at).
- **How do I pass a password to a script?** [`cdb run --secret`](commands/scripting.md#variables), from an environment variable; it is never printed.
- **How do I see the tree beside the window?** [`cdb inspect`](commands/inspecting.md#cdb-inspect).
- **Is my app leaking memory or stuck?** [`cdb info`](commands/apps-and-lifecycle.md#cdb-info), and `cdb info --threads` for what each thread is doing.
- **Can Claude drive my app?** [MCP server](mcp.md).
- **How do I read my app's state?** Register it with [`cdb-hooks`](hooks.md), then [`cdb state`](commands/state-and-routes.md#cdb-state).
- **How do I release cdb?** [Releasing](releasing.md).
