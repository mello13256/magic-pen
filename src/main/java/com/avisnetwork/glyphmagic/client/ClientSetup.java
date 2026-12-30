package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.ClientBridge;
import net.minecraft.client.Minecraft;

public final class ClientSetup {
   private ClientSetup() {
   }

   public static void init() {
      ClientBridge.openTome = ClientSetup::openTome;
      ClientBridge.shieldSync = m -> ShieldBubbleRenderer.onSync(m.entityId, m.ticks);
      ClientBridge.customSpellData = CustomSpellsClient::onServerData;
      ClientBridge.fx = FxRenderer::add;
   }

   public static void openTome() {
      ClientCompat.setScreen(Minecraft.getInstance(), new TomeScreen());
   }
}
