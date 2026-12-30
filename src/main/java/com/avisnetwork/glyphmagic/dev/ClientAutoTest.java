package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.client.ClientSetup;
import com.avisnetwork.glyphmagic.client.DrawingController;
import com.avisnetwork.glyphmagic.client.GlyphKeys;
import com.avisnetwork.glyphmagic.client.TomeScreen;
import com.avisnetwork.glyphmagic.magic.MagicEngine;
import com.avisnetwork.glyphmagic.network.CastSpellMessage;
import com.avisnetwork.glyphmagic.platform.Platform;
import com.avisnetwork.glyphmagic.recognizer.GlyphTemplates;
import com.avisnetwork.glyphmagic.spell.Spell;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Joga sozinho e tira fotos (gradle runClient -Pautoteste). Nao vai para o .jar. */
@Mod.EventBusSubscriber(modid = "glyphmagic", value = Dist.CLIENT)
public final class ClientAutoTest {
   private static final boolean ON = "cliente".equals(System.getProperty("glyphmagic.autoteste"));
   private static final List<Step> STEPS = new ArrayList<>();
   private static int wait = 60;
   private static int menu;
   private static boolean planned;

   private ClientAutoTest() {
   }

   private static void step(int after, Runnable r) {
      STEPS.add(new Step(after, r));
   }

   private static void server(Runnable r) {
      Minecraft.getInstance().getSingleplayerServer().execute(r);
   }

