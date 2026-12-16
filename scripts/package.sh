#!/usr/bin/env bash
# Builds a native package of Otaku-Hub with jpackage, for the system it runs on.
# Usage: scripts/package.sh [app-image|msi|exe|deb]   (default: app-image)
# Needs a full JDK 25 in JAVA_HOME (or on PATH). Run from the repository root.
set -euo pipefail

TYPE="${1:-app-image}"
BIN="${JAVA_HOME:+$JAVA_HOME/bin/}"
VERSION="$(sed -n 's:^    <version>\(.*\)</version>$:\1:p' pom.xml | head -n 1)"
WORK=target/package
DEST=target/dist

case "$TYPE" in
    app-image|msi|exe|deb) ;;
    *) echo "Unknown package type: $TYPE" >&2; exit 2 ;;
esac

# SKIP_BUILD=1 reuses a build made just before (the Windows workflow builds with mvnw.cmd:
# Git Bash has no unzip, so ./mvnw would fetch the .tar.gz, whose checksum is not the pinned one)
if [[ "${SKIP_BUILD:-}" != 1 ]]; then
    ./mvnw -B -q -DskipTests package
fi

rm -rf "$WORK" "$DEST"
mkdir -p "$WORK/mods" "$DEST"

# The app and its libraries go on the module path. Some libraries come as an empty jar
# next to the real one (javafx-base-25.0.5.1.jar next to javafx-base-25.0.5.1-win.jar,
# okio next to okio-jvm); both claim the same module name, so jars without classes are left out.
cp "target/otaku-hub-$VERSION.jar" "$WORK/mods/"
for jar in target/mods/*.jar; do
    if "${BIN}jar" tf "$jar" | grep -q '\.class$'; then
        cp "$jar" "$WORK/mods/"
    fi
done

# OkHttp is an automatic module, which jlink refuses: the bundled Java holds JDK modules
# only, and the app modules sit next to it on the module path. Nothing requires the Kotlin
# library OkHttp needs by name, so the launcher resolves every module on that path.
"${BIN}jlink" \
    --add-modules java.base,java.compiler,java.desktop,java.logging,java.scripting,java.xml,java.naming,jdk.unsupported,jdk.charsets \
    --strip-debug --no-header-files --no-man-pages \
    --output "$WORK/runtime"

# Windows wants an .ico for every package type, including app-image
ICON=packaging/otaku-hub.png
if [[ "${OS:-}" == "Windows_NT" ]]; then
    ICON=packaging/otaku-hub.ico
fi
EXTRA=()
case "$TYPE" in
    msi|exe)
        # Per-user install: no administrator rights needed. The upgrade id lets a newer
        # installer replace an older version.
        EXTRA=(--win-per-user-install --win-menu --win-menu-group "Otaku-Hub" --win-shortcut
               --win-dir-chooser --win-upgrade-uuid 6f1b9c5e-2d43-4b7a-9f0e-5c8a1d3e7b21)
        ;;
    deb)
        EXTRA=(--linux-shortcut --linux-menu-group "AudioVideo")
        ;;
esac

"${BIN}jpackage" \
    --type "$TYPE" \
    --name OtakuHub \
    --app-version "$VERSION" \
    --vendor "Ambdou Rafiou" \
    --description "Anime discovery and tracking app powered by AniList" \
    --copyright "Copyright (c) 2026 Ambdou Rafiou. MIT License." \
    --icon "$ICON" \
    --module-path "$WORK/mods" \
    --module com.otakuhub/com.otakuhub.Main \
    --runtime-image "$WORK/runtime" \
    --java-options "--enable-native-access=javafx.graphics" \
    --java-options "--add-modules=ALL-MODULE-PATH" \
    --dest "$DEST" \
    "${EXTRA[@]}"

echo "Package written to $DEST"
