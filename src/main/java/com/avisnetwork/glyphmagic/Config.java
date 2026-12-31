package com.avisnetwork.glyphmagic;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
   public static final ForgeConfigSpec SPEC;
   public static final ForgeConfigSpec.DoubleValue DAMAGE;
   public static final ForgeConfigSpec.DoubleValue REGEN;
   public static final ForgeConfigSpec.BooleanValue MANA;
   public static final ForgeConfigSpec.BooleanValue PVP;
   public static final ForgeConfigSpec.BooleanValue BREAK;
   public static final ForgeConfigSpec.BooleanValue GIFT;
   public static final ForgeConfigSpec.BooleanValue SNAP;
   public static final ForgeConfigSpec.BooleanValue RIFTS;

   private Config() {
   }

   static {
      ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
      DAMAGE = b.comment("Multiplica o dano de todas as magias").defineInRange("dano", 1.0, 0.1, 10.0);
      REGEN = b.comment("Velocidade com que a mana volta").defineInRange("regeneracao_de_mana", 1.0, 0.1, 20.0);
      MANA = b.comment("Magias gastam mana?").define("usar_mana", true);
      PVP = b.comment("Magias machucam outros jogadores?").define("machucar_jogadores", true);
      BREAK = b.comment("Magias grandes quebram blocos de verdade?").define("quebrar_blocos", false);
      GIFT = b.comment("Todo jogador novo ganha o Grimório Velino").define("dar_tomo", true);
      SNAP = b.comment("Gravar feitico pode quebrar o item? (desligado: no maximo falha)").define("gravura_quebra_item", true);
      RIFTS = b.comment("Rasgos podem abrir sozinhos perto dos jogadores a noite?").define("rasgos_noturnos", true);
      SPEC = b.build();
   }
}
