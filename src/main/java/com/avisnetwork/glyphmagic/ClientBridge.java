package com.avisnetwork.glyphmagic;

import com.avisnetwork.glyphmagic.network.FxMessage;
import com.avisnetwork.glyphmagic.network.ShieldSyncMessage;
import java.util.function.Consumer;

public final class ClientBridge {
   public static Runnable openTome = () -> {};
   public static Consumer<ShieldSyncMessage> shieldSync = m -> {};
   public static Consumer<byte[]> customSpellData = m -> {};
   public static Consumer<FxMessage> fx = m -> {};

   private ClientBridge() {
   }
}
