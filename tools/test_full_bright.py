"""Exercise production Full Bright hooks; --targets checks every cached game API."""
import argparse
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / 'mod/src/main'
MIXIN = next(Path.home().glob('.gradle/caches/modules-2/files-2.1/net.fabricmc/sponge-mixin/*/*/*.jar'), None)
JOML = next(Path.home().glob('.gradle/caches/modules-2/files-2.1/org.joml/joml/*/*/joml-*.jar'), None)

HARNESS = r'''
package probe;
import com.cubeon.client.hud.CubeonHudConfig;
import com.cubeon.client.hud.FullBright;
import com.cubeon.client.mixin.FullBrightLightmapMixin;
import com.cubeon.client.mixin.FullBrightOptionMixin;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.lang.reflect.*;

public class Probe {
    static void check(boolean ok, String why) { if(!ok) throw new AssertionError(why); }
    static double value(Object option, double vanilla) throws Exception {
        Method hook = FullBrightOptionMixin.class.getDeclaredMethod("cubeon$gamma", CallbackInfoReturnable.class);
        hook.setAccessible(true);
        CallbackInfoReturnable<Double> result = new CallbackInfoReturnable<>("get", true, vanilla);
        hook.invoke(option, result);
        return result.getReturnValue();
    }
    static void lightmap(Object owner, String method, Object state) throws Exception {
        for(Method hook:FullBrightLightmapMixin.class.getDeclaredMethods()) {
            if(!hook.getName().equals(method)) continue;
            hook.setAccessible(true);
            CallbackInfo result = new CallbackInfo("update", false);
            if(state == null) hook.invoke(owner, 0f, result); else hook.invoke(owner, state, 0f, result);
            return;
        }
        throw new AssertionError("Missing lightmap hook " + method);
    }
    public static void main(String[] args) throws Exception {
        CubeonHudConfig config = CubeonHudConfig.get();
        CLIENT client = new CLIENT(); CLIENT.instance = client;
        Object gamma = client.options.GET_GAMMA(); Object darkness = client.options.GET_DARKNESS();
        Object unrelated = new OPTION<>();
        check(value(gamma, .25) == .25, "Off preserves brightness");
        config.fullBright = true;
        check(value(gamma, .25) == .25, "Enabled preserves brightness outside lightmap work");
        FullBright.beginLightmap();
        check(value(gamma, .25) == FullBright.GAMMA, "Lightmap receives full brightness");
        check(value(darkness, 1) == 0, "Darkness cannot black out Full Bright");
        check(value(unrelated, .75) == .75, "Unrelated options retain their values");
        CLIENT.instance = null;
        check(value(gamma, .25) == .25, "Uninitialized client is safe");
        CLIENT.instance = client; client.options = null;
        check(value(gamma, .25) == .25, "Uninitialized options are safe");
        client.options = new OPTIONS(); gamma = client.options.GET_GAMMA();
        FullBright.beginLightmap(); FullBright.endLightmap();
        check(value(gamma, .25) == FullBright.GAMMA, "Nested work keeps its outer scope");
        final double[] otherThread = {0};
        Thread worker = new Thread(() -> otherThread[0] = FullBright.gamma(.25));
        worker.start(); worker.join();
        check(otherThread[0] == .25, "Worker reads never inherit rendering overrides");
        FullBright.endLightmap();
        check(value(gamma, .25) == .25 && FullBright.darkness(1) == 1, "Scope exit restores both options");
        LIGHTMAP owner = new LIGHTMAP();
        Field dirty = FullBrightLightmapMixin.class.getDeclaredField("DIRTY"); dirty.setAccessible(true);
        // CACHE_AND_PIXELS
        check(!FullBright.isActive(), "Every completed lightmap releases its scope");
        System.out.println("Full Bright: option isolation, darkness, startup, nesting, threads and both cache edges passed.");
    }
}
'''


