package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.Config;
import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.magic.Boons;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Casting;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.magic.Magic;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Feiticos gravados em itens: as chances, o que fica no item e quando a magia dispara. */
@Mod.EventBusSubscriber(modid = GlyphMagic.MODID)
public final class Engrave {
   public static final String TAG = "Gravura";
   /** As teclas do minigame, na ordem em que o servidor conhece. */
   public static final String KEYS = "WASDFERTGQ";
   public static final int MIN = 3, MOST = 30, CRACKS = 3;
   /** So funcionam quando voce solta de proposito (agachar + botao direito). */
   private static final Set<String> MANUAL = Set.of("A", "SS", "VL", "VA", "RA", "RL", "LS", "VS", "TA", "VH");
   /** Ficam valendo um tempao: descanso maior. */
   private static final Set<String> LONG = Set.of("GL", "TL", "SSS", "AM", "MM", "HH", "VT", "RV", "FS", "AH", "SM", "GR", "RM", "LH");
   private static final Map<UUID, Map<String, Long>> REST = new HashMap<>();

   private Engrave() {
   }

   // ---- chances ----

   /** De 0 a 1: quanto o item aguenta ser gravado. */
   public static double item(ItemStack s) {
      Item i = s.getItem();
      if (i instanceof TieredItem t) {
         Tier m = t.getTier();
         return m == Gear.NULITA ? 1.0 : m == Gear.ESTELITA ? 0.84 : m == Tiers.NETHERITE ? 0.74 : m == Gear.RUNITA ? 0.64 : m == Tiers.DIAMOND ? 0.58 : m == Tiers.GOLD ? 0.46 : m == Tiers.IRON ? 0.36 : m == Tiers.STONE ? 0.18 : m == Tiers.WOOD ? 0.08
            : Math.min(0.9, 0.12 * m.getLevel() + 0.01 * m.getEnchantmentValue());
      }

      if (i instanceof ArmorItem a) {
         ArmorMaterial m = a.getMaterial();
         return m == Gear.NULITA ? 1.0 : m == Gear.ESTELITA ? 0.84 : m == ArmorMaterials.NETHERITE ? 0.74 : m == Gear.RUNITA ? 0.64 : m == ArmorMaterials.DIAMOND ? 0.58 : m == ArmorMaterials.GOLD ? 0.46 : m == ArmorMaterials.TURTLE ? 0.5 : m == ArmorMaterials.IRON ? 0.36 : m == ArmorMaterials.CHAIN ? 0.32 : m == ArmorMaterials.LEATHER ? 0.12
            : Math.min(0.9, 0.03 * m.getEnchantmentValue() + 0.12 * m.getToughness());
      }

      return i instanceof TridentItem ? 0.62 : i == Items.CROSSBOW ? 0.42 : i instanceof ProjectileWeaponItem ? 0.38 : i instanceof ShieldItem ? 0.34 : 0.3;
   }

   /** De 0 a 1: a qualidade do material da composicao; negativo = nao serve. */
   public static double material(ItemStack s) {
      Item i = s.getItem();
      return i == Things.VERDETE.get() ? 1.25 : i == Things.NULITA.get() ? 1.0 : i == Things.ESTELITA.get() ? 0.68 : i == Things.UNSTABLE.get() ? 0.45 : i == Items.ECHO_SHARD ? 0.5 : i == Things.RUNITA.get() ? 0.36 : i == Things.DUST.get() ? 0.18 : i == Items.AMETHYST_SHARD ? 0.10 : -1.0;
   }

   /** Quantos do material a magia pede. */
   public static int amount(Formula f) {
      return f.level();
   }

   /** {funciona, falha, quebra}. A conta e a mesma no servidor e na tela. */
   public static double[] odds(double item, double material, int level, int keys, int cracks, boolean unstable, boolean seal) {
      double q = item * 0.5 + material * 0.5;
      double risk = (keys * 0.020 + keys * keys * 0.0011) * (1.15 - 0.85 * q) * (level == 1 ? 1.0 : level == 2 ? 1.22 : 1.5) + cracks * 0.07;
      risk = Math.max(0.02, Math.min(0.95, risk));
      double share = Math.max(0.12, Math.min(0.72, (0.14 + keys * 0.018) * (1.1 - 0.5 * q)));
      if (unstable) {
         share = Math.min(0.9, share * 1.6);
      }

      double snap = !Config.SNAP.get() || seal ? 0.0 : risk * share;
      return new double[]{1.0 - risk, risk - snap, snap};
   }

   /** Teclas certas viram forca. Fragmento instavel da tres de graca. */
   public static int strength(int keys, boolean unstable) {
      return keys + (unstable ? 3 : 0);
   }

   public static double power(int strength) {
      return 0.30 + 0.045 * strength;
   }

