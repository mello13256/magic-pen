package com.avisnetwork.glyphmagic.blocks;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.magic.Runner;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Uma magia montada com blocos. */
public final class Program {
   public String name = "Minha magia";
   public int color = 0xE43FCB;
   /** De 0,1 a 1: so da para enfraquecer ou voltar ao normal. */
   public double power = 1.0;
   public final List<Block> blocks = new ArrayList<>();

   public static Program read(CompoundTag t) {
      if (t == null) {
         return null;
      }

      Program p = new Program();
      p.name = t.getString("nome");
      if (p.name.isBlank()) {
         p.name = "Minha magia";
      } else if (p.name.length() > 32) {
         p.name = p.name.substring(0, 32);
      }

      p.color = t.getInt("cor") & 0xFFFFFF;
      p.power = t.contains("forca") ? Math.max(0.1, Math.min(1.0, t.getDouble("forca"))) : 1.0;
      p.blocks.addAll(Block.readAll(t.getList("blocos", Tag.TAG_COMPOUND), 0, new int[]{80}));
      return p.blocks.isEmpty() ? null : p;
   }

   public CompoundTag write() {
      CompoundTag t = new CompoundTag();
      t.putString("nome", this.name);
      t.putInt("cor", this.color);
      t.putDouble("forca", this.power);
      t.put("blocos", Block.writeAll(this.blocks));
      return t;
   }

   private Set<Rune> runes() {
      Set<Rune> s = new HashSet<>();
      collect(this.blocks, s);
      return s;
   }

   private static void collect(List<Block> l, Set<Rune> s) {
      for (Block b : l) {
         if (b.kind.pick == Block.Pick.RUNA && !b.choice.isEmpty() && Rune.of(b.choice.charAt(0)) != null) {
            s.add(Rune.of(b.choice.charAt(0)));
         } else if (b.kind.pick == Block.Pick.MAGIA && Formula.of(b.choice) != null) {
            s.addAll(Formula.of(b.choice).runes);
         }

         collect(b.inside, s);
      }
   }

   public boolean known(Mage m) {
      return this.runes().stream().allMatch(m::knows);
   }

   /** A formula que empresta cor e som para a magia. */
   public Formula look() {
      Set<Rune> s = this.runes();
      return Formula.of(String.valueOf(s.isEmpty() ? 'A' : s.stream().sorted().findFirst().get().letter));
   }

   public double cost() {
      return Math.max(6.0, Math.min(110.0, cost(this.blocks) * (0.35 + 0.65 * this.power)));
   }

   private static double cost(List<Block> l) {
      double s = 0.0;
      for (Block b : l) {
         double own = b.kind.cost * (b.kind.max > b.kind.min && b.kind.cost > 0 ? 0.6 + 0.8 * (b.n - b.kind.min) / (b.kind.max - b.kind.min) : 1.0);
         if (b.kind == Block.Kind.MAGIA && Formula.of(b.choice) != null) {
            own = Formula.of(b.choice).cost();
         }

         double in = cost(b.inside);
         double k = switch (b.kind) {
            case REPETIR, ESPALHAR -> 1.0 + (b.n - 1) * 0.75;
            case AREA -> 1.8;
            case SE -> 0.8;
            default -> 1.0;
         };
         s += own + in * k;
      }

      return s;
   }

   public void run(Cast c) {
      new Runner(this, c).start();
   }
}
