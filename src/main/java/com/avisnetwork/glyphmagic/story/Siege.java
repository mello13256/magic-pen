package com.avisnetwork.glyphmagic.story;

import com.avisnetwork.glyphmagic.Config;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.magic.Casting;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.world.MagicBlocks;
import com.avisnetwork.glyphmagic.world.Margin;
import com.avisnetwork.glyphmagic.world.OrbItem;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Lutas em ondas: a defesa da Brasa, a guarda das Ancoras e os Rasgos que se abrem no ar. E o enigma dos pedestais. */
public final class Siege {
   public static final int EMBER = 0, ANCHOR = 1, RIFT = 2;
   private static final List<Siege> ALL = new ArrayList<>();
   private static final String TAG = "glyphmagic_cerco";
   private final ServerLevel level;
   private final BlockPos at;
   private final int kind, waves;
   private final List<Mob> mobs = new ArrayList<>();
   private final ServerBossEvent bar;
   private int wave, rest = 60, age, alone, stuck;
   private float life = 100.0F;
   private boolean over;

   private Siege(ServerLevel level, BlockPos at, int kind, int waves) {
      this.level = level;
      this.at = at;
      this.kind = kind;
      this.waves = waves;
      this.bar = new ServerBossEvent(Component.literal(""), kind == EMBER ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
   }

   public static void clear() {
      ALL.forEach(s -> {
         s.bar.removeAllPlayers();
         s.mobs.forEach(m -> m.discard());
      });
      ALL.clear();
   }

   public static boolean at(ServerLevel l, BlockPos p) {
      return ALL.stream().anyMatch(s -> s.level == l && s.at.equals(p));
   }

   public static int running() {
      return ALL.size();
   }

   /** So para os testes: acaba com a onda atual. */
   public static void sweep() {
      ALL.forEach(s -> {
         s.mobs.forEach(m -> m.discard());
         s.rest = Math.min(s.rest, 2);
      });
   }

   // ---- quem comeca ----

   private static boolean peace(ServerPlayer p) {
      if (p.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
         Casting.say(p, "§7No modo pacífico ninguém aparece para brigar");
         return true;
      }

      return false;
   }

   public static void ember(ServerPlayer p, BlockPos at, int state) {
      ServerLevel l = p.serverLevel();
      if (state == 2) {
         Casting.say(p, "§6A Brasa está em paz. Amanhã eles tentam de novo");
      } else if (state == 1 && at(l, at)) {
         Casting.say(p, "§cDefenda a Brasa!");
      } else if (!peace(p)) {
         l.setBlockAndUpdate(at, l.getBlockState(at).setValue(MagicBlocks.Ember.STATE, 1));
         ALL.add(new Siege(l, at, EMBER, 4));
         Story.say(p, "Eles sentiram a Brasa. Quatro ondas, pelo barulho. Não deixa ninguém encostar nela!");
         Fx.sound(l, Vec3.atCenterOf(at), SoundEvents.RAID_HORN.value(), 6.0, 1.0);
      }
   }

   public static void anchor(ServerPlayer p, BlockPos at) {
      ServerLevel l = p.serverLevel();
      if (at(l, at)) {
         Casting.say(p, "§dOs guardas ainda estão de pé");
      } else if (!peace(p)) {
         l.setBlockAndUpdate(at, l.getBlockState(at).setValue(MagicBlocks.Anchor.AWAKE, true));
         ALL.add(new Siege(l, at, ANCHOR, 2));
         Fx.sound(l, Vec3.atCenterOf(at), SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.6, 0.6);
         new Fx(FxMsg.SHOCK, Vec3.atCenterOf(at)).size(9.0).color(0x8A5CFF, 0xE8C27A).life(20).send(l);
      }
   }

   /** Um rasgo se abre perto do jogador. */
   public static boolean rift(ServerPlayer p, int waves) {
      ServerLevel l = p.serverLevel();
      if (l.getDifficulty() == Difficulty.PEACEFUL) {
         return false;
      }

      for (int i = 0; i < 14; i++) {
         double a = p.getRandom().nextDouble() * 6.283, d = 11.0 + p.getRandom().nextDouble() * 8.0;
         BlockPos q = BlockPos.containing(p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d);
         q = floor(l, q, 9);
         if (q != null) {
            ALL.add(new Siege(l, q.above(2), RIFT, waves));
            Vec3 at = Vec3.atCenterOf(q.above(2));
            new Fx(FxMsg.SHOCK, at).size(10.0).color(0x8A5CFF, 0xFFFFFF).life(24).send(l);
            Fx.sound(l, at, SoundEvents.END_PORTAL_SPAWN, 1.0, 1.4);
            Fx.sound(l, at, SoundEvents.WARDEN_SONIC_CHARGE, 1.6, 0.7);
            return true;
         }
      }

      return false;
   }

   /** Um lugar com chao e dois blocos de ar, perto da altura pedida. */
   private static BlockPos floor(ServerLevel l, BlockPos p, int range) {
      for (int d = 0; d <= range; d++) {
         for (int s = 1; s >= -1; s -= 2) {
            BlockPos q = p.above(d * s);
            if (l.getBlockState(q.below()).blocksMotion() && !l.getBlockState(q).blocksMotion() && !l.getBlockState(q.above()).blocksMotion() && l.getFluidState(q).isEmpty()) {
               return q;
            }
         }
      }

      return null;
   }

   /** Filhote de borrao tambem conta para a onda. */
   static void child(Mob parent, Mob kid) {
      for (Siege s : ALL) {
         if (s.mobs.contains(parent)) {
            s.mobs.add(kid);
            return;
         }
      }
   }

   // ---- o andamento ----

   public static void tick(MinecraftServer srv) {
      for (Siege s : new ArrayList<>(ALL)) {
         s.step();
         if (s.over) {
            s.bar.removeAllPlayers();
            ALL.remove(s);
         }
      }

      // De noite, de vez em quando, o mundo rasga sozinho.
      if (Config.RIFTS.get() && srv.getTickCount() % 1200 == 600) {
         for (ServerPlayer p : srv.getPlayerList().getPlayers()) {
            ServerLevel l = p.serverLevel();
            if (!p.isCreative() && !p.isSpectator() && l == srv.overworld() && l.isNight() && l.canSeeSky(p.blockPosition().above()) && p.getRandom().nextInt(9) == 0 && ALL.stream().noneMatch(s -> s.level == l && s.at.closerThan(p.blockPosition(), 120.0)) && com.avisnetwork.glyphmagic.magic.Mage.of(p).found.size() >= 12) {
               if (rift(p, 2)) {
                  Story.say(p, "Ouviu isso? Um rasgo. Fecha antes que saia mais coisa!");
               }
            }
         }
      }
   }

   private void step() {
      this.age++;
      Vec3 mid = Vec3.atCenterOf(this.at);
      List<ServerPlayer> near = new ArrayList<>();
      for (ServerPlayer p : this.level.players()) {
         if (p.isAlive() && !p.isSpectator() && p.distanceToSqr(mid) < 56.0 * 56.0) {
            near.add(p);
         }
      }

      new ArrayList<>(this.bar.getPlayers()).stream().filter(p -> !near.contains(p)).forEach(this.bar::removePlayer);
      near.forEach(this.bar::addPlayer);
      if (near.isEmpty()) {
         if (++this.alone > 400) {
            this.lose(near, false);
         }

         return;
      }

      this.alone = 0;
      if (this.kind == RIFT && this.age % 80 == 1) {
         new Fx(FxMsg.HOLE, mid).size(0.8).to(new Vec3(0.3, 1.0, 0.2)).color(0x8A5CFF, 0xFFE8FF).life(84).send(this.level);
      }

      this.mobs.removeIf(m -> m.isRemoved() || !m.isAlive());
      if (this.kind == EMBER && this.age % 10 == 0) {
         int close = 0;
         for (Mob m : this.mobs) {
            if (m.position().distanceTo(mid) < 3.4) {
               close++;
               new Fx(FxMsg.THREAD, mid).to(m).size(0.09).color(0xFFB84A, 0x8A5CFF).life(12).send(this.level);
            }
         }

         if (close > 0) {
            this.life -= close * 1.1F;
            Fx.sound(this.level, mid, SoundEvents.FIRE_EXTINGUISH, 0.4, 1.4);
            if (this.life <= 0.0F) {
               this.lose(near, true);
               return;
            }
         }
      }

      if (this.mobs.isEmpty()) {
         if (this.wave >= this.waves) {
            this.win(near);
            return;
         }

         if (--this.rest <= 0) {
            this.wave++;
            this.rest = 70;
            this.stuck = 0;
            this.spawn(near);
         }
      } else if (++this.stuck > 1100) { // alguem se perdeu num buraco: a onda nao pode travar
         for (Mob m : this.mobs) {
            m.teleportTo(near.get(0).getX(), near.get(0).getY() + 1.0, near.get(0).getZ());
         }

         this.stuck = 600;
      }

      if (this.age % 40 == 0) {
         for (Mob m : this.mobs) {
            if (this.kind == EMBER && m.getTarget() == null && m.position().distanceTo(mid) > 2.6) {
               m.getNavigation().moveTo(mid.x, mid.y, mid.z, 1.1);
            } else if (this.kind != EMBER && m.getTarget() == null) {
               m.setTarget(near.get(0));
            }
         }
      }

      String wave = "Onda " + Math.max(1, this.wave) + " de " + this.waves;
      this.bar.setName(Component.literal(this.kind == EMBER ? "Brasa Viva   " + wave + "   " + Math.round(this.life) + "%" : (this.kind == ANCHOR ? "Âncora   " : "Rasgo   ") + wave + (this.mobs.isEmpty() ? "" : "   faltam " + this.mobs.size())));
      this.bar.setProgress(Math.max(0.0F, Math.min(1.0F, this.kind == EMBER ? this.life / 100.0F : (this.wave - (this.mobs.isEmpty() ? 0.0F : 0.5F)) / this.waves)));
   }

   private void spawn(List<ServerPlayer> near) {
      int crowd = Math.min(4, near.size()) - 1;
      List<EntityType<? extends Mob>> l = new ArrayList<>();
      if (this.kind == EMBER) {
         boolean cold = Margin.is(this.level);
         for (int i = 0; i < 3 + this.wave + crowd * 2; i++) {
            l.add(cold || i % 3 == 0 ? Things.BLOT.get() : i % 3 == 1 ? EntityType.ZOMBIE : this.wave > 2 ? EntityType.VINDICATOR : EntityType.HUSK);
         }

         for (int i = 0; i < this.wave / 2 + crowd; i++) {
            l.add(this.wave == this.waves && i == 0 ? Things.SCRIBE.get() : Things.MOTH.get());
         }
      } else if (this.kind == ANCHOR) {
         for (int i = 0; i < this.wave + crowd; i++) {
            l.add(Things.SCRIBE.get());
         }

         for (int i = 0; i < 3 + crowd; i++) {
            l.add(i % 2 == 0 ? Things.BLOT.get() : Things.MOTH.get());
         }
      } else {
         for (int i = 0; i < 2 + this.wave + crowd; i++) {
            l.add(i % 3 == 2 ? Things.MOTH.get() : Things.BLOT.get());
         }
      }

      Vec3 mid = Vec3.atCenterOf(this.at);
      for (EntityType<? extends Mob> t : l) {
         Mob m = t.create(this.level);
         if (m == null) {
            continue;
         }

         BlockPos q = null;
         for (int i = 0; i < 16 && q == null; i++) {
            double a = this.level.random.nextDouble() * 6.283, d = this.kind == EMBER ? 13.0 + this.level.random.nextDouble() * 7.0 : 3.0 + this.level.random.nextDouble() * 5.0;
            q = floor(this.level, BlockPos.containing(mid.x + Math.cos(a) * d, mid.y, mid.z + Math.sin(a) * d), 10);
         }

         q = q == null ? this.at.above() : q;
         m.moveTo(q.getX() + 0.5, q.getY() + 0.1, q.getZ() + 0.5, this.level.random.nextFloat() * 360.0F, 0.0F);
         m.setPersistenceRequired();
         m.addTag(TAG);
         m.finalizeSpawn(this.level, this.level.getCurrentDifficultyAt(q), net.minecraft.world.entity.MobSpawnType.EVENT, null, null);
         if (t == EntityType.VINDICATOR) {
            m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
         } else if (t == EntityType.ZOMBIE || t == EntityType.HUSK) {
            m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); // nao pega fogo de dia
            m.setDropChance(EquipmentSlot.HEAD, 0.0F);
         }

         if (this.kind != EMBER) {
            m.setTarget(near.get(this.level.random.nextInt(near.size())));
         }

         this.level.addFreshEntity(m);
         this.mobs.add(m);
         Vec3 p = m.position().add(0.0, 0.8, 0.0);
         new Fx(FxMsg.BURST, p).size(0.8).p(3).color(0x2A1650, 0x8A5CFF).life(20).send(this.level);
      }

      Fx.sound(this.level, mid, SoundEvents.EVOKER_PREPARE_SUMMON, 2.0, 0.8);
   }

