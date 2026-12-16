package net.cubeonclient.client;

import com.cubeon.client.Bridge;
import com.cubeon.client.cosmetics.CosmeticsClient;
import com.cubeon.client.skins.CapeAnimation;
import com.cubeon.client.skins.LiveSkin;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CubeOnCoreClient implements ClientModInitializer {
   public static final Logger LOGGER = LoggerFactory.getLogger("Cubeon Client");

   @Override
   public void onInitializeClient() {
      Bridge bridge = Bridge.get();
      bridge.setGameDirectory(FabricLoader.getInstance().getGameDir());
      bridge.setCapeSink(appearance -> {
         CapeAnimation.accept(appearance);
         LiveSkin.accept(appearance);
      });
      bridge.setToastSink(notice -> {
         Minecraft client = Minecraft.getInstance();
         client.execute(() -> SystemToast.add(client.gui.toastManager(), SystemToastId.PERIODIC_NOTIFICATION,
            Component.literal("Cubeon Client"), Component.literal(notice.text())));
      });
      CosmeticsClient.register();
      bridge.start();
   }
}
