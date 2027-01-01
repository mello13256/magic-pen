package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.magic.Marks;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;

/** Malho, fisga, arco e ampulheta. Sozinhos sao bons; juntos escrevem a frase inteira. */
public class Mythic extends Item {
   public static final Set<String> MODELS = Set.of("selo", "malho", "fisga", "arco", "ampulheta");
   public static final List<Mythic> ITEMS = new ArrayList<>();
   private static final UUID REACH = UUID.fromString("0f6b41a2-3f5e-4a5e-9d53-1f2a87c1e001");
   public final int kind;
   private final double damage, speed;
   private final String[] notes;
   private Multimap<Attribute, AttributeModifier> attributes;

   public Mythic(int kind, double damage, double speed, Properties p, String... notes) {
      super(p);
      this.kind = kind;
      this.damage = damage;
      this.speed = speed;
      this.notes = notes;
      ITEMS.add(this);
   }

   /** Carrega os quatro? */
   public static boolean all(Player p) {
      int have = 0;
      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         if (p.getInventory().getItem(i).getItem() instanceof Mythic m) {
            have |= 1 << m.kind;
         }
      }

      return have == 15;
   }

   @Override
   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot s) {
      if (s != EquipmentSlot.MAINHAND || this.damage <= 0) {
         return super.getDefaultAttributeModifiers(s);
      }

      if (this.attributes == null) {
         ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
         b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Arma", this.damage - 1, AttributeModifier.Operation.ADDITION));
         b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Arma", this.speed - 4, AttributeModifier.Operation.ADDITION));
         if (this.kind == Marks.MARE) {
            b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH, "Fisga", 2, AttributeModifier.Operation.ADDITION));
         }

         this.attributes = b.build();
      }

      return this.attributes;
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
      ItemStack s = p.getItemInHand(h);
      if (this.held() && !(this.kind == Marks.MARE && p.isShiftKeyDown())) {
         p.startUsingItem(h);
         if (this.kind == Marks.MARE) {
            if (p instanceof ServerPlayer sp) {
               Marks.rope(sp, this);
            } else {
               rope = prey(p) ? null : Marks.anchor(p);
               length = rope == null ? 0 : Math.max(3, rope.distanceTo(p.getEyePosition()) * 0.94);
            }
         }

         return InteractionResultHolder.consume(s);
      }

      if (p instanceof ServerPlayer sp) {
         switch (this.kind) {
            case Marks.BRASA -> {
               if (sp.isShiftKeyDown()) {
                  Marks.slam(sp, this);
               } else {
                  Marks.hurl(sp, this);
               }
            }
            case Marks.MARE -> Marks.leviathan(sp, this);
            default -> {
               if (sp.isShiftKeyDown()) {
                  Marks.turn(sp, this);
               } else {
                  Marks.moment(sp, this);
               }
            }
         }
      }

      return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
   }

   private boolean held() {
      return this.kind == Marks.VIDRO || this.kind == Marks.MARE;
   }

   /** So no cliente do proprio jogador: onde a corda prendeu e o tamanho dela. */
   private static net.minecraft.world.phys.Vec3 rope;
   private static double length;

   /** Tem um bicho na mira? A mesma conta aproximada do servidor: dai a corda nao prende na parede de tras. */
   private static boolean prey(Player p) {
      net.minecraft.world.phys.Vec3 a = p.getEyePosition(), d = p.getLookAngle(), w = Marks.anchor(p);
      double max = w == null ? 28 : Math.min(28, w.distanceTo(a) + 1);
      for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(28))) {
         net.minecraft.world.phys.Vec3 t = e.getBoundingBox().getCenter().subtract(a);
         if (e != p && e.isAlive() && t.length() < max && t.normalize().dot(d) > 0.985) {
            return true;
         }
      }

      return false;
   }

   @Override
   public void onUseTick(Level l, LivingEntity e, ItemStack s, int left) {
      int t = this.getUseDuration(s) - left;
      if (this.kind == Marks.VIDRO && e instanceof ServerPlayer p) {
         Marks.aim(p, t);
      }

      if (this.kind == Marks.MARE && l.isClientSide && e instanceof Player p && p.isLocalPlayer() && rope != null) {
         // pendulo: a corda encurta devagar e so deixa mexer de lado
         net.minecraft.world.phys.Vec3 d = rope.subtract(p.getEyePosition());
         double far = d.length();
         net.minecraft.world.phys.Vec3 n = d.normalize(), v = p.getDeltaMovement();
         length = Math.max(2.5, Math.min(length, far) - (p.isShiftKeyDown() ? 0 : 0.14));
         if (far > length) {
            double out = -v.dot(n);
            if (out > 0) {
               v = v.add(n.scale(out));
            }

            v = v.add(n.scale(Math.min(0.5, (far - length) * 0.22)));
         }

         net.minecraft.world.phys.Vec3 look = p.getLookAngle();
         v = v.add(look.x * 0.05, 0.012, look.z * 0.05);
         double speed = v.length();
         p.setDeltaMovement(speed > 2.1 ? v.scale(2.1 / speed) : v);
         p.fallDistance = 0;
      }
   }

   @Override
   public int getUseDuration(ItemStack s) {
      return this.held() ? 72000 : 0;
   }

   @Override
   public UseAnim getUseAnimation(ItemStack s) {
      return this.kind == Marks.VIDRO ? UseAnim.BOW : this.kind == Marks.MARE ? UseAnim.SPEAR : UseAnim.NONE;
   }

   @Override
   public void releaseUsing(ItemStack s, Level l, LivingEntity e, int left) {
      if (this.kind == Marks.MARE && l.isClientSide && e instanceof Player p && p.isLocalPlayer() && rope != null) {
         rope = null;
         p.setDeltaMovement(p.getDeltaMovement().scale(1.18).add(0, 0.22, 0)); // solta com embalo
         return;
      }

      double pull = Math.min(1.0, (this.getUseDuration(s) - left) / 18.0);
      if (this.kind == Marks.VIDRO && pull > 0.2 && e instanceof ServerPlayer p) {
         Marks.shoot(p, pull);
      }
   }

   @Override
   public boolean hurtEnemy(ItemStack s, LivingEntity e, LivingEntity who) {
      if (who instanceof ServerPlayer p && this.damage > 0) {
         if (this.kind == Marks.BRASA) {
            e.setSecondsOnFire(4);
            Marks.heat(p, 1);
         }

         Marks.write(p, e, this.kind);
      }

      return true;
   }

   @Override
   public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) {
      return slot || a.getItem() != b.getItem();
   }

   @Override
   public boolean canBeHurtBy(DamageSource d) {
      return false;
   }

   @Override
   public int getEnchantmentValue() {
      return 0;
   }

   @Override
   public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
      t.add(Component.literal("§6§oMítico"));
      for (String n : this.notes) {
         t.add(Component.literal("§7" + n));
      }

      t.add(Component.literal("§8Escreve a palavra " + Marks.NAMES[this.kind] + ". Palavras diferentes no mesmo alvo explodem"));
   }

   @Override
   public void initializeClient(Consumer<IClientItemExtensions> c) {
      c.accept(com.avisnetwork.glyphmagic.client.ItemLook.INSTANCE);
   }
}