@unittest.skipUnless(shutil.which('javac') and shutil.which('java') and MIXIN and JOML, 'JDK and cached Mixin/JOML required')
class FullBrightTests(unittest.TestCase):
    def test_production_lighting_hooks(self):
        for native in (False, True):
            with self.subTest(native=native), tempfile.TemporaryDirectory(prefix='cubeon-full-bright-') as temporary:
                folder = Path(temporary)
                client = 'net.minecraft.client.Minecraft' if native else 'net.minecraft.client.MinecraftClient'
                options = 'net.minecraft.client.Options' if native else 'net.minecraft.client.option.GameOptions'
                option = 'net.minecraft.client.OptionInstance' if native else 'net.minecraft.client.option.SimpleOption'
                owner = ('net.minecraft.client.renderer.LightmapRenderStateExtractor' if native
                         else 'net.minecraft.client.render.LightmapTextureManager')
                gamma, darkness = ('gamma', 'darknessEffectScale') if native else ('getGamma', 'getDarknessEffectScale')
                cache_test = r'''
        config.fullBright = true; dirty.setBoolean(owner, false);
        lightmap(owner, "cubeon$begin", null);
        check(dirty.getBoolean(owner), "Enable rebuilds even when vanilla cached the lightmap");
        lightmap(owner, "cubeon$end", null);
        dirty.setBoolean(owner, false); lightmap(owner, "cubeon$begin", null);
        check(!dirty.getBoolean(owner), "Unchanged setting respects the vanilla cache");
        lightmap(owner, "cubeon$end", null);
        config.fullBright = false; dirty.setBoolean(owner, false);
        lightmap(owner, "cubeon$begin", null);
        check(dirty.getBoolean(owner), "Disable rebuilds to restore vanilla lighting");
        lightmap(owner, "cubeon$end", null);
'''
                stubs = {
                    'com.cubeon.client.hud.CubeonHudConfig': 'public boolean fullBright; private static final CubeonHudConfig INSTANCE = new CubeonHudConfig(); public static CubeonHudConfig get() { return INSTANCE; }',
                    client: f'public static {client} instance; public {options} options = new {options}(); public static {client} getInstance() {{ return instance; }}',
                    options: f'private final {option}<Double> gamma = new {option}<>(), darkness = new {option}<>(); public {option}<Double> {gamma}() {{ return gamma; }} public {option}<Double> {darkness}() {{ return darkness; }}',
                    option: 'extends com.cubeon.client.mixin.FullBrightOptionMixin<T>',
                    owner: 'extends com.cubeon.client.mixin.FullBrightLightmapMixin',
                }
                if native:
                    stubs[owner] += ' { public static final org.joml.Vector3fc WHITE = new org.joml.Vector3f(1,1,1); }'
                    stubs['net.minecraft.client.renderer.state.LightmapRenderState'] = 'public boolean needsUpdate; public org.joml.Vector3fc ambientColor; public float brightness, darknessEffectScale, bossOverlayWorldDarkening;'
                    cache_test = r'''
        var state = new net.minecraft.client.renderer.state.LightmapRenderState();
        config.fullBright = true; dirty.setBoolean(owner, false);
        lightmap(owner, "cubeon$begin", state);
        check(dirty.getBoolean(owner), "Enable invalidates extracted-state cache");
        state.needsUpdate = dirty.getBoolean(owner);
        state.ambientColor = new org.joml.Vector3f(0,0,0);
        state.brightness = .25f; state.darknessEffectScale = 1; state.bossOverlayWorldDarkening = 1;
        lightmap(owner, "cubeon$end", state);
        check(state.ambientColor.x() == 1 && state.ambientColor.y() == 1 && state.ambientColor.z() == 1,
                "Completely dark dimensions receive neutral full lighting");
        check(state.darknessEffectScale == 0 && state.bossOverlayWorldDarkening == 0 && state.brightness == 0,
                "No black multiplication or gamma extrapolation in the GPU state");
        dirty.setBoolean(owner, false); state.needsUpdate = false;
        lightmap(owner, "cubeon$begin", state);
        check(!dirty.getBoolean(owner), "Unchanged setting respects extracted-state cache");
        lightmap(owner, "cubeon$end", state);
        config.fullBright = false; dirty.setBoolean(owner, false);
        lightmap(owner, "cubeon$begin", state);
        check(dirty.getBoolean(owner), "Disable re-extracts vanilla lighting");
        state.needsUpdate = true; state.ambientColor = new org.joml.Vector3f(.02f,.03f,.04f);
        state.brightness = .25f; state.darknessEffectScale = .5f; state.bossOverlayWorldDarkening = .75f;
        lightmap(owner, "cubeon$end", state);
        check(state.ambientColor.x() == .02f && state.brightness == .25f
                && state.darknessEffectScale == .5f && state.bossOverlayWorldDarkening == .75f,
                "Disable preserves the newly extracted vanilla values exactly");
'''
                for name, body in stubs.items():
                    path = folder / (name.replace('.', '/') + '.java'); path.parent.mkdir(parents=True, exist_ok=True)
                    package, short = name.rsplit('.', 1)
                    suffix = '<T>' if name == option else ''
                    declaration = body if body.startswith('extends ') else '{ ' + body + ' }'
                    if declaration.startswith('extends ') and not declaration.endswith('}'):
                        declaration += ' { }'
                    path.write_text(f'package {package}; public class {short}{suffix} {declaration}')
                probe = HARNESS.replace('// CACHE_AND_PIXELS', cache_test)
                for before, after in (('CLIENT', client), ('OPTIONS', options), ('OPTION', option),
                                      ('LIGHTMAP', owner), ('GET_GAMMA', gamma), ('GET_DARKNESS', darkness),
                                      ('DIRTY', 'needsUpdate' if native else 'dirty')):
                    probe = re.sub(r'\b' + before + r'\b', after, probe)
                source = folder / 'Probe.java'; source.write_text(probe)
                production = MAIN / ('java-overlay-api-mojang' if native else 'java-overlay-api-yarn') / 'com/cubeon/client/mixin'
                sources = [*folder.rglob('*.java'), MAIN / 'java/com/cubeon/client/hud/FullBright.java',
                           production / 'FullBrightLightmapMixin.java', production / 'FullBrightOptionMixin.java']
                cp = os.pathsep.join(map(str, (MIXIN, JOML)))
                run = subprocess.run(['javac', '-proc:none', '--release', '17', '-cp', cp, '-d', str(folder), *map(str, sources)], capture_output=True, text=True, timeout=60)
                self.assertEqual(run.returncode, 0, run.stdout + run.stderr)
                run = subprocess.run(['java', '-cp', str(folder) + os.pathsep + cp, 'probe.Probe'], capture_output=True, text=True, timeout=60)
                self.assertEqual(run.returncode, 0, run.stdout + run.stderr)
                print(('Mojang' if native else 'Yarn') + ': ' + run.stdout.strip())


