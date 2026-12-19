"""Translate the full client's SDL controls to the older games' GLFW API.

Keep this at the API boundary: do not replace unrelated numeric UI dimensions,
Unicode code points, or the already-GLFW ValueEditor implementation.
"""
import json
import re
from pathlib import Path


def adapt(root):
    keys = json.loads(Path(__file__).with_name('sdl-keys.json').read_text())
    names = {value: 'com.mojang.blaze3d.platform.InputConstants.' + name
             for name, value in keys.items()}
    names.update({227: 'com.mojang.blaze3d.platform.InputConstants.KEY_LSUPER',
                  231: 'com.mojang.blaze3d.platform.InputConstants.KEY_RSUPER'})
    for source in root.rglob('*.java'):
        text = source.read_text()
        # Input handlers use SDL scan codes, unlike pixel and character helpers.
        handlers = ('/gui/' in str(source) or '/discover/' in str(source)
                    or source.name in ('ChatSearch.java', 'GameplayInput.java'))
        if handlers and source.name not in ('FxGlyphs.java', 'Fx.java', 'FxText.java'):
            def controls(part):
                return re.sub(r'((?:\b(?:key|code|keyCode)|event\.key\(\))\s*[!=]=\s*)(\d+)',
                              lambda m: m[1] + names.get(int(m[2]), m[2]), part)
            if source.name == 'FxField.java':
                start = text.index('public boolean key(KeyEvent event)')
                end = text.index('private static int startToFit', start)
                text = text[:start] + controls(text[start:end]) + text[end:]
            else:
                text = controls(text)
            # Only these classes switch on physical keys.
            if source.name in ('HudEditorSupport.java', 'HudEditorScreen.java'):
                text = re.sub(r'case (\d+) ->',
                              lambda m: 'case ' + names.get(int(m[1]), m[1]) + ' ->', text)
        text = re.sub(r'InputConstants\.isKeyDown\((\d+)\)',
                      lambda m: 'InputConstants.isKeyDown(' + names.get(int(m[1]), m[1]) + ')', text)
        text = re.sub(r'(new KeyMapping\([^\n]*?Type\.KEYBOARD, )(\d+)',
                      lambda m: m[1] + names.get(int(m[2]), m[2]), text)
        text = re.sub(r'(new KeybindSetting\([^\n]*, )(\d+)(\))',
                      lambda m: m[1] + names.get(int(m[2]), m[2]) + m[3], text)
        text = re.sub(r'(\.setKeyBinding\()(\d+)(\))',
                      lambda m: m[1] + names.get(int(m[2]), m[2]) + m[3], text)
        # GLFW: left=0, right=1, middle=2; SDL: left=1, right=3, middle=2.
        # HudEditorSupport already normalizes clicks before the layout code sees them.
        if source.parent.name != 'layout':
            text = re.sub(r'((?:event\.button\(\)|\bbutton)\s*[!=]=\s*)([13])\b',
                          lambda m: m[1] + {'1': '0', '3': '1'}[m[2]], text)
        if source.name == 'ModuleManager.java':
            # Saved SDL defaults override the translated constructor binding.
            # 17 is N in SDL but is outside GLFW's legal keyboard range.
            text = text.replace('module.setKeyBinding(moduleObj.get("keyBinding").getAsInt());',
                                'int savedKey = moduleObj.get("keyBinding").getAsInt();\n'
                                '            module.setKeyBinding(module instanceof WaypointsModule && savedKey == 17'
                                ' ? com.mojang.blaze3d.platform.InputConstants.KEY_N : savedKey);')
        if source.name == 'WaypointsScreen.java':
            text = text.replace('own <= 0 || own >= 512',
                                '!net.cubeonclient.hud.core.GameplayInput.isKeyboardCode(own)')
        if source.name == 'GameplayInput.java':
            # glfwGetKey reports an error for every out-of-range poll. Never
            # send SDL-only codes or malformed saved keys to the render thread.
            text = text.replace('code > 0 && code < 512',
                                'code >= org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE && code <= org.lwjgl.glfw.GLFW.GLFW_KEY_LAST')
            text = text.replace('key > 0 && key < 512', 'isKeyboardCode(key)')
            text = text.replace('key >= 512 ? false : GATE.keyDown', '!isKeyboardCode(key) ? false : GATE.keyDown')
            text = text.replace('button > 0', 'button >= 0')
            text = text.replace('KEY_EVENT_DOWN[60]', 'KEY_EVENT_DOWN[292]')
        if source.name == 'KeybindManager.java':
            text = text.replace('button > 0', 'button >= 0')
            text = text.replace('bound.getValue() <= 0', 'bound.getValue() < 0')
            text = text.replace('key.getValue() <= 0', 'key.getValue() < 0')
        if source.name in ('FxField.java', 'TextInput.java', 'SkinLibraryScreen.java', 'EmoteMenuScreen.java'):
            # GLFW sends text through charTyped, without SDL's IME focus manager.
            while True:
                match = re.search(r'(?:(?:net\.minecraft\.client\.)?Minecraft\.getInstance\(\)|minecraft)\.textInputManager\(\)\.\w+\(', text)
                if not match:
                    break
                end, depth = match.end(), 1
                while depth:
                    depth += (text[end] == '(') - (text[end] == ')')
                    end += 1
                text = text[:match.start()] + text[end:]
            text = text.replace('@Override public boolean isInputCaptured()', 'public boolean isInputCaptured()')
        # KeyEvent.shortcutKey() used lowercase characters for editor actions.
        text = text.replace('int letter = event.shortcutKey();', 'int letter = Character.toLowerCase(event.key());')
        lines = text.splitlines()
        for i, line in enumerate(lines):
            if re.search(r'modifiers|Modifiers|Mods|\bheld\b|\brequired\b', line):
                for a, b in [(963, 7), (768, 4), (192, 2), (3, 1)]:
                    line = re.sub(r'([&|]=?\s*)' + str(a) + r'\b', r'\g<1>' + str(b), line)
                lines[i] = line
        source.write_text('\n'.join(lines) + '\n')
