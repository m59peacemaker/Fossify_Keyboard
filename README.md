# Building Fossify Keyboard from this fork

The `devops` branch holds the scripts that build any source branch of the fork with a pinned toolchain. The branch has no history in common with the source. A git worktree checks the branch out as `scripts/` inside the source checkout, so the scripts stay in place whichever source branch is checked out, and no source branch contains the scripts.

```sh
git clone <the fork> Fossify_Keyboard && cd Fossify_Keyboard
git worktree add scripts devops # these scripts, beside the source
git switch feature/gamepad-support # or any branch to build
scripts/build-debug # local/build/keyboard-<version code>-foss-debug.apk
adb install -r local/build/keyboard-*-foss-debug.apk
```

The scripts run on x86-64 Linux with a POSIX shell, git, curl, tar, unzip, sha256sum and sha1sum. The first build fetches the toolchain, which is about 3 GB with Gradle's dependencies. Installing the SDK's packages accepts Android's terms for the SDK, so before the first build installs them, `setup.sh` reads y or N from its input.

## What is where

- `scripts/` is tracked on `devops`. `build-debug` builds the debug APK. `check` runs what upstream's CI runs on a pull request. `gradle` runs any Gradle task, and `build-debug` and `check` both run their tasks with `gradle`. `setup.sh` fetches the parts of the toolchain that are missing, and `gradle` runs `setup.sh` before each task. `pins.txt` holds the versions, and `env.sh` sets the environment.
- `local/` is untracked. `local/` can be deleted at any time, because `setup.sh` and a build make it again. `local/toolchain` holds the JDK and the Android SDK, `local/downloads` holds the downloaded archives, `local/gradle` and `local/m2` hold Gradle's distribution and dependencies, `local/android` is used in place of `~/.android`, and `local/build` holds the APKs.

One file in `local/` is made again with other contents: the key that debug builds are signed with, in `local/android`. If `local/` is deleted, the next debug build is signed with a new key. A device does not install a build over a build that was signed with another key, so the earlier build has to be uninstalled first.

A build uses nothing from the machine's own JDK, `~/.gradle`, `~/.android` or `~/.m2`. A build writes nothing outside `local/`, with two exceptions. Gradle writes its own output to `app/build`, `build`, `.gradle` and `.kotlin` in the source checkout, which upstream's `.gitignore` lists. `setup.sh` adds one line for `scripts/` and one for `local/` to `.git/info/exclude`, which keeps the two out of `git status` on every source branch.

## What is pinned

`pins.txt` pins the JDK, Android's command-line tools, and the SDK's platform, build-tools and platform-tools. The source pins Gradle in `gradle/wrapper` and the dependencies in `gradle/libs.versions.toml`.

Two things are not pinned. The first is Google's `android` program, which installs the SDK's packages. The launcher in the command-line tools fetches the `android` program into `local/android` at the version that is current on the day of the fetch. `setup.sh` runs the program with `--no-metrics`, because without that option the program sends data about its use to Google. The second is any part of the SDK that a source branch uses beyond the pinned packages, which the Android Gradle plugin fetches itself.

## Branches

- `main` mirrors `upstream/main`, which is FossifyOrg/Keyboard, and has no commits of the fork.
- Each `feature/*` branch starts from `upstream/main` and holds changes to the source only, so the branch can be a pull request upstream without changes.
- `devops` is never merged into another branch.

```sh
git fetch upstream && git switch main && git merge --ff-only upstream/main
git switch --no-track -c feature/thing upstream/main
```