def audit_targets():
    cache = ROOT / 'mod/.gradle/loom-cache/minecraftMaven/net/minecraft'
    games = list(cache.glob('*/*/*.jar'))
    for bracket in json.loads((ROOT / 'mod/brackets.json').read_text())['brackets']:
        version = bracket['compile_against']; native = bracket['mappings'] == 'none'
        game = next(p for p in games if p.parent.name.split('-net.fabricmc')[0] == version and 'minecraft-merged' in p.name)
        owner = 'net.minecraft.client.renderer.LightmapRenderStateExtractor' if native else 'net.minecraft.client.render.LightmapTextureManager'
        bytecode = subprocess.check_output(['javap', '-p', '-c', '-classpath', str(game), owner], text=True, timeout=30)
        assert ('private boolean needsUpdate;' if native else 'private boolean dirty;') in bytecode, version
        assert ('extract(net.minecraft.client.renderer.state.LightmapRenderState, float);' if native else 'update(float);') in bytecode, version
        assert ('OptionInstance.get:()Ljava/lang/Object;' if native else 'SimpleOption.getValue:()Ljava/lang/Object;') in bytecode, version
        assert ('Options.darknessEffectScale:' if native else 'GameOptions.getDarknessEffectScale:') in bytecode, version
        if native:
            fields = subprocess.check_output(['javap', '-p', '-classpath', str(game), 'net.minecraft.client.renderer.state.LightmapRenderState'], text=True, timeout=30)
            for name in ('ambientColor', 'brightness', 'darknessEffectScale', 'bossOverlayWorldDarkening'):
                assert name + ';' in fields, (version, name)
            assert 'public static final org.joml.Vector3fc WHITE;' in bytecode, version
        print(version + ': exact Full Bright targets and lighting state passed.', flush=True)


def audit_jars():
    for bracket in json.loads((ROOT / 'mod/brackets.json').read_text())['brackets']:
        version = bracket['key']
        game = ROOT / 'dist/jars' / f'cubeon-client-1.0.0+mc{version}.jar'
        with zipfile.ZipFile(game) as jar:
            option = jar.read('com/cubeon/client/mixin/FullBrightOptionMixin.class')
            lightmap = jar.read('com/cubeon/client/mixin/FullBrightLightmapMixin.class')
            assert b'isActive' in option and b'darkness' in option, (version, 'stale option hooks')
            assert b'cubeon$fullBright' in lightmap, (version, 'missing cache invalidation')
            if bracket['mappings'] == 'none':
                for field in (b'ambientColor', b'darknessEffectScale', b'bossOverlayWorldDarkening'):
                    assert field in lightmap, (version, 'missing full-light render state')
        constants = subprocess.check_output(['javap', '-p', '-constants', '-classpath', str(game), 'com.cubeon.client.hud.CubeonHud'], text=True, timeout=30)
        assert 'MOUSE_BUTTON_WIDTH = 31;' in constants, (version, 'stale mouse button layout')
        print(version + ': packaged lighting fixes and aligned mouse-button width passed.', flush=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--targets', action='store_true', help='requires all 24 mapped game JARs cached by Loom')
    parser.add_argument('--jars', action='store_true', help='verify fixes in all 24 bundled client JARs')
    args, remaining = parser.parse_known_args()
    if args.targets:
        audit_targets()
    if args.jars:
        audit_jars()
    unittest.main(argv=[__file__, *remaining])
