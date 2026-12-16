"""Verify dark → Full Bright → restored lighting in isolated cached Fabric games.

Run on an isolated Xvfb display with the pinned Python environment. Defaults to
1.21.1, 1.21.11 and 26.3; their installed runtimes, Fabric API and saved New World
fixtures are required. Worlds and configuration are copied to temporary folders.
"""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import time
import zipfile

from minecraft_launcher_lib.command import get_minecraft_command
from PIL import ImageGrab, ImageStat
from test_live_cape_native import GAME, RUNTIME, JAVA, ROOT

OUT = ROOT / 'archive/ui-captures/full-bright'
PROBE = r'''
package probe;
import com.cubeon.client.Json;
import com.cubeon.client.hud.CubeonHudConfig;
import com.cubeon.client.hud.FullBright;
import net.fabricmc.api.ClientModInitializer;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Executor;

public class FullBrightProbe implements ClientModInitializer {
    Map<String,Object> names;
    int stage, ticks;
    double roomX, roomZ;
    volatile boolean roomReady;
    volatile Throwable failure;
    static Object call(Object owner,String method) throws Exception { return owner.getClass().getMethod(method).invoke(owner); }
    String name(String key) { return (String)names.get(key); }
    Object field(Object owner,String key) throws Exception { return owner.getClass().getField(name(key)).get(owner); }
    Object callNamed(Object owner,String key) throws Exception { return call(owner,name(key)); }
    boolean playing(Object client) throws Exception {
        return names.containsKey("gui") ? callNamed(field(client,"gui"),"screen")==null : field(client,"screen")==null;
    }
    double position(Object player,String key) throws Exception { return ((Number)callNamed(player,key)).doubleValue(); }
    void command(Object server,String text) throws Exception {
        Object commands=callNamed(server,"commands"), source=callNamed(server,"source");
        Class<?> sourceType=Class.forName(name("sourceType"));
        Object result=commands.getClass().getMethod(name("command"),sourceType,String.class).invoke(commands,source,text);
        if(text.startsWith("fill ") && result instanceof Number count && count.intValue()<=0)
            throw new AssertionError("Room construction failed: "+text);
    }
    public void onInitializeClient() {
        try {
            names=Json.parseObject(Files.readString(Path.of(System.getProperty("cubeon.probe.names"))));
            Class<?> ticks=Class.forName("net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents");
            Class<?> callback=Class.forName(ticks.getName()+"$EndTick");
            Object event=ticks.getField("END_CLIENT_TICK").get(null);
            Object listener=Proxy.newProxyInstance(callback.getClassLoader(),new Class[]{callback},(proxy,method,args)-> {
                if(method.getName().equals("onEndTick")) tick(args[0]); return null;
            });
            Class.forName("net.fabricmc.fabric.api.event.Event").getMethod("register",Object.class).invoke(event,listener);
        } catch(Exception error) { throw new RuntimeException(error); }
    }
    void tick(Object client) {
        if(stage==7) return;
        try {
            if(failure!=null) throw new AssertionError("Room fixture failed",failure);
            Object player=field(client,"player");
            if(player==null || !playing(client)) return;
            if(stage==0) {
                CubeonHudConfig config=CubeonHudConfig.get();
                config.fullBright=false; config.showKeys=true; config.keysX=.02f; config.keysY=.08f;
                config.keysScale=1f;
                int x=(int)Math.floor(position(player,"x")), z=(int)Math.floor(position(player,"z"));
                roomX=x+.5; roomZ=z+.5;
                Object server=callNamed(client,"server");
                ((Executor)server).execute(() -> {
                    try {
                        command(server,"fill "+(x-8)+" 80 "+(z-8)+" "+(x+8)+" 88 "+(z+8)+" minecraft:stone");
                        command(server,"fill "+(x-7)+" 81 "+(z-7)+" "+(x+7)+" 87 "+(z+7)+" minecraft:air");
                        command(server,"gamemode creative FullBrightProbe");
                        command(server,"tp FullBrightProbe "+roomX+" 81 "+roomZ+" 0 0");
                        roomReady=true;
                    } catch(Throwable error) { failure=error; }
                });
                stage=1; ticks=0;
            } else if(stage==1 && roomReady && Math.abs(position(player,"x")-roomX)<.1
                    && Math.abs(position(player,"y")-81)<.1 && Math.abs(position(player,"z")-roomZ)<.1 && ++ticks>=60) {
                unchanged(client); System.out.println("CUBEON_FULL_BRIGHT_STAGE dark"); stage=2; ticks=0;
            } else if(stage==2 && ++ticks>=80) {
                CubeonHudConfig.get().fullBright=true; stage=3; ticks=0;
            } else if(stage==3 && ++ticks>=60) {
                unchanged(client); System.out.println("CUBEON_FULL_BRIGHT_STAGE bright"); stage=4; ticks=0;
            } else if(stage==4 && ++ticks>=80) {
                CubeonHudConfig.get().fullBright=false; stage=5; ticks=0;
            } else if(stage==5 && ++ticks>=60) {
                unchanged(client); System.out.println("CUBEON_FULL_BRIGHT_STAGE restored"); stage=6; ticks=0;
            } else if(stage==6 && ++ticks>=80) {
                System.out.println("CUBEON_FULL_BRIGHT_NATIVE_PASS"); stage=7; callNamed(client,"stop");
            }
        } catch(Throwable error) {
            stage=7;
            failure=error; System.out.println("CUBEON_FULL_BRIGHT_NATIVE_FAIL "+error); error.printStackTrace();
            try { callNamed(client,"stop"); } catch(Exception stop) { throw new RuntimeException(stop); }
        }
    }
    void unchanged(Object client) throws Exception {
        if(FullBright.isActive()) throw new AssertionError("Lightmap scope escaped into game ticks");
        Object gamma=callNamed(field(client,"options"),"gamma");
        if(((Number)callNamed(gamma,"getValue")).doubleValue()!=.25) throw new AssertionError("Vanilla brightness was changed");
    }
}
'''


