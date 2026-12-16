"""Native 1.21.11 glyph regression and visible menu captures in an isolated game.

Requires cached 1.21.11/Fabric, JDK25, Java21+, Xvfb and Fabric API.
--mods-dir copies an existing set of optimization mods without changing it.
"""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[3]
sys.path[:0] = [str(ROOT), str(ROOT / 'tools')]
import test_cosmetic_store_native as native
from PIL import Image, ImageChops, ImageStat
from cubeon import storage

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--client', type=Path)
parser.add_argument('--mods-dir', type=Path)
parser.add_argument('--world', type=Path, help='Copy an isolated world and capture blur off/on and a changed camera')
parser.add_argument('--java', type=Path, default=Path('/usr/lib/jvm/java-21-openjdk/bin/java'))
parser.add_argument('--output', type=Path, default=ROOT / 'build/client-text-fix/regression')
args = parser.parse_args()
version = json.loads((ROOT / 'mod/brackets.json').read_text())['client_v2']['full_ports']['1.21.11']
client = (args.client or ROOT / 'cubeon-client-v2/build/libs' / f'cubeon-client-{version}+mc1.21.11.jar').resolve()
dev = ROOT / 'cubeon-client-v2/build/devlibs' / client.name.replace('.jar', '-dev.jar')
output = args.output.resolve()
output.mkdir(parents=True, exist_ok=True)
cache = Path.home() / '.gradle/caches/modules-2/files-2.1'
mapping = Path.home() / '.gradle/caches/fabric-loom/1.21.11/loom.mappings.1_21_11.layered+hash.2198-v2/mappings.tiny'
game = Path.home() / '.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged/1.21.11-loom.mappings.1_21_11.layered+hash.2198-v2/minecraft-merged-1.21.11-loom.mappings.1_21_11.layered+hash.2198-v2.jar'
loader = next((native.RUNTIME / 'versions').glob('fabric-loader-*-1.21.11')).name
mods = args.mods_dir or Path(storage.game_dir(loader)) / 'mods'
api = list(mods.glob('fabric-api-*.jar'))
assert api, 'Supply --mods-dir with Fabric API for 1.21.11'

