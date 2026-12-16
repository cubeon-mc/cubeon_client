"""Native 1.20.1 integration for the full client, retaining its screens/modules."""
from pathlib import Path
import re


def calls(text, marker, transform):
    start = 0
    while True:
        at = text.find(marker, start)
        if at < 0:
            return text
        first = at + len(marker)
        end, depth = first, 1
        while depth and end < len(text):
            depth += (text[end] == '(') - (text[end] == ')')
            end += 1
        args, last, depth, quote, escaped = [], first, 0, None, False
        for i in range(first, end - 1):
            ch = text[i]
            if quote:
                if escaped: escaped = False
                elif ch == chr(92): escaped = True
                elif ch == quote: quote = None
            elif ch in ('"', "'"): quote = ch
            elif ch in '([{': depth += 1
            elif ch in ')]}': depth -= 1
            elif ch == ',' and depth == 0:
                args.append(text[last:i].strip()); last = i + 1
        args.append(text[last:end-1].strip())
        replaced = transform(args)
        if replaced is None:
            start = end
            continue
        text = text[:at] + replaced + text[end:]
        start = at + len(replaced)


def adapt(root):
    for source in root.rglob('*.java'):
        text = source.read_text()
        for old,new in {
            'net.minecraft.util.Util': 'net.minecraft.Util',
            'net.minecraft.client.gui.screens.options.OptionsScreen': 'net.minecraft.client.gui.screens.OptionsScreen',
            'net.minecraft.client.gui.screens.options.LanguageSelectScreen': 'net.minecraft.client.gui.screens.LanguageSelectScreen',
            'net.minecraft.client.gui.screens.options.SkinCustomizationScreen': 'net.minecraft.client.gui.screens.SkinCustomizationScreen',
            'net.minecraft.client.input.KeyEvent': 'net.cubeonclient.hud.port.KeyEvent',
            'net.minecraft.client.input.CharacterEvent': 'net.cubeonclient.hud.port.CharacterEvent',
            'net.minecraft.client.input.MouseButtonEvent': 'net.cubeonclient.hud.port.MouseButtonEvent',
            'net.minecraft.client.input.MouseButtonInfo': 'net.cubeonclient.hud.port.MouseButtonInfo',
            '.pushMatrix()': '.pushPose()', '.popMatrix()': '.popPose()',
            '.getWindow().getGuiScale()': '.getWindow().getGuiScale()',
            '.identifier()': '.location()',
            'MobEffects.SLOWNESS': 'MobEffects.MOVEMENT_SLOWDOWN',
            'MobEffects.HASTE': 'MobEffects.DIG_SPEED',
            'MobEffects.MINING_FATIGUE': 'MobEffects.DIG_SLOWDOWN',
            'MobEffects.STRENGTH': 'MobEffects.DAMAGE_BOOST',
            'MobEffects.INSTANT_HEALTH': 'MobEffects.HEAL',
        }.items():text = text.replace(old,new)
        for name in set(re.findall(r'\bGuiGraphics\s+(\w+)', text)):
            # The adapter provides texture tinting/cropping using real 1.20 GL.
            text = calls(text, name+'.blit(', lambda args: 'net.cubeonclient.hud.port.ClassicDraw.blit('+name+', '+', '.join(args[1:])+')'
                         if args[0].startswith(('RenderPipelines.', 'LiveViewPipeline.')) else None)
            text = re.sub(r'\b'+name+r'\.pose\(\)\.identity\(\)', name+'.pose().setIdentity()', text)
            for axis in ['m00','m20','m21']:
                text = text.replace(name+'.pose().'+axis+'()', name+'.pose().last().pose().'+{'m20':'m30','m21':'m31'}.get(axis,axis)+'()')
        for match in list(re.finditer(r'(\b\w+\.pose\(\)|\bmatrices)\.(translate|scale)\(', text))[::-1]:
            marker=match[0]
            text = calls(text, marker, lambda args: marker+', '.join(args+(['0'] if match[2]=='translate' else ['1']))+')' if len(args)==2 else None)
        text = re.sub(r'(\b\w+\.pose\(\))\.rotate\(([^;]*?)\);', r'\1.mulPose(com.mojang.math.Axis.ZP.rotation(\2));', text)
        text = text.replace('extends Screen', 'extends net.cubeonclient.hud.port.LegacyScreen')
        text = text.replace('extends AbstractWidget', 'extends net.cubeonclient.hud.port.LegacyWidget')
        if 'net.minecraft.network.chat.FontDescription.Resource' in text:
            text = text.replace('import net.minecraft.network.chat.FontDescription.Resource;', '')
            text = re.sub(r'\bResource\b', 'ResourceLocation', text)
            text = calls(text, 'new ResourceLocation(', lambda args: args[0] if len(args)==1 and not args[0].startswith('"') else None)
        # NativeImage used ABGR before the ARGB API. Keep the full client's
        # color arithmetic in ARGB and convert only at pixel reads/writes.
        text = calls(text, 'new DynamicTexture(', lambda args: 'new DynamicTexture('+', '.join(args[1:])+')' if args[0].startswith('() ->') else None)
        for name in set(re.findall(r'\bNativeImage\s+(\w+)',text)):
            text = calls(text, name+'.setPixel(', lambda a:'net.cubeonclient.hud.port.ClassicDraw.pixel('+name+', '+', '.join(a)+')')
            text = calls(text, name+'.getPixel(', lambda a:'net.cubeonclient.hud.port.ClassicDraw.pixel('+name+', '+', '.join(a)+')')
        text = re.sub(r'([\w.]+)\.getWindow\(\)\.getGuiScale\(\)', r'(float)\1.getWindow().getGuiScale()', text)
        source.write_text(text)


