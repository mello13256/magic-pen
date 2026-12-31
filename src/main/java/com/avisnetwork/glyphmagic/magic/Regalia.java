package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.world.SealItem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

/** O Selo de Verdete: a armadura que se veste pelo amuleto, a forca que ela da e a maldicao que traz o amuleto de volta. */
public final class Regalia {
   public static final int GREEN = 0x22DB70, PALE = 0xC6FFDA, DEEP = 0x0B5A34;
   /** Quanto dura vestir na primeira vez, vestir depois, e tirar. */
   public static final int FIRST = 100, QUICK = 30, OFF = 24;
   public static final double POWER = 1.4, MANA = 1.35;
   private static final UUID ID = UUID.fromString("5d1c0a7e-6a0b-4c39-9c0f-51e8d7a0b6a1");
   private static final Set<String> NATURAL = Set.of("SSS", "GGG", "TTT");
   /** Quem esta no meio da transformacao: instante em que comecou e se e a primeira. */
   private static final Map<UUID, int[]> DRESSING = new HashMap<>();
   private static final List<Flight> FLYING = new ArrayList<>();

   /** Amuleto longe demais para ser um item no mundo: voa so na conta, sem carregar terreno nenhum. */
   private static final class Flight {
      ItemStack item;
      UUID owner;
      ResourceKey<Level> where;
      Vec3 at;
      double speed;
      int wait;
   }

   private Regalia() {
   }

   // ---- quem veste ----

   public static boolean worn(LivingEntity e) {
      return e instanceof ServerPlayer p && Mage.of(p).seal != null;
   }

   public static double power(LivingEntity e) {
      return worn(e) ? POWER : 1.0;
   }

   /** 0: cor normal; 1: tudo verde; 2: so um detalhe verde, porque gelo e buraco negro nao mudam de cor. */
   public static int jade(LivingEntity e, Formula f) {
      if (!worn(e)) {
         return 0;
      }

      Rune r = f.main();
      return r == Rune.GELO || r == Rune.TERRA || r == Rune.METAL || NATURAL.contains(f.id) ? 2 : 1;
   }

   public static boolean busy(ServerPlayer p) {
      return DRESSING.containsKey(p.getUUID());
   }

