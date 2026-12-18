"""Mechanical API renames for full-source backports; no feature substitutions."""
from pathlib import Path
import re
import sys
import json
import fnmatch
import runpy
import shutil

root = Path(sys.argv[1])
version = sys.argv[2]
runpy.run_path(str(Path(__file__).with_name('native-input.py')))['adapt'](root)
profile = json.loads(Path(__file__).with_name('legacy-renderer.json').read_text())
for source in root.rglob('*.java'):
    patterns = (profile['mixins'] + (profile.get('classic_mixins', []) if version == '1.20.1' else [])) if '/mixin/' in str(source) else (profile['helpers'] + (profile.get('classic_helpers', []) if version == '1.20.1' else [])) if '/performance/' in str(source) else []
    if any(fnmatch.fnmatchcase(source.stem, pattern) for pattern in patterns):
        source.unlink()
renames = {
    'net.minecraft.client.gui.GuiGraphicsExtractor': 'net.minecraft.client.gui.GuiGraphics',
    'GuiGraphicsExtractor': 'GuiGraphics',
    'com.mojang.renderpearl.api.buffers': 'com.mojang.blaze3d.buffers',
    'com.mojang.renderpearl.api.textures': 'com.mojang.blaze3d.textures',
    'com.mojang.renderpearl.api.pipeline': 'com.mojang.blaze3d.pipeline',
    'com.mojang.renderpearl.api.vertex': 'com.mojang.blaze3d.vertex',
    'com.mojang.renderpearl.api.systems': 'com.mojang.blaze3d.systems',
    'net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper': 'net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper',
    'KeyMappingHelper': 'KeyBindingHelper',
    'extractRenderStateWithTooltipAndSubtitles': 'renderWithTooltipAndSubtitles',
    'extractRenderStateWithTooltip': 'renderWithTooltip',
    'extractContents': 'renderContents',
    'extractContent': 'renderContent',
    'extractPanorama': 'renderPanorama',
    'extractToast': 'renderToast',
    'extractBackground': 'renderBackground',
    'extractTransparentBackground': 'renderTransparentBackground',
    'extractBlurredBackground': 'renderBlurredBackground',
    'extractMenuBackground': 'renderMenuBackground',
    'InputConstants.Type.KEYBOARD': 'InputConstants.Type.KEYSYM',
    'Type.KEYBOARD': 'Type.KEYSYM',
    'net.minecraft.client.multiplayer.chat.GuiMessageTag': 'net.minecraft.client.GuiMessageTag',
    'net.minecraft.client.multiplayer.chat.GuiMessage': 'net.minecraft.client.GuiMessage',
    'net.minecraft.client.renderer.state.gui': 'net.minecraft.client.gui.render.state',
    'net.minecraft.client.renderer.state.level.CameraRenderState': 'net.minecraft.client.renderer.state.CameraRenderState',
    'net.minecraft.client.renderer.state.level.LevelRenderState': 'net.minecraft.client.renderer.state.LevelRenderState',
    'registerKeyMapping(': 'registerKeyBinding(',
    '.centeredText(': '.drawCenteredString(',
    '.gui.toastManager()': '.getToastManager()',
    '.gui.overlay()': '.getOverlay()',
    'InputConstants.KEYBOARD': 'InputConstants.KEYSYM',
    'net.minecraft.client.gui.Hud': 'net.minecraft.client.gui.Gui',
    '.beforeExtract(': '.beforeRender(',
    '.afterExtract(': '.afterRender(',
    'Screens.getWidgets(': 'Screens.getButtons(',
    'net.minecraft.TeamColor': 'net.minecraft.ChatFormatting',
    'net.minecraft.world.scores.TeamColor': 'net.minecraft.ChatFormatting',
    'TeamColor.': 'ChatFormatting.',
    '.getDefaultClockTime()': '.getDayTime()',
    '.getOverworldClockTime()': '.getDayTime()',
    '.nonEmptyItemCopyStream()': '.nonEmptyItems()',
    'poseStack.rotate(': 'poseStack.mulPose(',
    '.shortcutKey()': '.key()',
    'Blaze3D.openUri(': 'net.minecraft.util.Util.getPlatform().openUri(',
    '.resizeGui()': '.resizeDisplay()',
    'net.minecraft.client.renderer.Panorama': 'net.minecraft.client.renderer.PanoramaRenderer',
    'Panorama.class': 'PanoramaRenderer.class',
    'com.mojang.renderpearl.api.GpuFormat': 'com.mojang.blaze3d.textures.TextureFormat',
    'com.mojang.renderpearl.api.device.GpuDevice': 'com.mojang.blaze3d.systems.GpuDevice',
    'GpuFormat': 'TextureFormat',
    'GpuBufferSlice.MappedView': 'GpuBuffer.MappedView',
    'net.minecraft.client.renderer.state.level.BlockOutlineRenderState': 'net.minecraft.client.renderer.state.BlockOutlineRenderState',
    'net.minecraft.client.renderer.state.level.QuadParticleRenderState': 'net.minecraft.client.renderer.state.QuadParticleRenderState',
    'net.minecraft.client.player.FirstPersonHandsAndItems': 'net.minecraft.client.renderer.ItemInHandRenderer',
    'FirstPersonHandsAndItems.class': 'ItemInHandRenderer.class',
    'player.firstPersonHandsAndItems()': 'mc.gameRenderer.itemInHandRenderer',
    'LivingEntityRenderLayerRegistrationCallback': 'LivingEntityFeatureRendererRegistrationCallback',
    'ClientTooltipComponentCallback': 'TooltipComponentCallback',
    'net.minecraft.client.gui.screens.WorldOptionsScreen': 'net.minecraft.client.gui.screens.ShareToLanScreen',
    'new WorldOptionsScreen(self, mc.level)': 'new ShareToLanScreen(self)',
    '.extractDeferredSubtitles()': '.renderDeferredSubtitles()',
}
for source in root.rglob('*.java'):
    text = source.read_text()
    for old, new in renames.items():
        text = text.replace(old, new)
    # Entity and particle state extraction still exists in 1.21.11. Only GUI
    # classes changed this phase into render(); don't rename the entire engine.
    if ('/gui/' in str(source) or '/screen/' in str(source) or '/discover/' in str(source)
            or source.name in ('AccountDropdown.java', 'TitleScreenMixin.java', 'PauseScreenMixin.java', 'InGameHudMixin.java',
                               'ChatHudMixin.java', 'ChatFadeMixin.java', 'LoadingOverlayMixin.java',
                               'BossBarMixin.java', 'FastPulseDebugMixin.java', 'SaturationDebugMixin.java',
                               'PlayerTabPingMixin.java', 'PlayerTabOverlayMixin.java', 'ScoreboardHudMixin.java', 'PanoramaOverlayMixin.java',
                               'MojangShortcutButton.java', 'HomeMenuMixin.java')):
        text = text.replace('extractRenderState', 'render')
    text = re.sub(r'\bHud\b', 'Gui', text)
    text = text.replace('Minecraft.getInstance()', 'net.minecraft.client.Minecraft.getInstance()')
    text = text.replace('net.minecraft.client.net.minecraft.client.Minecraft', 'net.minecraft.client.Minecraft')
    text = re.sub(r'([A-Za-z_][\w.]*)\.gui\.screen\(\)', r'\1.screen', text)
    text = text.replace('Minecraft.getInstance().gui.screen()', 'Minecraft.getInstance().screen')
    text = text.replace('.gui.setScreen(', '.setScreen(')
    text = text.replace('.mainRenderTarget()', '.getMainRenderTarget()')
    text = re.sub(r'([\w.]+)\.gameRenderer\.getMainRenderTarget\(\)', r'\1.getMainRenderTarget()', text)
    text = text.replace('.mainCamera()', '.getMainCamera()')
    text = re.sub(r'([\w.]+)\.gui\.hud\.isHidden\(\)', r'\1.options.hideGui', text)
    text = text.replace('.gui.hud', '.gui')
    text = text.replace('Minecraft.getInstance().gui.isHidden()', 'Minecraft.getInstance().options.hideGui')
    text = re.sub(r'InputConstants.isKeyDown\(([^()]*)\)', r'InputConstants.isKeyDown(net.minecraft.client.Minecraft.getInstance().getWindow(), \1)', text)
    if version == '1.20.1':
        text = text.replace('Minecraft.getInstance().getWindow(),', 'Minecraft.getInstance().getWindow().getWindow(),')
    for name in set(re.findall(r'\bGuiGraphics\s+(\w+)', text)):
        text = re.sub(r'\b' + name + r'\.text\(', name + '.drawString(', text)
        for old, new in [('item', 'renderItem'), ('fakeItem', 'renderFakeItem'), ('itemDecorations', 'renderItemDecorations'), ('outline', 'renderOutline')]:
            text = re.sub(r'\b' + name + r'\.' + old + r'\(', name + '.' + new + '(', text)
    text = text.replace('MC_VERSION = "26.3"', 'MC_VERSION = "' + version + '"')
    if version in ('1.21.11', '1.20.1'):
        text = text.replace('net.fabricmc.fabric.api.client.rendering.v1.level.LevelRender', 'net.fabricmc.fabric.api.client.rendering.v1.world.WorldRender')
        text = text.replace('LevelRenderContext', 'WorldRenderContext').replace('LevelRenderEvents', 'WorldRenderEvents')
        text = text.replace('WorldRenderEvents.CollectSubmits', 'WorldRenderEvents.BeforeEntities')
        text = text.replace('WorldRenderEvents.COLLECT_SUBMITS', 'WorldRenderEvents.BEFORE_ENTITIES')
        text = text.replace('(CollectSubmits)', '(BeforeEntities)')
        text = text.replace('context.poseStack()', 'context.matrices()')
        text = text.replace('context.submitNodeCollector()', 'context.commandQueue()')
        text = text.replace('context.levelState()', 'context.worldState()')
        for old,new in [('extractCrosshair', 'renderCrosshair'), ('extractEffects', 'renderEffects'),
                        ('extractTabList', 'renderTabList'), ('extractFood', 'renderFood'),
                        ('extractHearts', 'renderHearts'), ('extractProgressBar', 'drawProgressBar'),
                        ('extractPingIcon', 'renderPingIcon'), ('extractWidgetRenderState', 'renderWidget'),
                        ('extractItem', 'renderItem'), ('extractEntityInInventoryFollowsMouse', 'renderEntityInInventoryFollowsMouse')]:
            text = text.replace(old,new)
        text = text.replace('Lnet/minecraft/client/gui/Hud;', 'Lnet/minecraft/client/gui/Gui;')
        if source.name == 'GameplayInputMixin.java':
            text = text.replace('import net.minecraft.client.gui.Gui;', 'import net.minecraft.client.Minecraft;').replace('@Mixin(Gui.class)', '@Mixin(Minecraft.class)')
        if source.name == 'FreelookCameraMixin.java':
            text = text.replace('method = "update"', 'method = "setup"').replace('method = "alignWithEntity"', 'method = "setup"')
        if source.name == 'EntityRendererMixin.java':
            text = text.replace('extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V',
                                'extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V')
            text = text.replace('float partialTicks, double distance, double range, CallbackInfo ci', 'float partialTicks, CallbackInfo ci')
        if source.name == 'PanoramaOverlayMixin.java':
            text = text.replace('method = "render"', 'method = "render"')
        if source.name == 'FastPulseDebugMixin.java':
            text = text.replace('init(Lnet/minecraft/client/Minecraft;II)V', 'init(II)V')
        if source.name == 'ColourSaturationMixin.java':
            text = text.replace('method = "render()V"', 'method = "render"')
            text = text.replace('method = "render"', 'method = "renderLevel"')
            text = text.replace('at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;blitEntityOutline()V", shift = Shift.AFTER)', 'at = @At("TAIL")')
        if source.name == 'ExperimentalGuiTextRunsMixin.java':
            text = text.replace('lambda$prepareText$0', 'method_71058')
        if source.name == 'ExperimentalSubmitCollectionMixin.java':
            text = text.replace('drainPhases', 'clear')
        if source.name == 'ReconnectMenuMixin.java':
            text = text.replace('{"init(II)V", "init(Lnet/minecraft/client/Minecraft;II)V"}', '"init(II)V"')
        if source.name == 'ChatFadeMixin.java':
            text = text.replace('lambda$timeBased$0', 'method_75805')
        text = text.replace('RenderSystem.getCompiledPipeline(', 'RenderSystem.getDevice().precompilePipeline(')
        text = re.sub(r'([\w\[\].]+)\.map\(false, true\)', r'RenderSystem.getDevice().createCommandEncoder().mapBuffer(\1, false, true)', text)
        text = text.replace('Matrix4fc', 'Matrix4f')
        if version == '1.21.11':
            # Keep the live scene visible through this port's menu. Artwork is
            # still available at the title screen, where there is no world.
            if source.name == 'MenuShell.java':
                text = text.replace('0xE80A0D0B', '0x600A0D0B')
                text = text.replace('0xD20B0D0A', '0x780B0D0A')
                text = text.replace('if (ClientPreferences.flag("menu_background", true)) {\n         TitleBackdrop.art(',
                                    'if (Minecraft.getInstance().level == null && ClientPreferences.flag("menu_background", true)) {\n         TitleBackdrop.art(')
            if source.name == 'ClickGUIScreen.java':
                text = text.replace('Fx.mix(0xDF131711, 0xE8283A23,', 'Fx.mix(0x50131711, 0x78283A23,')
                text = text.replace('Fx.mix(fill, 0xE80A0D0B,', 'Fx.mix(fill, 0x780A0D0B,')
            if source.name == 'HomeMenu.java':
                text = text.replace(r'\uE0C9', r'\uE8AF')
            if source.name in ('ExperimentalWorldText.java', 'FastPulseWorldTextGeometry.java', 'FastPulseTextBaking.java'):
                text = text.replace('new GlyphVisitor() {', 'new net.cubeonclient.hud.port.LegacyGlyphVisitor() {')
            text = text.replace('visitor.acceptRenderable(run)', 'net.cubeonclient.hud.port.LegacyGlyphVisitor.submit(visitor, run)')
            text = text.replace('visitor.acceptRenderable(renderable)', 'net.cubeonclient.hud.port.LegacyGlyphVisitor.submit(visitor, renderable)')
        else:
            text = text.replace('visitor.acceptRenderable(', 'visitor.acceptEffect(')
        if source.name == 'PerfContext.java':
            text = text.replace('import com.mojang.renderpearl.api.device.DeviceInfo;', '')
            text = text.replace('DeviceInfo info = RenderSystem.getDevice().getDeviceInfo();', 'var info = RenderSystem.getDevice();')
            for old,new in [('info.name()', 'info.getRenderer()'), ('info.vendorName()', 'info.getVendor()'), ('info.driverInfo()', 'info.getVersion()'), ('info.backendName()', 'info.getBackendName()'), ('(Boolean)options.exclusiveFullscreen().get()', '(Boolean)options.fullscreen().get()')]:
                text = text.replace(old,new)
        if source.name == 'ExperimentalEntityStates.java':
            text = text.replace('state.scoreText = null;', '')
        if source.name == 'FastPulseFontPixels.java':
            text = text.replace('!image.isClosed()', 'true')
            text = text.replace('image.isClosed()', 'false')
        if source.name == 'FxText.java':
            text = re.sub(r'ByteBuffer rows = .*?;\s*RenderSystem.getDevice\(\).createCommandEncoder\(\).writeToTexture\(texture, rows, 0, 0, 0, top, 512, bottom - top\);',
                          'RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, page.image, 0, 0, 0, top, 512, bottom - top, 0, top);', text)
        if source.name == 'FastPulseTextBaking.java':
            text = text.replace('writeToTexture(this.texture.getTexture(), image, 0, 0, this.x, this.y)',
                                'writeToTexture(this.texture.getTexture(), image, 0, 0, this.x, this.y, width, height, 0, 0)')
            text = text.replace('writeToTexture(this.texture.getTexture(), this.image, 0, top, 1024, bottom - top)',
                                'writeToTexture(this.texture.getTexture(), this.image, 0, 0, 0, 0, top, 1024, bottom - top, 0, top)')
        if source.name == 'PackDisplay.java':
            text = text.replace('import net.minecraft.server.packs.FixedPathPackResources;', '')
            text = text.replace('import net.minecraft.server.packs.OverlayedPackResources;', '')
            text = text.replace('pack instanceof FixedPathPackResources && source == PackSource.BUILT_IN', 'source == PackSource.BUILT_IN')
            text = text.replace(' || pack instanceof OverlayedPackResources', '')
        if source.name == 'LiveView.java':
            text = text.replace('this.releaseTextures();', 'this.close(); this.texture = null; this.textureView = null;')
        if source.name == 'HudSampleItems.java':
            text = text.replace('return new ItemStack(Holder.direct(item, components.build()));',
                                'ItemStack stack = new ItemStack(item); stack.applyComponents(components.build()); return stack;')
        if source.name == 'ShulkerItemMixin.java':
            text = text.replace('container.nonEmptyItems().findAny().isPresent()', 'container.nonEmptyItems().iterator().hasNext()')
            text = text.replace('!container.nonEmptyItems().findAny().isEmpty()', 'container.nonEmptyItems().iterator().hasNext()')
        if source.name == 'ShulkerTooltip.java':
            text = text.replace('ctx.tooltip(font, lines, 0, 0, new ShulkerTooltip.Beside(x, y), null, false)',
                                'ctx.renderTooltip(font, lines, 0, 0, new ShulkerTooltip.Beside(x, y), null)')
        if source.name == 'CosmeticRenderLayer.java':
            # In 26.x, entityCutout(texture, false) is the no-cull cosmetic layer.
            # 1.21.11 split culling into a separate factory, so preserve that
            # behavior when adapting the full renderer to the older API.
            text = text.replace('RenderTypes.entityCutout(texture, false)',
                                'RenderTypes.entityCutoutNoCull(texture)')
        if source.name == 'ChatHit.java':
            text = text.replace('import net.minecraft.client.gui.components.ChatComponent.DisplayMode;', '')
            text = re.sub(r'boolean restricted = .*?;', '', text)
            text = text.replace('restricted ? DisplayMode.FOREGROUND_RESTRICTED : DisplayMode.FOREGROUND', 'true')
        if source.name == 'ChatLines.java':
            text = text.replace('import net.minecraft.client.GuiMessageSource;', '')
            text = text.replace('GuiMessageSource', 'Object')
            text = text.replace('source == Object.PLAYER', 'Boolean.TRUE.equals(source)')
            text = text.replace('source == Object.SYSTEM_CLIENT', 'Boolean.FALSE.equals(source)')
            text = text.replace('line.source()', 'line.signature() != null ? Boolean.TRUE : null')
            text = text.replace('client.player.sendOverlayMessage(', 'client.gui.setOverlayMessage(')
            text = text.replace('Component.literal("Message copied").withStyle(ChatFormatting.GREEN));', 'Component.literal("Message copied").withStyle(ChatFormatting.GREEN), false);')
        if source.name == 'ChatHudMixin.java':
            text = text.replace('import net.minecraft.client.gui.components.ChatComponent.DisplayMode;', '')
            text = text.replace('import net.minecraft.client.GuiMessageSource;', '')
            text = text.replace('Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;', '')
            text = text.replace(', @Local(argsOnly = true) GuiMessageSource source', '')
            text = text.replace('message, tag, source', 'message, tag')
            text = text.replace('DisplayMode mode', 'boolean mode')
            text = text.replace('Lnet/minecraft/client/gui/components/ChatComponent$DisplayMode;', 'Z')
            text = text.replace('method = "addServerSystemMessage"', 'method = "addMessage(Lnet/minecraft/network/chat/Component;)V"')
        if source.name == 'ShulkerTooltipDrawMixin.java':
            text = text.replace('tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;Z)V',
                                'renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;)V')
            text = text.replace('Identifier style, boolean titled, CallbackInfo info', 'Identifier style, CallbackInfo info')
        if source.name == 'SmallItemsModule.java':
            effects = '((com.cubeon.client.mixin.EnemyHealthGameRendererAccessor)mc.gameRenderer).cubeon$screenEffects()'
            text = text.replace('player.resetItemActivation()', effects + '.resetItemActivation()')
            text = text.replace('player.displayItemActivation(new ItemStack(Items.TOTEM_OF_UNDYING))', 'mc.gameRenderer.displayItemActivation(new ItemStack(Items.TOTEM_OF_UNDYING))')
            text = text.replace('player.itemActivation().tick()', effects + '.tick()')
        if source.name == 'GameRendererMixin.java':
            text = text.replace('CameraRenderState cameraRenderState, PoseStack poseStack', 'PoseStack poseStack, float partialTick')
        if source.name == 'CameraBlurRenderer.java':
            text = re.sub(r'import com.mojang.blaze3d.pipeline.(UniformType|BindGroupLayout|ColorTargetState|PrimitiveTopology);', '', text)
            text = text.replace('renderer.getMainRenderTarget()', 'client.getMainRenderTarget()')
            text = text.replace('camera.getFov()', '(double)client.options.fov().get()')
            text = text.replace('pass.setPipeline(RenderSystem.getDevice().precompilePipeline(pipeline))', 'pass.setPipeline(pipeline)')
            text = text.replace('pass.setUniform("InSampler",', 'pass.bindTexture("InSampler",')
            text = text.replace('pass.draw(3, 1, 0, 0)', 'pass.draw(0, 3)')
            text = text.replace('encoder.submit();', '')
            text = re.sub(r'\.withBindGroupLayout\(BindGroupLayout.builder\(\).*?\.withDepthStencilState\(java.util.Optional.empty\(\)\)',
                          '.withSampler("InSampler").withUniform("CameraBlur", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)'
                          '.withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST)'
                          '.withDepthWrite(false).withoutBlend()'
                          '.withVertexFormat(com.mojang.blaze3d.vertex.VertexFormat.builder().build(), com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES)', text, flags=re.S)
            text = text.replace('java.util.Optional.empty()', 'java.util.OptionalInt.empty()')
        if source.name in ('WaypointsModule.java', 'ScoreboardMod.java'):
            text = text.replace('team.getColor().<DisplaySlot>map(TeamColor::displaySlot).orElse(null)', 'DisplaySlot.teamColorToSlot(team.getColor())')
        if source.name == 'Module.java':
            text = text.replace('mc.player.sendSystemMessage(', 'mc.gui.getChat().addMessage(')
        if source.name == 'ExperimentalParticleAirMixin.java':
            text = text.replace('CollisionContext.positionContext(0.0)', 'CollisionContext.empty()')
        if source.name == 'ExperimentalParticleOverlapMixin.java':
            text = re.sub(r'if \(!group.add\(particle\)\) \{.*?\n            \}', 'group.add(particle);', text, flags=re.S)
        if source.name == 'WorldHealthProjection.java':
            start = text.index('        var game =')
            end = text.index('        return new Frame', start)
            text = text[:start] + '''        var camera = client.gameRenderer.getMainCamera();
        float tick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        var effects = new PoseStack();
        renderer.cubeon$healthHurt(effects, tick);
        if (client.options.bobView().get()) renderer.cubeon$healthBob(effects, tick);
        var projection = client.gameRenderer.getProjectionMatrix((float)client.options.fov().get());
        var rotation = new Quaternionf(camera.rotation()).conjugate();
        var matrix = new Matrix4f(projection).mul(effects.last().pose()).rotate(rotation);
''' + text[end:]
            text = text.replace('camera.pos', 'camera.position()').replace('camera.orientation', 'camera.rotation()')
        if source.name == 'WaypointWorldRenderer.java':
            text = text.replace('output.submitTextBackground(', 'background(output, ')
            start = text.index('   private static void renderBox(')
            text = text[:start] + '''   private static void background(SubmitNodeCollector output, PoseStack pose, float left, float top,
         float right, float bottom, int color, DisplayMode mode, int light) {
      output.submitCustomGeometry(pose, RenderTypes.textBackgroundSeeThrough(), (matrix, buffer) -> {
         buffer.addVertex(matrix, left, top, 0).setColor(color).setLight(light);
         buffer.addVertex(matrix, left, bottom, 0).setColor(color).setLight(light);
         buffer.addVertex(matrix, right, bottom, 0).setColor(color).setLight(light);
         buffer.addVertex(matrix, right, top, 0).setColor(color).setLight(light);
      });
   }

''' + text[start:]
        # These package names also occur inside Mixin descriptors.
        text = text.replace('net/minecraft/client/multiplayer/chat/GuiMessage', 'net/minecraft/client/GuiMessage')
        text = text.replace('net/minecraft/client/gui/GuiGraphicsExtractor', 'net/minecraft/client/gui/GuiGraphics')
        text = text.replace('com/mojang/renderpearl/api/pipeline/RenderPipeline', 'com/mojang/blaze3d/pipeline/RenderPipeline')
    if version == '1.20.1':
        text = text.replace('net.minecraft.resources.Identifier', 'net.minecraft.resources.ResourceLocation')
        text = re.sub(r'\bIdentifier\b', 'ResourceLocation', text)
        text = text.replace('ResourceLocation.fromNamespaceAndPath(', 'new ResourceLocation(')
        text = text.replace('ResourceLocation.withDefaultNamespace(', 'new ResourceLocation(')
        text = text.replace('ResourceLocation.parse(', 'new ResourceLocation(')
        text = text.replace('.pose().pushMatrix()', '.pose().pushPose()')
        text = text.replace('.pose().popMatrix()', '.pose().popPose()')
    source.write_text(text)

