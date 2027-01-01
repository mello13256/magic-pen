package com.avisnetwork.glyphmagic.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/** Um efeito visual para o cliente desenhar. */
public final class FxMsg {
   public static final int ORB = 0, CIRCLE = 1, BEAM = 2, BOLT = 3, SLASH = 4, SHOCK = 5, DOME = 6, PILLAR = 7, WHIRL = 8, HOLE = 9, BURST = 10, ROPE = 11,
      THREAD = 12, AURA = 13, CRYSTAL = 14, TENDRIL = 15, WINGS = 16, DRAGON = 17, SWORD = 18, SHAKE = 19, ROCK = 20, CLOUD = 21, ZONE = 22, FIST = 23, MOON = 24, GHOST = 25, DISC = 26, CHAIN = 27, FIELD = 28, EYE = 29, TRAIN = 30, VOLCANO = 31, WHALE = 32, TRAP = 33, ITEM = 34, MODEL = 35, AURORA = 36;
   public int id;
   public int kind;
   /** Entidade em que o efeito gruda, e a segunda ponta (ou -1). */
   public int ea = -1;
   public int eb = -1;
   public Vec3 a = Vec3.ZERO;
   public Vec3 b = Vec3.ZERO;
   public float size = 1.0F;
   public float p;
   public int c1;
   public int c2;
   public int ticks = 20;
   /** 0: cor normal; 1: tudo em verdete; 2: so os detalhes. */
   public int jade;

   public void encode(FriendlyByteBuf o) {
      o.writeVarInt(this.id);
      o.writeByte(this.kind | this.jade << 6);
      o.writeInt(this.ea);
      o.writeInt(this.eb);
      vec(o, this.a);
      vec(o, this.b);
      o.writeFloat(this.size);
      o.writeFloat(this.p);
      o.writeInt(this.c1);
      o.writeInt(this.c2);
      o.writeVarInt(this.ticks);
   }

   public static FxMsg decode(FriendlyByteBuf i) {
      FxMsg m = new FxMsg();
      m.id = i.readVarInt();
      int k = i.readUnsignedByte();
      m.kind = k & 63;
      m.jade = k >> 6;
      m.ea = i.readInt();
      m.eb = i.readInt();
      m.a = vec(i);
      m.b = vec(i);
      m.size = i.readFloat();
      m.p = i.readFloat();
      m.c1 = i.readInt();
      m.c2 = i.readInt();
      m.ticks = i.readVarInt();
      return m;
   }

   static void vec(FriendlyByteBuf o, Vec3 v) {
      o.writeDouble(v.x);
      o.writeDouble(v.y);
      o.writeDouble(v.z);
   }

   static Vec3 vec(FriendlyByteBuf i) {
      return new Vec3(i.readDouble(), i.readDouble(), i.readDouble());
   }

   /** Leva um efeito para outro lugar (pos != null) ou acaba com ele. */
   public record Move(int id, Vec3 pos, Vec3 b) {
      public void encode(FriendlyByteBuf o) {
         o.writeVarInt(this.id);
         o.writeBoolean(this.pos != null);
         if (this.pos != null) {
            vec(o, this.pos);
            vec(o, this.b);
         }
      }

      public static Move decode(FriendlyByteBuf i) {
         int id = i.readVarInt();
         return i.readBoolean() ? new Move(id, vec(i), vec(i)) : new Move(id, null, null);
      }
   }
}
