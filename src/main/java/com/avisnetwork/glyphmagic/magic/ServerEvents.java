package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.Config;
import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.story.Story;
import com.avisnetwork.glyphmagic.world.Things;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GlyphMagic.MODID)
public final class ServerEvents {
   static {
      Net.onServer = Casting::message;
   }

   private ServerEvents() {
   }

   @SubscribeEvent
   public static void tick(TickEvent.ServerTickEvent e) {
      if (e.phase == TickEvent.Phase.END) {
         Magic.tick();
         Regalia.tick(e.getServer());
         com.avisnetwork.glyphmagic.world.PortalEntity.tickOpening(e.getServer());
         Story.tick(e.getServer());
         com.avisnetwork.glyphmagic.story.Siege.tick(e.getServer());
      }
   }

   @SubscribeEvent
   public static void player(TickEvent.PlayerTickEvent e) {
      if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p) {
         Mage.of(p).tick(p);
      }
   }

   @SubscribeEvent
   public static void login(PlayerEvent.PlayerLoggedInEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         if (p.getPersistentData().getBoolean("glyphmagic_asas")) {
            Fusions.dropWings(p);
         }

         Mage.of(p).sync(p);
         Regalia.login(p);
         p.awardRecipes(p.server.getRecipeManager().getRecipes().stream().filter(r -> r.getId().getNamespace().equals(GlyphMagic.MODID)).toList());
         if (Config.GIFT.get() && !p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getBoolean("glyphmagic_tomo")) {
            net.minecraft.nbt.CompoundTag t = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
            t.putBoolean("glyphmagic_tomo", true);
            p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, t);
            ItemStack s = new ItemStack(Things.TOME.get());
            if (!p.getInventory().add(s)) {
               p.drop(s, false);
            }
         }
      }
   }

   @SubscribeEvent
   public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         Magic.dismiss(p, true);
         Regalia.logout(p);
         Mage.forget(p);
      }
   }

   @SubscribeEvent
   public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         Mage.of(p).sync(p);
      }
   }

   @SubscribeEvent
   public static void changed(PlayerEvent.PlayerChangedDimensionEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         Lasso.release(p);
         Mage.of(p).sync(p);
      }
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent e) {
      Magic.clear();
      com.avisnetwork.glyphmagic.world.PortalEntity.forget();
      com.avisnetwork.glyphmagic.story.Siege.clear();
   }

   /** Invocados e enfeites nao sobrevivem a recarregar o mundo. */
   @SubscribeEvent
   public static void join(EntityJoinLevelEvent e) {
      if (!e.getLevel().isClientSide && e.loadedFromDisk() && (e.getEntity().getTags().contains(Summons.TAG) || e.getEntity().getTags().contains("glyphmagic_fx") || e.getEntity().getTags().contains("glyphmagic_cerco"))) {
         e.setCanceled(true);
      }
   }

   /** Fortalezas de mundos antigos nasceram com cem fogueiras dentro das chamines, e a fumaca delas pesa de qualquer distancia. */
   @SubscribeEvent
   public static void chunk(net.minecraftforge.event.level.ChunkEvent.Load e) {
      if (!(e.getLevel() instanceof net.minecraft.server.level.ServerLevel l) || !(e.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk c)) {
         return;
      }

      java.util.List<net.minecraft.core.BlockPos> fires = new java.util.ArrayList<>();
      for (var b : c.getBlockEntities().entrySet()) {
         if (b.getValue() instanceof net.minecraft.world.level.block.entity.CampfireBlockEntity) {
            fires.add(b.getKey().immutable());
         }
      }

      if (fires.size() >= 6) {
         l.getServer().tell(new net.minecraft.server.TickTask(l.getServer().getTickCount() + 2, () -> com.avisnetwork.glyphmagic.world.Giant.chimneys(l, c, fires)));
      }
   }

   @SubscribeEvent
   public static void livingTick(LivingEvent.LivingTickEvent e) {
      LivingEntity v = e.getEntity();
      if (!v.level().isClientSide) {
         if (TimeStop.skipsTick(v)) {
            e.setCanceled(true);
         } else {
            Possession.drive(v);
         }
      }
   }

   @SubscribeEvent(priority = EventPriority.HIGH)
   public static void attack(LivingAttackEvent e) {
      LivingEntity v = e.getEntity();
      if (v.level().isClientSide) {
         return;
      }

      LivingEntity owner = e.getSource().getEntity() == null ? null : Summons.ownerOf(e.getSource().getEntity());
      if (owner == v || TimeStop.stores(v, e.getSource(), e.getAmount()) || Boons.attacked(v, e.getSource(), e.getAmount()) || Mirrors.attacked(v, e.getSource(), e.getAmount()) || Possession.onAttacked(v, e.getSource(), e.getAmount())) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void damage(LivingDamageEvent e) {
      if (!e.getEntity().level().isClientSide) {
         Links.damaged(e.getEntity(), e.getAmount());
         Boons.damaged(e.getEntity(), e.getAmount());
         Marks.dealt(e.getEntity(), e.getSource().getEntity(), e.getAmount());
         if (e.getSource().getDirectEntity() != null && Summons.isSummon(e.getSource().getDirectEntity())) {
            Summons.struck(e.getSource().getDirectEntity(), e.getEntity());
         }
      }
   }

   @SubscribeEvent
   public static void fall(LivingFallEvent e) {
      if (Lasso.held(e.getEntity()) || Works.lands(e.getEntity()) || e.getEntity() instanceof ServerPlayer p && com.avisnetwork.glyphmagic.world.RelicItem.has(p, com.avisnetwork.glyphmagic.core.Rune.VENTO)) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void death(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
      if (!e.getEntity().level().isClientSide && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && Works.reborn(e.getEntity())) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void drops(LivingDropsEvent e) {
      if (Summons.isSummon(e.getEntity())) {
         e.setCanceled(true);
         return;
      }

      LivingEntity who = e.getEntity();
      if (who instanceof net.minecraft.world.entity.monster.Enemy && e.isRecentlyHit() && e.getSource().getEntity() instanceof ServerPlayer p) {
         boolean boss = who.getMaxHealth() >= 150.0F, ours = com.avisnetwork.glyphmagic.GlyphMagic.MODID.equals(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(who.getType()).getNamespace());
         int n = boss ? 2 : who.getRandom().nextFloat() < (ours ? 0.09F : 0.03F) ? 1 : 0;
         for (int i = 0; i < n; i++) {
            com.avisnetwork.glyphmagic.core.Formula f = boss ? com.avisnetwork.glyphmagic.world.Pages.roll(p, who.getRandom(), true) : null;
            e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(who.level(), who.getX(), who.getY() + 0.5, who.getZ(), com.avisnetwork.glyphmagic.world.Pages.of(f)));
         }
      }
   }

   @SubscribeEvent
   public static void commands(net.minecraftforge.event.RegisterCommandsEvent e) {
      com.avisnetwork.glyphmagic.world.Pages.commands(e.getDispatcher());
   }

   @SubscribeEvent
   public static void experience(LivingExperienceDropEvent e) {
      if (Summons.isSummon(e.getEntity())) {
         e.setCanceled(true);
      }
   }
}
