#!/usr/bin/env bash
# Boot Paper with the Paintball jar and the RP Engine it compiles against.
# It passes when both plugins stay enabled, the server logs "Done (", and a
# console "stop" exits 0. Same shape as tests/paper-plugin-boot.sh in
# KevinTCoughlin/minecraft-server: the Paper jar comes from the Fill API and
# its SHA-256 is checked, and the server runs in an empty directory.
#
#   ./gradlew build
#   tests/paper-plugin-boot.sh
#
# RP Engine is the jar build.gradle pins (ENGINE_VERSION / ENGINE_SHA256),
# downloaded from cdn.resourcepack.ai and checked the same way the build does.
# Paper 26.3 needs Java 25.
#
# Arguments: the plugin jar. Default: build/libs/RPE-paintball-*.jar, not the
# sources or javadoc jars.
#
# Environment:
#   MC_VERSION, PAPER_BUILD  Paper build to boot. Default: 26.3 build 277.
#   PAPER_SHA256      SHA-256 the Paper jar must have. Default: build 277's.
#   ENGINE_JAR        Use this RP Engine jar instead of downloading the pin.
#   EXPECTED_PLUGINS  Plugin names that must stay enabled. Default: "RPEngine RPEPaintball".
#   BOOT_DIR          Scratch directory. It must be empty or not exist, and is kept.
#                     Default: a temporary directory, removed on exit.
#   SERVER_PORT       Loopback port. Default: a random port from 20000 to 39999.
#   MAX_RAM           Java heap (default 2G). The first enable rebuilds the pack.
#   STARTUP_TIMEOUT   Seconds to wait for "Done (" (default 300).
#   STOP_TIMEOUT      Seconds to wait for the server to exit (default 90).
#   JAVA_HOME         Java to use. Paper 26.x needs Java 25.
#   PAPER_USER_AGENT  User-Agent sent to the Fill API.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_URL="https://fill.papermc.io/v3"
API_ORIGIN="https://fill.papermc.io"
USER_AGENT="${PAPER_USER_AGENT:-rpe-paintball-plugin-boot/1.0 (https://github.com/KevinTCoughlin/rpe-paintball)}"
EXPECTED_PLUGINS="${EXPECTED_PLUGINS:-RPEngine RPEPaintball}"
SERVER_PORT="${SERVER_PORT:-$((20000 + RANDOM % 20000))}"
MAX_RAM="${MAX_RAM:-2G}"
STARTUP_TIMEOUT="${STARTUP_TIMEOUT:-300}"
STOP_TIMEOUT="${STOP_TIMEOUT:-90}"
SHUTDOWN_LINES='Stopping server|Stopping the server|Saving players|Saving worlds|All dimensions are saved'

# Paper 26.3 build 277, channel STABLE, published 2026-12-12T21:58:22Z.
MC_VERSION="${MC_VERSION:-26.3}"
PAPER_BUILD="${PAPER_BUILD:-277}"
PAPER_SHA256="${PAPER_SHA256:-7b1ede07ecd07adea3b6fa1f6438a4e05c9ad7884306f9f91529e702be66c425}"

die() {
    echo "$*" >&2
    exit 1
}

for tool in curl jq; do
    command -v "$tool" >/dev/null 2>&1 || die "$tool is required"
done

sha256_of() {
    if command -v sha256sum >/dev/null 2>&1; then
        sha256sum "$1" | awk '{print $1}'
    elif command -v shasum >/dev/null 2>&1; then
        shasum -a 256 "$1" | awk '{print $1}'
    else
        die "SHA-256 verification requires sha256sum or shasum"
    fi
}

# The engine pin lives in build.gradle so the jar CI boots is the jar the
# plugin compiled against.
gradle_string() {
    local key=$1
    local value
    value=$(sed -n "s/^def ${key} = '\\([^']*\\)'/\\1/p" "$ROOT_DIR/build.gradle")
    [[ -n "$value" ]] || die "Could not read ${key} from build.gradle"
    printf '%s' "$value"
}

