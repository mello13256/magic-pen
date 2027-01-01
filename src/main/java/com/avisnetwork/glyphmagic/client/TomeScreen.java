package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.Net;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/** O livro aberto. Nove marcadores de pagina e pronto. */
public final class TomeScreen extends Screen {
   static final int INK = 0xFFE9E2FF, SOFT = 0xFFA89CCB, GOLD = 0xFFE8C27A;
   private static final String[] TABS = {"Começar", "Runas", "Misturar", "Magias", "Criar", "História", "Config", "Guia", "Crônicas"};
   /** A ordem dos marcadores na tela. */
   private static final int[] ORDER = {0, 7, 1, 2, 3, 4, 5, 8, 6};
   private static final int[] TAB_COLORS = {0xFFCB4F, 0xFF6A14, 0xE43FCB, 0x4FC3FF, 0x5FE0B4, 0x9A5CFF, 0xB8C0D8, 0xE8A24A, 0x3AD096};
   private static int tab, step, page;
   private static Rune rune = Rune.FOGO;
   private static final List<Rune> MIX = new ArrayList<>();
   private static String picked = "F";
   private double age, flip = 1;
   private int dir;
   private double lx, ly, pw, ph, tx, ty;
   private double fade;
   private GuiGraphics g;
   private int mx, my;

   private record Hot(double x, double y, double w, double h, Runnable run) {
   }

   private final List<Hot> hots = new ArrayList<>();

   public TomeScreen() {
      super(Component.literal("Grimório Velino"));
      Mine.load();
      Draw.sound(SoundEvents.BOOK_PAGE_TURN, 0.7F, 1.0F);
   }

   public static void show(int t, int s) {
      tab = t;
      step = s;
   }

   public static void mixSample() {
      MIX.clear();
      MIX.add(Rune.SOMBRA);
      MIX.add(Rune.ARCANO);
      MIX.add(Rune.FOGO);
   }

   static void pick(String id) {
      picked = id;
      tab = 3;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private void turn(int d, Runnable change) {
      change.run();
      this.dir = d;
      this.flip = 0;
      this.fade = 0;
      Draw.sound(SoundEvents.BOOK_PAGE_TURN, 1.0F, 1.0F);
   }

   private static int place(int t) {
      for (int i = 0; i < ORDER.length; i++) {
         if (ORDER[i] == t) {
            return i;
         }
      }

      return 0;
   }

   static boolean guide() {
      return tab == 7;
   }

   static void toGuide() {
      tab = 7;
   }

   static void toLore() {
      tab = 8;
   }

   public static void guide(int t, int s) {
      tab = 7;
      GuidePages.open(t, s);
   }

   private void go(int t) {
      if (t == 4) {
         Minecraft.getInstance().setScreen(new BlocksScreen(this));
      } else if (t != tab) {
         this.turn(place(t) > place(tab) ? 1 : -1, () -> tab = t);
      }
   }

   // ---- desenho ----

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.g = g;
      this.mx = mx;
      this.my = my;
      double dt = Minecraft.getInstance().getDeltaFrameTime();
      this.age += dt;
      this.hots.clear();
      this.renderBackground(g);
      this.ph = Math.min(this.height - 44, 330);
      this.pw = Math.min(this.ph * 0.93, this.width * 0.44);
      double open = Math.min(1, Math.max(0, (this.age - 3) / 11));
      open = open * open * (3 - 2 * open);
      this.tx += ((my - this.height / 2.0) / this.height * -0.10 - this.tx) * 0.2;
      this.ty += ((mx - this.width / 2.0) / this.width * 0.12 - this.ty) * 0.2;
      double cx = this.width / 2.0 - (1 - open) * this.pw / 2, cy = this.height / 2.0 + 6 + (1 - Math.min(1, this.age / 6)) * 60;
      this.lx = cx - this.pw;
      this.ly = cy - this.ph / 2;
      Ui.fx(g, Shade.CIRCLE, this.width / 2.0, this.height / 2.0, this.height * 0.75, 1, 0.20 * open, TAB_COLORS[tab], 0xFFFFFF, 8, 0);
      if (this.flip < 1) {
         this.flip = Math.min(1, this.flip + dt / 9);
      }

      Book.screen(g, cx, cy, this.pw, this.ph, open, this.flip, this.flip < 1 ? this.dir : 0, this.tx, this.ty);
      if (open >= 1) {
         this.tabs();
      }

      if (open >= 1 && this.flip > 0.55) {
         this.fade = Math.min(1, this.fade + dt / 5);
         g.pose().pushPose();
         g.pose().translate(0, 0, 60);
         switch (tab) {
            case 0 -> this.begin();
            case 1 -> this.runes();
            case 2 -> this.mix();
            case 3 -> this.all();
            case 5 -> StoryPages.render(this);
            case 7 -> GuidePages.render(this);
            case 8 -> LorePages.render(this);
            default -> this.config();
         }

         g.pose().popPose();
      }

      super.render(g, mx, my, pt);
   }

