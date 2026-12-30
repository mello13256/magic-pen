package com.avisnetwork.glyphmagic.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/** Efeito visual grande, desenhado pelo cliente (esferas, buraco negro, portais, cortes, runas). */
public final class FxMessage {
   public static final int SPHERE = 0;
   public static final int HOLE = 1;
   public static final int DISC = 2;
   public static final int SLASH = 3;
   public static final int RUNE = 4;
   public static final int LINK = 5;
   public static final int SHOCK = 6;
   public final int type;
   public final int entity;
   public final int entity2;
   public final Vec3 pos;
   public final Vec3 dir;
   public final float radius;
   public final int color;
   public final int ticks;

   public FxMessage(int type, int entity, int entity2, Vec3 pos, Vec3 dir, float radius, int color, int ticks) {
      this.type = type;
      this.entity = entity;
      this.entity2 = entity2;
      this.pos = pos;
      this.dir = dir;
      this.radius = radius;
      this.color = color;
      this.ticks = ticks;
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeByte(this.type);
      buf.writeInt(this.entity);
      buf.writeInt(this.entity2);
      buf.writeDouble(this.pos.x);
      buf.writeDouble(this.pos.y);
      buf.writeDouble(this.pos.z);
      CastSpellMessage.vec(buf, this.dir);
      buf.writeFloat(this.radius);
      buf.writeInt(this.color);
      buf.writeVarInt(this.ticks);
   }

   public static FxMessage decode(FriendlyByteBuf buf) {
      return new FxMessage(
         buf.readByte(),
         buf.readInt(),
         buf.readInt(),
         new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
         CastSpellMessage.vec(buf),
         buf.readFloat(),
         buf.readInt(),
         buf.readVarInt()
      );
   }
}
