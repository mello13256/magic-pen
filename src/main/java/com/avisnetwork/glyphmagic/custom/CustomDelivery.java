package com.avisnetwork.glyphmagic.custom;

public enum CustomDelivery {
   PROJECTILE("projectile"),
   BEAM("beam"),
   SELF("self"),
   AREA("area"),
   TARGET("target"),
   RAIN("rain"),
   CONE("cone"),
   RING("ring");

   private final String id;

   CustomDelivery(String id) {
      this.id = id;
   }

   public String id() {
      return this.id;
   }

   public static CustomDelivery byIndex(int i) {
      CustomDelivery[] v = values();
      return i >= 0 && i < v.length ? v[i] : null;
   }

   public static CustomDelivery byId(String id) {
      for (CustomDelivery d : values()) {
         if (d.id.equals(id)) {
            return d;
         }
      }

      return null;
   }
}