   private void tabs() {
      int words = 0;
      for (String s : TABS) {
         words += this.font.width(s);
      }

      int gap = Math.max(6, Math.min(17, (this.width - 8 - words) / TABS.length)); // tela estreita aperta os marcadores
      double x0 = this.width / 2.0 - (words + gap * TABS.length) / 2.0;
      for (int i : ORDER) {
         boolean on = i == tab;
         int w = this.font.width(TABS[i]) + gap - 3;
         double y0 = this.ly - (on ? 19 : 15);
         boolean over = this.mx >= x0 && this.mx < x0 + w && this.my >= y0 && this.my < this.ly;
         int c = TAB_COLORS[i];
         this.g.fillGradient((int)x0, (int)y0, (int)x0 + w, (int)this.ly - 2, 0xFF000000 | Dust.mix(c, 0x120824, on ? 0.35 : over ? 0.55 : 0.72), 0xFF000000 | Dust.mix(c, 0x120824, 0.8));
         this.g.fill((int)x0, (int)y0, (int)x0 + w, (int)y0 + 1, 0xFF000000 | c);
         this.g.drawCenteredString(this.font, TABS[i], (int)x0 + w / 2, (int)y0 + 3, on ? 0xFFFFFFFF : 0xFFC8BCE0);
         int t = i;
         this.hots.add(new Hot(x0, y0, w, this.ly - y0 + 2, () -> this.go(t)));
         x0 += w + 3;
      }
   }

   // ---- ferramentas de pagina (coordenadas de 0 a largura da pagina) ----

   double left() {
      return this.lx + this.pw * 0.075;
   }

   double right() {
      return this.lx + this.pw + this.pw * 0.075;
   }

   double top() {
      return this.ly + this.ph * 0.06;
   }

   double bottom() {
      return this.ly + this.ph * 0.94;
   }

   double inner() {
      return this.pw * 0.85;
   }

   int al(int c) {
      return Math.max(8, (int)(this.fade * (c >>> 24))) << 24 | c & 0xFFFFFF;
   }

   void title(double x, double y, String s, int color) {
      float k = 1.35F;
      while (this.font.width(s) * k > this.inner() && k > 0.8F) {
         k -= 0.05F;
      }

      this.g.pose().pushPose();
      this.g.pose().translate(x + this.inner() / 2, y, 0);
      this.g.pose().scale(k, k, 1);
      this.g.drawString(this.font, s, -this.font.width(s) / 2, 0, this.al(color), true);
      this.g.pose().popPose();
   }

   /** Texto corrido; devolve a altura usada. */
   double text(double x, double y, double w, String s, int color, float k) {
      this.g.pose().pushPose();
      this.g.pose().translate(x, y, 0);
      this.g.pose().scale(k, k, 1);
      int n = 0;
      for (FormattedCharSequence l : this.font.split(Component.literal(s), (int)(w / k))) {
         Ui.flat(this.g, this.font, l, 0, n * 10, this.al(color));
         n++;
      }

      this.g.pose().popPose();
      return n * 10 * k;
   }

   boolean button(double x, double y, double w, String s, int color, Runnable r) {
      boolean over = this.mx >= x && this.mx < x + w && this.my >= y && this.my < y + 15;
      this.g.fill((int)x, (int)y, (int)(x + w), (int)y + 15, this.al(0xFF000000 | Dust.mix(color, 0x0C0418, over ? 0.45 : 0.72)));
      this.g.renderOutline((int)x, (int)y, (int)w, 15, this.al(0xFF000000 | Dust.mix(color, 0xFFFFFF, over ? 0.4 : 0.1)));
      Ui.center(this.g, s, x + w / 2, y + 4, this.al(0xFFFFFFFF), (float)Math.min(1, (w - 6) / this.font.width(s)));
      this.hots.add(new Hot(x, y, w, 15, r));
      return over;
   }

   boolean spot(double x, double y, double w, double h, Runnable r) {
      this.hots.add(new Hot(x, y, w, h, r));
      return this.mx >= x && this.mx < x + w && this.my >= y && this.my < y + h;
   }

   int mouseX() {
      return this.mx;
   }

   int mouseY() {
      return this.my;
   }

   GuiGraphics g() {
      return this.g;
   }

   double fade() {
      return this.fade;
   }

   void flipTo(int d, Runnable r) {
      this.turn(d, r);
   }

   /** Janela escura com a esfera da magia girando dentro. */
   void gem(Formula f, double x, double y, double r) {
      Ui.fx(this.g, Shade.CIRCLE, x, y, r * 1.9, 1, this.fade * 0.8, f.c1(), f.c2(), 2 + f.level(), 0);
      Ui.fx(this.g, f.form.equals("SA") ? Shade.SHADOW : f.form.equals("FFF") ? Shade.SUN : Shade.orb(f.main().style), x, y, r * 2, 1, this.fade, f.c1(), f.c2(), 0, 0);
   }

   // ---- paginas ----

