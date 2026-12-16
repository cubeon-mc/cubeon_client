"""
Guards the Cubeon Client mod's Minecraft version matrix.

The mod ships as one jar per Minecraft bracket; mod/build.gradle and the
launcher both read mod/brackets.json. These tests make sure the table is sane,
the source overlays agree with each bracket, and the jar verifier rejects stale
or removed resources.
"""
import json
import os
from pathlib import Path
import re
import sys
import tempfile
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools"))
from build_mod_jars import (  # noqa: E402
    REQUIRED_ENTRIES, STARTUP_LOGO_PIXELS, VERIFIED_COSMETIC_TEXTURES,
    removed_feature_entries, startup_logo_pixels, verify,
)

MOD = os.path.join(ROOT, "mod")
_MC_VERSION_RE = re.compile(r"(?<![A-Za-z0-9.])\d+(?:\.\d+)*(?![A-Za-z0-9]*[A-Za-z])")


def _matrix():
    with open(os.path.join(MOD, "brackets.json"), encoding="utf-8") as handle:
        return json.load(handle)


def parse_mc_version(text):
    if not text:
        return None
    text = re.split(r"-(?:forge|fabric|quilt|neoforge)(?:-|$)", str(text), maxsplit=1, flags=re.I)[0]
    text = re.sub(r"-(?:pre|rc)-?\d+$", "", text, flags=re.I)
    matches = _MC_VERSION_RE.findall(text)
    if not matches:
        return None
    parts = [int(p) for p in matches[-1].split(".")]
    while len(parts) < 3:
        parts.append(0)
    return parts[0], parts[1], parts[2]


def pick_bracket(mc_version):
    version = parse_mc_version(mc_version)
    if version is None:
        return None
    for bracket in _matrix().get("brackets", []):
        low = parse_mc_version(bracket.get("min"))
        high = parse_mc_version(bracket.get("below"))
        if low is None or version < low:
            continue
        if high is None or version < high:
            return bracket
    return None


def jar_name(bracket, *, version=None):
    pattern = _matrix().get("jar_name", "cubeon-client-{version}+mc{key}.jar")
    return (pattern.replace("{version}", version or str(_matrix().get("mod_version", "1.0.0")))
            .replace("{key}", str(bracket.get("key", ""))))


passed = 0
failed = 0


def section(title):
    print()
    print(title)


def ok(condition, label):
    global passed, failed
    if condition:
        passed += 1
        print("  ok  " + label)
    else:
        failed += 1
        print("FAIL  " + label)


def load(path):
    with open(path, encoding="utf-8") as handle:
        return json.load(handle)


