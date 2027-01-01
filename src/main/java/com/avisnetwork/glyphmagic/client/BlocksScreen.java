package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.blocks.Block;
import com.avisnetwork.glyphmagic.blocks.Program;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.Net;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Oficina: monta magias arrastando blocos, encaixando um no outro. */
public final class BlocksScreen extends Screen {
   private static final int[] COLORS = {0xE43FCB, 0xFF6A14, 0xFFCB4F, 0x5FE0B4, 0x4FC3FF, 0x6C8CFF, 0x9A5CFF, 0xFF4F6A};
   private static final String[] GROUPS = {"Como sai", "Controle", "Ataque", "Ajuda", "Magia pronta"};
   private static final int[] GROUP_COLORS = {0x3D7DE0, 0xE0982F, 0xD6453D, 0x2FA86B, 0xA04BD6};
   private static final int PAL = 128, SIDE = 112, H = 18;
   private final Screen back;
   private Program program;
   private String id;
   private int group;
   private double scroll, listScroll;
   private Block drag;
   private double dragX, dragY;
   private boolean moved;
   private List<Block> into;
   private int at;
   private EditBox name;
   private boolean slider;
   private Block menu;
   private double menuX, menuY, menuScroll;
   private String tip = "";

   /** Onde cada coisa foi desenhada neste quadro, para o mouse. */
   private record Spot(double x, double y, double w, double h, Block b, int part) {
   }

   private record Gap(double x, double y, double w, List<Block> list, int i) {
   }

   private final List<Spot> spots = new ArrayList<>();
   private final List<Gap> gaps = new ArrayList<>();

   public BlocksScreen(Screen back) {
      super(Component.literal("Oficina de Magias"));
      this.back = back;
      Mine.load();
      if (Mine.PROGRAMS.isEmpty()) {
         this.fresh(true);
      } else {
         this.open(Mine.PROGRAMS.get(0));
      }
   }

   private void fresh(boolean example) {
      this.program = new Program();
      this.id = UUID.randomUUID().toString().substring(0, 8);
      if (example) { // um exemplo que ja funciona, para ninguem encarar tela vazia
         this.program.name = "Meu primeiro feitiço";
         Block ball = new Block(Block.Kind.PROJETIL);
         ball.choice = "R";
         Block boom = new Block(Block.Kind.EXPLODIR);
         Block up = new Block(Block.Kind.LEVANTAR);
         ball.inside.add(boom);
         ball.inside.add(up);
         this.program.blocks.add(ball);
      } else {
         this.program.name = "Magia " + (Mine.PROGRAMS.size() + 1);
      }

      if (this.name != null) {
         this.name.setValue(this.program.name);
      }
   }

   private void open(CompoundTag t) {
      Program p = Program.read(t);
      this.program = p == null ? new Program() : p;
      this.program.name = t.getString("nome");
      this.program.color = t.getInt("cor");
      this.id = t.getString("id");
      if (this.name != null) {
         this.name.setValue(this.program.name);
      }
   }

   private CompoundTag tag() {
      CompoundTag t = this.program.write();
      t.putString("id", this.id);
      return t;
   }

   private void keep() {
      if (this.program.blocks.isEmpty()) {
         return;
      }

      CompoundTag t = this.tag();
      for (int i = 0; i < Mine.PROGRAMS.size(); i++) {
         if (Mine.PROGRAMS.get(i).getString("id").equals(this.id)) {
            Mine.PROGRAMS.set(i, t);
            Mine.save();
            return;
         }
      }

      Mine.PROGRAMS.add(t);
      Mine.save();
   }

