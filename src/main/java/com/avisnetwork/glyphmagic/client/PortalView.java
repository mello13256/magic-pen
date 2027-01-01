package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.world.PortalEntity;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;

/** O que se ve atraves do portal: uma amostra dos blocos do outro lado, desenhada com a perspectiva certa. */
final class PortalView {
   private static final Map<Integer, Scene> SCENES = new HashMap<>();
   private static RenderTarget target;
   /** De um portal para o par dele, para guardar a vista de volta antes de precisar. */
   private static final Map<Integer, Integer> PAIRS = new HashMap<>();
   private static final Map<Integer, CompoundTag> QUEUE = new LinkedHashMap<>();
   /** Reaproveitados: cada um segura memoria fora do Java. */
   private static Map<RenderType, BufferBuilder> builders;
   private static boolean working;
   private static MultiBufferSource.BufferSource bodies;
   /** Ligado enquanto se desenha gente dentro da vista. */
   static boolean busy;

   static final class Scene {
      final Map<RenderType, VertexBuffer> parts = new LinkedHashMap<>();
      int ox, oy, oz, sum;
      String dim = "";
      Holder<Biome> biome;
      long asked, got, used = System.currentTimeMillis();

      void close() {
         this.parts.values().forEach(VertexBuffer::close);
         this.parts.clear();
      }
   }

   private PortalView() {
   }

   static void clear() {
      SCENES.values().forEach(Scene::close);
      SCENES.clear();
      PAIRS.clear();
      QUEUE.clear();
   }

   /** Cada portal tem duas vistas: a de quem olha pela frente e a de quem olha por tras. */
   private static int key(int id, boolean front) {
      return id * 2 + (front ? 0 : 1);
   }

   static Scene peek(PortalEntity e, boolean front) {
      return SCENES.get(key(e.getId(), front));
   }

   /** Joga fora vistas de portais que ninguem olha faz tempo. */
   private static void prune() {
      if (SCENES.size() > 8) {
         long now = System.currentTimeMillis();
         SCENES.values().removeIf(x -> {
            if (now - x.used > 60000L) {
               x.close();
               return true;
            }

            return false;
         });
      }
   }

   private static byte[] unzip(byte[] b, int n) {
      byte[] r = new byte[n];
      java.util.zip.Inflater z = new java.util.zip.Inflater();
      z.setInput(b);
      try {
         int at = 0;
         while (at < n && !z.finished()) {
            int k = z.inflate(r, at, n - at);
            if (k == 0 && z.needsInput()) {
               break;
            }

            at += k;
         }
      } catch (java.util.zip.DataFormatException e) {
         return null;
      } finally {
         z.end();
      }

      return r;
   }

   /** Mundinho de mentira so com a amostra, para o desenhista de blocos do jogo trabalhar em cima. */
   private static final class Sample implements BlockAndTintGetter {
      final BlockState[] palette;
      final byte[] cells, light;
      final int ox, oy, oz, fx, fz;
      final Holder<Biome> biome;
      final net.minecraft.client.multiplayer.ClientLevel level;
      static final int W = PortalEntity.WIDE * 2 + 1, H = PortalEntity.DOWN + PortalEntity.UP + 1;

      Sample(BlockState[] palette, byte[] cells, byte[] light, int ox, int oy, int oz, int fx, int fz, Holder<Biome> biome, net.minecraft.client.multiplayer.ClientLevel level) {
         this.level = level;
         this.palette = palette;
         this.cells = cells;
         this.light = light;
         this.ox = ox;
         this.oy = oy;
         this.oz = oz;
         this.fx = fx;
         this.fz = fz;
         this.biome = biome;
      }

      int index(BlockPos p) {
         int dx = p.getX() - this.ox, dz = p.getZ() - this.oz;
         int x = -this.fz * dx + this.fx * dz, z = this.fx * dx + this.fz * dz, y = p.getY() - this.oy + PortalEntity.DOWN;
         return z < 0 || z >= PortalEntity.DEEP || Math.abs(x) > PortalEntity.WIDE || y < 0 || y >= H ? -1 : (z * W + x + PortalEntity.WIDE) * H + y;
      }

      @Override
      public BlockState getBlockState(BlockPos p) {
         int i = this.index(p);
         return i < 0 ? Blocks.AIR.defaultBlockState() : this.palette[(this.cells[i * 2] & 255) << 8 | this.cells[i * 2 + 1] & 255];
      }

