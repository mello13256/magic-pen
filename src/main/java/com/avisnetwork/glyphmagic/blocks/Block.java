package com.avisnetwork.glyphmagic.blocks;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Um bloquinho do criador de magias: um tipo, um numero, uma escolha e, as vezes, blocos dentro. */
public final class Block {
   public enum Kind {
      PROJETIL("Lançar bola", "onde acertar:", 0x3D7DE0, 1, 3, 2, true, 6, Pick.RUNA, "velocidade", "Uma bola do elemento escolhido voa para a frente. O que estiver dentro acontece onde ela bater."),
      FEIXE("Disparar feixe", "onde bater:", 0x3D7DE0, 8, 48, 24, true, 7, Pick.RUNA, "alcance", "Um feixe instantâneo. O que estiver dentro acontece onde ele bater."),
      CEU("Cair do céu", "onde cair:", 0x3D7DE0, 1, 3, 2, true, 8, Pick.RUNA, "velocidade", "Uma bola cai do céu em cima da mira."),
      MIM("Em mim", "faça:", 0x3D7DE0, 0, 0, 0, true, 0, Pick.NADA, "", "O que estiver dentro acontece em você."),
      AREA("Para todos em volta", "faça em cada um:", 0x3D7DE0, 2, 10, 5, true, 6, Pick.NADA, "raio", "O que estiver dentro acontece em cada inimigo por perto."),
      ESPERAR("Esperar", "", 0xE0982F, 1, 50, 10, false, 0, Pick.NADA, "décimos de segundo", "Pausa antes do próximo bloco."),
      REPETIR("Repetir", "", 0xE0982F, 2, 10, 3, true, 0, Pick.NADA, "vezes", "Faz tudo o que está dentro de novo e de novo."),
      ESPALHAR("Espalhar em leque", "", 0xE0982F, 2, 9, 3, true, 0, Pick.NADA, "cópias", "Faz o que está dentro várias vezes ao mesmo tempo, abrindo em leque."),
      SE("Se", "", 0xE0982F, 0, 0, 0, true, 0, Pick.CONDICAO, "", "Só faz o que está dentro se a condição valer."),
      DANO("Machucar", "", 0xD6453D, 1, 10, 5, false, 5, Pick.RUNA, "força", "Dano do elemento escolhido em quem foi atingido."),
      EXPLODIR("Explodir", "", 0xD6453D, 2, 7, 3, false, 9, Pick.RUNA, "tamanho", "Explosão do elemento escolhido naquele lugar."),
      CONGELAR("Congelar", "", 0xD6453D, 1, 6, 3, false, 7, Pick.NADA, "segundos", "Vira estátua de gelo."),
      EMPURRAR("Empurrar", "", 0x2FA86B, 1, 5, 2, false, 2, Pick.NADA, "força", "Joga para longe."),
      PUXAR("Puxar para cá", "", 0x2FA86B, 1, 5, 2, false, 2, Pick.NADA, "força", "Traz para perto do lugar do impacto (ou de você)."),
      LEVANTAR("Jogar para cima", "", 0x2FA86B, 1, 5, 2, false, 2, Pick.NADA, "força", "Lança para o alto."),
      CURAR("Curar", "", 0x2FA86B, 1, 10, 4, false, 7, Pick.NADA, "corações", "Cura. Dentro de Em mim, cura você; fora, cura você também."),
      TELEPORTAR("Me levar até ali", "", 0x2FA86B, 0, 0, 0, false, 10, Pick.NADA, "", "Você aparece no lugar do impacto."),
      ESCUDO("Me proteger", "", 0x2FA86B, 2, 8, 4, false, 10, Pick.NADA, "corações", "Corações extras por meio minuto."),
      MAGIA("Conjurar magia", "", 0xA04BD6, 0, 0, 0, false, 0, Pick.MAGIA, "", "Solta ali qualquer magia do tomo, inteira.");

      public final String title, inner, unit, help;
      public final int color, min, max, start, cost;
      public final boolean nest;
      public final Pick pick;

      Kind(String title, String inner, int color, int min, int max, int start, boolean nest, int cost, Pick pick, String unit, String help) {
         this.title = title;
         this.inner = inner;
         this.color = color;
         this.min = min;
         this.max = max;
         this.start = start;
         this.nest = nest;
         this.cost = cost;
         this.pick = pick;
         this.unit = unit;
         this.help = help;
      }
   }

   public enum Pick {
      NADA, RUNA, CONDICAO, MAGIA
   }

   public static final String[] CONDITIONS = {"acertou alguém", "estou com pouca vida", "é noite", "estou no ar", "sorte (metade das vezes)", "ele está queimando", "ele está congelado"};
   public final Kind kind;
   public int n;
   public String choice;
   public final List<Block> inside = new ArrayList<>();

   public Block(Kind kind) {
      this.kind = kind;
      this.n = kind.start;
      this.choice = switch (kind.pick) {
         case NADA -> "";
         case RUNA -> "F";
         case CONDICAO -> "0";
         case MAGIA -> "F";
      };
   }

   public CompoundTag write() {
      CompoundTag t = new CompoundTag();
      t.putString("t", this.kind.name());
      t.putInt("n", this.n);
      t.putString("c", this.choice);
      if (!this.inside.isEmpty()) {
         t.put("d", writeAll(this.inside));
      }

      return t;
   }

   public static ListTag writeAll(List<Block> l) {
      ListTag r = new ListTag();
      l.forEach(b -> r.add(b.write()));
      return r;
   }

   public static List<Block> readAll(ListTag l, int depth, int[] budget) {
      List<Block> r = new ArrayList<>();
      for (Tag x : l) {
         if (x instanceof CompoundTag t && depth < 7 && budget[0]-- > 0) {
            try {
               Block b = new Block(Kind.valueOf(t.getString("t")));
               b.n = Math.max(b.kind.min, Math.min(b.kind.max, t.getInt("n")));
               b.choice = t.getString("c");
               if (b.kind.nest) {
                  b.inside.addAll(readAll(t.getList("d", Tag.TAG_COMPOUND), depth + 1, budget));
               }

               r.add(b);
            } catch (IllegalArgumentException e) {
               // bloco que esta versao nao conhece: ignora
            }
         }
      }

      return r;
   }
}