   @Override
   protected void init() {
      this.name = new EditBox(this.font, PAL + 8, 7, Math.min(150, this.width - PAL - SIDE - 20), 16, Component.literal("Nome"));
      this.name.setMaxLength(32);
      this.name.setValue(this.program.name);
      this.name.setResponder(s -> this.program.name = s.isBlank() ? "Sem nome" : s);
      this.addRenderableWidget(this.name);
      int x = this.width - SIDE + 6, w = SIDE - 12;
      this.addRenderableWidget(Button.builder(Component.literal("Testar agora"), b -> this.send(false)).bounds(x, this.height - 88, w, 18).build(Ui.Btn::new));
      this.addRenderableWidget(Button.builder(Component.literal("Virar esfera"), b -> this.send(true)).bounds(x, this.height - 68, w, 18).build(Ui.Btn::new));
      this.addRenderableWidget(Button.builder(Component.literal("Desenho dela"), b -> {
         this.keep();
         Minecraft.getInstance().setScreen(new PadScreen(this, "p:" + this.id));
      }).bounds(x, this.height - 48, w, 18).build(Ui.Btn::new));
      this.addRenderableWidget(Button.builder(Component.literal("Voltar"), b -> this.onClose()).bounds(x, this.height - 26, w, 18).build(Ui.Btn::new));
   }

   private void send(boolean store) {
      this.keep();
      CompoundTag t = new CompoundTag();
      t.putBoolean("guardar", store);
      t.put("programa", this.tag());
      Net.toServer("conjurar", t);
      if (!store) {
         Minecraft.getInstance().setScreen(null);
      }
   }

   @Override
   public void removed() {
      this.keep();
   }

   @Override
   public void onClose() {
      Minecraft.getInstance().setScreen(this.back);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   // ---- desenho ----

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.tip = "";
      this.spots.clear();
      this.gaps.clear();
      g.fill(0, 0, this.width, this.height, 0xF0140A28);
      for (int x = PAL; x < this.width - SIDE; x += 14) { // quadriculado da bancada
         for (int y = 32; y < this.height; y += 14) {
            g.fill(x, y, x + 1, y + 1, 0x30B090FF);
         }
      }

      this.workspace(g, mx, my);
      this.palette(g, mx, my);
      this.side(g, mx, my);
      super.render(g, mx, my, pt);
      this.target(g, mx, my);
      if (this.drag != null && this.moved) {
         g.pose().pushPose();
         g.pose().translate(0, 0, 200);
         this.block(g, this.drag, mx - this.dragX, my - this.dragY, 0.85F, true, -1, -1);
         g.pose().popPose();
      } else if (this.menu != null) {
         this.menu(g, mx, my);
      } else if (!this.tip.isEmpty()) {
         g.renderTooltip(this.font, this.font.split(Component.literal(this.tip), 190), mx, my);
      }
   }

   private static int groupOf(Block.Kind k) {
      for (int i = 0; i < GROUP_COLORS.length; i++) {
         if (GROUP_COLORS[i] == k.color) {
            return i;
         }
      }

      return 0;
   }

   private void palette(GuiGraphics g, int mx, int my) {
      g.fill(0, 0, PAL, this.height, 0xFF1C1036);
      Ui.center(g, "Blocos", PAL / 2.0, 6, 0xFFE8C27A, 1.1F);
      for (int i = 0; i < GROUPS.length; i++) {
         int y = 20 + i * 15;
         boolean on = i == this.group;
         g.fill(4, y, PAL - 4, y + 13, on ? 0xFF000000 | GROUP_COLORS[i] : 0xFF000000 | Dust.mix(GROUP_COLORS[i], 0x1C1036, 0.75));
         Ui.flat(g, this.font, GROUPS[i], 9, y + 3, 0xFFFFFFFF);
      }

      double y = 102;
      for (Block.Kind k : Block.Kind.values()) {
         if (groupOf(k) == this.group) {
            Block b = new Block(k);
            boolean over = mx < PAL && my >= y && my < y + H;
            this.shape(g, 5, y, PAL - 10, H, k.color, over ? 1 : 0.9F);
            Ui.flat(g, this.font, k.title, 11, (int)y + 5, 0xFFFFFFFF);
            this.spots.add(new Spot(0, y, PAL, H, b, 100));
            if (over) {
               this.tip = k.help;
            }

            y += H + 4;
         }
      }

      if (y < this.height - 40) {
         int n = 0;
         for (var l : this.font.split(Component.literal("Arraste um bloco para a bancada. Para apagar, arraste de volta para cá."), PAL - 14)) {
            Ui.flat(g, this.font, l, 7, this.height - 44 + n++ * 10, 0xFF9080B8);
         }
      }

      if (this.drag != null && this.moved && mx < PAL) {
         g.fill(0, 0, PAL, this.height, 0x80D6304A);
         Ui.center(g, "Soltar aqui apaga", PAL / 2.0, this.height / 2.0, 0xFFFFFFFF, 1);
      }
   }

