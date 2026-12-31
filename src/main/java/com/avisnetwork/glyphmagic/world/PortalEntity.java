package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Casting;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.network.NetworkHooks;

/** Uma boca de portal. Fica no mundo ate alguem fechar, leva a qualquer distancia e dimensao, e mostra o outro lado. */
public class PortalEntity extends Entity {
   /** Tamanho da amostra do outro lado: metade da largura, altura para baixo/cima e profundidade. */
   public static final int WIDE = 20, DOWN = 9, UP = 20, DEEP = 38;
   private static final EntityDataAccessor<CompoundTag> INFO = SynchedEntityData.defineId(PortalEntity.class, EntityDataSerializers.COMPOUND_TAG);
   private static final Map<UUID, Cast> WAITING = new HashMap<>();
   public final double spin = Math.random() * 10.0;
   private final Map<String, Integer> seen = new HashMap<>();
   private UUID owner;
   private UUID partner;
   private int alone;

   public PortalEntity(EntityType<?> t, Level l) {
      super(t, l);
      this.noPhysics = true;
      this.noCulling = true;
   }

   @Override
   protected void defineSynchedData() {
      this.entityData.define(INFO, new CompoundTag());
   }

   public CompoundTag info() {
      return this.entityData.get(INFO);
   }

   // ---- a geometria: um portal e um plano so, e cada lado daqui continua no lado de la ----

   /** Para onde a boca aponta. Vai nos dados porque o angulo comum da entidade chega arredondado ao cliente. */
   public float face() {
      CompoundTag t = this.info();
      return t.contains("eu") ? t.getFloat("eu") : this.getYRot();
   }

   /** Distancia com sinal ate o plano: positiva na frente, negativa atras. */
   public double side(Vec3 p) {
      return p.subtract(this.position()).dot(facing(this.face()));
   }

   /** Quantos graus o mundo gira para quem passa. */
   public float turn() {
      return Mth.wrapDegrees(this.info().getFloat("yaw") - this.face() + 180.0F);
   }

   /** Monta um portal solto, so para conferir a conta. */
   public void testing(Vec3 at, float face, Vec3 dest, float yaw) {
      this.setPos(at);
      CompoundTag t = place("", Level.OVERWORLD, dest, yaw);
      t.putFloat("eu", face);
      this.entityData.set(INFO, t);
   }

   private static Vec3 spin(Vec3 v, double degrees) {
      double a = Math.toRadians(degrees), c = Math.cos(a), k = Math.sin(a);
      return new Vec3(v.x * c - v.z * k, v.y, v.z * c + v.x * k);
   }

   /** Uma direcao daqui vista do outro lado. */
   public Vec3 turned(Vec3 v) {
      return spin(v, this.turn());
   }

   /** Um ponto daqui no lugar dele do outro lado. */
   public Vec3 map(Vec3 p) {
      return this.dest().add(this.turned(p.subtract(this.position())));
   }

   /** O ponto esta no vao da porta? (p = pes) */
   public boolean within(Vec3 p, double slack) {
      Vec3 d = p.subtract(this.position());
      Vec3 n = facing(this.face());
      d = d.subtract(n.scale(d.dot(n)));
      return Math.hypot(d.x, d.z) < 1.25 + slack && d.y > -0.9 - slack && d.y < 2.4 + slack;
   }

   /** Indo de a para b passou pelo vao? Devolve em que fracao do caminho, ou -1. */
   public double crossing(Vec3 a, Vec3 b) {
      double x = this.side(a), y = this.side(b);
      if (x >= 0.0 == y >= 0.0) {
         return -1.0;
      }

      double k = x / (x - y);
      return this.within(a.lerp(b, k), 0.0) ? k : -1.0;
   }

