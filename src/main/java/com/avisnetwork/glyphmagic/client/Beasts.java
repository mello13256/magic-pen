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

      @Override
      void pose(Titan e, Shape s, float pt) {
         float t = e.actAge + pt, w = this.walk * 0.55F, k = this.speed;
         Shape.Part body = s.get("tronco"), hip = s.get("quadril"), r = s.get("bracoD"), l = s.get("bracoE"), jaw = s.get("boca");
         s.get("pernaD").turn(Mth.cos(w) * 0.7F * k, 0, 0);
         s.get("pernaE").turn(-Mth.cos(w) * 0.7F * k, 0, 0);
         s.get("canelaD").turn(Math.max(0, -Mth.sin(w)) * 0.5F * k, 0, 0);
         s.get("canelaE").turn(Math.max(0, Mth.sin(w)) * 0.5F * k, 0, 0);
         hip.shift(0, Math.abs(Mth.sin(w)) * -1.4F * k + Mth.sin(this.age * 0.06F) * 0.4F, 0).turn(0, 0, Mth.cos(w) * 0.05F * k);
         body.turn(0.05F + Mth.sin(this.age * 0.06F) * 0.02F, 0, 0);
         r.turn(-Mth.cos(w) * 0.35F * k, 0, 0.12F);
         l.turn(Mth.cos(w) * 0.35F * k, 0, -0.12F);
         s.get("cabeca").turn(this.pitch * 0.4F, this.head * 0.5F, 0);
         for (int i = 0; i < 3; i++) {
            s.get("garra" + i).turn(Mth.sin(this.age * 0.08F + i) * 0.08F, 0, 0);
         }

         switch (e.act()) {
            case 1 -> { // sobe o malho com as duas maos e desce
               float up = bump(t, 0, 16, 20, 24), down = bump(t, 20, 24, 34, 46);
               r.turn(-2.9F * up - 1.25F * down, 0, 0);
               l.turn(-2.5F * up - 1.1F * down, 0.35F * (up + down), 0);
               body.turn(-0.25F * up + 0.55F * down, 0, 0);
               hip.shift(0, 3 * down, 0);
            }
            case 2 -> {
               for (float at : new float[]{16, 30, 42}) {
                  if (at == 16 || at == 30 && e.phase() > 1 || at == 42 && e.phase() > 2) {
                     float up = bump(t, at - 11, at - 4, at - 3, at);
                     s.get(at == 30 ? "pernaE" : "pernaD").turn(-1.2F * up, 0, 0);
                     body.turn(-0.18F * up, 0, (at == 30 ? 0.12F : -0.12F) * up);
                  }
               }

               r.turn(-0.5F, 0, 0.5F);
               l.turn(-0.5F, 0, -0.5F);
            }
            case 3 -> {
               float q = bump(t, 0, 16, 56, 66);
               body.turn(-0.12F * q, 0, 0);
               jaw.shift(0, 0, -1.5F * q);
               r.turn(0.5F * q, 0, 0.6F * q);
               l.turn(0.5F * q, 0, -0.6F * q);
               s.get("queixo").turn(0.7F * q, 0, 0);
            }
            case 4 -> {
               float q = bump(t, 0, 8, 50, 60), shake = Mth.sin(t * 1.9F) * 0.03F * q;
               body.turn(0.35F * q, 0, shake);
               r.turn(-0.9F * q, 0, 0.3F * q);
               l.turn(-0.9F * q, 0, -0.3F * q);
               for (String n : new String[]{"chamine-8", "chamine8", "chamine0"}) {
                  s.get(n).size = 1 + 0.10F * q * Math.abs(Mth.sin(t * 0.9F + n.length()));
               }
            }
            case 6 -> {
               float low = bump(t, 0, 14, 38, 44);
               body.turn(0.55F * low, 0, 0);
               r.turn(0.9F * low, 0, 0.3F * low);
               l.turn(-0.7F * low, 0, -0.2F * low);
            }
            case Titan.OPEN -> { // de joelhos, boca aberta
               float q = bump(t, 0, 10, 78, 90);
               hip.shift(0, 7 * q, 0);
               s.get("pernaD").turn(-0.9F * q, 0, 0);
               s.get("pernaE").turn(0.5F * q, 0, 0);
               body.turn(0.42F * q + Mth.sin(t * 0.25F) * 0.03F * q, 0, 0.06F * q);
               r.turn(-0.7F * q, 0, 0.25F * q);
               l.turn(-0.6F * q, 0, -0.25F * q);
               s.get("cabeca").turn(0.5F * q, 0, 0);
               s.get("queixo").turn(1.0F * q, 0, 0);
            }
            case Titan.ROAR -> {
               float q = bump(t, 0, 12, 32, 44), shake = Mth.sin(t * 2.2F) * 0.04F * q;
               body.turn(-0.35F * q, shake, 0);
               r.turn(-0.4F * q, 0, 1.0F * q);
               l.turn(-0.4F * q, 0, -1.0F * q);
               s.get("cabeca").turn(-0.4F * q, 0, shake);
               s.get("queixo").turn(0.8F * q, 0, 0);
            }
            default -> {
            }
         }

         if (this.dead > 0) {
            float q = smooth(this.dead / 30);
            hip.shift(0, 12 * q, 0);
            body.turn(0.9F * q, 0, 0.15F * q);
            r.turn(-0.8F * q, 0, 0.4F * q);
            l.turn(-0.8F * q, 0, -0.4F * q);
         }
      }
   }

   // ---- Nacar: a cabeca voa e o corpo segue o rastro ----

   private static final class Nacar extends EntityRenderer<Titan> {
      private final Shape shape = Shape.of("nacar");

      Nacar(EntityRendererProvider.Context c) {
         super(c);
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
         float gape = act == 1 ? bump(t, 8, 18, 34, 42) : act == 3 ? bump(t, 4, 16, 48, 58) : act == 4 ? 0.35F + 0.4F * Math.max(0, Mth.sin((t - 4) * 0.39F)) : act == Titan.ROAR ? bump(t, 2, 12, 30, 44) : act == Titan.OPEN ? 0.45F : 0.08F + 0.05F * Mth.sin(age * 0.1F);
         s.get("queixo").turn(0.85F * gape, 0, 0);
         s.get("cristaD").turn(0, 0.5F * gape + Mth.sin(age * 0.12F) * 0.1F, 0);
         s.get("cristaE").turn(0, -0.5F * gape - Mth.sin(age * 0.12F) * 0.1F, 0);
         s.get("isca").turn(Mth.sin(age * 0.09F) * 0.2F, Mth.sin(age * 0.07F) * 0.25F, 0);
         s.get("iscab").turn(Mth.sin(age * 0.11F + 1) * 0.3F, 0, 0);
         float yawNow = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot), pitch = Mth.lerp(pt, e.xRotO, e.getXRot());
         Vec3 look = Vec3.directionFromRotation(act == Titan.OPEN ? 25 : pitch, yawNow);
         pose.pushPose();
         pose.translate(mid.x, mid.y, mid.z);
         aim(pose, look, act == Titan.OPEN ? 25 * smooth(t / 14) : 0);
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

            double wave = Math.sin(age * 0.16 - i * 0.55) * 0.16;
            double kk = 1.02 - i * 0.045;
            pose.pushPose();
            pose.translate(p.x - at.x, p.y - at.y + wave, p.z - at.z);
            aim(pose, d, (float)Math.sin(age * 0.1 - i * 0.4) * 7);
            float fall = dead > 0 ? smooth(dead * 2 - i * 0.05) : 0;
            pose.translate(0, fall * 1.2, 0);
            pose.scale((float)kk, (float)kk, (float)Math.max(0.8, kk));
            s.get("nadadeiraD").turn(0, 0, Mth.sin(age * 0.2F - i * 0.6F) * 0.35F);
            s.get("nadadeiraE").turn(0, 0, -Mth.sin(age * 0.2F - i * 0.6F) * 0.35F);
            s.draw(pose, src, light, over, lit * (0.6F + 0.4F * Mth.sin(age * 0.3F - i * 0.8F)), List.of(s.get(i == n ? "cauda" : "gomo")));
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

      @Override
      void pose(Titan e, Shape s, float pt) {
         float t = e.actAge + pt;
         int act = e.act();
         float open = act == Titan.OPEN ? bump(t, 0, 12, 76, 90) : 0, wide = act == 2 ? bump(t, 4, 24, 86, 96) : act == 4 ? bump(t, 0, 10, 70, 84) : act == Titan.ROAR ? bump(t, 0, 12, 32, 44) : 0, dive = act == 5 ? bump(t, 20, 24, 34, 48) : 0;
         Shape.Part body = s.get("tronco");
         body.shift(0, Mth.sin(this.age * 0.07F) * 1.2F, 0);
         body.turn(0.25F * open + 1.2F * dive + (act == 5 ? 0 : 0.12F * this.speed), 0, 0.10F * open);
         s.get("cabeca").turn(this.pitch * 0.5F + 0.55F * open - 0.3F * wide, this.head * 0.6F, 0);
         s.get("halo").turn(0, 0, this.age * 0.02F * (1 + 2 * wide));
         float beat = Mth.sin(this.age * (0.16F + 0.12F * wide));
         for (int j = 0; j < 3; j++) {
            float f = (beat * (0.22F - j * 0.05F) + 0.10F * j) * (1 - open) + 0.55F * open - 0.30F * wide - 0.8F * dive * (j == 0 ? 1 : 0.5F);
            float in = Mth.sin(this.age * 0.16F - 0.7F - j * 0.3F) * 0.18F * (1 - open);
            s.get("asaD" + j).turn(0, 0.25F * dive, f);
            s.get("asaE" + j).turn(0, -0.25F * dive, -f);
            s.get("asaD" + j + "b").turn(0, in, 0.3F * open);
            s.get("asaE" + j + "b").turn(0, -in, -0.3F * open);
         }

         for (int i = 0; i < 8; i++) {
            s.get("pano" + i + "x").turn(Mth.sin(this.age * 0.09F + i) * 0.07F - 0.25F * dive, 0, 0);
            s.get("pano" + i + "y").turn(Mth.sin(this.age * 0.09F + i - 0.8F) * 0.12F, 0, 0);
         }

         float call = act == 1 ? 0.5F + 0.5F * Math.abs(Mth.sin((t - 6) * 0.314F)) : 0;
         s.get("bracoD").turn(-0.25F - 1.9F * call - 0.6F * wide + 0.5F * open, 0, 0.9F * wide);
         s.get("bracoE").turn(-0.25F - 0.6F * wide + 0.5F * open, 0, -0.9F * wide);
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
      private final Shape armor = Shape.of("armadura"), seal = Shape.of("selo");

      Rei(EntityRendererProvider.Context c) {
         super(c, "rei", 0.6F);
      }

      @Override
      void pose(Titan e, Shape s, float pt) {
         float t = e.actAge + pt, w = this.walk * 0.6F, k = this.speed;
         Shape.Part h = s.get("cabeca"), b = s.get("corpo"), r = s.get("bracoD"), l = s.get("bracoE"), a = s.get("pernaD"), c = s.get("pernaE"), sword = s.get("espada");
         h.turn(this.pitch * 0.8F, this.head, 0);
         a.turn(Mth.cos(w) * 1.0F * k, 0, 0.04F);
         c.turn(-Mth.cos(w) * 1.0F * k, 0, -0.04F);
         r.turn(-0.35F - Mth.cos(w) * 0.3F * k, 0, 0.12F + Mth.sin(this.age * 0.07F) * 0.03F);
         l.turn(Mth.cos(w) * 0.6F * k, 0, -0.10F - Mth.sin(this.age * 0.07F) * 0.03F);
         sword.turn(-0.45F, 0, 0);
         s.get("manto").turn(0.12F + 0.8F * k + Mth.sin(this.age * 0.08F) * 0.04F, 0, 0);
         s.get("mantob").turn(0.10F + 0.35F * k + Mth.sin(this.age * 0.08F - 0.6F) * 0.07F, 0, 0);
         switch (e.act()) {
            case 1 -> {
               int n = (int)(t / 16);
               float q = t % 16, up = bump(q, 0, 6, 7, 9), cut = bump(q, 7, 9, 12, 16);
               float side = n == 1 ? -1 : 1;
               r.turn(-2.3F * up - 0.9F * cut, 0, side * (0.7F * up - 1.0F * cut));
               b.turn(0, side * (0.35F * up - 0.5F * cut), 0);
               l.turn(0.5F * cut, 0, -0.4F * cut);
            }
            case 2 -> {
               float back = bump(t, 9, 18, 21, 23), stab = bump(t, 21, 23, 32, 40);
               r.turn(0.9F * back - 1.5F * stab, 0, 0.2F * back);
               b.turn(0.1F * stab, 0.4F * back - 0.4F * stab, 0);
               sword.turn(0.35F * stab, 0, 0);
            }
            case 3 -> {
               float q = bump(t, 2, 12, 28, 34);
               l.turn(-1.6F * q, 0.2F * q, 0);
               b.turn(0, -0.3F * q, 0);
            }
            case 4 -> { // crava a espada no chao
               float up = bump(t, 0, 6, 7, 10), low = bump(t, 7, 10, 60, 70);
               r.turn(-2.6F * up - 0.7F * low, 0, -0.35F * low);
               l.turn(-2.4F * up - 0.8F * low, 0, 0.35F * low);
               sword.turn(1.25F * low + 0.4F * up, 0, 0);
               a.turn(-0.6F * low, 0, 0);
               c.turn(0.5F * low, 0, 0);
               b.turn(0.15F * low, 0, 0);
            }
            case 5 -> {
               float q = bump(t, 0, 10, 54, 66);
               r.turn(-2.6F * q, 0, 0.35F * q);
               sword.turn(-0.7F * q, 0, 0);
            }
            case 6, Titan.ROAR -> {
               float q = e.act() == 6 ? bump(t, 4, 22, 72, 88) : bump(t, 0, 12, 32, 44);
               r.turn(-0.5F * q, 0, 1.3F * q);
               l.turn(-0.5F * q, 0, -1.3F * q);
               h.turn(-0.5F * q, 0, 0);
               a.turn(0.2F * q, 0, 0.1F * q);
               c.turn(-0.1F * q, 0, -0.1F * q);
            }
            case Titan.OPEN -> {
               float q = bump(t, 0, 10, 78, 90);
               b.turn(0.35F * q, 0, 0);
               h.turn(0.6F * q, 0, 0);
               r.turn(-0.9F * q, 0, 0);
               sword.turn(1.0F * q, 0, 0);
               l.turn(0.2F * q, 0, 0);
               a.turn(-1.2F * q, 0, 0);
               c.turn(0.3F * q, 0, 0);
            }
            default -> {
            }
         }

         if (this.dead > 0) {
            float q = smooth(this.dead / 24);
            a.turn(-1.3F * q, 0, 0);
            h.turn(0.8F * q, 0, 0);
            b.turn(0.3F * q, 0, 0);
         }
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
         for (String n : new String[]{"cabeca", "corpo", "bracoD", "bracoE", "pernaD", "pernaE"}) {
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
         Shape.Part b = a.get("corpo");
         pose.pushPose();
         b.enter(pose);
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

      @Override
      void pose(Wardens.Sentry e, Shape s, float pt) {
         float w = this.walk * 0.67F, k = this.speed, hit = e.getAttackAnim(pt);
         s.get("cabeca").turn(this.pitch, this.head, 0);
         s.get("pernaD").turn(Mth.cos(w) * 1.1F * k, 0, 0);
         s.get("pernaE").turn(-Mth.cos(w) * 1.1F * k, 0, 0);
         float g = e.guard() ? 1 : 0, chop = Mth.sin(hit * PI);
         s.get("bracoD").turn(-0.55F - 0.75F * g - 1.5F * chop, -0.5F * g, 0.08F);
         s.get("bracoE").turn(-0.35F - 0.95F * g - 0.8F * chop, 0.45F, -0.08F);
         s.get("alabarda").turn(-0.5F + 0.9F * chop, 0, 0.9F * g);
         s.get("corpo").turn(0.06F * k + 0.25F * chop, 0, 0);
         if (this.dead > 0) {
            float q = smooth(this.dead / 18);
            for (Shape.Part p : s.all()) {
               if (p.parent == null) {
                  p.shift(0, (24 - p.y) * q * 0.8F, 0).turn(1.2F * q * (p.name.hashCode() % 2 == 0 ? 1 : -1), 0, 0);
               }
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
         s.get("cabeca").turn(this.pitch * 0.5F, this.head * 0.6F, 0);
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
         float b = Mth.sin(this.age * 0.12F);
         s.get("sino").shift(0, b * 1.4F, 0).size = 1 + b * 0.05F;
         for (int i = 0; i < 8; i++) {
            s.get("fio" + i).turn(-0.18F + 0.16F * b + Mth.sin(this.age * 0.09F + i) * 0.1F, 0, 0);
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