   private void shape(GuiGraphics g, double x, double y, double w, double h, int color, float a) {
      int al = (int)(a * 255) << 24, X = (int)x, Y = (int)y, W = (int)w, HH = (int)h;
      g.fill(X + 1, Y, X + W - 1, Y + HH, al | color);
      g.fill(X, Y + 1, X + W, Y + HH - 1, al | color);
      g.fill(X + 1, Y, X + W - 1, Y + 1, al | Dust.mix(color, 0xFFFFFF, 0.35));
      g.fill(X + 1, Y + HH - 1, X + W - 1, Y + HH, al | Dust.mix(color, 0, 0.35));
      g.fill(X + 10, Y + HH, X + 18, Y + HH + 2, al | Dust.mix(color, 0, 0.12)); // pino de encaixe
   }

   private double height(Block b) {
      if (!b.kind.nest) {
         return H;
      }

      double h = H + 8;
      for (Block k : b.inside) {
         h += this.height(k) + 2;
      }

      return Math.max(h, H + 8 + 14);
   }

   private double width(Block b) {
      double w = this.font.width(b.kind.title) + 14;
      if (b.kind.pick != Block.Pick.NADA) {
         w += this.font.width(this.choice(b)) + 16;
      }

      if (b.kind.max > b.kind.min) {
         w += this.font.width(this.number(b)) + 30;
      }

      return Math.max(w, 76);
   }

   private String choice(Block b) {
      return switch (b.kind.pick) {
         case RUNA -> b.choice.isEmpty() || Rune.of(b.choice.charAt(0)) == null ? "?" : Rune.of(b.choice.charAt(0)).title;
         case CONDICAO -> {
            int i = b.choice.isEmpty() || !Character.isDigit(b.choice.charAt(0)) ? 0 : b.choice.charAt(0) - '0';
            yield Block.CONDITIONS[Math.min(i, Block.CONDITIONS.length - 1)];
         }
         case MAGIA -> Formula.of(b.choice) == null ? "escolher" : Formula.of(b.choice).name;
         case NADA -> "";
      };
   }

   private String number(Block b) {
      return b.kind == Block.Kind.ESPERAR ? String.format(java.util.Locale.ROOT, "%.1fs", b.n / 10.0) : String.valueOf(b.n);
   }

