package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.magic.Regalia;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A armadura do Selo na tela: placas que chegam voando, o amuleto girando no peito e o clarao de quem conjura. */
public final class Regal {
   static final class Wear {
      boolean on, helm;
      double since = -1000, helmSince = -1000, pulse = -1000;
      int length = Regalia.QUICK;
      /** Onde o amuleto foi desenhado neste quadro: o brilho sai dele, e nao de um ponto calculado. */
      org.joml.Matrix4f spot;
   }

   private static final Map<UUID, Wear> WORN = new HashMap<>();
   private static CameraType before;

   private Regal() {
   }

   static void clear() {
      WORN.clear();
      free();
   }

   static Wear of(LivingEntity e) {
      return e == null ? null : WORN.get(e.getUUID());
   }

   /** O proprio jogador esta vestindo o Selo? */
   public static boolean mine() {
      Wear w = of(Minecraft.getInstance().player);
      return w != null && w.on;
   }

   static void message(CompoundTag t) {
      Wear w = WORN.computeIfAbsent(t.getUUID("u"), k -> new Wear());
      double now = Fxs.ticks(0);
      w.on = t.getBoolean("on");
      String how = t.getString("como");
      if (w.on) {
         w.helm = t.getBoolean("elmo");
      }

      switch (how) {
         case "primeira" -> {
            w.since = now;
            w.length = Regalia.FIRST;
            Player p = Minecraft.getInstance().player;
            if (p != null && p.getUUID().equals(t.getUUID("u")) && before == null) {
               before = Minecraft.getInstance().options.getCameraType();
               Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
         }
         case "vestir" -> {
            w.since = now;
            w.length = Regalia.QUICK;
         }
         case "tirar" -> {
            w.since = now;
            w.length = Regalia.OFF;
         }
         case "elmo", "semelmo" -> w.helmSince = now;
         default -> w.since = w.helmSince = now - 1000;
      }
   }

   static void pulse(CompoundTag t) {
      Wear w = WORN.get(t.getUUID("u"));
      if (w == null || Minecraft.getInstance().level == null) {
         return;
      }

      w.pulse = Fxs.ticks(0);
      Player p = Minecraft.getInstance().level.getPlayerByUUID(t.getUUID("u"));
      if (p != null) {
         FxMsg m = new FxMsg();
         m.id = -1;
         m.kind = FxMsg.AURA;
         m.ea = p.getId();
         m.a = p.position();
         m.size = 1;
         m.p = 7;
         m.c1 = Regalia.GREEN;
         m.c2 = Regalia.PALE;
         m.ticks = 14;
         Fxs.add(m);
      }
   }

   private static void free() {
      if (before != null) {
         Minecraft.getInstance().options.setCameraType(before);
         before = null;
      }
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      Wear me = of(mc.player);
      if (before != null && (me == null || !me.on || Fxs.ticks(0) - me.since > Regalia.FIRST - 2)) {
         free();
      }

      for (com.avisnetwork.glyphmagic.story.Titan k : mc.level.getEntitiesOfClass(com.avisnetwork.glyphmagic.story.Titan.class, mc.player.getBoundingBox().inflate(48))) {
         if (k.getType() == com.avisnetwork.glyphmagic.world.Things.REI.get() && k.isAlive()) {
            crackle(k, 1.22, 0.12 * k.phase());
         }
      }

      for (Player p : mc.level.players()) {
         Wear w = of(p);
         if (w == null || p.isInvisible() && !w.on) {
            continue;
         }

         double t = Fxs.ticks(0) - w.since;
         if (w.on && !p.isInvisible() && !hidden(p) && (w.length != Regalia.FIRST || t > 88)) {
            crackle(p, 1, Math.max(0, 1 - (Fxs.ticks(0) - w.pulse) / 16) * 0.8 + (t < 30 ? 0.3 : 0));
         }

         if (w.on && w.length == Regalia.FIRST && t < 92 && t > 6) { // luzinhas soltas que sobem e entram no amuleto
            Vec3 c = heart(p, 1);
            for (int i = 0; i < 3; i++) {
               Vec3 d = Dust.ball(2.2 + Dust.RND.nextDouble() * 1.6);
               Dust.P q = Dust.add(i == 0 ? 0 : 1, c.add(d), d.scale(-0.07).add(d.cross(new Vec3(0, 1, 0)).normalize().scale(0.09)), i == 0 ? 0.09 : 0.03, 16, Regalia.GREEN, Regalia.PALE);
               q.drag = 1.0;
            }
         } else if (w.on && p.tickCount % 12 == 0 && !hidden(p)) {
            Dust.P q = Dust.add(0, heart(p, 1).add(Dust.ball(0.18)), new Vec3(0, 0.012, 0), 0.035, 22, Regalia.GREEN, Regalia.PALE);
            q.grav = -0.001;
         }
      }
   }

   private static boolean hidden(Player p) {
      return p == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
   }

   /** Onde o amuleto esta, no mundo. */
   private static Vec3 heart(Player p, float pt) {
      float yaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
      return p.getPosition(pt).add(0, p.getBbHeight() * 0.68, 0).add(Vec3.directionFromRotation(0, yaw).scale(0.3));
   }

   private static double smooth(double x) {
      x = Math.max(0, Math.min(1, x));
      return x * x * (3 - 2 * x);
   }

   private static double noise(String s, int k) {
      int h = (s.hashCode() * 31 + k * 7919) * 0x9E3779B9;
      h ^= h >>> 15;
      return (h & 1023) / 1023.0;
   }

   private static double order(Shape.Part p) {
      Shape.Part r = p;
      while (r.parent != null) {
         r = r.parent;
      }

      return switch (r.name) {
         case "corpo" -> p.name.startsWith("tira") ? 0.72 : 0.0;
         case "bracoD", "bracoE" -> 0.22;
         case "pernaD", "pernaE" -> 0.38;
         default -> 0.68;
      };
   }

   /** Poe cada placa no caminho dela. q(p): 0 longe, 1 encaixada. */
   private static void fly(Shape s, double t, double from, double to, double each, double far, boolean leaving, boolean helmOnly) {
      for (Shape.Part p : s.all()) {
         if (p.parent == null || p.name.equals("peito") || p.name.equals("engaste") || p.name.startsWith("garra")) {
            continue;
         }

         boolean head = root(p).name.equals("cabeca");
         if (helmOnly && !head) {
            continue;
         }

         double at = helmOnly ? noise(p.name, 4) * 0.5 : Math.min(1, order(p) + noise(p.name, 1) * 0.30);
         double q = Math.max(0, Math.min(1, (t - from - at * (to - from - each)) / each));
         if (leaving) {
            q = 1 - q;
         }

         if (q >= 1) {
            continue;
         }

         double k = Math.pow(1 - q, 2.2) * far, a = noise(p.name, 2) * 6.283 + (1 - q) * 2.2, h = noise(p.name, 3) - 0.4;
         p.shown = q > 0.001;
         p.shift(Math.cos(a) * k, -h * k * 0.9, Math.sin(a) * k);
         p.turn((1 - q) * (noise(p.name, 5) - 0.5) * 5, (1 - q) * (noise(p.name, 6) - 0.5) * 6, 0);
         p.size = (float)Math.min(1, q * 5); // aparece inteira: nada de placa gigante encolhendo
      }

      if (!helmOnly) { // o peito e a base de tudo: chega primeiro
         Shape.Part c = s.get("peito");
         double q = Math.max(0, Math.min(1, (t - from) / each));
         c.shown = leaving ? t < to - 2 : q > 0.02;
      }
   }

   private static Shape.Part root(Shape.Part p) {
      while (p.parent != null) {
         p = p.parent;
      }

      return p;
   }

   static void follow(Shape s, HumanoidModel<?> m) {
      s.get("cabeca").follow(m.head);
      s.get("corpo").follow(m.body);
      s.get("bracoD").follow(m.rightArm);
      s.get("bracoE").follow(m.leftArm);
      s.get("pernaD").follow(m.rightLeg);
      s.get("pernaE").follow(m.leftLeg);
      // as abas da cintura abrem com a passada
      float r = Math.min(0, m.rightLeg.xRot), l = Math.min(0, m.leftLeg.xRot), b = Math.max(0, Math.max(m.rightLeg.xRot, m.leftLeg.xRot));
      s.get("folha0x").turn(r * 0.75, 0, 0);
      s.get("folha1x").turn(l * 0.75, 0, 0);
      s.get("folha4x").turn(-b * 0.7, 0, 0);
      s.get("folha5x").turn(-b * 0.7, 0, 0);
   }

   /** Pontos do corpo por onde os raios correm: direita, altura, frente (em blocos, corpo de 1,8). */
   private static final double[][] NODES = {{0, 2.25, -0.45}, {-0.55, 2.0, -0.45}, {0.55, 2.0, -0.45}, {-0.62, 1.62, 0}, {0.62, 1.62, 0}, {-0.42, 1.1, 0.1}, {0.42, 1.1, 0.1}, {-0.4, 0.75, 0.1}, {0.4, 0.75, 0.1}, {0, 1.25, 0.22}, {-0.15, 0.55, 0.16}, {0.15, 0.55, 0.16}, {-0.35, 0.2, -0.3}, {0.35, 0.2, -0.3}};

   /** Raiozinhos que saltam da armadura: do aro para os ombros, pelas manoplas, ate o chao. */
   static void crackle(LivingEntity e, double scale, double power) {
      if (Dust.RND.nextDouble() > 0.16 + power) {
         return;
      }

      double a = Math.toRadians(e.yBodyRot), sin = Math.sin(a), cos = Math.cos(a);
      for (int i = power > 0.3 ? 3 : 1; i > 0; i--) {
         double[] p = NODES[Dust.RND.nextInt(NODES.length)], q = NODES[Dust.RND.nextInt(NODES.length)];
         double d = Math.abs(p[1] - q[1]) + Math.abs(p[0] - q[0]);
         boolean out = d < 0.1 || d > 1.1;
         double[] b = out ? new double[]{p[0] * 1.5 + Dust.r(0.45), p[1] + Dust.r(0.45), p[2] + Dust.r(0.5)} : q;
         FxMsg m = new FxMsg();
         m.id = -1;
         m.kind = FxMsg.BOLT;
         m.a = node(e, p, sin, cos, scale);
         m.b = node(e, b, sin, cos, scale);
         m.size = (float)((0.022 + Dust.RND.nextDouble() * 0.02 + power * 0.03) * scale);
         m.c1 = Regalia.GREEN;
         m.c2 = Regalia.PALE;
         m.ticks = 3 + Dust.RND.nextInt(3);
         Fxs.add(m);
         Dust.puff(7, m.b, Dust.ball(0.03), 0.35, Regalia.GREEN, Regalia.PALE);
      }
   }

   private static Vec3 node(LivingEntity e, double[] p, double sin, double cos, double k) {
      return e.position().add((-p[0] * cos - p[2] * sin) * k, (p[1] - (e.isCrouching() ? 0.2 : 0)) * k, (-p[0] * sin + p[2] * cos) * k);
   }

   /** Tiras de pergaminho: balancam com o andar. */
   static void sway(Shape s, double time, double speed) {
      s.get("haloa").turn(0, 0, time * 0.012);
      s.get("halo").shift(0, Math.sin(time * 0.07) * 0.35, 0);
      for (int i = 0; i < 3; i++) {
         double w = Math.sin(time * 0.09 + i * 1.7) * 0.05;
         s.get("tira" + i).turn(speed * 0.75 + w, 0, w * 0.6);
         s.get("tira" + i + "b").turn(speed * 0.35 + Math.sin(time * 0.13 + i) * 0.07, 0, 0);
      }
   }

   /** Desenha tudo na pose que o corpo tem agora. A pilha ja esta no espaco do modelo. */
   static void draw(PoseStack pose, MultiBufferSource src, int light, int over, HumanoidModel<?> m, Wear w, float pt, double age, double speed) {
      double now = Fxs.ticks(pt), t = now - w.since;
      if (!w.on && t > Regalia.OFF) {
         return;
      }

      boolean first = w.on && w.length == Regalia.FIRST, leaving = !w.on;
      double pulse = Math.max(0, 1 - (now - w.pulse) / 16);
      Shape a = Shape.of("armadura").rest();
      follow(a, m);
      sway(a, age, speed);
      double begin = first ? 36 : 5, end = first ? 88 : leaving ? Regalia.OFF - 2 : 25;
      double helm = now - w.helmSince;
      a.get("elmo").shown = w.helm || helm < 10;
      if (helm < 10) {
         fly(a, helm, 0, 10, 6, 14, !w.helm, true);
      }

      if (leaving) {
         fly(a, t, 0, end, 9, 26, true, false);
      } else if (t < end + 4) {
         fly(a, t, begin, end, first ? 15 : 8, first ? 44 : 24, false, false);
      }

      double lit = 0.80 + 0.12 * Math.sin(now * 0.08) + pulse;
      if (t > begin || leaving) {
         a.draw(pose, src, light, over, (float)lit);
      }

      amulet(pose, src, light, m, w, t, now, pulse, first, leaving);
   }

   private static void amulet(PoseStack pose, MultiBufferSource src, int light, HumanoidModel<?> m, Wear w, double t, double now, double pulse, boolean first, boolean leaving) {
      double land = first ? smooth((t - 14) / 20) : leaving ? 1 - smooth((t - 12) / 12) : smooth(t / 6);
      pose.pushPose();
      m.body.translateAndRotate(pose);
      double out = 1 - land;
      pose.translate(0, (2.6 - out * 3) / 16.0, (-3.75 - out * 13) / 16.0);
      float k = (float)(0.42 + out * 0.45 * (first ? 1 : 0.4));
      pose.scale(k, k, k);
      Shape s = Shape.of("selo").rest();
      double wild = first ? smooth((t - 8) / 10) * (1 - smooth((t - 84) / 12)) : 0;
      rings(s, now, 0.35 + wild * 1.6 + pulse * 0.8, 0.30 + wild * 2);
      s.draw(pose, src, shine(light), OverlayTexture.NO_OVERLAY, (float)Math.min(1, 0.72 + 0.10 * Math.sin(now * 0.08) + pulse));
      w.spot = new org.joml.Matrix4f(pose.last().pose());
      pose.popPose();
   }

   /** Joia pega a luz do lugar, mas nunca some no escuro. */
   static int shine(int light) {
      return net.minecraft.client.renderer.LightTexture.pack(Math.max(9, net.minecraft.client.renderer.LightTexture.block(light)), net.minecraft.client.renderer.LightTexture.sky(light));
   }

   /** Em repouso o medalhao fica inteiro e so o anel de runas corre; acordado (tilt alto) o aro de fora se solta e gira em volta. */
   static void rings(Shape s, double now, double tilt, double speed) {
      double wild = Math.max(0, tilt - 0.4);
      s.get("anelB").turn(0, 0, now * 0.014 * (1 + speed * 2));
      s.get("anelC").turn(Math.sin(now * 0.06 * (1 + speed * 0.5)) * 1.2 * wild, Math.cos(now * 0.047 * (1 + speed * 0.5)) * 1.2 * wild, -now * 0.008 * (1 + speed * 3));
      s.get("cristal").size = 1 + 0.03F * (float)Math.sin(now * 0.08) + 0.10F * (float)Math.min(1, wild);
   }

   /** Luz macia dentro do amuleto: sai do plano da pedra, entao o peito e os bracos passam na frente dela. */
   static void light(double t, float pt) {
      Minecraft mc = Minecraft.getInstance();
      org.joml.Matrix4f world = Shade.matrix();
      for (Player p : mc.level.players()) {
         Wear w = of(p);
         if (w == null || !w.on && Fxs.ticks(pt) - w.since > Regalia.OFF || hidden(p) || p.isInvisible()) {
            continue;
         }

         double now = Fxs.ticks(pt), age = now - w.since, pulse = Math.max(0, 1 - (now - w.pulse) / 16);
         double flash = w.on ? Math.max(0, 1 - Math.abs(age - (w.length == Regalia.FIRST ? 90 : 24)) / 8) : 0;
         if (w.spot == null) {
            continue;
         }

         double rite = w.length == Regalia.FIRST && w.on ? smooth(age / 10) * (1 - smooth((age - 86) / 10)) : 0;
         Shade.matrix(w.spot);
         w.spot = null;
         Shade.begin(Shade.DOT, t, 0, 1, 1, 0, 0);
         disc(0.30, -0.095, 0.34 + 0.05 * Math.sin(now * 0.08) + 0.4 * Math.max(pulse, rite));
         disc(0.62 + 0.5 * pulse + 0.4 * rite, -0.02, 0.16 + 0.35 * pulse + 0.2 * rite);
         Shade.end();
         if (flash + pulse > 0.02) {
            double k = 0.5 + 0.9 * pulse + 2.6 * flash;
            Shade.begin(Shade.LIGHT, t, p.getId(), 1, Math.max(pulse * 0.6, flash), Regalia.GREEN, Regalia.PALE);
            Shade.raw(-k, -k, -0.12, -1, -1);
            Shade.raw(k, -k, -0.12, 1, -1);
            Shade.raw(k, k, -0.12, 1, 1);
            Shade.raw(-k, k, -0.12, -1, 1);
            Shade.end();
         }
      }

      Shade.matrix(world);
   }

   /** Um circulo de luz no plano do medalhao (em blocos, na escala dele). */
   private static void disc(double half, double z, double alpha) {
      Shade.tint(Regalia.GREEN, Math.min(1, alpha));
      Shade.raw(-half, -half, z, -1, -1);
      Shade.raw(half, -half, z, 1, -1);
      Shade.raw(half, half, z, 1, 1);
      Shade.raw(-half, half, z, -1, 1);
   }

   static boolean lit() {
      return WORN.values().stream().anyMatch(w -> w.on || Fxs.ticks(0) - w.since < Regalia.OFF);
   }

   // ---- encaixe no jogo ----

   private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
      Layer(PlayerRenderer r) {
         super(r);
      }

      @Override
      public void render(PoseStack pose, MultiBufferSource src, int light, AbstractClientPlayer p, float walk, float speed, float pt, float age, float yaw, float pitch) {
         Wear w = of(p);
         if (w != null && !p.isSpectator()) {
            draw(pose, src, light, LivingEntityRenderer.getOverlayCoords(p, 0), this.getParentModel(), w, pt, age, Math.min(1, speed));
         }
      }
   }

