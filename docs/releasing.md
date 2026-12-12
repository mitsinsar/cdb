[Docs](README.md) › Releasing

# Releasing

How the owner publishes a cdb release: the libraries to Maven Central, the Gradle plugin to the Gradle Plugin Portal, the CLI archives to a GitHub release, and the Homebrew formula to the tap. The build prepares everything locally and uploads nothing; every upload below is a step you take by hand.

| What | Where | Coordinates |
| --- | --- | --- |
| `cdb-protocol`, `cdb-client`, `cdb-hooks`, `cdb-agent` | Maven Central | `com.mitsinsar:<artifact>:<version>` |
| `cdb-gradle-plugin` and its marker | Gradle Plugin Portal | plugin id `com.mitsinsar.cdb` |
| `cdb-<version>.tar.gz`, `cdb-<version>.zip` and their `.sha256` files | GitHub release `v<version>` | |
| `cdb.rb` | the tap `mitsinsar/homebrew-tap`, as `Formula/cdb.rb` | `brew install mitsinsar/tap/cdb` |

## One-time setup

### Accounts

1. **Central Portal** (`central.sonatype.com`): sign in and add the namespace `com.mitsinsar`. The Portal shows a verification key; add it to the domain `mitsinsar.com` as a DNS TXT record, then ask the Portal to verify. The record can be removed once the namespace is verified. Generate a **user token** (a name and a password) under your account; the upload uses it, never your login password.
2. **Gradle Plugin Portal** (`plugins.gradle.org`): sign in, and from your profile's API keys page copy the **key** and **secret**. They are the Gradle properties `gradle.publish.key` and `gradle.publish.secret`.
3. **GitHub:** a repository `mitsinsar/homebrew-tap` for the tap, with a `Formula/` directory.

### The signing key

Central requires every file to be signed with a PGP key whose public half is on a key server.

```bash
gpg --full-generate-key                                   # RSA 4096, your name and email
gpg --list-secret-keys --keyid-format=long                # note the key id
gpg --keyserver keys.openpgp.org --send-keys <key id>     # then confirm the email keys.openpgp.org sends
gpg --armor --export-secret-keys <key id> > ~/cdb-signing-key.asc
```

The build signs in memory with Gradle's own BouncyCastle, so `gpg` is needed only to make and export the key, not at build time.

### Where each secret lives

Never in the repository, a command line in these docs, or a log. Put them in `~/.gradle/gradle.properties` (outside the repository, readable only by you: `chmod 600`) or in environment variables:

| Secret | Gradle property | Or environment variable | Used by |
| --- | --- | --- | --- |
| The armored secret key | `signingInMemoryKey` | `ORG_GRADLE_PROJECT_signingInMemoryKey` | a build that runs `centralBundle`, when set |
| Its passphrase | `signingInMemoryKeyPassword` | `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword` | the same |
| Plugin Portal key | `gradle.publish.key` | `GRADLE_PUBLISH_KEY` | `publishPlugins` only |
| Plugin Portal secret | `gradle.publish.secret` | `GRADLE_PUBLISH_SECRET` | `publishPlugins` only |
| Central user token | none: the build never uploads | | the upload, below |

A multi-line key in `gradle.properties` needs its line breaks written as `\n`; the environment variable takes it as it is: `export ORG_GRADLE_PROJECT_signingInMemoryKey="$(cat ~/cdb-signing-key.asc)"`. Without `signingInMemoryKey`, nothing is signed and no task asks for a key. With it, only a build that runs `centralBundle` signs: `./gradlew check`, whose integration tests stage the artifacts, and `stageRelease` on its own stage unsigned files, so a key in `~/.gradle/gradle.properties` never slows or breaks them.

## The dry run

Anyone can run this, offline, with no secret. It stages everything a release would upload and uploads nothing:

```bash
./gradlew stageRelease
```

| Output | What it is |
| --- | --- |
| `build/release/maven/` | A Maven repository with every artifact: jars, sources and javadoc jars, POMs, Gradle module files, and their `.md5`, `.sha1`, `.sha256` and `.sha512` files (and `.asc` when a key is set and the same build runs `centralBundle`) |
| `build/release/archives/` | `cdb-<version>.tar.gz` and `.zip`, each with a `.sha256` in `sha256sum` format |
| `build/release/homebrew/cdb.rb` | The formula, rendered from `release/homebrew/cdb.rb` with the version and the tarball's SHA-256 |

`./gradlew stageMaven`, `releaseArchives` and `homebrewFormula` run one part each. The consumer builds check that what is staged can be used, offline, from the staged repository alone:

