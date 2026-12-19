#!/usr/bin/env bash
# Self-contained UnetStack install into ~/unetstack (JDK8 + sim bundle + launcher).
set -euo pipefail

UNET_VERSION="7.0.0"
UNET_ROOT="$HOME/unetstack"
UNET_DIR="$UNET_ROOT/unet-${UNET_VERSION}"
JDK_DIR="$UNET_ROOT/jdk8"
UNET_URL="https://unetstack.net/downloads/unet-community-${UNET_VERSION}.tgz"
UNET_TGZ="unet-community-${UNET_VERSION}.tgz"   # relative to UNET_ROOT
JDK_URL="https://api.adoptium.net/v3/binary/latest/8/ga/linux/x64/jdk/hotspot/normal/eclipse"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

mkdir -p "$UNET_ROOT" "$SCRIPT_DIR/sim"

install_jdk8() {
  [ -x "$JDK_DIR/bin/java" ] && return 0
  echo ">> Downloading Temurin JDK 8..."
  tmp="$(mktemp -d)"
  curl -fL "$JDK_URL" -o "$tmp/jdk8.tar.gz"
  tar xzf "$tmp/jdk8.tar.gz" -C "$tmp"
  extracted="$(find "$tmp" -maxdepth 1 -type d -name 'jdk8u*' | head -1)"
  [ -n "$extracted" ] || { echo "ERROR: could not find extracted JDK dir"; exit 1; }
  rm -rf "$JDK_DIR"
  mv "$extracted" "$JDK_DIR"
  rm -rf "$tmp"
  echo "   installed to $JDK_DIR"
}

install_unet() {
  [ -x "$UNET_DIR/bin/unet" ] && return 0
  echo ">> Downloading UnetStack community ${UNET_VERSION}..."
  curl -fL "$UNET_URL" -o "$UNET_TGZ"
  tar xzf "$UNET_TGZ"
  rm "$UNET_TGZ"
  echo "   unpacked to $UNET_DIR"
}

write_env() {
  cat > "$UNET_ROOT/.env" <<EOF
# Source this or use with direnv: contains everything UnetStack/Groovy needs.
export JAVA_HOME="$JDK_DIR"
export PATH="\$JAVA_HOME/bin:\$UNET_ROOT:\$PATH"
export UNET_HOME="$UNET_DIR"
export UNET_ROOT="$UNET_ROOT"
# Classpath covering the bundle's jars for compiling/running Groovy agents.
# Adjust the glob if your unet dir differs (check \$UNET_HOME/lib).
export UNET_CLASSPATH="$UNET_DIR/lib/*:$UNET_DIR/classes/*"
EOF
}

write_launch_unet() {
  cat > "$UNET_ROOT/launch_unet" <<EOF
#!/usr/bin/env bash
. "$UNET_ROOT/.env"
if [ "\${1:-}" = "--clean" ]; then
  rm -rf "$UNET_DIR/logs" "$UNET_DIR/tmp" "$UNET_DIR/store"
  shift
fi
exec "$UNET_DIR/bin/unet" "\$@"
EOF
  chmod +x "$UNET_ROOT/launch_unet"
}

smoke_test() {
  echo ">> Smoke test: samples/2-node-network.groovy (5s)"
  "$UNET_ROOT/launch_unet" "$UNET_DIR/samples/2-node-network.groovy" &
  SIM_PID=$!
  sleep 5
  kill "$SIM_PID" 2>/dev/null || true
  wait "$SIM_PID" 2>/dev/null || true

  echo
  echo "Done. Everything lives under $UNET_ROOT:"
  echo "  jdk8/       local JDK 8 (Temurin)"
  echo "  unet-7.0.0/ simulator bundle"
  echo "  .env          source with:  source ~/unetstack/.env"

  echo "  launch_unet run the simulator"
}

# Downloads run scoped to UNET_ROOT (relative UNET_TGZ, tar extraction).
(
  cd "$UNET_ROOT" || exit 1
  install_jdk8
  install_unet
)

write_env
write_launch_unet
smoke_test
