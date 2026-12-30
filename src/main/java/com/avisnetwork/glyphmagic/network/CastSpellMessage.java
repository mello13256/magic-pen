package com.avisnetwork.glyphmagic.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/** Pedido de conjuracao: a base, ate duas infusoes (-1 = nenhuma) e a precisao do desenho. */
public final class CastSpellMessage {
   public static final int FIZZLE = -1;
   public static final int CUSTOM_BASE = 64;
   public final int spell;
   public final int second;
   public final int third;
   public final float score;
   public final Vec3 look;
   public final Vec3 hand;

   public CastSpellMessage(int spell, int second, int third, float score, Vec3 look, Vec3 hand) {
      this.spell = spell;
      this.second = second;
      this.third = third;
      this.score = score;
      this.look = look;
      this.hand = hand;
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeByte(this.spell);
      buf.writeByte(this.second);
      buf.writeByte(this.third);
      buf.writeFloat(this.score);
      vec(buf, this.look);
      vec(buf, this.hand);
   }

   public static CastSpellMessage decode(FriendlyByteBuf buf) {
      return new CastSpellMessage(buf.readByte(), buf.readByte(), buf.readByte(), buf.readFloat(), vec(buf), vec(buf));
   }

   static void vec(FriendlyByteBuf buf, Vec3 v) {
      buf.writeFloat((float)v.x);
      buf.writeFloat((float)v.y);
      buf.writeFloat((float)v.z);
   }

   static Vec3 vec(FriendlyByteBuf buf) {
      return new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat());
   }
}