   /** Desenha um bloco (e o que tem dentro) e registra onde clicar. Devolve a altura. */
   private double block(GuiGraphics g, Block b, double x, double y, float a, boolean ghost, int mx, int my) {
      double w = this.width(b), h = this.height(b);
      this.shape(g, x, y, w, H, b.kind.color, a);
      if (b.kind.nest) {
         int al = (int)(a * 255) << 24;
         g.fill((int)x, (int)y + H - 2, (int)x + 6, (int)(y + h), al | b.kind.color);
         g.fill((int)x, (int)(y + h) - 6, (int)(x + w * 0.7), (int)(y + h), al | b.kind.color);
         if (b.inside.isEmpty()) {
            Ui.flat(g, this.font, b.kind.inner.isEmpty() ? "blocos aqui" : b.kind.inner + " ...", (int)x + 11, (int)y + H + 3, 0x90FFFFFF);
         }
      }

      if (!ghost) {
         this.spots.add(new Spot(x, y, w, H, b, 0));
         if (mx >= x && mx < x + w && my >= y && my < y + H) {
            this.tip = b.kind.help;
         }
      }

      double cx = x + 7;
      Ui.flat(g, this.font, b.kind.title, (int)cx, (int)y + 5, 0xFFFFFFFF);
      cx += this.font.width(b.kind.title) + 5;
      if (b.kind.pick != Block.Pick.NADA) {
         String s = this.choice(b);
         int cw = this.font.width(s) + 10;
         int c = b.kind.pick == Block.Pick.RUNA && Rune.of(b.choice.charAt(0)) != null ? Rune.of(b.choice.charAt(0)).c1 : 0xFFFFFF;
         g.fill((int)cx, (int)y + 3, (int)cx + cw, (int)y + H - 3, 0xC0000000 | Dust.mix(c, 0x100620, 0.72));
         Ui.flat(g, this.font, s, (int)cx + 5, (int)y + 5, 0xFF000000 | Dust.mix(c, 0xFFFFFF, 0.55));
         if (!ghost) {
            this.spots.add(new Spot(cx, y, cw, H, b, 1));
            if (mx >= cx && mx < cx + cw && my >= y && my < y + H) {
               this.tip = "Clique para trocar";
            }
         }

         cx += cw + 5;
      }

      if (b.kind.max > b.kind.min) {
         String s = this.number(b);
         int nw = this.font.width(s);
         Ui.flat(g, this.font, "-", (int)cx, (int)y + 5, 0xFFFFFFFF);
         g.fill((int)cx + 8, (int)y + 3, (int)cx + 14 + nw, (int)y + H - 3, 0xC0FFFFFF);
         Ui.flat(g, this.font, s, (int)cx + 11, (int)y + 5, 0xFF201038);
         Ui.flat(g, this.font, "+", (int)cx + 17 + nw, (int)y + 5, 0xFFFFFFFF);
         if (!ghost) {
            this.spots.add(new Spot(cx - 2, y, 9, H, b, 2));
            this.spots.add(new Spot(cx + 8, y, nw + 6, H, b, 4));
            this.spots.add(new Spot(cx + 15 + nw, y, 10, H, b, 3));
            if (mx >= cx - 2 && mx < cx + 25 + nw && my >= y && my < y + H) {
               this.tip = b.kind.unit + ": de " + b.kind.min + " a " + b.kind.max + " (roda do mouse também muda)";
            }
         }
      }

      if (b.kind.nest) {
         this.list(g, b.inside, x + 8, y + H + 1, a, ghost, mx, my);
      }

      return h;
   }

   private double list(GuiGraphics g, List<Block> l, double x, double y, float a, boolean ghost, int mx, int my) {
      for (int i = 0; i < l.size(); i++) {
         if (!ghost) {
            this.gaps.add(new Gap(x, y, 90, l, i));
         }

         y += this.block(g, l.get(i), x, y, a, ghost, mx, my) + 2;
      }

      if (!ghost) {
         this.gaps.add(new Gap(x, y, 90, l, l.size()));
      }

      return y;
   }

   private void workspace(GuiGraphics g, int mx, int my) {
      g.enableScissor(PAL, 30, this.width - SIDE, this.height);
      double x = PAL + 14, y = 40 - this.scroll;
      this.shape(g, x, y, 138, H, 0x7A5AC8, 1);
      Ui.flat(g, this.font, "Quando eu conjurar:", (int)x + 8, (int)y + 5, 0xFFFFFFFF);
      this.list(g, this.program.blocks, x, y + H + 3, 1, false, this.drag != null || this.menu != null ? -999 : mx, my);
      g.disableScissor();
   }