def test_table():
    section("brackets.json: the table itself")
    matrix = load(os.path.join(MOD, "brackets.json"))
    brackets = matrix["brackets"]
    ok(bool(brackets), "at least one bracket")
    ok(all(k in matrix for k in ("mod_version", "loader_version", "loader_min", "jar_name")),
       "build-wide fields present")

    fields = ("key", "compile_against", "jdk", "mappings", "min", "below", "depends")
    ok(all(all(f in b for f in fields) for b in brackets),
       "every bracket declares " + ", ".join(fields))

    keys = [b["key"] for b in brackets]
    ok(len(keys) == len(set(keys)), "bracket keys are unique")
    # "yarn" means the release ships obfuscated and loom remaps Yarn names to
    # intermediary; "none" means 26.x and later, which ship unobfuscated.
    ok(all(b["mappings"] in ("yarn", "none") for b in brackets),
       "mappings is either yarn or none")
    ok(all(("yarn" in b) == (b["mappings"] == "yarn") for b in brackets),
       "every yarn bracket names the mappings version it builds against")
    ok(all("fabric_api" in b and b["overlays"] for b in brackets),
       "every bracket names its Fabric API version and its source overlays")
    ok(all(b["overlays"][0] == ("api-yarn" if b["mappings"] == "yarn" else "api-mojang")
           for b in brackets),
       "each bracket layers the api overlay for its own namespace")

    parse = parse_mc_version
    for b in brackets:
        below = parse(b["below"]) if b["below"] is not None else None
        ok(below is None or parse(b["min"]) < below,
           f"{b['key']}: min < below")
        # compile_against must be inside its own bracket, or the jar is built
        # against an API the versions it declares support may not have.
        ok(parse(b["min"]) <= parse(b["compile_against"])
           and (below is None or parse(b["compile_against"]) < below),
           f"{b['key']}: compiles against a version inside its own range")
        expected = f">={b['min']}" if b["below"] is None else f"~{b['key']}"
        ok(b["depends"] == expected,
           f"{b['key']}: fabric.mod.json range is {expected} (looser than the "
           f"bracket's own min/below on purpose - see the assertion below)")

    # Overlapping ranges would make jar selection depend on table order, which
    # is exactly the kind of bug that only shows up on one player's machine.
    spans = sorted((parse(b["min"]),
                    parse(b["below"]) if b["below"] is not None else (10 ** 6, 0, 0),
                    b["key"]) for b in brackets)
    overlaps = [(a[2], c[2]) for a, c in zip(spans, spans[1:]) if c[0] < a[1]]
    ok(not overlaps, f"no two brackets overlap ({overlaps})")

    # Gaps are worse than they look: a version that falls between two brackets
    # gets no jar at all, which is how 1.21.11 ended up with no Friends button
    # while both a 1.20-era and a 26-era jar existed.
    gaps = [(a[2], c[2]) for a, c in zip(spans, spans[1:]) if c[0] > a[1]]
    ok(not gaps, f"the brackets are contiguous, no version falls between ({gaps})")

    ok(all(b["below"] is not None for b in brackets),
       "each bracket ends at a declared version boundary")

    ok(all(int(b["jdk"]) >= 17 for b in brackets),
       "every bracket builds on JDK 17 or newer")

    # The toolchain has to be able to READ the Minecraft jar it compiles
    # against, and Minecraft raised its own floor twice: 1.20.5 moved to Java 21
    # (its classes are major 65) and 26.x to Java 25. A bracket that reads 1.20.5
    # on a 17 toolchain fails with "class file has wrong version 65.0, should be
    # 61.0" - exactly how 1.20.5 and 1.20.6 failed the first time all 24 were
    # built, because those two were the only brackets Cubeon Client never got round to
    # building on this machine. The *bytecode* stays Java 17 either way.
    for b in brackets:
        mc = parse(b["compile_against"])
        floor = 25 if mc >= (26, 0, 0) else 21 if mc >= (1, 20, 5) else 17
        ok(int(b["jdk"]) >= floor,
           f"{b['key']}: toolchain {b['jdk']} can read that Minecraft "
           f"(needs {floor}+)")
    return matrix


def test_version_parsing():
    section("parse_mc_version")
    parse = parse_mc_version
    ok(parse("1.20.1") == (1, 20, 1), "plain version")
    ok(parse("1.21") == (1, 21, 0), "two components pad to three")
    ok(parse("26.1.2") == (26, 1, 2), "the year-style versions parse too")
    # Callers hand us profile ids as often as versions; the loader's own version
    # comes first in those, and picking it would select the wrong bracket.
    ok(parse("fabric-loader-0.16.9-1.21.4") == (1, 21, 4),
       "a fabric profile id yields the Minecraft version, not the loader's")
    ok(parse("27") == (27, 0, 0), "a bare major is a version")
    ok(parse("25w06a") is None, "a snapshot has no bracket")
    ok(parse("1.21.5-pre1") is None or parse("1.21.5-pre1") == (1, 21, 5),
       "(documented: pre-releases are best-effort)")
    ok(parse("") is None and parse(None) is None, "empty input")


