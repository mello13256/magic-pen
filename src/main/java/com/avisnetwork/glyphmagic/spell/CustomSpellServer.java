package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.compat.McServer;
import com.avisnetwork.glyphmagic.custom.CustomLimits;
import com.avisnetwork.glyphmagic.custom.CustomSpell;
import com.avisnetwork.glyphmagic.custom.CustomSpellCodec;
import com.avisnetwork.glyphmagic.custom.CustomSpellCodec.Message;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToClient;
import com.avisnetwork.glyphmagic.platform.Platform;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;

public final class CustomSpellServer {
   public static final double NEARBY = 32.0;
   private static final int SHARE_COOLDOWN_TICKS = 60;
   private static final Map<UUID, CustomSpell[]> SPELLS = new HashMap();
   private static final Map<UUID, Long> LAST_SHARE = new HashMap();

   private CustomSpellServer() {
   }

   public static CustomLimits limitsFor(ServerPlayer player) {
      return GlyphConfig.customLimits(Mc.server(player).m_6982_(), McServer.isOpOrHost(player));
   }

   public static void onLogin(ServerPlayer player) {
      send(player, CustomSpellCodec.hello(limitsFor(player)));
   }

   public static void forget(UUID id) {
      SPELLS.remove(id);
      LAST_SHARE.remove(id);
      CustomSoundServer.forget(id);
   }

   public static void clear() {
      SPELLS.clear();
      LAST_SHARE.clear();
      CustomSoundServer.clear();
   }

   static CustomSpell get(ServerPlayer player, int index) {
      CustomSpell[] list = (CustomSpell[])SPELLS.get(player.m_20148_());
      return list != null && index >= 0 && index < list.length ? list[index] : null;
   }

   public static void onData(ServerPlayer player, byte[] data) {
      Message m;
      try {
         m = CustomSpellCodec.readServerbound(data);
      } catch (Exception e) {
         GlyphMagic.LOGGER.debug("Dropped a malformed custom spell message from {}: {}", player.m_7755_().getString(), e.toString());
         return;
      }

      if (m.type == 1) {
         CustomSpell[] list = (CustomSpell[])SPELLS.get(player.m_20148_());
         if (m.offset == 0 || list == null || list.length != m.total) {
            list = new CustomSpell[m.total];
            SPELLS.put(player.m_20148_(), list);
         }

         for (int i = 0; i < m.spells.size(); i++) {
            CustomSpell s = (CustomSpell)m.spells.get(i);
            s.drawings.clear();
            list[m.offset + i] = s;
         }
      } else if (m.type == 2) {
         share(player, m.spell, m.scope);
      } else if (m.type == 4) {
         CustomSoundServer.onPiece(player, m);
      } else if (m.type == 3) {
         if (!player.m_6084_() || player.m_5833_() || !SpellCaster.cooldownReady(player)) {
            return;
         }

         m.spell.drawings.clear();
         CustomSpellCaster.run(player, Mc.serverLevel(player), m.spell, player.m_20154_(), player.m_146892_().m_82549_(player.m_20154_().m_82490_(0.4)));
      }
   }

   private static void share(ServerPlayer player, CustomSpell spell, int scope) {
      CustomLimits limits = limitsFor(player);
      if (limits.allowCustom && limits.allowSharing) {
         if (!spell.drawings.isEmpty()) {
            long now = Mc.serverLevel(player).m_46467_();
            Long last = (Long)LAST_SHARE.get(player.m_20148_());
            if (last != null && now >= last && now - last < 60L) {
               Mc.actionBar(player, Mc.tr("message.glyphmagic.custom.share_wait").m_130940_(ChatFormatting.GRAY));
            } else {
               LAST_SHARE.put(player.m_20148_(), now);
               String from = player.m_7755_().getString();
               byte[] offer = CustomSpellCodec.offer(from, spell);
               int sent = 0;

               for (ServerPlayer other : Mc.server(player).m_6846_().m_11314_()) {
                  if (other != player && (scope != 0 || Mc.level(other) == Mc.level(player) && !(other.m_20280_(player) > 1024.0))) {
                     send(other, offer);
                     sent++;
                  }
               }

               if (sent == 0) {
                  Mc.actionBar(
                     player,
                     Mc.tr(scope == 0 ? "message.glyphmagic.custom.share_nobody_near" : "message.glyphmagic.custom.share_nobody")
                        .m_130940_(ChatFormatting.GRAY)
                  );
               } else {
                  Mc.actionBar(player, Mc.tr("message.glyphmagic.custom.shared", spell.name, sent).m_130940_(ChatFormatting.LIGHT_PURPLE));
               }
            }
         }
      } else {
         Mc.actionBar(player, Mc.tr("message.glyphmagic.custom.share_disabled").m_130940_(ChatFormatting.RED));
      }
   }

   private static void send(ServerPlayer player, byte[] data) {
      Platform.get().sendToPlayer(player, new ToClient(data));
   }
}