   private void lose(List<ServerPlayer> near, boolean loud) {
      this.over = true;
      this.mobs.forEach(m -> m.discard());
      BlockState s = this.level.getBlockState(this.at);
      if (s.is(Things.EMBER.get())) {
         this.level.setBlockAndUpdate(this.at, s.setValue(MagicBlocks.Ember.STATE, 0));
      } else if (s.is(Things.ANCHOR.get())) {
         this.level.setBlockAndUpdate(this.at, s.setValue(MagicBlocks.Anchor.AWAKE, false));
      }

      if (loud) {
         Fx.sound(this.level, Vec3.atCenterOf(this.at), SoundEvents.BEACON_DEACTIVATE, 2.0, 0.6);
         near.forEach(p -> Story.say(p, "A Brasa apagou... mas ainda tem uma faísca. Respira e tenta de novo."));
      }
   }

   private void win(List<ServerPlayer> near) {
      this.over = true;
      Vec3 mid = Vec3.atCenterOf(this.at);
      BlockState s = this.level.getBlockState(this.at);
      int c1 = this.kind == EMBER ? 0xFFB84A : 0x8A5CFF;
      new Fx(FxMsg.PILLAR, mid).size(1.6).p(24).color(c1, 0xFFFFFF).life(40).send(this.level);
      new Fx(FxMsg.SHOCK, mid).size(12.0).color(c1, 0xFFFFFF).life(26).send(this.level);
      Fx.sound(this.level, mid, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.4, 1.0);
      if (this.kind == EMBER && s.is(Things.EMBER.get())) {
         this.level.setBlockAndUpdate(this.at, s.setValue(MagicBlocks.Ember.STATE, 2));
         this.level.scheduleTick(this.at, s.getBlock(), 24000);
      } else if (this.kind == ANCHOR) {
         this.level.destroyBlock(this.at, false);
         new Fx(FxMsg.BURST, mid).size(3.0).p(3).color(0x2A1650, 0xE8C27A).life(40).send(this.level);
         new Fx(FxMsg.SHAKE, mid).size(1.2).life(18).send(this.level);
         Fx.sound(this.level, mid, SoundEvents.GENERIC_EXPLODE, 1.6, 0.6);
      }

      for (ServerPlayer p : near) {
         this.prize(p, mid);
         Story.siege(p, this.kind);
      }
   }

