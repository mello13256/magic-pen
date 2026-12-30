package com.avisnetwork.glyphmagic.custom;

public enum CustomEffect {
   FIRE("fire", 16738847, true),
   ICE("ice", 10414335, true),
   LIGHTNING("lightning", 9427199, true),
   DAMAGE("damage", 13843002, true),
   HEAL("heal", 6094714, false),
   PUSH("push", 12121552, true),
   PULL("pull", 10124543, true),
   TELEPORT("teleport", 12739839, false),
   LIGHT("light", 16773544, false),
   GROW("grow", 10215773, false),
   EXPLODE("explode", 16751164, true),
   LEVITATE("levitate", 15128319, true),
   SHIELD("shield", 6269183, false);

   private final String id;
   private final int color;
   private final boolean harmful;

   CustomEffect(String id, int color, boolean harmful) {
      this.id = id;
      this.color = color;
      this.harmful = harmful;
   }

   public String id() {
      return this.id;
   }

   public int color() {
      return this.color;
   }

   public boolean harmful() {
      return this.harmful;
   }

   public static CustomEffect byIndex(int i) {
      CustomEffect[] v = values();
      return i >= 0 && i < v.length ? v[i] : null;
   }

   public static CustomEffect byId(String id) {
      for (CustomEffect e : values()) {
         if (e.id.equals(id)) {
            return e;
         }
      }

      return null;
   }
}
