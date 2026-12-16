package net.cubeonclient.hud;

import com.cubeon.client.emotes.EmoteClient;
import com.cubeon.client.hud.CubeonHud;
import com.cubeon.client.hud.CubeonHudConfig;
import com.cubeon.client.hud.HudReadings;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.CollectSubmits;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.client.CubeOnCoreClient;
import net.cubeonclient.client.account.AccountDropdown;
import net.cubeonclient.hud.boot.FullSpeed;
import net.cubeonclient.hud.core.KeybindManager;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.ScreenBranding;
import net.cubeonclient.hud.modules.impl.hud.FPSModule;
import net.cubeonclient.hud.network.PingProbe;
import net.cubeonclient.hud.network.TpsTracker;
import net.cubeonclient.hud.performance.FrameStats;
import net.cubeonclient.hud.performance.PerfContext;
import net.cubeonclient.hud.render.BlockOverlayRenderer;
import net.cubeonclient.hud.render.RenderManager;
import net.cubeonclient.hud.render.SaturationOverlay;
import net.cubeonclient.hud.render.WaypointWorldRenderer;
import net.cubeonclient.hud.servers.ServerDrag;
import net.cubeonclient.hud.servers.ServerPreview;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CubeOnClientMod implements ClientModInitializer {
   public static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient");
   public static final String MOD_ID = "cubeon-client";
   public static final String MC_VERSION = "26.3";
   public static final String RELEASE_ID = "cubeon-v2";
   public static final String VERSION_LABEL = "CubeOn Client 2.0.0";
   private static CubeOnClientMod instance;
   private ModuleManager moduleManager;
   private KeybindManager keybindManager;
   private RenderManager renderManager;

   public static String getModVersion() {
      return FabricLoader.getInstance()
         .getModContainer("cubeon-client")
         .map(container -> container.getMetadata().getVersion().getFriendlyString())
         .orElse("1.0.0");
   }

   public void onInitializeClient() {
      instance = this;
      LOGGER.info("CubeOnClient initializing...");
      LOGGER.info("[FullSpeed] {}", FullSpeed.outcome());
      this.moduleManager = new ModuleManager();
      this.keybindManager = new KeybindManager();
      this.renderManager = new RenderManager();
      new CubeOnCoreClient().onInitializeClient();
      ServerDrag.install();
      ServerPreview.install();
      this.keybindManager.init();
      this.renderManager.init();
      SaturationOverlay.initializeTooltips();
      this.moduleManager.registerModules();
      CubeonHudConfig.load();
      CubeonHud.register();
      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         HudReadings.tick();
         EmoteClient.tick();
      });
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         TpsTracker.SERVER.setPaused(client.hasSingleplayerServer() && client.isPaused());
         if (client.getConnection() == null) {
            TpsTracker.SERVER.reset();
            PingProbe.CLIENT.reset();
         }

         if (FullSpeed.handBack(client.gui.overlay() == null)) {
            LOGGER.info("[FullSpeed] {}", FullSpeed.outcome());
         }

         if (client.player != null) {
            this.moduleManager.onTick();
         } else {
            FPSModule.releaseLevel();
            SaturationOverlay.release();
         }
      });
      LevelRenderEvents.COLLECT_SUBMITS.register(BlockOverlayRenderer::onCollectSubmits);
      LevelRenderEvents.COLLECT_SUBMITS.register(WaypointWorldRenderer::onCollectSubmits);
      LevelRenderEvents.COLLECT_SUBMITS.register((CollectSubmits)context -> FrameStats.frame());
      ClientPlayConnectionEvents.JOIN.register((Join)(handler, sender, client) -> PerfContext.lookForLauncher());
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(_handler, _client) -> {
         _client.execute(() -> {
            try {
               String played = FrameStats.endSession();
               if (played != null) {
                  LOGGER.info("[FrameStats] {}", played);
                  LOGGER.info("[FrameStats] {}", PerfContext.line());
               }
            } catch (RuntimeException | LinkageError | AssertionError failure) {
               LOGGER.warn("[FrameStats] could not be summed up", failure);
            }
         });
      });
      LOGGER.info("CubeOnClient initialized!");
   }

   public static CubeOnClientMod getInstance() {
      return instance;
   }

   public ModuleManager getModuleManager() {
      return this.moduleManager;
   }

   public RenderManager getRenderManager() {
      return this.renderManager;
   }
}