def names_for(version):
    if version.startswith('26.'):
        return dict(player='player', options='options', gui='gui', screen='screen',
                    x='getX', y='getY', z='getZ', server='getSingleplayerServer',
                    commands='getCommands', source='createCommandSourceStack',
                    command='performPrefixedCommand', sourceType='net.minecraft.commands.CommandSourceStack',
                    gamma='gamma', getValue='get', stop='stop')
    mapping = next((Path.home() / '.gradle/caches/fabric-loom' / version).glob('net.fabricmc.yarn*/mappings.tiny'))
    classes, methods, fields = {}, {}, {}
    owner = None
    for line in mapping.read_text().splitlines():
        columns = line.split('\t')
        if columns[0] == 'c':
            owner = columns[-1]; classes[owner] = columns[-2].replace('/', '.')
        elif len(columns) > 4 and columns[1] in ('m', 'f'):
            (methods if columns[1] == 'm' else fields)[owner, columns[-1]] = columns[-2]
    client = 'net/minecraft/client/MinecraftClient'
    return dict(player=fields[client, 'player'], options=fields[client, 'options'],
                screen=fields[client, 'currentScreen'],
                x=methods['net/minecraft/entity/Entity', 'getX'],
                y=methods['net/minecraft/entity/Entity', 'getY'],
                z=methods['net/minecraft/entity/Entity', 'getZ'],
                server=methods[client, 'getServer'],
                commands=methods['net/minecraft/server/MinecraftServer', 'getCommandManager'],
                source=methods['net/minecraft/server/MinecraftServer', 'getCommandSource'],
                command=(methods.get(('net/minecraft/server/command/CommandManager', 'executeWithPrefix'))
                         or methods['net/minecraft/server/command/CommandManager', 'parseAndExecute']),
                sourceType=classes['net/minecraft/server/command/ServerCommandSource'],
                gamma=methods['net/minecraft/client/option/GameOptions', 'getGamma'],
                getValue=methods['net/minecraft/client/option/SimpleOption', 'getValue'],
                stop=methods[client, 'scheduleStop'])