   // ---- o item ----

   public static boolean fits(ItemStack s) {
      Item i = s.getItem();
      return !s.isEmpty() && s.getCount() == 1 && s.isDamageableItem() && (i instanceof TieredItem || i instanceof ArmorItem || i instanceof TridentItem || i instanceof ProjectileWeaponItem || i instanceof ShieldItem || s.is(ItemTags.TOOLS));
   }

   /** Por que esta magia nao entra neste item, ou null se entra. */
   public static String refuse(ItemStack s, Formula f) {
      boolean worn = s.getItem() instanceof ArmorItem || s.getItem() instanceof ShieldItem;
      return MANUAL.contains(f.form) && (worn || s.getItem() instanceof ProjectileWeaponItem) ? f.name + " só entra em arma de mão" : null;
   }

   public static Formula formula(ItemStack s) {
      CompoundTag t = s.getTagElement(TAG);
      return t == null ? null : Formula.of(t.getString("Magia"));
   }

   public static int strength(ItemStack s) {
      CompoundTag t = s.getTagElement(TAG);
      return t == null ? 0 : Math.max(1, Math.min(MOST + 3, t.getInt("Forca")));
   }

   public static void write(ItemStack s, Formula f, int strength) {
      CompoundTag t = s.getOrCreateTagElement(TAG);
      t.putString("Magia", f.id);
      t.putInt("Forca", strength);
   }

   public static String rank(int strength) {
      return strength < 6 ? "Fraca" : strength < 11 ? "Firme" : strength < 16 ? "Forte" : strength < 22 ? "Feroz" : strength < 28 ? "Lendária" : "Impossível";
   }

   private static int rest(Formula f) {
      return LONG.contains(f.form) ? 700 : f.level() == 1 ? 30 : f.level() == 2 ? 80 : 180;
   }

   private static boolean ready(ServerPlayer p, String what, int ticks) {
      Map<String, Long> m = REST.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
      long now = p.server.overworld().getGameTime();
      Long till = m.get(what);
      if (till != null && now < till && till - now <= ticks) {
         return false;
      }

      m.put(what, now + ticks);
      return true;
   }

   // ---- quando dispara ----

   private static void fire(ServerPlayer p, Formula f, int strength, Vec3 eye, Vec3 look, LivingEntity prey) {
      Cast c = new Cast(p, f, look, power(strength) * Boons.power(p, f));
      c.eye = eye;
      c.repeat = 1;
      c.prey = prey;
      Magic.cast(c);
   }

   @SubscribeEvent
   public static void hit(LivingDamageEvent e) {
      LivingEntity v = e.getEntity();
      if (v.level().isClientSide) {
         return;
      }

      if (e.getSource().is(DamageTypes.PLAYER_ATTACK) && e.getSource().getEntity() instanceof ServerPlayer p) {
         ItemStack s = p.getMainHandItem();
         Formula f = formula(s);
         if (RelicItem.has(p, com.avisnetwork.glyphmagic.core.Rune.SANGUE)) {
            p.heal(Math.min(2.0F, e.getAmount() * 0.1F));
         }

         if (f != null && !(s.getItem() instanceof ArmorItem)) {
            int n = strength(s);
            e.setAmount(e.getAmount() + n * 0.12F);
            Cast.mark(p, f, v, 0.5 + n * 0.02);
            if (!MANUAL.contains(f.form) && ready(p, "golpe" + f.id, rest(f))) {
               p.server.execute(() -> fire(p, f, n, p.getEyePosition(), Cast.center(v).subtract(p.getEyePosition()), v.isAlive() ? v : null));
            }
         }
      }

      if (v instanceof ServerPlayer p && e.getSource().getEntity() instanceof LivingEntity foe && foe != p && e.getAmount() > 0.5F) {
         if (RelicItem.has(p, com.avisnetwork.glyphmagic.core.Rune.GELO)) {
            foe.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, false));
         }