   private static ServerPlayer me() {
      return Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0);
   }

   private static void shot(String name) {
      Minecraft mc = Minecraft.getInstance();
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
      GlyphMagic.LOGGER.info("FOTO {}", name);
   }

   private static void arena(EntityType<? extends Mob> type, int n) {
      com.avisnetwork.glyphmagic.client.FxRenderer.clear();
      server(() -> {
         ServerPlayer p = me();
         ServerLevel level = p.serverLevel();
         List<Entity> old = new ArrayList<>();
         level.getAllEntities().forEach(old::add);
         old.stream().filter(e -> !(e instanceof Player)).forEach(Entity::discard);
         MagicEngine.clear();
         p.removeAllEffects();
         p.connection.teleport(0.5, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0), 0.5, 0.0F, 8.0F);
         for (int i = 0; i < n; i++) {
            Mob m = type.create(level);
            double x = 0.5 + (i - (n - 1) / 2.0) * 2.2;
            m.moveTo(x, p.getY(), 9.5 + (i % 2) * 1.5, 180.0F, 0.0F);
            m.setPersistenceRequired();
            level.addFreshEntity(m);
         }
      });
   }

   private static void cast(Spell... s) {
      Vec3 look = Vec3.directionFromRotation(8.0F, 0.0F);
      Platform.get().sendToServer(new CastSpellMessage(s[0].ordinal(), s.length > 1 ? s[1].ordinal() : -1, s.length > 2 ? s[2].ordinal() : -1, 0.95F, look, Vec3.ZERO));
   }

   private static void scene(String name, int before, Spell... s) {
      step(25, () -> arena(EntityType.HUSK, 4));
      step(before, () -> cast(s));
      step(2, () -> shot(name));
   }

   @SuppressWarnings("unchecked")
   private static void draw(Spell s, double cx) {
      try {
         Field f = DrawingController.class.getDeclaredField("strokes");
         f.setAccessible(true);
         List<List<double[]>> strokes = (List<List<double[]>>)f.get(null);
         strokes.clear();
         for (double[] stroke : GlyphTemplates.GLYPHS.get(s.glyph()).get(0)) {
            List<double[]> l = new ArrayList<>();
            for (int i = 0; i + 1 < stroke.length; i += 2) {
               l.add(new double[]{cx + stroke[i] * 0.35, 0.3 + stroke[i + 1] * 0.35});
            }

            strokes.add(l);
         }
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }
   }

   private static void call(String method) {
      try {
         Method m = DrawingController.class.getDeclaredMethod(method);
         m.setAccessible(true);
         m.invoke(null);
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }
   }

   private static void page(int spread, String name) {
      step(6, () -> {
         try {
            Field f = TomeScreen.class.getDeclaredField("lastSpread");
            f.setAccessible(true);
            f.setInt(null, spread);
         } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
         }

         ClientSetup.openTome();
      });
      step(1, () -> shot(name));
   }

   private static void click(double u, double v) {
      Minecraft mc = Minecraft.getInstance();
      mc.screen.mouseClicked(mc.screen.width * u, mc.screen.height * v, 0);
      mc.screen.mouseReleased(mc.screen.width * u, mc.screen.height * v, 0);
   }

   @SuppressWarnings("unchecked")
   private static void plan() {
      step(80, () -> server(() -> {
         MinecraftServer s = Minecraft.getInstance().getSingleplayerServer();
         s.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s);
         s.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, s);
         me().setGameMode(GameType.CREATIVE);
         ServerLevel l = me().serverLevel();
         l.setDayTime(12600L);
         int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0) - 1;
         for (int x = -9; x <= 9; x++) {
            for (int z = 14; z <= 16; z++) {
               for (int h = 1; h <= 3 + Math.abs(x) % 3; h++) {
                  l.setBlockAndUpdate(new net.minecraft.core.BlockPos(x, y + h, z), (x + z + h) % 3 == 0 ? Blocks.STONE.defaultBlockState() : Blocks.DIRT.defaultBlockState());
               }
            }
         }
      }));
      scene("01_gravidade", 34, Spell.GRAVIDADE);
      scene("02_singularidade", 40, Spell.SINGULARIDADE);
      step(25, () -> arena(EntityType.HUSK, 3));
      step(5, () -> cast(Spell.PORTAL));
      step(12, () -> Platform.get().sendToServer(new CastSpellMessage(Spell.PORTAL.ordinal(), -1, -1, 0.95F, Vec3.directionFromRotation(18.0F, 38.0F), Vec3.ZERO)));
      step(2, () -> shot("03_portal"));
      scene("04_corte", 19, Spell.CORTE);
      scene("04b_corte", 22, Spell.CORTE);
      scene("05_tempo", 25, Spell.TEMPO);
      scene("06_punho", 11, Spell.PUNHO);
      scene("07_fio", 12, Spell.FIO);
      scene("08_espelho", 12, Spell.ESPELHO);
      scene("09_dominio", 25, Spell.DOMINIO);
      step(25, () -> arena(EntityType.HUSK, 0));
      step(5, () -> cast(Spell.ARMADILHA));
      step(12, () -> cast(Spell.PUNHO, Spell.TEMPO));
      step(2, () -> shot("10_armadilha"));
      step(25, () -> arena(EntityType.CREEPER, 3));
      step(30, () -> cast(Spell.POSSESSAO));
      step(2, () -> shot("11_possessao"));
      step(2, () -> {
         Player p = Minecraft.getInstance().player;
         GlyphMagic.LOGGER.info("AUTOTESTE {} possessao no jogo real: montado em {}", p.getVehicle() != null ? "ok" : "FALHOU", p.getVehicle());
      });
      step(5, () -> arena(EntityType.HUSK, 0));
      scene("12_combo_singularidade_tempo_punho", 30, Spell.SINGULARIDADE, Spell.TEMPO, Spell.PUNHO);
      scene("13_combo_punho_portal_corte", 26, Spell.PUNHO, Spell.PORTAL, Spell.CORTE);
      scene("14_combo_corte_gravidade_fio", 34, Spell.CORTE, Spell.GRAVIDADE, Spell.FIO);

      // O fluxo de desenhar e selar, com o reconhecedor de verdade.
      step(25, () -> arena(EntityType.HUSK, 4));
      step(12, () -> call("enter"));
      step(3, () -> draw(Spell.SINGULARIDADE, 0.75));
      step(2, () -> shot("20_desenho"));
      step(30, () -> call("seal"));
      step(2, () -> draw(Spell.CORTE, 0.75));
      step(12, () -> call("seal"));
      step(2, () -> draw(Spell.TEMPO, 0.75));
      step(2, () -> shot("21_selado"));
      step(14, () -> call("cast"));
      step(20, () -> shot("22_conjurado"));
      step(1, () -> {
         int n = 0;
         for (Spell s : Spell.values()) {
            try {
               call("enter");
               draw(s, 0.75);
               call("seal");
               Field f = DrawingController.class.getDeclaredField("sealed");
               f.setAccessible(true);
               List<Spell> l = (List<Spell>)f.get(null);
               if (l.size() == 1 && l.get(0) == s) {
                  n++;
               }

               call("reset");
            } catch (ReflectiveOperationException e) {
               throw new IllegalStateException(e);
            }
         }

         GlyphMagic.LOGGER.info("AUTOTESTE {} simbolos reconhecidos: {}/14, tecla de selar = {}", n == 14 ? "ok" : "FALHOU", n, GlyphKeys.SEAL.getTranslatedKeyMessage().getString());
      });
      page(0, "30_livro_inicio");
      page(1, "31_livro_indice");
      for (int i = 0; i < 7; i++) {
         page(2 + i, "32_livro_magias_" + (i + 1));
      }

      page(9, "33_livro_combinar_vazio");
      step(4, () -> click(0.30, 0.47));
      step(4, () -> click(0.30, 0.62));
      step(4, () -> click(0.30, 0.72));
      step(2, () -> shot("34_livro_combinar"));
      page(10, "35_livro_treino");
      page(11, "36_livro_suas");
      page(12, "37_livro_criar");
      page(13, "38_livro_ajustes");
      step(20, () -> Minecraft.getInstance().setScreen(null));
      step(1, () -> {
         GlyphMagic.LOGGER.info("AUTOTESTE cliente FIM erros={}", MagicEngine.errors());
         Minecraft.getInstance().stop();
      });
   }

   @SubscribeEvent
   public static void tick(TickEvent.ClientTickEvent e) {
      if (!ON || e.phase != TickEvent.Phase.END) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || mc.player == null) {
         Screen s = mc.screen;
         if (++menu % 100 == 0) {
            GlyphMagic.LOGGER.info("AUTOTESTE esperando em {}", s == null ? "nada" : s.getClass().getName());
            if (s != null && (s.getClass().getSimpleName().contains("Confirm") || s.getClass().getSimpleName().contains("Warning") || s.getClass().getSimpleName().contains("Accessibility"))) {
               for (GuiEventListener g : new ArrayList<>(s.children())) {
                  if (g instanceof AbstractButton b) {
                     GlyphMagic.LOGGER.info("AUTOTESTE aperto {}", b.getMessage().getString());
                     b.onPress();
                     break;
                  }
               }
            }
         }

         return;
      }

      if (!planned) {
         planned = true;
         plan();
      }

      if (wait-- > 0) {
         return;
      }

      if (!STEPS.isEmpty()) {
         Step s = STEPS.remove(0);
         wait = s.after;
         try {
            s.run.run();
         } catch (Exception x) {
            GlyphMagic.LOGGER.error("AUTOTESTE FALHOU com excecao", x);
         }
      }
   }

   private record Step(int after, Runnable run) {
   }
}
