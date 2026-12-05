package com.mitsinsar.cdb.cli.mcp

internal val AGENT_TIPS =
    """
    Tips for driving a Compose Desktop app with cdb. Commands are shown as CLI. MCP tool names match; flags become camelCase parameters (`--wait` is `waitMs`, in milliseconds).
    - Read the screen with `cdb dump --compact` (MCP `dump` is always compact). It is cheaper than a screenshot.
    - Select an element by its text, then `--tag`, then `--role`. In the CLI add `--json` to parse output; MCP already returns structured content.
    - A miss prints "Closest:" with near matches. Read it before you retry.
    - Element commands wait up to 2 s for the target and scroll it into view. Give `--wait` for longer.
    - For long work use `cdb wait`: `--gone` for a spinner, `--idle` for a quiet UI.
    - For icon-only buttons run `cdb screenshot --marks`, then `cdb tap --mark <n>`.
    - Bring a far element into view with `cdb scroll --to <text>`.
    - Use `cdb menu` for the macOS menu bar and `cdb dialog` for file dialogs.
    - Never run `cdb kill` unless the user asked for it.
    """.trimIndent()