def finalize(root):
    for source in root.rglob('*.java'):
        text=source.read_text()
        text=re.sub(r'^import net.minecraft.client.renderer.RenderPipelines;\n','',text,flags=re.M)
        for name in set(re.findall(r'\bGuiGraphics\s+(\w+)',text)):
            text=calls(text,name+'.fill(',lambda a:name+'.fill('+', '.join(a[1:])+')' if a[0].startswith('RenderPipelines.') else None)
        text=re.sub(r'([\w.]+\.pose\(\))\.setIdentity\(\)\.scale\(([^;]+)\);',r'\1.setIdentity(); \1.scale(\2, 1);',text)
        text=calls(text,'.withColor(',lambda a:'.withStyle(style -> style.withColor('+', '.join(a)+'))') if source.name in ('WaypointsModule.java','WaypointLinks.java') else text
        text=text.replace('import net.minecraft.client.KeyMapping.Category;','').replace('Category.MISC','"key.categories.misc"')
        text=text.replace('import net.minecraft.client.DeltaTracker;','')
        text=text.replace('DeltaTracker deltaTracker','float deltaTracker').replace('deltaTracker.getGameTimeDeltaPartialTick(true)','deltaTracker')
        text=text.replace('mc.debugEntries.isOverlayVisible() && mc.gui.getDebugOverlay().showDebugScreen()','mc.options.renderDebug')
        text=text.replace('net.fabricmc.fabric.api.client.rendering.v1.world.', 'net.fabricmc.fabric.api.client.rendering.v1.')
        text=text.replace('WorldRenderEvents.BeforeEntities','WorldRenderEvents.BeforeEntities')
        text=text.replace('.schedule(','.execute(')
        text=re.sub(r'(?<!\(float\))((?:net\.minecraft\.client\.)?Minecraft\.getInstance\(\)\.getWindow\(\)\.getGuiScale\(\))',r'(float)\1',text)
        text=text.replace('(float)mc.getWindow().getGuiScale()', '(int)mc.getWindow().getGuiScale()')
        text=text.replace('import net.minecraft.util.Util;','import net.minecraft.Util;')
        text=text.replace('net.minecraft.util.Util.', 'net.minecraft.Util.')
        text=text.replace('import com.mojang.blaze3d.textures.FilterMode;','')
        text=text.replace('super(() -> label, image);','super(image);')
        text=text.replace('this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);','this.setFilter(true, false);')
        text=re.sub(r'(\b[\w.]+)\.getPixels\(\)',r'net.cubeonclient.hud.port.ClassicDraw.pixels(\1)',text)
        text=text.replace('page.net.cubeonclient.hud.port.ClassicDraw.pixel(image,','net.cubeonclient.hud.port.ClassicDraw.pixel(page.image,')
        text=text.replace('import net.minecraft.client.gui.render.state.GuiRenderState;','')
        text=text.replace('new GuiRenderState(), 0, 0','net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource()')
        if source.name=='Fx.java':
            text=text.replace('import net.minecraft.world.item.component.ResolvableProfile;','').replace('Map<UUID, ResolvableProfile>', 'Map<UUID, com.mojang.authlib.GameProfile>')
            a=text.index('         ResourceLocation skin =');b=text.index('         skinFace(',a)
            text=text[:a]+'''         var info = net.minecraft.client.Minecraft.getInstance().getConnection() == null ? null : net.minecraft.client.Minecraft.getInstance().getConnection().getPlayerInfo(player);
         ResourceLocation skin = info == null ? net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkin(player) : info.getSkinLocation();
'''+text[b:]
            text=text.replace('g.pose().translate(popX / gui, popY / gui, 0).scale(popScale, popScale).translate(-popX / gui, -popY / gui);','g.pose().translate(popX / gui, popY / gui, 0); g.pose().scale(popScale, popScale, 1); g.pose().translate(-popX / gui, -popY / gui, 0);')
        if source.name=='FxText.java':
            text=text.replace('import com.mojang.blaze3d.textures.GpuTexture;','')
            a=text.index('            GpuTexture texture =');b=text.index('\n         }',a)
            text=text[:a]+'            page.texture.upload(); return true;'+text[b:]
        if source.name=='FastPulseSceneFrameMixin.java':
            text=text.replace('import net.cubeonclient.hud.performance.FastPulseTextBaking;','').replace('      FastPulseTextBaking.beginFrame();','')
        if source.name=='PerfContext.java':
            text=text.replace('var info = RenderSystem.getDevice();','var info = new Object();').replace('info.getRenderer()','org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_RENDERER)').replace('info.getVendor()','org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_VENDOR)').replace('info.getVersion()','org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_VERSION)').replace('info.getBackendName()','"OpenGL"')
        if source.name=='HudSampleItems.java':
            text='''package net.cubeonclient.hud.gui;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
public final class HudSampleItems {
 public static ItemStack stack(Item item, int durability) { return new ItemStack(item); }
}
'''
        source.write_text(text)