def test_selection(matrix):
    section("pick_bracket")
    pick = pick_bracket
    for version, expected in (("1.20", "1.20"),
                              ("1.20.1", "1.20.1"),
                              ("1.20.2", "1.20.2"),
                              ("1.20.6", "1.20.6"),
                              ("1.21", "1.21"),
                              ("1.21.5", "1.21.5"),
                              # The version that started this: obfuscated era, so
                              # it needs the intermediary-namespace jar, and used
                              # to get nothing at all.
                              ("1.21.11", "1.21.11"),
                              ("26.1", "26.1"),
                              ("26.1.2", "26.1.2"),
                              ("26.3", "26.3"),
                              ("26.4", "26.4"),
                              ("26.4.1", "26.4"),
                              # A patch that does not exist yet rides on the
                              # newest jar of its own minor rather than falling
                              # into the next era.
                              ("1.20.7", "1.20.6"),
                              ("1.21.12", "1.21.11")):
        got = pick(version)
        ok(got is not None and got["key"] == expected,
           f"{version} -> {expected} (got {got and got['key']})")

    # No jar rather than a crashing one: the widgets this screen is built from
    # arrived in 1.20, so nothing older can load this mod at all.
    for version in ("1.19.4", "1.16.5", "1.12.2", "1.7.10"):
        ok(pick(version) is None, f"{version} has no bracket (pre-StringWidget)")
    ok(pick("25w06a") is None, "snapshots have no bracket")
    for version in ("26.5", "27.0.1"):
        ok(pick(version) is None, f"{version} has no tested bracket")

    # The eras must not be confused for one another. A jar whose references are
    # in the wrong namespace resolves to nothing at runtime.
    ok(pick("1.21.11")["mappings"] == "yarn",
       "the obfuscated era is built from Yarn, so its jar is intermediary")
    ok(pick("26.1.2")["mappings"] == "none",
       "the unobfuscated era is built without")

    # Every Minecraft release from 1.20 up is covered, one bracket each: the
    # merge's whole point was that no version silently loses the HUD.
    listed = [b["key"] for b in matrix["brackets"]]
    for release in ("1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4", "1.20.5", "1.20.6",
                    "1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6",
                    "1.21.7", "1.21.8", "1.21.9", "1.21.10", "1.21.11",
                    "26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4"):
        ok(release in listed, f"{release} has its own bracket")

    keys = {b["key"] for b in matrix["brackets"]}
    names = {jar_name(b) for b in matrix["brackets"]}
    ok(len(names) == len(keys), "each bracket maps to a distinct jar name")
    ok(all("+mc" in n and n.endswith(".jar") for n in names),
       "jar names carry their bracket, so a profile's jar is self-identifying")
    # Fabric parses the mod version as semver and "+" opens build metadata, so a
    # second one in the key would make the whole mod version invalid.
    ok(all(n.count("+") == 1 for n in names),
       "and stay valid semver (one + in the version)")


