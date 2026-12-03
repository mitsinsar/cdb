# Security policy

cdb loads an agent into a running app and drives it, so a flaw in cdb can be a flaw in that app. Reports are welcome and taken seriously.

## Supported versions

cdb has no release yet. Security fixes go to the `main` branch. Once releases start, the latest release is supported.

## Reporting a vulnerability

Report it privately through GitHub: open the repository's **Security** tab and choose **Report a vulnerability**. Please don't open a public issue for a security problem.

Include what you can of:

- what an attacker can do, and what they need first (a local account, a running app, a crafted script);
- the steps to reproduce it, with the cdb version (`cdb --version`), the OS, the JDK and the Compose version;
- any idea for a fix.

You'll get a reply within a week. Once a fix is ready, it is released and the advisory published, crediting you unless you'd rather not be named.

## What cdb promises

These are the boundaries a report would show broken:

- **Localhost only.** The agent listens on `127.0.0.1`, never on another address. `cdb inspect`'s web server does the same.
- **A token on every request.** Each app gets a random token, written only to its port file in your cdb home, which only you can read. A request without it is refused and the connection closed. The token is compared in constant time and never logged.
- **Nothing until asked.** Loading the agent opens one socket and writes one port file. It does no other work until a command arrives.
- **No secrets in output.** Text typed into a field never appears in cdb's output, errors or logs. Script values passed with `--secret` are never printed.
- **The host app keeps running.** Nothing a command does should crash the app or block its UI thread.

## Out of scope

- Anyone who can already run code as you, or read your cdb home, can drive your apps. That is the access cdb is built for, not a vulnerability.
- Loading the agent gives cdb the app's own permissions. Only load it into apps you trust it with, and don't ship it inside a release build.
- Bugs in the app being driven, in Compose or in the JDK, unless cdb makes them reachable.
