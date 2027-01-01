package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.world.PortalEntity;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * A travessia vista por quem passa. O jogo do jogador percebe o instante em que ele cruza o plano e ja o poe do outro lado,
 * na mesma posicao, direcao e velocidade. Enquanto o lugar novo nao carrega, a vista do portal cobre a tela no ponto exato.
 */
final class Passage {
   /** Esperando o servidor trocar de dimensao: ainda estamos no mundo antigo, mas o olho pode ja ter passado. */
   private static PortalEntity door;
   private static boolean front;
   private static boolean arriving, settled, drawn;
   private static PortalView.Scene scene;
   private static Vec3 dest = Vec3.ZERO, motion = Vec3.ZERO;
   private static String dim = "";
   private static float yaw, pitch;
   private static boolean sprint;
   private static long since;
   /** Tiques desde a travessia: numa travada eles param junto com o jogo. */
   private static int ticks;
   private static boolean landed, ready;
   /** Tempo contado so em quadros desenhados: num engasgo o relogio anda, mas ninguem viu nada. */
   private static double waited, faded;
   private static long lastFrame;
   static String why = "";
   private static RenderTarget still;
   /** Ha um portal por perto: vale guardar cada quadro, porque a travessia pode ser no proximo tique. */
   private static boolean near;
   private static Matrix4f view = new Matrix4f();
   /** Para os testes: quantas travessias e quantos quadros ficaram sem mundo. */
   static int count, blank;

   private Passage() {
   }

   static boolean active() {
      return door != null || arriving;
   }

   static void stop() {
      door = null;
      arriving = false;
      scene = null;
   }

   private static void fresh() {
      landed = ready = false;
      waited = faded = 0.0;
      lastFrame = 0L;
      ticks = 0;
   }

   private static String here() {
      return Minecraft.getInstance().level.dimension().location().toString();
   }

   // ---- a cada tique ----

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer p = mc.player;
      if (p == null) {
         return;
      }

      long now = System.currentTimeMillis();
      ticks++;
      if (door != null) {
         if (here().equals(dim)) {
            door = null;
            arriving = true;
            settled = false;
            since = now;
            fresh();
         } else {
            yaw = p.getYRot() + door.turn();
            pitch = p.getXRot();
            motion = door.turned(p.getDeltaMovement());
            sprint = p.isSprinting();
            if (ticks > 200) {
               stop();
            }

            return;
         }
      }

      if (arriving) {
         if (!here().equals(dim)) {
            stop();
         } else if (!settled) {
            if (p.position().distanceToSqr(dest) < 100.0) { // o servidor ja disse onde: retoma o passo
               settled = true;
               p.setYRot(yaw);
               p.yRotO = yaw;
               p.setXRot(pitch);
               p.xRotO = pitch;
               p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = p.yBob = p.yBobO = yaw;
               p.setDeltaMovement(motion);
               p.setSprinting(sprint);
            }
         } else {
            arrive(mc, p, now);
         }

         if (ticks > 400) {
            why = "demorou demais";
            stop();
         }
      }

      near = false;
      if (p.isPassenger() || p.isSleeping() || !p.isAlive()) {
         return;
      }

      Vec3 at = p.position(), old = new Vec3(p.xo, p.yo, p.zo);
      if (old.distanceToSqr(at) > 64.0) {
         return; // teleporte comum
      }