def test_resources(matrix):
    section("mod resources agree with the build")
    gradle = open(os.path.join(MOD, "build.gradle"), encoding="utf-8").read()
    fabric_json = open(os.path.join(MOD, "src", "main", "resources", "fabric.mod.json"),
                       encoding="utf-8").read()
    mixins = load(os.path.join(MOD, "src", "main", "resources", "cubeon-client.mixins.json"))

    # A placeholder the build doesn't supply ships to players verbatim, and
    # Fabric then rejects "${minecraft_range}" as a version range.
    placeholders = set(re.findall(r"\$\{(\w+)\}", fabric_json))
    supplied = set(re.findall(r"^\s+(\w+)\s*:", gradle, re.M))
    ok(placeholders <= supplied,
       f"every fabric.mod.json placeholder is filled in by the build "
       f"(missing: {sorted(placeholders - supplied)})")
    ok("filesMatching('fabric.mod.json')" in gradle,
       "the build actually expands fabric.mod.json")

    # Mixin refuses to apply a mixin whose class file is newer than the declared
    # compatibility level, so these two numbers have to be the same number.
    release = re.search(r"options\.release\s*=\s*(\d+)", gradle)
    ok(release is not None, "the build pins a bytecode release")
    ok(release and mixins["compatibilityLevel"] == f"JAVA_{release.group(1)}",
       f"mixin compatibilityLevel matches options.release "
       f"({mixins.get('compatibilityLevel')} vs {release and release.group(1)})")

    # Fail-soft: on a version whose PauseScreen doesn't match, the player should
    # lose the Friends button, not the game.
    ok(mixins.get("required") is False,
       "mixins are not required, so a mismatch is skipped rather than fatal")
    ok(mixins.get("injectors", {}).get("defaultRequire") == 0,
       "a missing injection point is not fatal either")

    ok(matrix["loader_min"] in fabric_json or "${loader_range}" in fabric_json,
       "the loader minimum reaches fabric.mod.json")

    # The 26.x half ships a second mixin config of its own (the HUD's ping
    # probe). It has to exist, be fail-soft like the other one, and be listed
    # only for the brackets that actually carry the class it names.
    hud_cfg_path = os.path.join(MOD, "src", "main", "resources-26x",
                                   "cubeon-client-hud.mixins.json")
    ok(os.path.isfile(hud_cfg_path), "the 26.x HUD's own mixin config is shipped")
    if os.path.isfile(hud_cfg_path):
        hud_cfg = load(hud_cfg_path)
        ok(hud_cfg.get("package") == "com.cubeon.client.hud.mixin",
           "it names the HUD's mixin package")
        ok(hud_cfg.get("required") is False
           and hud_cfg.get("injectors", {}).get("defaultRequire") == 0,
           "and it is fail-soft too: a moved packet hook costs the ping, not the game")
        ok(release is not None
           and int(hud_cfg.get("compatibilityLevel", "JAVA_0").split("_")[1])
           >= int(release.group(1)),
           "its compatibilityLevel is not below the jar's own bytecode")
    ok("mixins_extra" in gradle and "cubeon-client-hud.mixins.json" in gradle,
       "the build lists that config only via the templated mixins array")
    ok("resources-26x" in gradle,
       "and ships the folder holding it only for the brackets that need it")

    # The dynamic crosshair was REMOVED on 2026-10-24 (the player asked for it
    # after it misbehaved in game). It must be gone rather than disabled: a
    # leftover config in fabric.mod.json would name a class that no longer
    # exists, which Fabric reports as a startup warning.
    ok(not os.path.isfile(os.path.join(MOD, "src", "main", "resources",
                                       "cubeon-client-crosshair.mixins.json")),
       "the removed dynamic crosshair's mixin config is gone")
    ok("cubeon-client-crosshair.mixins.json" not in fabric_json,
       "and fabric.mod.json no longer lists it")
    ok(not os.path.isfile(os.path.join(MOD, "src", "main", "java", "com", "cubeon",
                                       "client", "hud", "CrosshairScale.java")),
       "nor does the shared tree still carry CrosshairScale")

    # Source, config and resources must all drop the removed effects.
    pattern = re.compile(
        r"temporalMotionBlur|temporalBlurStrength|TemporalBlur|motion_plus|motion_blur_plus|(?<![A-Za-z])motion_blur|(?<![A-Za-z])MotionBlur|dynamic[_-]?crosshair|crosshair(?:scale|mixin)|renderTargetHighlight", re.I)
    leftovers = []
    for path in Path(MOD, "src", "main").rglob("*"):
        if path.suffix not in {".java", ".json", ".fsh"}:
            continue
        if pattern.search(path.name) or pattern.search(path.read_text(encoding="utf-8")):
            leftovers.append(str(path.relative_to(MOD)))
    ok(not leftovers, f"removed game effects are absent from all source/resources ({leftovers})")
    if os.path.isfile(hud_cfg_path):
        ok(hud_cfg.get("client") == ["ClientPacketListenerMixin", "EnemyHealthGameRendererAccessor"],
           "the 26.x HUD config registers ping and native health projection hooks")


