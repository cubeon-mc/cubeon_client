#!/bin/sh
# Called inside rust:alpine3.22 by game-build.yml, without release credentials.
set -eu

apk add --no-cache build-base pkgconf linux-headers alsa-lib-dev eudev-dev python3 git bash
git config --global --add safe.directory /work
# Match the shared release/SDK pin, not the image's bundled Rust or the moving stable channel.
bash tools/ci/rustup_install.sh --profile minimal --component llvm-tools
export RUSTUP_TOOLCHAIN="$(cat tools/ci/rust-version)"

# Static musl cannot dlopen the graphics/window libraries. Keep audio and controllers,
# and link against Alpine's native libraries rather than Ubuntu's glibc libraries.
export RUSTFLAGS='-C target-feature=-crt-static'
target=x86_64-unknown-linux-musl
bin="target/$target/release"
cargo build --release --locked --target "$target" \
  -p cubeon-official --bin cubeon-official -p cubeon-client-lib --bin cubeon-ctl \
  -p cubeon-prepare --bin cubeon-prepare -p cubeon-server --bin cubeon-server
# The official game (cubeon-client's with Cubeon's own parts, docs/layers.md) is what players
# get, under the game's name.
cp -f "$bin/cubeon-official" "$bin/cubeon-client"
cp wasm-std/cubeon-wasm-std.wasm "$bin/cubeon-wasm-std.wasm"

set -- "$bin/cubeon-client" "$bin/cubeon-ctl" "$bin/cubeon-prepare" "$bin/cubeon-server"
python3 tools/check_imports.py --musl "$@"
python3 tools/check_cpu_baseline.py "$@"

# Even --help must never touch real player data.
export CUBEON_HOME="$(mktemp -d)"
export CUBEON_LAUNCHER_HOME="$(mktemp -d)"
export XDG_DATA_HOME="$(mktemp -d)"
export XDG_CONFIG_HOME="$(mktemp -d)"
export CUBEON_LAUNCHER_NO_SELF_UPDATE=1 CUBEON_NO_AUDIO=1
"$bin/cubeon-client" --help > "$CUBEON_HOME/client-help"
grep -q -- '--resources' "$CUBEON_HOME/client-help"
"$bin/cubeon-ctl" --help > /dev/null
"$bin/cubeon-prepare" --help > "$CUBEON_HOME/prepare-help"
grep -q -- '--minecraft-dir' "$CUBEON_HOME/prepare-help"
for binary in cubeon-prepare cubeon-server; do
  test "$("$bin/$binary" --version)" = "$binary $CUBEON_VERSION"
done

cargo run --locked --target "$target" -p xtask -- package \
  "$bin/cubeon-client" dist/cubeon-linux-musl-x86_64
tar -C dist -czf dist/cubeon-linux-musl-x86_64.tar.gz cubeon-linux-musl-x86_64