      for (PortalEntity o : mc.level.getEntitiesOfClass(PortalEntity.class, p.getBoundingBox().inflate(5.0))) {
         near |= Math.abs(o.side(at)) < 1.4 && o.within(at, 0.5);
         if (o.tickCount < 6) {
            continue;
         }

         if (o.crossing(old, at) >= 0.0) {
            cross(mc, p, o, old, at);
            return;
         }

         if (p.horizontalCollision && Math.abs(o.side(at)) < 0.75 && o.within(at, 0.0)) { // parede colada atras da boca
            Vec2 k = p.input.getMoveVector();
            double a = Math.toRadians(p.getYRot());
            Vec3 want = new Vec3(k.x * Math.cos(a) - k.y * Math.sin(a), 0.0, k.y * Math.cos(a) + k.x * Math.sin(a));
            if (want.dot(PortalEntity.facing(o.face())) * Math.signum(o.side(at)) < -0.3) {
               cross(mc, p, o, old, o.through(at));
               return;
            }
         }
      }
   }

   private static void cross(Minecraft mc, LocalPlayer p, PortalEntity o, Vec3 old, Vec3 at) {
      count++;
      front = o.side(old) >= 0;
      scene = PortalView.peek(o, front);
      dest = o.dest();
      dim = o.info().getString("dim");
      since = System.currentTimeMillis();
      fresh(); // a foto da tela e a do ultimo quadro: copiar aqui, fora do desenho, derrubava o jogo com o VulkanMod
      CompoundTag t = new CompoundTag();
      t.putString("a", "cruzar");
      t.putInt("id", o.getId());
      t.putDouble("x", at.x);
      t.putDouble("y", at.y);
      t.putDouble("z", at.z);
      Net.toServer("portal", t);
      if (!here().equals(dim)) {
         door = o;
         arriving = false;
         yaw = p.getYRot() + o.turn();
         pitch = p.getXRot();
         motion = o.turned(p.getDeltaMovement());
         sprint = p.isSprinting();
         return;
      }

      Vec3 to = o.map(at), was = o.map(old);
      if (mc.level.hasChunkAt(BlockPos.containing(to))) {
         double up = PortalEntity.lift(mc.level, to, p.getBbHeight());
         if (up > 0.0) {
            to = to.add(0.0, up, 0.0);
            was = was.add(0.0, up, 0.0);
         }
      }

      float k = o.turn();
      p.setPos(to);
      p.xo = p.xOld = was.x;
      p.yo = p.yOld = was.y;
      p.zo = p.zOld = was.z;
      p.setYRot(p.getYRot() + k);
      p.yRotO += k;
      p.yHeadRot += k;
      p.yHeadRotO += k;
      p.yBodyRot += k;
      p.yBodyRotO += k;
      p.yBob += k;
      p.yBobO += k;
      p.setDeltaMovement(o.turned(p.getDeltaMovement()));
      door = null;
      arriving = settled = true;
      arrive(mc, p, since);
      if (landed && loaded(mc, p)) {
         ready = true; // ja estava tudo carregado: so um esmaecer rapido, para o horizonte nao pular
         if (!PortalView.has(scene)) {
            stop();
         }
      }
   }

   private static boolean loaded(Minecraft mc, LocalPlayer p) {
      BlockPos b = BlockPos.containing(p.getEyePosition());
      if (!mc.levelRenderer.isChunkCompiled(b) || !mc.levelRenderer.isChunkCompiled(b.below(3))) {
         return false;
      }

      for (int a = -50; a <= 50; a += 25) { // tudo o que cabe na tela, do pe ate o fim da vista
         Vec3 look = Vec3.directionFromRotation(0.0F, p.getYRot() + a);
         for (int d = 4; d <= 34; d += 6) {
            BlockPos q = BlockPos.containing(p.getEyePosition().add(look.scale(d)));
            if (!mc.level.hasChunkAt(q) || !mc.levelRenderer.isChunkCompiled(q) || !mc.levelRenderer.isChunkCompiled(q.below(4))) {
               return false;
            }
         }
      }

      return true;
   }

   /** Ja da para mostrar o lugar de verdade? */
   private static void arrive(Minecraft mc, LocalPlayer p, long now) {
      if (!landed) {
         boolean all = true;
         for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
               all &= mc.level.getChunkSource().hasChunk((p.getBlockX() >> 4) + x, (p.getBlockZ() >> 4) + z);
            }
         }

         landed = all;
      } else if (!ready) {
         boolean all = loaded(mc, p);
         if (all || waited > 2000.0) {
            ready = true;
            why = (all ? "carregou" : "cansou de esperar") + " em " + (now - since) + " ms, " + (int)waited + " ms de quadros";
         }
      } else if (faded > 400.0) {
         stop();
      }
   }

   // ---- a cada quadro ----

   /** Esconde o disco quando ele fica entre a camera e o proprio jogador (terceira pessoa, ou o quadro logo depois de passar). */
   static boolean hides(PortalEntity e, Vec3 cam) {
      LocalPlayer p = Minecraft.getInstance().player;
      if (e == door) {
         return e.side(cam) >= 0 != front;
      }

      Vec3 at = p.position();
      double a = e.side(at), b = e.side(cam);
      if (a >= 0 == b >= 0 || at.distanceToSqr(cam) > 100.0) {
         return false;
      }

      return e.within(at.lerp(new Vec3(cam.x, at.y, cam.z), a / (a - b)), 0.4);
   }

   /** Sem o chao carregado a luz da mao e zero: melhor ela subir de novo do que aparecer preta. */
   static boolean dark() {
      return arriving && !landed;
   }

   static boolean blocks(Screen s) {
      return active() && (s instanceof ProgressScreen || s instanceof ReceivingLevelScreen);
   }

   /** A matriz da camera deste quadro: no fim do desenho do mundo o jogo entrega outra. */
   static void look(PoseStack pose) {
      view = new Matrix4f(pose.last().pose());
   }

   static void start() {
      drawn = false;
   }

   /** Depois do mundo e antes da mao: a vista cobre o que ainda nao carregou. */
   static void veil(Vec3 cam, float pt) {
      drawn = true;
      if (!active()) {
         return;
      }

      if (door != null && !here().equals(dim)) {
         if (door.side(cam) >= 0 == front) {
            return; // o olho ainda nao passou: o portal normal da conta
         }

         if (PortalView.has(scene)) {
            PortalView.paint(scene, view, cam, door.position(), dest, door.turn(), null, pt);
            full(PortalView.texture(), 1);
         } else {
            full(last(), 1);
         }

         return;
      }

      if (door != null || !settled) {
         full(last(), 1);
         return;
      }

      long now = System.currentTimeMillis();
      double step = lastFrame == 0L ? 0.0 : Math.min(50.0, now - lastFrame);
      lastFrame = now;
      if (ready) {
         faded += step;
      } else if (landed) {
         waited += step;
      }

      double alpha = ready ? 1.0 - faded / 400.0 : 1.0;
      if (alpha > 0) {
         if (PortalView.has(scene)) {
            PortalView.paint(scene, view, cam, dest, dest, 0, null, pt);
            full(PortalView.texture(), alpha);
         } else {
            full(last(), alpha);
         }
      }
   }

   private static int last() {
      return still == null ? -1 : still.getColorTextureId();
   }

   /** Fim do quadro. Na troca de mundo o jogo pinta quadros vazios: repete o ultimo bom no lugar. */
   static void finish() {
      if (active()) {
         if (drawn) {
            keep();
         } else if (still != null) {
            blank++;
            full(still.getColorTextureId(), 1);
         }
      } else if (near && drawn) {
         keep();
      }
   }

   private static void keep() {
      RenderTarget m = Minecraft.getInstance().getMainRenderTarget();
      if (still == null) {
         still = new TextureTarget(m.width, m.height, false, Minecraft.ON_OSX);
      } else if (still.width != m.width || still.height != m.height) {
         still.resize(m.width, m.height, Minecraft.ON_OSX);
      }

      Shade.grab(m, still);
      m.bindWrite(true);
   }

   /** Uma textura na tela inteira. */
   private static void full(int texture, double alpha) {
      if (texture < 0) {
         return;
      }

      Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
      RenderSystem.backupProjectionMatrix();
      RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
      PoseStack mv = RenderSystem.getModelViewStack();
      mv.pushPose();
      mv.setIdentity();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderColor(1, 1, 1, 1);
      RenderSystem.setShaderTexture(0, texture);
      BufferBuilder b = Tesselator.getInstance().getBuilder();
      b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      float a = (float)alpha;
      b.vertex(-1, -1, 0).uv(0, 0).color(1, 1, 1, a).endVertex();
      b.vertex(1, -1, 0).uv(1, 0).color(1, 1, 1, a).endVertex();
      b.vertex(1, 1, 0).uv(1, 1).color(1, 1, 1, a).endVertex();
      b.vertex(-1, 1, 0).uv(0, 1).color(1, 1, 1, a).endVertex();
      BufferUploader.drawWithShader(b.end());
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
      RenderSystem.enableCull();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      mv.popPose();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.restoreProjectionMatrix();
   }

   /** Quem esta com meio corpo no portal nao aparece saindo pelas costas dele. */
   static boolean behind(LivingEntity e, Vec3 cam, float pt) {
      Minecraft mc = Minecraft.getInstance();
      if (PortalView.busy || e == mc.getCameraEntity()) {
         return false;
      }

      for (PortalEntity o : mc.level.getEntitiesOfClass(PortalEntity.class, e.getBoundingBox().inflate(1.0))) {
         if (PortalView.halfway(o, e, pt) && o.side(e.getPosition(pt)) >= 0 != o.side(cam) >= 0) {
            return true;
         }
      }

      return false;
   }
}