def native_calls(root):
    for source in root.rglob('*.java'):
        text=source.read_text()
        for old,new in {
            'import net.minecraft.world.scores.DisplaySlot;':'',
            'PlayerTeam team = mc.player.getTeam();':'var team = mc.player.getTeam();',
            'DisplaySlot slot = team == null ? null : DisplaySlot.teamColorToSlot(team.getColor());':'Integer slot = team == null || team.getColor().getId()<0 ? null : 3+team.getColor().getId();',
            'DisplaySlot.SIDEBAR':'1',
            'import net.minecraft.world.level.gamerules.GameRules;':'import net.minecraft.world.level.GameRules;',
            'import net.minecraft.core.component.DataComponents;':'',
            '(Boolean)player.level().getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION)':'player.level().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION)',
            '.getMainHandItem().get(DataComponents.FOOD)':'.getMainHandItem().getItem().getFoodProperties()',
            '.getOffhandItem().get(DataComponents.FOOD)':'.getOffhandItem().getItem().getFoodProperties()',
            'stack.get(DataComponents.FOOD)':'stack.getItem().getFoodProperties()',
            'food.nutrition()':'food.getNutrition()',
            'food.saturation()':'(food.getNutrition()*food.getSaturationModifier()*2)',
            '(stack, context, type, lines) ->':'(stack, type, lines) ->',
            'UUID.fromString(grant.uuid), grant.accessToken':'grant.uuid.replace("-", ""), grant.accessToken',
            'prepared.api().fetchProperties()':'prepared.api().getProperties()',
            'client.getChatListener().flushQueue()':'client.getChatListener().clearQueue()',
            'RealmsAvailabilityAccessor.cubeonclient$setFuture(null);':'',
            'import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;':'import net.minecraft.network.protocol.game.ClientboundPongResponsePacket;',
            'packet.playerId()':'packet.getPlayerId()',
            'packet.commonPlayerSpawnInfo().seed()':'packet.seed()',
            'packet.commonPlayerSpawnInfo().dimension()':'packet.dimension()',
            'packet.gameTime()':'packet.getGameTime()',
            'packet.sourceType().is(DamageTypes.GENERIC)':'net.minecraft.client.Minecraft.getInstance().level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolder(packet.sourceTypeId()).map(holder -> holder.is(DamageTypes.GENERIC)).orElse(false)',
            'edit.addFormatter(':'edit.setFormatter(',
            'edit.setTextShadow(false);':'',
        }.items():text=text.replace(old,new)
        text=text.replace('parent.resize(width, height);','parent.resize(minecraft, width, height);')
        text=text.replace('super.resize(this.minecraft.getWindow()', 'super.resize(this.minecraft, this.minecraft.getWindow()')
        text=text.replace('parent.renderBackground(g, -1, -1, delta);','parent.renderBackground(g);')
        text=text.replace('g.nextStratum();','g.flush(); g.pose().translate(0, 0, 100);')
        source.write_text(text)