   private void begin() {
      String[][] s = {
         {"Desenhe no ar", "Segure " + ClientSide.name(ClientSide.DRAW) + ".\n\nAgora segure o botão esquerdo do mouse e mexa a mira: o risco fica brilhando no ar.\n\nSolte " + ClientSide.name(ClientSide.DRAW) + " e a magia sai para onde você estiver olhando.\n\nPrefere não segurar? Toque " + ClientSide.name(ClientSide.DRAW) + " para começar e toque de novo para conjurar."},
         {"Um risco, uma runa", "São dez desenhos, e cada um é um elemento. Todos já são seus.\n\nTriângulo é fogo. Risco reto é vento. Círculo é luz.\n\nNão precisa caprichar nem fazer em ordem: chegou perto, valeu."},
         {"Repita para evoluir", "Um triângulo: Bola de Fogo.\nDois triângulos: Dragão de Fogo.\nTrês triângulos? Descubra.\n\nVale para as dez runas."},
         {"Misture para descobrir", "Até três runas por magia, em qualquer ordem. O livro não entrega as misturas: desenhe e veja o que sai.\n\nTem outro caminho. Páginas arrancadas flutuam pelo mundo, ficam em baús e caem de monstros. Cada uma ensina uma magia, com um vídeo dela."},
         {"Uma magia mexe na outra", "Toda magia de uma runa deixa um rastro no chão. Acerte o rastro com outro elemento e os dois reagem na hora.\n\nMagias que duram também engolem elementos. Acerte o seu tornado com fogo e ele passa a queimar."},
         {"Arme o chão", "Desenhe a runa e depois uma seta para baixo. A magia fica no chão esperando alguém pisar.\n\nDá para ter seis de uma vez. Armadilhas perto umas das outras disparam em corrente. Acertar a sua própria armadilha com uma magia também dispara."},
         {"Guarde para depois", "Desenhou e ainda está segurando " + ClientSide.name(ClientSide.DRAW) + "? Aperte o botão direito.\n\nA magia vira uma esferinha no inventário. Usar a esfera solta a magia na hora, sem desenhar e sem gastar mana."},
         {"Grave em itens", "Com Runita, minério azul do subsolo, você faz a Mesa de Gravação.\n\nPonha uma arma, ferramenta ou armadura, uma esfera e um material. Depois acerte as teclas que aparecem.\n\nMais teclas, mais força, mais risco: o item pode quebrar! Item e material bons aumentam a chance. O Lacre protege o item."},
         {"Atravesse a página", "A Pena da Margem abre passagem para outra dimensão: ilhas de papel sobre um mar de tinta.\n\nLá tem Estelita e Nulita, os melhores materiais para gravar, e gente que não gosta de visita.\n\nUse a Pena lá dentro para voltar. Todas as receitas estão na aba Guia."},
         {"Arrependeu? Desfaça", "Toque em " + ClientSide.name(ClientSide.UNDO) + " olhando para uma magia sua e ela some. Segure " + ClientSide.name(ClientSide.UNDO) + " e somem todas.\n\nNo meio do desenho, " + ClientSide.name(ClientSide.WIPE) + " apaga os riscos."}
      };
      step = Math.max(0, Math.min(s.length - 1, step));
      double x = this.left(), y = this.top(), w = this.inner();
      this.title(x, y + 2, (step + 1) + ". " + s[step][0], GOLD);
      this.text(x, y + 26, w, s[step][1], INK, 1);
      double r = this.right(), cx = r + w / 2, cy = this.ly + this.ph * 0.44, t = Fxs.time(0);
      switch (step) {
         case 0, 1 -> {
            Rune u = step == 0 ? Rune.FOGO : Rune.ALL[(int)(t / 1.6) % Rune.ALL.length];
            double p = step == 0 ? Math.min(1, t % 3 / 1.7) : Math.min(1, t % 1.6 / 1.1), z = w * 0.55;
            Ui.fx(this.g, Shade.CIRCLE, cx, cy, w * 0.5, 1, this.fade * 0.25, u.c1, u.c2, 8, 0);
            Ui.glyph(this.g, Mine.drawing(String.valueOf(u.letter)), cx - z / 2, cy - z / 2, z, u.c1, u.c2, this.fade, p);
            Ui.center(this.g, u.title, cx, cy + w * 0.42, this.al(0xFF000000 | Dust.mix(u.c1, 0xFFFFFF, 0.4)), 1.4F);
         }
         case 2 -> {
            String[] ids = {"F", "FF", "FFF"};
            for (int i = 0; i < 3; i++) {
               double yy = this.top() + 28 + i * this.ph * 0.26;
               Formula f = Formula.of(ids[i]);
               for (int k = 0; k <= i; k++) {
                  Ui.rune(this.g, Rune.FOGO, r + 4 + k * 17, yy - 8, 15);
               }

               this.g.drawString(this.font, "=", (int)(r + 58), (int)yy - 4, this.al(SOFT));
               boolean know = i < 2 || Mine.has(f);
               if (know) {
                  this.gem(f, r + 84, yy, 8 + i * 1.8);
                  this.text(r + 112, yy - 8, w - 112, f.name, INK, 1);
               } else {
                  Ui.center(this.g, "?", r + 84, yy - 7, this.al(GOLD), 1.8F);
               }
            }
         }
         case 4, 5 -> this.weave(step == 5, r, w, cx, cy, t);
         case 3 -> {
            String[] ids = {"AS", "FV", "GS"};
            for (int i = 0; i < 3; i++) {
               double yy = this.top() + 28 + i * this.ph * 0.26;
               Formula f = Formula.of(sort(ids[i]));
               Ui.rune(this.g, f.runes.get(0), r + 2, yy - 9, 17);
               this.g.drawString(this.font, "+", (int)(r + 24), (int)yy - 4, this.al(SOFT));
               Ui.rune(this.g, f.runes.get(1), r + 34, yy - 9, 17);
               this.g.drawString(this.font, "=", (int)(r + 57), (int)yy - 4, this.al(SOFT));
               if (Mine.has(f)) {
                  this.gem(f, r + 86, yy, 12);
                  this.text(r + 112, yy - 8, w - 112, f.name, INK, 1);
               } else {
                  Ui.center(this.g, "?", r + 88, yy - 7, this.al(GOLD), 1.8F);
               }
            }
         }
         case 6 -> {
            for (int i = 0; i < 6; i++) {
               Formula f = Formula.of(new String[]{"S", "FV", "GR", "LA", "FFF", "RT"}[i]);
               f = f == null ? Formula.of("F") : f;
               double a = t * 0.5 + i * Math.PI / 3;
               Ui.orb(this.g, f, cx + Math.cos(a) * w * 0.32, cy + Math.sin(a) * w * 0.32, 9);
            }
         }
         case 7 -> {
            String keys = com.avisnetwork.glyphmagic.world.Engrave.KEYS;
            int now = (int)(t * 1.6) % keys.length();
            GuidePages.recipe(this, "mesa_gravacao_simples", cx, this.top() + this.ph * 0.20);
            for (int i = 0; i < keys.length(); i++) {
               double kx = cx + (i % 5 - 2) * 21, ky = this.top() + this.ph * 0.56 + i / 5 * 23;
               this.g.fill((int)kx - 9, (int)ky - 9, (int)kx + 9, (int)ky + 9, this.al(i == now ? 0xFF6A3FC0 : 0x60100420));
               this.g.renderOutline((int)kx - 9, (int)ky - 9, 18, 18, this.al(i == now ? 0xFFFFFFFF : 0x80807098));
               Ui.center(this.g, String.valueOf(keys.charAt(i)), kx + 0.5, ky - 4, this.al(0xFFFFFFFF), 1.1F);
            }
         }
         case 8 -> {
            Ui.fx(this.g, Shade.CIRCLE, cx, cy, w * 0.46, 1, this.fade * 0.6, 0x8A5CFF, 0xE8D8FF, 7, 0);
            GuidePages.recipe(this, "pena_margem", cx, cy);
         }
         default -> Ui.fx(this.g, Shade.CIRCLE, cx, cy, w * 0.42 * (1 - t % 2.4 / 2.4 * 0.7), 1, this.fade * (1 - t % 2.4 / 2.4), 0xE43FCB, 0xFFFFFF, 5, 0);
      }

      if (step > 0) {
         this.button(x, this.bottom() - 16, 58, "Voltar", 0x8A7AB8, () -> this.turn(-1, () -> step--));
      }

      if (step < s.length - 1) {
         this.button(r + w - 72, this.bottom() - 16, 72, "Continuar", 0xFFCB4F, () -> this.turn(1, () -> step++));
      } else {
         this.button(r + w - 84, this.bottom() - 16, 84, "Ver as runas", 0xFFCB4F, () -> this.go(1));
      }
   }

