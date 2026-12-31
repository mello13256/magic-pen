package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.magic.Casting;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Frasco de tinta, Pena da Margem e itens com uma linha de explicacao. */
public final class InkItems {
   private InkItems() {
   }

   /** Item comum com texto de ajuda. */
   public static class Noted extends Item {
      private final String[] notes;

      public Noted(Properties p, String... notes) {
         super(p);
         this.notes = notes;
      }

      @Override
      public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
         for (String n : this.notes) {
            t.add(Component.literal("§7" + n));
         }
      }
   }

   /** Devolve mana. */
   public static final class Flask extends Noted {
      private final int mana;

      public Flask(int mana, Properties p) {
         super(p, "Devolve " + mana + " de mana");
         this.mana = mana;
      }

      @Override
      public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
         return ItemUtils.startUsingInstantly(l, p, h);
      }

      @Override
      public UseAnim getUseAnimation(ItemStack s) {
         return UseAnim.DRINK;
      }

      @Override
      public int getUseDuration(ItemStack s) {
         return 20;
      }

      @Override
      public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
         if (e instanceof ServerPlayer p) {
            Mage.of(p).gain(this.mana);
            new Fx(FxMsg.AURA, p).p(4).color(0x8A5CFF, 0xE8D8FF).life(20).send(p.serverLevel());
            Fx.sound(p.serverLevel(), p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2, 1.3);
         }

         if (e instanceof Player p && !p.getAbilities().instabuild) {
            s.shrink(1);
            if (s.isEmpty()) {
               return new ItemStack(Items.GLASS_BOTTLE);
            }

            if (!p.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) {
               p.drop(new ItemStack(Items.GLASS_BOTTLE), false);
            }
         }

         return s;
      }
   }

   /** Rasga a pagina: abre um portal para a Margem, ou de volta para onde voce estava. */
   public static final class Quill extends Noted {
      public Quill(Properties p) {
         super(p, "Abre uma passagem para a Margem", "Usada lá, traz você de volta");
      }

      @Override
      public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
         ItemStack s = p.getItemInHand(h);
         if (p instanceof ServerPlayer sp) {
            if (!Margin.open(sp)) {
               return InteractionResultHolder.fail(s);
            }

            p.getCooldowns().addCooldown(this, 100);
            s.hurtAndBreak(1, p, q -> q.broadcastBreakEvent(h));
         }

         return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
      }

      @Override
      public boolean isFoil(ItemStack s) {
         return true;
      }
   }

   /** Tonicos: um gole, um efeito forte e curto. */
   public static final class Tonic extends Noted {
      private final int kind;

      public Tonic(int kind, Properties p, String... notes) {
         super(p, notes);
         this.kind = kind;
      }

      @Override
      public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
         return ItemUtils.startUsingInstantly(l, p, h);
      }

      @Override
      public UseAnim getUseAnimation(ItemStack s) {
         return UseAnim.DRINK;
      }

      @Override
      public int getUseDuration(ItemStack s) {
         return 24;
      }

      private static void give(LivingEntity e, net.minecraft.world.effect.MobEffect f, int seconds, int level) {
         e.addEffect(new net.minecraft.world.effect.MobEffectInstance(f, seconds * 20, level));
      }

      @Override
      public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
         if (e instanceof ServerPlayer p) {
            int c1 = new int[]{0x8A5CFF, 0xC08A4E, 0xFFCB4F, 0x5FE0B4}[this.kind];
            switch (this.kind) {
               case 0 -> {
                  Mage.of(p).gain(999);
                  give(p, net.minecraft.world.effect.MobEffects.REGENERATION, 8, 1);
               }
               case 1 -> {
                  give(p, net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 45, 1);
                  give(p, net.minecraft.world.effect.MobEffects.ABSORPTION, 45, 2);
               }
               case 2 -> Mage.of(p).freeFor(300);
               default -> {
                  give(p, net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 90, 1);
                  give(p, net.minecraft.world.effect.MobEffects.JUMP, 90, 1);
                  give(p, net.minecraft.world.effect.MobEffects.SLOW_FALLING, 90, 0);
               }
            }

            new Fx(FxMsg.AURA, p).p(4).color(c1, 0xFFFFFF).life(30).send(p.serverLevel());
            Fx.sound(p.serverLevel(), p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.4, 1.1);
         }

         if (e instanceof Player p && !p.getAbilities().instabuild) {
            s.shrink(1);
            if (s.isEmpty()) {
               return new ItemStack(Items.GLASS_BOTTLE);
            }

            if (!p.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) {
               p.drop(new ItemStack(Items.GLASS_BOTTLE), false);
            }
         }

         return s;
      }
   }

   /** Carta das masmorras: agachar troca o destino, usar aponta o caminho. */
   public static final class Chart extends Noted {
      public static final String[] PLACES = {"fortaleza", "galeao", "nau", "catedral", "castelo"}, NAMES = {"Fortaleza", "Galeão", "Nau voadora", "Catedral suspensa", "Castelo do Rei"};
      private static final String[] WAYS = {"sul", "sudoeste", "oeste", "noroeste", "norte", "nordeste", "leste", "sudeste"};

      public Chart(Properties p) {
         super(p, "Botão direito: aponta a masmorra mais próxima", "Agachar + botão direito: troca o destino");
      }

      @Override
      public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
         ItemStack s = p.getItemInHand(h);
         if (p instanceof ServerPlayer sp) {
            int k = Math.floorMod(s.getOrCreateTag().getInt("Destino"), PLACES.length);
            if (p.isShiftKeyDown()) {
               k = (k + 1) % PLACES.length;
               s.getTag().putInt("Destino", k);
               Casting.say(sp, "§aDestino: " + NAMES[k]);
               return InteractionResultHolder.consume(s);
            }

            if (sp.serverLevel().dimension() != Level.OVERWORLD) {
               Casting.say(sp, "§7A carta só conhece o mundo normal");
               return InteractionResultHolder.consume(s);
            }

            p.getCooldowns().addCooldown(this, 40);
            net.minecraft.core.BlockPos at = com.avisnetwork.glyphmagic.story.Story.locate(sp.serverLevel(), p.blockPosition(), PLACES[k], 24);
            if (at == null) {
               Casting.say(sp, "§7Nenhum lugar desses por aqui: ande para longe e tente de novo");
               return InteractionResultHolder.consume(s);
            }

            net.minecraft.world.phys.Vec3 d = net.minecraft.world.phys.Vec3.atCenterOf(at).subtract(p.position());
            int way = Math.floorMod((int)Math.round(Math.toDegrees(Math.atan2(-d.x, d.z)) / 45.0), 8);
            Casting.say(sp, "§a" + NAMES[k] + ": " + (int)d.horizontalDistance() + " blocos a " + WAYS[way] + ", altura " + at.getY());
            net.minecraft.world.phys.Vec3 dir = d.multiply(1, 0, 1).normalize(), a = p.getEyePosition().add(0, -0.6, 0).add(dir.scale(1.4));
            new Fx(FxMsg.THREAD, a).to(a.add(dir.scale(12))).size(0.12).color(0x1FD487, 0xC9FFE4).life(60).send(sp.serverLevel());
            Fx.sound(sp.serverLevel(), p.position(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.2, 1.0);
         }

         return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
      }
   }

   /** Sino: abre a passagem para a cama. */
   public static final class Bell extends Noted {
      public Bell(Properties p) {
         super(p, "Abre uma passagem para a sua cama", "Funciona em qualquer mundo, até dentro dos selos");
      }

      @Override
      public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
         ItemStack s = p.getItemInHand(h);
         if (p instanceof ServerPlayer sp) {
            net.minecraft.server.level.ServerLevel over = sp.server.overworld();
            boolean bed = sp.getRespawnPosition() != null;
            PortalEntity.open(sp, PortalEntity.place(bed ? "Minha cama" : "Início do mundo", bed ? sp.getRespawnDimension() : Level.OVERWORLD, net.minecraft.world.phys.Vec3.atBottomCenterOf(bed ? sp.getRespawnPosition().above() : over.getSharedSpawnPos()), 0));
            p.getCooldowns().addCooldown(this, 600);
            Fx.sound(sp.serverLevel(), p.position(), SoundEvents.BELL_BLOCK, 1.4, 0.8);
         }

         return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
      }
   }
}
