package com.afosiio.depths;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

// Starts the test game on OpenGL or Vulkan, whichever GRAPHICS asks for.
public final class Graphics implements PreLaunchEntrypoint {
   @Override
   public void onPreLaunch() {
      String want = System.getenv("GRAPHICS");
      if (want != null) {
         try {
            Files.write(FabricLoader.getInstance().getGameDir().resolve("options.txt"), List.of("version:999999", "preferredGraphicsBackend:\"" + want + "\""));
         } catch (IOException e) {
            throw new RuntimeException(e);
         }
      }
   }
}