def test_removed_effect_guard():
    section("jar verification rejects removed effects, including stale config fields")
    with tempfile.TemporaryDirectory() as directory:
        path = os.path.join(directory, "probe.jar")

        def write(extra):
            entries = dict.fromkeys(REQUIRED_ENTRIES, b"fixture")
            entries[STARTUP_LOGO_PIXELS] = startup_logo_pixels()
            entries["fabric.mod.json"] = json.dumps({"depends": {"minecraft": "*"},
                "mixins": ["cubeon-client.mixins.json", "cubeon-client.freelook.mixins.json", "cubeon-client.camera-blur.mixins.json"]}).encode()
            entries["cubeon-client.mixins.json"] = Path(MOD, "src/main/resources/cubeon-client.mixins.json").read_bytes()
            entries["cubeon-client.camera-blur.mixins.json"] = json.dumps({
                "required": False, "package": "com.cubeon.client.hud.blur.mixin",
                "client": ["CameraBlurMixin", "CameraBlurReloadMixin"],
                "injectors": {"defaultRequire": 0}}).encode()
            entries["cubeon-client.freelook.mixins.json"] = json.dumps({
                "package": "com.cubeon.client.mixin",
                "client": ["FreelookCameraMixin", "FreelookScrollMixin"]}).encode()
            entries["assets/cubeon-client/lang/en_us.json"] = json.dumps({
                "key.cubeon-client.freelook": "Hold to Freelook",
                "cubeonclient.hud.wing_depth": "3D wings",
                "cubeonclient.hud.full_bright": "Full Bright",
                "cubeonclient.hud.camera_blur": "Camera motion blur",
                "cubeonclient.hud.blur_intensity": "Blur intensity",
                "cubeonclient.hud.blur_intensity_hint": "Click to increase intensity",
                "key.cubeon-client.wing_flare": "Dragon Wing Flare"}).encode()
            entries["com/cubeon/client/hud/CubeonHudKeybinds.class"] = b"wing_flare"
            entries["com/cubeon/client/hud/CubeonHudConfig.class"] = b"wingDepth fullBright cameraMotionBlur cameraBlurIntensity"
            entries["assets/cubeon-client/cosmetics/catalog.json"] = Path(MOD, "src/main/resources/assets/cubeon-client/cosmetics/catalog.json").read_bytes()
            for name in VERIFIED_COSMETIC_TEXTURES:
                entries["assets/cubeon-client/textures/cosmetics/" + name] = Path(MOD, "src/main/resources/assets/cubeon-client/textures/cosmetics", name).read_bytes()
            for entry in ("assets/cubeon-client/icon.png", "assets/cubeon-client/font/cubeon_client.json",
                          "assets/cubeon-client/textures/font/cubeon_client.png",
                          "assets/cubeon-client/textures/gui/startup-logo.png"):
                entries[entry] = Path(MOD, "src/main/resources", entry).read_bytes()
            entries.update(extra)
            with zipfile.ZipFile(path, "w") as jar:
                for name, data in entries.items():
                    jar.writestr(name, data)

        write({"com/cubeon/client/hud/CubeonHud.class": b"crosshairTarget"})
        ok(verify(path) is None, "normal vanilla crosshair references remain valid")
        write({"cubeon-client.camera-blur.mixins.json": json.dumps({
            "required": False, "package": "com.cubeon.client.hud.blur",
            "client": ["CameraBlurMixin", "CameraBlurReloadMixin"],
            "injectors": {"defaultRequire": 0}}).encode()})
        error = verify(path)
        ok(error is not None and "camera blur" in error.lower(),
           "verification rejects a Mixin package that would reserve the ordinary blur renderer")
        for entry, data, why in (
            ("com/cubeon/client/hud/CubeonHudKeybinds.class", b"old_bindings", "key binding"),
            ("assets/cubeon-client/cosmetics/catalog.json", b"{}", "catalogue is stale"),
            ("assets/cubeon-client/textures/cosmetics/back_ember_wings.png", b"old_texture", "texture is missing or stale"),
            ("assets/cubeon-client/textures/cosmetics/back_ember_wings_small.png", b"old_texture", "texture is missing or stale"),
            ("assets/cubeon-client/textures/cosmetics/back_ember_wings_flat.png", b"old_texture", "texture is missing or stale"),
            ("assets/cubeon-client/textures/cosmetics/aura_math.png", b"old_texture", "texture is missing or stale"),
            ("com/cubeon/client/hud/CubeonHudConfig.class", b"old_config", "3D wing setting is missing"),
        ):
            write({entry: data})
            error = verify(path)
            ok(error is not None and why in error, f"verification rejects stale client archive entry {entry}")
        cases = (
            ("com/cubeon/client/mixin/CustomReticleMixin.class", b"fixture"),
            ("com/cubeon/client/hud/ExtraHud$MapRun.class", b"fixture"),
            ("com/cubeon/client/hud/CubeonHudConfig.class", b"customReticle"),
            ("assets/cubeon-client/lang/en_us.json", b'{"cubeonclient.hud.minimap":"Minimap"}'),
            ("com/cubeon/client/hud/MotionBlur.class", b"fixture"),
            ("assets/cubeon-client/post_effect/motion_blur_low.json", b"{}"),
            ("assets/cubeon-client/shaders/post/motion_blur.fsh", b"fixture"),
            ("com/cubeon/client/hud/CrosshairScale.class", b"fixture"),
            ("com/cubeon/client/hud/mixin/CrosshairMixin.class", b"fixture"),
            ("com/cubeon/client/hud/CubeonHudConfig.class", b"motionBlurStrength"),
            ("com/cubeon/client/hud/CubeonHudConfig.class", b"dynamicCrosshair"),
            ("com/cubeon/client/hud/CubeonHud.class", b"renderTargetHighlight"),
            ("cubeon-client-hud.mixins.json", b'{"client":["MotionBlurMixin"]}'),
            ("fabric.mod.json", b'{"depends":{"minecraft":"*"},"mixins":["cubeon-client-crosshair.mixins.json"]}'),
        )
        for name, data in cases:
            write({name: data})
            error = verify(path)
            ok(error is not None and "removed game effects" in error,
               f"verification rejects {name}: {data!r}")


