# Local dev ops for Fossify Keyboard

This directory is the `devops` branch: an orphan branch that shares no history
with the app source and is checked out as a git worktree at `local/` inside the
source checkout. It holds the build toolchain so that nothing comes from the
system JDK, `~/.gradle`, `~/.android` or `~/.m2`.

Source branches never contain it. `local/` is listed in `.git/info/exclude`
(per-clone, not committed), so `git status` and `git add` in the source checkout
do not see it, and switching source branches leaves it in place.

## Layout

| Path | Tracked | What |
| --- | --- | --- |
| `versions.env` | yes | Pinned JDK, Android cmdline-tools and SDK packages |
| `bootstrap.sh` | yes | Downloads and verifies the pins into this directory |
| `env.sh` | yes | Exports `JAVA_HOME`, `ANDROID_HOME`, `ANDROID_USER_HOME`, `GRADLE_USER_HOME` |
| `gw` | yes | Runs a checkout's `./gradlew` with that environment |
| `check` | yes | The tasks upstream's PR workflow runs: unit tests, detekt, lint |
| `jdk/`, `android-sdk/` | no | Provisioned toolchain |
| `gradle-home/`, `m2/` | no | Gradle distribution, dependency cache, `mavenLocal()` |
| `android-user-home/` | no | Debug keystore and SDK manager state |
| `downloads/` | no | Verified archives, kept so a re-bootstrap needs no network |

The binaries are not committed: they total a few GB and the JDK alone has files
over GitHub's 100 MB limit. The pins and checksums are what is versioned.

## Use

```sh
local/bootstrap.sh            # once, and after changing versions.env
local/gw assembleFossDebug    # any Gradle task
local/check                   # before opening a PR upstream
. local/env.sh                # or: put the toolchain in the current shell
```

After one online build, `local/gw --offline <task>` works without network.

### What is not pinned

- SDK packages are installed by Google's `android` CLI. The pinned
  cmdline-tools only contain its launcher, which downloads the current CLI into
  `android-user-home/` and keeps it updated. `bootstrap.sh` always passes
  `--no-metrics`; run it by hand without that flag and it reports usage data.
- Anything a build needs that `versions.env` does not list is fetched by the
  Android Gradle plugin into `android-sdk/` on first use.
- Gradle itself and the Maven dependencies are pinned by the source tree
  (`gradle/wrapper`, `gradle/libs.versions.toml`), not here.

## Branches

| Branch | Based on | Purpose |
| --- | --- | --- |
| `main` | `upstream/main` | Mirror of FossifyOrg/Keyboard. No local commits. |
| `feature/*` | `upstream/main` | One branch per upstream PR. Source changes only. |
| `devops` | nothing (orphan) | This directory. Never merged anywhere. |

Because `devops` has no common ancestor with the source branches, it cannot be
merged or rebased into a feature branch by accident, and a PR from `feature/*`
to upstream contains only the feature commits.

Remotes: `origin` is the fork, `upstream` is FossifyOrg/Keyboard (fetch-only;
its push URL is disabled).

```sh
git fetch upstream && git switch main && git merge --ff-only upstream/main
git switch -c feature/thing upstream/main
```

## A fresh clone

```sh
git clone <fork> Fossify_Keyboard && cd Fossify_Keyboard
git worktree add local devops
echo /local/ >> .git/info/exclude
local/bootstrap.sh
```

## Own CI later

GitHub Actions takes `push` and `pull_request` workflows from the branch being
built, so a workflow that lives only on `devops` does not run for pushes to
`feature/*`. Options that keep feature branches clean: a CI system configured
outside the repository, or a `workflow_dispatch` workflow on the fork's default
branch that checks out `devops` and the target branch and runs `local/check`.