   /** Desenhos dos passos da trama: rastro + outro elemento, e runa + seta. */
   private void weave(boolean trap, double r, double w, double cx, double cy, double t) {
      int k = (int)(t / 2.4) % 3;
      Rune a = new Rune[]{Rune.VENTO, Rune.GELO, Rune.SOMBRA}[k], b = new Rune[]{Rune.FOGO, Rune.RAIO, Rune.ARCANO}[k];
      double q = t % 2.4 / 2.4, z = w * 0.2;
      if (trap) {
         Ui.fx(this.g, Shade.CIRCLE, cx, cy + w * 0.2, w * 0.3, 1, this.fade * 0.7, b.c1, b.c2, 3, 0);
         Ui.rune(this.g, b, cx - z * 1.35, cy - w * 0.34, z);
         Ui.glyph(this.g, com.avisnetwork.glyphmagic.recognizer.RuneShapes.points(com.avisnetwork.glyphmagic.recognizer.RuneShapes.SETA), cx + z * 0.35, cy - w * 0.34, z, 0xFFC24A, 0xFFF3C4, this.fade, Math.min(1, q * 2));
         this.gem(Formula.of(String.valueOf(b.letter)), cx, cy + w * 0.2, w * (q > 0.75 ? 0.07 + (q - 0.75) * 0.4 : 0.05));
      } else {
         Ui.fx(this.g, Shade.CIRCLE, cx, cy + w * 0.12, w * 0.36, 1, this.fade * 0.55, a.c1, a.c2, a.style, 0);
         Ui.rune(this.g, a, cx - z / 2, cy + w * 0.12 - z / 2, z);
         double d = Math.max(0, 1 - q * 1.7);
         if (d > 0) {
            this.gem(Formula.of(String.valueOf(b.letter)), cx + d * w * 0.42, cy + w * 0.12 - d * w * 0.5, w * 0.06);
         } else {
            Ui.fx(this.g, Shade.CIRCLE, cx, cy + w * 0.12, w * (0.1 + (q - 0.59) * 0.8), 1, this.fade * (1 - q) * 2, b.c1, a.c1, 5, 0);
         }

         Ui.center(this.g, a.title + " + " + b.title, cx, cy - w * 0.38, this.al(INK), 1);
      }
   }