def test_mouse_buttons():
    section("per-bracket mouse-button convention")
    # 26.3 moved MC's input backend from GLFW to SDL. GLFW numbers the mouse
    # buttons from 0 (left=0) but SDL from 1 (SDL_BUTTON_LEFT=1). The drag
    # editor grabs on the LEFT button, so the 26.3 copy must check 1 while the
    # GLFW copies keep 0. Getting this wrong fails SILENTLY - the click never
    # starts a drag and nothing can be moved - which is exactly the reported
    # "can't move the widgets in Cubeon Client 26.3". Vanilla's own
    # ContainerEventHandler now drags on button() == 1, corroborating SDL.
    root = os.path.join(MOD, "src", "main")

    def grab_button(overlay):
        path = os.path.join(root, overlay, "com", "cubeon", "client", "hud", "screen",
                            "MoveOverlayScreen.java")
        if not os.path.isfile(path):
            return None
        with open(path, encoding="utf-8") as fh:
            # old brackets name the param plainly (`button == 0`); 1.21.9+ call
            # the event's accessor (`click/event.button() == 0`).
            m = re.search(r"(?:\.button\(\)|\bbutton)\s*==\s*(\d+)", fh.read())
        return m.group(1) if m else None

    ok(grab_button("java-overlay-hud-26.3") == "1",
       "the 26.3 (SDL) drag editor grabs on mouse button 1")
    for glfw in ("java-overlay-hud-26.1", "java-overlay-hud-26.2",
                 "java-overlay-hud-1.21.9", "java-overlay-hud-1.20",
                 "java-overlay-hud-1.20.1", "java-overlay-hud-1.20.2"):
        ok(grab_button(glfw) == "0",
           f"the {glfw} (GLFW) drag editor still grabs on mouse button 0")


def test_emote_model_overlays(matrix):
    section("emote model positions follow each Minecraft API era")
    parse = parse_mc_version
    for bracket in matrix["brackets"]:
        version = parse(bracket["compile_against"])
        era = ("mojang" if bracket["mappings"] == "none" else
               "origin" if version >= (1, 21, 5) else
               "state" if version >= (1, 21, 2) else "entity")
        overlays = [entry for entry in bracket["overlays"] if entry.startswith("cubeon-emote-")]
        ok(overlays == ["cubeon-emote-" + era],
           f"{bracket['key']}: one emote model overlay with the correct position fields ({era})")


def test_freelook(matrix):
    section("freelook camera and input overlays")
    for bracket in matrix["brackets"]:
        actual = [o for o in bracket["overlays"] if o.startswith("freelook-")]
        if bracket["mappings"] == "none":
            expected = ["freelook-mojang"]
        else:
            precision = "double" if parse_mc_version(bracket["key"]) < (1, 21, 0) else "float"
            expected = ["freelook-yarn", "freelook-camera-" + precision]
        ok(actual == expected, f"{bracket['key']}: orbit/collision/input match the native API")
    for era in ("yarn", "mojang"):
        config = load(os.path.join(MOD, "src/main/resources-overlay-freelook-" + era,
                                   "cubeon-client.freelook.mixins.json"))
        expected = ["FreelookCameraMixin", "FreelookScrollMixin"]
        if era == "mojang":
            expected.append("FreelookLookMixin")
        ok(config["client"] == expected, f"{era}: registers every freelook hook")


