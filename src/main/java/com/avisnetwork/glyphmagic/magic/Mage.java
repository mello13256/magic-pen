package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.Config;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.Net;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** O que o mod sabe de cada jogador: mana, estilo, historia, magias descobertas e lugares marcados. */
public final class Mage {
   private static final Map<UUID, Mage> ALL = new HashMap<>();
   public double mana = 100.0;
   /** Verdadeiro no modo historia: as runas precisam ser conquistadas. */
   public boolean story;
   public int runes = 0xFF;
   public int chapter;
   public final TreeSet<String> found = new TreeSet<>();
   public final List<CompoundTag> places = new ArrayList<>();
   /** Para onde a historia manda ir agora, ou null. */
   public CompoundTag goal;
   private double style;
   private double shown = -1.0;
   private int free;
   private final List<String> recent = new ArrayList<>();
   private int clock;

   private Mage() {
   }

   public static Mage of(ServerPlayer p) {
      return ALL.computeIfAbsent(p.getUUID(), k -> load(p));
   }

   public static void forget(ServerPlayer p) {
      Mage m = ALL.remove(p.getUUID());
      if (m != null) {
         m.save(p);
      }
   }

   private static CompoundTag root(ServerPlayer p) {
      CompoundTag data = p.getPersistentData();
      if (!data.contains(Player.PERSISTED_NBT_TAG)) {
         data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
      }

      return data.getCompound(Player.PERSISTED_NBT_TAG);
   }

   private static Mage load(ServerPlayer p) {
      Mage m = new Mage();
      CompoundTag t = root(p).getCompound("glyphmagic");
      if (t.contains("mana")) {
         m.mana = t.getDouble("mana");
         m.story = t.getBoolean("historia");
         m.runes = t.getInt("runas");
         m.chapter = t.getInt("capitulo");
         m.goal = t.contains("alvo") ? t.getCompound("alvo") : null;
         t.getList("achadas", Tag.TAG_STRING).forEach(s -> m.found.add(s.getAsString()));
         t.getList("lugares", Tag.TAG_COMPOUND).forEach(s -> m.places.add((CompoundTag)s));
      }

      return m;
   }

   public CompoundTag write() {
      CompoundTag t = new CompoundTag();
      t.putDouble("mana", this.mana);
      t.putBoolean("historia", this.story);
      t.putInt("runas", this.runes);
      t.putInt("capitulo", this.chapter);
      if (this.goal != null) {
         t.put("alvo", this.goal);
      }

      ListTag l = new ListTag();
      this.found.forEach(s -> l.add(StringTag.valueOf(s)));
      t.put("achadas", l);
      ListTag q = new ListTag();
      q.addAll(this.places);
      t.put("lugares", q);
      return t;
   }

   public void save(ServerPlayer p) {
      root(p).put("glyphmagic", this.write());
   }

   /** Guarda e conta tudo para o cliente. */
   public void sync(ServerPlayer p) {
      this.save(p);
      Net.toPlayer(p, "mago", this.write());
      this.shown = -1.0;
   }

   public boolean knows(Rune r) {
      return !this.story || (this.runes >> r.ordinal() & 1) == 1;
   }

   public int max() {
      return this.story ? 60 + 10 * Integer.bitCount(this.runes & 0xFF) + (this.chapter >= 11 ? 40 : 0) : 120;
   }

   public void freeFor(int ticks) {
      this.free = Math.max(this.free, ticks);
   }

   public boolean spend(ServerPlayer p, double cost) {
      if (p.isCreative() || this.free > 0 || !Config.MANA.get()) {
         return true;
      }

      if (this.mana < cost) {
         return false;
      }

      this.mana -= cost;
      return true;
   }

   public void gain(double v) {
      this.mana = Math.min(this.max(), this.mana + v);
   }

   /** Variar as magias e fazer reacoes sobe o estilo; estilo devolve mana. */
   void style(ServerPlayer p, Formula f, float damage, String reaction, boolean kill) {
      int same = 0;
      for (String s : this.recent) {
         if (s.equals(f.id)) {
            same++;
         }
      }

      if (this.recent.isEmpty() || !this.recent.get(this.recent.size() - 1).equals(f.id)) {
         this.recent.add(f.id);
         if (this.recent.size() > 6) {
            this.recent.remove(0);
         }
      }

      double pts = (2.0 + damage) * (same > 1 ? 0.35 : 1.0) + (reaction != null ? 45.0 : 0.0) + (kill ? 30.0 : 0.0);
      this.style = Math.min(1000.0, this.style + pts);
      this.gain(pts * 0.035 + (kill ? 4.0 : 0.0));
      if (reaction != null || kill) {
         CompoundTag t = new CompoundTag();
         t.putString("t", reaction != null ? "Reação: " + reaction : "Derrotado");
         t.putInt("c", reaction != null ? f.c2() : 0xFFFFFF);
         Net.toPlayer(p, "estilo", t);
      }
   }

   public void tick(ServerPlayer p) {
      this.free = Math.max(0, this.free - 1);
      this.style = Math.max(0.0, this.style - 0.35 - this.style * 0.004);
      this.gain(0.22 * Config.REGEN.get() * (this.story ? 1.0 : 1.15));
      if (++this.clock % 4 == 0) {
         double sum = Math.round(this.mana * 2) + Math.round(this.style / 4.0) * 10000.0 + (this.free > 0 ? 0.5 : 0.0);
         if (sum != this.shown) {
            this.shown = sum;
            CompoundTag t = new CompoundTag();
            t.putFloat("m", (float)this.mana);
            t.putFloat("x", this.max());
            t.putFloat("s", (float)this.style);
            t.putBoolean("f", this.free > 0 || p.isCreative() || !Config.MANA.get());
            Net.toPlayer(p, "mana", t);
         }
      }

      if (this.clock % 100 == 0) {
         this.save(p);
      }
   }
}