   /** Botao direito com o amuleto na mao. */
   public static boolean wear(ServerPlayer p, ItemStack s) {
      Mage m = Mage.of(p);
      if (m.seal != null || busy(p)) {
         return false;
      }

      boolean first = !m.tale.getBoolean("selo_visto");
      m.tale.putBoolean("selo_visto", true);
      ItemStack one = s.split(1);
      SealItem.own(one, p);
      m.seal = new CompoundTag();
      m.seal.put("item", one.save(new CompoundTag()));
      m.seal.putBoolean("elmo", true);
      DRESSING.put(p.getUUID(), new int[]{0, first ? FIRST : QUICK});
      p.stopRiding();
      if (first) {
         p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 26, 0, true, false, false));
      }

      m.sync(p);
      tell(p, first ? "primeira" : "vestir");
      Fx.sound(p.serverLevel(), p.position(), SoundEvents.BEACON_ACTIVATE, first ? 1.4 : 0.8, first ? 0.6 : 1.5);
      com.avisnetwork.glyphmagic.story.Story.worn(p);
      return true;
   }

   /** So uma runa desenhada no ar tira: a do laco desata tudo, a da coroa mexe so no elmo. */
   public static void rune(ServerPlayer p, boolean all) {
      Mage m = Mage.of(p);
      if (m.seal == null || busy(p) || !p.isAlive()) {
         return;
      }

      if (!all) {
         boolean on = !m.seal.getBoolean("elmo");
         m.seal.putBoolean("elmo", on);
         m.sync(p);
         tell(p, on ? "elmo" : "semelmo");
         Fx.sound(p.serverLevel(), p.getEyePosition(), SoundEvents.ARMOR_EQUIP_NETHERITE, 1.0, on ? 1.3 : 0.9);
         return;
      }

      ItemStack s = ItemStack.of(m.seal.getCompound("item"));
      m.seal = null;
      strip(p);
      m.sync(p);
      tell(p, "tirar");
      Fx.sound(p.serverLevel(), p.position(), SoundEvents.BEACON_DEACTIVATE, 1.0, 1.4);
      Fx.sound(p.serverLevel(), p.position(), SoundEvents.ARMOR_EQUIP_NETHERITE, 1.0, 0.7);
      if (!p.getInventory().add(s)) {
         p.drop(s, false);
      }
   }

   private static void mod(ServerPlayer p, Attribute a, double v, AttributeModifier.Operation o) {
      AttributeInstance i = p.getAttribute(a);
      if (i != null && i.getModifier(ID) == null) {
         i.addTransientModifier(new AttributeModifier(ID, "Selo de Verdete", v, o));
      }
   }

   private static final Attribute[] TOUCHED = {Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS, Attributes.KNOCKBACK_RESISTANCE, Attributes.MAX_HEALTH, Attributes.MOVEMENT_SPEED, Attributes.ATTACK_DAMAGE};

   private static void strip(ServerPlayer p) {
      for (Attribute a : TOUCHED) {
         AttributeInstance i = p.getAttribute(a);
         if (i != null) {
            i.removeModifier(ID);
         }
      }

      p.setHealth(Math.min(p.getHealth(), p.getMaxHealth()));
   }

   static void tick(ServerPlayer p) {
      Mage m = Mage.of(p);
      int[] d = DRESSING.get(p.getUUID());
      if (d != null) {
         dressing(p, d);
      }

      if (m.seal != null && d == null && p.tickCount % 10 == 0) {
         mod(p, Attributes.ARMOR, 24, AttributeModifier.Operation.ADDITION);
         mod(p, Attributes.ARMOR_TOUGHNESS, 16, AttributeModifier.Operation.ADDITION);
         mod(p, Attributes.KNOCKBACK_RESISTANCE, 0.6, AttributeModifier.Operation.ADDITION);
         mod(p, Attributes.MAX_HEALTH, 20, AttributeModifier.Operation.ADDITION);
         mod(p, Attributes.MOVEMENT_SPEED, 0.1, AttributeModifier.Operation.MULTIPLY_BASE);
         mod(p, Attributes.ATTACK_DAMAGE, 6, AttributeModifier.Operation.ADDITION);
      }
   }

   private static void dressing(ServerPlayer p, int[] d) {
      int t = d[0]++;
      boolean first = d[1] == FIRST;
      ServerLevel l = p.serverLevel();
      Vec3 at = Cast.center(p);
      if (first) {
         p.setDeltaMovement(0, p.getDeltaMovement().y, 0);
         if (t == 26 || t > 26 && t < 78 && t % 10 == 0) { // parado no ar enquanto as placas chegam
            p.removeEffect(MobEffects.LEVITATION);
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 14, -1, true, false, false));
         } else if (t == 88) {
            p.removeEffect(MobEffects.LEVITATION);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false, false));
         }

         if (t == 18) {
            new Fx(FxMsg.CIRCLE, p.position().add(0, 0.1, 0)).size(3.2).p(8).color(GREEN, PALE).life(76).send(l);
            Fx.sound(l, at, SoundEvents.CONDUIT_ACTIVATE, 1.4, 0.7);
         }

         if (t >= 34 && t < 84 && t % 4 == 0) {
            Fx.sound(l, at, SoundEvents.ARMOR_EQUIP_NETHERITE, 0.8, 0.8 + (t - 34) * 0.012);
         }

         if (t == 90) {
            boom(p, l, at, 6.0);
         }
      } else {
         if (t < 20 && t % 4 == 0) {
            Fx.sound(l, at, SoundEvents.ARMOR_EQUIP_NETHERITE, 0.7, 1.0 + t * 0.03);
         }

         if (t == 24) {
            boom(p, l, at, 3.0);
         }
      }

      if (d[0] >= d[1] || !p.isAlive()) {
         DRESSING.remove(p.getUUID());
         p.removeEffect(MobEffects.LEVITATION);
      }
   }

   private static void boom(ServerPlayer p, ServerLevel l, Vec3 at, double r) {
      new Fx(FxMsg.SHOCK, at).size(r).color(GREEN, PALE).life(18).send(l);
      new Fx(FxMsg.BURST, at).size(r * 0.35).p(7).color(GREEN, PALE).life(30).send(l);
      new Fx(FxMsg.SHAKE, at).size(r * 0.12).send(l);
      Fx.sound(l, at, SoundEvents.WARDEN_SONIC_BOOM, 0.5, 1.6);
      Fx.sound(l, at, SoundEvents.ANVIL_LAND, 0.4, 0.6);
      for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), e -> e != p && e.isAlive() && !Cast.friend(p, e))) {
         Vec3 d = Cast.center(e).subtract(at).multiply(1, 0, 1).normalize();
         e.push(d.x * 0.9, 0.35, d.z * 0.9);
         e.hurtMarked = true;
      }
   }

   /** O chute de luz em volta de quem conjura vestido. */
   static void pulse(LivingEntity e) {
      if (worn(e)) {
         CompoundTag t = new CompoundTag();
         t.putUUID("u", e.getUUID());
         Net.near((ServerLevel)e.level(), e.position(), "pulso", t);
      }
   }

   /** Fogo de quem veste o Selo queima verde. */
   static void burn(Entity e, int seconds) {
      e.setSecondsOnFire(seconds);
      if (Fx.now != 0 && e.level() instanceof ServerLevel l) {
         CompoundTag t = new CompoundTag();
         t.putInt("e", e.getId());
         t.putInt("t", seconds * 20);
         Net.near(l, e.position(), "brasa", t);
      }
   }

   // ---- contar para todo mundo ----

   private static CompoundTag pack(ServerPlayer p, String how) {
      Mage m = Mage.of(p);
      CompoundTag t = new CompoundTag();
      t.putUUID("u", p.getUUID());
      t.putBoolean("on", m.seal != null);
      t.putBoolean("elmo", m.seal != null && m.seal.getBoolean("elmo"));
      t.putString("como", how);
      return t;
   }

   private static void tell(ServerPlayer p, String how) {
      CompoundTag t = pack(p, how);
      for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
         Net.toPlayer(o, "selo", t);
      }
   }

   static void login(ServerPlayer p) {
      tell(p, "ja");
      for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
         if (o != p) {
            Net.toPlayer(p, "selo", pack(o, "ja"));
         }
      }

      Mage m = Mage.of(p);
      if (m.tale.contains("selo_volta")) { // estava voando quando o dono saiu
         ItemStack s = ItemStack.of(m.tale.getCompound("selo_volta"));
         m.tale.remove("selo_volta");
         if (!p.getInventory().add(s)) {
            p.drop(s, false);
         }
      }
   }

   static void logout(ServerPlayer p) {
      if (DRESSING.remove(p.getUUID()) != null) {
         p.removeEffect(MobEffects.LEVITATION);
      }

      FLYING.removeIf(f -> {
         if (f.owner.equals(p.getUUID())) {
            Mage.of(p).tale.put("selo_volta", f.item.save(new CompoundTag()));
            return true;
         }

         return false;
      });
   }

   static void clear() {
      DRESSING.clear();
      FLYING.clear();
   }

   // ---- a maldicao ----

   /** Velocidade em blocos por tick: 17 ja passa do som. */
   private static double pace(double dist) {
      return Math.min(60.0, 0.35 + dist * 0.045 + dist * dist * 0.0006);
   }

   /** Item no chao com dono: depois de um instante, volta. Verdadeiro quando o voo e nosso. */
   public static boolean fly(ItemEntity e) {
      boolean hot = e.getItem().hasTag() && e.getItem().getTag().getBoolean("Quente");
      if (!(e.level() instanceof ServerLevel l) || e.tickCount < 14 && !hot) {
         return false;
      }

      UUID who = SealItem.owner(e.getItem());
      ServerPlayer p = who == null ? null : l.getServer().getPlayerList().getPlayer(who);
      if (p == null) {
         e.setNoGravity(false);
         return false;
      }

      e.setNoGravity(true);
      e.setNoPickUpDelay();
      if (!p.isAlive()) {
         e.setDeltaMovement(Vec3.ZERO);
         return true;
      }

      Vec3 to = p.position().add(0, p.getBbHeight() * 0.6, 0), at = e.position();
      double dist = p.level() == l ? to.distanceTo(at) : 1.0E9;
      if (dist > 72.0) { // some daqui e segue so na conta
         Flight f = new Flight();
         f.item = cool(e.getItem());
         f.owner = who;
         f.where = l.dimension();
         f.at = at;
         f.speed = 1.0;
         f.wait = p.level() == l ? 0 : 30;
         FLYING.add(f);
         e.discard();
         Vec3 d = p.level() == l ? to.subtract(at).normalize() : new Vec3(0, 1, 0);
         new Fx(FxMsg.BEAM, at).to(at.add(d.scale(70))).size(0.35).color(GREEN, PALE).life(12).send(l);
         new Fx(FxMsg.SHOCK, at).size(4).color(GREEN, PALE).life(14).send(l);
         Fx.sound(l, at, SoundEvents.WARDEN_SONIC_BOOM, 1.0, 1.7);
         return true;
      }

      double v = Math.min(pace(dist), Math.max(0.3, dist));
      Vec3 step = to.subtract(at).normalize().scale(v);
      e.setDeltaMovement(step);
      if (dist > 1.2) {
         e.setPos(at.add(step));
      }

      e.hasImpulse = true; // a posicao vai para os clientes a cada tick
      if (e.tickCount % 3 == 0) {
         new Fx(FxMsg.BURST, at).size(0.12).p(7).color(GREEN, PALE).life(8).send(l);
      }

      if (dist < 1.6) {
         ItemStack s = cool(e.getItem());
         if (p.getInventory().add(s)) {
            e.discard();
            Fx.sound(l, to, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4, 0.8);
            Fx.sound(l, to, SoundEvents.TRIDENT_RETURN, 1.0, 0.9);
            new Fx(FxMsg.BURST, to).size(0.6).p(7).color(GREEN, PALE).life(20).send(l);
         }
      }

      return true;
   }

   private static ItemStack cool(ItemStack s) {
      s = s.copy();
      if (s.hasTag()) {
         s.getTag().remove("Quente");
      }

      return s;
   }

   static void tick(MinecraftServer server) {
      if (FLYING.isEmpty()) {
         return;
      }

      FLYING.removeIf(f -> {
         ServerPlayer p = server.getPlayerList().getPlayer(f.owner);
         if (p == null || !p.isAlive() || f.wait-- > 0) {
            return false;
         }

         Vec3 to = p.position().add(0, 1, 0);
         if (p.level().dimension() != f.where) { // trocou de mundo: entra pelo ceu
            f.where = p.level().dimension();
            f.at = to.add(Dir.random(p), 30, Dir.random(p));
         }

         double dist = to.distanceTo(f.at);
         f.speed = Math.min(pace(dist), f.speed + 1.5);
         if (dist - f.speed > 52) {
            f.at = f.at.add(to.subtract(f.at).normalize().scale(f.speed));
            return false;
         }

         f.at = to.add(f.at.subtract(to).normalize().scale(Math.min(dist, 50)));
         ServerLevel l = p.serverLevel();
         ItemEntity e = new ItemEntity(l, f.at.x, Math.max(l.getMinBuildHeight() + 1, f.at.y), f.at.z, f.item);
         e.setNoGravity(true);
         e.setNoPickUpDelay();
         SealItem.hot(e);
         l.addFreshEntity(e);
         Fx.sound(l, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.8, 1.9);
         new Fx(FxMsg.SHOCK, f.at).size(5).color(GREEN, PALE).life(14).send(l);
         return true;
      });
   }

   public static int flying() {
      return FLYING.size();
   }

   private static final class Dir {
      static double random(ServerPlayer p) {
         return (p.getRandom().nextBoolean() ? 1 : -1) * (24 + p.getRandom().nextInt(16));
      }
   }
}