def verify(version):
    profiles = GAME / 'instances' / f'{version}-Fabric'
    game = profiles / 'minecraft' if (profiles / 'minecraft').is_dir() else profiles
    loader = next((RUNTIME / 'versions').glob(f'fabric-loader-*-{version}')).name
    client = ROOT / 'dist/jars' / f'cubeon-client-1.0.0+mc{version}.jar'
    api = next((game / 'mods').glob('fabric-api-*.jar'))
    with tempfile.TemporaryDirectory(prefix=f'cubeon-full-bright-native-{version}-') as temporary:
        work = Path(temporary); mods = work / 'mods'; mods.mkdir()
        for artifact in (client, api):
            shutil.copyfile(artifact, mods / artifact.name)
        sodium = next((game / 'mods').glob('sodium-*.jar'), None)
        if sodium:
            shutil.copyfile(sodium, mods / sodium.name)
        shutil.copytree(game / 'saves/New World', work / 'saves/Lighting probe', ignore=shutil.ignore_patterns('session.lock'))
        source = work / 'FullBrightProbe.java'; source.write_text(PROBE)
        classes = work / 'classes'; classes.mkdir()
        cp = os.pathsep.join(map(str, [client, *sorted((RUNTIME / 'libraries/net/fabricmc/fabric-loader').rglob('*.jar'))]))
        subprocess.run([str(JAVA / 'javac'), '-proc:none', '--release', '17', '-cp', cp, '-d', str(classes), str(source)], check=True, timeout=60)
        with zipfile.ZipFile(mods / 'lighting-probe.jar', 'w') as jar:
            for file in classes.rglob('*.class'):
                jar.write(file, file.relative_to(classes).as_posix())
            jar.writestr('fabric.mod.json', json.dumps(dict(schemaVersion=1, id='lighting_probe', version='1.0', environment='client', entrypoints={'client': ['probe.FullBrightProbe']})))
        names = work / 'names.json'; names.write_text(json.dumps(names_for(version)))
        (work / 'options.txt').write_text('gamma:0.25\nmaxFps:60\nenableVsync:false\nonboardAccessibility:false\nguiScale:2\ninactivityFpsLimit:minimized\n')
        command = get_minecraft_command(loader, str(RUNTIME), dict(
            username='FullBrightProbe', uuid='5f5e020167373e67b59baa2682e55583', token='0',
            executablePath=str(JAVA / 'java'), gameDirectory=str(work),
            jvmArguments=['-Xmx1536M', '-Xms256M', f'-Dcubeon.probe.names={names}'],
            launcherName='CubeonLightingProbe', launcherVersion='1'))
        command += ['--quickPlaySingleplayer', 'Lighting probe', '--width', '1280', '--height', '720']
        log = OUT / f'{version}.log'; captured = set()
        with log.open('w') as output:
            process = subprocess.Popen(command, cwd=work, stdout=output, stderr=subprocess.STDOUT)
            deadline = time.monotonic() + 150
            try:
                while process.poll() is None and time.monotonic() < deadline:
                    text = log.read_text()
                    for stage in ('dark', 'bright', 'restored'):
                        if stage not in captured and f'CUBEON_FULL_BRIGHT_STAGE {stage}' in text:
                            time.sleep(.4)
                            ImageGrab.grab(xdisplay=os.environ['DISPLAY']).save(OUT / f'{version}-{stage}.png')
                            captured.add(stage); print(version, stage, 'captured', flush=True)
                    time.sleep(.2)
                if process.poll() is None:
                    raise RuntimeError(f'Owned native lighting probe timed out: {log}')
            finally:
                if process.poll() is None:
                    process.terminate(); process.wait(timeout=20)
        text = log.read_text()
        assert process.returncode == 0 and 'CUBEON_FULL_BRIGHT_NATIVE_PASS' in text, log
        assert captured == {'dark', 'bright', 'restored'}, (version, captured, log)
        from PIL import Image
        values = {}
        for stage in captured:
            with Image.open(OUT / f'{version}-{stage}.png') as picture:
                values[stage] = sum(ImageStat.Stat(picture.convert('RGB').crop((420, 220, 860, 520))).mean) / 3
        assert values['bright'] > values['dark'] + 20, (version, values)
        assert abs(values['dark'] - values['restored']) < 10, (version, values)
        print(version, 'PASS: real dark-room lighting, immediate toggle, restore, unchanged gamma and Sodium', values, flush=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('versions', nargs='*', default=['1.21.1', '1.21.11', '26.3'])
    OUT.mkdir(parents=True, exist_ok=True)
    assert os.environ.get('DISPLAY'), 'Run on an isolated Xvfb display.'
    for version in parser.parse_args().versions:
        verify(version)
