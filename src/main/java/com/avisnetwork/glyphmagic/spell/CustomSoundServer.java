package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.custom.CustomLimits;
import com.avisnetwork.glyphmagic.custom.CustomSpellCodec;
import com.avisnetwork.glyphmagic.custom.SoundIds;
import com.avisnetwork.glyphmagic.custom.CustomSpellCodec.Message;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToClient;
import com.avisnetwork.glyphmagic.platform.Platform;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class CustomSoundServer {
   private static final long CACHE_BYTES = 67108864L;
   private static final LinkedHashMap<String, byte[]> DATA = new LinkedHashMap(16, 0.75F, true);
   private static long cached;
   private static final Map<UUID, CustomSoundServer.Upload> UPLOADS = new HashMap();
   private static final Map<UUID, Set<String>> OWN = new HashMap();
   private static final Map<UUID, Set<String>> DELIVERED = new HashMap();

   private CustomSoundServer() {
   }

   static void onPiece(ServerPlayer player, Message m) {
      CustomLimits limits = CustomSpellServer.limitsFor(player);
      UUID id = player.m_20148_();
      if (limits.allowCustom && limits.allowCustomSounds && m.total <= limits.maxSoundBytes) {
         Set<String> own = (Set<String>)OWN.computeIfAbsent(id, k -> new HashSet());
         CustomSoundServer.Upload u = (CustomSoundServer.Upload)UPLOADS.get(id);
         if (m.offset == 0) {
            if (DATA.containsKey(m.hash)) {
               own.add(m.hash);
               UPLOADS.remove(id);
               return;
            }

            if (own.size() >= 50 && !own.contains(m.hash)) {
               return;
            }

            u = new CustomSoundServer.Upload(m.hash, m.total);
            UPLOADS.put(id, u);
         }

         if (u != null && u.hash.equals(m.hash) && u.total == m.total && u.bytes.size() == m.offset) {
            u.bytes.write(m.data, 0, m.data.length);
            if (u.bytes.size() >= u.total) {
               UPLOADS.remove(id);
               byte[] data = u.bytes.toByteArray();
               if (SoundIds.hashOf(data).equals(u.hash)) {
                  own.add(u.hash);
                  store(u.hash, data);
               }
            }
         } else {
            UPLOADS.remove(id);
         }
      } else {
         UPLOADS.remove(id);
      }
   }

   private static void store(String hash, byte[] data) {
      if (!DATA.containsKey(hash)) {
         DATA.put(hash, data);
         cached += data.length;
         Iterator<Entry<String, byte[]>> it = DATA.entrySet().iterator();

         while (cached > 67108864L && it.hasNext()) {
            Entry<String, byte[]> e = (Entry<String, byte[]>)it.next();
            if (!((String)e.getKey()).equals(hash)) {
               cached = cached - ((byte[])e.getValue()).length;
               it.remove();
            }
         }
      }
   }

   static boolean play(ServerLevel level, ServerPlayer caster, String id, Vec3 at, Object fallback, float volume, float pitch) {
      String hash = SoundIds.hash(id);
      if (hash == null) {
         return false;
      }

      CustomLimits limits = CustomSpellServer.limitsFor(caster);
      byte[] data = limits.allowCustomSounds ? (byte[])DATA.get(hash) : null;
      byte[] play = CustomSpellCodec.soundPlay(hash, at.f_82479_, at.f_82480_, at.f_82481_, volume, pitch);
      double range = 16.0F * Math.max(1.0F, volume);
      if (data == null) {
         level.m_6263_(caster, at.f_82479_, at.f_82480_, at.f_82481_, Sounds.v(fallback), SoundSource.PLAYERS, volume, pitch);
         if (Mc.level(caster) == level && caster.m_20275_(at.f_82479_, at.f_82480_, at.f_82481_) < range * range) {
            send(caster, play);
         }

         return true;
      } else {
         for (ServerPlayer p : level.m_6907_()) {
            if (!(p.m_20275_(at.f_82479_, at.f_82480_, at.f_82481_) > range * range)) {
               if (p != caster) {
                  Set<String> got = (Set<String>)DELIVERED.computeIfAbsent(p.m_20148_(), k -> new HashSet());
                  if (got.add(hash)) {
                     for (byte[] piece : CustomSpellCodec.soundPieces(false, hash, data)) {
                        send(p, piece);
                     }
                  }
               }

               send(p, play);
            }
         }

         return true;
      }
   }

   private static void send(ServerPlayer player, byte[] data) {
      Platform.get().sendToPlayer(player, new ToClient(data));
   }

   public static void forget(UUID id) {
      UPLOADS.remove(id);
      OWN.remove(id);
      DELIVERED.remove(id);
   }

   public static void clear() {
      DATA.clear();
      cached = 0L;
      UPLOADS.clear();
      OWN.clear();
      DELIVERED.clear();
   }

   private static final class Upload {
      final String hash;
      final int total;
      final ByteArrayOutputStream bytes;

      Upload(String hash, int total) {
         this.hash = hash;
         this.total = total;
         this.bytes = new ByteArrayOutputStream(total);
      }
   }
}