   private void side(GuiGraphics g, int mx, int my) {
      int x = this.width - SIDE;
      g.fill(x, 0, this.width, this.height, 0xFF1C1036);
      Ui.fx(g, Shade.CIRCLE, x + SIDE / 2.0, 34, 30, 1, 0.9, this.program.color, 0xFFFFFF, 6, 0);
      Ui.fx(g, Shade.ARCANE, x + SIDE / 2.0, 34, 24, 1, 1, this.program.color, 0xFFFFFF, 0, 0);
      for (int i = 0; i < COLORS.length; i++) {
         int cx = x + 8 + i * 12;
         g.fill(cx, 68, cx + 10, 76, 0xFF000000 | COLORS[i]);
         if (COLORS[i] == this.program.color) {
            g.renderOutline(cx - 1, 67, 12, 10, 0xFFFFFFFF);
         }
      }

      g.drawString(this.font, "Força: " + (int)Math.round(this.program.power * 100) + "%", x + 8, 81, 0xFFE9E2FF);
      int w = SIDE - 18;
      g.fill(x + 8, 93, x + 8 + w, 97, 0xFF40306A);
      int k = (int)(w * (this.program.power - 0.1) / 0.9);
      g.fill(x + 8, 93, x + 8 + k, 97, 0xFF000000 | this.program.color);
      g.fill(x + 6 + k, 90, x + 10 + k, 100, 0xFFFFFFFF);
      if (mx > x && my > 80 && my < 102 && this.drag == null) {
         this.tip = "A força normal é o máximo: dá para diminuir (gasta menos mana) ou voltar ao normal.";
      }

      g.drawString(this.font, "Custo: " + (this.program.blocks.isEmpty() ? 0 : (int)this.program.cost()) + " mana", x + 8, 104, 0xFFC8B8F0);
      g.drawString(this.font, "Suas magias", x + 8, 120, 0xFFE8C27A);
      g.drawString(this.font, "+ nova", x + SIDE - 8 - this.font.width("+ nova"), 120, 0xFF7FE8C0);
      int max = (this.height - 96 - 132) / 13;
      for (int i = 0; i < max && i + (int)this.listScroll < Mine.PROGRAMS.size(); i++) {
         CompoundTag t = Mine.PROGRAMS.get(i + (int)this.listScroll);
         int y = 132 + i * 13;
         boolean on = t.getString("id").equals(this.id);
         g.fill(x + 6, y, this.width - 6, y + 12, on ? 0xFF4A2E78 : 0xFF2A1A4A);
         g.fill(x + 6, y, x + 8, y + 12, 0xFF000000 | t.getInt("cor"));
         Ui.flat(g, this.font, this.font.plainSubstrByWidth(t.getString("nome"), SIDE - 32), x + 11, y + 2, 0xFFFFFFFF);
         Ui.flat(g, this.font, "x", this.width - 14, y + 2, 0xFFB08090);
      }
   }

   /** Acha o encaixe mais perto do bloco arrastado e mostra uma linha brilhante. */
   private void target(GuiGraphics g, int mx, int my) {
      this.into = null;
      if (this.drag == null || !this.moved || mx < PAL || mx > this.width - SIDE) {
         return;
      }

      double best = 1e9;
      Gap t = null;
      for (Gap p : this.gaps) {
         double d = Math.abs(p.y - (my - this.dragY + 2)) + Math.abs(p.x - (mx - this.dragX)) * 0.35;
         if (d < best) {
            best = d;
            t = p;
         }
      }

      if (t != null) {
         this.into = t.list;
         this.at = t.i;
         g.fill((int)t.x, (int)t.y - 2, (int)(t.x + t.w), (int)t.y + 1, 0xFFFFFFFF);
      }
   }

   // ---- cardapio de escolhas ----

   /** So as que o jogador ja descobriu. */
   private static List<Formula> spells() {
      return Formula.all().stream().filter(Mine::has).toList();
   }

