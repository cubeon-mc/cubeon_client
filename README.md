# Cubeon Client

The Minecraft-side code for Cubeon: the maintained Fabric client mod, the full
26.x client source tree, and the Rust engine sources.

Cubeon is split into focused repositories under the
[cubeon-mc](https://github.com/cubeon-mc) organization:
[launcher](https://github.com/cubeon-mc/cubeon_launcher),
[client](https://github.com/cubeon-mc/cubeon_client) (this repository),
[website and backend, including Cubeon Bench](https://github.com/cubeon-mc/cubeon_web),
with the Bench source at [`cubeon-bench/`](https://github.com/cubeon-mc/cubeon_web/tree/main/cubeon-bench).

## Repository layout

| Path | Contents |
| --- | --- |
| `mod/` | Fabric client mod, version bracket matrix (`mod/brackets.json`), mixin configs, per-version overlays and bundled client assets |
| `cubeon-client-v2/` | Full 26.x client Gradle project and port overlays |
| `native/cubeon-rust/` | Cubeon Rust engine workspace, exporter tools and packaging |
| `docs/` | Client delivery, Rust delivery and implementation notes |
| `tools/` | Matrix/resource checks, Java harness tests, build and release tools |

## Building and checking

The mod jar build requires JDK 25 for Gradle and network access on the first
build of each version (Minecraft, Yarn mappings and Fabric API are fetched by
Gradle). Build every bracket or one bracket:

```bash
python3 tools/build_mod_jars.py
python3 tools/build_mod_jars.py 26.3
python3 tools/build_mod_jars.py --list
```

Built jars land in `dist/jars/` (or `mod/build/libs/` with `--no-copy`). The
matrix and resource guard runs without Gradle:

```bash
python3 tools/test_mod_matrix.py
```

Java harness tests compile the Minecraft-free parts of the mod with a local JDK.
Run the relevant scripts in `tools/` directly, for example:

```bash
python3 tools/test_mod_bridge.py
python3 tools/test_mod_compile.py
python3 tools/test_client_ui.py
python3 tools/test_cosmetic_renderers.py
python3 tools/test_emote_wheel.py
```

The full client v2 project is built from `cubeon-client-v2/` (Gradle wrapper
included). The Rust engine is built from `native/cubeon-rust/`; packaging helpers
live in `tools/build_rust_engine.py`.

## License

Cubeon is licensed under the GNU General Public License v3.0; see [LICENSE](LICENSE)
and [Copyright](Copyright). Upstream and third-party components retain their
notices in `native/cubeon-rust/LICENSE`, `native/cubeon-rust/LICENSES/`,
`native/cubeon-rust/THIRD_PARTY_NOTICES.md` and bundled font/resource notices.
