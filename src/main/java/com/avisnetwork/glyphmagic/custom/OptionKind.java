package com.avisnetwork.glyphmagic.custom;

public enum OptionKind {
   PROJECTILE("projectile"),
   EFFECT("effect"),
   MOB("mob"),
   BLOCK("block"),
   PARTICLE("particle"),
   SOUND("sound");

   private final String id;

   OptionKind(String id) {
      this.id = id;
   }

   public String id() {
      return this.id;
   }
}