   private int menuCount() {
      return switch (this.menu.kind.pick) {
         case RUNA -> 8;
         case CONDICAO -> Block.CONDITIONS.length;
         case MAGIA -> spells().size();
         case NADA -> 0;
      };
   }

   private int menuRows() {
      return Math.min(this.menuCount(), 12);
   }

   private void menu(GuiGraphics g, int mx, int my) {
      g.pose().pushPose();
      g.pose().translate(0, 0, 300);
      int w = 150, n = this.menuRows(), x = (int)this.menuX, y = (int)this.menuY;
      g.fill(x - 1, y - 1, x + w + 1, y + n * 13 + 1, 0xFFE8C27A);
      g.fill(x, y, x + w, y + n * 13, 0xFF160A2C);
      for (int i = 0; i < n; i++) {
         int k = i + (int)this.menuScroll, yy = y + i * 13;
         boolean over = mx >= x && mx < x + w && my >= yy && my < yy + 13;
         if (over) {
            g.fill(x, yy, x + w, yy + 13, 0xFF4A2E78);
         }

         String s;
         int c = 0xFFFFFF;
         if (this.menu.kind.pick == Block.Pick.RUNA) {
            s = Rune.ALL[k].title;
            c = Dust.mix(Rune.ALL[k].c1, 0xFFFFFF, 0.4);
            Ui.rune(g, Rune.ALL[k], x + 3, yy + 2, 9);
         } else if (this.menu.kind.pick == Block.Pick.CONDICAO) {
            s = Block.CONDITIONS[k];
         } else {
            Formula f = spells().get(k);
            s = f.name;
            c = Dust.mix(f.c1(), 0xFFFFFF, 0.45);
         }

         Ui.flat(g, this.font, s, x + (this.menu.kind.pick == Block.Pick.RUNA ? 17 : 5), yy + 3, 0xFF000000 | c);
      }

      g.pose().popPose();
   }

   private void choose(int k) {
      this.menu.choice = switch (this.menu.kind.pick) {
         case RUNA -> String.valueOf(Rune.ALL[k].letter);
         case CONDICAO -> String.valueOf(k);
         case MAGIA -> spells().get(k).id;
         case NADA -> "";
      };
      this.menu = null;
      Draw.sound(SoundEvents.AMETHYST_BLOCK_HIT, 1.4F, 0.6F);
   }

   // ---- mouse ----

   private static boolean remove(List<Block> l, Block b) {
      for (int i = 0; i < l.size(); i++) {
         if (l.get(i) == b) {
            l.remove(i);
            return true;
         }

         if (remove(l.get(i).inside, b)) {
            return true;
         }
      }

      return false;
   }

   private int count(List<Block> l) {
      int n = 0;
      for (Block b : l) {
         n += 1 + this.count(b.inside);
      }

      return n;
   }

