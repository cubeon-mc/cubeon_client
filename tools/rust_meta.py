"""Pinned Rust beta release metadata shared by client build/publish tools."""
from __future__ import annotations

import hashlib
import platform
from urllib.parse import urlsplit

VERSION = "26.3"
BUILD = "26.3-beta.3"
RELEASE_BASE = f"https://cubeon-client.hamza-457-shahbaz.workers.dev/rust/{BUILD}"


class RustEngineError(RuntimeError):
    pass


def platform_tag() -> str:
    machine = platform.machine().lower()
    if machine not in ("x86_64", "amd64"):
        raise RustEngineError("Rust beta currently supports x64 Windows and Linux.")
    if platform.system() == "Windows":
        return "windows-x86_64"
    if platform.system() == "Linux":
        return "linux-x86_64"
    raise RustEngineError("Rust beta currently supports x64 Windows and Linux.")


def official_url(url) -> bool:
    if not isinstance(url, str):
        return False
    try:
        parsed = urlsplit(url)
        port = parsed.port
    except ValueError:
        return False
    return (parsed.scheme == "https"
            and parsed.hostname in ("piston-data.mojang.com", "piston-meta.mojang.com")
            and port in (None, 443) and not parsed.username and not parsed.password)


def download_verified(destination, url, *, algorithm, digest) -> None:
    """Download a small pinned file atomically and verify its digest."""
    import urllib.request
    from pathlib import Path

    if not official_url(url):
        raise ValueError("Refusing a non-Mojang URL: " + str(url))
    destination = Path(destination)
    destination.parent.mkdir(parents=True, exist_ok=True)
    part = destination.with_suffix(destination.suffix + ".part")
    hasher = hashlib.new(algorithm)
    with urllib.request.urlopen(url, timeout=120) as response, part.open("wb") as stream:
        for block in iter(lambda: response.read(1 << 20), b""):
            hasher.update(block)
            stream.write(block)
    if hasher.hexdigest() != digest:
        part.unlink(missing_ok=True)
        raise RuntimeError("Downloaded file digest does not match its pinned hash")
    part.replace(destination)
