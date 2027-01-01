package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.story.Critters;
import com.avisnetwork.glyphmagic.world.Things;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.client.event.EntityRenderersEvent;

/** Os corpos de quem mora na Margem. */
final class Models {
   private static final ModelLayerLocation BLOT = layer("borrao"), MOTH = layer("traca"), SCRIBE = layer("copista"), CRANE = layer("dobradura");

   private Models() {
   }

   private static ModelLayerLocation layer(String n) {
      return new ModelLayerLocation(GlyphMagic.id(n), "main");
   }

   static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
      e.registerLayerDefinition(BLOT, Models::blot);
      e.registerLayerDefinition(MOTH, Models::moth);
      e.registerLayerDefinition(SCRIBE, Models::scribe);
      e.registerLayerDefinition(CRANE, Models::crane);
   }

   static void renderers(EntityRenderersEvent.RegisterRenderers e) {
      e.registerEntityRenderer(Things.BLOT.get(), c -> new Skin<>(c, new Blot(c.bakeLayer(BLOT)), "borrao", 0.5F, true) {
         @Override
         protected void scale(Critters.Blot b, PoseStack p, float pt) {
            float k = b.small() ? 0.55F : 1.0F, w = (float)Math.sin((b.tickCount + pt) * 0.22F) * 0.06F;
            p.scale(k * (1 + w), k * (1 - w), k * (1 + w));
         }
      });
      e.registerEntityRenderer(Things.MOTH.get(), c -> new Skin<>(c, new Moth(c.bakeLayer(MOTH)), "traca", 0.25F, true));
      e.registerEntityRenderer(Things.SCRIBE.get(), c -> new Skin<>(c, new Scribe(c.bakeLayer(SCRIBE)), "copista", 0.45F, true));
      e.registerEntityRenderer(Things.CRANE.get(), c -> new Skin<>(c, new Crane(c.bakeLayer(CRANE)), "dobradura", 0.3F, false));
   }

   private static class Skin<T extends Mob, M extends HierarchicalModel<T>> extends MobRenderer<T, M> {
      private final ResourceLocation tex;

      Skin(EntityRendererProvider.Context c, M m, String name, float shadow, boolean eyes) {
         super(c, m, shadow);
         this.tex = GlyphMagic.id("textures/entity/" + name + ".png");
         if (eyes) {
            RenderType glow = RenderType.eyes(GlyphMagic.id("textures/entity/" + name + "_olhos.png"));
            this.addLayer(new EyesLayer<>(this) {
               @Override
               public RenderType renderType() {
                  return glow;
               }
            });
         }
      }

      @Override
      public ResourceLocation getTextureLocation(T e) {
         return this.tex;
      }
   }

   private abstract static class Body<T extends Mob> extends HierarchicalModel<T> {
      final ModelPart root;

      Body(ModelPart root) {
         super(RenderType::entityCutoutNoCull);
         this.root = root;
      }

      @Override
      public ModelPart root() {
         return this.root;
      }
   }

   // ---- borrao: uma gota com bocarra e dois bracos moles ----

   private static LayerDefinition blot() {
      MeshDefinition m = new MeshDefinition();
      PartDefinition r = m.getRoot();
      PartDefinition b = r.addOrReplaceChild("corpo", CubeListBuilder.create().texOffs(0, 0).addBox(-7, -12, -7, 14, 12, 14).texOffs(0, 26).addBox(-5, -16, -5, 10, 4, 10).texOffs(40, 26).addBox(-2, -19, -2, 4, 3, 4), PartPose.offset(0, 24, 0));
      b.addOrReplaceChild("bracoD", CubeListBuilder.create().texOffs(0, 42).addBox(-3, 0, -2, 3, 9, 4), PartPose.offset(-7, -10, 0));
      b.addOrReplaceChild("bracoE", CubeListBuilder.create().texOffs(16, 42).addBox(0, 0, -2, 3, 9, 4), PartPose.offset(7, -10, 0));
      return LayerDefinition.create(m, 64, 64);
   }

   private static final class Blot extends Body<Critters.Blot> {
      private final ModelPart body, l, r;

      Blot(ModelPart root) {
         super(root);
         this.body = root.getChild("corpo");
         this.r = this.body.getChild("bracoD");
         this.l = this.body.getChild("bracoE");
      }

      @Override
      public void setupAnim(Critters.Blot e, float walk, float speed, float age, float yaw, float pitch) {
         this.body.yRot = Mth.wrapDegrees(yaw) * Mth.DEG_TO_RAD * 0.3F; // o angulo pode vir com uma volta a mais
         this.body.zRot = Mth.cos(walk * 0.7F) * 0.14F * speed;
         float up = e.isAggressive() || this.attackTime > 0 ? -1.7F + Mth.sin(this.attackTime * Mth.PI) * 1.4F : 0;
         this.r.xRot = up + Mth.cos(walk * 0.7F) * 0.9F * speed;
         this.l.xRot = up - Mth.cos(walk * 0.7F) * 0.9F * speed;
         this.r.zRot = 0.22F + Mth.sin(age * 0.1F) * 0.08F;
         this.l.zRot = -this.r.zRot;
      }
   }

   // ---- traca ----

   private static LayerDefinition moth() {
      MeshDefinition m = new MeshDefinition();
      PartDefinition r = m.getRoot();
      PartDefinition b = r.addOrReplaceChild("corpo", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -4, 3, 3, 9).texOffs(24, 0).addBox(-2, -2, -7, 4, 4, 3).texOffs(38, 0).addBox(-2, -5, -8, 0, 3, 3).texOffs(38, 0).addBox(2, -5, -8, 0, 3, 3), PartPose.offset(0, 18, 0));
      b.addOrReplaceChild("asaD", CubeListBuilder.create().texOffs(0, 14).addBox(-12, 0, -5, 12, 0, 12), PartPose.offset(-1.5F, -1, -1));
      b.addOrReplaceChild("asaE", CubeListBuilder.create().texOffs(0, 14).mirror().addBox(0, 0, -5, 12, 0, 12), PartPose.offset(1.5F, -1, -1));
      return LayerDefinition.create(m, 64, 32);
   }

   private static final class Moth extends Body<Critters.Moth> {
      private final ModelPart body, l, r;

      Moth(ModelPart root) {
         super(root);
         this.body = root.getChild("corpo");
         this.r = this.body.getChild("asaD");
         this.l = this.body.getChild("asaE");
      }

      @Override
      public void setupAnim(Critters.Moth e, float walk, float speed, float age, float yaw, float pitch) {
         float f = Mth.sin(age * 1.5F) * 0.9F;
         this.r.zRot = f;
         this.l.zRot = -f;
         this.body.y = 18 + Mth.sin(age * 0.3F);
         this.body.xRot = 0.1F;
      }
   }

   // ---- copista: tunica comprida, capuz, livro numa mao e pena na outra ----

   private static LayerDefinition scribe() {
      MeshDefinition m = new MeshDefinition();
      PartDefinition r = m.getRoot();
      r.addOrReplaceChild("tunica", CubeListBuilder.create().texOffs(0, 34).addBox(-5, 0, -3.5F, 10, 14, 7, new CubeDeformation(0.2F)), PartPose.offset(0, 10, 0));
      PartDefinition t = r.addOrReplaceChild("tronco", CubeListBuilder.create().texOffs(34, 0).addBox(-4, -12, -2.5F, 8, 12, 5), PartPose.offset(0, 11, 0));
      PartDefinition h = t.addOrReplaceChild("cabeca", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8).texOffs(0, 17).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.6F)), PartPose.offset(0, -12, 0));
      h.addOrReplaceChild("bico", CubeListBuilder.create().texOffs(34, 18).addBox(-1, -3, -8, 2, 2, 4), PartPose.ZERO);
      PartDefinition d = t.addOrReplaceChild("bracoD", CubeListBuilder.create().texOffs(36, 34).addBox(-3, -1, -2, 3, 11, 4), PartPose.offset(-4, -10, 0));
      d.addOrReplaceChild("pena", CubeListBuilder.create().texOffs(48, 18).addBox(-0.5F, -9, -1.5F, 1, 12, 3), PartPose.offsetAndRotation(-1.5F, 10, -2, 0.7F, 0, 0));
      PartDefinition e = t.addOrReplaceChild("bracoE", CubeListBuilder.create().texOffs(50, 34).addBox(0, -1, -2, 3, 11, 4), PartPose.offset(4, -10, 0));
      e.addOrReplaceChild("livro", CubeListBuilder.create().texOffs(0, 56).addBox(-4, 9, -6, 8, 2, 6), PartPose.ZERO);
      return LayerDefinition.create(m, 64, 64);
   }

   private static final class Scribe extends Body<Critters.Scribe> {
      private final ModelPart body, robe, head, l, r, quill;

      Scribe(ModelPart root) {
         super(root);
         this.robe = root.getChild("tunica");
         this.body = root.getChild("tronco");
         this.head = this.body.getChild("cabeca");
         this.r = this.body.getChild("bracoD");
         this.l = this.body.getChild("bracoE");
         this.quill = this.r.getChild("pena");
      }

      @Override
      public void setupAnim(Critters.Scribe e, float walk, float speed, float age, float yaw, float pitch) {
         this.head.yRot = yaw * Mth.DEG_TO_RAD;
         this.head.xRot = pitch * Mth.DEG_TO_RAD + (e.casting() ? 0 : 0.15F);
         this.robe.zRot = Mth.cos(walk * 0.6F) * 0.1F * speed;
         this.robe.xRot = 0.12F * speed;
         this.body.y = 11 + Mth.sin(age * 0.08F) * 0.4F;
         if (e.casting()) {
            this.r.xRot = -2.3F + Mth.sin(age * 0.9F) * 0.3F;
            this.r.zRot = Mth.cos(age * 0.9F) * 0.4F;
         } else {
            this.r.xRot = -0.9F + Mth.sin(age * 0.35F) * 0.12F;
            this.r.zRot = -0.2F + Mth.cos(age * 0.5F) * 0.12F;
         }

         this.quill.xRot = e.casting() ? 2.5F : 0.7F; // com o braco para cima, a pena aponta para a frente
         this.l.xRot = -0.8F;
         this.l.zRot = 0.15F;
      }
   }

   // ---- dobradura: tsuru ----

   private static LayerDefinition crane() {
      MeshDefinition m = new MeshDefinition();
      PartDefinition r = m.getRoot();
      PartDefinition b = r.addOrReplaceChild("corpo", CubeListBuilder.create().texOffs(0, 0).addBox(-2, -2, -3, 4, 4, 7), PartPose.offset(0, 18, 0));
      PartDefinition n = b.addOrReplaceChild("pescoco", CubeListBuilder.create().texOffs(22, 0).addBox(-0.5F, -7, -1, 1, 8, 2).texOffs(28, 0).addBox(-0.5F, -7, -4, 1, 1, 3), PartPose.offsetAndRotation(0, -1, -3, 0.5F, 0, 0));
      n.addOrReplaceChild("nada", CubeListBuilder.create(), PartPose.ZERO);
      b.addOrReplaceChild("cauda", CubeListBuilder.create().texOffs(22, 10).addBox(-0.5F, -6, 0, 1, 7, 2), PartPose.offsetAndRotation(0, -1, 3, -0.9F, 0, 0));
      b.addOrReplaceChild("asaD", CubeListBuilder.create().texOffs(0, 20).addBox(-11, 0, -4, 11, 0, 9), PartPose.offset(-1.5F, -2, 0));
      b.addOrReplaceChild("asaE", CubeListBuilder.create().texOffs(0, 20).mirror().addBox(0, 0, -4, 11, 0, 9), PartPose.offset(1.5F, -2, 0));
      return LayerDefinition.create(m, 64, 32);
   }

   private static final class Crane extends Body<Critters.Crane> {
      private final ModelPart l, r;

      Crane(ModelPart root) {
         super(root);
         this.r = root.getChild("corpo").getChild("asaD");
         this.l = root.getChild("corpo").getChild("asaE");
      }

      @Override
      public void setupAnim(Critters.Crane e, float walk, float speed, float age, float yaw, float pitch) {
         float f = 0.25F + Mth.sin(age * 0.45F) * 0.55F;
         this.r.zRot = f;
         this.l.zRot = -f;
      }
   }
}