   /** Quanto subir para nao nascer dentro de um degrau; -1 se ali e parede. */
   public static double lift(Level l, Vec3 to, double tall) {
      for (int up = 0; up < 4; up++) {
         double y = up == 0 ? to.y : Math.floor(to.y) + up;
         double floor = y;
         boolean free = true;
         for (int i = 0; i < Math.ceil(tall) + 1 && free; i++) {
            BlockPos q = BlockPos.containing(to.x, y + 0.001 + i, to.z);
            if (q.getY() >= y + tall) {
               break;
            }

            var shape = l.getBlockState(q).getCollisionShape(l, q);
            if (!shape.isEmpty()) {
               double top = q.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
               if (i == 0 && top <= y + 0.6) { // laje, tapete, neve: so pisa em cima
                  floor = Math.max(floor, top);
               } else {
                  free = false;
               }
            }
         }

         if (free) {
            return floor - to.y;
         }
      }

      return -1.0;
   }

   public Vec3 dest() {
      CompoundTag t = this.info();
      return new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
   }

   private ServerLevel destLevel() {
      return this.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(this.info().getString("dim"))));
   }

   public static Vec3 facing(float yaw) {
      return Vec3.directionFromRotation(0.0F, yaw);
   }

   // ---- abrir ----

   public static CompoundTag place(String name, ResourceKey<Level> dim, Vec3 at, float yaw) {
      CompoundTag t = new CompoundTag();
      t.putString("nome", name);
      t.putString("dim", dim.location().toString());
      t.putDouble("x", at.x);
      t.putDouble("y", at.y);
      t.putDouble("z", at.z);
      t.putFloat("yaw", yaw);
      return t;
   }

   private static List<CompoundTag> choices(ServerPlayer p) {
      List<CompoundTag> l = new ArrayList<>();
      if (p.getRespawnPosition() != null) {
         l.add(place("Minha cama", p.getRespawnDimension(), Vec3.atBottomCenterOf(p.getRespawnPosition()), p.getRespawnAngle()));
      }

      ServerLevel over = p.server.overworld();
      l.add(place("Início do mundo", Level.OVERWORLD, Vec3.atBottomCenterOf(over.getSharedSpawnPos()), over.getSharedSpawnAngle()));
      l.addAll(Mage.of(p).places);
      return l;
   }

   /** Abre o menu de destinos no cliente. */
   public static void ask(ServerPlayer p, Cast c) {
      WAITING.put(p.getUUID(), c);
      CompoundTag t = new CompoundTag();
      ListTag l = new ListTag();
      l.addAll(choices(p));
      t.put("lugares", l);
      t.putInt("fixos", choices(p).size() - Mage.of(p).places.size());
      Net.toPlayer(p, "destinos", t);
   }

   public static void choose(ServerPlayer p, CompoundTag d) {
      Mage m = Mage.of(p);
      switch (d.getString("a")) {
         case "marcar" -> {
            if (m.places.size() < 24) {
               String n = d.getString("nome").strip();
               m.places.add(place(n.isEmpty() ? "Lugar " + (m.places.size() + 1) : n.substring(0, Math.min(28, n.length())), p.level().dimension(), p.position(), p.getYRot()));
               m.sync(p);
               Casting.say(p, "§dLugar marcado");
            }

            if (WAITING.containsKey(p.getUUID())) {
               ask(p, WAITING.get(p.getUUID()));
            }
         }
         case "apagar" -> {
            int i = d.getInt("i") - (choices(p).size() - m.places.size());
            if (i >= 0 && i < m.places.size()) {
               m.places.remove(i);
               m.sync(p);
            }

            if (WAITING.containsKey(p.getUUID())) {
               ask(p, WAITING.get(p.getUUID()));
            }
         }
         case "cancelar" -> {
            Cast c = WAITING.remove(p.getUUID());
            if (c != null) {
               m.gain(c.f.cost());
            }
         }
         case "abrir" -> {
            Cast c = WAITING.remove(p.getUUID());
            List<CompoundTag> l = choices(p);
            int i = d.getInt("i");
            if (c != null && i >= 0 && i < l.size()) {
               open(p, l.get(i));
            }
         }
         case "ver" -> {
            Entity e = p.level().getEntity(d.getInt("id"));
            if (e instanceof PortalEntity o && e.distanceTo(p) < 80.0F) {
               o.sendView(p, d.getBoolean("frente"), d.getInt("tem"), o.getId());
            }
         }
         case "ver par" -> { // a vista de volta, pronta antes de o jogador passar
            if (p.level().getEntity(d.getInt("id")) instanceof PortalEntity o && o.distanceTo(p) < 24.0F && o.destLevel() != null) {
               load(o.destLevel(), o.dest());
               if (o.destLevel().getEntity(o.partner) instanceof PortalEntity q) {
                  q.sendView(p, d.getBoolean("frente"), d.getInt("tem"), o.getId());
               }
            }
         }
         case "cruzar" -> {
            if (p.level().getEntity(d.getInt("id")) instanceof PortalEntity o) {
               o.cross(p, new Vec3(d.getDouble("x"), d.getDouble("y"), d.getDouble("z")));
            }
         }
         default -> {
         }
      }
   }

   private record Opening(ServerPlayer who, CompoundTag to, ServerLevel from, long since) {
   }

   private static final java.util.Map<java.util.UUID, Opening> OPENING = new java.util.HashMap<>();

   /** Espera o outro lado carregar em segundo plano e so entao abre: carregar na hora congelava o jogo. */
   public static void tickOpening(net.minecraft.server.MinecraftServer s) {
      if (OPENING.isEmpty()) {
         return;
      }

      for (var e : new ArrayList<>(OPENING.entrySet())) {
         Opening o = e.getValue();
         ServerPlayer p = o.who;
         ServerLevel there = s.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(o.to.getString("dim"))));
         if (p.isRemoved() || !p.isAlive() || there == null || p.level() != o.from) {
            OPENING.remove(e.getKey());
            continue;
         }

         long age = s.overworld().getGameTime() - o.since;
         if (ready(there, o.to) || age > 900L) {
            OPENING.remove(e.getKey());
            now(p, there, o.to);
            continue;
         }

         if (age % 100L == 99L) {
            ticket(there, new Vec3(o.to.getDouble("x"), o.to.getDouble("y"), o.to.getDouble("z")));
         }

         if (age % 6L == 0L) {
            Vec3 at = p.position().add(facing(p.getYRot()).scale(3.2)).add(0.0, 1.6, 0.0);
            new Fx(FxMsg.BURST, at).size(0.2).p(4).color(0xE43FCB, 0xFFC0F4).life(14).send(p.serverLevel());
            if (age % 30L == 0L) {
               Fx.sound(p.serverLevel(), at, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.9, 0.6 + Math.min(1.0, age / 200.0));
            }
         }
      }
   }

   public static void forget() {
      OPENING.clear();
   }

   private static boolean ready(ServerLevel l, CompoundTag to) {
      ChunkPos c = new ChunkPos(BlockPos.containing(to.getDouble("x"), 0.0, to.getDouble("z")));
      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            if (l.getChunkSource().getChunkNow(c.x + x, c.z + z) == null) {
               return false;
            }
         }
      }

      return true;
   }

   /** Abre ja se o outro lado estiver carregado; senao deixa carregando e abre sozinho quando der. */
   public static PortalEntity open(ServerPlayer p, CompoundTag to) {
      ServerLevel there = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(to.getString("dim"))));
      if (there != null && !ready(there, to)) {
         dismiss(p, true);
         ticket(there, new Vec3(to.getDouble("x"), to.getDouble("y"), to.getDouble("z")));
         OPENING.put(p.getUUID(), new Opening(p, to.copy(), p.serverLevel(), p.server.overworld().getGameTime()));
         Casting.say(p, "§dA passagem está se abrindo");
         return null;
      }

      OPENING.remove(p.getUUID());
      return now(p, there, to);
   }

   private static PortalEntity now(ServerPlayer p, ServerLevel there, CompoundTag to) {
      if (there == null) {
         Casting.say(p, "§cEsse lugar não existe mais");
         return null;
      }

      dismiss(p, true);
      Vec3 look = facing(p.getYRot());
      Vec3 here = p.position().add(look.scale(3.2));
      ServerLevel level = p.serverLevel();
      BlockPos q = BlockPos.containing(here.x, here.y + 1.0, here.z);
      for (int i = 0; i < 4 && !level.getBlockState(q.below()).blocksMotion(); i++) {
         q = q.below();
      }

      for (int i = 0; i < 5 && level.getBlockState(q).blocksMotion(); i++) {
         q = q.above();
      }

      here = new Vec3(here.x, q.getY(), here.z);
      Vec3 dest = new Vec3(to.getDouble("x"), to.getDouble("y"), to.getDouble("z"));
      float yaw = Math.round(to.getFloat("yaw") / 90.0F) * 90.0F;
      load(there, dest);
      if (Margin.is(there) && to.getBoolean("novo")) {
         dest = Margin.settle(there, dest);
         Mage.of(p).tale.put("margem", place("A Margem", Margin.KEY, dest, 0.0F));
      }

      dest = safe(there, dest);
      PortalEntity a = Things.PORTAL.get().create(level), b = Things.PORTAL.get().create(there);
      float back = Math.round((p.getYRot() + 180.0F) / 15.0F) * 15.0F;
      a.moveTo(here.x, here.y, here.z, back, 0.0F);
      b.moveTo(dest.x, dest.y, dest.z, yaw, 0.0F);
      a.owner = b.owner = p.getUUID();
      a.partner = b.getUUID();
      b.partner = a.getUUID();
      CompoundTag ia = place(to.getString("nome"), there.dimension(), dest, yaw), ib = place(p.getGameProfile().getName(), level.dimension(), here, back);
      ia.putFloat("eu", back);
      ib.putFloat("eu", yaw);
      a.entityData.set(INFO, ia);
      b.entityData.set(INFO, ib);
      level.addFreshEntity(a);
      there.addFreshEntity(b);
      Vec3 mid = here.add(0.0, 1.6, 0.0);
      new Fx(FxMsg.SHOCK, mid).to(look).p(1).size(4.0).color(0xE43FCB, 0x5FE0B4).life(18).send(level);
      new Fx(FxMsg.BURST, mid).size(1.6).p(4).color(0xE43FCB, 0xFFC0F4).life(30).send(level);
      Casting.say(p, "§dA passagem se abriu: atravesse");
      Fx.sound(level, mid, SoundEvents.END_PORTAL_SPAWN, 0.4, 1.7);
      Fx.sound(level, mid, SoundEvents.PORTAL_TRIGGER, 0.4, 1.5);
      return a;
   }

   private static void ticket(ServerLevel l, Vec3 at) {
      l.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(BlockPos.containing(at)), 3, BlockPos.containing(at));
   }

   private static void load(ServerLevel l, Vec3 at) {
      ChunkPos c = new ChunkPos(BlockPos.containing(at));
      ticket(l, at);
      l.getChunk(c.x, c.z);
   }

   /** Sobe se o lugar marcado foi tapado. */
   private static Vec3 safe(ServerLevel l, Vec3 at) {
      BlockPos p = BlockPos.containing(at.x, at.y + 0.2, at.z);
      for (int i = 0; i < 12; i++) {
         if (!l.getBlockState(p).blocksMotion() && !l.getBlockState(p.above()).blocksMotion()) {
            return new Vec3(at.x, i == 0 ? at.y : p.getY(), at.z);
         }

         p = p.above();
      }

      if (l.dimensionType().hasCeiling()) { // no Nether o topo e teto: procura um vao com chao
         for (int y = 110; y > 32; y--) {
            BlockPos q = new BlockPos(p.getX(), y, p.getZ());
            if (l.getBlockState(q).isAir() && l.getBlockState(q.above()).isAir() && l.getBlockState(q.above(2)).isAir() && l.getBlockState(q.below()).blocksMotion()) {
               return new Vec3(at.x, y, at.z);
            }
         }

         return at;
      }

      return new Vec3(at.x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()), at.z);
   }

   // ---- fechar ----

   /** Fecha o portal na mira do dono (ou todos). */
   public static int dismiss(ServerPlayer p, boolean all) {
      int n = 0;
      for (ServerLevel l : all ? p.server.getAllLevels() : List.of(p.serverLevel())) {
         List<PortalEntity> mine = new ArrayList<>();
         for (Entity e : l.getAllEntities()) {
            if (e instanceof PortalEntity o && p.getUUID().equals(o.owner)) {
               Vec3 to = o.position().add(0.0, 1.6, 0.0).subtract(p.getEyePosition());
               if (all || to.length() < 48.0 && to.normalize().dot(p.getLookAngle()) > 1.0 - 1.2 / Math.max(3.0, to.length())) {
                  mine.add(o);
               }
            }
         }

         for (PortalEntity o : mine) {
            if (!o.isRemoved()) {
               n++;
               o.close();
            }
         }
      }

      return n;
   }

   public void close() {
      ServerLevel l = this.destLevel();
      if (l != null && this.partner != null) {
         load(l, this.dest());
         Entity o = l.getEntity(this.partner);
         if (o instanceof PortalEntity q) {
            q.vanish();
         }
      }

      this.vanish();
   }

   private void vanish() {
      if (this.level() instanceof ServerLevel l && !this.isRemoved()) {
         Vec3 at = this.position().add(0.0, 1.6, 0.0);
         new Fx(FxMsg.BURST, at).size(1.6).p(4).color(0xE43FCB, 0xFFC0F4).life(26).send(l);
         Fx.sound(l, at, SoundEvents.ENDERMAN_TELEPORT, 0.7, 0.6);
         this.discard();
      }
   }

   // ---- atravessar ----

   @Override
   public void tick() {
      super.tick();
      if (!(this.level() instanceof ServerLevel l)) {
         return;
      }

      if (this.tickCount % 60 == 0) {
         Fx.sound(l, this.position(), SoundEvents.PORTAL_AMBIENT, 0.25, 1.4);
      }

      if (this.tickCount % 100 == 50 && this.destLevel() != null && this.destLevel().isLoaded(BlockPos.containing(this.dest()))) {
         // O par sumiu (mundo restaurado, comando)? Este some junto.
         this.alone = this.destLevel().getEntity(this.partner) == null && this.destLevel().areEntitiesLoaded(ChunkPos.asLong(BlockPos.containing(this.dest()))) ? this.alone + 1 : 0;
         if (this.alone > 2) {
            this.vanish();
            return;
         }
      }

      // Jogadores avisam sozinhos quando passam (o jogo deles ve o instante exato); o resto e o servidor que olha.
      for (Entity e : l.getEntities(this, new AABB(this.position(), this.position().add(0.0, 3.2, 0.0)).inflate(5.0, 2.0, 5.0), e -> !(e instanceof PortalEntity) && !(e instanceof ServerPlayer) && !e.isPassenger() && (e instanceof LivingEntity || e instanceof ItemEntity || e instanceof Projectile || e.isVehicle()))) {
         Vec3 now = e.position(), v = e.getDeltaMovement(), old = new Vec3(e.xo, e.yo, e.zo);
         if (e instanceof Projectile) { // rapido demais para esperar: passa no tique em que cruzaria
            double k = this.crossing(now, now.add(v));
            if (k >= 0.0) {
               this.send(e, now.add(v.scale(k)).add(v.normalize().scale(0.05)));
            }
         } else if (old.distanceToSqr(now) < 36.0 && this.crossing(old, now) >= 0.0) {
            this.send(e, now);
         } else if (e.horizontalCollision && Math.abs(this.side(now)) < 0.5 + e.getBbWidth() * 0.5 && this.within(now, 0.0) && e instanceof net.minecraft.world.entity.Mob m && m.getNavigation().isInProgress()) {
            this.send(e, this.through(now)); // tem parede colada atras da boca
         }
      }
   }

   /** O mesmo ponto, um fio depois do plano. */
   public Vec3 through(Vec3 p) {
      double d = this.side(p);
      return p.subtract(facing(this.face()).scale(d + (d >= 0.0 ? 0.03 : -0.03)));
   }

   /** O jogador passou pelo meio da porta neste ponto. */
   private void cross(ServerPlayer p, Vec3 at) {
      ServerLevel there = this.destLevel();
      if (there == null || !Double.isFinite(at.lengthSqr()) || p.isPassenger() || at.distanceToSqr(p.position()) > 16.0 || Math.abs(this.side(at)) > 2.0 || !this.within(at, 1.0)) {
         p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot()); // o cliente ja se mudou: traz de volta
         return;
      }

      load(there, this.dest());
      Vec3 to = this.map(at);
      double up = lift(there, to, p.getBbHeight());
      boolean fix = up != 0.0;
      to = up < 0.0 ? exit(there, this.dest(), facing(this.info().getFloat("yaw")), 2) : to.add(0.0, up, 0.0);
      float yaw = p.getYRot() + this.turn();
      Fx.sound((ServerLevel)this.level(), this.position(), SoundEvents.ENDERMAN_TELEPORT, 0.18, 1.6);
      if (there == p.level()) {
         p.moveTo(to.x, to.y, to.z, yaw, p.getXRot());
         p.setYHeadRot(yaw);
         p.connection.resetPosition();
         there.getChunkSource().move(p);
         if (fix) {
            p.connection.teleport(to.x, to.y, to.z, yaw, p.getXRot());
         }
      } else {
         p.teleportTo(there, to.x, to.y, to.z, yaw, p.getXRot());
      }

      p.resetFallDistance();
      Fx.sound(there, to, SoundEvents.ENDERMAN_TELEPORT, 0.18, 1.6);
   }

   /** Um passo a frente da boca; se ali tiver um degrau, em cima dele. */
   public static Vec3 exit(ServerLevel l, Vec3 at, Vec3 out, int tall) {
      Vec3 to = at.add(out.scale(0.9)).add(0.0, 0.05, 0.0);
      double up = lift(l, to, tall - 0.1);
      return up < 0.0 ? at.add(0.0, 0.05, 0.0) : to.add(0.0, up, 0.0);
   }

   /** Leva uma entidade que cruzou em at. */
   private void send(Entity e, Vec3 at) {
      ServerLevel there = this.destLevel();
      if (there == null) {
         return;
      }

      if (e.isVehicle()) {
         e.ejectPassengers(); // montaria passa sozinha: quem montava vem a pe logo atras
      }

      load(there, this.dest());
      Vec3 aim = this.map(at);
      double up = lift(there, aim, e.getBbHeight());
      Vec3 to = up < 0.0 && !(e instanceof Projectile) ? exit(there, this.dest(), facing(this.info().getFloat("yaw")), 2) : aim.add(0.0, Math.max(0.0, up), 0.0);
      Vec3 v = this.turned(e.getDeltaMovement());
      float yaw = e.getYRot() + (e instanceof Projectile ? -this.turn() : this.turn());
      if (there == this.level()) {
         e.moveTo(to.x, to.y, to.z, yaw, e.getXRot());
         e.setYHeadRot(yaw);
         e.setDeltaMovement(v);
         e.hurtMarked = true;
         e.fallDistance = 0.0F;
         if (e instanceof net.minecraft.world.entity.Mob m) {
            m.getNavigation().stop();
         }
      } else {
         e.changeDimension(there, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity x, ServerLevel d, Function<ServerLevel, PortalInfo> f) {
               return new PortalInfo(to, v, yaw, x.getXRot());
            }

            @Override
            public Entity placeEntity(Entity x, ServerLevel from, ServerLevel d, float y, Function<Boolean, Entity> f) {
               return f.apply(false);
            }
         });
      }

      Fx.sound(there, to, SoundEvents.ENDERMAN_TELEPORT, 0.25, 1.6);
   }

   // ---- a vista ----

   /** Manda para o jogador uma amostra dos blocos do outro lado, para ele ver atraves. */
   private void sendView(ServerPlayer p, boolean front, int have, int asked) {
      String key = p.getUUID().toString() + front;
      Integer last = this.seen.get(key);
      if (last != null && this.tickCount - last < 15) {
         return;
      }

      this.seen.put(key, this.tickCount);
      ServerLevel there = this.destLevel();
      if (there == null) {
         return;
      }

      Vec3 at = this.dest();
      load(there, at);
      float yaw = this.info().getFloat("yaw") + (front ? 0.0F : 180.0F); // quem olha por tras ve o que fica atras de la
      Vec3 f = facing(yaw);
      int fx = (int)Math.round(f.x), fz = (int)Math.round(f.z);
      BlockPos o = BlockPos.containing(at);
      int w = WIDE * 2 + 1, h = DOWN + UP + 1, d = DEEP;
      java.util.LinkedHashMap<Integer, Integer> palette = new java.util.LinkedHashMap<>();
      palette.put(0, 0);
      byte[] cells = new byte[w * h * d * 2];
      byte[] light = new byte[w * h * d];
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      int i = 0;
      for (int z = 0; z < d; z++) {
         for (int x = -WIDE; x <= WIDE; x++) {
            boolean ok = there.hasChunk(o.getX() - fz * x + fx * z >> 4, o.getZ() + fx * x + fz * z >> 4);
            for (int y = -DOWN; y <= UP; y++, i++) {
               q.set(o.getX() - fz * x + fx * z, o.getY() + y, o.getZ() + fx * x + fz * z);
               BlockState s = ok ? there.getBlockState(q) : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
               int id = s.isAir() ? 0 : palette.computeIfAbsent(Block.getId(s), k -> palette.size());
               cells[i * 2] = (byte)(id >> 8);
               cells[i * 2 + 1] = (byte)id;
               light[i] = (byte)(there.getBrightness(net.minecraft.world.level.LightLayer.SKY, q) << 4 | there.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, q));
            }
         }
      }

      int sum = java.util.Arrays.hashCode(cells) * 31 + java.util.Arrays.hashCode(light);
      for (int id : palette.keySet()) {
         sum = sum * 31 + id;
      }

      sum = sum == 0 ? 1 : sum;
      if (sum == have) {
         return; // nada mudou do outro lado
      }

      CompoundTag t = new CompoundTag();
      t.putInt("id", this.getId());
      t.putBoolean("frente", front);
      t.putInt("de", asked);
      t.putInt("soma", sum);
      t.putFloat("yaw", yaw);
      t.putIntArray("p", palette.keySet().stream().mapToInt(Integer::intValue).toArray());
      t.putByteArray("c", zip(cells));
      t.putByteArray("l", zip(light));
      t.putInt("ox", o.getX());
      t.putInt("oy", o.getY());
      t.putInt("oz", o.getZ());
      t.putString("dim", there.dimension().location().toString());
      t.putString("bioma", there.getBiome(o).unwrapKey().map(k -> k.location().toString()).orElse("minecraft:plains"));
      t.putBoolean("ceu", there.dimensionType().hasSkyLight());
      Net.toPlayer(p, "vista", t);
   }

   private static byte[] zip(byte[] b) {
      java.util.zip.Deflater z = new java.util.zip.Deflater(6);
      z.setInput(b);
      z.finish();
      java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
      byte[] k = new byte[8192];
      while (!z.finished()) {
         o.write(k, 0, z.deflate(k));
      }

      z.end();
      return o.toByteArray();
   }

   // ---- entidade ----

   @Override
   protected void readAdditionalSaveData(CompoundTag t) {
      this.entityData.set(INFO, t.getCompound("info"));
      this.owner = t.hasUUID("dono") ? t.getUUID("dono") : null;
      this.partner = t.hasUUID("par") ? t.getUUID("par") : UUID.randomUUID();
   }

   @Override
   protected void addAdditionalSaveData(CompoundTag t) {
      t.put("info", this.info());
      if (this.owner != null) {
         t.putUUID("dono", this.owner);
      }

      if (this.partner != null) {
         t.putUUID("par", this.partner);
      }
   }

   @Override
   public boolean shouldRenderAtSqrDistance(double d) {
      return d < 96.0 * 96.0;
   }

   @Override
   public boolean ignoreExplosion() {
      return true;
   }

   @Override
   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
