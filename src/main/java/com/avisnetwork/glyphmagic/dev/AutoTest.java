package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.CommonEvents;
import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.magic.Formula;
import com.avisnetwork.glyphmagic.magic.MagicEngine;
import com.avisnetwork.glyphmagic.network.CastSpellMessage;
import com.avisnetwork.glyphmagic.network.FxMessage;
import com.avisnetwork.glyphmagic.spell.Spell;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Teste automatico do servidor (gradle runServer -Pautoteste). Nao vai para o .jar. */
@Mod.EventBusSubscriber(modid = "glyphmagic")
public final class AutoTest {
   private static final boolean ON = "servidor".equals(System.getProperty("glyphmagic.autoteste"));
   private static final List<Step> STEPS = new ArrayList<>();
   private static ServerLevel level;
   private static ServerPlayer caster;
   private static double floor;
   private static int wait;
   private static int fails;
   private static final Vec3 LOOK = new Vec3(0.0, -0.12, 1.0).normalize();

   private AutoTest() {
   }

   @SubscribeEvent
   public static void started(ServerStartedEvent e) {
      if ("mundo".equals(System.getProperty("glyphmagic.autoteste"))) {
         e.getServer().halt(false);
      }

      if (!ON) {
         return;
      }

      level = e.getServer().overworld();
      for (int x = -3; x <= 3; x++) {
         for (int z = -3; z <= 3; z++) {
            level.setChunkForced(x, z, true);
         }
      }

      level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, e.getServer());
      floor = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
      caster = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("teste".getBytes()), "Teste"));
      caster.setPos(0.5, floor, 0.5);
      caster.setGameMode(GameType.CREATIVE);
      plan();
      wait = 40;
   }

   private static void step(int after, Runnable r) {
      STEPS.add(new Step(after, r));
   }

   private static void check(String name, BooleanSupplier ok) {
      step(0, () -> {
         boolean good = ok.getAsBoolean();
         if (!good) {
            fails++;
         }

         GlyphMagic.LOGGER.info("AUTOTESTE {} {}", good ? "ok    " : "FALHOU", name);
      });
   }

   private static void clean() {
      for (Entity e : new ArrayList<>(all())) {
         if (!(e instanceof Player)) {
            e.discard();
         }
      }

      MagicEngine.clear();
      caster.setHealth(20.0F);
      caster.setPos(0.5, floor, 0.5);
   }

   private static List<Entity> all() {
      List<Entity> l = new ArrayList<>();
      level.getAllEntities().forEach(l::add);
      return l;
   }

   private static Mob mob(double x, double z) {
      Mob m = EntityType.HUSK.create(level);
      m.moveTo(x, floor, z, 180.0F, 0.0F);
      m.setPersistenceRequired();
      m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(80.0);
      m.setHealth(80.0F);
      m.setNoAi(false);
      level.addFreshEntity(m);
      return m;
   }

   private static void cast(Spell... s) {
      MagicEngine.cast(caster, Formula.of(List.of(s)), LOOK, caster.getEyePosition().add(LOOK), 0.95F);
   }

   private static void plan() {
      Mob[] m = new Mob[3];
      Runnable arena = () -> {
         clean();
         m[0] = mob(0.5, 8.5);
         m[1] = mob(3.5, 9.5);
         m[2] = mob(-2.5, 9.5);
      };
      float[] f = new float[4];
      Vec3[] v = new Vec3[2];

      step(5, arena);
      step(45, () -> cast(Spell.GRAVIDADE));
      check("Gravidade levanta", () -> m[0].getY() > floor + 1.5);
      step(70, () -> {});
      check("Gravidade derruba com dano", () -> m[0].getHealth() < 80.0F && m[0].getY() < floor + 1.0);

      step(5, arena);
      step(30, () -> cast(Spell.SINGULARIDADE));
      check("Singularidade puxa", () -> m[1].distanceTo(m[2]) < 4.5F);
      step(70, () -> {});
      check("Singularidade fere", () -> m[0].getHealth() < 70.0F);

      step(5, arena);
      step(5, () -> cast(Spell.PORTAL));
      step(5, () -> MagicEngine.cast(caster, Formula.of(List.of(Spell.PORTAL)), new Vec3(0.0, -0.12, -1.0).normalize(), caster.getEyePosition(), 0.95F));
      step(10, () -> m[1].teleportTo(0.5, floor, 7.6));
      check("Portal atravessa", () -> m[0].getZ() < 0.0 || m[1].getZ() < 0.0);

      step(5, arena);
      step(10, () -> cast(Spell.CORTE));
      check("Corte espera em silencio", () -> m[0].getHealth() == 80.0F);
      step(12, () -> {});
      check("Corte fere quem esta na linha", () -> m[0].getHealth() < 70.0F);
      check("Corte poupa quem esta fora", () -> m[1].getHealth() == 80.0F);

      step(5, arena);
      step(10, () -> cast(Spell.TEMPO));
      step(10, () -> {
         v[0] = m[0].position();
         m[0].hurt(level.damageSources().playerAttack(caster), 5.0F);
         m[0].hurt(level.damageSources().playerAttack(caster), 5.0F);
      });
      check("Tempo congela", () -> m[0].position().distanceTo(v[0]) < 0.01);
      check("Tempo guarda o dano", () -> m[0].getHealth() == 80.0F);
      step(90, () -> {});
      check("Tempo solta o dano junto", () -> m[0].getHealth() < 74.0F);

      step(5, arena);
      step(8, () -> cast(Spell.RETROCESSO));
      check("Retrocesso nao falha", () -> MagicEngine.errors() == 0);

      // A sombra mira de novo e poderia acertar outro mob, por isso um so. Repete porque ja oscilou.
      for (int n = 0; n < 12; n++) {
         step(5, () -> {
            clean();
            m[0] = mob(0.5, 8.5);
         });
         step(5, () -> cast(Spell.ECO));
         step(1, () -> {
            v[0] = m[0].position();
            cast(Spell.PUNHO);
         });
         for (int t = 0; t < 40; t++) {
            int tt = t;
            step(1, () -> {
               if (tt == 14) {
                  f[0] = m[0].getHealth();
               }

               if (tt % 3 == 0) {
                  GlyphMagic.LOGGER.info("AUTOTESTE eco t={} vida={} pos={} saiu de {} fx={}", tt, m[0].getHealth(), m[0].position(), v[0], all().stream().filter(e -> e.getType() == EntityType.BLOCK_DISPLAY).findFirst().map(Entity::position).orElse(null));
               }
            });
         }

         check("Eco repete", () -> f[0] < 70.0F && m[0].getHealth() < f[0] - 3.0F);
      }

      step(5, arena);
      step(10, () -> cast(Spell.POSSESSAO));
      check("Possessao entra no mob", () -> caster.getVehicle() == m[0]);
      step(5, () -> CommonEvents.onLogout(caster));
      check("Possessao devolve o jogador", () -> caster.getVehicle() == null && m[0].isAlive());

      step(5, arena);
      step(5, () -> cast(Spell.FIO));
      step(3, () -> m[0].hurt(level.damageSources().playerAttack(caster), 20.0F));
      check("Fio divide o dano", () -> m[1].getHealth() < 75.0F && m[2].getHealth() < 75.0F);

      step(5, arena);
      step(5, () -> {
         caster.setHealth(4.0F);
         cast(Spell.TROCA);
      });
      check("Troca inverte a vida", () -> m[0].getHealth() < 20.0F && caster.getHealth() > 15.0F);

      step(5, arena);
      step(5, () -> cast(Spell.ESPELHO));
      boolean[] blocked = new boolean[1];
      step(3, () -> blocked[0] = CommonEvents.onLivingAttacked(caster, level.damageSources().mobAttack(m[0]), 10.0F));
      check("Espelho anula e devolve", () -> blocked[0] && m[0].getHealth() < 75.0F);

      step(5, () -> {
         clean();
      });
      step(5, () -> cast(Spell.ARMADILHA));
      step(20, () -> cast(Spell.PUNHO));
      step(20, () -> {
         m[0] = mob(0.5, 20.0);
         for (Entity e : all()) {
            // so para garantir que nada disparou sozinho
            if (e.getType() == EntityType.BLOCK_DISPLAY) {
               fails++;
               GlyphMagic.LOGGER.info("AUTOTESTE FALHOU armadilha disparou sozinha");
            }
         }

         Vec3 p = caster.getEyePosition().add(LOOK.scale(14.0));
         m[0].teleportTo(p.x, floor, p.z);
      });
      step(15, () -> {});
      check("Armadilha dispara a magia guardada", () -> m[0].getHealth() < 75.0F);

      step(5, arena);
      step(12, () -> cast(Spell.PUNHO));
      check("Punho fere e lanca", () -> m[0].getHealth() < 74.0F && m[0].getY() > floor + 0.8);
      step(40, () -> {});
      check("Punho some depois", () -> all().stream().noneMatch(e -> e.getType() == EntityType.BLOCK_DISPLAY));

      step(5, arena);
      step(10, () -> cast(Spell.DOMINIO));
      step(5, () -> m[0].teleportTo(0.5, floor, 18.0));
      check("Dominio nao deixa sair", () -> m[0].position().distanceTo(caster.position()) < 15.0);

      step(5, arena);
      step(20, () -> cast(Spell.PUNHO, Spell.TEMPO, Spell.CORTE));
      check("Punho+Tempo+Corte congela no ar", () -> m[0].getY() > floor + 0.5);
      step(5, arena);
      step(60, () -> cast(Spell.CORTE, Spell.POSSESSAO));
      check("Corte+Possessao vira os mobs", () -> m[0].getTarget() != caster);

      // Recarga, no modo sobrevivencia.
      step(2, () -> {
         clean();
         caster.setGameMode(GameType.SURVIVAL);
         cast(Spell.CORTE);
         cast(Spell.CORTE);
         cast(Spell.PUNHO, Spell.CORTE);
      });
      check("Recarga segura a repeticao", () -> MagicEngine.active() == 1);
      step(2, () -> {
         clean();
         cast(Spell.DOMINIO);
         cast(Spell.CORTE);
         cast(Spell.CORTE);
      });
      check("Dominio dispensa a recarga", () -> MagicEngine.active() == 3);
      step(2, () -> caster.setGameMode(GameType.CREATIVE));

      step(5, () -> {
         FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());
         new CastSpellMessage(3, 5, -1, 0.9F, LOOK, Vec3.ZERO).encode(b);
         CastSpellMessage c = CastSpellMessage.decode(b);
         FriendlyByteBuf b2 = new FriendlyByteBuf(Unpooled.buffer());
         new FxMessage(FxMessage.LINK, 7, 9, LOOK, LOOK, 2.0F, 255, 30).encode(b2);
         FxMessage x = FxMessage.decode(b2);
         if (c.second != 5 || c.third != -1 || x.entity2 != 9 || x.ticks != 30 || b.readableBytes() + b2.readableBytes() != 0) {
            fails++;
            GlyphMagic.LOGGER.info("AUTOTESTE FALHOU pacotes");
         }
      });

      // Todas as formulas, em sequencia e por cima umas das outras.
      Set<Formula> every = new HashSet<>();
      List<Formula> order = new ArrayList<>();
      for (Spell a : Spell.values()) {
         for (int i = -1; i < 14; i++) {
            for (int j = -1; j < 14; j++) {
               Formula x = Formula.fromIndices(a.ordinal(), i, j);
               if (every.add(x)) {
                  order.add(x);
               }
            }
         }
      }

      GlyphMagic.LOGGER.info("AUTOTESTE formulas distintas: {}", order.size());
      int[] k = new int[1];
      for (Formula x : order) {
         step(3, () -> {
            if (k[0]++ % 12 == 0) {
               arena.run();
            }

            if (k[0] % 200 == 0) {
               GlyphMagic.LOGGER.info("AUTOTESTE {} formulas, {} ativas, {} erros, tick {} ms", k[0], MagicEngine.active(), MagicEngine.errors(), Math.round(level.getServer().getAverageTickTime()));
            }

            MagicEngine.cast(caster, x, LOOK, caster.getEyePosition().add(LOOK), 0.95F);
         });
      }

      step(60, () -> {});
      check("1288 formulas sem erro interno", () -> MagicEngine.errors() == 0 && order.size() == 1288);
      step(1, () -> {
         GlyphMagic.LOGGER.info("AUTOTESTE FIM falhas={} erros={}", fails, MagicEngine.errors());
         clean();
         level.getServer().halt(false);
      });
   }

   @SubscribeEvent
   public static void tick(TickEvent.ServerTickEvent e) {
      if (!ON || e.phase != TickEvent.Phase.END || level == null) {
         return;
      }

      if (wait-- > 0) {
         return;
      }

      while (!STEPS.isEmpty()) {
         Step s = STEPS.remove(0);
         try {
            s.run.run();
         } catch (Exception x) {
            fails++;
            GlyphMagic.LOGGER.error("AUTOTESTE FALHOU com excecao", x);
         }

         if (s.after > 0) {
            wait = s.after;
            return;
         }
      }
   }

   private record Step(int after, Runnable run) {
   }

}