      @Override
      public FluidState getFluidState(BlockPos p) {
         return this.getBlockState(p).getFluidState();
      }

      @Override
      public BlockEntity getBlockEntity(BlockPos p) {
         return null;
      }

      @Override
      public float getShade(Direction d, boolean shade) {
         return this.level.getShade(d, shade);
      }

      @Override
      public LevelLightEngine getLightEngine() {
         return this.level.getLightEngine();
      }

      @Override
      public int getBrightness(LightLayer l, BlockPos p) {
         int i = this.index(p);
         return i < 0 ? l == LightLayer.SKY ? 15 : 0 : l == LightLayer.SKY ? this.light[i] >> 4 & 15 : this.light[i] & 15;
      }

      @Override
      public int getRawBrightness(BlockPos p, int dark) {
         return Math.max(this.getBrightness(LightLayer.SKY, p) - dark, this.getBrightness(LightLayer.BLOCK, p));
      }

      @Override
      public int getBlockTint(BlockPos p, ColorResolver r) {
         return r.getColor(this.biome.value(), p.getX(), p.getZ());
      }

      @Override
      public int getHeight() {
         return this.level.getHeight();
      }

      @Override
      public int getMinBuildHeight() {
         return this.level.getMinBuildHeight();
      }
   }

   static void receive(CompoundTag t) {
      if (t.getInt("de") != t.getInt("id")) {
         PAIRS.put(t.getInt("de"), t.getInt("id"));
      }

      QUEUE.put(key(t.getInt("id"), t.getBoolean("frente")), t);
      next();
   }

   /** Monta uma vista por vez, fora da linha principal: sem engasgo ao chegar perto do portal. */
   private static void next() {
      Minecraft mc = Minecraft.getInstance();
      if (working || QUEUE.isEmpty() || mc.level == null) {
         return;
      }

      int key = QUEUE.keySet().iterator().next();
      CompoundTag t = QUEUE.remove(key);
      Vec3 f = PortalEntity.facing(t.getFloat("yaw"));
      int fx = (int)Math.round(f.x), fz = (int)Math.round(f.z);
      int n = Sample.W * Sample.H * PortalEntity.DEEP;
      byte[] cells = unzip(t.getByteArray("c"), n * 2), light = unzip(t.getByteArray("l"), n);
      if (cells == null || light == null) {
         return;
      }

      int[] ids = t.getIntArray("p");
      BlockState[] palette = new BlockState[ids.length];
      for (int i = 0; i < ids.length; i++) {
         palette[i] = Block.stateById(ids[i]);
      }

      var reg = mc.level.registryAccess().registryOrThrow(Registries.BIOME);
      Holder<Biome> biome = reg.getHolder(ResourceKey.create(Registries.BIOME, new ResourceLocation(t.getString("bioma")))).map(h -> (Holder<Biome>)h).orElseGet(() -> reg.holders().findFirst().get());
      Sample w = new Sample(palette, cells, light, t.getInt("ox"), t.getInt("oy"), t.getInt("oz"), fx, fz, biome, mc.level);
      if (builders == null) {
         builders = new LinkedHashMap<>();
         for (RenderType r : new RenderType[]{RenderType.solid(), RenderType.cutoutMipped(), RenderType.cutout(), RenderType.translucent()}) {
            builders.put(r, new BufferBuilder(1 << 18));
         }
      }

      working = true;
      java.util.concurrent.CompletableFuture.supplyAsync(() -> build(w, fx, fz), Util.backgroundExecutor()).whenCompleteAsync((made, bad) -> {
         working = false;
         if (bad != null) {
            GlyphMagic.LOGGER.warn("Vista do portal nao montou", bad);
            builders = null;
         } else if (mc.level != null) {
            upload(SCENES.computeIfAbsent(key, k -> new Scene()), t, biome, made);
         } else {
            made.values().forEach(BufferBuilder.RenderedBuffer::release);
         }

         next();
      }, mc);
   }