   private static String sort(String s) {
      List<Rune> l = new ArrayList<>();
      for (char c : s.toCharArray()) {
         l.add(Rune.of(c));
      }

      return Formula.of(l).id;
   }

   private void runes() {
      double x = this.left(), y = this.top(), w = this.inner();
      this.title(x, y + 2, "As dez runas", GOLD);
      double cw = w / 2, ch = (this.bottom() - y - 24) / 5;
      for (int i = 0; i < Rune.ALL.length; i++) {
         Rune r = Rune.ALL[i];
         double cx = x + i % 2 * cw, cy = y + 22 + i / 2 * ch;
         boolean over = this.spot(cx, cy, cw - 3, ch - 3, () -> {
            rune = r;
            Draw.sound(SoundEvents.AMETHYST_BLOCK_HIT, 1.2F, 0.7F);
         });
         boolean ok = Mine.knows(r);
         this.g.fill((int)cx, (int)cy, (int)(cx + cw - 3), (int)(cy + ch - 3), this.al(r == rune ? 0x80000000 | Dust.mix(r.c1, 0x000000, 0.55) : over ? 0x60402868 : 0x40100420));
         double z = Math.min(ch - 10, 26);
         Ui.glyph(this.g, Mine.drawing(String.valueOf(r.letter)), cx + 5, cy + (ch - 3 - z) / 2, z, ok ? r.c1 : 0x555566, ok ? r.c2 : 0x888899, this.fade, 1);
         this.g.drawString(this.font, r.title, (int)(cx + z + 13), (int)(cy + (ch - 3) / 2 - 4), this.al(0xFF000000 | Dust.mix(ok ? r.c1 : 0x777788, 0xFFFFFF, 0.45)));
      }

      Rune r = rune;
      double q = this.right();
      this.title(q, y + 2, r.title, 0xFF000000 | Dust.mix(r.c1, 0xFFFFFF, 0.35));
      double z = Math.min(w * 0.42, this.ph * 0.27), t = Fxs.time(0);
      Ui.fx(this.g, Shade.CIRCLE, q + w / 2, y + 22 + z / 2, z * 0.72, 1, this.fade * 0.22, r.c1, r.c2, 8, 0);
      Ui.glyph(this.g, Mine.drawing(String.valueOf(r.letter)), q + w / 2 - z / 2, y + 22, z, r.c1, r.c2, this.fade, Math.min(1, t % 2.6 / 1.5));
      double yy = y + 28 + z;
      yy += this.text(q, yy, w, Mine.changed(String.valueOf(r.letter)) ? "Você trocou este desenho." : "Desenhe " + r.how + ".", SOFT, 0.85F) + 4;
      for (int i = 1; i <= 3; i++) {
         Formula f = Formula.of(String.valueOf(r.letter).repeat(i));
         double cy = yy;
         boolean over = this.spot(q, cy, w, 19, () -> this.turn(1, () -> pick(f.id)));
         this.g.fill((int)q, (int)cy, (int)(q + w), (int)cy + 18, this.al(over ? 0x70503080 : 0x40100420));
         for (int k = 0; k < i; k++) {
            Ui.rune(this.g, r, q + 4 + k * 12, cy + 4, 10);
         }

         this.g.drawString(this.font, Mine.has(f) ? f.name : "Ainda não descoberta", (int)(q + 46), (int)cy + 5, this.al(Mine.has(f) ? INK : 0xFF6E6290));
         yy += 21;
      }

      this.button(q, this.bottom() - 16, w, Mine.changed(String.valueOf(r.letter)) ? "Trocar ou voltar ao desenho original" : "Trocar o desenho desta runa", r.c1, () -> Minecraft.getInstance().setScreen(new PadScreen(this, String.valueOf(r.letter))));
   }

   private void mix() {
      double x = this.left(), y = this.top(), w = this.inner();
      this.title(x, y + 2, "Misture até três", GOLD);
      this.text(x, y + 18, w, "Clique nas runas. Repetir a mesma também vale.", SOFT, 0.85F);
      double cw = w / 5, ch = Math.min(cw + 9, (this.bottom() - y - 90) / 2);
      for (int i = 0; i < Rune.ALL.length; i++) {
         Rune r = Rune.ALL[i];
         double cx = x + i % 5 * cw, cy = y + 40 + i / 5 * ch;
         boolean over = this.spot(cx, cy, cw - 3, ch - 3, () -> {
            if (MIX.size() == 3) {
               MIX.clear();
            }

            MIX.add(r);
            Draw.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F + 0.25F * MIX.size(), 1);
         });
         this.g.fill((int)cx, (int)cy, (int)(cx + cw - 3), (int)(cy + ch - 3), this.al(over ? 0x80000000 | Dust.mix(r.c1, 0, 0.6) : 0x50100420));
         double z = Math.min(cw, ch) - 17;
         Ui.rune(this.g, r, cx + (cw - 3 - z) / 2, cy + 3, z);
         Ui.center(this.g, r.title, cx + (cw - 3) / 2, cy + ch - 11, this.al(0xFF000000 | Dust.mix(r.c1, 0xFFFFFF, 0.5)), (float)Math.min(0.8, (cw - 5) / this.font.width(r.title)));
      }

