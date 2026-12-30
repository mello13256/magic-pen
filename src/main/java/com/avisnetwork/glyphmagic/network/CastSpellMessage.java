package com.avisnetwork.glyphmagic.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

public final class CastSpellMessage {
   public static final int FIZZLE = -1;
   public static final int CUSTOM_BASE = 64;
   public static final String CHANNEL = "cast";
   public final int spell;
   public final Vec3 look;
   public final Vec3 hand;

   public CastSpellMessage(int spell, Vec3 look, Vec3 hand) {
      this.spell = spell;
      this.look = look;
      this.hand = hand;
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeByte(this.spell);
      buf.writeFloat((float)this.look.f_82479_);
      buf.writeFloat((float)this.look.f_82480_);
      buf.writeFloat((float)this.look.f_82481_);
      buf.writeFloat((float)this.hand.f_82479_);
      buf.writeFloat((float)this.hand.f_82480_);
      buf.writeFloat((float)this.hand.f_82481_);
   }

   public static CastSpellMessage decode(FriendlyByteBuf buf) {
      int spell = buf.readByte();
      Vec3 look = new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat());
      Vec3 hand = new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat());
      return new CastSpellMessage(spell, look, hand);
   }
}