   private void bump(Block b, int d) {
      b.n = Math.max(b.kind.min, Math.min(b.kind.max, b.n + d));
      Draw.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.3F);
   }

   @Override
   public boolean mouseClicked(double x, double y, int button) {
      if (this.menu != null) {
         int i = (int)Math.floor((y - this.menuY) / 13);
         if (x >= this.menuX && x < this.menuX + 150 && i >= 0 && i < this.menuRows()) {
            this.choose(i + (int)this.menuScroll);
         } else {
            this.menu = null;
         }

         return true;
      }

      if (super.mouseClicked(x, y, button)) {
         return true;
      }

      this.setFocused(null);
      int sx = this.width - SIDE;
      if (x > sx) {
         if (y >= 66 && y < 78) {
            int i = (int)((x - sx - 8) / 12);
            if (i >= 0 && i < COLORS.length) {
               this.program.color = COLORS[i];
            }
         } else if (y >= 88 && y < 102) {
            this.slider = true;
            this.power(x);
         } else if (y >= 118 && y < 130 && x > this.width - 50) {
            this.keep();
            this.fresh(false);
         } else if (y >= 132) {
            int i = (int)((y - 132) / 13) + (int)this.listScroll;
            if (i >= 0 && i < Mine.PROGRAMS.size()) {
               if (x > this.width - 18) {
                  boolean mine = Mine.PROGRAMS.get(i).getString("id").equals(this.id);
                  Mine.draw("p:" + Mine.PROGRAMS.get(i).getString("id"), null);
                  Mine.PROGRAMS.remove(i);
                  Mine.save();
                  if (mine) {
                     this.program = new Program();
                     this.fresh(false);
                  }
               } else {
                  this.keep();
                  this.open(Mine.PROGRAMS.get(i));
               }
            }
         }

         return true;
      }

      if (x < PAL && y >= 20 && y < 95) {
         this.group = Math.max(0, Math.min(GROUPS.length - 1, (int)((y - 20) / 15)));
         return true;
      }

      for (int i = this.spots.size() - 1; i >= 0; i--) {
         Spot s = this.spots.get(i);
         if (x >= s.x && x < s.x + s.w && y >= s.y && y < s.y + s.h && (s.part == 100 || x > PAL)) {
            switch (s.part) {
               case 1 -> {
                  this.menu = s.b;
                  this.menuScroll = 0;
                  this.menuX = Math.min(x, this.width - 156);
                  this.menuY = Math.max(2, Math.min(y, this.height - this.menuRows() * 13 - 4));
               }
               case 2 -> this.bump(s.b, -1);
               case 3 -> this.bump(s.b, 1);
               case 100 -> {
                  if (this.count(this.program.blocks) < 60) {
                     this.drag = new Block(s.b.kind);
                     this.dragX = 12;
                     this.dragY = 8;
                     this.moved = true;
                  }
               }
               default -> {
                  this.drag = s.b;
                  this.dragX = x - s.x;
                  this.dragY = y - s.y;
                  this.moved = false;
               }
            }

            return true;
         }
      }

      return false;
   }

   private void power(double x) {
      double q = (x - (this.width - SIDE + 8)) / (SIDE - 18);
      this.program.power = Math.round((0.1 + 0.9 * Math.max(0, Math.min(1, q))) * 20) / 20.0;
   }

   @Override
   public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
      if (this.slider) {
         this.power(x);
         return true;
      }

      if (this.drag != null && !this.moved && Math.abs(dx) + Math.abs(dy) > 0) {
         this.moved = true;
         remove(this.program.blocks, this.drag); // leva junto o que estiver dentro
         Draw.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.3F);
      }

      return this.drag != null || super.mouseDragged(x, y, b, dx, dy);
   }

   @Override
   public boolean mouseReleased(double x, double y, int b) {
      this.slider = false;
      if (this.drag != null) {
         if (this.moved && x >= PAL && this.into != null) {
            this.into.add(Math.min(this.at, this.into.size()), this.drag);
            Draw.sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.9F, 0.4F);
         }

         this.drag = null;
         return true;
      }

      return super.mouseReleased(x, y, b);
   }

   @Override
   public boolean mouseScrolled(double x, double y, double d) {
      if (this.menu != null) {
         this.menuScroll = Math.max(0, Math.min(this.menuCount() - this.menuRows(), this.menuScroll - Math.signum(d) * 3));
         return true;
      }

      if (x > this.width - SIDE) {
         this.listScroll = Math.max(0, Math.min(Math.max(0, Mine.PROGRAMS.size() - 3), this.listScroll - Math.signum(d)));
         return true;
      }

      for (Spot s : this.spots) {
         if (s.part >= 2 && s.part <= 4 && x >= s.x && x < s.x + s.w && y >= s.y && y < s.y + s.h) {
            this.bump(s.b, (int)Math.signum(d));
            return true;
         }
      }

      this.scroll = Math.max(0, this.scroll - d * 16);
      return true;
   }
}
