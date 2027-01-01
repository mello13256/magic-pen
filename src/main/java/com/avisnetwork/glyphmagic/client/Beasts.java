package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.story.Titan;
import com.avisnetwork.glyphmagic.story.Wardens;
import com.avisnetwork.glyphmagic.world.Things;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.EntityRenderersEvent;

/** Corpo e movimento dos chefes dos selos e dos guardas deles. */
final class Beasts {
   private static final float PI = (float)Math.PI;

   private Beasts() {
   }

   static void renderers(EntityRenderersEvent.RegisterRenderers e) {
      e.registerEntityRenderer(Things.MORVANE.get(), Morvane::new);
      e.registerEntityRenderer(Things.NACAR.get(), Nacar::new);
      e.registerEntityRenderer(Things.SERAFEL.get(), Serafel::new);
      e.registerEntityRenderer(Things.REI.get(), Rei::new);
      e.registerEntityRenderer(Things.SENTINELA.get(), Sentry::new);
      e.registerEntityRenderer(Things.FAGULHA.get(), Spark::new);
      e.registerEntityRenderer(Things.LANTERNA.get(), Lantern::new);
      e.registerEntityRenderer(Things.ESTILHACO.get(), Splinter::new);
   }

   static float smooth(double x) {
      x = Math.max(0, Math.min(1, x));
      return (float)(x * x * (3 - 2 * x));
   }

   /** Sobe de a ate b e desce de c ate d. */
   static float bump(double t, double a, double b, double c, double d) {
      return smooth((t - a) / (b - a)) * (1 - smooth((t - c) / (d - c)));
   }

   private abstract static class Base<T extends Mob> extends EntityRenderer<T> {
      final Shape shape;
      float walk, speed, age, head, pitch, dead;

      Base(EntityRendererProvider.Context c, String name, float shadow) {
         super(c);
         this.shape = Shape.of(name);
         this.shadowRadius = shadow;
      }

      abstract void pose(T e, Shape s, float pt);

      /** Antes do corpo: o rastro dos golpes. */
      void before(T e, PoseStack pose, MultiBufferSource src, float pt) {
      }

      static String act(Titan e) {
         return e.deathTime > 0 ? "11" : e.act() == 2 && e.kind() == Titan.MORVANE ? "2." + e.phase() : String.valueOf(e.act());
      }

      static int key(Titan e) {
         return e.deathTime > 0 ? -7 : e.run();
      }

      static float time(Titan e, float pt) {
         return e.deathTime > 0 ? e.deathTime + pt : e.actAge + pt;
      }

      float glow(T e, float pt) {
         return 0.85F + 0.15F * Mth.sin(this.age * 0.12F);
      }

      void turn(T e, PoseStack pose, float pt) {
         pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
      }

      /** Altura do chao do modelo, em blocos. */
      float lift() {
         return 1.5F;
      }

      /** Chefe nao some no escuro: o proprio brilho dele ilumina o corpo. */
      @Override
      protected int getBlockLightLevel(T e, net.minecraft.core.BlockPos at) {
         return Math.max(super.getBlockLightLevel(e, at), e instanceof Titan ? 12 : 7);
      }

      static int overlay(LivingEntity e) {
         return OverlayTexture.pack(0, OverlayTexture.v(e.hurtTime > 0));
      }

      @Override
      public void render(T e, float yaw, float pt, PoseStack pose, MultiBufferSource src, int light) {
         this.age = e.tickCount + pt;
         this.walk = e.walkAnimation.position(pt);
         this.speed = Math.min(1, e.walkAnimation.speed(pt));
         this.head = Mth.wrapDegrees(Mth.rotLerp(pt, e.yHeadRotO, e.yHeadRot) - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)) * PI / 180;
         this.pitch = Mth.lerp(pt, e.xRotO, e.getXRot()) * PI / 180;
         this.dead = e.deathTime > 0 ? e.deathTime + pt : 0;
         pose.pushPose();
         this.turn(e, pose, pt);
         pose.scale(-1, -1, 1);
         pose.translate(0, -this.lift(), 0);
         this.before(e, pose, src, pt);
         this.shape.rest();
         this.pose(e, this.shape, pt);
         this.shape.draw(pose, src, light, overlay(e), this.glow(e, pt) * (this.dead > 0 ? Math.max(0, 1 - this.dead / 30) : 1));
         pose.popPose();
         super.render(e, yaw, pt, pose, src, light);
      }