def test_zoom():
    """Hold-to-zoom: native FOV paths and a single mouse-look redirect."""
    section("hold-to-zoom wiring")
    matrix = load(os.path.join(MOD, "brackets.json"))
    buckets = {b["key"]: [o for o in b["overlays"]
                          if str(o).startswith("zoom-")]
               for b in matrix["brackets"]}
    yarn = [b for b in matrix["brackets"] if b["mappings"] == "yarn"]
    mojang = [b for b in matrix["brackets"] if b["mappings"] != "yarn"]
    ok(all(len(buckets[b["key"]]) == 1 for b in yarn),
       "every Yarn bracket carries exactly one zoom overlay")
    ok(all(buckets[b["key"]] == (["zoom-26.3"] if b["key"] in ("26.3", "26.4") else []) for b in mojang),
       "26.3 and 26.4 zoom use Camera.calculateFov")

    # GameRenderer.getFov returns a double up to 1.21.1 and a float from
    # 1.21.2. A jar with the wrong copy compiles (the names match) and then
    # fails to apply the mixin at startup, which is why the split is checked
    # by version here instead of trusted.
    parse = parse_mc_version
    wrong = []
    for b in yarn:
        expected = ("zoom-double"
                    if parse(b["compile_against"]) < parse("1.21.2")
                    else "zoom-float")
        if buckets[b["key"]] != [expected]:
            wrong.append((b["key"], buckets[b["key"]], expected))
    ok(not wrong, f"each zoom overlay matches getFov's return type ({wrong})")

    for overlay in ("zoom-double", "zoom-float"):
        base = os.path.join(MOD, "src", "main", f"java-overlay-{overlay}",
                            "com", "cubeon", "client", "mixin")
        ok(os.path.isfile(os.path.join(base, "ZoomMixin.java"))
           and os.path.isfile(os.path.join(base, "ZoomScrollMixin.java"))
           and os.path.isfile(os.path.join(base, "ZoomLookMixin.java")),
           f"{overlay} ships FOV, scroll and look hooks")

    shared = os.path.join(MOD, "src", "main", "java", "com", "cubeon", "client",
                          "hud", "Zoom.java")
    ok(os.path.isfile(shared), "the smoothed zoom state is in the shared tree")
    shared_src = open(shared, encoding="utf-8").read()
    ok("CubeonHudConfig" in shared_src and "net.minecraft" not in shared_src,
       "and it stays Minecraft-free, so the shared tree still compiles alone")

    cfg_path = os.path.join(MOD, "src", "main", "resources",
                            "cubeon-client.zoom.mixins.json")
    ok(os.path.isfile(cfg_path), "the zoom mixin config is shipped")
    if os.path.isfile(cfg_path):
        cfg = json.loads(open(cfg_path, encoding="utf-8").read().replace("${zoom_look_mixin}", ",\n    \"ZoomLookMixin\""))
        ok(set(cfg.get("client", [])) == {"ZoomMixin", "ZoomScrollMixin", "ZoomLookMixin"},
           "it registers FOV, scroll and smoothed-look mixins")
        ok(cfg.get("required") is False
           and cfg.get("injectors", {}).get("defaultRequire") == 0,
           "and it is fail-soft: a mismatch costs the zoom, not the game")
        ok(cfg.get("compatibilityLevel") == "JAVA_17",
           "its compatibilityLevel matches the jar's bytecode")

        gradle = open(os.path.join(MOD, "build.gradle"), encoding="utf-8").read()
        ok("zoom_mixins" in gradle and "cubeon-client.zoom.mixins.json" in gradle,
           "build.gradle lists that config only via the templated mixins array")
        fabric = open(os.path.join(MOD, "src", "main", "resources",
                                   "fabric.mod.json"), encoding="utf-8").read()
        ok("${zoom_mixins}" in fabric, "fabric.mod.json asks the build for it")

        dbl = open(os.path.join(MOD, "src", "main", "java-overlay-zoom-double",
                                "com", "cubeon", "client", "mixin", "ZoomMixin.java"),
                   encoding="utf-8").read()
        flt = open(os.path.join(MOD, "src", "main", "java-overlay-zoom-float",
                                "com", "cubeon", "client", "mixin", "ZoomMixin.java"),
                   encoding="utf-8").read()
        ok("CallbackInfoReturnable<Double>" in dbl and "getReturnValueD" in dbl,
           "the 1.20-1.21.1 copy reads and writes a double")
        ok("CallbackInfoReturnable<Float>" in flt and "getReturnValueF" in flt,
           "the 1.21.2+ copy reads and writes a float")


def main():
    matrix = test_table()
    test_version_parsing()
    test_selection(matrix)
    test_resources(matrix)
    test_removed_effect_guard()
    test_mouse_buttons()
    test_emote_model_overlays(matrix)
    test_freelook(matrix)
    test_zoom()
    print()
    print(f"{passed} passed, {failed} failed")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
