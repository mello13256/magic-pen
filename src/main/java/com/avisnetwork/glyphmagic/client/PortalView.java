package com.avisnetwork.glyphmagic.client;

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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;

/** O que se ve atraves do portal: uma amostra dos blocos do outro lado, desenhada com a perspectiva certa. */
final class PortalView {
   private static final Map<Integer, Scene> SCENES = new HashMap<>();
   private static RenderTarget target;

   static final class Scene {
      final Map<RenderType, VertexBuffer> parts = new LinkedHashMap<>();
      int ox, oy, oz;
      boolean sky;
      String dim;
      long asked, got;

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
      static final int W = PortalEntity.WIDE * 2 + 1, H = PortalEntity.DOWN + PortalEntity.UP + 1;

      Sample(BlockState[] palette, byte[] cells, byte[] light, int ox, int oy, int oz, int fx, int fz, Holder<Biome> biome) {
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
         return Minecraft.getInstance().level.getShade(d, shade);
      }

      @Override
      public LevelLightEngine getLightEngine() {
         return Minecraft.getInstance().level.getLightEngine();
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
         return Minecraft.getInstance().level.getHeight();
      }

      @Override
      public int getMinBuildHeight() {
         return Minecraft.getInstance().level.getMinBuildHeight();
      }
   }

   static void receive(CompoundTag t) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || !(mc.level.getEntity(t.getInt("id")) instanceof PortalEntity e)) {
         return;
      }

      Vec3 f = PortalEntity.facing(e.info().getFloat("yaw"));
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
      Scene s = SCENES.computeIfAbsent(e.getId(), k -> new Scene());
      s.close();
      s.ox = t.getInt("ox");
      s.oy = t.getInt("oy");
      s.oz = t.getInt("oz");
      s.sky = t.getBoolean("ceu");
      s.dim = t.getString("dim");
      s.got = System.currentTimeMillis();
      Sample w = new Sample(palette, cells, light, s.ox, s.oy, s.oz, fx, fz, biome);
      BlockRenderDispatcher br = mc.getBlockRenderer();
      RandomSource rnd = RandomSource.create();
      Map<RenderType, BufferBuilder> open = new LinkedHashMap<>();
      for (RenderType r : new RenderType[]{RenderType.solid(), RenderType.cutoutMipped(), RenderType.cutout(), RenderType.translucent()}) {
         BufferBuilder b = new BufferBuilder(1 << 18);
         b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
         open.put(r, b);
      }

      PoseStack pose = new PoseStack();
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      for (int z = 0; z < PortalEntity.DEEP; z++) {
         for (int x = -PortalEntity.WIDE; x <= PortalEntity.WIDE; x++) {
            for (int y = -PortalEntity.DOWN; y <= PortalEntity.UP; y++) {
               int rx = -fz * x + fx * z, rz = fx * x + fz * z;
               q.set(s.ox + rx, s.oy + y, s.oz + rz);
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

      open.forEach((r, b) -> {
         BufferBuilder.RenderedBuffer d = b.end();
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

   /** Pede a vista ao servidor de tempos em tempos enquanto o jogador esta perto. */
   static Scene scene(PortalEntity e) {
      Scene s = SCENES.computeIfAbsent(e.getId(), k -> new Scene());
      long now = System.currentTimeMillis();
      double d = e.distanceTo(Minecraft.getInstance().player);
      if (now - s.asked > (s.parts.isEmpty() ? 1500 : d < 12 ? 6000 : 20000) && d < 64) {
         s.asked = now;
         CompoundTag t = new CompoundTag();
         t.putString("a", "ver");
         t.putInt("id", e.getId());
         Net.toServer("portal", t);
      }

      return s;
   }

   static boolean has(Scene s) {
      return !s.parts.isEmpty();
   }

   /** Desenha o outro lado numa tela a parte e deixa ela pronta para o shader do portal. */
   static void paint(Scene s, PortalEntity e, Matrix4f view, Vec3 cam) {
      Minecraft mc = Minecraft.getInstance();
      RenderTarget main = mc.getMainRenderTarget();
      if (target == null) {
         target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
      } else if (target.width != main.width || target.height != main.height) {
         target.resize(main.width, main.height, Minecraft.ON_OSX);
      }

      Vec3 sky;
      if (s.dim.equals("minecraft:the_nether")) {
         sky = new Vec3(0.20, 0.03, 0.03);
      } else if (s.dim.equals("minecraft:the_end")) {
         sky = new Vec3(0.05, 0.03, 0.08);
      } else if (mc.level.dimensionType().hasSkyLight()) {
         sky = mc.level.getSkyColor(cam, mc.getFrameTime()).add(0.10, 0.10, 0.08);
      } else {
         sky = new Vec3(0.55, 0.70, 0.95);
      }

      target.setClearColor((float)sky.x, (float)sky.y, (float)sky.z, 1);
      target.clear(Minecraft.ON_OSX);
      target.bindWrite(true);
      Vec3 at = e.position();
      double yawA = e.getYRot(), yawB = e.info().getFloat("yaw");
      boolean front = cam.subtract(at).dot(PortalEntity.facing(e.getYRot())) >= 0;
      // Do lado de ca se olha contra a frente do portal; do lado de la se olha a favor.
      double turn = yawB - yawA + (front ? 180 : 0);
      CompoundTag t = e.info();
      PoseStack p = new PoseStack();
      p.last().pose().set(view);
      p.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
      p.mulPose(Axis.YP.rotationDegrees((float)turn));
      p.translate(s.ox - t.getDouble("x"), s.oy - t.getDouble("y"), s.oz - t.getDouble("z"));
      float f0 = RenderSystem.getShaderFogStart(), f1 = RenderSystem.getShaderFogEnd();
      float[] fc = RenderSystem.getShaderFogColor().clone();
      RenderSystem.setShaderFogStart(PortalEntity.DEEP * 0.55F + (float)cam.distanceTo(at));
      RenderSystem.setShaderFogEnd(PortalEntity.DEEP * 0.98F + (float)cam.distanceTo(at));
      RenderSystem.setShaderFogColor((float)sky.x, (float)sky.y, (float)sky.z, 1);
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      s.parts.forEach((r, v) -> {
         r.setupRenderState();
         target.bindWrite(false);
         v.bind();
         v.drawWithShader(p.last().pose(), RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
         VertexBuffer.unbind();
         r.clearRenderState();
      });
      RenderSystem.setShaderFogStart(f0);
      RenderSystem.setShaderFogEnd(f1);
      RenderSystem.setShaderFogColor(fc[0], fc[1], fc[2], fc[3]);
      main.bindWrite(true);
      RenderSystem.setShaderTexture(1, target.getColorTextureId());
   }
}
