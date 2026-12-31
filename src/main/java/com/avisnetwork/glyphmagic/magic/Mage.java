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

/** O que o mod sabe de cada jogador: mana, estilo, historia, magias descobertas e lugares marcados. As dez runas sao de todo mundo desde o comeco. */
public final class Mage {
   private static final Map<UUID, Mage> ALL = new HashMap<>();
   public double mana = 100.0;
   /** Verdadeiro no modo historia. */
   public boolean story;
   /** Capitulo da historia da 5.0 (0 = nunca comecou). */
   public int chapter;
   /** O resto da historia: contadores, escolhas, contrato, caminho de volta da Margem. */
   public CompoundTag tale = new CompoundTag();
   /** A ultima formula conjurada: os copistas adoram. */
   public String last = "";
   private final Map<Rune, Long> banned = new java.util.EnumMap<>(Rune.class);
   public final TreeSet<String> found = new TreeSet<>();
   public final List<CompoundTag> places = new ArrayList<>();
   /** Para onde a historia manda ir agora, ou null. */
   public CompoundTag goal;
   /** O Selo vestido: o amuleto guardado e se o elmo esta fechado; null quando nao veste. */
   public CompoundTag seal;
   private double style;
   private double shown = -1.0;
   private int free;
   private final List<String> recent = new ArrayList<>();
   private int clock;
   private int limit = 120;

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
         m.tale = t.getCompound("conto");
         m.chapter = m.tale.getInt("capitulo"); // a historia antiga (ate a 4.0) nao conta: esta e outra
         if (!t.contains("conto")) {
            m.story = false;
         }

         m.goal = t.contains("conto") && t.contains("alvo") ? t.getCompound("alvo") : null;
         m.seal = t.contains("selo") ? t.getCompound("selo") : null;
         t.getList("achadas", Tag.TAG_STRING).forEach(s -> m.found.add(s.getAsString()));
         t.getList("lugares", Tag.TAG_COMPOUND).forEach(s -> m.places.add((CompoundTag)s));
      }

      return m;
   }

   public CompoundTag write() {
      CompoundTag t = new CompoundTag();
      t.putDouble("mana", this.mana);
      t.putBoolean("historia", this.story);
      this.tale.putInt("capitulo", this.chapter);
      t.put("conto", this.tale.copy());
      if (this.goal != null) {
         t.put("alvo", this.goal);
      }

      if (this.seal != null) {
         t.put("selo", this.seal);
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

   /** Todas as runas funcionam, menos a que o Revisor riscou agora ha pouco. */
   public boolean knows(Rune r) {
      return !this.banned.containsKey(r);
   }

   public void ban(ServerPlayer p, Rune r, int ticks) {
      this.banned.put(r, p.server.overworld().getGameTime() + ticks);
      this.tell(p);
   }

   public void unban(ServerPlayer p) {
      if (!this.banned.isEmpty()) {
         this.banned.clear();
         this.tell(p);
      }
   }

   private void tell(ServerPlayer p) {
      CompoundTag t = new CompoundTag();
      int bits = 0;
      for (Rune r : this.banned.keySet()) {
         bits |= 1 << r.ordinal();
      }

      t.putInt("r", bits);
      Net.toPlayer(p, "rasura", t);
   }

   /** Quantos capitulos ja ficaram para tras. */
   public int done() {
      return Math.max(0, Math.min(com.avisnetwork.glyphmagic.story.Tale.END, this.chapter) - 1);
   }

   public int max(ServerPlayer p) {
      int n = 120 + 5 * this.done() + com.avisnetwork.glyphmagic.world.Gear.mana(p) + (com.avisnetwork.glyphmagic.world.RelicItem.has(p, Rune.ARCANO) ? 30 : 0);
      return this.seal != null ? (int)Math.round(n * Regalia.MANA) : n;
   }

   /** Forca das magias que vem da historia. */
   public double strength() {
      return 1.0 + 0.01 * this.done() + (this.tale.getInt("nulo") == 2 ? 0.15 : 0.0);
   }

   public void freeFor(int ticks) {
      this.free = Math.max(this.free, ticks);
   }

   public boolean spend(ServerPlayer p, double cost) {
      if (p.isCreative() || this.free > 0 || !Config.MANA.get()) {
         return true;
      }

      cost *= com.avisnetwork.glyphmagic.world.Gear.cost(p);
      if (this.mana < cost) {
         return false;
      }

      this.mana -= cost;
      return true;
   }

   public void gain(double v) {
      this.mana = Math.min(this.limit, this.mana + v);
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
      Regalia.tick(p);
      this.free = Math.max(0, this.free - 1);
      this.style = Math.max(0.0, this.style - 0.35 - this.style * 0.004);
      if (this.clock % 10 == 0) {
         this.limit = this.max(p);
         long now = p.server.overworld().getGameTime();
         if (this.banned.values().removeIf(t -> t <= now || t - now > 1200L)) {
            this.tell(p);
         }
      }

      this.gain(0.26 * Config.REGEN.get() * com.avisnetwork.glyphmagic.world.Gear.regen(p));
      this.mana = Math.min(this.mana, this.limit);
      if (++this.clock % 4 == 0) {
         double sum = Math.round(this.mana * 2) + Math.round(this.style / 4.0) * 10000.0 + (this.free > 0 ? 0.5 : 0.0);
         if (sum != this.shown) {
            this.shown = sum;
            CompoundTag t = new CompoundTag();
            t.putFloat("m", (float)this.mana);
            t.putFloat("x", this.limit);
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
