# Source this file (`. local/env.sh`) to point a shell at the toolchain in this
# directory instead of the system JDK, ~/.gradle, ~/.android and ~/.m2.
# It only sets environment variables, so it works for any checkout or worktree.

_local_root=$(cd "$(dirname "${BASH_SOURCE[0]:-$0}")" && pwd)

export JAVA_HOME="$_local_root/jdk"
export ANDROID_HOME="$_local_root/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
# Replaces ~/.android: debug keystore, sdkmanager cache, AGP settings.
export ANDROID_USER_HOME="$_local_root/android-user-home"
# Replaces ~/.gradle: wrapper distribution, dependency cache, daemons.
export GRADLE_USER_HOME="$_local_root/gradle-home"
# adb's device authorisation key is an identity, not a build input: keep using
# the one the devices already trust.
export ADB_VENDOR_KEYS="${ADB_VENDOR_KEYS:-$HOME/.android}"

case ":$PATH:" in
    *":$JAVA_HOME/bin:"*) ;;
    *) PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH" ;;
esac
export PATH

unset _local_root