def miscellaneous(root):
    for source in root.rglob('*.java'):
        text=source.read_text()
        for a,b in {
            'import net.minecraft.client.gui.screens.options.OptionsSubScreen;':'import net.minecraft.client.gui.screens.OptionsSubScreen;',
            'import net.minecraft.network.chat.FontDescription;':'',
            'LinearLayout.vertical()':'new LinearLayout(0,0,LinearLayout.Orientation.VERTICAL)',
            'new ChatScreen(WaypointsModule.shareLine(waypoint), false)':'new ChatScreen(WaypointsModule.shareLine(waypoint))',
            'window.getGuiScale()':'(float)window.getGuiScale()',
            'nativeImage.setPixelABGR(':'nativeImage.setPixelRGBA(',
            'profile.id()':'profile.getId()', 'profile.name()':'profile.getName()',
            '.getGameProfile().name()':'.getGameProfile().getName()',
            '.getInventory().getSelectedSlot()':'.getInventory().selected',
            'StringUtil.filterText(':'net.minecraft.SharedConstants.filterText(',
            'mc.getConnection().getPlayerInfoIgnoreCase(name)':'net.cubeonclient.hud.port.ClassicPlayers.find(name)',
            'moved.oldPosition()':'new Vec3(moved.xo,moved.yo,moved.zo)',
            'pause.showsPauseMenu()':'true',
            'data.isRealm()':'false',
            'import net.minecraft.client.multiplayer.TransferState;':'',
            ', TransferState unusedTransfer':'',
            'instance.getEffect().value()':'instance.getEffect()',
            'instance.getEffect().unwrapKey().map(key -> key.location().withPrefix("mob_effect/")).orElse(null)':'net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(instance.getEffect())',
            'net.cubeonclient.hud.port.ClassicDraw.pixels(this.corners)':'this.corners.getPixels()',
        }.items():text=text.replace(a,b)
        text=calls(text,'new FontDescription.Resource(',lambda a:', '.join(a))
        text=calls(text,'ConnectScreen.startConnecting(',lambda a:'ConnectScreen.startConnecting('+', '.join(a[:-1])+')' if len(a)==6 else None)
        text=text.replace('import net.minecraft.server.network.EventLoopGroupHolder;','')
        text=text.replace('pinger.pingServer(server, onSave, onDone, EventLoopGroupHolder.remote(client.options.useNativeTransport()))','pinger.pingServer(server, () -> { onSave.run(); onDone.run(); })')
        if source.name=='HitboxModule.java':
            a=text.index('   private static void refreshGameList()');b=text.index('   @Override',a)
            text=text[:a]+'''   private static void refreshGameList() {
      if(mc!=null)mc.getEntityRenderDispatcher().setRenderHitBoxes(showsHitboxes());
   }

'''+text[b:]
            text=text.replace('.addVertex(','.vertex(').replace('.setColor(','.color(').replace('.setNormal(','.normal(').replace('.setLineWidth(1.0F)','.endVertex()')
        if source.name=='ShortcutButton.java':text=text.replace('renderContents(', 'renderWidget(')
        source.write_text(text)


