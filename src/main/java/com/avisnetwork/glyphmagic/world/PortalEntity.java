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
   private final Map<UUID, Integer> seen = new HashMap<>();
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

   private Vec3 dest() {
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
               o.sendView(p);
            }
         }
         default -> {
         }
      }
   }

   public static PortalEntity open(ServerPlayer p, CompoundTag to) {
      ServerLevel there = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(to.getString("dim"))));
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
      dest = safe(there, dest);
      PortalEntity a = Things.PORTAL.get().create(level), b = Things.PORTAL.get().create(there);
      float back = Math.round((p.getYRot() + 180.0F) / 15.0F) * 15.0F;
      a.moveTo(here.x, here.y, here.z, back, 0.0F);
      b.moveTo(dest.x, dest.y, dest.z, yaw, 0.0F);
      a.owner = b.owner = p.getUUID();
      a.partner = b.getUUID();
      b.partner = a.getUUID();
      a.entityData.set(INFO, place(to.getString("nome"), there.dimension(), dest, yaw));
      b.entityData.set(INFO, place(p.getGameProfile().getName(), level.dimension(), here, back));
      level.addFreshEntity(a);
      there.addFreshEntity(b);
      Vec3 mid = here.add(0.0, 1.6, 0.0);
      new Fx(FxMsg.SHOCK, mid).to(look).p(1).size(4.0).color(0xE43FCB, 0x5FE0B4).life(18).send(level);
      new Fx(FxMsg.BURST, mid).size(1.6).p(4).color(0xE43FCB, 0xFFC0F4).life(30).send(level);
      Fx.sound(level, mid, SoundEvents.END_PORTAL_SPAWN, 0.4, 1.7);
      Fx.sound(level, mid, SoundEvents.PORTAL_TRIGGER, 0.4, 1.5);
      return a;
   }

   private static void load(ServerLevel l, Vec3 at) {
      ChunkPos c = new ChunkPos(BlockPos.containing(at));
      l.getChunkSource().addRegionTicket(TicketType.PORTAL, c, 3, BlockPos.containing(at));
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

      Vec3 n = facing(this.getYRot());
      Vec3 mid = this.position().add(0.0, 1.6, 0.0);
      for (Entity e : l.getEntities(this, new AABB(mid, mid).inflate(2.4), e -> !(e instanceof PortalEntity) && !e.isPassenger() && (e instanceof LivingEntity || e instanceof ItemEntity || e instanceof Projectile))) {
         Vec3 c = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
         Vec3 next = c.add(e.getDeltaMovement());
         double now = c.subtract(mid).dot(n), then = next.subtract(mid).dot(n);
         Vec3 off = c.subtract(mid).subtract(n.scale(now));
         boolean inside = Math.hypot(off.x, off.z) < 1.25 && Math.abs(off.y) < 1.8;
         long clock = l.getServer().overworld().getGameTime();
         if (inside && (Math.abs(now) < 0.45 || now * then < 0.0)) {
            if (clock - e.getPersistentData().getLong("glyphmagic_portal") > 15L) {
               this.send(e, clock);
            } else { // acabou de chegar e ainda esta na boca: so volta se sair e entrar de novo
               e.getPersistentData().putLong("glyphmagic_portal", clock);
            }
         }
      }
   }

   /** Um passo a frente da boca; se ali tiver um degrau, em cima dele, para ninguem nascer dentro da pedra e ser cuspido de volta. */
   public static Vec3 exit(ServerLevel l, Vec3 at, Vec3 out, int tall) {
      Vec3 to = at.add(out.scale(0.9)).add(0.0, 0.05, 0.0);
      for (int up = 0; up < 4; up++) {
         boolean free = true;
         for (int i = 0; i < tall; i++) {
            BlockPos q = BlockPos.containing(to.x, to.y + up + i, to.z);
            free &= l.getBlockState(q).getCollisionShape(l, q).isEmpty();
         }

         if (free) {
            return up == 0 ? to : new Vec3(to.x, Math.floor(to.y) + up + 0.05, to.z);
         }
      }

      return at.add(0.0, 0.05, 0.0); // parede mesmo: fica na boca
   }

   private void send(Entity e, long clock) {
      ServerLevel there = this.destLevel();
      if (there == null) {
         return;
      }

      e.getPersistentData().putLong("glyphmagic_portal", clock);
      Vec3 at = this.dest();
      load(there, at);
      float yaw = this.info().getFloat("yaw");
      Vec3 out = facing(yaw);
      Vec3 to = exit(there, at, out, e.getBbHeight() > 1.0F ? 2 : 1);
      double speed = e.getDeltaMovement().horizontalDistance();
      Vec3 v = out.scale(Math.max(0.15, speed)).add(0.0, e.getDeltaMovement().y * 0.5, 0.0);
      Fx.sound((ServerLevel)this.level(), this.position(), SoundEvents.ENDERMAN_TELEPORT, 0.5, 1.5);
      if (e instanceof ServerPlayer p) {
         p.teleportTo(there, to.x, to.y, to.z, yaw, p.getXRot());
         p.resetFallDistance();
      } else if (there == this.level()) {
         e.teleportTo(to.x, to.y, to.z);
         e.setYRot(yaw);
         e.setDeltaMovement(v);
         e.hurtMarked = true;
         e.fallDistance = 0.0F;
      } else {
         e.changeDimension(there, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity x, ServerLevel d, Function<ServerLevel, PortalInfo> f) {
               return new PortalInfo(to, v, yaw, x.getXRot());
            }

            @Override
            public Entity placeEntity(Entity x, ServerLevel from, ServerLevel d, float y, Function<Boolean, Entity> f) {
               Entity r = f.apply(false);
               if (r != null) {
                  r.getPersistentData().putLong("glyphmagic_portal", clock);
               }

               return r;
            }
         });
      }

      Fx.sound(there, to, SoundEvents.ENDERMAN_TELEPORT, 0.5, 1.5);
   }

   // ---- a vista ----

   /** Manda para o jogador uma amostra dos blocos do outro lado, para ele ver atraves. */
   private void sendView(ServerPlayer p) {
      Integer last = this.seen.get(p.getUUID());
      if (last != null && this.tickCount - last < 15) {
         return;
      }

      this.seen.put(p.getUUID(), this.tickCount);
      ServerLevel there = this.destLevel();
      if (there == null) {
         return;
      }

      Vec3 at = this.dest();
      load(there, at);
      float yaw = this.info().getFloat("yaw");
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

      CompoundTag t = new CompoundTag();
      t.putInt("id", this.getId());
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
