#!/usr/bin/env python3
"""Download official, pinned Minecraft inputs locally for exporter builds.

These files stay in ignored build/ and are never release artifacts.
"""
import hashlib
import json
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))
from rust_meta import download_verified, official_url


def main():
    import minecraft_launcher_lib as mll
    game = ROOT / "build/rust-inputs"
    lock = json.loads((ROOT / "native/cubeon-rust/research-lock.json").read_text())["minecraft"]
    version = lock["version"]
    manifest = game / f"versions/{version}/{version}.json"
    accepted = {lock["manifest_sha1"], *lock["accepted_manifest_sha1"]}
    digest = None
    if manifest.is_file():
        with manifest.open("rb") as stream:
            digest = hashlib.file_digest(stream, "sha1").hexdigest()
    if digest not in accepted:
        # The installer reuses an existing version JSON. Seed its verified
        # source pin before it resolves libraries/assets from Mojang's latest.
        manifest.parent.mkdir(parents=True, exist_ok=True)
        download_verified(manifest,
                          f"https://piston-meta.mojang.com/v1/packages/{lock['manifest_sha1']}/{version}.json",
                          algorithm="sha1", digest=lock["manifest_sha1"])
    mll.install.install_minecraft_version(version, str(game), callback={"setStatus": print})
    with manifest.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha1").hexdigest()
    if digest not in accepted:
        raise RuntimeError("Mojang manifest changed; review and update the source pin before building")
    info = json.loads(manifest.read_text())
    server = info["downloads"]["server"]
    if server["sha1"] != lock["server_sha1"]:
        raise RuntimeError("Server resource input differs from Cubeon's source pin")
    if not official_url(server["url"]):
        raise RuntimeError("Server resource input is not hosted by Mojang")
    download_verified(game / "server.jar", server["url"],
                      algorithm="sha1", digest=lock["server_sha1"])


if __name__ == "__main__":
    main()