```bash
./gradlew :integration-tests:test -PconsumerTests --tests '*ConsumerBuildTest*'
```

`./gradlew centralBundle` checks the staged repository and zips it for the Central Portal as `build/release/cdb-<version>-central-bundle.zip`. It refuses, listing every problem, a `SNAPSHOT` version, a file without its `.asc`, and a component without its POM, jar, sources or javadoc jar. It leaves out `maven-metadata.xml` files and the Gradle plugin and its marker, which the Plugin Portal hosts.

## The release

1. **Set the version.** In `gradle.properties`, change `version` from `<version>-SNAPSHOT` to `<version>`, and commit (`chore(build): release <version>`).
2. **Build, check and bundle,** with the signing key in the environment or `~/.gradle/gradle.properties`:

   ```bash
   ./gradlew check stageRelease centralBundle
   ./gradlew :integration-tests:test -PconsumerTests --tests '*ConsumerBuildTest*'
   ```

3. **Upload the bundle to the Central Portal** with `publishingType=USER_MANAGED`, so the Portal validates it and nothing is public until you press publish. Either use the Portal's web form (Publish → upload the zip), or its API with the user token:

   ```bash
   curl --request POST \
     --header "Authorization: Bearer $(printf '%s:%s' "$CENTRAL_TOKEN_NAME" "$CENTRAL_TOKEN_PASSWORD" | base64)" \
     --form bundle=@build/release/cdb-<version>-central-bundle.zip \
     'https://central.sonatype.com/api/v1/publisher/upload?publishingType=USER_MANAGED'
   ```

   Read the deployment's validation on the Portal. If it fails, fix the build, bump nothing, and repeat from step 2. When it passes, press **Publish**. The artifacts reach Maven Central within about half an hour.
4. **Publish the Gradle plugin** to the Plugin Portal, with `gradle.publish.key` and `gradle.publish.secret` set:

   ```bash
   ./gradlew :gradle-plugin:publishPlugins
   ```

   The first upload of a plugin id is reviewed by the Portal; approve or answer it there if asked. The id `com.mitsinsar.cdb` sits under the domain `mitsinsar.com`, so the reviewers may ask you to show you own it; answer them in the Portal.
5. **Tag and create the GitHub release:**

   ```bash
   git tag v<version> && git push origin v<version>
   gh release create v<version> build/release/archives/* --title "cdb <version>" --notes "…"
   ```

   The formula's `url` points at `https://github.com/mitsinsar/cdb/releases/download/v<version>/cdb-<version>.tar.gz`, so the tag and the file name must match.
6. **Update the tap:** copy `build/release/homebrew/cdb.rb` into a clone of `mitsinsar/homebrew-tap` as `Formula/cdb.rb`. Before the first push, run Homebrew's checks on it, which were never run during the build (they need RuboCop, which Homebrew downloads): `brew audit --strict --formula mitsinsar/tap/cdb` and `brew style mitsinsar/tap/cdb` with the tap clone in place. Homebrew 7 loads a tap's formulae for `audit` only once you trust it: `brew trust mitsinsar/tap`, once. Commit and push, then check it with `brew install mitsinsar/tap/cdb && brew test cdb`.
7. **Start the next version:** set `version` to the next `-SNAPSHOT` in `gradle.properties` and commit.

## After the first release

The user docs say each artifact is "not published yet" and keep the from-source recipes. After the first release, change them to the coordinates:

- [App hooks](hooks.md): `implementation("com.mitsinsar:cdb-hooks:<version>")`.
- [Client library](client-library.md): `testImplementation("com.mitsinsar:cdb-client:<version>")`.
- [Gradle plugin](gradle-plugin.md) and [Getting started](getting-started.md): `id("com.mitsinsar.cdb") version "<version>"`, from the Gradle Plugin Portal. Users need no `pluginManagement` repository entry, since Gradle looks there by default.
- [Getting started](getting-started.md) and the [README](../README.md): `brew install mitsinsar/tap/cdb`.

## What the build uses

Publishing uses Gradle's own `maven-publish`, `signing` and `java-gradle-plugin`, wired by the `cdb.published` and `cdb.release` plugins in `build-logic/`. The one plugin added for it is `com.gradle.plugin-publish` 2.2.1 on `gradle-plugin`, build-only, which brings `org.gradle.plugin:compatibility-plugin` 1.1.0 and `org.apache.maven:maven-model` 3.6.3 into the build's classpath; none of them reaches a published artifact. Homebrew core already has a formula named `cdb` (D. J. Bernstein's constant database), so cdb's formula lives in the tap and declares `conflicts_with "tinycdb"`.

Next: [Contributing](contributing.md)