ENGINE_VERSION=$(gradle_string ENGINE_VERSION)
ENGINE_SHA256=$(gradle_string ENGINE_SHA256)
[[ "$ENGINE_VERSION" =~ ^[0-9]+(\.[0-9]+)*$ ]] || die "ENGINE_VERSION is not a version: $ENGINE_VERSION"
[[ "$ENGINE_SHA256" =~ ^[0-9a-f]{64}$ ]] || die "ENGINE_SHA256 is not a SHA-256: $ENGINE_SHA256"
ENGINE_URL="https://cdn.resourcepack.ai/RPEngine-${ENGINE_VERSION}.jar"

[[ "$MC_VERSION" =~ ^[0-9A-Za-z.-]+$ ]] || die "MC_VERSION is not a Paper version: $MC_VERSION"
[[ "$PAPER_BUILD" =~ ^[0-9]+$ ]] || die "PAPER_BUILD is not a build number: $PAPER_BUILD"
[[ "$SERVER_PORT" =~ ^[0-9]+$ ]] || die "SERVER_PORT is not a port: $SERVER_PORT"
[[ "$PAPER_SHA256" =~ ^[0-9a-f]{64}$ ]] || die "PAPER_SHA256 is not a SHA-256: $PAPER_SHA256"

# Plugin jars.
JARS=()
if [[ $# -gt 0 ]]; then
    JARS=("$@")
else
    while IFS= read -r jar; do
        JARS+=("$jar")
    done < <(find "$ROOT_DIR/build/libs" -name 'RPE-paintball-*.jar' -not -name '*-sources.jar' -not -name '*-javadoc.jar' | sort)
    [[ ${#JARS[@]} -eq 1 ]] || die "Expected one RPE-paintball jar in build/libs, found ${#JARS[@]}. Run ./gradlew build first."
fi
[[ ${#JARS[@]} -gt 0 ]] || die "No plugin jars given. Run ./gradlew build first, or pass the jar."
for jar in "${JARS[@]}"; do
    [[ -s "$jar" ]] || die "Plugin jar not found: $jar"
done

# Java.
if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]]; then
    JAVA_CMD="$JAVA_HOME/bin/java"
else
    JAVA_CMD="java"
fi
command -v "$JAVA_CMD" >/dev/null 2>&1 || die "Java not found. Paper 26.x needs Java 25."
JAVA_VERSION=$("$JAVA_CMD" -version 2>&1 | head -n1 | cut -d'"' -f2 | cut -d'.' -f1)
if [[ "$MC_VERSION" == 26.* && "$JAVA_VERSION" =~ ^[0-9]+$ && "$JAVA_VERSION" -lt 25 ]]; then
    die "Paper ${MC_VERSION} needs Java 25. Found Java ${JAVA_VERSION}."
fi

# Scratch directory.
KEEP_DIR=1
if [[ -z "${BOOT_DIR:-}" ]]; then
    BOOT_DIR=$(mktemp -d "${TMPDIR:-/tmp}/paper-plugin-boot.XXXXXX")
    KEEP_DIR=0
else
    mkdir -p "$BOOT_DIR"
    if [[ -n "$(ls -A "$BOOT_DIR")" ]]; then
        die "BOOT_DIR is not empty: $BOOT_DIR"
    fi
fi
BOOT_DIR="$(cd "$BOOT_DIR" && pwd)"
SERVER_DIR="$BOOT_DIR/server"
LOG_FILE="$BOOT_DIR/server.log"
CONSOLE="$BOOT_DIR/console"
SERVER_PID=""

cleanup() {
    if [[ -n "$SERVER_PID" ]] && kill -0 "$SERVER_PID" 2>/dev/null; then
        kill -TERM "$SERVER_PID" 2>/dev/null || true
        for _ in 1 2 3 4 5 6 7 8 9 10; do
            kill -0 "$SERVER_PID" 2>/dev/null || break
            sleep 1
        done
        kill -KILL "$SERVER_PID" 2>/dev/null || true
    fi
    if [[ "$KEEP_DIR" -eq 0 ]]; then
        rm -rf "$BOOT_DIR"
    fi
}
trap cleanup EXIT
# A write to the console of a server that already died must not kill this script.
trap '' PIPE

fail() {
    if [[ -f "$LOG_FILE" ]]; then
        cat "$LOG_FILE" >&2 || true
    fi
    die "$*"
}

# Resolve and download the Paper jar.
echo "Resolving Paper ${MC_VERSION} build ${PAPER_BUILD}..."
BUILD_JSON=$(curl -fsSL --retry 3 -H "User-Agent: ${USER_AGENT}" \
    "${API_URL}/projects/paper/versions/${MC_VERSION}/builds/${PAPER_BUILD}") ||
    die "Paper ${MC_VERSION} build ${PAPER_BUILD} was not found in the Fill API"
CHANNEL=$(jq -r '.channel // empty' <<< "$BUILD_JSON")
DOWNLOAD_URL=$(jq -r '.downloads["server:default"].url // empty' <<< "$BUILD_JSON")
FILL_SHA256=$(jq -r '.downloads["server:default"].checksums.sha256 // empty' <<< "$BUILD_JSON")
[[ -n "$DOWNLOAD_URL" && -n "$FILL_SHA256" ]] || die "Could not determine download metadata"
if [[ "$DOWNLOAD_URL" != http://* && "$DOWNLOAD_URL" != https://* ]]; then
    DOWNLOAD_URL="${API_ORIGIN}${DOWNLOAD_URL}"
fi
if [[ "$FILL_SHA256" != "$PAPER_SHA256" ]]; then
    die "Fill publishes SHA-256 ${FILL_SHA256} for Paper ${MC_VERSION} build ${PAPER_BUILD}, expected ${PAPER_SHA256}"
fi
echo "Channel: ${CHANNEL:-unknown}"
if [[ "$CHANNEL" != "STABLE" ]]; then
    echo "Paper ${MC_VERSION} build ${PAPER_BUILD} is not a STABLE build. This only checks that the plugins load on it."
fi

mkdir -p "$SERVER_DIR/plugins"
curl -fsSL --retry 3 --retry-all-errors -H "User-Agent: ${USER_AGENT}" \
    -o "$SERVER_DIR/paper.jar" "$DOWNLOAD_URL" || die "Download failed"
ACTUAL_SHA256=$(sha256_of "$SERVER_DIR/paper.jar")
[[ "$ACTUAL_SHA256" == "$PAPER_SHA256" ]] ||
    die "paper.jar has SHA-256 ${ACTUAL_SHA256}, expected ${PAPER_SHA256}"
echo "SHA-256 verified: ${PAPER_SHA256}"

# RP Engine, checked the same way build.gradle checks the jar it compiles against.
if [[ -n "${ENGINE_JAR:-}" ]]; then
    [[ -s "$ENGINE_JAR" ]] || die "ENGINE_JAR is ${ENGINE_JAR}, and there is no file there."
    ENGINE_DEST="$SERVER_DIR/plugins/$(basename "$ENGINE_JAR")"
    cp "$ENGINE_JAR" "$ENGINE_DEST"
else
    ENGINE_DEST="$SERVER_DIR/plugins/RPEngine-${ENGINE_VERSION}.jar"
    echo "Downloading ${ENGINE_URL}"
    curl -fsSL --retry 3 --retry-all-errors -o "$ENGINE_DEST" "$ENGINE_URL" ||
        die "Could not download RP Engine ${ENGINE_VERSION}"
    ENGINE_ACTUAL=$(sha256_of "$ENGINE_DEST")
    [[ "$ENGINE_ACTUAL" == "$ENGINE_SHA256" ]] ||
        die "RP Engine ${ENGINE_VERSION} has SHA-256 ${ENGINE_ACTUAL}, expected ${ENGINE_SHA256}"
fi
echo "Plugin: $(basename "$ENGINE_DEST") (RP Engine ${ENGINE_VERSION})"

for jar in "${JARS[@]}"; do
    cp "$jar" "$SERVER_DIR/plugins/"
    echo "Plugin: $(basename "$jar")"
done

echo "eula=true" > "$SERVER_DIR/eula.txt"
cat > "$SERVER_DIR/server.properties" << EOF
server-ip=127.0.0.1
server-port=${SERVER_PORT}
online-mode=false
max-players=1
spawn-protection=0
view-distance=4
simulation-distance=4
level-type=flat
level-name=world
generate-structures=false
enable-rcon=false
enable-query=false
motd=plugin boot check
EOF

# The console is a FIFO so "stop" can be written to it. Opening it for writing
# waits for Java to open it for reading.
mkfifo "$CONSOLE"
echo "Starting Paper ${MC_VERSION} build ${PAPER_BUILD} on 127.0.0.1:${SERVER_PORT} (Java ${JAVA_VERSION})..."
(
    cd "$SERVER_DIR"
    exec "$JAVA_CMD" -Xms512M "-Xmx${MAX_RAM}" -jar paper.jar --nogui
) < "$CONSOLE" > "$LOG_FILE" 2>&1 &
SERVER_PID=$!
exec 3> "$CONSOLE"

elapsed=0
ready=0
while [[ "$elapsed" -lt "$STARTUP_TIMEOUT" ]]; do
    if grep -q 'Done (' "$LOG_FILE"; then
        ready=1
        break
    fi
    if ! kill -0 "$SERVER_PID" 2>/dev/null; then
        fail "Server exited before it finished starting"
    fi
    sleep 2
    elapsed=$((elapsed + 2))
done
[[ "$ready" -eq 1 ]] || fail "Server did not reach Done within ${STARTUP_TIMEOUT}s"
grep 'Done (' "$LOG_FILE"

# "Done" alone is not a pass: an old jar in the wrong place would reach it too.
if ! grep -F -q -- "Paper version ${MC_VERSION}-${PAPER_BUILD}-" "$LOG_FILE"; then
    fail "The server did not report Paper version ${MC_VERSION}-${PAPER_BUILD}"
fi

# Paper logs "Could not load plugin 'x.jar' in folder 'plugins'" for a jar it
# rejects, for example one whose api-version is newer than the server.
if grep -F -q "Could not load plugin " "$LOG_FILE"; then
    fail "A plugin jar failed to load on Paper ${MC_VERSION} build ${PAPER_BUILD}"
fi

# RPEPaintball does not log "has been enabled!" itself (the first-party plugins
# in minecraft-server do). Paper logs "Enabling <name> v<version>" before
# onEnable and "Disabling" if the plugin then turns itself off, which Paintball
# does when the engine is missing or the content will not install. Check that
# before sending "stop": a clean shutdown disables every plugin.
for plugin in $EXPECTED_PLUGINS; do
    if grep -F -q "Error occurred while enabling ${plugin} " "$LOG_FILE"; then
        fail "${plugin} failed to enable on Paper ${MC_VERSION} build ${PAPER_BUILD}"
    fi
    if ! grep -E -q "\[${plugin}\] Enabling ${plugin} v[^ ]+" "$LOG_FILE"; then
        fail "${plugin} did not enable on Paper ${MC_VERSION} build ${PAPER_BUILD}"
    fi
    if grep -E -q "\[${plugin}\] Disabling ${plugin} v[^ ]+" "$LOG_FILE"; then
        fail "${plugin} disabled itself on Paper ${MC_VERSION} build ${PAPER_BUILD}"
    fi
    echo "Enabled: ${plugin}"
done
if grep -F -q "Error occurred while enabling " "$LOG_FILE"; then
    fail "A plugin failed to enable on Paper ${MC_VERSION} build ${PAPER_BUILD}"
fi
if ls "$SERVER_DIR"/crash-reports/*.txt >/dev/null 2>&1; then
    fail "The server wrote a crash report"
fi

# Stop from the console, which saves the world. The first "stop" can race the
# console opening on the "Done (" line, so send it again if nothing happened.
echo "Stopping the server..."
echo stop >&3 || true
elapsed=0
while kill -0 "$SERVER_PID" 2>/dev/null; do
    if [[ "$elapsed" -ge "$STOP_TIMEOUT" ]]; then
        fail "Server did not exit within ${STOP_TIMEOUT}s of stop"
    fi
    sleep 1
    elapsed=$((elapsed + 1))
    if [[ $((elapsed % 10)) -eq 0 ]] && ! grep -E -q "$SHUTDOWN_LINES" "$LOG_FILE"; then
        echo stop >&3 || true
    fi
done
status=0
wait "$SERVER_PID" || status=$?
SERVER_PID=""
exec 3>&-
[[ "$status" -eq 0 ]] || fail "Server exited with status ${status} after stop"
[[ -f "$SERVER_DIR/world/level.dat" ]] || fail "The world was not saved"

echo "Paper ${MC_VERSION} build ${PAPER_BUILD} (${CHANNEL:-unknown}): ${EXPECTED_PLUGINS} enabled, clean stop"
