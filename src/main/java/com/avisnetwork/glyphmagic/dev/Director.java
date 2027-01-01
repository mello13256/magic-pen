package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.client.Fxs;
import com.avisnetwork.glyphmagic.magic.Magic;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * Filma o trailer dentro do jogo. O relogio do Minecraft passa a ser nosso: cada quadro vale 1/30 de segundo,
 * demore o que demorar para desenhar. Liga com a variavel de ambiente TRAILER.
 */
@Mod.EventBusSubscriber(modid = "glyphmagic", value = Dist.CLIENT)
public final class Director {
   private static final String MODE = System.getenv("TRAILER");
   private static final boolean ON = MODE != null && "cliente".equals(System.getProperty("glyphmagic.autoteste"));
   static final double FPS = 30.0;

   /** O que a camera faz num quadro. */
   static final class Shot {
      Vec3 pos = Vec3.ZERO, look = new Vec3(0, 0, 1);
      double roll, fov = 70;
      /** Verdadeiro: olhos do proprio jogador. */
      boolean self;
   }

   interface Cam {
      void frame(double sec, Shot s);
   }

   static final class Clip {
      String name;
      int frames = 60, pre = 30;
      /** Verdadeiro: usa a altura de at como veio. */
      boolean fixed;
      /** Onde fica: centro no chao e para que lado e "frente". */
      BlockPos at;
      double heading;
      long time = 13000;
      boolean hud;
      Runnable setup = () -> {
      };
      final TreeMap<Integer, Runnable> cues = new TreeMap<>();
      Runnable each = () -> {
      };
      /** Mexe no terreno antes de a cena carregar (uma vez por lugar). */
      Runnable land = () -> {
      };
      Cam cam;
      net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim = net.minecraft.world.level.Level.OVERWORLD;
      int view = 10;
      /** Altura de onde se procura o chao para por alguem. */
      double base = 5;
      boolean armor, actor, mortal, rain;
      /** A cena so comeca quando isto for verdade (ou depois de um tempo). */
      java.util.function.BooleanSupplier ready = () -> true;

      /** Coordenadas da cena (direita, cima, frente) para o mundo. */
      Vec3 w(double x, double y, double z) {
         double a = Math.toRadians(this.heading), s = Math.sin(a), c = Math.cos(a);
         return new Vec3(this.at.getX() + 0.5 - z * s - x * c, this.at.getY() + y, this.at.getZ() + 0.5 + z * c - x * s);
      }

      float yaw() {
         return (float)this.heading;
      }

      Clip cue(double sec, Runnable r) {
         int f = (int)Math.round(sec * FPS);
         while (this.cues.containsKey(f)) {
            f++;
         }

         this.cues.put(f, r);
         return this;
      }
   }

   private static final List<Clip> CLIPS = new ArrayList<>();
   static final Map<String, BlockPos> PLACES = new HashMap<>();
   /** Para que lado as masmorras foram giradas. */
   static final Map<String, Float> YAW = new HashMap<>();
   private static int state, wait, frame, menu, loops, patience;
   private static Clip clip;
   private static final Shot SHOT = new Shot();
   private static Marker eye;
   private static volatile long clock;
   private static volatile long realFrom;
   private static volatile boolean real = true;
   private static Process ff;
   private static WritableByteChannel out;
   private static ByteBuffer buf;
   private static long began, clock0;
   private static int tick0;
   private static float stillYaw, stillPitch;

   private Director() {
   }

   static void server(Runnable r) {
      Minecraft.getInstance().getSingleplayerServer().execute(r);
   }

   /** Segundos desde o primeiro quadro da cena. */
   static double sec() {
      return state == 6 ? frame / FPS : 0;
   }