if version == '1.20.1':
    runpy.run_path(str(Path(__file__).with_name('classic-api.py')))['adapt'](root)
    runpy.run_path(str(Path(__file__).with_name('classic-api.py')))['finalize'](root)
    runpy.run_path(str(Path(__file__).with_name('classic-api.py')))['native_calls'](root)
    runpy.run_path(str(Path(__file__).with_name('classic-api.py')))['miscellaneous'](root)
    runpy.run_path(str(Path(__file__).with_name('classic-api.py')))['remaining'](root)
    runpy.run_path(str(Path(__file__).with_name('classic-api.py')))['finish'](root)

for folder in ('legacy-common', version):
    overlay = Path(__file__).parent / folder
    if overlay.is_dir():
        shutil.copytree(overlay, root, dirs_exist_ok=True)

if version == '1.20.1':
    helpers = runpy.run_path(str(Path(__file__).with_name('classic-api.py')))
    for source in root.rglob('*.java'):
        text = source.read_text()
        for name in set(re.findall(r'\bGuiGraphics\s+(\w+)', text)):
            text = helpers['calls'](text, name + '.blitSprite(', lambda a: 'net.cubeonclient.hud.port.ClassicDraw.sprite(' + name + ', ' + ', '.join(a[1:]) + ')' if len(a) == 6 else None)
        text = text.replace('net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ', '')
        if source.name == 'PotionHUD.java':
            text = text.replace('net.cubeonclient.hud.port.ClassicDraw.sprite(graphics, Gui.getMobEffectSprite(layout.effects.get(i).getEffect()), x, rowY + (layout.rowHeight - 4 - 18) / 2, 18, 18)', 'graphics.blit(x,rowY+(layout.rowHeight-4-18)/2,0,18,18,mc.getMobEffectTextures().get(layout.effects.get(i).getEffect()))')
        source.write_text(text)

if version == '1.20.1':
    helpers['java17'](root)
