package net.cubeonclient.hud;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CubeOnClient implements ModInitializer {
   public static final String MOD_ID = "cubeon-client";
   public static final Logger LOGGER = LoggerFactory.getLogger("cubeon-client");

   public void onInitialize() {
      LOGGER.info("Hello Fabric world!");
   }
}