with tempfile.TemporaryDirectory(prefix='cubeon-text-native-') as temporary:
    work = Path(temporary)
    classes = work / 'classes'
    classes.mkdir()
    libraries = list((native.RUNTIME / 'libraries').rglob('*.jar'))
    classpath = os.pathsep.join(map(str, [game, dev, *libraries]))
    subprocess.run([str(native.JAVA / 'javac'), '-proc:none', '--release', '21', '-cp', classpath,
                    '-d', str(classes), str(Path(__file__).with_name('TextProbe.java'))], check=True, timeout=60)
    named = work / 'probe-named.jar'
    with zipfile.ZipFile(named, 'w') as jar:
        for file in classes.rglob('*.class'):
            jar.write(file, file.relative_to(classes).as_posix())
        jar.writestr('fabric.mod.json', json.dumps(dict(schemaVersion=1, id='text_probe', version='1',
                     environment='client', entrypoints={'client': ['probe.TextProbe']})))
    remapper = next((cache / 'net.fabricmc/tiny-remapper').glob('0.15.0/*/*.jar'))
    classpath = os.pathsep.join(map(str, [remapper, *list((cache / 'org.ow2.asm').rglob('*.jar')),
                                             *list((cache / 'net.fabricmc/mapping-io').rglob('*.jar'))]))
    probe = work / 'probe.jar'
    subprocess.run([str(native.JAVA / 'java'), '-cp', classpath, 'net.fabricmc.tinyremapper.Main',
                    str(named), str(probe), str(mapping), 'named', 'intermediary', str(game), str(dev)],
                   check=True, timeout=60)
    (work / 'mods').mkdir()
    artifacts = [client, probe, *(mods.glob('*.jar') if args.mods_dir else api)]
    for artifact in artifacts:
        if artifact not in (client, probe) and artifact.name.startswith(('cubeon-client-', 'cubeon-friends-')):
            continue
        shutil.copyfile(artifact, work / 'mods' / artifact.name)
    (work / 'options.txt').write_text('maxFps:30\nenableVsync:false\nonboardAccessibility:false\nguiScale:2\n')
    if args.world:
        shutil.copytree(args.world, work / 'saves/Background probe', ignore=shutil.ignore_patterns('session.lock'))
    command = native.get_minecraft_command(loader, str(native.RUNTIME), dict(username='TextProbe',
        uuid='5f5e020167373e67b59baa2682e55583', token='0', executablePath=str(args.java),
        gameDirectory=str(work), jvmArguments=['-Xmx1536M', '-Xms256M', '-XX:ActiveProcessorCount=4',
        f'-Dprobe.output={output}', f'-Duser.home={work}'], customResolution=True,
        resolutionWidth='1200', resolutionHeight='720'))
    command = native._normalize_inherited_client_jar(command, loader)
    if args.world:
        command.insert(1, '-Dprobe.world=true')
        command += ['--quickPlaySingleplayer', 'Background probe']
    display = subprocess.Popen(['Xvfb', '-displayfd', '1', '-screen', '0', '1280x800x24', '-nolisten', 'tcp'],
                               stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, text=True)
    try:
        number = display.stdout.readline().strip()
        assert number.isdigit(), 'Xvfb did not start'
        log = output / 'game.log'
        with log.open('w') as stream:
            process = subprocess.Popen(command, cwd=work, stdout=stream, stderr=subprocess.STDOUT,
                                       env={**os.environ, 'DISPLAY': ':' + number, 'WAYLAND_DISPLAY': ''})
            try:
                result = process.wait(timeout=180)
            except subprocess.TimeoutExpired:
                process.terminate()
                process.wait(timeout=15)
                raise
        text = log.read_text()
        assert result == 0 and 'CUBEON_TEXT_PASS' in text and 'CUBEON_TEXT_FAIL' not in text, log
        counts = {}
        if args.world:
            # Inspect the scene outside the UI, so text cannot make a broken
            # flat-color blur pass look like a valid live background.
            captures = {}
            for capture in ('menu-clear', 'menu-blur', 'menu-turned'):
                with Image.open(output / (capture + '.png')).convert('RGB') as image:
                    scene = image.crop((5, 90, 48, 600)).convert('L')
                    edges = ImageChops.difference(scene.crop((0, 0, scene.width - 1, scene.height)),
                                                 scene.crop((1, 0, scene.width, scene.height)))
                    counts[capture] = dict(variation=ImageStat.Stat(scene).stddev[0],
                                           edge=ImageStat.Stat(edges).mean[0])
                    captures[capture] = scene
            assert counts['menu-blur']['variation'] > 5, f'Blur flattened the world: {counts}'
            assert counts['menu-blur']['edge'] < counts['menu-clear']['edge'] * .8, f'Blur did not soften the scene: {counts}'
            changed = ImageStat.Stat(ImageChops.difference(captures['menu-blur'], captures['menu-turned'])).mean[0]
            assert changed > 5, f'Blurred background did not follow the camera: {changed}'
            counts['camera-change'] = changed
        for capture in (() if args.world else ('title', 'reloaded')):
            with Image.open(output / (capture + '.png')).convert('RGB') as image:
                counts[capture] = sum(min(pixel) > 190 and max(pixel) - min(pixel) < 35
                    for pixel in image.crop((530, 284, 670, 307)).get_flattened_data())
            assert counts[capture] > 150, f'Missing visible Singleplayer label: {capture}: {counts[capture]}'
        (output / 'text-pixel-checks.json').write_text(json.dumps(counts, indent=2) + '\n')
        print('PASS ' + ('native glyphs, translucent world menu, live blur off/on and camera change' if args.world
                          else 'native and cached glyphs, visible labels, Cubeon UI, options and resource reload') + ':', output)
    finally:
        display.terminate()
        display.wait(timeout=10)