   @Mod.EventBusSubscriber(modid = GlyphMagic.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
   public static final class Setup {
      @SubscribeEvent
      public static void layers(EntityRenderersEvent.AddLayers e) {
         for (String s : e.getSkins()) {
            if (e.getSkin(s) instanceof PlayerRenderer r) {
               r.addLayer(new Layer(r));
            }
         }
      }
   }

   @Mod.EventBusSubscriber(modid = GlyphMagic.MODID, value = Dist.CLIENT)
   public static final class Game {
      private static Player bare;
      private static final NonNullList<ItemStack> KEPT = NonNullList.withSize(4, ItemStack.EMPTY);

      private static void dress() {
         if (bare != null) {
            for (int i = 0; i < 4; i++) {
               bare.getInventory().armor.set(i, KEPT.get(i));
            }

            bare = null;
         }
      }

      /** A armadura comum fica por baixo: continua valendo, mas nao aparece. */
      @SubscribeEvent(priority = EventPriority.LOWEST)
      public static void pre(RenderPlayerEvent.Pre e) {
         dress();
         Player p = e.getEntity();
         Wear w = of(p);
         if (w == null || p.isSpectator() || !w.on && Fxs.ticks(0) - w.since > Regalia.OFF * 0.5) {
            return;
         }

         double t = Fxs.ticks(e.getPartialTick()) - w.since;
         PlayerModel<AbstractClientPlayer> m = e.getRenderer().getModel();
         if (w.on && w.length == Regalia.FIRST && t < Regalia.FIRST && p instanceof AbstractClientPlayer a) {
            e.setCanceled(true);
            rite(e, a, w, t, m);
            return;
         }

         boolean shut = w.on && t > 20;
         m.jacket.visible &= !shut;
         m.leftSleeve.visible &= !shut;
         m.rightSleeve.visible &= !shut;
         m.leftPants.visible &= !shut;
         m.rightPants.visible &= !shut;
         m.hat.visible &= !(shut && w.helm);
         for (int i = 0; i < 4; i++) {
            KEPT.set(i, p.getInventory().armor.get(i));
            p.getInventory().armor.set(i, ItemStack.EMPTY);
         }

         bare = p;
      }

      @SubscribeEvent(priority = EventPriority.HIGHEST)
      public static void post(RenderPlayerEvent.Post e) {
         dress();
      }

      /** Se alguem interrompeu o desenho no meio, a armadura volta no tick seguinte. */
      @SubscribeEvent
      public static void safe(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
         dress();
      }

      /** A primeira vez: o corpo sobe de bracos abertos e a armadura vem ate ele. */
      private static void rite(RenderPlayerEvent.Pre e, AbstractClientPlayer p, Wear w, double t, PlayerModel<AbstractClientPlayer> m) {
         float pt = e.getPartialTick();
         PoseStack pose = e.getPoseStack();
         float q = (float)(smooth((t - 12) / 16) * (1 - smooth((t - 86) / 12)));
         pose.pushPose();
         pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot)));
         pose.translate(0, Math.sin(t * 0.14) * 0.05 * q, 0);
         pose.scale(-0.9375F, -0.9375F, 0.9375F);
         pose.translate(0, -1.501, 0);
         m.attackTime = 0;
         m.riding = false;
         m.young = false;
         m.crouching = false;
         m.prepareMobModel(p, 0, 0, pt);
         m.setupAnim(p, 0, 0, p.tickCount + pt, 0, 0);
         float shiver = (float)Math.sin(t * 1.7) * 0.02F * q;
         m.head.xRot = -0.5F * q;
         m.rightArm.xRot = 0.35F * q;
         m.leftArm.xRot = 0.35F * q;
         m.rightArm.zRot += (1.15F + shiver) * q;
         m.leftArm.zRot -= (1.15F + shiver) * q;
         m.rightLeg.xRot = 0.16F * q;
         m.leftLeg.xRot = -0.10F * q;
         m.rightLeg.zRot = 0.08F * q;
         m.leftLeg.zRot = -0.08F * q;
         m.hat.copyFrom(m.head);
         m.rightSleeve.copyFrom(m.rightArm);
         m.leftSleeve.copyFrom(m.leftArm);
         m.rightPants.copyFrom(m.rightLeg);
         m.leftPants.copyFrom(m.leftLeg);
         m.jacket.copyFrom(m.body);
         boolean cloth = t < 60;
         m.jacket.visible = m.rightSleeve.visible = m.leftSleeve.visible = m.rightPants.visible = m.leftPants.visible = cloth;
         m.renderToBuffer(pose, e.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(p.getSkinTextureLocation())), e.getPackedLight(), OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
         draw(pose, e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY, m, w, pt, p.tickCount + pt, 0);
         pose.popPose();
      }

      /** Primeira pessoa: a manopla no braco. */
      @SubscribeEvent
      public static void arm(RenderArmEvent e) {
         Wear w = of(e.getPlayer());
         if (w == null || !w.on || Fxs.ticks(0) - w.since < 12) {
            return;
         }

         boolean right = e.getArm() == HumanoidArm.RIGHT;
         Shape a = Shape.of("armadura").rest();
         Shape.Part b = a.get(right ? "bracoD" : "bracoE");
         b.x = right ? -5 : 5;
         b.y = 2;
         b.z = 0;
         b.rx = b.ry = 0;
         b.rz = right ? 0.1F : -0.1F;
         double pulse = Math.max(0, 1 - (Fxs.ticks(0) - w.pulse) / 16);
         a.draw(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY, (float)(0.75 + pulse), List.of(b));
      }
   }

   /** Riscou o laco ou a coroa no ar. */
   static void rune(String key) {
      CompoundTag t = new CompoundTag();
      t.putBoolean("tudo", key.equals("!laco"));
      Net.toServer("selo", t);
      Draw.sound(SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F, 1);
   }
}