         for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack s = p.getItemBySlot(slot);
            Formula f = formula(s);
            boolean worn = slot.getType() == EquipmentSlot.Type.ARMOR || s.getItem() instanceof ShieldItem;
            if (f != null && worn && !MANUAL.contains(f.form) && ready(p, slot.getName() + f.id, rest(f) * 2)) {
               int n = strength(s);
               p.server.execute(() -> {
                  if (p.isAlive()) {
                     fire(p, f, n, p.getEyePosition(), Cast.center(foe).subtract(p.getEyePosition()), foe.isAlive() ? foe : null);
                  }
               });
               break; // uma peca por golpe: as outras ficam para os proximos
            }
         }
      }
   }

   /** Agachar + botao direito: solta a magia do item na mira, por 60% da mana. */
   @SubscribeEvent
   public static void use(PlayerInteractEvent.RightClickItem e) {
      ItemStack s = e.getItemStack();
      Formula f = formula(s);
      if (f == null || !e.getEntity().isShiftKeyDown() || s.getItem() instanceof ArmorItem || s.getItem() instanceof ProjectileWeaponItem || s.getItem() instanceof ShieldItem) {
         return;
      }

      e.setCanceled(true);
      e.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(e.getLevel().isClientSide));
      if (e.getEntity() instanceof ServerPlayer p) {
         Mage m = Mage.of(p);
         double cost = f.cost() * 0.6;
         if (p.getCooldowns().isOnCooldown(s.getItem())) {
            return;
         }

         if (!m.spend(p, cost)) {
            Casting.say(p, "§cFalta mana para " + f.name);
            return;
         }

         int n = strength(s);
         Cast c = new Cast(p, f, p.getLookAngle(), power(n) * Boons.power(p, f));
         if (Magic.cast(c)) {
            p.getCooldowns().addCooldown(s.getItem(), Math.max(14, rest(f) / 4));
            s.hurtAndBreak(f.level(), p, q -> q.broadcastBreakEvent(e.getHand()));
         } else {
            m.gain(cost);
            Casting.say(p, "§c" + (c.failed == null ? "A magia escapou" : c.failed));
         }
      }
   }

   /** Machado, pa e enxada: agachado, a magia vem antes de descascar, abrir caminho ou arar. */
   @SubscribeEvent
   public static void onBlock(PlayerInteractEvent.RightClickBlock e) {
      if (e.getEntity().isShiftKeyDown() && formula(e.getItemStack()) != null && e.getItemStack().getItem() instanceof TieredItem) {
         e.setUseItem(net.minecraftforge.eventbus.api.Event.Result.DENY);
      }
   }

   /** A flecha sai carregando a magia do arco (ou do tridente). */
   @SubscribeEvent
   public static void shoot(EntityJoinLevelEvent e) {
      if (!e.getLevel().isClientSide && !e.loadedFromDisk() && e.getEntity() instanceof AbstractArrow a && a.getOwner() instanceof ServerPlayer p) {
         for (ItemStack s : List.of(p.getMainHandItem(), p.getOffhandItem())) {
            Formula f = formula(s);
            if (f != null && (s.getItem() instanceof ProjectileWeaponItem || a instanceof ThrownTrident && s.getItem() instanceof TridentItem)) {
               a.getPersistentData().putString("glyphmagic_magia", f.id);
               a.getPersistentData().putInt("glyphmagic_forca", strength(s));
               return;
            }
         }
      }
   }

   @SubscribeEvent
   public static void land(ProjectileImpactEvent e) {
      Projectile a = e.getProjectile();
      if (a.level().isClientSide || !a.getPersistentData().contains("glyphmagic_magia") || !(a.getOwner() instanceof ServerPlayer p) || p.level() != a.level()) {
         return;
      }

      Formula f = Formula.of(a.getPersistentData().getString("glyphmagic_magia"));
      int n = a.getPersistentData().getInt("glyphmagic_forca");
      a.getPersistentData().remove("glyphmagic_magia");
      if (f != null && !MANUAL.contains(f.form) && ready(p, "flecha" + f.id, rest(f))) {
         Vec3 at = e.getRayTraceResult().getLocation(), look = a.getDeltaMovement().lengthSqr() < 0.01 ? p.getLookAngle() : a.getDeltaMovement().normalize();
         LivingEntity prey = e.getRayTraceResult() instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity x ? x : null;
         p.server.execute(() -> fire(p, f, n, at.subtract(look.scale(1.4)), look, prey != null && prey.isAlive() ? prey : null));
      }
   }

   @SubscribeEvent
   public static void tooltip(ItemTooltipEvent e) {
      Formula f = formula(e.getItemStack());
      if (f != null) {
         int n = strength(e.getItemStack());
         Item i = e.getItemStack().getItem();
         boolean worn = i instanceof ArmorItem || i instanceof ShieldItem;
         List<Component> l = e.getToolTip();
         int at = Math.min(1, l.size());
         l.add(at++, Component.literal("✦ " + f.name).withStyle(s -> s.withColor(f.c1() == 0xD4152F ? 0xFF5A6A : f.c1())));
         l.add(at++, Component.literal("§7Gravura " + rank(n).toLowerCase() + ", força " + n));
         l.add(at, Component.literal("§8" + (worn ? "Dispara em quem te bater" : i instanceof ProjectileWeaponItem ? "Dispara onde a flecha cair" : MANUAL.contains(f.form) ? "Agachar + botão direito: soltar" : "Dispara no golpe. Agachar + botão direito: soltar")));
      }
   }
}
