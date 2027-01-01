package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.blocks.Program;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.Net;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Desenho a mao livre: segura a tecla, risca o ar com o botao esquerdo movendo a mira, solta e a magia sai. */
public final class Draw {
   static final class Mark {
      final List<Vec3> world = new ArrayList<>();
      final List<double[]> flat = new ArrayList<>();
      Vec3 a, b;
      List<Rune> runes = List.of();
      CompoundTag program;
      String title;
      /** A seta: a magia fica no chao esperando alguem pisar. */
      boolean trap;
      boolean done;
      double age;
      /** Quando foi reconhecido: dai em diante encolhe e apaga um pouco, para nao tapar a tela. */
      double calm;
      double gone = -1;
   }

   static final List<Mark> MARKS = new ArrayList<>();
   private static final List<Mark> FADING = new ArrayList<>();
   private static Mark now;
   static boolean active;
   /** So para os testes: finge a tecla apertada. */
   static boolean hold;
   private static boolean lmb;
   private static float yaw0, pitch0;
   /** Aviso curto embaixo da mira. */
   static String note = "";
   static double noteAge = 99;

   private Draw() {
   }

   static void sound(SoundEvent s, float pitch, float volume) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, volume));
   }

   static void say(String s) {
      note = s;
      noteAge = 0;
   }

   /** Quantos ticks a tecla esta apertada; toque curto deixa o modo ligado ate o proximo toque. */
   private static int held;
   private static boolean sticky;
   /** Ja usou este aperto: espera soltar a tecla. */
   private static boolean spent;
   private static final int TAP = 6;

   /** Chamado a cada tick com o estado da tecla. Funciona dos dois jeitos: segurar e soltar, ou tocar e tocar de novo. */
   static void tick(boolean down) {
      down |= hold;
      Minecraft mc = Minecraft.getInstance();
      boolean can = mc.player != null && mc.screen == null && !mc.player.isSpectator();
      if (!down) {
         spent = false;
      }

      if (!active) {
         if (!down || !can || spent) {
            return;
         }

         spent = true;
         if (Mine.lasso) {
            CompoundTag t = new CompoundTag();
            t.putInt("a", 2);
            Net.toServer("laco", t);
            return;
         }

         active = true;
         sticky = false;
         held = 0;
         MARKS.clear();
         now = null;
         lmb = false;
         sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6F, 0.5F);
      }

      // Desenhando, o clique nao bate nem usa nada, mesmo que ja viesse apertado de antes.
      mc.options.keyAttack.setDown(false);
      mc.options.keyUse.setDown(false);
      if (!can) {
         finish();
         close(false);
      } else if (sticky) {
         if (down && !spent) {
            spent = true;
            finish();
            close(true);
         }
      } else if (down) {
         held++;
      } else if (held <= TAP && MARKS.isEmpty() && now == null) {
         sticky = true;
      } else {
         finish();
         close(true);
      }
   }

   private static void close(boolean cast) {
      active = false;
      sticky = false;
      if (cast && (!runes().isEmpty() || program() != null)) {
         send(false);
      } else {
         fade();
      }
   }

   /** Verdadeiro quando um toque ligou o desenho e o proximo toque conjura. */
   /** Riscando agora: a cola das runas quase some. */
   static boolean busy() {
      return now != null;
   }

   static boolean tapping() {
      return sticky;
   }

   static boolean mouse(int button, int action) {
      if (!active) {
         return false;
      }

      if (button == 0) {
         lmb = action != 0;
         if (lmb) {
            start();
         } else {
            finish();
         }

         return true;
      }

      if (button == 1) {
         if (action == 1) {
            finish();
            if (!runes().isEmpty() || program() != null) {
               send(true);
               MARKS.clear();
               if (sticky) {
                  active = false;
                  sticky = false;
               }
            } else {
               say("Desenhe primeiro, depois guarde");
            }
         }

         return true;
      }

      return false;
   }

   static void wipe() {
      if (active) {
         fade();
         now = null;
         sound(SoundEvents.FIRE_EXTINGUISH, 1.8F, 0.3F);
      }
   }

   private static void fade() {
      MARKS.forEach(m -> m.gone = 0);
      FADING.addAll(MARKS);
      MARKS.clear();
   }

   private static void start() {
      if (now != null) {
         finish();
      }

      if (program() != null || trap() && runes().size() >= 3) {
         say("Já está pronta: solte a tecla para conjurar");
         return;
      }

      now = new Mark();
      MARKS.add(now);
      sound(SoundEvents.AMETHYST_BLOCK_HIT, 1.9F, 0.4F);
   }

   /** Anota a mira a cada quadro enquanto o botao estiver apertado. */
   static void sample(float pt) {
      if (now == null || !lmb) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      float yaw = mc.player.getViewYRot(pt), pitch = mc.player.getViewXRot(pt);
      add(now, yaw, pitch, mc.gameRenderer.getMainCamera().getPosition());
   }

   static void add(Mark m, float yaw, float pitch, Vec3 eye) {
      if (m.flat.isEmpty()) {
         yaw0 = yaw;
         pitch0 = pitch;
      }

      double x = Mth.wrapDegrees(yaw - yaw0) * Math.cos(Math.toRadians(pitch0)), y = pitch - pitch0;
      double[] last = m.flat.isEmpty() ? null : m.flat.get(m.flat.size() - 1);
      if (last != null && Math.hypot(last[0] - x, last[1] - y) < 0.35 || m.flat.size() > 700) {
         return;
      }

      Vec3 d = Vec3.directionFromRotation(pitch, yaw);
      m.flat.add(new double[]{x, y});
      m.world.add(eye.add(d.scale(2.4)));
      if (m.a == null) {
         m.a = d;
      }

      m.b = d;
      Vec3 p = eye.add(d.scale(2.4));
      Dust.P q = Dust.add(0, p, Dust.ball(0.012), 0.02 + Dust.RND.nextDouble() * 0.02, 14, 0xFFFFFF, Regal.mine() ? 0xA8FFD8 : 0xFFC0F4);
      q.grav = 0.002;
   }

   static void finish() {
      if (now == null) {
         return;
      }

      Mark m = now;
      now = null;
      double len = 0;
      for (int i = 1; i < m.flat.size(); i++) {
         len += Math.hypot(m.flat.get(i)[0] - m.flat.get(i - 1)[0], m.flat.get(i)[1] - m.flat.get(i - 1)[1]);
      }

      if (len < 5) {
         MARKS.remove(m);
         return;
      }

      m.done = true;
      read(m);
   }

   static void read(Mark m) {
      String k = Regal.mine() ? Mine.recognizeSealed(m.flat) : Mine.recognize(m.flat);
      if (k != null && k.startsWith("!")) { // runa do Selo: age na hora, nao vira magia
         MARKS.remove(m);
         m.gone = 0;
         FADING.add(m);
         for (Vec3 p : m.world) {
            Dust.puff(7, p, Dust.ball(0.03), 0.4, com.avisnetwork.glyphmagic.magic.Regalia.GREEN, com.avisnetwork.glyphmagic.magic.Regalia.PALE);
         }

         Regal.rune(k);
         return;
      }

      int have = runes().size();
      Rune only = k != null && k.length() == 1 ? Rune.of(k.charAt(0)) : null;
      if ("^".equals(k)) {
         if (trap()) {
            say("Já é uma armadilha");
         } else {
            m.trap = true;
         }
      } else if (k != null && have >= 3) {
         say("Já são três runas. Dá só para fazer a seta da armadilha");
      } else if (k == null) {
         say("Não entendi esse risco. Tente de novo, sem pressa");
      } else if (only != null) {
         if (Mine.knows(only)) {
            m.runes = List.of(only);
         } else {
            say("A runa de " + only.title + " está riscada: use outra");
         }
      } else if (k.startsWith("p:")) {
         if (have == 0) {
            m.program = Mine.program(k.substring(2));
         } else {
            say("Magia criada não mistura com runas");
         }
      } else if (Formula.of(k) != null) {
         if (have + k.length() <= 3) {
            m.runes = Formula.of(k).runes;
         } else {
            say("Passou de três runas");
         }
      }

      if (m.runes.isEmpty() && m.program == null && !m.trap) {
         MARKS.remove(m);
         m.gone = 0;
         FADING.add(m);
         sound(SoundEvents.FIRE_EXTINGUISH, 1.4F, 0.3F);
      } else {
         Rune r = m.runes.isEmpty() ? Rune.ARCANO : m.runes.get(0);
         Shade.jade = Regal.mine();
         for (Vec3 p : m.world) {
            Dust.puff(r.style, p, Dust.ball(0.02), 0.25, r.c1, r.c2);
         }

         Shade.jade = false;

         sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F + 0.25F * runes().size(), 1.0F);
         noteAge = 99;
      }
   }

   static boolean trap() {
      return MARKS.stream().anyMatch(m -> m.trap);
   }

   static List<Rune> runes() {
      List<Rune> l = new ArrayList<>();
      MARKS.forEach(m -> l.addAll(m.runes));
      return l;
   }

   static CompoundTag program() {
      for (Mark m : MARKS) {
         if (m.program != null) {
            return m.program;
         }
      }

      return null;
   }

   static Formula formula() {
      return Formula.of(runes());
   }

   static double cost() {
      Formula f = formula();
      if (f != null) {
         return f.cost();
      }

      Program p = Program.read(program());
      return p == null ? 0 : p.cost();
   }

   private static void send(boolean store) {
      CompoundTag t = new CompoundTag();
      t.putBoolean("guardar", store);
      CompoundTag p = program();
      if (p != null) {
         t.put("programa", p);
      } else {
         Formula f = formula();
         if (f == null) {
            return;
         }

         t.putString("magia", f.id);
         ListTag l = new ListTag();
         for (Mark m : MARKS) {
            if (!m.runes.isEmpty() && m.a != null) {
               CompoundTag s = new CompoundTag();
               s.putDouble("ax", m.a.x);
               s.putDouble("ay", m.a.y);
               s.putDouble("az", m.a.z);
               s.putDouble("bx", m.b.x);
               s.putDouble("by", m.b.y);
               s.putDouble("bz", m.b.z);
               l.add(s);
            }
         }

         t.put("riscos", l);
         t.putBoolean("armadilha", trap() && !store);
      }

      Net.toServer("conjurar", t);
      // Os riscos correm para o centro da mira e viram a magia (ou a esfera).
      Minecraft mc = Minecraft.getInstance();
      Vec3 to = mc.gameRenderer.getMainCamera().getPosition().add(mc.player.getLookAngle().scale(store ? 1.2 : 2.6));
      Shade.jade = Regal.mine();
      for (Mark m : MARKS) {
         Rune r = m.runes.isEmpty() ? Rune.ARCANO : m.runes.get(0);
         for (int i = 0; i < m.world.size(); i += 2) {
            Vec3 a = m.world.get(i);
            Dust.P q = Dust.add(1, a, to.subtract(a).scale(0.16), 0.02, 7, r.c1, r.c2);
            q.drag = 1;
         }
      }

      Shade.jade = false;
      fade();
   }

   static void render(PoseStack pose, Camera cam, float pt) {
      noteAge += Minecraft.getInstance().getDeltaFrameTime();
      if (!Shade.ready() || MARKS.isEmpty() && FADING.isEmpty()) {
         return;
      }

      double t = Fxs.time(pt), step = Minecraft.getInstance().getDeltaFrameTime();
      Fxs.setup(cam, pose);
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      Shade.on();
      for (Mark m : MARKS) {
         m.age += step;
         m.calm = m.done ? Math.min(1, m.calm + step / 10) : 0;
         mark(m, t, 1 - 0.55 * m.calm);
      }

      FADING.removeIf(m -> m.gone > 8);
      for (Mark m : FADING) {
         m.gone += step;
         mark(m, t, Math.max(0, 1 - m.gone / 8));
      }

      Shade.off();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
   }

   private static void mark(Mark m, double t, double fade) {
      if (m.world.size() < 2) {
         return;
      }

      boolean ok = !m.runes.isEmpty() || m.program != null;
      int c1 = m.trap ? 0xFFC24A : ok ? m.runes.isEmpty() ? m.program.getInt("cor") : m.runes.get(0).c1 : m.done ? 0x777788 : 0xE43FCB;
      int c2 = ok && !m.runes.isEmpty() ? m.runes.get(0).c2 : 0xFFFFFF;
      Shade.jade = Regal.mine();
      c1 = Shade.verde(c1);
      c2 = Shade.verde(c2);
      Shade.jade = false;
      Shade.begin(Shade.BOLT, t, 0, 1, fade, c1, c2);
      double w = (Mine.sheet == 1 ? 0.055 : 0.042 - 0.014 * m.calm) * (1 + 0.12 * Math.sin(t * 9)) * (m.gone >= 0 ? 1 + m.gone * 0.1 : 1);
      Shade.ribbon(m.world, w, w, 0, 1);
      Shade.end();
      Shade.begin(Shade.DOT, t, 0, 1, fade, 0, 0);
      Shade.tint(c1, 0.8);
      Shade.board(m.world.get(0), 0.05);
      Shade.tint(c2, m.done ? 0.7 : 1);
      Shade.board(m.world.get(m.world.size() - 1), m.done ? 0.06 : 0.12);
      Shade.end();
   }
}
