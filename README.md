# Building Fossify Keyboard from this fork

This is the `devops` branch: the scripts that build any source branch of the fork with a pinned toolchain. It shares no history with the source, and is checked out beside it, as `scripts/`, by a git worktree, so that it stays in place whichever source branch is checked out, and no source branch contains it.

```sh
git clone <the fork> Fossify_Keyboard && cd Fossify_Keyboard
git worktree add scripts devops # these scripts, beside the source
git switch feature/gamepad-support # or any branch to build
scripts/build-debug # local/build/keyboard-<version code>-foss-debug.apk
adb install -r local/build/keyboard-*-foss-debug.apk
```

It builds on x86-64 Linux, with a POSIX shell, git, curl, tar, unzip, sha256sum and sha1sum. The first build fetches the toolchain, about 3 GB with Gradle's dependencies, and asks before it accepts Android's terms for the SDK.

## What is where

- `scripts/`, tracked on `devops`: `build-debug`; `check`, which runs what upstream's CI runs on a pull request; `gradle`, which runs any Gradle task, and which the other two go through; `setup.sh`, which `gradle` runs first, and which fetches what is missing; `pins.txt`, the versions; `env.sh`, the environment.
- `local/`, untracked, and safe to delete at any time, since `setup.sh` and a build make it again: `local/toolchain`, the JDK and the Android SDK; `local/downloads`, what was downloaded; `local/gradle` and `local/m2`, Gradle's distribution and dependencies; `local/android`, in place of `~/.android`; `local/build`, the APKs.

One thing in `local/` is not made again the same: the key debug builds are signed with, in `local/android`. After `local/` is deleted a debug build has a new key, and a device needs the earlier build uninstalled before it takes the new one.

Nothing is used from the machine's own JDK, `~/.gradle`, `~/.android` or `~/.m2`, and nothing is written outside `local/`, but for Gradle's own output in the source checkout, `app/build`, `build`, `.gradle` and `.kotlin`, which upstream ignores, and one line `setup.sh` adds to `.git/info/exclude`, which keeps `scripts/` and `local/` out of `git status` on every source branch.

## What is pinned

`pins.txt` pins the JDK, Android's command-line tools, and the SDK's platform, build-tools and platform-tools. The source pins Gradle (`gradle/wrapper`) and the dependencies (`gradle/libs.versions.toml`).

Two things are not pinned. Google's `android` program, which installs the SDK's packages, is fetched by the launcher in the command-line tools at whatever version is current, into `local/android`; `setup.sh` runs it with `--no-metrics`, without which it reports how it is used to Google. And what a source branch needs of the SDK beyond the pins, the Android Gradle plugin fetches itself.

## Branches

- `main` mirrors `upstream/main`, FossifyOrg/Keyboard, and takes no commits of the fork.
- `feature/*` branches start from `upstream/main` and hold changes to the source only, so that each can be a pull request upstream as it is.
- `devops` is this branch. It is never merged into another.

```sh
git fetch upstream && git switch main && git merge --ff-only upstream/main
git switch --no-track -c feature/thing upstream/main
```