def remaining(root):
    for source in root.rglob('*.java'):
        text=source.read_text()
        text=text.replace('net.minecraft.resources.new ResourceLocation(', 'new net.minecraft.resources.ResourceLocation(')
        text=text.replace('import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId;', 'import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastIds;').replace('SystemToastId.', 'SystemToastIds.')
        text=text.replace('SystemToastIds.PERIODIC_NOTIFICATION','SystemToastIds.PERIODIC_NOTIFICATION')
        text=text.replace('camera.position()','camera.getPosition()').replace('client.getDeltaTracker().getGameTimeDeltaPartialTick(false)','client.getFrameTime()')
        text=text.replace('import net.minecraft.client.renderer.entity.player.AvatarRenderer;','import net.minecraft.client.renderer.entity.player.PlayerRenderer;').replace('AvatarRenderer<?>','PlayerRenderer').replace('AvatarRenderer','PlayerRenderer').replace('net.minecraft.client.renderer.entity.layers.WingsLayer','net.minecraft.client.renderer.entity.layers.ElytraLayer')
        text=text.replace('HudElementRegistry.addLast(new ResourceLocation("cubeon-client", "overlays"), CubeonHud::render);','net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(CubeonHud::render);').replace('import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;','')
        text=text.replace('deltaTracker.getGameTimeDeltaPartialTick(false)','deltaTracker')
        text=text.replace('player.resetItemActivation()', '((com.cubeon.client.mixin.EnemyHealthGameRendererAccessor)mc.gameRenderer).cubeon$popTicks(0)')
        text=text.replace('player.displayItemActivation(', 'mc.gameRenderer.displayItemActivation(')
        text=text.replace('player.itemActivation().tick()', '((com.cubeon.client.mixin.EnemyHealthGameRendererAccessor)game.gameRenderer).cubeon$popTicks(Math.max(0,((com.cubeon.client.mixin.EnemyHealthGameRendererAccessor)game.gameRenderer).cubeon$popTicks()-1))')
        if source.name=='SkinNative.java':
            text=text.replace('client.options.setModelPart(PARTS[i],(value&(1<<i))!=0);','if(client.options.isModelPartEnabled(PARTS[i])!=((value&(1<<i))!=0))client.options.toggleModelPart(PARTS[i]);')
            text=text.replace('client.options.setModelPart(PlayerModelPart.CAPE,(value&64)!=0);','if(client.options.isModelPartEnabled(PlayerModelPart.CAPE)!=((value&64)!=0))client.options.toggleModelPart(PlayerModelPart.CAPE);')
        source.write_text(text)


