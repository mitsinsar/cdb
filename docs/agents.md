[cdb](../README.md) › [Docs](README.md) › Usage tips for AI agents

# Usage tips for AI agents

A short list of habits that save an AI coding agent calls when it drives an app with cdb. Agents that connect through [`cdb mcp`](mcp.md) get this text automatically as the server's instructions. If your agent drives the CLI instead, paste the block below into its instructions, for example `CLAUDE.md` or `AGENTS.md`.

## Paste into your agent's instructions

```text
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
```
