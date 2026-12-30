package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.spell.Spell;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.network.chat.MutableComponent;

/** Um feitico: a magia base e ate duas infusoes diferentes. A ordem da base importa, a das infusoes nao. */
public record Formula(Spell core, List<Spell> infusions) {
   public static final int MAX = 3;

   public Formula {
      infusions = infusions.stream().filter(s -> s != core).distinct().sorted().limit(MAX - 1).toList();
   }

   public static Formula of(List<Spell> spells) {
      return new Formula(spells.get(0), spells.subList(1, spells.size()));
   }

   /** Nulo quando a base nao existe; infusoes invalidas sao ignoradas. */
   public static Formula fromIndices(int core, int second, int third) {
      Spell base = Spell.byIndex(core);
      if (base == null) {
         return null;
      }

      List<Spell> extra = new ArrayList<>();
      for (int i : new int[]{second, third}) {
         if (Spell.byIndex(i) != null) {
            extra.add(Spell.byIndex(i));
         }
      }

      return new Formula(base, extra);
   }

   public boolean has(Spell s) {
      return this.infusions.contains(s);
   }

   public Formula without(Spell s) {
      return new Formula(this.core, this.infusions.stream().filter(i -> i != s).toList());
   }

   public Formula with(Collection<Spell> more) {
      List<Spell> all = new ArrayList<>(this.infusions);
      for (Spell s : more) {
         if (all.size() < MAX - 1 && s != this.core && !all.contains(s)) {
            all.add(s);
         }
      }

      return new Formula(this.core, all);
   }

   public List<Spell> all() {
      List<Spell> l = new ArrayList<>();
      l.add(this.core);
      l.addAll(this.infusions);
      return l;
   }

   public MutableComponent displayName() {
      MutableComponent n = this.core.displayName();
      for (Spell s : this.infusions) {
         n = n.append(" ").append(s.epithet());
      }

      return n;
   }

   /** Cor da base puxada para a media das infusoes. */
   public int color() {
      if (this.infusions.isEmpty()) {
         return this.core.color();
      }

      int out = 0;
      for (int shift = 0; shift <= 16; shift += 8) {
         double mix = 0.0;
         for (Spell s : this.infusions) {
            mix += (s.color() >> shift & 0xFF) / (double)this.infusions.size();
         }

         out |= (int)((this.core.color() >> shift & 0xFF) * 0.55 + mix * 0.45) << shift;
      }

      return out;
   }

   /** Espera, em ticks, que cada magia usada sofre: combinar custa um pouco mais. */
   public int cooldownTicks(Spell s) {
      return (int)(s.cooldownSeconds() * 20 * (1.0 + 0.25 * this.infusions.size()));
   }
}