def finish(root):
    for source in root.rglob('*.java'):
        text=source.read_text()
        text=text.replace('client.getToastManager()','client.getToasts()').replace('minecraft.getToastManager()','minecraft.getToasts()')
        text=text.replace('mc.options.getMenuBackgroundBlurriness()','4').replace('g.blurBeforeThisStratum();','g.flush();net.cubeonclient.hud.render.MenuBlur.render();')
        text=text.replace('mc.isGameLoadFinished()','mc.getOverlay()==null')
        text=text.replace('AbstractWidget.playButtonClickSound(', 'net.cubeonclient.hud.port.ClassicSound.click(')
        text=text.replace('graphics.nextStratum();','graphics.flush();graphics.pose().translate(0,0,100);').replace('ctx.nextStratum();','ctx.flush();ctx.pose().translate(0,0,100);')
        text=text.replace('shortcuts[0].matches(event)','shortcuts[0].matches(event.key(),event.scancode())')
        text=text.replace('minecraft.hasShiftDown()', 'net.minecraft.client.gui.screens.Screen.hasShiftDown()')
        text=text.replace('mc.player.connection.getSeenPlayers().keySet()','mc.player.connection.getOnlinePlayerIds()')
        text=text.replace('mc.isNameBanned()','mc.getUser().getName().isBlank()')
        text=text.replace('effect.getEffect().value()','effect.getEffect()')
        text=text.replace('stack.has(DataComponents.MAP_ID)','stack.getItem() instanceof net.minecraft.world.item.MapItem')
        text=text.replace('          || stack.is(ItemTags.SPEARS)\n','').replace('          || stack.is(Items.MACE)\n','')
        text=text.replace('((com.cubeon.client.mixin.EnemyHealthGameRendererAccessor)mc.gameRenderer).cubeon$screenEffects().resetItemActivation()','((com.cubeon.client.mixin.EnemyHealthGameRendererAccessor)mc.gameRenderer).cubeon$popTicks(0)')
        text=text.replace('((com.cubeon.client.mixin.EnemyHealthGameRendererAccessor)mc.gameRenderer).cubeon$screenEffects().tick()','((com.cubeon.client.mixin.EnemyHealthGameRendererAccessor)game.gameRenderer).cubeon$popTicks(Math.max(0,((com.cubeon.client.mixin.EnemyHealthGameRendererAccessor)game.gameRenderer).cubeon$popTicks()-1))')
        text=text.replace('new LinearLayout(0,0,LinearLayout.Orientation.VERTICAL).spacing(4)','new LinearLayout(0,0,LinearLayout.Orientation.VERTICAL)')
        text=text.replace('|| stack.is(ItemTags.SPEARS)','').replace('|| stack.is(Items.MACE)','')
        if source.name=='PotionHUD.java':
            text=text.replace('net.cubeonclient.hud.port.ClassicDraw.sprite(graphics, Gui.getMobEffectSprite(layout.effects.get(i).getEffect()), x, rowY + (layout.rowHeight - 4 - 18) / 2, 18, 18)', 'graphics.blit(x,rowY+(layout.rowHeight-4-18)/2,0,18,18,mc.getMobEffectTextures().get(layout.effects.get(i).getEffect()))')
        if source.name=='SkinNative.java':
            text=text.replace('client.options.toggleModelPart(PARTS[i]);','client.options.toggleModelPart(PARTS[i],(value&(1<<i))!=0);').replace('client.options.toggleModelPart(PlayerModelPart.CAPE);','client.options.toggleModelPart(PlayerModelPart.CAPE,(value&64)!=0);')
        if source.name=='CubeonHud.java':
            text=text.replace('graphics.pose().mul(new org.joml.Matrix3x2f(pose.rightX(), pose.rightY(),\n                pose.downX(), pose.downY(), pose.originX(), pose.originY()));','graphics.pose().mulPoseMatrix(new org.joml.Matrix4f().m00(pose.rightX()).m01(pose.rightY()).m10(pose.downX()).m11(pose.downY()).m30(pose.originX()).m31(pose.originY()));')
        if source.name=='ShulkerTooltip.java':
            text=text.replace('public int getHeight(Font font)','public int getHeight()').replace('public void extractImage(Font font, int x, int y, int width, int height, GuiGraphics ctx)','public void renderImage(Font font,int x,int y,GuiGraphics ctx)')
            text=text.replace('this.colour.getTextureDiffuseColor()','net.cubeonclient.hud.port.ClassicDye.rgb(this.colour)')
            text=text.replace('ctx.renderTooltip(font, lines, 0, 0, new ShulkerTooltip.Beside(x, y), null)','((net.cubeonclient.hud.port.ClassicTooltipDraw)ctx).cubeon$tooltip(font,lines,0,0,new ShulkerTooltip.Beside(x,y))')
        source.write_text(text)


def java17(root):
    for source in root.rglob('*.java'):
        text = source.read_text()
        text = text.replace('Math.clamp(', 'net.minecraft.util.Mth.clamp(')
        text = re.sub(r'([\w.]+(?:\(\))?)\.getFirst\(\)', r'\1.get(0)', text)
        text = re.sub(r'([\w.]+(?:\(\))?)\.getLast\(\)', r'\1.get(\1.size()-1)', text)
        if source.name == 'HudOverlayScreen.java':
            text = text.replace('this.undoSteps.removeLast()', 'this.undoSteps.remove(this.undoSteps.size()-1)')
        source.write_text(text)