   static ServerPlayer me() {
      return Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0);
   }

   private static void log(String s) {
      GlyphMagic.LOGGER.info("TRAILER {}", s);
   }

   private static long now() {
      return real ? clock + (System.nanoTime() - realFrom) : clock;
   }

   private static void run(boolean r) {
      if (r != real) {
         if (r) {
            realFrom = System.nanoTime();
            real = true;
         } else {
            clock = now();
            real = false;
         }
      }
   }

   private static void begin() {
      clock = System.nanoTime();
      realFrom = clock;
      Util.timeSource = Director::now;
      MinecraftServer s = Minecraft.getInstance().getSingleplayerServer();
      s.execute(() -> {
         s.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s);
         s.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, s);
         s.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, s);
         s.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false, s);
         s.getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, s);
         me().setGameMode(GameType.CREATIVE);
         ServerLevel l = s.overworld();
         for (String n : List.of("fogo", "gelo", "raio", "vento", "terra", "luz", "sombra", "arcano", "torre", "cidadela")) {
            BlockPos p = com.avisnetwork.glyphmagic.story.Story.locate(l, l.getSharedSpawnPos(), n, 60);
            if (p != null) {
               PLACES.put(n, p);
               log("lugar " + n + " " + p.toShortString());
            }
         }

         Script6.places(l);
         PLACES.put("inicio", l.getSharedSpawnPos());
         Script.write(CLIPS, MODE);
         int parts = Integer.parseInt(System.getenv().getOrDefault("TRAILER_N", "1")), part = Integer.parseInt(System.getenv().getOrDefault("TRAILER_I", "0"));
         double all = 0, sum = 0;
         for (Clip c : CLIPS) {
            all += c.frames + 90;
         }

         for (Clip c : new ArrayList<>(CLIPS)) {
            if ((int)(sum / all * parts) != part) {
               CLIPS.remove(c);
            }

            sum += c.frames + 90;
         }

         log("cenas " + CLIPS.size());
         state = 1;
      });
      state = -1;
   }

   private static void place() {
      Minecraft mc = Minecraft.getInstance();
      mc.setScreen(null);
      Fxs.clear();
      mc.options.hideGui = true;
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      mc.setCameraEntity(mc.player);
      mc.noRender = true;
      run(true);
      Clip c = clip;
      server(() -> {
         ServerPlayer p = me();
         ServerLevel l = p.serverLevel();
         Magic.clear();
         p.removeAllEffects();
         p.stopRiding();
         p.setGameMode(c.actor ? GameType.CREATIVE : GameType.SPECTATOR);
         p.getAbilities().flying = true;
         p.onUpdateAbilities();
         com.avisnetwork.glyphmagic.world.PortalEntity.dismiss(p, true);
         Script6.dress(p, c.armor);
         l.getServer().overworld().setDayTime(c.time);
         l.getServer().overworld().setWeatherParameters(c.rain ? 0 : 99999, c.rain ? 99999 : 0, c.rain, c.rain);
         mc.options.renderDistance().set(c.view);
         l.getServer().getPlayerList().setViewDistance(c.view);
         p.teleportTo(l.getServer().getLevel(c.dim), c.at.getX() + 0.5, c.at.getY() + 1.0, c.at.getZ() + 0.5, c.yaw(), 0.0F);
      });
      began = System.nanoTime();
      wait = 10;
      state = 2;
   }

   /** Poe a cena em cima do chao de verdade: o altar (ou a mesa da torre) diz onde e o piso. */
   private static void ground(Clip c) {
      if (c.fixed) {
         return;
      }

      ServerLevel l = me().serverLevel();
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            for (int y = 200; y > 40; y--) {
               q.set(c.at.getX() + x, y, c.at.getZ() + z);
               boolean altar = l.getBlockState(q).is(com.avisnetwork.glyphmagic.world.Things.ALTAR.get()), table = l.getBlockState(q).is(net.minecraft.world.level.block.Blocks.ENCHANTING_TABLE);
               if (altar || table) {
                  c.at = new BlockPos(q.getX(), q.getY() - (altar ? 3 : 20), q.getZ());
                  log(c.name + " piso " + c.at.toShortString());
                  me().teleportTo(l, c.at.getX() + 0.5, c.at.getY() + 60.0, c.at.getZ() + 0.5, c.yaw(), 0.0F);
                  return;
               }
            }
         }
      }

      c.at = new BlockPos(c.at.getX(), l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.at.getX(), c.at.getZ()), c.at.getZ());
      me().teleportTo(l, c.at.getX() + 0.5, c.at.getY() + 60.0, c.at.getZ() + 0.5, c.yaw(), 0.0F);
   }

   private static boolean loaded() {
      Minecraft mc = Minecraft.getInstance();
      int r = mc.options.renderDistance().get() - 1, x = clip.at.getX() >> 4, z = clip.at.getZ() >> 4, n = 0, all = 0;
      for (int i = -r; i <= r; i++) {
         for (int k = -r; k <= r; k++) {
            if (i * i + k * k <= r * r) {
               all++;
               n += mc.level.getChunkSource().hasChunk(x + i, z + k) ? 1 : 0;
            }
         }
      }

      return n >= all * 0.98;
   }

   @SubscribeEvent
   public static void tick(TickEvent.ClientTickEvent e) {
      if (!ON || e.phase != TickEvent.Phase.END) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || mc.player == null) {
         Screen s = mc.screen;
         if (++menu % 100 == 0 && s != null && (s.getClass().getSimpleName().contains("Confirm") || s.getClass().getSimpleName().contains("Warning"))) {
            for (GuiEventListener g : new ArrayList<>(s.children())) {
               if (g instanceof AbstractButton b) {
                  b.onPress();
                  break;
               }
            }
         }

         return;
      }

      if (wait-- > 0) {
         return;
      }

      double took = (System.nanoTime() - began) / 1.0E9;
      switch (state) {
         case 0 -> {
            wait = 60;
            state = -2;
         }
         case -2 -> begin();
         case 1 -> {
            if (CLIPS.isEmpty()) {
               log("FIM erros=" + Magic.errors());
               state = -3;
               run(true);
               mc.stop();
               return;
            }

            clip = CLIPS.remove(0);
            place();
         }
         case 2 -> {
            if (mc.level.dimension() == clip.dim && loaded() || took > 420) {
               state = -1;
               Clip c = clip;
               server(() -> {
                  ground(c);
                  try {
                     c.land.run();
                  } catch (RuntimeException x) {
                     GlyphMagic.LOGGER.error("TRAILER erro no terreno", x);
                  }

                  state = 21;
               });
               log(clip.name + " mundo carregado em " + (int)took + "s");
            }
         }
         case 21 -> {
            {
               eye = new Marker(EntityType.MARKER, mc.level);
               mc.setScreen(null);
               state = 3;
               loops = 0;
               aim(0);
               mc.noRender = false;
               run(false);
            }
         }
         case 4 -> {
            // ensaio: a cena esta montada e o tempo corre sem gravar
            if (!clip.ready.getAsBoolean() && patience++ < 120) {
               wait = 10;
               return;
            }

            if (patience > 0) {
               log(clip.name + " esperou " + patience + " vezes");
            }

            mc.noRender = false;
            run(false);
            state = 5;
            loops = 0;
         }
         default -> {
         }
      }
   }

   @SubscribeEvent
   public static void sound(net.minecraftforge.client.event.sound.PlaySoundEvent e) {
      net.minecraft.client.resources.sounds.SoundInstance s = e.getOriginalSound();
      if (!ON || clip == null || state != 6 || s == null || s.getSource() == net.minecraft.sounds.SoundSource.MUSIC) {
         return;
      }

      try {
         Minecraft mc = Minecraft.getInstance();
         if (s.resolve(mc.getSoundManager()) == null || s.getSound() == null) {
            return;
         }

         Vec3 at = new Vec3(s.getX(), s.getY(), s.getZ()), ear = s.isRelative() ? Vec3.ZERO : SHOT.self ? mc.player.getEyePosition() : SHOT.pos, d = at.subtract(ear);
         double yaw = Math.toRadians(SHOT.self ? mc.player.getYRot() : stillYaw), side = -d.x * Math.cos(yaw) - d.z * Math.sin(yaw);
         log("SOM " + clip.name + " " + frame + " " + s.getSound().getPath() + " " + String.format(java.util.Locale.ROOT, "%.2f %.2f %.1f %.2f", s.getVolume(), s.getPitch(), d.length(), d.length() < 0.5 ? 0 : side / d.length()));
      } catch (RuntimeException x) {
         log("SOM falhou " + s.getLocation());
      }
   }

   private static void aim(double sec) {
      clip.cam.frame(sec, SHOT);
      Minecraft mc = Minecraft.getInstance();
      if (SHOT.self) {
         if (mc.getCameraEntity() != mc.player) {
            mc.setCameraEntity(mc.player);
         }

         return;
      }

      if (mc.getCameraEntity() != eye) {
         mc.setCameraEntity(eye);
      }

      mc.player.clearFire(); // sem labareda na frente da lente
      mc.player.setSharedFlagOnFire(false);
      if (!mc.options.getCameraType().isFirstPerson()) {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      }

      Vec3 d = SHOT.look.subtract(SHOT.pos);
      stillYaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
      stillPitch = (float)-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
      eye.setPos(SHOT.pos.x, SHOT.pos.y, SHOT.pos.z);
      eye.xo = eye.xOld = SHOT.pos.x;
      eye.yo = eye.yOld = SHOT.pos.y;
      eye.zo = eye.zOld = SHOT.pos.z;
      eye.setYRot(stillYaw);
      eye.setXRot(stillPitch);
      eye.yRotO = stillYaw;
      eye.xRotO = stillPitch;
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void draw(TickEvent.RenderTickEvent e) {
      if (!ON || clip == null || state < 3 || real) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      if (e.phase == TickEvent.Phase.START) {
         if (state == 6) {
            Runnable r = clip.cues.remove(frame);
            if (r != null) {
               try {
                  r.run();
               } catch (RuntimeException x) {
                  GlyphMagic.LOGGER.error("TRAILER erro na cena " + clip.name, x);
               }
            }

            clip.each.run();
            mc.getToasts().clear();
         }

         aim(state == 6 ? frame / FPS : 0);
         return;
      }

      switch (state) {
         case 3 -> { // tempo parado ate o terreno aparecer inteiro
            if (++loops > 12 && mc.levelRenderer.hasRenderedAllChunks() || loops > 400) {
               log(clip.name + " terreno pronto em " + loops + " quadros");
               server(() -> {
                  List<Entity> all = new ArrayList<>();
                  me().serverLevel().getAllEntities().forEach(all::add);
                  all.stream().filter(x -> !(x instanceof Player)).forEach(Entity::discard);
                  try {
                     clip.setup.run();
                  } catch (RuntimeException x) {
                     GlyphMagic.LOGGER.error("TRAILER erro na montagem", x);
                  }
               });
               mc.noRender = true;
               run(true);
               wait = clip.pre;
               patience = 0;
               state = 4;
            }
         }
         case 5 -> {
            if (++loops > 4) {
               open(mc);
               frame = 0;
               began = System.nanoTime();
               clock0 = clock;
               tick0 = mc.getSingleplayerServer().getTickCount();
               mc.options.hideGui = !clip.hud;
               state = 6;
            }
         }
         case 6 -> {
            if (frame >= 0) {
               grab(mc);
            }

            if (++frame >= clip.frames) {
               close();
               log(clip.name + " gravada: " + clip.frames + " quadros em " + (System.nanoTime() - began) / 1000000000L + "s");
               clip.cues.clear();
               mc.options.hideGui = true;
               run(true);
               state = 1;
               return;
            }

            clock = clock0 + (long)(frame * 1.0E9 / FPS);
            int want = tick0 + (int)((clock - clock0) / 50000000L) - 1;
            for (int i = 0; i < 1500 && mc.getSingleplayerServer().getTickCount() < want; i++) {
               nap(1);
            }

            nap(3);
         }
         default -> {
         }
      }
   }

   private static void nap(int ms) {
      try {
         Thread.sleep(ms);
      } catch (InterruptedException x) {
         Thread.currentThread().interrupt();
      }
   }

   private static void open(Minecraft mc) {
      RenderTarget t = mc.getMainRenderTarget();
      buf = BufferUtils.createByteBuffer(t.width * t.height * 3);
      File dir = new File(mc.gameDirectory, "trailer");
      dir.mkdirs();
      List<String> cmd = new ArrayList<>(List.of("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", t.width + "x" + t.height, "-r", "30", "-i", "-", "-vf", "vflip"));
      if (clip.frames == 1) {
         cmd.addAll(List.of("-frames:v", "1", "-q:v", "3", clip.name + ".jpg"));
      } else {
         cmd.addAll(List.of("-c:v", "libx264", "-preset", "fast", "-crf", System.getenv().getOrDefault("TRAILER_CRF", "17"), "-pix_fmt", "yuv420p", clip.name + ".mp4"));
      }

      try {
         ff = new ProcessBuilder(cmd).directory(dir).redirectError(new File(dir, "ffmpeg.log")).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
         out = Channels.newChannel(ff.getOutputStream());
      } catch (java.io.IOException x) {
         throw new IllegalStateException(x);
      }
   }

   private static void grab(Minecraft mc) {
      RenderSystem.bindTexture(mc.getMainRenderTarget().getColorTextureId());
      GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
      buf.clear();
      GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, buf);
      RenderSystem.bindTexture(0);
      try {
         while (buf.hasRemaining()) {
            out.write(buf);
         }
      } catch (java.io.IOException x) {
         GlyphMagic.LOGGER.error("TRAILER ffmpeg parou", x);
      }
   }

   private static void close() {
      try {
         out.close();
         ff.waitFor();
      } catch (Exception x) {
         GlyphMagic.LOGGER.error("TRAILER nao fechou o video", x);
      }
   }

   @SubscribeEvent
   public static void roll(ViewportEvent.ComputeCameraAngles e) {
      if (ON && clip != null && state >= 3 && !SHOT.self) {
         e.setRoll(e.getRoll() + (float)SHOT.roll);
      }
   }

   @SubscribeEvent
   public static void fov(ViewportEvent.ComputeFov e) {
      if (ON && clip != null && state >= 3) {
         e.setFOV(SHOT.fov);
      }
   }
}