      double sy = this.bottom() - 40;
      for (int i = 0; i < 3; i++) {
         double sx = x + w / 2 - 54 + i * 38;
         int k = i;
         this.spot(sx, sy, 32, 32, () -> {
            if (k < MIX.size()) {
               MIX.remove(k);
            }
         });
         this.g.renderOutline((int)sx, (int)sy, 32, 32, this.al(i < MIX.size() ? GOLD : 0x80807098));
         if (i < MIX.size()) {
            Ui.rune(this.g, MIX.get(i), sx + 6, sy + 6, 20);
         }

         if (i < 2) {
            this.g.drawString(this.font, "+", (int)sx + 33, (int)sy + 12, this.al(SOFT));
         }
      }

      Formula f = Formula.of(MIX);
      if (f == null) {
         double q = this.right();
         Ui.fx(this.g, Shade.CIRCLE, q + w / 2, this.ly + this.ph / 2, w * 0.4, 1, this.fade * 0.18, 0xE43FCB, 0xFFFFFF, 7, 0);
         this.text(q + 10, this.ly + this.ph / 2 - 12, w - 20, "A mistura aparece aqui.", SOFT, 1);
      } else {
         this.detail(f, this.right());
      }
   }

   /** O que o livro mostra de uma magia que ninguem anotou: quantas runas, uma delas, e so. */
   private void locked(Formula f, double x) {
      double y = this.top(), w = this.inner(), vh = Math.min(w * 0.5, this.ph * 0.33);
      boolean mixing = tab == 2;
      this.title(x, y + 2, "Página arrancada", 0xFF9A8CB8);
      this.g.fill((int)x + 6, (int)y + 22, (int)(x + w) - 6, (int)(y + 22 + vh), this.al(0x70080312));
      for (int i = 0; i < 9; i++) {
         this.g.fill((int)x + 6, (int)(y + 24 + i * vh / 9), (int)(x + 12 + 5 * Math.sin(i * 2.7)), (int)(y + 24 + (i + 1) * vh / 9), this.al(0x50E8C27A));
      }

      Ui.center(this.g, "?", x + w / 2, y + 22 + vh / 2 - 13, this.al(0xFFE8C27A), 3);
      double z = 18, yy = y + 32 + vh, x0 = x + w / 2 - (f.level() * (z + 14) - 14) / 2.0;
      for (int i = 0; i < f.level(); i++) {
         if (i == 0 || mixing) {
            Ui.rune(this.g, f.runes.get(i), x0 + i * (z + 14), yy, z);
         } else {
            Ui.center(this.g, "?", x0 + i * (z + 14) + z / 2, yy + 3, this.al(SOFT), 1.4F);
         }
      }

      this.text(x, yy + z + 9, w, mixing ? "Ninguém anotou essa mistura no seu livro. Desenhe no ar para ver o que acontece, ou ache a página dela." : f.kind() + ", e uma das runas é " + f.runes.get(0).title + ". Teste misturas ou procure a página dela: flutuando pelo mundo, em baús ou com monstros.", SOFT, 0.9F);
   }

   @Override
   public void removed() {
      Reel.drop();
   }

   /** A terceira runa de uma fusao: cada uma carrega a magia com mais um elemento. */
   private void charges(Formula f, double x, double y, double w) {
      List<Formula> l = Formula.all().stream().filter(q -> q.infusion != null && q.form.equals(f.form)).toList();
      if (l.isEmpty()) {
         return;
      }

      double z = 11, gap = Math.min(4, (w - 42 - l.size() * z) / l.size()), x0 = x + 42;
      for (Formula q : l) {
         boolean on = q.id.equals(f.id);
         if (this.spot(x0 - 1, y - 1, z + 2, z + 2, () -> {
            picked = on ? q.form : q.id;
            if (tab == 2) {
               MIX.clear();
               MIX.addAll(Formula.of(picked).runes);
            }

            Draw.sound(SoundEvents.AMETHYST_BLOCK_HIT, 1.6F, 0.6F);
         })) {
            Ui.center(this.g, q.name, x + w / 2, y - 10, this.al(0xFFFFFFFF), 0.8F);
         }

         this.g.fill((int)x0 - 1, (int)y - 1, (int)(x0 + z) + 1, (int)(y + z) + 1, this.al(on ? 0xFF4A3470 : 0x80140828));
         if (on) {
            this.g.renderOutline((int)x0 - 2, (int)y - 2, (int)z + 4, (int)z + 4, this.al(GOLD));
         }

         Ui.rune(this.g, q.infusion, x0 + 1, y + 1, z - 2);
         x0 += z + gap;
      }

      this.text(x, y + 2, 42, "+ 1 runa", SOFT, 0.8F);
   }

   private void detail(Formula f, double x) {
      if (!Mine.has(f)) {
         this.locked(f, x);
         return;
      }

      double y = this.top(), w = this.inner();
      this.title(x, y + 2, f.name, 0xFF000000 | Dust.mix(f.c1(), 0xFFFFFF, 0.4));
      Ui.center(this.g, f.kind() + "  ·  " + (f.infusion == null && f.blood() > 0 ? f.blood() / 2.0 + " corações" : f.cost() + " de mana"), x + w / 2, y + 18, this.al(SOFT), 0.8F);
      double r = Math.min(w * 0.12, this.ph * 0.085), vh = Math.min(w * 0.48, this.ph * 0.31), vw = vh * 16 / 9;
      double yy = y + 36 + r * 3.4;
      if (Reel.draw(this.g, f, x + w / 2 - vw / 2, y + 30, vw, vh, this.fade)) {
         yy = y + 37 + vh;
      } else {
         this.gem(f, x + w / 2, y + 31 + r * 1.6, r);
      }
      int n = f.runes.size();
      double z = 18, x0 = x + w / 2 - (n * (z + 14) - 14) / 2.0;
      for (int i = 0; i < n; i++) {
         Ui.rune(this.g, f.runes.get(i), x0 + i * (z + 14), yy, z);
         if (i < n - 1) {
            this.g.drawString(this.font, "+", (int)(x0 + i * (z + 14) + z + 4), (int)yy + 5, this.al(SOFT));
         }
      }

      List<double[]> own = n > 1 ? Mine.drawing(f.id) : null;
      if (own != null) {
         this.g.drawString(this.font, "ou", (int)(x + 2), (int)yy + 5, this.al(SOFT));
         Ui.glyph(this.g, own, x + 16, yy, z, f.c1(), 0xFFFFFF, this.fade, 1);
      }

      yy += z + 8;
      float k = f.infusion != null ? 0.82F : 0.95F;
      while (k > 0.6F && this.font.split(net.minecraft.network.chat.Component.literal(f.text()), (int)(w / k)).size() * 10 * k > this.bottom() - 35 - yy) {
         k -= 0.05F;
      }

      this.text(x, yy, w, f.text(), INK, k);
      this.charges(f, x, this.bottom() - 31, w);
      this.button(x, this.bottom() - 16, w, n == 1 ? "Trocar o desenho" : own == null ? "Dar um desenho só para ela" : "Trocar o desenho dela", f.c1(), () -> Minecraft.getInstance().setScreen(new PadScreen(this, f.id)));
   }

   private void all() {
      List<Formula> l = Formula.book();
      double x = this.left(), y = this.top(), w = this.inner();
      int cols = 6, rows = Math.max(3, (int)((this.bottom() - y - 48) / (w / cols)));
      int per = cols * rows, pages = (l.size() + per - 1) / per;
      page = Math.max(0, Math.min(pages - 1, page));
      this.title(x, y + 2, "Magias", GOLD);
      Ui.center(this.g, Mine.known() + " de " + l.size() + " magias  ·  " + Mine.mixes() + " de " + Formula.all().size() + " combinações", x + w / 2, y + 17, this.al(SOFT), 0.7F);
      double c = w / cols;
      String over = null;
      for (int i = 0; i < per && page * per + i < l.size(); i++) {
         Formula f = l.get(page * per + i);
         double cx = x + i % cols * c, cy = y + 28 + i / cols * c;
         if (this.spot(cx, cy, c, c, () -> {
            picked = f.id;
            Draw.sound(SoundEvents.AMETHYST_BLOCK_HIT, 1.4F, 0.6F);
         })) {
            over = Mine.has(f) ? f.name : "Ainda não descoberta";
            this.g.fill((int)cx, (int)cy, (int)(cx + c), (int)(cy + c), this.al(0x60503080));
         }

         if (Formula.of(picked) != null && f.form.equals(Formula.of(picked).form)) {
            this.g.renderOutline((int)cx, (int)cy, (int)c, (int)c, this.al(GOLD));
         }

         if (Mine.has(f)) {
            Ui.orb(this.g, f, cx + c / 2, cy + c / 2, c * (0.16 + 0.035 * f.level()));
         } else {
            this.g.renderOutline((int)(cx + c * 0.24), (int)(cy + c * 0.2), (int)(c * 0.52), (int)(c * 0.6), this.al(0x607A6AA8));
            Ui.center(this.g, "?", cx + c / 2, cy + c / 2 - 4, this.al(0xFF6E6290), 1);
         }
      }

      if (over != null) {
         Ui.center(this.g, over, x + w / 2, this.bottom() - 26, this.al(0xFFFFFFFF), 0.9F);
      }

      if (page > 0) {
         this.button(x, this.bottom() - 15, 20, "<", 0x8A7AB8, () -> this.turn(-1, () -> page--));
      }

      Ui.center(this.g, (page + 1) + " / " + pages, x + w / 2, this.bottom() - 11, this.al(SOFT), 0.9F);
      if (page < pages - 1) {
         this.button(x + w - 20, this.bottom() - 15, 20, ">", 0x8A7AB8, () -> this.turn(1, () -> page++));
      }

      Formula f = Formula.of(picked);
      if (f != null) {
         this.detail(f, this.right());
      }
   }

   private double toggle(double x, double y, String title, String text, boolean on, Runnable flip) {
      double w = this.inner();
      boolean over = this.spot(x, y, w, 40, () -> {
         flip.run();
         Mine.save();
         Draw.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.4F);
      });
      this.g.fill((int)x, (int)y, (int)(x + w), (int)y + 40, this.al(over ? 0x70503080 : 0x40100420));
      int bx = (int)(x + w) - 30, by = (int)y + 6;
      this.g.fill(bx, by, bx + 24, by + 11, this.al(on ? 0xFF3E8F72 : 0xFF3A2E54));
      this.g.fill(on ? bx + 13 : bx + 1, by + 1, on ? bx + 23 : bx + 11, by + 10, this.al(on ? 0xFFDFFFF2 : 0xFF9A8CB8));
      this.g.drawString(this.font, title, (int)x + 6, (int)y + 7, this.al(INK));
      this.text(x + 6, y + 20, w - 12, text, SOFT, 0.75F);
      return y + 45;
   }

   private void config() {
      double x = this.left(), y = this.top(), w = this.inner(), r = this.right();
      this.title(x, y + 2, "Config", GOLD);
      double yy = this.toggle(x, y + 24, "Ajuda ao desenhar", "Os textos que dizem qual botão risca, conjura e guarda.", Mine.tipsDraw, () -> Mine.tipsDraw = !Mine.tipsDraw);
      yy = this.toggle(x, yy, "Ajuda das magias", "Os textos que ensinam a usar o laço, a possessão e afins.", Mine.tipsSpell, () -> Mine.tipsSpell = !Mine.tipsSpell);
      String[] mode = {"Discretas", "Fortes", "Escondidas"};
      this.text(x + 6, yy + 4, w, "Runas na tela ao desenhar", INK, 1);
      for (int i = 0; i < 3; i++) {
         int q = i;
         this.button(x + i * (w / 3), yy + 16, w / 3 - 3, mode[i], Mine.sheet == i ? 0x5FE0B4 : 0x6A5A90, () -> {
            Mine.sheet = q;
            Mine.save();
         });
      }
      this.title(r, y + 2, "Teclas", GOLD);
      net.minecraft.client.KeyMapping[] keys = {ClientSide.DRAW, ClientSide.WIPE, ClientSide.UNDO, ClientSide.TOME};
      String[] what = {"Desenhar e conjurar", "Apagar os riscos", "Desfazer magia", "Abrir o grimório"};
      for (int i = 0; i < keys.length; i++) {
         double ky = y + 24 + i * 15;
         String n = ClientSide.name(keys[i]);
         this.g.drawString(this.font, what[i], (int)r, (int)ky, this.al(INK));
         this.g.drawString(this.font, n, (int)(r + w) - this.font.width(n), (int)ky, this.al(GOLD));
      }

      this.button(r, y + 88, w, "Trocar teclas", 0x8A7AB8, () -> {
         Minecraft mc = Minecraft.getInstance();
         mc.setScreen(new net.minecraft.client.gui.screens.controls.KeyBindsScreen(this, mc.options));
      });
      double cy = this.bottom() - 26;
      this.g.fill((int)r, (int)cy - 6, (int)(r + w), (int)cy - 5, this.al(0x80E8C27A));
      Ui.center(this.g, "Glyph Magic, criado por Meln", r + w / 2, cy + 2, this.al(INK), (float)Math.min(1, w / this.font.width("Glyph Magic, criado por Meln")));
   }

   // ---- cliques ----

   @Override
   public boolean mouseClicked(double x, double y, int b) {
      if (b == 0 && this.flip >= 0.55) {
         for (int i = this.hots.size() - 1; i >= 0; i--) {
            Hot h = this.hots.get(i);
            if (x >= h.x && x < h.x + h.w && y >= h.y && y < h.y + h.h) {
               h.run.run();
               return true;
            }
         }
      }

      return super.mouseClicked(x, y, b);
   }

   @Override
   public boolean mouseScrolled(double x, double y, double d) {
      if (tab == 3 && this.flip >= 1) {
         int p = page - (int)Math.signum(d);
         if (p >= 0 && p <= Formula.book().size() / 18) {
            this.turn(d < 0 ? 1 : -1, () -> page = p);
         }
      } else if (tab == 7 && this.flip >= 1 && GuidePages.scroll(d < 0 ? 1 : -1) || tab == 8 && this.flip >= 1 && LorePages.scroll(d < 0 ? 1 : -1)) {
         this.turn(d < 0 ? 1 : -1, () -> {
         });
      }

      return true;
   }

   @Override
   public boolean keyPressed(int key, int scan, int mod) {
      if (ClientSide.TOME.matches(key, scan)) {
         this.onClose();
         return true;
      }

      return super.keyPressed(key, scan, mod);
   }

   static void server(String a) {
      CompoundTag t = new CompoundTag();
      t.putString("a", a);
      Net.toServer("historia", t);
   }
}