   private static Map<RenderType, BufferBuilder.RenderedBuffer> build(Sample w, int fx, int fz) {
      BlockRenderDispatcher br = Minecraft.getInstance().getBlockRenderer();
      RandomSource rnd = RandomSource.create();
      Map<RenderType, BufferBuilder> open = builders;
      open.values().forEach(b -> b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK));
      PoseStack pose = new PoseStack();
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      for (int z = 0; z < PortalEntity.DEEP; z++) {
         for (int x = -PortalEntity.WIDE; x <= PortalEntity.WIDE; x++) {
            for (int y = -PortalEntity.DOWN; y <= PortalEntity.UP; y++) {
               int rx = -fz * x + fx * z, rz = fx * x + fz * z;
               q.set(w.ox + rx, w.oy + y, w.oz + rz);
               BlockState b = w.getBlockState(q);
               if (b.isAir()) {
                  continue;
               }

               FluidState fluid = b.getFluidState();
               if (!fluid.isEmpty()) {
                  RenderType r = ItemBlockRenderTypes.getRenderLayer(fluid);
                  BufferBuilder out = open.get(r);
                  if (out != null) {
                     br.renderLiquid(q, w, new Shifted(out, rx - (q.getX() & 15), y - (q.getY() & 15), rz - (q.getZ() & 15)), b, fluid);
                  }
               }

               if (b.getRenderShape() == RenderShape.MODEL) {
                  var model = br.getBlockModel(b);
                  pose.pushPose();
                  pose.translate(rx, y, rz);
                  rnd.setSeed(b.getSeed(q));
                  for (RenderType r : model.getRenderTypes(b, rnd, ModelData.EMPTY)) {
                     BufferBuilder out = open.getOrDefault(r, open.get(RenderType.cutout()));
                     br.renderBatched(b, q, w, pose, out, true, rnd, ModelData.EMPTY, r);
                  }

                  pose.popPose();
               }
            }
         }
      }

