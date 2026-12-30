package com.avisnetwork.glyphmagic.custom;

public enum PartType {
   SHOOT("shoot", OptionKind.PROJECTILE, "projectile", "variant", new String[]{"normal", "charged"}, null, 0, 0, 0, false, 0, false),
   STATUS("status", OptionKind.EFFECT, "effect", "on", new String[]{"targets", "self", "both"}, "level", 1, 5, 1, true, 10, false),
   SUMMON("summon", OptionKind.MOB, "mob", "side", new String[]{"ally", "hostile"}, "count", 1, 8, 2, true, 20, false),
   PLACE(
      "place", OptionKind.BLOCK, "block", "shape", new String[]{"single", "wall", "pillar", "ring", "dome", "sphere", "floor"}, null, 0, 0, 0, false, 0, true
   ),
   TRANSFORM("transform", OptionKind.BLOCK, "to", null, null, null, 0, 0, 0, false, 0, true),
   DAMAGE("damage", null, null, "damageType", new String[]{"magic", "fire", "freeze", "lightning"}, null, 0, 0, 0, false, 0, false),
   ELEMENTAL("elemental", null, null, "element", new String[]{"fire", "freeze", "lightning", "explosion"}, "power", 1, 8, 2, false, 0, false),
   MOVEMENT("movement", null, null, "move", new String[]{"push", "pull", "launch", "teleport", "swap", "dash"}, null, 0, 0, 0, false, 0, false),
   UTILITY(
      "utility",
      null,
      null,
      "action",
      new String[]{"heal", "feed", "mine", "bonemeal", "light", "extinguish", "drain", "water", "lava", "shield"},
      null,
      0,
      0,
      0,
      false,
      0,
      false
   ),
   WORLD("world", null, null, "change", new String[]{"clear", "rain", "thunder", "day", "night"}, null, 0, 0, 0, false, 0, false);

   public static final int STATUS_TARGETS = 0;
   public static final int STATUS_SELF = 1;
   public static final int STATUS_BOTH = 2;
   public static final int SIDE_ALLY = 0;
   public static final int SIDE_HOSTILE = 1;
   public static final int SHAPE_SINGLE = 0;
   public static final int SHAPE_WALL = 1;
   public static final int SHAPE_PILLAR = 2;
   public static final int SHAPE_RING = 3;
   public static final int SHAPE_DOME = 4;
   public static final int SHAPE_SPHERE = 5;
   public static final int SHAPE_FLOOR = 6;
   public static final int DMG_MAGIC = 0;
   public static final int DMG_FIRE = 1;
   public static final int DMG_FREEZE = 2;
   public static final int DMG_LIGHTNING = 3;
   public static final int EL_FIRE = 0;
   public static final int EL_FREEZE = 1;
   public static final int EL_LIGHTNING = 2;
   public static final int EL_EXPLOSION = 3;
   public static final int MOVE_PUSH = 0;
   public static final int MOVE_PULL = 1;
   public static final int MOVE_LAUNCH = 2;
   public static final int MOVE_TELEPORT = 3;
   public static final int MOVE_SWAP = 4;
   public static final int MOVE_DASH = 5;
   public static final int UT_HEAL = 0;
   public static final int UT_FEED = 1;
   public static final int UT_MINE = 2;
   public static final int UT_BONEMEAL = 3;
   public static final int UT_LIGHT = 4;
   public static final int UT_EXTINGUISH = 5;
   public static final int UT_DRAIN = 6;
   public static final int UT_WATER = 7;
   public static final int UT_LAVA = 8;
   public static final int UT_SHIELD = 9;
   public static final int WORLD_CLEAR = 0;
   public static final int WORLD_RAIN = 1;
   public static final int WORLD_THUNDER = 2;
   public static final int WORLD_DAY = 3;
   public static final int WORLD_NIGHT = 4;
   public static final int VARIANT_NORMAL = 0;
   public static final int VARIANT_CHARGED = 1;
   public static final int SECONDS_MIN = 1;
   public static final int SECONDS_MAX = 60;
   private final String id;
   public final OptionKind registry;
   public final String idKey;
   public final String modeKey;
   public final String[] modes;
   public final String levelKey;
   public final int levelMin;
   public final int levelMax;
   public final int levelDefault;
   public final boolean usesSeconds;
   public final int secondsDefault;
   public final boolean usesPermanent;

   PartType(
      String id,
      OptionKind registry,
      String idKey,
      String modeKey,
      String[] modes,
      String levelKey,
      int levelMin,
      int levelMax,
      int levelDefault,
      boolean usesSeconds,
      int secondsDefault,
      boolean usesPermanent
   ) {
      this.id = id;
      this.registry = registry;
      this.idKey = idKey;
      this.modeKey = modeKey;
      this.modes = modes;
      this.levelKey = levelKey;
      this.levelMin = levelMin;
      this.levelMax = levelMax;
      this.levelDefault = levelDefault;
      this.usesSeconds = usesSeconds;
      this.secondsDefault = secondsDefault;
      this.usesPermanent = usesPermanent;
   }

   public String id() {
      return this.id;
   }

   public int modeCount() {
      return this.modes == null ? 0 : this.modes.length;
   }

   public String modeName(int mode) {
      return this.modes != null && mode >= 0 && mode < this.modes.length ? this.modes[mode] : "";
   }

   public int modeIndex(String name) {
      if (this.modes != null && name != null) {
         for (int i = 0; i < this.modes.length; i++) {
            if (this.modes[i].equals(name)) {
               return i;
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   public boolean usesFrom() {
      return this == TRANSFORM;
   }

   public static boolean destructive(SpellPart p) {
      if (p.type == TRANSFORM) {
         return true;
      } else {
         return p.type != UTILITY ? false : p.mode == 2 || p.mode == 6 || p.mode == 8;
      }
   }

   public static PartType byIndex(int i) {
      PartType[] v = values();
      return i >= 0 && i < v.length ? v[i] : null;
   }

   public static PartType byId(String id) {
      for (PartType t : values()) {
         if (t.id.equals(id)) {
            return t;
         }
      }

      return null;
   }
}