   private void prize(ServerPlayer p, Vec3 mid) {
      net.minecraft.util.RandomSource r = this.level.random;
      List<ItemStack> l = new ArrayList<>();
      l.add(new ItemStack(Things.RUNITA.get(), 2 + r.nextInt(3) + (this.kind == EMBER ? 3 : 0)));
      l.add(orb(r, this.kind == RIFT ? 2 : 3));
      if (this.kind == EMBER) {
         l.add(new ItemStack(Things.SEAL.get()));
         l.add(new ItemStack(Items.EMERALD, 3 + r.nextInt(5)));
         l.add(orb(r, 2));
      } else if (this.kind == ANCHOR) {
         l.add(new ItemStack(Things.ESTELITA.get(), 3 + r.nextInt(3)));
         l.add(new ItemStack(Things.SCRAP.get(), 1 + r.nextInt(2)));
         l.add(new ItemStack(Things.SEAL.get()));
      } else if (r.nextInt(3) == 0) {
         l.add(new ItemStack(Things.SEAL.get()));
      }

      l.forEach(s -> give(p, s));
      p.giveExperiencePoints(this.kind == RIFT ? 30 : 80);
   }

   static void give(ServerPlayer p, ItemStack s) {
      ItemStack c = s.copy();
      if (!p.getInventory().add(c)) {
         ItemEntity e = p.drop(c, false);
         if (e != null) {
            e.setNoPickUpDelay();
         }
      }
   }