      Map<RenderType, BufferBuilder.RenderedBuffer> made = new LinkedHashMap<>();
      open.forEach((r, b) -> made.put(r, b.end()));
      return made;
   }

   private static void upload(Scene s, CompoundTag t, Holder<Biome> biome, Map<RenderType, BufferBuilder.RenderedBuffer> made) {
      boolean first = s.parts.isEmpty();
      s.close();
      s.ox = t.getInt("ox");
      s.oy = t.getInt("oy");
      s.oz = t.getInt("oz");
      s.dim = t.getString("dim");
      s.sum = t.getInt("soma");
      s.biome = biome;
      s.got = first ? System.currentTimeMillis() : s.got;
      made.forEach((r, d) -> {
         if (d.isEmpty()) {
            d.release();
         } else {
            VertexBuffer v = new VertexBuffer(VertexBuffer.Usage.STATIC);
            v.bind();
            v.upload(d);
            VertexBuffer.unbind();
            s.parts.put(r, v);
         }
      });
   }

   /** Agua e lava saem em coordenadas de pedaco 16x16; isto leva para o lugar certo. */
   private record Shifted(VertexConsumer to, double x, double y, double z) implements VertexConsumer {
      @Override
      public VertexConsumer vertex(double a, double b, double c) {
         this.to.vertex(a + this.x, b + this.y, c + this.z);
         return this;
      }

      @Override
      public VertexConsumer color(int r, int g, int b, int a) {
         this.to.color(r, g, b, a);
         return this;
      }

      @Override
      public VertexConsumer uv(float u, float v) {
         this.to.uv(u, v);
         return this;
      }

      @Override
      public VertexConsumer overlayCoords(int u, int v) {
         this.to.overlayCoords(u, v);
         return this;
      }

      @Override
      public VertexConsumer uv2(int u, int v) {
         this.to.uv2(u, v);
         return this;
      }

      @Override
      public VertexConsumer normal(float a, float b, float c) {
         this.to.normal(a, b, c);
         return this;
      }

      @Override
      public void endVertex() {
         this.to.endVertex();
      }

      @Override
      public void defaultColor(int r, int g, int b, int a) {
         this.to.defaultColor(r, g, b, a);
      }

      @Override
      public void unsetDefaultColor() {
         this.to.unsetDefaultColor();
      }
   }

   private static void ask(String what, PortalEntity e, boolean front, Scene s) {
      s.asked = System.currentTimeMillis();
      CompoundTag t = new CompoundTag();
      t.putString("a", what);
      t.putInt("id", e.getId());
      t.putBoolean("frente", front);
      t.putInt("tem", s.parts.isEmpty() ? 0 : s.sum);
      Net.toServer("portal", t);
   }

   /** Pede a vista ao servidor de tempos em tempos enquanto o jogador esta perto; bem perto, pede tambem a da volta. */
   static Scene scene(PortalEntity e, boolean front) {
      Scene s = SCENES.computeIfAbsent(key(e.getId(), front), k -> new Scene());
      long now = System.currentTimeMillis();
      s.used = now;
      double d = e.distanceTo(Minecraft.getInstance().player);
      if (now - s.asked > (s.parts.isEmpty() ? 1500 : d < 12 ? 8000 : 30000) && d < 64) {
         ask("ver", e, front, s);
         prune();
      } else if (d < 10 && !s.parts.isEmpty()) {
         Integer pair = PAIRS.get(e.getId());
         Scene back = pair == null ? PENDING.computeIfAbsent(key(e.getId(), front), k -> new Scene()) : SCENES.computeIfAbsent(key(pair, front), k -> new Scene());
         back.used = now;
         if (now - back.asked > (back.parts.isEmpty() ? 1500 : 10000)) {
            ask("ver par", e, front, back);
         }
      }

      return s;
   }

   /** So marca a hora do pedido enquanto nao se sabe quem e o par. */
   private static final Map<Integer, Scene> PENDING = new HashMap<>();

   static boolean has(Scene s) {
      return s != null && !s.parts.isEmpty();
   }

   private static net.minecraft.client.renderer.texture.DynamicTexture light;

   /** A tabela de luz do jogo, refeita para a dimensao de la: sem isto a Margem vista da noite sairia azulada. */
   private static boolean glow(String dim) {
      Minecraft mc = Minecraft.getInstance();
      var type = mc.level.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE).get(new ResourceLocation(dim));
      if (type == null) {
         return false;
      }

      if (light == null) {
         light = new net.minecraft.client.renderer.texture.DynamicTexture(16, 16, false);
         light.setFilter(true, false);
      }

      float day = 1.0F - Mth.clamp(1.0F - (Mth.cos(type.timeOfDay(mc.level.getDayTime()) * Mth.TWO_PI) * 2.0F + 0.2F), 0.0F, 1.0F);
      day = day * 0.8F + 0.2F;
      float gamma = Math.max(0.0F, mc.options.gamma().get().floatValue()), up = day * 0.95F + 0.05F;
      boolean bright = dim.equals("minecraft:the_end");
      org.joml.Vector3f moon = new org.joml.Vector3f(day, day, 1.0F).lerp(new org.joml.Vector3f(1.0F, 1.0F, 1.0F), 0.35F);
      for (int s = 0; s < 16; s++) {
         for (int b = 0; b < 16; b++) {
            float x = net.minecraft.client.renderer.LightTexture.getBrightness(type, s) * up, y = net.minecraft.client.renderer.LightTexture.getBrightness(type, b) * 1.5F;
            org.joml.Vector3f c = new org.joml.Vector3f(y, y * ((y * 0.6F + 0.4F) * 0.6F + 0.4F), y * (y * y * 0.6F + 0.4F));
            if (bright) {
               c.lerp(new org.joml.Vector3f(0.99F, 1.12F, 1.0F), 0.25F);
            } else {
               c.add(new org.joml.Vector3f(moon).mul(x)).lerp(new org.joml.Vector3f(0.75F, 0.75F, 0.75F), 0.04F);
            }

            int rgb = 0;
            for (int k = 0; k < 3; k++) {
               float v = Mth.clamp(c.get(k), 0.0F, 1.0F), q = 1.0F - v;
               v = Mth.lerp(gamma, v, 1.0F - q * q * q * q);
               v = Mth.clamp(Mth.lerp(0.04F, v, 0.75F), 0.0F, 1.0F);
               rgb |= (int)(v * 255.0F) << k * 8; // a imagem guarda azul, verde, vermelho
            }

            light.getPixels().setPixelRGBA(b, s, 0xFF000000 | rgb);
         }
      }

      light.upload();
      return true;
   }

   private static Vec3 color(int c) {
      return new Vec3((c >> 16 & 255) / 255.0, (c >> 8 & 255) / 255.0, (c & 255) / 255.0);
   }

   /** O ceu de la, com sol, lua e estrelas no lugar certo. */
   private static void heaven(Scene s, boolean same, Matrix4f view, double turn, float pt) {
      Minecraft mc = Minecraft.getInstance();
      PoseStack p = new PoseStack();
      p.last().pose().set(view);
      p.mulPose(Axis.YP.rotationDegrees((float)turn));
      p.last().normal().set(new org.joml.Matrix3f(p.last().pose()));
      var cam = mc.gameRenderer.getMainCamera();
      Runnable fog = () -> net.minecraft.client.renderer.FogRenderer.setupFog(cam, net.minecraft.client.renderer.FogRenderer.FogMode.FOG_SKY, mc.gameRenderer.getRenderDistance(), false, pt);
      Vec3 c = Shade.cam, r = Shade.right, u = Shade.up;
      if (same) {
         mc.levelRenderer.renderSky(p, RenderSystem.getProjectionMatrix(), pt, cam, false, fog);
      } else if (s.dim.equals("glyphmagic:margem")) {
         net.minecraftforge.client.DimensionSpecialEffectsManager.getForType(GlyphMagic.id("margem")).renderSky(mc.level, 0, pt, p, cam, RenderSystem.getProjectionMatrix(), false, () -> {
         });
      }

      Shade.cam = c;
      Shade.right = r;
      Shade.up = u;
   }

   /** A cor do horizonte de la, com a mesma conta que o jogo faz: nevoa do bioma, hora do dia e um pouco de ceu. */
   private static Vec3 sky(Scene s) {
      if (s.dim.equals("minecraft:the_end")) {
         return new Vec3(0.05, 0.03, 0.08);
      }

      Minecraft mc = Minecraft.getInstance();
      boolean over = s.dim.equals("minecraft:overworld"), margin = s.dim.equals("glyphmagic:margem");
      double d = Mth.frac((margin ? 13200.0 : over ? mc.level.getDayTime() : 18000.0) / 24000.0 - 0.25), t = (d * 2.0 + 0.5 - Math.cos(d * Math.PI) / 2.0) / 3.0;
      double day = Mth.clamp(Math.cos(t * Math.PI * 2.0) * 2.0 + 0.5, 0.0, 1.0);
      Vec3 fog = color(s.biome.value().getFogColor()), up = color(s.biome.value().getSkyColor()).scale(day);
      if (over) {
         fog = fog.multiply(day * 0.94 + 0.06, day * 0.94 + 0.06, day * 0.91 + 0.09);
      }

      double k = 1.0 - Math.pow(0.25 + 0.75 * mc.options.getEffectiveRenderDistance() / 32.0, 0.25);
      return fog.lerp(up, k);
   }

   /**
    * Desenha o outro lado numa tela a parte, do ponto de vista da camera.
    * O ponto dest de la fica em cima do ponto at de ca, girado em turn graus.
    */
   static void paint(Scene s, Matrix4f view, Vec3 cam, Vec3 at, Vec3 dest, double turn, PortalEntity door, float pt) {
      s.used = System.currentTimeMillis();
      Minecraft mc = Minecraft.getInstance();
      RenderTarget main = mc.getMainRenderTarget();
      if (target == null) {
         target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
      } else if (target.width != main.width || target.height != main.height) {
         target.resize(main.width, main.height, Minecraft.ON_OSX);
      }

      float[] fc = RenderSystem.getShaderFogColor().clone();
      boolean same = s.dim.equals(mc.level.dimension().location().toString());
      Vec3 sky = same ? new Vec3(fc[0], fc[1], fc[2]) : sky(s);
      PoseStack mv = RenderSystem.getModelViewStack(); // tudo aqui ja vem com a camera na propria matriz
      mv.pushPose();
      mv.setIdentity();
      RenderSystem.applyModelViewMatrix();
      target.setClearColor((float)sky.x, (float)sky.y, (float)sky.z, 1);
      target.clear(Minecraft.ON_OSX);
      target.bindWrite(true);
      PoseStack p = new PoseStack();
      p.last().pose().set(view);
      p.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
      p.mulPose(Axis.YP.rotationDegrees((float)turn));
      p.pushPose();
      p.translate(s.ox - dest.x, s.oy - dest.y, s.oz - dest.z);
      float f0 = RenderSystem.getShaderFogStart(), f1 = RenderSystem.getShaderFogEnd();
      heaven(s, same, view, turn, pt);
      target.bindWrite(false);
      RenderSystem.setShaderFogStart(PortalEntity.DEEP * 0.55F + (float)cam.distanceTo(at));
      RenderSystem.setShaderFogEnd(PortalEntity.DEEP * 0.98F + (float)cam.distanceTo(at));
      RenderSystem.setShaderFogColor((float)sky.x, (float)sky.y, (float)sky.z, 1);
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      boolean lit = (!same || Passage.active()) && glow(s.dim);
      s.parts.forEach((r, v) -> {
         r.setupRenderState();
         if (lit) {
            RenderSystem.setShaderTexture(2, light.getId());
         }

         target.bindWrite(false);
         v.bind();
         v.drawWithShader(p.last().pose(), RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
         VertexBuffer.unbind();
         r.clearRenderState();
      });
      p.popPose();
      if (door != null) {
         people(s, p, view, cam, dest, door, pt);
      }

      RenderSystem.setShaderFogStart(f0);
      RenderSystem.setShaderFogEnd(f1);
      RenderSystem.setShaderFogColor(fc[0], fc[1], fc[2], fc[3]);
      mv.popPose();
      RenderSystem.applyModelViewMatrix();
      main.bindWrite(true);
      RenderSystem.setShaderTexture(1, target.getColorTextureId());
   }

   static int texture() {
      return target.getColorTextureId();
   }

   /** Quem esta do outro lado (se for na mesma dimensao) e a metade de quem esta passando agora. */
   private static void people(Scene s, PoseStack there, Matrix4f view, Vec3 cam, Vec3 dest, PortalEntity door, float pt) {
      Minecraft mc = Minecraft.getInstance();
      boolean front = door.side(cam) >= 0;
      int n = 0;
      if (s.dim.equals(mc.level.dimension().location().toString())) {
         Vec3 out = PortalEntity.facing(door.info().getFloat("yaw")).scale(front ? 1 : -1);
         for (Entity e : mc.level.getEntities((Entity)null, new AABB(dest, dest).inflate(26.0, 14.0, 26.0), e -> !(e instanceof PortalEntity) && !e.isInvisible())) {
            Vec3 at = e.getPosition(pt);
            if (at.subtract(dest).dot(out) > -0.4 && n++ < 24) {
               body(e, there, at.subtract(dest), pt);
            }
         }
      }

      PoseStack here = new PoseStack();
      here.last().pose().set(view);
      for (Entity e : mc.level.getEntities((Entity)null, new AABB(door.position(), door.position()).inflate(2.0, 3.0, 2.0), e -> !(e instanceof PortalEntity) && !e.isInvisible())) {
         if (!(e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) && halfway(door, e, pt) && door.side(e.getPosition(pt)) >= 0 == front) {
            body(e, here, e.getPosition(pt).subtract(cam), pt);
         }
      }

      if (bodies != null) {
         bodies.endBatch();
      }
   }

   /** O corpo esta cortado pelo plano do portal neste instante? */
   static boolean halfway(PortalEntity o, Entity e, float pt) {
      Vec3 at = e.getPosition(pt);
      return Math.abs(o.side(at)) < e.getBbWidth() * 0.5 + 0.25 && o.within(at, 0.0);
   }

   static void body(Entity e, PoseStack p, Vec3 at, float pt) {
      Minecraft mc = Minecraft.getInstance();
      if (bodies == null) {
         bodies = MultiBufferSource.immediate(new BufferBuilder(1 << 16));
      }

      var d = mc.getEntityRenderDispatcher();
      busy = true;
      d.setRenderShadow(false);
      try {
         d.render(e, at.x, at.y, at.z, Mth.lerp(pt, e.yRotO, e.getYRot()), pt, p, bodies, d.getPackedLightCoords(e, pt));
      } finally {
         d.setRenderShadow(mc.options.entityShadows().get());
         busy = false;
      }
   }

   /** Quem esta com meio corpo no portal par aparece com a outra metade saindo daqui. */
   static void halves(PortalEntity e, PoseStack pose, Vec3 cam, float pt) {
      Minecraft mc = Minecraft.getInstance();
      if (!e.info().getString("dim").equals(mc.level.dimension().location().toString())) {
         return;
      }

      Vec3 dest = e.dest();
      for (PortalEntity q : mc.level.getEntitiesOfClass(PortalEntity.class, new AABB(dest, dest).inflate(1.0))) {
         if (q == e || q.dest().distanceToSqr(e.position()) > 1.0) {
            continue;
         }

         for (Entity x : mc.level.getEntities((Entity)null, new AABB(dest, dest).inflate(2.0, 3.0, 2.0), x -> !(x instanceof PortalEntity) && !x.isInvisible())) {
            if (halfway(q, x, pt) && q.side(x.getPosition(pt)) >= 0 == e.side(cam) >= 0) {
               Vec3 to = q.map(x.getPosition(pt)).subtract(e.getPosition(pt));
               pose.pushPose();
               pose.translate(to.x, to.y, to.z);
               pose.mulPose(Axis.YP.rotationDegrees(-q.turn()));
               body(x, pose, Vec3.ZERO, pt);
               pose.popPose();
            }
         }
      }

      if (bodies != null) {
         bodies.endBatch();
      }
   }
}