      @Override
      public ResourceLocation getTextureLocation(T e) {
         return this.shape.skin;
      }

      @Override
      protected boolean shouldShowName(T e) {
         return false;
      }
   }

   // ---- Morvane ----

   private static final class Morvane extends Base<Titan> {
      Morvane(EntityRendererProvider.Context c) {
         super(c, "morvane", 2.2F);
      }

      @Override
      float glow(Titan e, float pt) {
         float t = e.actAge + pt;
         return switch (e.act()) {
            case Titan.OPEN -> 0.45F + 0.2F * Mth.sin(this.age * 0.5F);
            case 3 -> 0.7F + 0.3F * smooth(t / 16);
            case Titan.ROAR -> 0.6F + 0.4F * bump(t, 4, 12, 30, 44);
            default -> 0.72F + 0.12F * Mth.sin(this.age * 0.1F) + 0.06F * e.phase();
         };
      }

      private final Motion move = Motion.of("morvane");

      @Override
      void before(Titan e, PoseStack pose, MultiBufferSource src, float pt) {
         if (e.act() == 1 || e.act() == 6 || e.act() == Titan.ROAR) {
            this.move.trail(this.shape, act(e), time(e, pt), pose, src, 1.0F, 0.46F, 0.12F, 0.9F);
         }
      }

      @Override
      void pose(Titan e, Shape s, float pt) {
         float t = time(e, pt), w = this.walk * 0.55F, k = this.speed, still = e.act() == Titan.IDLE ? 1 : 0;
         float[] hand = this.move.pose(e, s, act(e), key(e), t, this.age, 5);
         if (e.act() != 6 && this.dead == 0) { // passada pesada: o quadril balanca e os ombros compensam
            s.get("pernaD").turn(Mth.cos(w) * 0.75F * k, 0, 0);
            s.get("pernaE").turn(-Mth.cos(w) * 0.75F * k, 0, 0);
            s.get("canelaD").turn(Math.max(0, -Mth.sin(w)) * 0.9F * k, 0, 0);
            s.get("canelaE").turn(Math.max(0, Mth.sin(w)) * 0.9F * k, 0, 0);
            s.get("quadril").turn(0, Mth.cos(w) * 0.10F * k, Mth.sin(w) * 0.07F * k);
            s.get("tronco").turn(0.10F * k, -Mth.cos(w) * 0.16F * k, -Mth.sin(w) * 0.06F * k);
            s.get("bracoD").turn(-Mth.cos(w) * 0.5F * k, 0, 0);
            s.get("bracoE").turn(Mth.cos(w) * 0.5F * k, 0, 0);
         }

         float air = Mth.sin(this.age * 0.07F);
         s.get("tronco").turn(air * 0.025F, 0, 0);
         s.get("bracoD").turn(0, 0, air * 0.03F);
         s.get("bracoE").turn(0, 0, -air * 0.03F);
         s.get("cabeca").turn(this.pitch * 0.4F * still, this.head * 0.5F * still, Mth.sin(this.age * 0.045F) * 0.04F * still);
         for (int i = 0; i < 3; i++) {
            s.get("garra" + i).turn(Mth.sin(this.age * 0.08F + i) * 0.10F + (e.act() == Titan.ROAR ? -0.35F : 0), 0, 0);
         }

         float pump = e.act() == 4 ? 0.22F * Math.max(0, Mth.sin((t - 11) * PI / 4)) : 0.04F * Math.abs(air); // chamines bombeando
         for (String n : new String[]{"chamine-8", "chamine8", "chamine0"}) {
            s.get(n).size = 1 + pump;
         }

         this.move.settle(s, hand);
      }
   }

   // ---- Nacar: a cabeca voa e o corpo segue o rastro ----

   private static final class Nacar extends EntityRenderer<Titan> {
      private final Shape shape = Shape.of("nacar");

      Nacar(EntityRendererProvider.Context c) {
         super(c);
      }

      @Override
      protected int getBlockLightLevel(Titan e, net.minecraft.core.BlockPos at) {
         return Math.max(super.getBlockLightLevel(e, at), 12);
      }

      private static void aim(PoseStack pose, Vec3 d, float roll) {
         pose.mulPose(Axis.YP.rotationDegrees((float)(180 - Math.toDegrees(Math.atan2(-d.x, d.z)))));
         pose.mulPose(Axis.XP.rotationDegrees((float)Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
         pose.mulPose(Axis.ZP.rotationDegrees(roll));
         pose.scale(-1, -1, 1);
      }

      @Override
      public void render(Titan e, float yaw, float pt, PoseStack pose, MultiBufferSource src, int light) {
         float age = e.tickCount + pt, t = e.actAge + pt;
         int act = e.act(), over = Base.overlay(e);
         Vec3 at = e.getPosition(pt), mid = new Vec3(0, e.getBbHeight() * 0.5, 0);
         float dead = e.deathTime > 0 ? (e.deathTime + pt) / 40 : 0;
         float lit = act == Titan.OPEN ? 0.4F + 0.2F * Mth.sin(age * 0.6F) : 0.8F + 0.2F * Mth.sin(age * 0.15F);
         lit *= 1 - dead;
         Shape s = this.shape.rest();
         float shot = act == 4 && t > 4 ? (t - 4) % 16 : -1, kick = shot >= 0 ? bump(shot, 8.2, 9, 9.5, 14) : 0; // o jato sai no tique 9
         float chomp = t > 33 ? Math.max(0, Mth.sin((t - 33) * 1.25F)) * (1 - smooth((t - 33) / 11)) : 0;
         float gape = act == 1 ? Math.max(bump(t, 6, 18, 32, 34) * 1.15F, chomp * 0.8F)
            : act == 3 ? bump(t, 2, 22, 48, 50) * (0.75F + 0.1F * Mth.sin(t * 0.5F)) : act == 4 ? 0.12F + 0.95F * kick
            : act == 5 ? bump(t, 54, 58, 66, 69) * 1.2F + (t > 69 ? Math.max(0, Mth.sin((t - 69) * 1.3F)) * 0.5F : 0)
            : act == Titan.ROAR ? bump(t, 2, 12, 32, 42) * (1.15F + 0.12F * Mth.sin(t * 2.4F)) : act == Titan.OPEN ? 0.55F + 0.12F * Mth.sin(age * 0.22F) : 0.10F + 0.08F * Mth.sin(age * 0.1F);
         float flare = act == Titan.ROAR ? bump(t, 4, 12, 34, 44) * 1.1F : act == 1 ? bump(t, 4, 16, 22, 40) * 0.8F : act == 3 ? 0.7F : act == Titan.OPEN ? -0.5F : 0.35F * gape;
         float shiver = Mth.sin(age * 0.12F) * 0.12F + (act == Titan.ROAR ? Mth.sin(t * 2.8F) * 0.10F : 0);
         s.get("queixo").turn(0.95F * gape, 0, 0);
         s.get("cristaD").turn(0, flare + shiver, -0.4F * flare);
         s.get("cristaE").turn(0, -flare - shiver, 0.4F * flare);
         float lure = act == 3 ? bump(t, 2, 12, 46, 50) : 0;
         s.get("isca").turn(Mth.sin(age * 0.09F) * 0.2F + 0.5F * lure - 0.6F * kick, Mth.sin(age * (0.07F + 0.10F * lure)) * (0.25F + 0.35F * lure), 0);
         s.get("iscab").turn(Mth.sin(age * 0.11F + 1) * 0.3F, 0, 0).size = 1 + 0.35F * lure * (1 + Mth.sin(t * 0.6F)) * 0.5F;
         float thrash = (act == 1 && t > 33 ? Mth.sin((t - 33) * 1.1F) * 30 * (1 - smooth((t - 33) / 11)) : 0) + (act == Titan.ROAR ? Mth.sin(t * 1.3F) * 9 * bump(t, 10, 13, 32, 42) : 0);
         float spin = act == 1 ? 540 * smooth((t - 19) / 15) : act == 5 ? 720 * smooth((t - 57) / 16) : 0; // o bote entra girando como broca
         float yawNow = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot) + thrash, pitch = Mth.lerp(pt, e.xRotO, e.getXRot()) - 26 * kick - (act == Titan.ROAR ? 24 * bump(t, 6, 13, 32, 43) : 0) - (act == 1 ? 14 * bump(t, 4, 15, 17, 20) : 0);
         Vec3 look = Vec3.directionFromRotation(Mth.clamp(act == Titan.OPEN ? 25 + 10 * Mth.sin(age * 0.11F) : pitch, -89, 89), yawNow);
         mid = mid.subtract(look.scale(0.9 * kick + (act == 1 ? 0.8 * bump(t, 6, 17, 18, 20) : 0))); // recua antes, e a cada tiro
         pose.pushPose();
         pose.translate(mid.x, mid.y, mid.z);
         aim(pose, look, act == Titan.OPEN ? 32 * smooth(t / 14) + 6 * Mth.sin(age * 0.09F) : spin + Mth.sin(age * 0.05F) * 6);
         s.draw(pose, src, light, over, lit, List.of(s.get("cabeca")));
         pose.popPose();
         // cada gomo olha para o da frente
         Vec3 before = at.add(mid);
         double gap = 0.92;
         int n = 15;
         for (int i = 1; i <= n; i++) {
            Vec3 p = e.along(i * gap + 0.35, at).add(mid);
            Vec3 d = before.subtract(p);
            before = p;
            if (d.lengthSqr() < 1.0E-6) {
               d = look;
            }

            double rest = act == Titan.OPEN ? 0.35 : act == Titan.ROAR ? 2.1 : 1, far = Math.min(1, i / 4.0);
            double wave = Math.sin(age * 0.16 - i * 0.55) * 0.20 * rest, sway = Math.sin(age * 0.13 - i * 0.48 + 1) * 0.24 * rest * far;
            double gulp = shot >= 0 ? Math.exp(-Math.pow(i - (9 - shot) * 1.7, 2) * 0.35) * 0.42 : act == 3 ? Math.exp(-Math.pow(i - (15 - t % 12 * 1.5), 2) * 0.35) * 0.25 : 0; // a agua sobe pelo corpo ate a boca
            double kk = (1.02 - i * 0.045) * (1 + gulp);
            Vec3 across = new Vec3(-d.z, 0, d.x);
            across = across.lengthSqr() < 1.0E-5 ? Vec3.ZERO : across.normalize().scale(sway);
            pose.pushPose();
            pose.translate(p.x - at.x + across.x, p.y - at.y + wave, p.z - at.z + across.z);
            aim(pose, d, (float)Math.sin(age * 0.1 - i * 0.4) * 11 + (spin > 0 ? 540 * smooth((act == 1 ? t - 19 : t - 57) / 15 - i * 0.045F) * (act == 5 ? 1.3333F : 1) : 0));
            float fall = dead > 0 ? smooth(dead * 2 - i * 0.05) : 0;
            pose.translate(0, fall * 1.2, 0);
            pose.scale((float)kk, (float)kk, (float)Math.max(0.8, kk));
            float fold = act == 1 ? 1.1F * bump(t, 16, 20, 32, 40) : 0;
            s.get("nadadeiraD").turn(0, fold, Mth.sin(age * 0.2F - i * 0.6F) * 0.5F);
            s.get("nadadeiraE").turn(0, -fold, -Mth.sin(age * 0.2F - i * 0.6F) * 0.5F);
            s.draw(pose, src, light, over, lit * (float)Math.min(1, 0.6 + 0.4 * Math.sin(age * 0.3 - i * 0.8) + gulp * 1.5), List.of(s.get(i == n ? "cauda" : "gomo")));
            s.get("nadadeiraD").rest();
            s.get("nadadeiraE").rest();
            pose.popPose();
         }

         super.render(e, yaw, pt, pose, src, light);
      }

      @Override
      public ResourceLocation getTextureLocation(Titan e) {
         return this.shape.skin;
      }

      @Override
      protected boolean shouldShowName(Titan e) {
         return false;
      }
   }

   // ---- Serafel ----

   private static final class Serafel extends Base<Titan> {
      Serafel(EntityRendererProvider.Context c) {
         super(c, "serafel", 1.0F);
      }

      @Override
      float lift() {
         return 1.5F; // a origem do modelo e a cintura
      }

      @Override
      void turn(Titan e, PoseStack pose, float pt) {
         super.turn(e, pose, pt);
         pose.scale(1.45F, 1.45F, 1.45F);
      }

      @Override
      float glow(Titan e, float pt) {
         return e.act() == Titan.OPEN ? 0.3F + 0.15F * Mth.sin(this.age * 0.6F) : 0.85F + 0.15F * Mth.sin(this.age * 0.1F);
      }

      private final Motion move = Motion.of("serafel");

      @Override
      void before(Titan e, PoseStack pose, MultiBufferSource src, float pt) {
         if (e.act() != Titan.IDLE && e.act() != Titan.OPEN && e.deathTime == 0) {
            this.move.trail(this.shape, act(e), time(e, pt), pose, src, 1.0F, 0.78F, 0.95F, 0.55F);
         }
      }

      @Override
      void pose(Titan e, Shape s, float pt) {
         float t = time(e, pt);
         int act = e.act();
         this.move.pose(e, s, act(e), key(e), t, this.age, 6);
         float free = act == Titan.OPEN ? 0.15F : act == 5 && t > 19 && t < 35 ? 0 : act == Titan.IDLE ? 1 : 0.35F, still = act == Titan.IDLE ? 1 : 0;
         Shape.Part body = s.get("tronco");
         body.shift(0, Mth.sin(this.age * 0.07F) * 1.4F, 0).turn(0.16F * this.speed * still, 0, Mth.sin(this.age * 0.05F) * 0.05F * free);
         s.get("cabeca").turn(this.pitch * 0.5F * still, this.head * 0.6F * still, Mth.sin(this.age * 0.06F) * 0.05F * free);
         s.get("halo").turn(0, 0, this.age * 0.02F);
         // batida em onda: a raiz da asa puxa e a ponta chega depois
         float beat = this.age * 0.17F;
         for (int j = 0; j < 3; j++) {
            float up = Mth.sin(beat - j * 0.45F) * (0.36F - j * 0.07F) * free, lag = Mth.sin(beat - 1.0F - j * 0.45F) * 0.34F * free, row = Mth.cos(beat - j * 0.45F) * 0.14F * free;
            s.get("asaD" + j).turn(0, row, up);
            s.get("asaE" + j).turn(0, -row, -up);
            s.get("asaD" + j + "b").turn(0, lag * 0.4F, lag);
            s.get("asaE" + j + "b").turn(0, -lag * 0.4F, -lag);
            for (int q = 0; q < 4; q++) { // as penas abrem em leque na descida
               float fan = Mth.cos(beat - j * 0.45F - q * 0.3F) * 0.07F * free;
               s.get("asaD" + j + "r" + q).turn(0, 0, fan * q);
               s.get("asaE" + j + "r" + q).turn(0, 0, -fan * q);
            }
         }

         float drag = act == 5 ? bump(t, 20, 23, 33, 38) : act == 2 ? 0.35F * bump(t, 26, 34, 84, 92) : 0;
         for (int i = 0; i < 8; i++) {
            s.get("pano" + i + "x").turn(Mth.sin(this.age * 0.09F + i) * 0.09F - (act == 5 ? 0.15F : -0.9F) * drag, 0, 0);
            s.get("pano" + i + "y").turn(Mth.sin(this.age * 0.09F + i - 0.8F) * 0.14F - 0.3F * drag, 0, 0);
         }

         if (this.dead > 0) { // os cacos se soltam
            float q = smooth(this.dead / 36);
            for (Shape.Part p : s.all()) {
               if (p.parent != null && p.solid()) {
                  int h = p.name.hashCode() * 31;
                  p.shift(((h & 15) - 7.5F) * q, ((h >> 4 & 15) + 4) * q * 0.9F, ((h >> 8 & 15) - 7.5F) * q).turn(((h >> 12 & 7) - 3.5F) * 0.3F * q, 0, ((h >> 15 & 7) - 3.5F) * 0.3F * q);
               }
            }
         }
      }
   }

   // ---- Rei: a mesma armadura que voce vai vestir, com ninguem dentro ----

   private static final class Rei extends Base<Titan> {
      private static final String[] BONES = {"raiz", "tronco", "cabeca", "corpo", "bracoD", "bracoE", "antebD", "antebE", "pernaD", "pernaE", "canelaD", "canelaE"};
      private final Shape armor = Shape.of("armadura_rei"), seal = Shape.of("selo");
      private final Motion move = Motion.of("rei");

      Rei(EntityRendererProvider.Context c) {
         super(c, "rei", 0.6F);
      }

      @Override
      void before(Titan e, PoseStack pose, MultiBufferSource src, float pt) {
         if (e.act() != Titan.IDLE && e.act() != Titan.OPEN && e.deathTime == 0) {
            this.move.trail(this.shape, act(e), time(e, pt), pose, src, 0.12F, 0.95F, 0.48F, 1);
         }
      }

      @Override
      void pose(Titan e, Shape s, float pt) {
         float t = time(e, pt), w = this.walk * 0.6F, k = this.speed, still = e.act() == Titan.IDLE ? 1 : 0, air = Mth.sin(this.age * 0.08F);
         float[] hand = this.move.pose(e, s, act(e), key(e), t, this.age, e.act() == Titan.IDLE ? 6 : 4);
         float leg = still > 0 ? 1 : 0.55F;
         s.get("pernaD").turn(Mth.cos(w) * 0.85F * k * leg, 0, 0);
         s.get("pernaE").turn(-Mth.cos(w) * 0.85F * k * leg, 0, 0);
         s.get("canelaD").turn(Math.max(0, -Mth.sin(w)) * 1.1F * k * leg, 0, 0);
         s.get("canelaE").turn(Math.max(0, Mth.sin(w)) * 1.1F * k * leg, 0, 0);
         s.get("tronco").turn(air * 0.02F + 0.14F * k * still, -Mth.cos(w) * 0.14F * k * still, 0);
         s.get("cabeca").turn(this.pitch * 0.8F * still, this.head * still, 0);
         s.get("bracoD").turn(air * 0.03F + Mth.cos(w) * -0.14F * k * still, 0, air * 0.02F);
         s.get("bracoE").turn(-air * 0.03F + Mth.cos(w) * 0.6F * k * still, 0, -air * 0.02F);
         float lift = -s.get("tronco").rx * 0.5F + (e.act() == 5 || e.act() == 6 ? 0.45F + 0.15F * Mth.sin(this.age * 0.3F) : 0); // o manto cai reto quando ele se curva
         s.get("manto").turn(0.12F + 0.8F * k + air * 0.05F + Math.max(-0.2F, lift), 0, 0);
         s.get("mantob").turn(0.10F + 0.35F * k + Mth.sin(this.age * 0.08F - 0.6F) * 0.08F + Math.max(0, lift * 0.5F), 0, 0);
         this.move.settle(s, hand);
      }

      private static void copy(Shape.Part to, Shape.Part from) {
         to.x = from.x;
         to.y = from.y;
         to.z = from.z;
         to.rx = from.rx;
         to.ry = from.ry;
         to.rz = from.rz;
      }

      @Override
      public void render(Titan e, float yaw, float pt, PoseStack pose, MultiBufferSource src, int light) {
         pose.pushPose();
         pose.scale(1.22F, 1.22F, 1.22F);
         super.render(e, yaw, pt, pose, src, light);
         Shape a = this.armor.rest();
         for (String n : BONES) {
            copy(a.get(n), this.shape.get(n));
         }

         Regal.sway(a, this.age, this.speed);
         double now = Fxs.ticks(pt), loose = this.dead > 0 ? smooth((this.dead - 14) / 26) : e.phase() == 3 ? 0.05 + 0.03 * Math.sin(now * 0.1) : 0;
         if (loose > 0) { // na ultima fase as placas ja nao se seguram
            for (Shape.Part p : a.all()) {
               if (p.parent != null && p.solid()) {
                  int h = p.name.hashCode() * 31;
                  p.shift(((h & 15) - 7.5) * loose * 1.6, ((h >> 4 & 15) - 9) * loose * 1.4, ((h >> 8 & 15) - 7.5) * loose * 1.6);
               }
            }
         }

         pose.pushPose();
         this.turn(e, pose, pt);
         pose.scale(-1, -1, 1);
         pose.translate(0, -this.lift(), 0);
         float lit = e.act() == Titan.OPEN ? 0.35F : 1;
         a.draw(pose, src, light, overlay(e), lit);
         pose.pushPose();
         a.get("raiz").enter(pose);
         a.get("tronco").enter(pose);
         a.get("corpo").enter(pose);
         pose.translate(0, 2.6 / 16, -3.75 / 16);
         pose.scale(0.42F, 0.42F, 0.42F);
         Regal.rings(this.seal.rest(), now, 0.5 + 0.3 * e.phase(), 0.5 * e.phase());
         this.seal.draw(pose, src, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1);
         pose.popPose();
         pose.popPose();
         pose.popPose();
      }
   }

   // ---- guardas ----

   private static final class Sentry extends Base<Wardens.Sentry> {
      Sentry(EntityRendererProvider.Context c) {
         super(c, "sentinela", 0.5F);
      }

      private final Motion move = Motion.of("sentinela");

      private static String act(Wardens.Sentry e) {
         return e.strike() > 0 && e.strikeAge < Wardens.Sentry.SWING ? String.valueOf(e.strike()) : e.guard() ? "guarda" : e.isAggressive() ? "luta" : "parado";
      }

      @Override
      void before(Wardens.Sentry e, PoseStack pose, MultiBufferSource src, float pt) {
         if (e.strike() > 0 && e.strikeAge < Wardens.Sentry.SWING && e.deathTime == 0) {
            this.move.trail(this.shape, act(e), e.strikeAge + pt, pose, src, 0.14F, 0.85F, 0.45F, 0.8F);
         }
      }

      @Override
      void pose(Wardens.Sentry e, Shape s, float pt) {
         float w = this.walk * 0.67F, k = this.speed, air = Mth.sin(this.age * 0.09F + e.getId());
         String act = act(e);
         boolean swing = act.length() == 1;
         float[] hand = this.move.pose(e, s, act, swing ? e.run() : act.hashCode(), swing ? e.strikeAge + pt : 0, this.age, swing ? 3 : 6);
         s.get("cabeca").turn(swing ? 0 : this.pitch, swing ? 0 : this.head, 0);
         s.get("pernaD").turn(Mth.cos(w) * 0.95F * k, 0, 0);
         s.get("pernaE").turn(-Mth.cos(w) * 0.95F * k, 0, 0);
         s.get("canelaD").turn(Math.max(0, -Mth.sin(w)) * 1.0F * k, 0, 0);
         s.get("canelaE").turn(Math.max(0, Mth.sin(w)) * 1.0F * k, 0, 0);
         s.get("tronco").turn(0.08F * k + air * 0.02F, Mth.cos(w) * -0.10F * k, 0);
         s.get("bracoD").turn(air * 0.02F, 0, 0);
         this.move.settle(s, hand);
         if (this.dead > 0) {
            float q = smooth(this.dead / 18);
            s.get("raiz").shift(0, 9 * q, 0);
            for (String n : new String[]{"cabeca", "corpo", "bracoD", "bracoE", "antebD", "antebE", "alabarda"}) { // desmonta peca por peca
               int h = n.hashCode() * 31;
               s.get(n).shift(((h & 15) - 7.5) * q * 0.6, 3 * q, ((h >> 8 & 15) - 7.5) * q * 0.6).turn(((h >> 4 & 7) - 3.5) * 0.35 * q, 0, ((h >> 12 & 7) - 3.5) * 0.35 * q);
            }
         }
      }
   }

   private static final class Spark extends Base<Wardens.Spark> {
      Spark(EntityRendererProvider.Context c) {
         super(c, "fagulha", 0.4F);
      }

      @Override
      void pose(Wardens.Spark e, Shape s, float pt) {
         float w = this.walk * 1.6F;
         for (int i = 0; i < 3; i++) {
            float a = Mth.cos(w + i * 2.1F) * 0.5F * this.speed, up = Math.max(0, Mth.sin(w + i * 2.1F)) * 0.4F * this.speed;
            s.get("pataD" + i).turn(0, a, up);
            s.get("pataE" + i).turn(0, -a, -up);
         }

         float open = e.onGround() ? 0.05F + 0.05F * Mth.sin(this.age * 0.3F) : 0.7F;
         s.get("cascaD").turn(0, 0, open);
         s.get("cascaE").turn(0, 0, -open);
         s.get("tenazD").turn(0, Mth.sin(this.age * 0.4F) * 0.2F, 0);
         s.get("tenazE").turn(0, -Mth.sin(this.age * 0.4F) * 0.2F, 0);
         float bite = Mth.sin(e.getAttackAnim(pt) * PI), leap = e.onGround() ? 0 : Mth.clamp((float)-e.getDeltaMovement().y * 2.5F, -0.6F, 0.6F);
         s.get("cabeca").turn(this.pitch * 0.5F - 0.5F * bite, this.head * 0.6F, 0).shift(0, 0, -2.5F * bite);
         s.get("tenazD").turn(0, 0.9F * Mth.sin(e.getAttackAnim(pt) * PI * 2), 0);
         s.get("tenazE").turn(0, -0.9F * Mth.sin(e.getAttackAnim(pt) * PI * 2), 0);
         s.get("corpo").turn(leap + 0.25F * bite, 0, Mth.cos(w) * 0.06F * this.speed).shift(0, -Math.abs(Mth.sin(w)) * 0.8F * this.speed, 0);
         if (this.dead > 0) {
            s.get("corpo").size = 1 + smooth(this.dead / 16) * 0.35F;
         }
      }
   }

   private static final class Lantern extends Base<Wardens.Lantern> {
      Lantern(EntityRendererProvider.Context c) {
         super(c, "lanterna", 0.4F);
      }

      @Override
      void pose(Wardens.Lantern e, Shape s, float pt) {
         float zap = Mth.sin(e.getAttackAnim(pt) * PI), b = Mth.sin(this.age * 0.12F);
         s.get("sino").shift(0, b * 1.4F - 2 * zap, 0).turn(Mth.sin(this.age * 0.05F) * 0.12F + 0.3F * zap, 0, Mth.cos(this.age * 0.043F) * 0.12F).size = 1 + b * 0.07F - 0.16F * zap;
         for (int i = 0; i < 8; i++) {
            s.get("fio" + i).turn(-0.18F - 1.2F * zap + 0.20F * b + Mth.sin(this.age * 0.09F + i) * 0.1F, 0, 0);
            s.get("fio" + i + "b").turn(0.25F * Mth.sin(this.age * 0.12F - 0.9F + i * 0.3F), 0, 0);
         }

         if (this.dead > 0) {
            s.get("sino").size = Math.max(0.05F, 1 - smooth(this.dead / 18));
         }
      }
   }

   private static final class Splinter extends Base<Wardens.Splinter> {
      Splinter(EntityRendererProvider.Context c) {
         super(c, "estilhaco", 0.3F);
      }

      @Override
      void pose(Wardens.Splinter e, Shape s, float pt) {
         double v = e.getDeltaMovement().length();
         float dash = smooth((v - 0.55) / 0.3), f = Mth.sin(this.age * 0.5F) * 0.45F * (1 - dash);
         s.get("corpo").turn(1.25F * dash, 0, 0).shift(0, Mth.sin(this.age * 0.1F), 0);
         s.get("nucleo").turn(0, this.age * 0.15F, 0);
         for (int i = 0; i < 3; i++) {
            s.get("asaD" + i).turn(0, 0.9F * dash, f * (1 - i * 0.25F));
            s.get("asaE" + i).turn(0, -0.9F * dash, -f * (1 - i * 0.25F));
         }

         if (this.dead > 0) {
            float q = smooth(this.dead / 16);
            for (Shape.Part p : s.all()) {
               if (p.parent != null) {
                  p.shift((p.name.hashCode() & 7) * q - 3 * q, 6 * q, 0);
               }
            }
         }
      }
   }
}