   static ItemStack orb(net.minecraft.util.RandomSource r, int level) {
      List<Formula> l = Formula.all().stream().filter(f -> f.level() == level).toList();
      return OrbItem.of(l.get(r.nextInt(l.size())).id);
   }

   // ---- pedestais ----

   /** Conjurou olhando para um pedestal que combina? Ele acende. Uma fusao acende dois. */
   static void glyphs(ServerPlayer p, Formula f) {
      ServerLevel l = p.serverLevel();
      Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
      BlockPos seen = null;
      for (double d = 1.0; d < 26.0 && seen == null; d += 0.4) {
         BlockPos q = BlockPos.containing(eye.add(look.scale(d)));
         for (BlockPos o : BlockPos.betweenClosed(q.offset(d < 4.0 ? 0 : -1, -1, d < 4.0 ? 0 : -1), q.offset(d < 4.0 ? 0 : 1, 1, d < 4.0 ? 0 : 1))) {
            if (l.getBlockState(o).is(Things.PEDESTAL.get())) {
               seen = o.immutable();
               break;
            }
         }

         if (seen == null && l.getBlockState(q).blocksMotion()) {
            return;
         }
      }

      if (seen == null) {
         return;
      }

      List<BlockPos> all = ring(l, seen);
      List<Rune> left = new ArrayList<>(f.runes);
      all.sort(java.util.Comparator.comparingDouble(seen::distSqr));
      int lit = 0;
      for (BlockPos q : all) {
         BlockState s = l.getBlockState(q);
         Rune r = Rune.ALL[s.getValue(MagicBlocks.Pedestal.RUNE)];
         if (!s.getValue(MagicBlocks.Pedestal.LIT) && left.remove(r)) {
            l.setBlockAndUpdate(q, s.setValue(MagicBlocks.Pedestal.LIT, true));
            l.scheduleTick(q, s.getBlock(), 900);
            Vec3 at = Vec3.atCenterOf(q).add(0.0, 0.8, 0.0);
            new Fx(FxMsg.BURST, at).size(0.8).p(r.style).color(r.c1, r.c2).life(24).send(l);
            new Fx(FxMsg.PILLAR, at).size(0.4).p(9).color(r.c1, r.c2).life(30).send(l);
            Fx.sound(l, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.8, 0.8 + 0.15 * lit);
            lit++;
         }
      }

      if (lit == 0) {
         return;
      }

      long on = all.stream().filter(q -> l.getBlockState(q).getValue(MagicBlocks.Pedestal.LIT)).count();
      Casting.say(p, "§d" + on + " de " + all.size() + " acesos");
      if (on < all.size() || all.size() < 3) {
         return;
      }

      // Todos acesos: o cofre abre e os pedestais trocam de runa para a proxima vez.
      Vec3 mid = Vec3.ZERO;
      for (BlockPos q : all) {
         mid = mid.add(Vec3.atCenterOf(q).scale(1.0 / all.size()));
         l.setBlockAndUpdate(q, Things.PEDESTAL.get().defaultBlockState().setValue(MagicBlocks.Pedestal.RUNE, l.random.nextInt(Rune.ALL.length)));
      }

      new Fx(FxMsg.PILLAR, mid).size(2.0).p(26).color(0xFFCB4F, 0xFFFFFF).life(44).send(l);
      new Fx(FxMsg.CIRCLE, mid).size(6.0).p(8).color(0xE43FCB, 0xFFFFFF).life(60).send(l);
      Fx.sound(l, mid, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.4, 1.0);
      List<ServerPlayer> here = new ArrayList<>(l.players());
      if (!here.contains(p)) {
         here.add(p);
      }

      for (ServerPlayer o : here) {
         if (o.distanceToSqr(mid) < 900.0) {
            boolean fresh = Story.puzzle(o, all.get(0));
            give(o, new ItemStack(Things.RUNITA.get(), fresh ? 5 : 1));
            if (fresh) {
               give(o, orb(l.random, 3));
               give(o, new ItemStack(Things.SEAL.get()));
            }
         }
      }
   }

   private static List<BlockPos> ring(ServerLevel l, BlockPos from) {
      List<BlockPos> r = new ArrayList<>();
      for (BlockPos q : BlockPos.betweenClosed(from.offset(-13, -5, -13), from.offset(13, 5, 13))) {
         if (l.getBlockState(q).is(Things.PEDESTAL.get())) {
            r.add(q.immutable());
         }
      }

      return r;
   }

   static ItemStack stack(Item i, int n) {
      return new ItemStack(i, n);
   }

   static int ground(ServerLevel l, int x, int z) {
      return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
   }
}
