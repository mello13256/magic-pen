package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.client.Fxs;
import com.avisnetwork.glyphmagic.client.Probe;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Magic;
import com.avisnetwork.glyphmagic.world.OrbItem;
import com.avisnetwork.glyphmagic.world.PortalEntity;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Joga sozinho e tira fotos (gradle runClient -Pautoteste). Nao vai para o .jar. */
@Mod.EventBusSubscriber(modid = "glyphmagic", value = Dist.CLIENT)
public final class ClientAutoTest {
   private static final boolean ON = "cliente".equals(System.getProperty("glyphmagic.autoteste")) && System.getenv("TRAILER") == null;
   private static final List<Step> STEPS = new ArrayList<>();
   private static int wait = 60, menu;
   private static boolean planned;
   private static double floor;

   private record Step(int after, Runnable run) {
   }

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
      step(1, () -> {
         Minecraft mc = Minecraft.getInstance();
         if (net.minecraftforge.fml.ModList.get().isLoaded("vulkanmod")) { // la a foto so sai por fora, da tela mesmo
            try {
               new java.io.File(mc.gameDirectory, "screenshots").mkdirs();
               new ProcessBuilder("import", "-window", "root", new java.io.File(mc.gameDirectory, "screenshots/" + name + ".png").getAbsolutePath()).start().waitFor();
            } catch (java.io.IOException | InterruptedException e) {
               throw new IllegalStateException(e);
            }
         } else {
            Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {
            });
         }

         GlyphMagic.LOGGER.info("FOTO {} fps={} efeitos={}", name, mc.getFps(), Fxs.count());
      });
   }

   private static void arena(EntityType<? extends Mob> type, int n, float pitch) {
      Fxs.clear();
      server(() -> {
         ServerPlayer p = me();
         ServerLevel level = p.serverLevel();
         Magic.clear();
         com.avisnetwork.glyphmagic.story.Siege.clear();
         List<Entity> old = new ArrayList<>();
         level.getAllEntities().forEach(old::add);
         old.stream().filter(e -> !(e instanceof Player)).forEach(Entity::discard);
         p.removeAllEffects();
         if (p.level() != p.server.overworld()) {
            p.teleportTo(p.server.overworld(), 0.5, floor, 0.5, 0.0F, pitch);
            level = p.serverLevel();
         }

         p.connection.teleport(0.5, floor, 0.5, 0.0F, pitch);
         for (int i = 0; i < n; i++) {
            Mob m = type.create(level);
            m.moveTo(0.5 + (i - (n - 1) / 2.0) * 2.2, floor, 9.5 + (i % 2) * 1.5, 180.0F, 0.0F);
            m.setPersistenceRequired();
            m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200.0);
            m.setHealth(200.0F);
            m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0.02);
            level.addFreshEntity(m);
         }
      });
   }

   private static void cast(String id) {
      server(() -> {
         ServerPlayer p = me();
         Cast c = new Cast(p, Formula.of(id), p.getLookAngle(), 1.0);
         c.strokes = List.of(new Vec3[]{new Vec3(-0.3, 0.25, 1), new Vec3(0.3, -0.2, 1)}, new Vec3[]{new Vec3(0.3, 0.25, 1), new Vec3(-0.3, -0.2, 1)}, new Vec3[]{new Vec3(0, 0.3, 1), new Vec3(0, -0.3, 1)});
         Magic.cast(c);
      });
   }

   /** Prepara, conjura e fotografa nos instantes pedidos. */
   private static void scene(String id, int... at) {
      Formula f = Formula.of(id);
      boolean high = List.of("FFF", "RRR", "LLL", "AAA", "FA", "LA", "RR").contains(f.form);
      step(8, () -> arena(EntityType.HUSK, 4, 6.0F));
      int last = 0;
      for (int i = 0; i < at.length; i++) {
         int gap = at[i] - last;
         boolean first = i == 0;
         step(Math.max(1, gap), () -> {
            if (first) {
               cast(id);
               if (high) {
                  server(() -> me().connection.teleport(0.5, floor, -5.5, 0.0F, -20.0F));
               }
            }
         });
         shot("m_" + String.format("%03d", Formula.all().indexOf(f)) + "_" + id + (at.length > 1 ? "_" + (i + 1) : ""));
         last = at[i] + 1;
      }
   }

   private static void long_() {
      Shots.magic(ClientAutoTest::scene);
      // dragao de longe, arsenal por tras
      step(8, () -> arena(EntityType.HUSK, 4, 6.0F));
      for (String d : List.of("FF", "FFG", "FFS")) {
         step(8, () -> arena(EntityType.HUSK, 4, 6.0F));
         step(17, () -> server(() -> {
            me().connection.teleport(0.5, floor, -20.0, 0.0F, 0.0F);
            me().server.execute(() -> cast(Formula.all().stream().filter(f -> f.id.equals(d)).findFirst().get().id));
            me().server.execute(() -> me().connection.teleport(-9.0, floor + 2, -8.0, -75.0F, 6.0F));
         }));
         shot("n_dragao_" + d);
      }

      step(12, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
      step(10, () -> arena(EntityType.HUSK, 4, 10.0F));
      step(14, () -> cast("GA"));
      shot("n_arsenal");
      step(4, () -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
      // as 112 com carga, uma foto de cada
      for (Formula f : Formula.all()) {
         if (f.infusion != null && f.level() == 3) {
            int t = Shots.moment(f.form);
            step(7, () -> arena(EntityType.HUSK, 4, 6.0F));
            step(Math.max(1, t), () -> {
               cast(f.id);
               if (Shots.high(f.form)) {
                  server(() -> me().connection.teleport(0.5, floor, -5.5, 0.0F, -20.0F));
               }
            });
            shot("x_" + String.format("%03d", Formula.all().indexOf(f)) + "_" + f.id);
         }
      }

      // laco
      step(8, () -> arena(EntityType.PIG, 1, 4.0F));
      step(14, () -> cast("A"));
      step(10, () -> server(() -> me().connection.teleport(0.5, floor, 0.5, 25.0F, -18.0F)));
      shot("n_laco");
      // terceira pessoa: asas, espelho, tempestade
      for (String id : List.of("VL", "GL", "RV", "VT")) {
         step(8, () -> {
            arena(EntityType.HUSK, 2, 12.0F);
            Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         step(26, () -> cast(Formula.all().stream().filter(f -> f.form.equals(id) && f.infusion == null).findFirst().get().id));
         shot("n_terceira_" + id);
      }

      step(5, () -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
      // portal para o nether e portal perto
      step(8, () -> arena(EntityType.HUSK, 0, 4.0F));
      step(230, () -> server(() -> PortalEntity.open(me(), PortalEntity.place("Nether", Level.NETHER, new Vec3(20.5, 70, 20.5), 0.0F))));
      shot("p_portal_nether");
      step(8, () -> arena(EntityType.HUSK, 0, 4.0F));
      step(70, () -> server(() -> PortalEntity.open(me(), PortalEntity.place("Muro", Level.OVERWORLD, new Vec3(0.5, floor, 13.5), 0.0F))));
      shot("p_portal_perto");
      step(6, () -> server(() -> me().connection.teleport(-2.2, floor, 1.0, -38.0F, 4.0F)));
      shot("p_portal_de_lado");
      // desenho a mao livre com o reconhecedor de verdade
      step(8, () -> arena(EntityType.HUSK, 3, 0.0F));
      step(2, () -> Probe.draw("S"));
      step(2, () -> Probe.draw("A"));
      shot("d_desenho");
      step(1, () -> GlyphMagic.LOGGER.info("AUTOTESTE {} desenho", Probe.accuracy()));
      step(3, Probe::stop);
      // itens
      step(8, () -> {
         arena(EntityType.HUSK, 0, 4.0F);
         server(() -> {
            ServerPlayer p = me();
            String[] ids = {"F", "G", "R", "S", "SA", "FFF", "LA", "A"};
            p.getInventory().setItem(0, new ItemStack(Things.TOME.get()));
            for (int i = 0; i < 8; i++) {
               ItemStack s = OrbItem.of(ids[i]);
               p.getInventory().setItem(i + 1, s);
            }

            p.getInventory().selected = 0;
         });
      });
      step(20, () -> Minecraft.getInstance().player.getInventory().selected = 0);
      shot("i_tomo_na_mao");
      step(12, () -> Minecraft.getInstance().player.getInventory().selected = 5);
      shot("i_esfera_na_mao");
      // santuarios e guardioes
      for (int i = 0; i < 9; i++) {
         int k = i;
         step(6, () -> arena(EntityType.HUSK, 0, 4.0F));
         step(60, () -> server(() -> {
            net.minecraft.core.BlockPos at = com.avisnetwork.glyphmagic.story.Story.build(me().serverLevel(), new net.minecraft.core.BlockPos(60 * (k % 3) + 60, 0, 60 * (k / 3) - 60), k, 0, 0);
            double d = k == 8 ? 34 : 20;
            me().connection.teleport(at.getX() + d * 0.8, at.getY() + (k == 8 ? 12 : 7), at.getZ() - d * 0.75, 47.0F, k == 8 ? 14.0F : 9.0F);
            me().getAbilities().flying = true;
            me().onUpdateAbilities();
         }));
         shot("s_santuario_" + k);
         step(34, () -> server(() -> {
            ServerPlayer p = me();
            net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.betweenClosedStream(p.blockPosition().offset(-40, -24, -40), p.blockPosition().offset(40, 6, 40)).filter(q -> p.level().getBlockState(q).is(Things.ALTAR.get()) && p.level().getBlockState(q).getValue(com.avisnetwork.glyphmagic.world.AltarBlock.RUNE) == k).findFirst().map(net.minecraft.core.BlockPos::immutable).orElseThrow();
            com.avisnetwork.glyphmagic.story.Story.altar(p, at, k);
            p.connection.teleport(at.getX() + 4.6, at.getY() + 0.5, at.getZ() - 4.6, 45.0F, -14.0F);
         }));
         step(16, Fxs::clear);
         shot("s_guardiao_" + k);
      }

      // luta de verdade, em sobrevivencia
      step(6, () -> arena(EntityType.HUSK, 0, 4.0F));
      step(70, () -> server(() -> {
         ServerPlayer p = me();
         net.minecraft.core.BlockPos at = com.avisnetwork.glyphmagic.story.Story.build(p.serverLevel(), new net.minecraft.core.BlockPos(-90, 0, 0), 8, 0, 0);
         p.setGameMode(GameType.SURVIVAL);
         p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400.0);
         p.setHealth(400.0F);
         p.connection.teleport(at.getX() + 0.5, at.getY() - 1.0, at.getZ() - 11.5, 0.0F, -6.0F);
         com.avisnetwork.glyphmagic.story.Story.altar(p, at, 8);
      }));
      for (int i = 0; i < 6; i++) {
         step(1, () -> server(ClientAutoTest::face));
         step(4, () -> {
         });
         shot("s_luta_" + i);
         step(55, () -> server(ClientAutoTest::face));
      }

      step(1, () -> server(() -> {
         GlyphMagic.LOGGER.info("AUTOTESTE {} luta: vida do jogador {} de 400", me().getHealth() < 399.0F ? "ok    " : "FALHOU", me().getHealth());
         me().setGameMode(GameType.CREATIVE);
         arena(EntityType.HUSK, 0, 4.0F);
      }));
      step(20, () -> server(() -> me().connection.teleport(0.5, floor, 0.5, 0.0F, 4.0F)));
   }

   /** Olha para o guardiao. */
   private static void face() {
      ServerPlayer p = me();
      p.serverLevel().getEntities(Things.GUARDIAN.get(), e -> true).stream().findFirst().ifPresent(g -> {
         Vec3 d = g.position().add(0, 1.6, 0).subtract(p.getEyePosition());
         p.connection.teleport(p.getX(), p.getY(), p.getZ(), (float)Math.toDegrees(Math.atan2(-d.x, d.z)), (float)-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
      });
   }

   private static void key(int code, int action) {
      Minecraft mc = Minecraft.getInstance();
      mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), code, 0, action, 0);
   }

   private static void click(int button, int action) {
      try {
         Minecraft mc = Minecraft.getInstance();
         java.lang.reflect.Method m = java.util.Arrays.stream(net.minecraft.client.MouseHandler.class.getDeclaredMethods()).filter(x -> java.util.Arrays.equals(x.getParameterTypes(), new Class<?>[]{long.class, int.class, int.class, int.class})).findFirst().orElseThrow();
         m.setAccessible(true);
         m.invoke(mc.mouseHandler, mc.getWindow().getWindow(), button, action, 0);
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }
   }

   /** Risca uma linha: aperta o esquerdo, vira a cabeca aos poucos, solta. */
   private static void stroke() {
      step(2, () -> click(0, 1));
      for (int i = 0; i < 9; i++) {
         step(1, () -> {
            var p = Minecraft.getInstance().player;
            p.setYRot(p.getYRot() + 2.2F);
            p.setXRot(p.getXRot() - 0.8F);
            key(org.lwjgl.glfw.GLFW.GLFW_KEY_V, 2); // repeticao do teclado, como numa tecla segurada
         });
      }

      step(2, () -> click(0, 0));
   }

   private static void expect(String what, java.util.function.BooleanSupplier ok) {
      step(1, () -> GlyphMagic.LOGGER.info("AUTOTESTE {} teclas: {}", ok.getAsBoolean() ? "ok    " : "FALHOU", what));
   }

   private static boolean ground() {
      int y = (int)floor - 1;
      for (int x = -4; x <= 4; x++) {
         for (int z = -4; z <= 4; z++) {
            if (Minecraft.getInstance().level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).isAir()) {
               return false;
            }
         }
      }

      return true;
   }

   private static boolean cast() {
      boolean r = com.avisnetwork.glyphmagic.magic.Mage.of(me()).found.contains("V");
      com.avisnetwork.glyphmagic.magic.Mage.of(me()).found.clear();
      return r;
   }

   private static void controls() {
      int V = org.lwjgl.glfw.GLFW.GLFW_KEY_V;
      java.util.function.BooleanSupplier free = () -> !Minecraft.getInstance().options.keyAttack.isDown() && !Minecraft.getInstance().options.keyUse.isDown();
      step(12, () -> arena(EntityType.HUSK, 0, 62.0F));
      expect("tecla salva da versao antiga nao vale mais", () -> com.avisnetwork.glyphmagic.client.ClientSide.DRAW.getKey().getValue() == V);
      step(1, ClientAutoTest::cast);
      // segurar, riscar, soltar
      step(10, () -> key(V, 1));
      stroke();
      step(12, () -> key(V, 0));
      expect("segurar, riscar e soltar conjura", ClientAutoTest::cast);
      expect("ataque solto depois de conjurar", free);
      // tocar, riscar, tocar
      step(2, () -> key(V, 1));
      step(5, () -> key(V, 0));
      step(2, () -> click(0, 1));
      for (int i = 0; i < 9; i++) {
         step(1, () -> Minecraft.getInstance().player.setYRot(Minecraft.getInstance().player.getYRot() - 2.4F));
      }

      step(3, () -> click(0, 0));
      expect("nao conjura antes do segundo toque", () -> !cast());
      step(2, () -> key(V, 1));
      step(12, () -> key(V, 0));
      expect("tocar, riscar e tocar conjura", ClientAutoTest::cast);
      // esquerdo ja apertado quando comeca a desenhar, solto no meio
      step(1, () -> Minecraft.getInstance().player.setXRot(-80.0F));
      step(3, () -> click(0, 1));
      step(4, () -> key(V, 1));
      step(4, () -> click(0, 0));
      step(8, () -> key(V, 0));
      step(4, () -> Minecraft.getInstance().player.setXRot(62.0F));
      expect("ataque nao fica preso", free);
      step(20, () -> {
      });
      expect("nenhum bloco quebrou sozinho", ClientAutoTest::ground);
      // quebrar bloco de proposito ainda funciona
      step(4, () -> click(0, 1));
      step(4, () -> click(0, 0));
      expect("quebrar de proposito ainda funciona", () -> !ground());
      // guardar na esfera
      step(10, () -> key(V, 1));
      stroke();
      step(3, () -> click(1, 1));
      step(3, () -> click(1, 0));
      step(12, () -> key(V, 0));
      expect("botao direito guarda a esfera", () -> me().getInventory().hasAnyMatching(i -> i.is(Things.ORB.get())));
      // ajuda ligada e desligada
      for (int k = 0; k < 2; k++) {
         int q = k;
         step(1, () -> com.avisnetwork.glyphmagic.client.Mine.tipsDraw = q == 0);
         step(10, () -> key(V, 1));
         shot("c_vazio_ajuda_" + (k == 0 ? "sim" : "nao"));
         stroke();
         shot("c_riscado_ajuda_" + (k == 0 ? "sim" : "nao"));
         step(12, () -> key(V, 0));
      }

      step(1, () -> com.avisnetwork.glyphmagic.client.Mine.tipsDraw = true);
   }

   private static void plan() {
      step(60, () -> server(() -> {
         MinecraftServer s = Minecraft.getInstance().getSingleplayerServer();
         s.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s);
         s.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, s);
         s.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, s);
         me().setGameMode(GameType.CREATIVE);
         ServerLevel l = me().serverLevel();
         l.setDayTime(12900L);
         floor = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
         int y = (int)floor - 1;
         for (int x = -13; x <= 13; x++) {
            for (int z = 20; z <= 23; z++) {
               for (int h = 1; h <= 3 + Math.abs(x) % 4; h++) {
                  l.setBlockAndUpdate(new net.minecraft.core.BlockPos(x, y + h, z), (x * 7 + z * 3 + h) % 3 == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
               }
            }
         }
      }));
      controls();
      if (System.getenv("RAPIDO") == null) {
         long_();
      }

      Gallery.plan(ClientAutoTest::step, ClientAutoTest::shot, ClientAutoTest::server, ClientAutoTest::me, () -> floor, () -> arena(EntityType.HUSK, 0, 4.0F), ClientAutoTest::scene);
      Gallery6.plan(ClientAutoTest::step, ClientAutoTest::shot, ClientAutoTest::server, ClientAutoTest::me, () -> floor, () -> arena(EntityType.HUSK, 0, 4.0F));

      step(20, () -> Probe.screen(0));
      shot("t_lousa");
      step(20, () -> Probe.screen(1));
      shot("t_destinos");
      Shots.screens(ClientAutoTest::step, ClientAutoTest::shot);
      step(5, () -> Minecraft.getInstance().setScreen(null));
      step(1, () -> {
         GlyphMagic.LOGGER.info("AUTOTESTE cliente FIM erros={}", Magic.errors());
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
         } catch (Throwable x) {
            GlyphMagic.LOGGER.error("AUTOTESTE FALHOU com excecao", x);
         }
      }
   }
}
