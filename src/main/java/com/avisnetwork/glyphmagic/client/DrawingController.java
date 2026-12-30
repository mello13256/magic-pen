package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.client.GlyphKeys.Input;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.custom.CustomSpell;
import com.avisnetwork.glyphmagic.magic.Formula;
import com.avisnetwork.glyphmagic.network.CastSpellMessage;
import com.avisnetwork.glyphmagic.platform.Platform;
import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer;
import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer.Point;
import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer.Result;
import com.avisnetwork.glyphmagic.spell.Sounds;
import com.avisnetwork.glyphmagic.spell.Spell;
import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public final class DrawingController {
   private static final double DETACH_SECONDS = 0.22;
   private static final double RETURN_SECONDS = 0.2;
   private static final double MIN_POINT_SPACING = 0.0035;
   private static final double OFFSCREEN_U = 0.82;
   private static final double OFFSCREEN_Y = 1.3;
   static DrawingController.Mode mode = DrawingController.Mode.IDLE;
   static long modeStartNanos;
   private static long lastFrameNanos;
   static double cursorX;
   static double cursorY;
   static double handX;
   static double handY;
   static double velX;
   static double velY;
   private static double returnFromX;
   private static double returnFromY;
   private static double lastMouseX;
   private static double lastMouseY;
   private static boolean mouseValid;
   private static float lockedYaw;
   private static float lockedPitch;
   private static CameraType savedCamera;
   static final List<List<double[]>> strokes = new ArrayList();
   private static List<double[]> currentStroke;
   /** Glifos ja selados: o primeiro e a base, os outros sao infusoes. */
   static final List<Spell> sealed = new ArrayList<>();
   private static float sealedScore;
   static final List<DrawingController.FadingGlyph> fading = new ArrayList();
   static Component flashText;
   static int flashColor;
   static boolean flashSmall;
   static long flashStartNanos;
   private static float worldM00 = 1.0F;
   private static float worldM11 = 1.4281F;

   private DrawingController() {
   }

   public static PointCloudRecognizer recognizer() {
      return CustomSpellsClient.recognizer();
   }

   public static DrawingController.Mode mode() {
      return mode;
   }

   public static boolean handDetached() {
      return mode != DrawingController.Mode.IDLE;
   }

   public static double aspect() {
      Window w = Minecraft.getInstance().getWindow();
      return w.getScreenHeight() == 0 ? 1.7777778F : (double)w.getScreenWidth() / w.getScreenHeight();
   }

   static double secondsInMode() {
      return (System.nanoTime() - modeStartNanos) / 1.0E9;
   }

   static void enter() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && ClientCompat.screen(mc) == null && !player.isSpectator() && player.isAlive()) {
         mode = DrawingController.Mode.DRAWING;
         modeStartNanos = System.nanoTime();
         lockedYaw = player.getYRot();
         lockedPitch = player.getXRot();
         savedCamera = mc.options.getCameraType();
         if (!savedCamera.isFirstPerson()) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         strokes.clear();
         clearSeals();
         currentStroke = null;
         double aspect = aspect();
         cursorX = aspect * 0.5;
         cursorY = 0.52;
         handX = aspect * 0.82;
         handY = 1.3;
         velY = 0.0;
         velX = 0.0;
         mouseValid = false;
         mc.options.keyAttack.setDown(false);
         mc.options.keyUse.setDown(false);
         if (player.isUsingItem() && mc.gameMode != null) {
            mc.gameMode.releaseUsingItem(player);
         }

         if (mc.gameMode != null) {
            mc.gameMode.stopDestroyBlock();
         }

         drainClicks();
         playUi(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.6F, 0.35F);
      }
   }

   private static void clearSeals() {
      sealed.clear();
      sealedScore = 0.0F;
   }

   private static void leave() {
      if (mode == DrawingController.Mode.DRAWING) {
         mode = DrawingController.Mode.RETURNING;
         modeStartNanos = System.nanoTime();
         returnFromX = handX;
         returnFromY = handY;
         strokes.clear();
         clearSeals();
         currentStroke = null;
      }
   }

   private static void cancel() {
      if (mode == DrawingController.Mode.DRAWING) {
         if (!strokes.isEmpty()) {
            fading.add(new DrawingController.FadingGlyph(copyStrokes(), 8952234, true, System.nanoTime()));
         }

         leave();
         playUi(Sounds.AMETHYST_HIT, 0.7F, 0.5F);
      }
   }

   private static void finishReturn() {
      mode = DrawingController.Mode.IDLE;
      Minecraft mc = Minecraft.getInstance();
      if (savedCamera != null && mc.options.getCameraType() != savedCamera) {
         mc.options.setCameraType(savedCamera);
      }

      savedCamera = null;
      ClientCompat.itemUsed(mc, InteractionHand.MAIN_HAND);
      ClientCompat.itemUsed(mc, InteractionHand.OFF_HAND);
      playUi(Sounds.ARMOR_EQUIP_LEATHER, 1.4F, 0.4F);
   }

   private static void reset() {
      if (mode != DrawingController.Mode.IDLE && savedCamera != null) {
         Minecraft.getInstance().options.setCameraType(savedCamera);
      }

      mode = DrawingController.Mode.IDLE;
      savedCamera = null;
      strokes.clear();
      clearSeals();
      currentStroke = null;
      fading.clear();
      flashText = null;
   }

   private static Result recognizeStrokes() {
      List<Point> pts = new ArrayList<>();
      for (int s = 0; s < strokes.size(); s++) {
         for (double[] p : strokes.get(s)) {
            pts.add(new Point(p[0], p[1], s));
         }
      }

      return recognizer().recognize(pts);
   }

   private static void debug(Result result, String outcome) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (GlyphConfig.debugRecognition() && player != null) {
         ClientCompat.chat(
            player,
            Mc.lit(
                  String.format(
                     "[Glyph Magic] glyph=%s score=%.3f (runner-up %.3f, threshold %.2f) -> %s",
                     result.name(),
                     result.score(),
                     result.secondScore(),
                     GlyphConfig.recognitionThreshold(),
                     outcome
                  )
               )
               .withStyle(ChatFormatting.GRAY)
         );
      }
   }

   private static void flash(Component text, int color, boolean small) {
      flashText = text;
      flashColor = color;
      flashSmall = small;
      flashStartNanos = System.nanoTime();
   }

   private static void flashFizzle(Result result) {
      flash(
         result.name() == null
            ? Mc.tr("message.glyphmagic.fizzle")
            : Mc.tr("message.glyphmagic.fizzle_closest", CustomSpellsClient.glyphTitle(result.name()), Math.round(result.score() * 100.0)),
         11842740,
         true
      );
   }

   /** O feitico montado ate agora, com mais uma magia no fim (ou nulo se nao ha nada). */
   static Formula preview(Spell next) {
      List<Spell> all = new ArrayList<>(sealed);
      if (next != null) {
         all.add(next);
      }

      return all.isEmpty() ? null : Formula.of(all);
   }

   /** Guarda o glifo desenhado como parte do feitico e limpa a tela para o proximo. */
   private static void seal() {
      if (mode != DrawingController.Mode.DRAWING || totalLength() < 0.03) {
         return;
      }

      long now = System.nanoTime();
      Result result = recognizeStrokes();
      Spell spell = Spell.byGlyph(result.name());
      Component problem = null;
      if (spell != null && result.score() >= GlyphConfig.recognitionThreshold()) {
         if (sealed.contains(spell)) {
            problem = Mc.tr("message.glyphmagic.combo_repeat", spell.displayName());
         } else if (sealed.size() >= Formula.MAX) {
            problem = Mc.tr("message.glyphmagic.combo_full");
         }
      } else if (CustomSpellsClient.byGlyph(result.name()) != null) {
         problem = Mc.tr("message.glyphmagic.combo_custom");
      } else {
         spell = null;
      }

      debug(result, spell != null && problem == null ? "seal " + spell.id() : "no seal");
      if (spell != null && problem == null) {
         sealed.add(spell);
         sealedScore += (float)result.score();
         fading.add(new DrawingController.FadingGlyph(copyStrokes(), spell.color(), false, now));
         flash(preview(null).displayName(), preview(null).color(), sealed.size() > 1);
         playUi(Sounds.CHIME, 0.7F + 0.25F * sealed.size(), 1.0F);
         playUi(Sounds.AMETHYST_CLUSTER_PLACE, 1.2F, 0.7F);
      } else {
         fading.add(new DrawingController.FadingGlyph(copyStrokes(), 7829367, true, now));
         if (problem != null) {
            flash(problem, 11842740, true);
         } else {
            flashFizzle(result);
         }

         playUi(Sounds.AMETHYST_HIT, 0.6F, 0.6F);
      }

      strokes.clear();
      currentStroke = null;
   }

   private static void cast() {
      if (mode != DrawingController.Mode.DRAWING || Minecraft.getInstance().player == null) {
         return;
      }

      boolean drawn = totalLength() >= 0.03;
      if (!drawn && sealed.isEmpty()) {
         return;
      }

      Vec3 look = Vec3.directionFromRotation(lockedPitch, lockedYaw);
      Vec3 hand = handWorldOffset();
      float score = sealedScore;
      int parts = sealed.size();
      Formula formula = preview(null);
      if (drawn) {
         Result result = recognizeStrokes();
         Spell spell = Spell.byGlyph(result.name());
         CustomSpell custom = CustomSpellsClient.byGlyph(result.name());
         int customIndex = custom == null ? -1 : CustomSpellsClient.indexOf(custom.id);
         boolean clear = result.score() >= GlyphConfig.recognitionThreshold();
         if (clear && customIndex >= 0 && sealed.isEmpty()) {
            debug(result, "custom " + custom.name);
            Platform.get().sendToServer(new CastSpellMessage(CastSpellMessage.CUSTOM_BASE + customIndex, -1, -1, (float)result.score(), look, hand));
            success(Mc.lit(custom.name), custom.color, false);
            return;
         }

         // Um feitico combinado nao se perde por um traco ruim: a tela so limpa para tentar de novo.
         boolean usable = clear && spell != null && !sealed.contains(spell) && sealed.size() < Formula.MAX;
         debug(result, usable ? spell.id() : "fizzle");
         if (!usable && !sealed.isEmpty()) {
            seal();
            return;
         }

         if (!usable) {
            Platform.get().sendToServer(new CastSpellMessage(CastSpellMessage.FIZZLE, -1, -1, 0.0F, look, hand));
            fading.add(new DrawingController.FadingGlyph(copyStrokes(), 7829367, true, System.nanoTime()));
            flashFizzle(result);
            leave();
            return;
         }

         formula = preview(spell);
         score += (float)result.score();
         parts++;
      }

      List<Spell> all = formula.all();
      Platform.get()
         .sendToServer(
            new CastSpellMessage(
               all.get(0).ordinal(), all.size() > 1 ? all.get(1).ordinal() : -1, all.size() > 2 ? all.get(2).ordinal() : -1, score / parts, look, hand
            )
         );
      success(formula.displayName(), formula.color(), all.size() > 1);
   }

   private static void success(Component name, int color, boolean small) {
      fading.add(new DrawingController.FadingGlyph(copyStrokes(), color, false, System.nanoTime()));
      flash(name, color, small);
      playUi(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.5F, 0.55F);
      playUi(Sounds.CHIME, 1.0F, 1.0F);
      leave();
   }

   private static double totalLength() {
      double len = 0.0;

      for (List<double[]> s : strokes) {
         for (int i = 1; i < s.size(); i++) {
            len += Math.hypot(((double[])s.get(i))[0] - ((double[])s.get(i - 1))[0], ((double[])s.get(i))[1] - ((double[])s.get(i - 1))[1]);
         }
      }

      return len;
   }

   private static List<List<double[]>> copyStrokes() {
      List<List<double[]>> copy = new ArrayList();

      for (List<double[]> s : strokes) {
         copy.add(new ArrayList(s));
      }

      return copy;
   }

   private static Vec3 handWorldOffset() {
      Camera cam = ClientCompat.camera(Minecraft.getInstance());
      double ndcX = handX / aspect() * 2.0 - 1.0;
      double ndcY = 1.0 - handY * 2.0;
      double vx = ndcX / worldM00;
      double vy = ndcY / worldM11;
      double vz = -1.0;
      double vl = Math.sqrt(vx * vx + vy * vy + vz * vz) / 0.9;
      vx /= vl;
      vy /= vl;
      vz /= vl;
      Vec3 fwd = ClientCompat.lookVector(cam);
      Vec3 up = ClientCompat.upVector(cam);
      Vec3 left = ClientCompat.leftVector(cam);
      return new Vec3(
         -left.x * vx + up.x * vy - fwd.x * vz,
         -left.y * vx + up.y * vy - fwd.y * vz,
         -left.z * vx + up.z * vy - fwd.z * vz
      );
   }

   public static void onClientTickEnd() {
      CustomAudio.tick();
      Minecraft mc = Minecraft.getInstance();
      Input in = GlyphKeys.input;

      while (in.consumeSpellbook()) {
         if (mode == DrawingController.Mode.DRAWING) {
            cancel();
         }

         if (ClientCompat.screen(mc) == null && mc.player != null) {
            ClientSetup.openTome();
         }
      }

      while (in.consumeDetach()) {
         if (mode == DrawingController.Mode.DRAWING) {
            cancel();
         } else if (mode == DrawingController.Mode.IDLE) {
            enter();
         }
      }

      if (mode == DrawingController.Mode.DRAWING) {
         LocalPlayer player = mc.player;
         if (player == null || !player.isAlive() || player.isSpectator()) {
            cancel();
            return;
         }

         if (!mc.options.getCameraType().isFirstPerson()) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         while (in.consumeSeal()) {
            seal();
         }

         while (in.consumeCast()) {
            cast();
         }

         while (in.consumeDraw()) {
         }
      } else {
         drainClicks();
      }
   }

   private static void drainClicks() {
      Input in = GlyphKeys.input;

      while (in.consumeDraw()) {
      }

      while (in.consumeCast()) {
      }

      while (in.consumeSeal()) {
      }
   }

   public static void onRenderFrameStart() {
      long now = System.nanoTime();
      double dt = lastFrameNanos == 0L ? 0.0 : Math.min(0.1, (now - lastFrameNanos) / 1.0E9);
      lastFrameNanos = now;
      double fadeSeconds = GlyphConfig.trailFadeSeconds();
      long nowF = now;
      fading.removeIf(f -> (nowF - f.startNanos()) / 1.0E9 > fadeSeconds);
      Minecraft mc = Minecraft.getInstance();
      if (mode == DrawingController.Mode.DRAWING) {
         frameDrawing(mc, dt);
      } else if (mode == DrawingController.Mode.RETURNING) {
         double t = secondsInMode() / 0.2;
         if (t >= 1.0) {
            finishReturn();
         } else {
            double e = t * t;
            double aspect = aspect();
            double nx = returnFromX + (aspect * 0.82 - returnFromX) * e;
            double ny = returnFromY + (1.3 - returnFromY) * e;
            if (dt > 0.0) {
               velX = (nx - handX) / dt;
               velY = (ny - handY) / dt;
            }

            handX = nx;
            handY = ny;
         }
      }

      HandEffects.update(dt);
   }

   private static void frameDrawing(Minecraft mc, double dt) {
      LocalPlayer player = mc.player;
      if (player != null) {
         player.setYRot(lockedYaw);
         player.setXRot(lockedPitch);
         player.yRotO = lockedYaw;
         player.xRotO = lockedPitch;
         double mx = mc.mouseHandler.xpos();
         double my = mc.mouseHandler.ypos();
         if (mc.mouseHandler.isMouseGrabbed() && ClientCompat.screen(mc) == null && mouseValid) {
            Window w = mc.getWindow();
            double h = Math.max(1, w.getScreenHeight());
            double sens = (0.4 + ClientCompat.mouseSensitivity(mc) * 1.2) * GlyphConfig.handSensitivity();
            cursorX = cursorX + (mx - lastMouseX) / h * sens;
            cursorY = cursorY + (my - lastMouseY) / h * sens;
            double aspect = aspect();
            cursorX = Math.max(0.02, Math.min(aspect - 0.02, cursorX));
            cursorY = Math.max(0.03, Math.min(0.97, cursorY));
         }

         lastMouseX = mx;
         lastMouseY = my;
         mouseValid = mc.mouseHandler.isMouseGrabbed() && ClientCompat.screen(mc) == null;
         if (dt > 0.0) {
            double tau = secondsInMode() < 0.22 ? 0.07 : 0.022;
            double a = 1.0 - Math.exp(-dt / tau);
            double nx = handX + (cursorX - handX) * a;
            double ny = handY + (cursorY - handY) * a;
            double vx = (nx - handX) / dt;
            double vy = (ny - handY) / dt;
            double va = 1.0 - Math.exp(-dt / 0.08);
            velX = velX + (vx - velX) * va;
            velY = velY + (vy - velY) * va;
            handX = nx;
            handY = ny;
         }

         boolean detached = secondsInMode() >= 0.176F;
         if (!GlyphKeys.input.drawDown() || !detached || ClientCompat.screen(mc) != null) {
            currentStroke = null;
         } else if (currentStroke == null) {
            currentStroke = new ArrayList();
            strokes.add(currentStroke);
            currentStroke.add(new double[]{handX, handY});
         } else {
            double[] last = (double[])currentStroke.get(currentStroke.size() - 1);
            if (Math.hypot(handX - last[0], handY - last[1]) >= 0.0035) {
               currentStroke.add(new double[]{handX, handY});
            }
         }
      }
   }

   public static void onWorldProjection(float m00, float m11) {
      worldM00 = m00;
      worldM11 = m11;
   }

   public static boolean blocksInteraction() {
      return mode != DrawingController.Mode.IDLE;
   }

   public static boolean blocksScroll() {
      return mode == DrawingController.Mode.DRAWING && ClientCompat.screen(Minecraft.getInstance()) == null;
   }

   public static boolean onScreenOpening(Screen screen) {
      if (mode == DrawingController.Mode.DRAWING && screen != null) {
         boolean block = screen instanceof PauseScreen;
         cancel();
         return block;
      } else {
         return false;
      }
   }

   public static void onLogout() {
      reset();
      CustomSpellsClient.onLogout();
      ShieldBubbleRenderer.clear();
      FxRenderer.clear();
   }

   private static void playUi(Object sound, float pitch, float volume) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Sounds.v(sound), pitch, volume));
   }

   public static final class FadingGlyph {
      private final List<List<double[]>> strokes;
      private final int color;
      private final boolean fizzle;
      private final long startNanos;

      public FadingGlyph(List<List<double[]>> strokes, int color, boolean fizzle, long startNanos) {
         this.strokes = strokes;
         this.color = color;
         this.fizzle = fizzle;
         this.startNanos = startNanos;
      }

      public List<List<double[]>> strokes() {
         return this.strokes;
      }

      public int color() {
         return this.color;
      }

      public boolean fizzle() {
         return this.fizzle;
      }

      public long startNanos() {
         return this.startNanos;
      }
   }

   public enum Mode {
      IDLE,
      DRAWING,
      RETURNING;
   }
}
