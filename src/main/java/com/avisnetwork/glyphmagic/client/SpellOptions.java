package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.client.MySounds.Entry;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.custom.OptionKind;
import com.avisnetwork.glyphmagic.custom.SoundIds;
import com.avisnetwork.glyphmagic.platform.Platform;
import com.avisnetwork.glyphmagic.spell.SpellRegistry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public final class SpellOptions {
   public static final String ALL_MODS = "";
   private static final Map<OptionKind, List<SpellOptions.Option>> LISTS = new EnumMap(OptionKind.class);
   private static final Map<String, SpellOptions.Option> BY_KEY = new HashMap();
   private static final Map<String, String> MOD_NAMES = new HashMap();
   private static final Set<String> UNTAMABLE = new HashSet(Arrays.asList(new String[]{"minecraft:ender_dragon", "minecraft:wither", "minecraft:warden"}));
   private static final Set<String> FOLLOWS_TARGET = new HashSet(
      Arrays.asList(new String[]{"minecraft:ghast", "minecraft:phantom", "minecraft:slime", "minecraft:magma_cube"})
   );

   private SpellOptions() {
   }

   private static String key(OptionKind kind, String id, int variant) {
      return kind.id() + "|" + id + "|" + variant;
   }

   public static List<SpellOptions.Option> all(OptionKind kind) {
      if (kind == OptionKind.SOUND) {
         List<SpellOptions.Option> own = mySounds();
         if (!own.isEmpty()) {
            List<SpellOptions.Option> l = new ArrayList(own);
            l.addAll(registry(kind));
            return l;
         }
      }

      return registry(kind);
   }

   private static List<SpellOptions.Option> registry(OptionKind kind) {
      List<SpellOptions.Option> l = (List<SpellOptions.Option>)LISTS.get(kind);
      if (l == null) {
         l = build(kind);
         if (l == null) {
            return Collections.emptyList();
         }

         LISTS.put(kind, l);

         for (SpellOptions.Option o : l) {
            BY_KEY.put(key(kind, o.id, o.variant), o);
         }
      }

      return l;
   }

   public static List<SpellOptions.Option> search(OptionKind kind, String query, String mod) {
      List<SpellOptions.Option> all = all(kind);
      String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
      boolean anyMod = mod == null || mod.isEmpty();
      if (q.isEmpty() && anyMod) {
         return all;
      }

      String[] words = q.isEmpty() ? new String[0] : q.split("\\s+");
      List<SpellOptions.Option> out = new ArrayList();

      label52:
      for (SpellOptions.Option o : all) {
         if (anyMod || o.mod.equals(mod)) {
            for (String w : words) {
               if (!o.search.contains(w)) {
                  continue label52;
               }
            }

            out.add(o);
         }
      }

      return out;
   }

   public static List<String> mods(OptionKind kind) {
      TreeMap<String, String> others = new TreeMap(String.CASE_INSENSITIVE_ORDER);
      boolean mc = false;
      boolean own = false;

      for (SpellOptions.Option o : all(kind)) {
         if (o.mod.equals("minecraft")) {
            mc = true;
         } else if (o.mod.equals("mysound")) {
            own = true;
         } else {
            others.put(modName(o.mod) + " " + o.mod, o.mod);
         }
      }

      List<String> out = new ArrayList();
      if (own) {
         out.add("mysound");
      }

      if (mc) {
         out.add("minecraft");
      }

      out.addAll(others.values());
      return out;
   }

   public static String modName(String mod) {
      if (mod == null || mod.isEmpty()) {
         return "";
      }

      if (mod.equals("mysound")) {
         return Mc.tr("custom.glyphmagic.my_sounds").getString();
      }

      String n = (String)MOD_NAMES.get(mod);
      if (n == null) {
         String found = mod.equals("minecraft") ? "Minecraft" : (Platform.get() == null ? null : Platform.get().modName(mod));
         n = found != null && !found.isEmpty() ? found : Character.toUpperCase(mod.charAt(0)) + mod.substring(1);
         MOD_NAMES.put(mod, n);
      }

      return n;
   }

   public static boolean modInstalled(String mod) {
      return mod.equals("minecraft") || mod.equals("mysound") || Platform.get() != null && Platform.get().modName(mod) != null;
   }

   public static SpellOptions.Option find(OptionKind kind, String id, int variant) {
      if (kind == OptionKind.SOUND && SoundIds.isLocal(id)) {
         for (SpellOptions.Option o : mySounds()) {
            if (o.id.equals(id)) {
               return o;
            }
         }

         return null;
      } else {
         registry(kind);
         SpellOptions.Option o = (SpellOptions.Option)BY_KEY.get(key(kind, id, variant));
         return o != null ? o : (SpellOptions.Option)BY_KEY.get(key(kind, id, 0));
      }
   }

   private static List<SpellOptions.Option> mySounds() {
      List<SpellOptions.Option> out = new ArrayList();

      for (Entry e : MySounds.list()) {
         out.add(new SpellOptions.Option(OptionKind.SOUND, e.id(), 0, Mc.lit("♪ " + e.name), null, -1));
      }

      return out;
   }

   public static boolean exists(OptionKind kind, String id) {
      if (id == null || id.isEmpty()) {
         return false;
      } else if (kind == OptionKind.SOUND && SoundIds.isCustom(id)) {
         return SoundIds.isHashed(id) ? MySounds.byHash(SoundIds.hash(id)) != null : MySounds.exists(id);
      } else if (kind != OptionKind.PROJECTILE && kind != OptionKind.MOB) {
         return SpellRegistry.exists(kind, id);
      } else {
         return registry(kind).isEmpty() ? SpellRegistry.entity(id) != null : find(kind, id, 0) != null;
      }
   }

   public static Component name(OptionKind kind, String id, int variant) {
      SpellOptions.Option o = id != null && !id.isEmpty() ? find(kind, id, variant) : null;
      if (o != null) {
         return o.name;
      } else {
         return kind != OptionKind.PARTICLE || id != null && !id.isEmpty() && !"minecraft:dust".equals(id)
            ? Mc.lit(id != null && !id.isEmpty() ? id : "?")
            : Mc.tr("custom.glyphmagic.particle.dust");
      }
   }

   private static List<SpellOptions.Option> build(OptionKind kind) {
      List<SpellOptions.Option> out = new ArrayList();
      switch (kind) {
         case PROJECTILE:
         case MOB:
            Level level = Minecraft.getInstance().level;
            if (level == null) {
               return null;
            }

            classifyEntities(level);
            return (List<SpellOptions.Option>)LISTS.get(kind);
         case EFFECT:
            for (String id : SpellRegistry.effectIds()) {
               MobEffect e = SpellRegistry.effect(id);
               if (e != null) {
                  out.add(new SpellOptions.Option(kind, id, 0, e.getDisplayName(), null, e.getColor() & 16777215));
               }
            }
            break;
         case BLOCK:
            for (String id : SpellRegistry.blockIds()) {
               Block b = SpellRegistry.block(id);
               if (b != null && !id.endsWith(":air") && !id.endsWith("_air")) {
                  out.add(new SpellOptions.Option(kind, id, 0, b.getName(), icon(new ItemStack(b)), -1));
               }
            }
            break;
         case PARTICLE:
            out.add(new SpellOptions.Option(kind, "minecraft:dust", 0, Mc.tr("custom.glyphmagic.particle.dust"), null, -1));

            for (String id : SpellRegistry.particleIds()) {
               if (!"minecraft:dust".equals(id) && SpellRegistry.usableParticle(id)) {
                  out.add(new SpellOptions.Option(kind, id, 0, Mc.lit(pretty(id)), null, -1));
               }
            }
            break;
         case SOUND:
            for (String id : SpellRegistry.soundIds()) {
               String ns = id.substring(0, id.indexOf(58));
               String path = id.substring(id.indexOf(58) + 1);
               out.add(new SpellOptions.Option(kind, id, 0, Mc.lit("minecraft".equals(ns) ? path : ns + ": " + path), null, -1));
            }
      }

      sortByName(out, kind == OptionKind.PARTICLE ? 1 : 0);
      return out;
   }

   private static void sortByName(List<SpellOptions.Option> l, int keep) {
      List<SpellOptions.Option> tail = new ArrayList(l.subList(keep, l.size()));
      tail.sort((a, b) -> a.name.getString().compareToIgnoreCase(b.name.getString()));

      for (int i = 0; i < tail.size(); i++) {
         l.set(keep + i, (SpellOptions.Option)tail.get(i));
      }
   }

   private static void classifyEntities(Level level) {
      List<SpellOptions.Option> projectiles = new ArrayList();
      List<SpellOptions.Option> mobs = new ArrayList();

      for (String id : SpellRegistry.entityIds()) {
         EntityType<?> type = SpellRegistry.entity(id);
         if (type != null && type.canSummon()) {
            Entity e;
            try {
               e = Mc.create((EntityType<Entity>)type, level);
            } catch (Throwable t) {
               GlyphMagic.LOGGER.debug("Could not inspect entity type {}: {}", id, t.toString());
               continue;
            }

            if (e instanceof Projectile) {
               projectiles.add(new SpellOptions.Option(OptionKind.PROJECTILE, id, 0, type.getDescription(), icon(projectileIcon(id)), -1));
               if ("minecraft:wither_skull".equals(id)) {
                  projectiles.add(
                     new SpellOptions.Option(OptionKind.PROJECTILE, id, 1, Mc.tr("custom.glyphmagic.blue_wither_skull"), icon(projectileIcon(id)), -1)
                  );
               }
            } else if (e instanceof Mob) {
               mobs.add(
                  new SpellOptions.Option(
                     OptionKind.MOB,
                     id,
                     0,
                     type.getDescription(),
                     icon(item(id + "_spawn_egg")),
                     -1,
                     canBeAlly(id, (Mob)e) ? null : Mc.tr("custom.glyphmagic.cant_tame")
                  )
               );
            }
         }
      }

      sortByName(projectiles, 0);
      sortByName(mobs, 0);
      LISTS.put(OptionKind.PROJECTILE, projectiles);
      LISTS.put(OptionKind.MOB, mobs);

      for (SpellOptions.Option o : projectiles) {
         BY_KEY.put(key(OptionKind.PROJECTILE, o.id, o.variant), o);
      }

      for (SpellOptions.Option o : mobs) {
         BY_KEY.put(key(OptionKind.MOB, o.id, o.variant), o);
      }
   }

   private static boolean canBeAlly(String id, Mob mob) {
      if (UNTAMABLE.contains(id)) {
         return false;
      }

      if (mob instanceof Enemy && !(mob instanceof PathfinderMob) && !FOLLOWS_TARGET.contains(id)) {
         try {
            return mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED);
         } catch (RuntimeException e) {
            return false;
         }
      } else {
         return true;
      }
   }

   public static boolean tameable(String mobId) {
      SpellOptions.Option o = find(OptionKind.MOB, mobId, 0);
      return o == null || o.note == null;
   }

   private static ItemStack projectileIcon(String id) {
      ItemStack same = item(id);
      if (same != null) {
         return same;
      } else {
         String path = id.substring(id.indexOf(58) + 1);
         if (path.contains("fireball") && !path.contains("dragon")) {
            return item("minecraft:fire_charge");
         } else if (path.equals("wither_skull")) {
            return item("minecraft:wither_skeleton_skull");
         } else if (path.equals("dragon_fireball")) {
            return item("minecraft:dragon_breath");
         } else if (path.equals("shulker_bullet")) {
            return item("minecraft:shulker_shell");
         } else if (path.equals("potion") || path.contains("splash_potion")) {
            return item("minecraft:splash_potion");
         } else if (path.equals("eye_of_ender")) {
            return item("minecraft:ender_eye");
         } else if (path.contains("wind_charge")) {
            return item("minecraft:wind_charge");
         } else {
            return path.equals("llama_spit") ? item("minecraft:llama_spawn_egg") : null;
         }
      }
   }

   private static ItemStack item(String id) {
      Item i = SpellRegistry.item(id);
      return i != null && i != Items.AIR ? new ItemStack(i) : null;
   }

   private static ItemStack icon(ItemStack s) {
      return s != null && !s.isEmpty() ? s : null;
   }

   private static String pretty(String id) {
      int c = id.indexOf(58);
      String ns = id.substring(0, c);
      String path = id.substring(c + 1);
      StringBuilder b = new StringBuilder();

      for (String w : path.split("[_/.]")) {
         if (!w.isEmpty()) {
            if (b.length() > 0) {
               b.append(' ');
            }

            b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
         }
      }

      return "minecraft".equals(ns) ? b.toString() : b + " (" + ns + ")";
   }

   public static final class Option {
      public final OptionKind kind;
      public final String id;
      public final int variant;
      public final Component name;
      public final ItemStack icon;
      public final int color;
      public final String mod;
      public final Component note;
      final String search;

      Option(OptionKind kind, String id, int variant, Component name, ItemStack icon, int color) {
         this(kind, id, variant, name, icon, color, null);
      }

      Option(OptionKind kind, String id, int variant, Component name, ItemStack icon, int color, Component note) {
         this.kind = kind;
         this.id = id;
         this.variant = variant;
         this.name = name;
         this.icon = icon;
         this.color = color;
         this.note = note;
         int c = id.indexOf(58);
         this.mod = c > 0 ? id.substring(0, c) : "minecraft";
         this.search = (name.getString() + " " + id + " " + SpellOptions.modName(this.mod)).toLowerCase(Locale.ROOT);
      }
   }
}
