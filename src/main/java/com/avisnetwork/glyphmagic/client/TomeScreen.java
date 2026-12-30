package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.client.CustomSpellsClient.AcceptResult;
import com.avisnetwork.glyphmagic.client.CustomSpellsClient.Offer;
import com.avisnetwork.glyphmagic.client.GlowRender.Batch;
import com.avisnetwork.glyphmagic.client.SpellOptions.Option;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.custom.CustomDelivery;
import com.avisnetwork.glyphmagic.custom.CustomLimits;
import com.avisnetwork.glyphmagic.custom.CustomSpell;
import com.avisnetwork.glyphmagic.custom.GlyphSimilarity;
import com.avisnetwork.glyphmagic.custom.OptionKind;
import com.avisnetwork.glyphmagic.custom.PartType;
import com.avisnetwork.glyphmagic.custom.SoundIds;
import com.avisnetwork.glyphmagic.custom.SpellPart;
import com.avisnetwork.glyphmagic.custom.GlyphSimilarity.Verdict;
import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer.Point;
import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer.Result;
import com.avisnetwork.glyphmagic.spell.Sounds;
import com.avisnetwork.glyphmagic.magic.Formula;
import com.avisnetwork.glyphmagic.spell.Spell;
import com.avisnetwork.glyphmagic.spell.SpellRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

public class TomeScreen extends Screen {
   private static final ResourceLocation BOOK = GlyphMagic.id("textures/gui/tome.png");
   private static final int TEX_W = 512;
   private static final int TEX_H = 320;
   private static final int LEFT_X = 28;
   private static final int RIGHT_X = 262;
   private static final int PAGE_Y = 18;
   private static final int PAGE_W = 222;
   private static final int PAGE_H = 280;
   private static final int INSET = 14;
   private static final int FIRST_SPELL_PAGE = 4;
   private static final int COMBO_PAGE = 4 + Spell.values().length;
   private static final int PRACTICE_PAGE = COMBO_PAGE + 2;
   private static final int CUSTOM_TOC_PAGE = PRACTICE_PAGE + 2;
   private static final int CREATE_PAGE = CUSTOM_TOC_PAGE + 2;
   private static final int TUNE_PAGE = CREATE_PAGE + 2;
   private static final int FIRST_CUSTOM_PAGE = TUNE_PAGE + 2;
   private static final int TOC_PER_PAGE = 16;
   private static final int INK = -12899814;
   private static final int INK_SOFT = -9742269;
   private static final int TITLE = -11918512;
   private static final int RED = -6671580;
   private static final int GREEN = -13730510;
   private static final int ORANGE = -6660076;
   private static final int[] PALETTE = new int[]{
      16728128, 16751164, 16766023, 10215773, 4183146, 4186309, 9427199, 6257663, 12739839, 16740312, 16053492, 9211020
   };
   private static int lastSpread;
   private int spread;
   private int bookX;
   private int bookY;
   private int bookW;
   private int bookH;
   private float k;
   private float textScale;
   private PageButton prev;
   private PageButton next;
   private Button clear;
   private final long openedNanos = System.nanoTime();
   private final List<List<float[]>> practiceStrokes = new ArrayList();
   private List<float[]> practiceCurrent;
   private Result practiceResult;
   private boolean measuring;
   private int contentBottom;
   private final List<TomeScreen.Hot> hots = new ArrayList();
   private final List<TomeScreen.Hot> modalHots = new ArrayList();
   private boolean drawingOverlay;
   private double clickX;
   private double clickY;
   private static final int FOCUS_NONE = 0;
   private static final int FOCUS_NAME = 1;
   private static final int FOCUS_SEARCH = 2;
   private int focus;
   private TomeScreen.IntSetter dragSetter;
   private int dragX0;
   private int dragX1;
   private int dragMin;
   private int dragMax;
   private static TomeScreen.Editor editor = new TomeScreen.Editor();
   private final List<List<float[]>> drawStrokes = new ArrayList();
   private List<float[]> drawCurrent;
   private int[] createCanvas;
   private int editPart = -1;
   private OptionKind pickKind;
   private String pickTitle = "";
   private Consumer<Option> pickTarget;
   private String pickQuery = "";
   private String pickMod = "";
   private String pickResultsFor;
   private List<Option> pickResults = new ArrayList();
   private int pickScroll;
   private int pickVisible = 1;
   private String shareMenuFor;
   private String deleteConfirmFor;
   private Component toast;
   private int toastColor;
   private long toastNanos;
   private static final int KEY_BACKSPACE = 259;
   private static final int KEY_ENTER = 257;
   private static final int KEY_ESCAPE = 256;

   public TomeScreen() {
      super(Mc.tr("item.glyphmagic.spell_tome"));
      this.spread = Math.max(0, Math.min(spreads() - 1, lastSpread));
   }

   private static int pageCount() {
      return FIRST_CUSTOM_PAGE + CustomSpellsClient.count();
   }

   private static int spreads() {
      return (pageCount() + 1) / 2;
   }

   protected void init() {
      this.bookW = (int)Math.min(Math.min(this.width - 12, (this.height - 8) * 1.6F), 460.0F);
      this.bookH = (int)(this.bookW * 320 / 512.0F);
      this.bookX = (this.width - this.bookW) / 2;
      this.bookY = (this.height - this.bookH) / 2;
      this.k = this.bookW / 512.0F;
      this.textScale = Math.max(0.55F, Math.min(1.0F, this.k * 1.25F));
      int by = this.bookY + (int)(294.0F * this.k) - 13;
      this.prev = (PageButton)this.addRenderableWidget(new PageButton(this.bookX + (int)(34.0F * this.k), by, false, b -> this.turn(-1), true));
      this.next = (PageButton)this.addRenderableWidget(new PageButton(this.bookX + (int)(478.0F * this.k) - 23, by, true, b -> this.turn(1), true));
      int[] c = this.canvasRect();
      this.clear = (Button)this.addRenderableWidget(
         Button.builder(Mc.tr("screen.glyphmagic.tome.clear"), b -> this.clearPractice())
            .bounds(c[0] + c[2] / 2 - 30, c[1] + c[3] + 3, 60, 16)
            .build()
      );
      this.updateWidgets();
   }

   private void updateWidgets() {
      this.spread = Math.max(0, Math.min(spreads() - 1, this.spread));
      boolean overlay = this.editPart >= 0 || this.pickKind != null;
      this.prev.visible = this.spread > 0 && !overlay;
      this.next.visible = this.spread < spreads() - 1 && !overlay;
      this.clear.visible = this.spread == PRACTICE_PAGE / 2 && !overlay;
      lastSpread = this.spread;
      if (this.spread != CREATE_PAGE / 2 && this.focus == 1) {
         this.focus = 0;
      }
   }

   private void turn(int dir) {
      int s = Math.max(0, Math.min(spreads() - 1, this.spread + dir));
      if (s != this.spread) {
         this.spread = s;
         this.shareMenuFor = null;
         this.deleteConfirmFor = null;
         this.updateWidgets();
      }
   }

   private void jumpToPage(int page, boolean sound) {
      int s = page / 2;
      if (s != this.spread) {
         this.spread = s;
         this.shareMenuFor = null;
         this.deleteConfirmFor = null;
         this.updateWidgets();
         if (sound) {
            pageTurnSound();
         }
      }
   }

   private int[] contentRect(int page) {
      int px = page % 2 == 0 ? 28 : 262;
      return new int[]{this.bookX + (int)((px + 14) * this.k), this.bookY + (int)(32.0F * this.k), (int)(194.0F * this.k), (int)(242.0F * this.k)};
   }

   private boolean overlayActive() {
      return !CustomSpellsClient.offers().isEmpty() || this.editPart >= 0 || this.pickKind != null;
   }

   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(gg);
      this.drawBook(new GuiCtx(gg), mouseX, mouseY);
      super.render(gg, mouseX, mouseY, partialTick);
      this.drawOverlay(new GuiCtx(gg), mouseX, mouseY);
   }

   private void drawBook(GuiCtx g, int mouseX, int mouseY) {
      if (this.overlayActive()) {
         mouseY = -1000;
         mouseX = -1000;
      }

      g.blit(BOOK, this.bookX, this.bookY, this.bookW, this.bookH, 0, 0, 512, 320, 512, 320);
      this.hots.clear();
      this.createCanvas = null;

      for (int side = 0; side < 2; side++) {
         int page = this.spread * 2 + side;
         if (page < pageCount()) {
            this.renderPage(g, page, mouseX, mouseY);
         }
      }
   }

   private void drawOverlay(GuiCtx g, int mouseX, int mouseY) {
      this.modalHots.clear();
      boolean offer = !CustomSpellsClient.offers().isEmpty();
      boolean panel = this.editPart >= 0 || this.pickKind != null;
      boolean showToast = this.toast != null && System.nanoTime() - this.toastNanos < 3500000000L;
      if (offer || panel || showToast) {
         g.push();
         g.nextLayer();
         this.drawingOverlay = true;

         try {
            if (panel) {
               int mx = offer ? -1000 : mouseX;
               int my = offer ? -1000 : mouseY;
               if (this.pickKind != null) {
                  this.pickerPanel(g, mx, my);
               } else {
                  this.effectPanel(g, mx, my);
               }
            }

            if (offer) {
               this.modalHots.clear();
               if (panel) {
                  g.nextLayer();
               }

               this.offerPrompt(g, (Offer)CustomSpellsClient.offers().get(0), mouseX, mouseY);
            }
         } finally {
            this.drawingOverlay = false;
         }

         if (showToast) {
            int w = (int)(this.font.width(this.toast) * this.textScale);
            int y = Math.max(2, this.bookY - 12);
            g.fill(this.width / 2 - w / 2 - 4, y - 2, this.width / 2 + w / 2 + 4, y + (int)(10.0F * this.textScale) + 1, -1072689128);
            this.drawScaled(g, this.toast, this.width / 2 - w / 2, y, this.textScale, 0xFF000000 | this.toastColor);
         }

         g.pop();
      }
   }

   private void addHot(TomeScreen.Hot h) {
      (this.drawingOverlay ? this.modalHots : this.hots).add(h);
   }

   private static boolean fixedLayout(int page) {
      return page == PRACTICE_PAGE + 1 || page == CREATE_PAGE;
   }

   private static boolean pageNumber(int page) {
      return page != PRACTICE_PAGE + 1 && (page < CREATE_PAGE || page > TUNE_PAGE + 1);
   }

   private void renderPage(GuiCtx g, int page, int mouseX, int mouseY) {
      int[] r = this.contentRect(page);
      float base = this.textScale;
      if (!fixedLayout(page)) {
         this.measuring = true;
         float s = base;

         while (true) {
            this.textScale = s;
            this.contentBottom = 0;
            this.pageContent(g, page, r, mouseX, mouseY);
            if (this.contentBottom <= r[1] + r[3] || s <= 0.5F) {
               this.measuring = false;
               break;
            }

            s -= 0.04F;
         }
      }

      this.pageContent(g, page, r, mouseX, mouseY);
      this.textScale = base;
      if (pageNumber(page)) {
         String num = Integer.toString(page + 1);
         float s = this.textScale * 0.85F;
         int cx = r[0] + r[2] / 2;
         int y = this.bookY + (int)(286.0F * this.k);
         this.drawScaled(g, Mc.lit(num), cx - (int)(this.font.width(num) * s / 2.0F), y, s, -9742269);
      }
   }

   private void pageContent(GuiCtx g, int page, int[] r, int mouseX, int mouseY) {
      if (page == 0) {
         this.welcomePage(g, r);
      } else if (page == 1) {
         this.howToPage(g, r);
      } else if (page == 2) {
         this.tipsPage(g, r);
      } else if (page == 3) {
         this.contentsPage(g, r, mouseX, mouseY);
      } else if (page < COMBO_PAGE) {
         this.spellPage(g, r, Spell.values()[page - 4]);
      } else if (page == COMBO_PAGE) {
         this.comboPickPage(g, r, mouseX, mouseY);
      } else if (page == COMBO_PAGE + 1) {
         this.comboResultPage(g, r);
      } else if (page == PRACTICE_PAGE) {
         this.practiceInfoPage(g, r);
      } else if (page == PRACTICE_PAGE + 1) {
         if (!this.measuring) {
            this.practiceCanvasPage(g, r);
         }
      } else if (page == CUSTOM_TOC_PAGE) {
         this.customContentsPage(g, r, mouseX, mouseY, 0);
      } else if (page == CUSTOM_TOC_PAGE + 1) {
         this.customContentsPage(g, r, mouseX, mouseY, 1);
      } else if (page == CREATE_PAGE) {
         this.createSymbolPage(g, r, mouseX, mouseY);
      } else if (page == CREATE_PAGE + 1) {
         this.createFormPage(g, r, mouseX, mouseY);
      } else if (page == TUNE_PAGE) {
         this.modifiersPage(g, r, mouseX, mouseY);
      } else if (page == TUNE_PAGE + 1) {
         this.lookPage(g, r, mouseX, mouseY);
      } else {
         int i = page - FIRST_CUSTOM_PAGE;
         List<CustomSpell> list = CustomSpellsClient.spells();
         if (i >= 0 && i < list.size()) {
            this.customSpellPage(g, r, (CustomSpell)list.get(i), mouseX, mouseY);
         }
      }
   }

   private void welcomePage(GuiCtx g, int[] r) {
      int y = r[1] + 4;
      y = this.title(g, Mc.lit("Glyph Magic"), r, y, 1.8F);
      y = this.centered(g, Mc.tr("screen.glyphmagic.tome.subtitle"), r, y + 1, 0.85F, -9742269) + 6;
      this.divider(g, r, y);
      y += 7;
      y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.welcome"), r[0], y, r[2], 1.0F, -12899814);
      int size = Math.min(r[2] / 2, r[1] + r[3] - y - 18);
      if (size > 30 && !this.measuring) {
         int px = r[0] + (r[2] - size) / 2;
         int py = y + 8;
         GlyphDiagram.panel(g, px, py, size, size);
         GlyphDiagram.draw(g, this.font, Spell.DOMINIO, px, py, size, this.seconds(), true);
      }
   }

   private void howToPage(GuiCtx g, int[] r) {
      int y = r[1] + 4;
      y = this.title(g, Mc.tr("screen.glyphmagic.tome.how_title"), r, y, 1.4F) + 6;
      Component[] steps = new Component[]{
         Mc.tr("screen.glyphmagic.tome.how1", GlyphKeys.DETACH.getTranslatedKeyMessage()),
         Mc.tr("screen.glyphmagic.tome.how2", GlyphKeys.DRAW.getTranslatedKeyMessage()),
         Mc.tr("screen.glyphmagic.tome.how3", GlyphKeys.DRAW.getTranslatedKeyMessage()),
         Mc.tr("screen.glyphmagic.tome.how4", GlyphKeys.CAST.getTranslatedKeyMessage()),
         Mc.tr("screen.glyphmagic.tome.how_combo", GlyphKeys.SEAL.getTranslatedKeyMessage()),
         Mc.tr("screen.glyphmagic.tome.how5", GlyphKeys.DETACH.getTranslatedKeyMessage())
      };

      for (int i = 0; i < steps.length; i++) {
         String n = i + 1 + ".";
         float s = this.textScale;
         this.drawScaled(g, Mc.lit(n).withStyle(ChatFormatting.BOLD), r[0], y, s, -11918512);
         int indent = (int)(this.font.width("6. ") * s) + 2;
         y = this.paragraph(g, steps[i], r[0] + indent, y, r[2] - indent, 1.0F, -12899814) + 4;
      }
   }

   private void tipsPage(GuiCtx g, int[] r) {
      int y = r[1] + 4;
      y = this.title(g, Mc.tr("screen.glyphmagic.tome.tips_title"), r, y, 1.4F) + 6;
      Component[] tips = new Component[]{
         Mc.tr("screen.glyphmagic.tome.tip1"),
         Mc.tr("screen.glyphmagic.tome.tip2"),
         Mc.tr("screen.glyphmagic.tome.tip3"),
         Mc.tr("screen.glyphmagic.tome.tip4"),
         Mc.tr("screen.glyphmagic.tome.tip5", GlyphKeys.SPELLBOOK.getTranslatedKeyMessage()),
         Mc.tr("screen.glyphmagic.tome.tip6")
      };

      for (Component tip : tips) {
         this.drawScaled(g, Mc.lit("✦"), r[0], y, this.textScale, -11918512);
         int indent = (int)(9.0F * this.textScale) + 2;
         y = this.paragraph(g, tip, r[0] + indent, y, r[2] - indent, 1.0F, -12899814) + 4;
      }
   }

   private void contentsPage(GuiCtx g, int[] r, int mouseX, int mouseY) {
      int y = r[1] + 4;
      y = this.title(g, Mc.tr("screen.glyphmagic.tome.contents_title"), r, y, 1.4F) + 4;
      Spell[] spells = Spell.values();
      int bottom = r[1] + r[3];
      float s = Math.min(this.textScale, (bottom - y) / ((spells.length + 2.8F) * 10.5F));
      int line = Math.max(6, (int)(10.5F * s));

      for (int i = 0; i < spells.length; i++) {
         Spell spell = spells[i];
         this.tocLine(g, r, y + i * line, line, s, spell.displayName(), spell.color(), 4 + i, mouseX, mouseY);
      }

      int ly = y + spells.length * line + line / 2;
      this.tocLine(g, r, ly, line, s, Mc.tr("screen.glyphmagic.tome.combo_title").withStyle(ChatFormatting.ITALIC), 16766023, COMBO_PAGE, mouseX, mouseY);
      ly += line;
      this.tocLine(g, r, ly, line, s, Mc.tr("screen.glyphmagic.tome.custom_title").withStyle(ChatFormatting.ITALIC), 12739839, CUSTOM_TOC_PAGE, mouseX, mouseY);
   }

   private void tocLine(GuiCtx g, int[] r, int ly, int line, float s, Component label, int rgb, int page, int mouseX, int mouseY) {
      boolean hover = mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= ly - 1 && mouseY < ly + line - 1;
      int sw = Math.max(3, (int)(6.0F * s));
      if (!this.measuring) {
         g.fill(r[0], ly + 1, r[0] + sw, ly + 1 + sw, 0xFF000000 | darken(rgb, 0.75F));
      }

      Component name = label.copy().withStyle(hover ? ChatFormatting.UNDERLINE : ChatFormatting.RESET);
      this.drawScaled(g, name, r[0] + sw + 4, ly, s, hover ? -11918512 : -12899814);
      String pg = Integer.toString(page + 1);
      int pw = (int)(this.font.width(pg) * s);
      this.drawScaled(g, Mc.lit(pg), r[0] + r[2] - pw, ly, s, -9742269);
      int nameEnd = r[0] + sw + 4 + (int)(this.font.width(name) * s) + 3;

      for (int dx = nameEnd; !this.measuring && dx < r[0] + r[2] - pw - 3; dx += 3) {
         g.fill(dx, ly + (int)(7.0F * s), dx + 1, ly + (int)(7.0F * s) + 1, 1610612736);
      }

      if (!this.measuring) {
         this.addHot(new TomeScreen.Hot(r[0], ly - 1, r[0] + r[2], ly + line - 1, () -> this.jumpToPage(page, true)));
      }
   }

   private void spellPage(GuiCtx g, int[] r, Spell spell) {
      int y = r[1] + 2;
      Component name = spell.displayName();
      float ts = 1.5F * this.textScale;
      int tw = (int)(this.font.width(name) * ts);
      this.drawScaled(g, name, r[0] + (r[2] - tw) / 2, y, ts, 0xFF000000 | darken(spell.color(), 0.55F));
      y += (int)(10.0F * ts);
      y = this.centered(g, Mc.tr("screen.glyphmagic.spellbook.glyph", spell.glyphName()), r, y, 0.8F, -9742269) + 3;
      Component infusion = Mc.tr("screen.glyphmagic.tome.infusion", spell.infusion());
      int textReserve = this.linesHeight(spell.description(), r[2], 1.0F)
         + 3
         + this.linesHeight(spell.details(), r[2], 0.9F)
         + 3
         + this.linesHeight(infusion, r[2], 0.95F)
         + 5;
      int size = Math.max(30, Math.min(r[2], r[1] + r[3] - y - textReserve));
      int px = r[0] + (r[2] - size) / 2;
      if (!this.measuring) {
         GlyphDiagram.panel(g, px, y, size, size);
         GlyphDiagram.draw(g, this.font, spell, px, y, size, this.seconds(), true);
      }

      y += size + 5;
      y = this.paragraph(g, spell.description(), r[0], y, r[2], 1.0F, -12899814) + 3;
      y = this.paragraph(g, spell.details(), r[0], y, r[2], 0.9F, -11918512) + 3;
      this.paragraph(g, infusion, r[0], y, r[2], 0.95F, ORANGE);
   }

   private static final List<Spell> COMBO = new ArrayList<>();

   /** Pagina de montar combinacoes: clicar nas magias mostra ao lado o feitico que elas formam. */
   private void comboPickPage(GuiCtx g, int[] r, int mouseX, int mouseY) {
      int y = r[1] + 4;
      y = this.title(g, Mc.tr("screen.glyphmagic.tome.combo_title"), r, y, 1.4F) + 4;
      y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.combo_help", GlyphKeys.SEAL.getTranslatedKeyMessage()), r[0], y, r[2], 0.8F, INK) + 5;
      Spell[] all = Spell.values();
      int line = Math.max(6, Math.min((int)(11.5F * this.textScale), (r[1] + r[3] - y) / all.length));
      float s = Math.min(this.textScale, line / 10.5F);
      for (int i = 0; i < all.length; i++) {
         Spell spell = all[i];
         int ly = y + i * line;
         int at = COMBO.indexOf(spell);
         boolean hover = mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= ly - 1 && mouseY < ly + line - 1;
         int box = Math.max(5, (int)(8.0F * s));
         if (!this.measuring) {
            g.fill(r[0], ly, r[0] + box, ly + box, 0xFF000000 | darken(spell.color(), at >= 0 ? 0.55F : 0.9F));
            if (at < 0) {
               g.fill(r[0] + 1, ly + 1, r[0] + box - 1, ly + box - 1, 0xFFE9D9B4);
            }

            this.addHot(new TomeScreen.Hot(r[0], ly - 1, r[0] + r[2], ly + line - 1, () -> this.toggleCombo(spell)));
         }

         if (at >= 0) {
            this.drawScaled(g, Mc.lit(Integer.toString(at + 1)), r[0] + (int)(box * 0.25F), ly + 1, s * 0.8F, -1);
         }

         Component name = spell.displayName().withStyle(at >= 0 ? ChatFormatting.BOLD : hover ? ChatFormatting.UNDERLINE : ChatFormatting.RESET);
         this.drawScaled(g, name, r[0] + box + 4, ly, s, at >= 0 || hover ? TITLE : INK);
      }
   }

   private void toggleCombo(Spell s) {
      if (!COMBO.remove(s)) {
         if (COMBO.size() >= Formula.MAX) {
            COMBO.remove(COMBO.size() - 1);
         }

         COMBO.add(s);
      }

      pageTurnSound();
   }

   private void comboResultPage(GuiCtx g, int[] r) {
      int y = r[1] + 4;
      if (COMBO.isEmpty()) {
         this.paragraph(g, Mc.tr("screen.glyphmagic.tome.combo_empty"), r[0], y + 6, r[2], 1.0F, INK_SOFT);
         return;
      }

      Formula f = Formula.of(COMBO);
      y = this.paragraph(g, f.displayName().withStyle(ChatFormatting.BOLD), r[0], y, r[2], 1.25F, 0xFF000000 | darken(f.color(), 0.5F)) + 4;
      int size = Math.min(56, r[2] / 3 - 4);
      for (int i = 0; i < COMBO.size(); i++) {
         int x = r[0] + i * (size + 5);
         if (!this.measuring) {
            GlyphDiagram.panel(g, x, y, size, size);
            GlyphDiagram.draw(g, this.font, COMBO.get(i), x, y, size, this.seconds(), true);
         }
      }

      y += size + 6;
      this.divider(g, r, y);
      y += 6;
      y = this.paragraph(g, f.core().description(), r[0], y, r[2], 1.0F, INK) + 4;
      for (Spell s : f.infusions()) {
         y = this.paragraph(g, Mc.lit("+ ").append(s.infusion()), r[0], y, r[2], 1.0F, ORANGE) + 3;
      }

      String wait = Integer.toString(f.cooldownTicks(f.core()) / 20);
      this.paragraph(g, Mc.tr("screen.glyphmagic.tome.combo_wait", wait), r[0], y + 2, r[2], 0.9F, TITLE);
   }

   private void practiceInfoPage(GuiCtx g, int[] r) {
      int y = r[1] + 4;
      y = this.title(g, Mc.tr("screen.glyphmagic.tome.practice_title"), r, y, 1.4F) + 5;
      y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.practice_help"), r[0], y, r[2], 1.0F, -12899814) + 8;
      this.divider(g, r, y);
      y += 7;
      if (this.practiceResult != null && this.practiceResult.name() != null) {
         String glyph = this.practiceResult.name();
         double threshold = GlyphConfig.recognitionThreshold();
         int pct = (int)Math.round(this.practiceResult.score() * 100.0);
         boolean casts = this.practiceResult.score() >= threshold;
         y = this.centered(g, Mc.tr("screen.glyphmagic.tome.practice_match"), r, y, 0.85F, -9742269) + 1;
         float ts = 1.5F * this.textScale;
         Component nm = CustomSpellsClient.glyphTitle(glyph);
         this.drawScaled(
            g, nm, r[0] + (r[2] - (int)(this.font.width(nm) * ts)) / 2, y, ts, 0xFF000000 | darken(CustomSpellsClient.glyphColor(glyph), 0.55F)
         );
         y += (int)(11.0F * ts);
         int barX = r[0] + 4;
         int barW = r[2] - 8;
         int barH = Math.max(4, (int)(7.0F * this.textScale));
         if (!this.measuring) {
            g.fill(barX - 1, y - 1, barX + barW + 1, y + barH + 1, -10859976);
            g.fill(barX, y, barX + barW, y + barH, -2503766);
            g.fill(barX, y, barX + (int)(barW * this.practiceResult.score()), y + barH, casts ? -12606643 : -4894149);
            int tx = barX + (int)(barW * threshold);
            g.fill(tx, y - 2, tx + 1, y + barH + 2, -14018032);
         }

         y += barH + 4;
         y = this.centered(g, Mc.lit(pct + "%"), r, y, 1.1F, -12899814) + 3;
         Component verdict = casts
            ? Mc.tr("screen.glyphmagic.tome.practice_casts")
            : Mc.tr("screen.glyphmagic.tome.practice_fizzles", Math.round(threshold * 100.0));
         y = this.centered(g, verdict, r, y, 0.9F, casts ? -13730510 : -6671580) + 4;
         if (this.practiceResult.secondName() != null) {
            this.centered(
               g,
               Mc.tr(
                  "screen.glyphmagic.tome.practice_second",
                  CustomSpellsClient.glyphTitle(this.practiceResult.secondName()),
                  Math.round(this.practiceResult.secondScore() * 100.0)
               ),
               r,
               y,
               0.8F,
               -9742269
            );
         }
      } else {
         this.paragraph(g, Mc.tr("screen.glyphmagic.tome.practice_empty"), r[0], y, r[2], 1.0F, -9742269);
      }
   }

   private void practiceCanvasPage(GuiCtx g, int[] r) {
      int[] c = this.canvasRect();
      GlyphDiagram.panel(g, c[0], c[1], c[2], c[3]);
      if (this.practiceStrokes.isEmpty()) {
         Component hint = Mc.tr("screen.glyphmagic.tome.practice_draw_here");
         this.drawScaled(g, hint, c[0] + (c[2] - (int)(this.font.width(hint) * this.textScale)) / 2, c[1] + c[3] / 2 - 4, this.textScale, -9670758);
      } else {
         int rgb = 5949695;
         if (this.practiceResult != null
            && this.practiceResult.name() != null
            && this.practiceResult.score() >= GlyphConfig.recognitionThreshold()
            && this.practiceCurrent == null) {
            rgb = CustomSpellsClient.glyphColor(this.practiceResult.name());
         }

         drawGuiStrokes(g, this.practiceStrokes, rgb, Math.max(1.2F, c[3] / 70.0F));
      }
   }

   private static void drawGuiStrokes(GuiCtx g, List<List<float[]>> strokes, int rgb, float lw) {
      float rr = GlowRender.red(rgb);
      float gg = GlowRender.green(rgb);
      float bb = GlowRender.blue(rgb);
      Batch b = GlowRender.quads();

      for (List<float[]> st : strokes) {
         int n = st.size();
         if (n >= 2) {
            float[] xs = new float[n];
            float[] ys = new float[n];

            for (int i = 0; i < n; i++) {
               xs[i] = ((float[])st.get(i))[0];
               ys[i] = ((float[])st.get(i))[1];
            }

            GlowRender.polyline(b, xs, ys, n, lw * 3.5F, rr, gg, bb, 0.15F);
            GlowRender.polyline(b, xs, ys, n, lw * 1.6F, rr, gg, bb, 0.45F);
            GlowRender.polyline(b, xs, ys, n, lw * 0.6F, 0.8F + rr * 0.2F, 0.8F + gg * 0.2F, 0.8F + bb * 0.2F, 0.95F);
         }
      }

      GlowRender.draw(g, b);
      b = GlowRender.sprites();

      for (List<float[]> st : strokes) {
         if (!st.isEmpty()) {
            GlowRender.sprite(b, ((float[])st.get(0))[0], ((float[])st.get(0))[1], lw * 4.0F, 0.3F, 1.0F, 0.4F, 0.5F);
         }
      }

      GlowRender.draw(g, b);
   }

   private static void drawMini(GuiCtx g, double[][] drawing, int x, int y, int size, int rgb) {
      float pad = size * 0.14F;
      float span = size - 2.0F * pad;
      float rr = GlowRender.red(rgb);
      float gg = GlowRender.green(rgb);
      float bb = GlowRender.blue(rgb);
      float lw = Math.max(0.6F, size / 45.0F);
      Batch b = GlowRender.quads();

      for (double[] st : drawing) {
         int n = st.length / 2;
         if (n >= 2) {
            float[] xs = new float[n];
            float[] ys = new float[n];

            for (int i = 0; i < n; i++) {
               xs[i] = x + pad + (float)st[i * 2] * span;
               ys[i] = y + pad + (float)st[i * 2 + 1] * span;
            }

            GlowRender.polyline(b, xs, ys, n, lw * 2.6F, rr, gg, bb, 0.25F);
            GlowRender.polyline(b, xs, ys, n, lw * 0.8F, 0.85F + rr * 0.15F, 0.85F + gg * 0.15F, 0.85F + bb * 0.15F, 0.95F);
         }
      }

      GlowRender.draw(g, b);
   }

   private int[] canvasRect() {
      int[] r = this.contentRect(PRACTICE_PAGE + 1);
      return new int[]{r[0], r[1], r[2], r[3] + (int)(8.0F * this.k) - 20};
   }

   private void customContentsPage(GuiCtx g, int[] r, int mouseX, int mouseY, int half) {
      List<CustomSpell> list = CustomSpellsClient.spells();
      int y = r[1] + 4;
      if (half == 0) {
         y = this.title(g, Mc.tr("screen.glyphmagic.tome.custom_title"), r, y, 1.4F);
         y = this.centered(g, Mc.tr("screen.glyphmagic.tome.custom_count", list.size(), 32), r, y + 1, 0.8F, -9742269) + 5;
         if (list.isEmpty()) {
            y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.custom_empty"), r[0], y, r[2], 1.0F, -12899814) + 6;
            this.paragraph(g, Mc.tr("screen.glyphmagic.tome.custom_where"), r[0], y, r[2], 0.85F, -9742269);
            return;
         }
      }

      int from = half * 16;
      int to = Math.min(list.size(), from + 16);
      int line = (int)Math.ceil(10.5F * this.textScale);

      for (int i = from; i < to; i++) {
         CustomSpell s = (CustomSpell)list.get(i);
         Component label = SpellText.missing(s).isEmpty() ? Mc.lit(s.name) : Mc.lit(s.name + " ").append(Mc.lit("⚠").withStyle(ChatFormatting.RED));
         this.tocLine(g, r, y, line, this.textScale, label, s.color, FIRST_CUSTOM_PAGE + i, mouseX, mouseY);
         y += line;
      }

      if (half != 0) {
         if (to > from) {
            y += 6;
         }

         if (list.isEmpty()) {
            y = this.title(g, Mc.tr("screen.glyphmagic.tome.create_title"), r, y, 1.4F) + 4;
         }

         boolean full = CustomSpellsClient.full();
         int bh = (int)(16.0F * this.textScale) + 2;
         int gap = 4;
         int bw = (r[2] - gap) / 2;
         this.button(g, r[0], y, bw, bh, Mc.tr("screen.glyphmagic.tome.create_button"), !full, mouseX, mouseY, () -> {
            if (editor.editingId != null) {
               editor = new TomeScreen.Editor();
            }

            this.jumpToPage(CREATE_PAGE, true);
         });
         this.button(g, r[0] + bw + gap, y, r[2] - bw - gap, bh, Mc.tr("screen.glyphmagic.tome.import_button"), true, mouseX, mouseY, () -> {
            if (!CustomSpellsClient.importFromClipboard()) {
               this.showToast(Mc.tr("screen.glyphmagic.tome.import_none"), 16756896);
            }
         });
         y += bh + 3;
         y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.import_help"), r[0], y, r[2], 0.75F, -9742269) + 1;
         if (full) {
            y = this.centered(g, Mc.tr("screen.glyphmagic.tome.custom_full", 32), r, y, 0.8F, -6671580) + 2;
         }

         if (list.isEmpty()) {
            y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.custom_intro"), r[0], y + 2, r[2], 0.9F, -12899814) + 4;
         }

         if (showServerRules()) {
            y += 4;
            this.divider(g, r, y);
            y += 6;
            this.serverRules(g, r, y);
         }
      }
   }

   private static boolean showServerRules() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getConnection() == null) {
         return false;
      }

      IntegratedServer sp = mc.getSingleplayerServer();
      return sp == null || sp.isPublished();
   }

   private int serverRules(GuiCtx g, int[] r, int y) {
      CustomLimits l = CustomSpellsClient.serverLimits();
      y = this.centered(g, Mc.tr("screen.glyphmagic.tome.rules_title"), r, y, 0.85F, -11918512) + 1;
      if (l == null) {
         return this.paragraph(g, Mc.tr("screen.glyphmagic.tome.rules_unknown"), r[0], y, r[2], 0.8F, -9742269);
      }

      if (!l.allowCustom) {
         return this.paragraph(g, Mc.tr("screen.glyphmagic.tome.rules_off"), r[0], y, r[2], 0.8F, -6671580);
      }

      y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.rules_limits", l.maxPower, l.maxRadius, l.maxDuration, l.maxRange), r[0], y, r[2], 0.75F, -12899814);
      y = this.paragraph(
         g, Mc.tr("screen.glyphmagic.tome.rules_caps", l.maxProjectiles, l.maxSummons, l.maxBlocks, l.maxExplosion), r[0], y, r[2], 0.75F, -12899814
      );
      y = this.paragraph(
         g,
         Mc.tr(l.permanentBlocks ? "screen.glyphmagic.tome.rules_permanent_on" : "screen.glyphmagic.tome.rules_permanent_off", l.revertSeconds),
         r[0],
         y,
         r[2],
         0.75F,
         -12899814
      );
      y = this.paragraph(
         g, Mc.tr(l.allowDestructive ? "screen.glyphmagic.tome.rules_destroy_on" : "screen.glyphmagic.tome.rules_destroy_off"), r[0], y, r[2], 0.75F, -12899814
      );
      y = this.paragraph(
         g, Mc.tr(l.worldSpells ? "screen.glyphmagic.tome.rules_world_on" : "screen.glyphmagic.tome.rules_world_off"), r[0], y, r[2], 0.75F, -12899814
      );
      y = this.paragraph(
         g, Mc.tr(l.allowCustomSounds ? "screen.glyphmagic.tome.rules_sounds_on" : "screen.glyphmagic.tome.rules_sounds_off"), r[0], y, r[2], 0.75F, -12899814
      );
      int blocked = l.blockedMobs.size() + l.blockedBlocks.size() + l.blockedEffects.size() + l.blockedProjectiles.size();
      if (blocked > 0) {
         y = this.paragraph(
            g,
            Mc.tr("screen.glyphmagic.tome.rules_blocked", l.blockedMobs.size(), l.blockedBlocks.size(), l.blockedEffects.size(), l.blockedProjectiles.size()),
            r[0],
            y,
            r[2],
            0.75F,
            -12899814
         );
      }

      return this.paragraph(
         g, Mc.tr(l.allowSharing ? "screen.glyphmagic.tome.rules_share_on" : "screen.glyphmagic.tome.rules_share_off"), r[0], y, r[2], 0.75F, -12899814
      );
   }

   private void createSymbolPage(GuiCtx g, int[] r, int mouseX, int mouseY) {
      TomeScreen.Editor e = editor;
      int y = r[1] + 2;
      y = this.title(g, Mc.tr(e.editingId == null ? "screen.glyphmagic.tome.create_title" : "screen.glyphmagic.tome.edit_title"), r, y, 1.3F) + 1;
      y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.create_help"), r[0], y, r[2], 0.75F, -9742269) + 3;
      int gap = 4;
      int ts = Math.min((r[2] - 2 * gap) / 3, (int)(r[3] * 0.2F));
      int tx = r[0] + (r[2] - (3 * ts + 2 * gap)) / 2;

      for (int i = 0; i < 3; i++) {
         int slot = i;
         int x = tx + i * (ts + gap);
         boolean sel = e.slot == i;
         if (sel) {
            g.fill(x - 2, y - 2, x + ts + 2, y + ts + 2, -3562969);
         }

         GlyphDiagram.panel(g, x, y, ts, ts);
         if (e.drawings[i] != null) {
            drawMini(g, e.drawings[i], x, y, ts, e.color);
         }

         this.drawScaled(g, Mc.lit(Integer.toString(i + 1)), x + 3, y + 2, 0.7F * this.textScale, e.drawings[i] != null ? -8519798 : -7829334);
         this.addHot(new TomeScreen.Hot(x, y, x + ts, y + ts, () -> {
            editor.slot = slot;
            this.drawStrokes.clear();
            this.drawCurrent = null;
         }));
      }

      y += ts + 5;
      int bh = (int)(14.0F * this.textScale) + 2;
      int statusH = (int)Math.ceil(8.0F * this.textScale) * 2 + 2;
      int canvasH = Math.max(24, r[1] + r[3] - y - bh - statusH - 6);
      int canvasW = Math.min(r[2], canvasH + canvasH / 3);
      int cx = r[0] + (r[2] - canvasW) / 2;
      this.createCanvas = new int[]{cx, y, canvasW, canvasH};
      GlyphDiagram.panel(g, cx, y, canvasW, canvasH);
      if (this.drawStrokes.isEmpty()) {
         Component hint = Mc.tr("screen.glyphmagic.tome.create_draw_here", e.slot + 1);
         float hs = 0.85F * this.textScale;
         this.drawScaled(g, hint, cx + (canvasW - (int)(this.font.width(hint) * hs)) / 2, y + canvasH / 2 - 4, hs, -9670758);
      } else {
         drawGuiStrokes(g, this.drawStrokes, e.color, Math.max(1.2F, canvasH / 70.0F));
      }

      y += canvasH + 3;
      int bw = (r[2] - 6) / 2;
      this.button(g, r[0], y, bw, bh, Mc.tr("screen.glyphmagic.tome.clear"), !this.drawStrokes.isEmpty(), mouseX, mouseY, () -> {
         this.drawStrokes.clear();
         this.drawCurrent = null;
      });
      this.button(g, r[0] + r[2] - bw, y, bw, bh, Mc.tr("screen.glyphmagic.tome.create_keep", e.slot + 1), this.canKeep(), mouseX, mouseY, this::keepDrawing);
      y += bh + 3;
      Verdict v = e.verdict();
      int color;
      Component status;
      if (v != null && v.tooClose()) {
         status = Mc.tr("screen.glyphmagic.tome.create_too_close", CustomSpellsClient.glyphTitle(v.closest));
         color = -6671580;
      } else if (e.kept() < 3) {
         status = Mc.tr("screen.glyphmagic.tome.create_progress", e.kept(), 3);
         color = -9742269;
      } else if (v != null && v.inconsistent()) {
         status = Mc.tr("screen.glyphmagic.tome.create_inconsistent");
         color = -6660076;
      } else {
         status = Mc.tr("screen.glyphmagic.tome.create_unique");
         color = -13730510;
      }

      this.paragraph(g, status, r[0], y, r[2], 0.8F, color);
   }

   private boolean canKeep() {
      if (!this.drawStrokes.isEmpty() && this.drawCurrent == null) {
         double len = 0.0;

         for (List<float[]> st : this.drawStrokes) {
            for (int i = 1; i < st.size(); i++) {
               len += Math.hypot(((float[])st.get(i))[0] - ((float[])st.get(i - 1))[0], ((float[])st.get(i))[1] - ((float[])st.get(i - 1))[1]);
            }
         }

         return len >= 12.0;
      } else {
         return false;
      }
   }

   private void keepDrawing() {
      List<List<double[]>> raw = new ArrayList();

      for (List<float[]> st : this.drawStrokes) {
         List<double[]> s = new ArrayList();

         for (float[] p : st) {
            s.add(new double[]{p[0], p[1]});
         }

         raw.add(s);
      }

      double[][] d = CustomSpell.normalizeDrawing(raw);
      if (d != null) {
         TomeScreen.Editor e = editor;
         e.drawings[e.slot] = d;
         e.invalidate();

         for (int i = 1; i <= 3; i++) {
            int s = (e.slot + i) % 3;
            if (e.drawings[s] == null) {
               e.slot = s;
               break;
            }
         }

         this.drawStrokes.clear();
         this.drawCurrent = null;
         playUi(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.6F, 0.4F);
      }
   }

   private void createFormPage(GuiCtx g, int[] r, int mouseX, int mouseY) {
      TomeScreen.Editor e = editor;
      float fs = this.textScale;
      int y = r[1] + 1;
      int rowH = (int)(11.0F * fs) + 2;
      int gap = 2;
      y = this.label(g, Mc.tr("screen.glyphmagic.tome.create_name"), r[0], y, fs);
      int boxH = rowH + 2;
      this.textBox(g, r[0], y, r[2], boxH, fs, mouseX, mouseY, e.name, "screen.glyphmagic.tome.create_name_hint", this.focus == 1, 24, () -> this.focus = 1);
      y += boxH + 4;
      y = this.label(g, Mc.tr("screen.glyphmagic.tome.create_delivery"), r[0], y, fs);
      CustomDelivery[] dels = CustomDelivery.values();
      int cols = 4;
      int dw = (r[2] - (cols - 1) * gap) / cols;

      for (int i = 0; i < dels.length; i++) {
         CustomDelivery d = dels[i];
         this.chip(
            g,
            r[0] + i % cols * (dw + gap),
            y + i / cols * (rowH + gap),
            dw,
            rowH,
            SpellText.deliveryName(d),
            e.delivery == d,
            13214247,
            fs,
            mouseX,
            mouseY,
            () -> editor.delivery = d
         );
      }

      y += (dels.length + cols - 1) / cols * (rowH + gap) + 3;
      CustomSpell built = e.build();
      y = this.label(g, Mc.tr("screen.glyphmagic.tome.create_effects", e.parts.size(), 5), r[0], y, fs);

      for (int i = 0; i < e.parts.size(); i++) {
         int index = i;
         this.effectRow(g, r[0], y, r[2], rowH, built, (SpellPart)e.parts.get(i), fs, mouseX, mouseY, () -> this.openEffect(index), () -> {
            editor.parts.remove(index);
            this.editPart = -1;
         });
         y += rowH + gap;
      }

      if (e.parts.size() < 5) {
         this.button(g, r[0], y, r[2], rowH, Mc.tr("screen.glyphmagic.tome.add_effect"), true, mouseX, mouseY, () -> {
            editor.parts.add(SpellPart.of(PartType.STATUS));
            this.openEffect(editor.parts.size() - 1);
         });
         y += rowH + 3;
      }

      y = this.paragraph(g, SpellText.summary(built), r[0], y + 1, r[2], 0.8F, 0xFF000000 | darken(e.color, 0.5F)) + 1;
      CustomLimits limits = CustomSpellsClient.serverLimits();
      if (limits != null && limits.exceeds(built)) {
         y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.create_over_limits"), r[0], y, r[2], 0.7F, -6660076) + 1;
      }

      List<String> missing = SpellText.missing(built);
      if (!missing.isEmpty()) {
         y = this.paragraph(g, SpellText.missingLine(missing), r[0], y, r[2], 0.7F, -6671580) + 1;
      }

      Component reason = this.saveBlocker();
      if (reason != null) {
         y = this.paragraph(g, reason, r[0], y + 1, r[2], 0.7F, -6671580);
      }

      int bh = (int)(14.0F * fs) + 2;
      int linkH = (int)Math.ceil(7.5F * fs) + 2;
      int by = Math.max(y + 3, r[1] + r[3] - bh - linkH);
      int bw = (r[2] - 6) / 3;
      this.button(g, r[0], by, bw, bh, Mc.tr("screen.glyphmagic.tome.create_cancel"), true, mouseX, mouseY, this::cancelEdit);
      this.button(
         g,
         r[0] + bw + 3,
         by,
         bw,
         bh,
         Mc.tr("screen.glyphmagic.tome.test_cast"),
         !e.parts.isEmpty() && CustomSpellsClient.connected(),
         mouseX,
         mouseY,
         this::testCast
      );
      this.button(g, r[0] + 2 * (bw + 3), by, r[2] - 2 * (bw + 3), bh, Mc.tr("screen.glyphmagic.tome.create_save"), reason == null, mouseX, mouseY, this::save);
      this.textLink(g, Mc.tr("screen.glyphmagic.tome.to_tuning"), r[0] + r[2], by + bh + 2, 0.75F, mouseX, mouseY, true, () -> this.jumpToPage(TUNE_PAGE, true));
   }

   private void effectRow(
      GuiCtx g, int x, int y, int w, int h, CustomSpell built, SpellPart p, float fs, int mouseX, int mouseY, Runnable edit, Runnable remove
   ) {
      this.contentBottom = Math.max(this.contentBottom, y + h);
      if (!this.measuring) {
         int xw = h;
         boolean hover = inside(mouseX, mouseY, x, y, w - xw - 2, h);
         g.fill(x, y, x + w - xw - 2, y + h, -7702432);
         g.fill(x + 1, y + 1, x + w - xw - 3, y + h - 1, hover ? -924477 : -1911632);
         int tx = x + 3;
         Option opt = p.type.registry != null && !p.id.isEmpty() ? SpellOptions.find(p.type.registry, p.id, p.mode) : null;
         if (opt != null && opt.color >= 0) {
            g.fill(tx, y + 2, tx + h - 4, y + h - 2, 0xFF000000 | opt.color);
            tx += h - 2;
         }

         float s = 0.8F * fs;
         boolean missing = p.type.registry != null && !p.id.isEmpty() && !SpellOptions.exists(p.type.registry, p.id);
         String text = SpellText.typeName(p.type).getString() + ": " + SpellText.part(built, p, false).getString();
         String cut = this.font.plainSubstrByWidth(text, (int)((x + w - xw - 4 - tx) / s));
         if (cut.length() < text.length()) {
            cut = this.font.plainSubstrByWidth(text, (int)((x + w - xw - 4 - tx) / s) - this.font.width("...")) + "...";
         }

         this.drawScaled(g, Mc.lit(cut), tx, y + (h - (int)(8.0F * s)) / 2, s, missing ? -6671580 : -12899814);
         this.addHot(new TomeScreen.Hot(x, y, x + w - xw - 2, y + h, edit));
         this.button(g, x + w - xw, y, xw, h, Mc.lit("✕"), true, mouseX, mouseY, remove);
      }
   }

   private void openEffect(int index) {
      this.editPart = index;
      this.pickKind = null;
      this.focus = 0;
      this.updateWidgets();
   }

   private void closePanels() {
      this.editPart = -1;
      this.pickKind = null;
      this.pickTarget = null;
      if (this.focus == 2) {
         this.focus = 0;
      }

      this.updateWidgets();
   }

   private void testCast() {
      TomeScreen.Editor e = editor;
      if (!e.parts.isEmpty()) {
         if (!CustomSpellsClient.testCast(e.build())) {
            this.showToast(Mc.tr("screen.glyphmagic.tome.test_offline"), 16756896);
         } else {
            this.onClose();
         }
      }
   }

   private void modifiersPage(GuiCtx g, int[] r, int mouseX, int mouseY) {
      TomeScreen.Editor e = editor;
      float fs = this.textScale;
      int y = r[1] + 2;
      y = this.title(g, Mc.tr("screen.glyphmagic.tome.modifiers_title"), r, y, 1.3F) + 4;
      int rowH = (int)(11.0F * fs) + 2;
      CustomLimits l = CustomSpellsClient.serverLimits();
      String[] keys = new String[]{"power", "size", "duration", "range", "speed", "multishot", "spread", "repeat", "delay"};
      int lw = 0;

      for (String key : keys) {
         lw = Math.max(lw, (int)(this.font.width(Mc.tr("screen.glyphmagic.tome.create_" + key)) * 0.8F * fs));
      }

      y = this.slider(g, r[0], y, r[2], rowH, lw, "power", e.power, 1, 10, l == null ? -1 : l.maxPower, "", v -> editor.power = v, fs, mouseX, mouseY);
      y = this.slider(g, r[0], y, r[2], rowH, lw, "size", e.radius, 1, 16, l == null ? -1 : l.maxRadius, "", v -> editor.radius = v, fs, mouseX, mouseY);
      y = this.slider(
         g, r[0], y, r[2], rowH, lw, "duration", e.duration, 1, 60, l == null ? -1 : l.maxDuration, "s", v -> editor.duration = v, fs, mouseX, mouseY
      );
      y = this.slider(g, r[0], y, r[2], rowH, lw, "range", e.range, 4, 64, l == null ? -1 : l.maxRange, "", v -> editor.range = v, fs, mouseX, mouseY);
      y = this.slider(g, r[0], y, r[2], rowH, lw, "speed", e.speed, 1, 10, -1, "", v -> editor.speed = v, fs, mouseX, mouseY);
      y = this.slider(
         g, r[0], y, r[2], rowH, lw, "multishot", e.multishot, 1, 10, l == null ? -1 : l.maxProjectiles, "×", v -> editor.multishot = v, fs, mouseX, mouseY
      );
      y = this.slider(g, r[0], y, r[2], rowH, lw, "spread", e.spread, 0, 45, -1, "°", v -> editor.spread = v, fs, mouseX, mouseY);
      y = this.slider(g, r[0], y, r[2], rowH, lw, "repeat", e.repeat, 0, 5, -1, "×", v -> editor.repeat = v, fs, mouseX, mouseY);
      y = this.slider(g, r[0], y, r[2], rowH, lw, "delay", e.delay, 0, 5, -1, "s", v -> editor.delay = v, fs, mouseX, mouseY);
      y += 4;
      y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.modifiers_help"), r[0], y, r[2], 0.72F, -9742269) + 2;
      this.textLink(
         g,
         Mc.tr("screen.glyphmagic.tome.back_to_spell"),
         r[0],
         Math.max(y + 2, r[1] + r[3] - (int)(8.0F * fs)),
         0.75F,
         mouseX,
         mouseY,
         false,
         () -> this.jumpToPage(CREATE_PAGE, true)
      );
   }

   private void lookPage(GuiCtx g, int[] r, int mouseX, int mouseY) {
      TomeScreen.Editor e = editor;
      float fs = this.textScale;
      int y = r[1] + 2;
      y = this.title(g, Mc.tr("screen.glyphmagic.tome.look_title"), r, y, 1.3F) + 4;
      int rowH = (int)(12.0F * fs) + 2;
      y = this.label(g, Mc.tr("screen.glyphmagic.tome.look_particle"), r[0], y, fs);
      this.pickerButton(
         g,
         r[0],
         y,
         r[2],
         rowH,
         OptionKind.PARTICLE,
         e.particle.isEmpty() ? "minecraft:dust" : e.particle,
         0,
         mouseX,
         mouseY,
         "custom.glyphmagic.pick.particle",
         o -> editor.particle = "minecraft:dust".equals(o.id) ? "" : o.id
      );
      y += rowH + 5;
      y = this.label(g, Mc.tr("screen.glyphmagic.tome.create_color"), r[0], y, fs);
      int sw = Math.max(5, Math.min(rowH, (r[2] - (PALETTE.length - 1)) / PALETTE.length));

      for (int i = 0; i < PALETTE.length; i++) {
         int rgb = PALETTE[i];
         int x = r[0] + i * (sw + 1);
         if (!this.measuring) {
            boolean sel = e.color == rgb;
            g.fill(x, y, x + sw, y + sw, sel ? -15068664 : -9742269);
            g.fill(x + 1, y + 1, x + sw - 1, y + sw - 1, 0xFF000000 | rgb);
            if (sel) {
               g.fill(x + sw / 2 - 1, y + sw / 2 - 1, x + sw / 2 + 1, y + sw / 2 + 1, -15068664);
            }

            this.addHot(new TomeScreen.Hot(x, y, x + sw, y + sw, () -> {
               editor.color = rgb;
               editor.colorPicked = true;
            }));
         }
      }

      this.contentBottom = Math.max(this.contentBottom, y + sw);
      y += sw + 6;
      y = this.soundRow(
            g, r, y, rowH, fs, "screen.glyphmagic.tome.look_cast_sound", e.castSound, mouseX, mouseY, o -> editor.castSound = o.id, () -> editor.castSound = ""
         )
         + 4;
      y = this.soundRow(
            g,
            r,
            y,
            rowH,
            fs,
            "screen.glyphmagic.tome.look_impact_sound",
            e.impactSound,
            mouseX,
            mouseY,
            o -> editor.impactSound = o.id,
            () -> editor.impactSound = ""
         )
         + 6;
      int size = Math.min(r[2] / 2, r[1] + r[3] - y - 14);
      if (size > 24 && !this.measuring) {
         int px = r[0] + (r[2] - size) / 2;
         GlyphDiagram.panel(g, px, y, size, size);
         double[][] d = null;

         for (double[][] dd : e.drawings) {
            if (dd != null) {
               d = dd;
               break;
            }
         }

         if (d != null) {
            GlyphDiagram.draw(g, this.font, d, e.color, px, y, size, this.seconds(), true);
         }

         y += size + 3;
      }

      this.textLink(
         g,
         Mc.tr("screen.glyphmagic.tome.back_to_spell"),
         r[0] + r[2],
         Math.max(y, r[1] + r[3] - (int)(8.0F * fs)),
         0.75F,
         mouseX,
         mouseY,
         true,
         () -> this.jumpToPage(CREATE_PAGE, true)
      );
   }

   private int soundRow(GuiCtx g, int[] r, int y, int rowH, float fs, String labelKey, String id, int mouseX, int mouseY, Consumer<Option> pick, Runnable reset) {
      y = this.label(g, Mc.tr(labelKey), r[0], y, fs);
      int bw = rowH + 2;
      this.pickerButton(g, r[0], y, r[2] - 2 * (bw + 2), rowH, OptionKind.SOUND, id, 0, mouseX, mouseY, "custom.glyphmagic.pick.sound", pick);
      this.button(
         g,
         r[0] + r[2] - 2 * bw - 2,
         y,
         bw,
         rowH,
         Mc.lit("▶"),
         !id.isEmpty() && (SpellRegistry.sound(id) != null || MySounds.exists(id)),
         mouseX,
         mouseY,
         () -> previewSound(id)
      );
      this.button(g, r[0] + r[2] - bw, y, bw, rowH, Mc.lit("↺"), !id.isEmpty(), mouseX, mouseY, reset);
      return y + rowH;
   }

   private static void previewSound(String id) {
      if (SoundIds.isCustom(id)) {
         MySounds.preview(id);
      } else {
         SoundEvent s = SpellRegistry.sound(id);
         if (s != null) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, 1.0F, 1.0F));
         }
      }
   }

   private void pickerButton(
      GuiCtx g, int x, int y, int w, int h, OptionKind kind, String id, int variant, int mouseX, int mouseY, String titleKey, Consumer<Option> onPick
   ) {
      this.contentBottom = Math.max(this.contentBottom, y + h);
      if (!this.measuring) {
         boolean hover = inside(mouseX, mouseY, x, y, w, h);
         g.fill(x, y, x + w, y + h, -11912662);
         g.fill(x + 1, y + 1, x + w - 1, y + h - 1, hover ? -594995 : -1648460);
         int tx = x + 3;
         Option opt = id != null && !id.isEmpty() ? SpellOptions.find(kind, id, variant) : null;
         if (opt != null && opt.icon != null && h >= 16) {
            g.item(opt.icon, x + 2, y + (h - 16) / 2);
            tx += 18;
         } else if (opt != null && opt.color >= 0) {
            g.fill(tx, y + 2, tx + h - 4, y + h - 2, 0xFF000000 | opt.color);
            tx += h - 2;
         }

         Component name;
         if (id != null && !id.isEmpty()) {
            name = SpellText.idName(kind, id, variant);
         } else {
            name = Mc.tr(kind == OptionKind.SOUND ? "custom.glyphmagic.default_sound" : "custom.glyphmagic.choose").withStyle(ChatFormatting.ITALIC);
         }

         float s = Math.min(0.85F * this.textScale, (float)(x + w - 10 - tx) / Math.max(1, this.font.width(name)));
         this.drawScaled(g, name, tx, y + (h - (int)(8.0F * s)) / 2, s, hover ? -11918512 : -12899814);
         this.drawScaled(g, Mc.lit("▸"), x + w - 8, y + (h - (int)(6.4F * this.textScale)) / 2, 0.8F * this.textScale, -9742269);
         this.addHot(new TomeScreen.Hot(x, y, x + w, y + h, () -> {
            playUi(SoundEvents.UI_BUTTON_CLICK, 1.0F, 0.6F);
            this.openPicker(kind, titleKey, onPick);
         }));
      }
   }

   private void cycleMod(List<String> mods, int dir) {
      List<String> all = new ArrayList();
      all.add("");
      all.addAll(mods);
      int i = Math.max(0, all.indexOf(this.pickMod));
      this.pickMod = (String)all.get(((i + dir) % all.size() + all.size()) % all.size());
      this.pickResultsFor = null;
   }

   private void openPicker(OptionKind kind, String titleKey, Consumer<Option> onPick) {
      this.pickKind = kind;
      this.pickTitle = titleKey;
      this.pickTarget = onPick;
      this.pickQuery = "";
      this.pickMod = "";
      this.pickResultsFor = null;
      this.pickScroll = 0;
      this.focus = 2;
      if (kind == OptionKind.SOUND) {
         MySounds.rescan();
      }

      this.updateWidgets();
   }

   private int[] panelRect() {
      int w = Math.min(this.width - 16, (int)(this.bookW * 0.94F));
      int h = Math.min(this.height - 12, (int)(this.bookH * 0.94F));
      return new int[]{(this.width - w) / 2, (this.height - h) / 2, w, h};
   }

   private void panelFrame(GuiCtx g, int[] b) {
      g.fill(0, 0, this.width, this.height, -2013265920);
      g.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1] + b[3] + 1, -14018032);
      g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], -924477);
      g.fill(b[0] + 2, b[1] + 2, b[0] + b[2] - 2, b[1] + 3, 1073741824);
   }

   private void effectPanel(GuiCtx g, int mouseX, int mouseY) {
      TomeScreen.Editor e = editor;
      if (this.editPart >= 0 && this.editPart < e.parts.size()) {
         SpellPart p = (SpellPart)e.parts.get(this.editPart);
         int[] b = this.panelRect();
         this.panelFrame(g, b);
         float fs = this.textScale;
         int pad = 8;
         int[] r = new int[]{b[0] + pad, b[1] + pad, b[2] - 2 * pad, b[3] - 2 * pad};
         int rowH = (int)(11.0F * fs) + 3;
         int y = this.title(g, Mc.tr("screen.glyphmagic.tome.effect_title", this.editPart + 1, e.parts.size()), r, r[1], 1.2F) + 4;
         int lw = (int)(r[2] * 0.3F);
         PartType[] types = PartType.values();
         int ty = y;

         for (PartType t : types) {
            this.chip(g, r[0], ty, lw, rowH, SpellText.typeName(t), p.type == t, 10124543, fs, mouseX, mouseY, () -> {
               if (p.type != t) {
                  editor.parts.set(this.editPart, SpellPart.of(t));
               }
            });
            ty += rowH + 2;
         }

         int ox = r[0] + lw + 8;
         int ow = r[0] + r[2] - ox;
         int oy = y;
         CustomLimits limits = CustomSpellsClient.serverLimits();
         CustomSpell built = e.build();
         oy = this.paragraph(g, Mc.tr("custom.glyphmagic.type_help." + p.type.id()), ox, oy, ow, 0.75F, -9742269) + 3;
         int bh = Math.max(rowH, 18);
         if (p.type == PartType.TRANSFORM) {
            oy = this.label(g, Mc.tr("screen.glyphmagic.tome.transform_from"), ox, oy, fs);
            this.pickerButton(g, ox, oy, ow - bh - 2, bh, OptionKind.BLOCK, p.from, 0, mouseX, mouseY, "custom.glyphmagic.pick.block", o -> p.from = o.id);
            this.button(g, ox + ow - bh, oy, bh, bh, Mc.tr("custom.glyphmagic.any_short"), !p.from.isEmpty(), mouseX, mouseY, () -> p.from = "");
            if (p.from.isEmpty() && !this.measuring) {
               this.drawScaled(g, Mc.tr("custom.glyphmagic.any_block"), ox + 4, oy + (bh - (int)(6.8F * fs)) / 2, 0.85F * fs, -12899814);
            }

            oy += bh + 3;
            oy = this.label(g, Mc.tr("screen.glyphmagic.tome.transform_to"), ox, oy, fs);
            this.pickerButton(g, ox, oy, ow, bh, OptionKind.BLOCK, p.id, 0, mouseX, mouseY, "custom.glyphmagic.pick.block", o -> p.id = o.id);
            oy += bh + 4;
         } else if (p.type.registry != null) {
            oy = this.label(g, Mc.tr("custom.glyphmagic.option." + p.type.registry.id()), ox, oy, fs);
            boolean variants = p.type == PartType.SHOOT;
            this.pickerButton(
               g, ox, oy, ow, bh, p.type.registry, p.id, variants ? p.mode : 0, mouseX, mouseY, "custom.glyphmagic.pick." + p.type.registry.id(), o -> {
                  p.id = o.id;
                  if (variants) {
                     p.mode = o.variant;
                  }
               }
            );
            oy += bh + 4;
         }

         if (p.type.modeKey != null && p.type != PartType.SHOOT) {
            oy = this.label(g, Mc.tr("custom.glyphmagic.modekey." + p.type.modeKey), ox, oy, fs);
            int n = p.type.modeCount();
            int cols = n <= 4 ? n : (n <= 6 ? 3 : 4);
            int cw = (ow - (cols - 1) * 2) / cols;

            for (int i = 0; i < n; i++) {
               int m = i;
               this.chip(
                  g,
                  ox + i % cols * (cw + 2),
                  oy + i / cols * (rowH + 2),
                  cw,
                  rowH,
                  SpellText.modeName(p.type, i),
                  p.mode == i,
                  13214247,
                  fs,
                  mouseX,
                  mouseY,
                  () -> p.mode = m
               );
            }

            oy += (n + cols - 1) / cols * (rowH + 2) + 3;
         }

         int slw = 0;
         String levelLabel = p.type.levelKey == null ? null : "custom.glyphmagic.level." + p.type.levelKey;
         if (levelLabel != null) {
            slw = (int)(this.font.width(Mc.tr(levelLabel)) * 0.8F * fs);
         }

         if (p.type.usesSeconds) {
            slw = Math.max(slw, (int)(this.font.width(Mc.tr("custom.glyphmagic.level.seconds")) * 0.8F * fs));
         }

         boolean showLevel = levelLabel != null && (p.type != PartType.ELEMENTAL || p.mode == 3);
         if (showLevel) {
            int limit = limits == null ? -1 : (p.type == PartType.SUMMON ? limits.maxSummons : (p.type == PartType.ELEMENTAL ? limits.maxExplosion : -1));
            oy = this.sliderRaw(
               g,
               ox,
               oy,
               ow,
               rowH,
               slw,
               Mc.tr(levelLabel),
               p.level,
               p.type.levelMin,
               p.type.levelMax,
               limit,
               p.type == PartType.STATUS ? "" : (p.type == PartType.SUMMON ? "×" : ""),
               v -> p.level = v,
               fs,
               mouseX,
               mouseY
            );
         }

         if (p.type.usesSeconds) {
            oy = this.sliderRaw(
               g,
               ox,
               oy,
               ow,
               rowH,
               slw,
               Mc.tr("custom.glyphmagic.level.seconds"),
               p.seconds,
               1,
               60,
               limits == null ? -1 : limits.maxDuration,
               "s",
               v -> p.seconds = v,
               fs,
               mouseX,
               mouseY
            );
         }

         if (p.type.usesPermanent) {
            int cw = (ow - 2) / 2;
            this.chip(g, ox, oy, cw, rowH, Mc.tr("custom.glyphmagic.temporary"), !p.permanent, 9427199, fs, mouseX, mouseY, () -> p.permanent = false);
            this.chip(
               g, ox + cw + 2, oy, ow - cw - 2, rowH, Mc.tr("custom.glyphmagic.permanent"), p.permanent, 16751164, fs, mouseX, mouseY, () -> p.permanent = true
            );
            oy += rowH + 3;
            if (p.permanent && limits != null && !limits.permanentBlocks) {
               oy = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.permanent_off_here", limits.revertSeconds), ox, oy, ow, 0.72F, -6660076) + 1;
            }
         }

         if (limits != null) {
            String why = limits.partBlockedReason(p);
            if (why != null) {
               oy = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.part_blocked." + why), ox, oy, ow, 0.72F, -6671580) + 1;
            }
         }

         if (p.type == PartType.SUMMON && p.mode == 0 && !p.id.isEmpty() && !SpellOptions.tameable(p.id)) {
            oy = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.cant_tame_hint"), ox, oy, ow, 0.72F, -6660076) + 1;
         }

         if (p.type == PartType.SHOOT && built.delivery != CustomDelivery.PROJECTILE && built.delivery != CustomDelivery.RAIN) {
            oy = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.shoot_hint"), ox, oy, ow, 0.72F, -9742269) + 1;
         }

         oy += 2;
         this.paragraph(g, Mc.lit("“").append(SpellText.part(built, p, false)).append("”"), ox, oy, ow, 0.85F, 0xFF000000 | darken(e.color, 0.5F));
         int bbh = (int)(14.0F * fs) + 2;
         int by = r[1] + r[3] - bbh;
         int bw = Math.min(110, (ow - 4) / 2);
         this.button(g, ox, by, bw, bbh, Mc.tr("screen.glyphmagic.tome.effect_remove"), true, mouseX, mouseY, () -> {
            editor.parts.remove(this.editPart);
            this.closePanels();
         });
         this.button(g, ox + ow - bw, by, bw, bbh, Mc.tr("screen.glyphmagic.tome.effect_done"), true, mouseX, mouseY, this::closePanels);
      } else {
         this.editPart = -1;
         this.updateWidgets();
      }
   }

   private void pickerPanel(GuiCtx g, int mouseX, int mouseY) {
      int[] b = this.panelRect();
      this.panelFrame(g, b);
      float fs = this.textScale;
      int pad = 8;
      int[] r = new int[]{b[0] + pad, b[1] + pad, b[2] - 2 * pad, b[3] - 2 * pad};
      int y = this.title(g, Mc.tr(this.pickTitle), r, r[1], 1.2F) + 4;
      String resultsKey = this.pickMod + "|" + this.pickQuery;
      if (this.pickResultsFor == null || !this.pickResultsFor.equals(resultsKey)) {
         this.pickResults = SpellOptions.search(this.pickKind, this.pickQuery, this.pickMod);
         this.pickResultsFor = resultsKey;
         this.pickScroll = 0;
      }

      int boxH = (int)(12.0F * fs) + 4;
      this.textBox(g, r[0], y, r[2], boxH, fs, mouseX, mouseY, this.pickQuery, "screen.glyphmagic.tome.search_hint", this.focus == 2, 40, () -> this.focus = 2);
      y += boxH + 2;
      List<String> mods = SpellOptions.mods(this.pickKind);
      boolean sounds = this.pickKind == OptionKind.SOUND;
      if (mods.size() > 1 || sounds) {
         int fh = (int)(11.0F * fs) + 4;
         int fw = sounds ? (r[2] - 4) / 2 : r[2];
         int aw = fh + 2;
         if (!mods.isEmpty() && (mods.size() > 1 || !this.pickMod.isEmpty())) {
            this.button(g, r[0], y, aw, fh, Mc.lit("◀"), true, mouseX, mouseY, () -> this.cycleMod(mods, -1));
            this.button(g, r[0] + fw - aw, y, aw, fh, Mc.lit("▶"), true, mouseX, mouseY, () -> this.cycleMod(mods, 1));
            Component modLabel = Mc.tr(
               "screen.glyphmagic.tome.mod_filter",
               this.pickMod.isEmpty() ? Mc.tr("screen.glyphmagic.tome.mod_all") : Mc.lit(SpellOptions.modName(this.pickMod))
            );
            float ms = Math.min(0.8F * fs, (float)(fw - 2 * aw - 6) / Math.max(1, this.font.width(modLabel)));
            int mw = (int)(this.font.width(modLabel) * ms);
            if (!this.measuring) {
               this.drawScaled(g, modLabel, r[0] + (fw - mw) / 2, y + (fh - (int)(8.0F * ms)) / 2, ms, -12899814);
               this.addHot(new TomeScreen.Hot(r[0] + aw, y, r[0] + fw - aw, y + fh, () -> this.cycleMod(mods, 1)));
            }
         }

         if (sounds) {
            int bx = r[0] + fw + 4;
            int bw2 = (r[2] - fw - 4 - 3) / 2;
            this.button(g, bx, y, bw2, fh, Mc.tr("screen.glyphmagic.tome.sound_upload"), true, mouseX, mouseY, () -> MySounds.pickAndAdd(res -> {
               if (res != null) {
                  this.showToast(res.message, res.id != null ? 12124080 : 16756896);
                  if (res.id != null) {
                     this.pickMod = "mysound";
                     this.pickQuery = "";
                     this.pickResultsFor = null;
                  }
               }
            }));
            this.button(g, bx + bw2 + 3, y, r[0] + r[2] - bx - bw2 - 3, fh, Mc.tr("screen.glyphmagic.tome.sound_folder"), true, mouseX, mouseY, () -> {
               MySounds.openFolder();
               this.pickResultsFor = null;
            });
         }

         y += fh + 2;
      }

      CustomLimits limits = CustomSpellsClient.serverLimits();
      Component count = SpellOptions.all(this.pickKind).isEmpty()
         ? Mc.tr("screen.glyphmagic.tome.search_unavailable")
         : Mc.tr("screen.glyphmagic.tome.search_count", this.pickResults.size(), SpellOptions.all(this.pickKind).size());
      y = this.paragraph(g, count, r[0], y, r[2], 0.72F, -9742269) + 2;
      int bbh = (int)(14.0F * fs) + 2;
      int listBottom = r[1] + r[3] - bbh - 4;
      int rowH = Math.max(18, (int)(11.0F * fs) + 4);
      this.pickVisible = Math.max(1, (listBottom - y) / rowH);
      int maxScroll = Math.max(0, this.pickResults.size() - this.pickVisible);
      this.pickScroll = Math.max(0, Math.min(maxScroll, this.pickScroll));
      g.fill(r[0], y, r[0] + r[2], y + this.pickVisible * rowH, 402653184);

      for (int i = 0; i < this.pickVisible && this.pickScroll + i < this.pickResults.size(); i++) {
         Option o = (Option)this.pickResults.get(this.pickScroll + i);
         int ry = y + i * rowH;
         boolean hover = inside(mouseX, mouseY, r[0], ry, r[2] - 6, rowH);
         if (hover) {
            g.fill(r[0], ry, r[0] + r[2] - 6, ry + rowH, 822083583);
         }

         if (i > 0) {
            g.fill(r[0] + 2, ry, r[0] + r[2] - 8, ry + 1, 402653184);
         }

         int tx = r[0] + 3;
         if (o.icon != null) {
            g.item(o.icon, tx, ry + (rowH - 16) / 2);
            tx += 19;
         } else if (o.color >= 0) {
            g.fill(tx + 2, ry + 3, tx + 14, ry + rowH - 3, 0xFF000000 | o.color);
            tx += 19;
         } else {
            tx += 2;
         }

         float s = 0.85F * fs;
         int ty = ry + (rowH - (int)(8.0F * s)) / 2;
         boolean blocked = limits != null && limits.blocked(this.pickKind, o.id);
         this.drawScaled(g, o.name, tx, ty, s, blocked ? -6671580 : (hover ? -11918512 : -12899814));
         Component right = blocked
            ? Mc.tr("screen.glyphmagic.tome.blocked_here").withStyle(ChatFormatting.RED)
            : (o.note != null ? o.note.copy().withStyle(ChatFormatting.GOLD) : Mc.lit(o.mod.equals("mysound") ? SpellOptions.modName(o.mod) : o.id));
         float rs = 0.65F * fs;
         int rw = (int)(this.font.width(right) * rs);
         int nameEnd = tx + (int)(this.font.width(o.name) * s) + 6;
         if (r[0] + r[2] - 10 - rw > nameEnd) {
            this.drawScaled(g, right, r[0] + r[2] - 10 - rw, ry + (rowH - (int)(8.0F * rs)) / 2, rs, -7701400);
         }

         if (this.pickKind == OptionKind.SOUND) {
            int pw = rowH;
            this.button(
               g,
               r[0] + r[2] - 10 - rw - pw - 4 > nameEnd ? r[0] + r[2] - 10 - rw - pw - 4 : r[0] + r[2] - 8 - pw,
               ry + 1,
               pw,
               rowH - 2,
               Mc.lit("▶"),
               true,
               mouseX,
               mouseY,
               () -> previewSound(o.id)
            );
         }

         this.addHot(new TomeScreen.Hot(r[0], ry, r[0] + r[2] - 6, ry + rowH, () -> {
            if (this.pickTarget != null) {
               this.pickTarget.accept(o);
            }

            this.pickKind = null;
            this.pickTarget = null;
            this.focus = 0;
            this.updateWidgets();
         }));
      }

      if (maxScroll > 0) {
         int trackH = this.pickVisible * rowH;
         int knobH = Math.max(8, trackH * this.pickVisible / this.pickResults.size());
         int knobY = y + (trackH - knobH) * this.pickScroll / maxScroll;
         g.fill(r[0] + r[2] - 4, y, r[0] + r[2], y + trackH, 805306368);
         g.fill(r[0] + r[2] - 4, knobY, r[0] + r[2], knobY + knobH, -9742269);
      }

      int bw = Math.min(110, r[2] / 3);
      this.button(g, r[0] + r[2] - bw, r[1] + r[3] - bbh, bw, bbh, Mc.tr("screen.glyphmagic.tome.custom_back"), true, mouseX, mouseY, () -> {
         this.pickKind = null;
         this.pickTarget = null;
         this.focus = 0;
         this.updateWidgets();
      });
   }

   private int label(GuiCtx g, Component text, int x, int y, float fs) {
      this.drawScaled(g, text, x, y, 0.8F * fs, -9742269);
      return y + (int)Math.ceil(7.2000003F * fs) + 1;
   }

   private void textBox(
      GuiCtx g, int x, int y, int w, int h, float fs, int mouseX, int mouseY, String value, String hintKey, boolean focused, int max, Runnable onClick
   ) {
      this.contentBottom = Math.max(this.contentBottom, y + h);
      if (!this.measuring) {
         g.fill(x, y, x + w, y + h, focused ? -14018032 : -9742269);
         g.fill(x + 1, y + 1, x + w - 1, y + h - 1, -726320);
         float s = fs * 0.95F;
         int ty = y + (h - (int)(8.0F * s)) / 2;
         if (value.isEmpty() && !focused) {
            this.drawScaled(g, Mc.tr(hintKey), x + 3, ty, s, -6648712);
         } else {
            this.drawScaled(g, Mc.lit(value), x + 3, ty, s, -12899814);
            if (focused && System.currentTimeMillis() / 500L % 2L == 0L) {
               int cx = x + 3 + (int)(this.font.width(value) * s) + 1;
               g.fill(cx, ty - 1, cx + 1, ty + (int)(9.0F * s), -12899814);
            }

            String count = value.length() + "/" + max;
            float cs = s * 0.75F;
            this.drawScaled(g, Mc.lit(count), x + w - 3 - (int)(this.font.width(count) * cs), ty + 1, cs, -6648712);
         }

         this.addHot(new TomeScreen.Hot(x, y, x + w, y + h, onClick));
      }
   }

   private void chip(GuiCtx g, int x, int y, int w, int h, Component text, boolean selected, int rgb, float fs, int mouseX, int mouseY, Runnable action) {
      this.contentBottom = Math.max(this.contentBottom, y + h);
      if (!this.measuring) {
         boolean hover = inside(mouseX, mouseY, x, y, w, h);
         g.fill(x, y, x + w, y + h, selected ? -14018032 : -7702432);
         int fill = selected ? 0xFF000000 | mix(rgb, 16050896, 0.55F) : (hover ? -924477 : -1911632);
         g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
         float s = Math.min(0.85F * fs, (float)(w - 3) / Math.max(1, this.font.width(text)));
         int tw = (int)(this.font.width(text) * s);
         this.drawScaled(g, text, x + (w - tw) / 2, y + (h - (int)(8.0F * s)) / 2, s, selected ? -15068664 : -12899814);
         this.addHot(new TomeScreen.Hot(x, y, x + w, y + h, action));
      }
   }

   private void button(GuiCtx g, int x, int y, int w, int h, Component text, boolean enabled, int mouseX, int mouseY, Runnable action) {
      this.contentBottom = Math.max(this.contentBottom, y + h);
      if (!this.measuring) {
         boolean hover = enabled && inside(mouseX, mouseY, x, y, w, h);
         g.fill(x, y, x + w, y + h, enabled ? -11912662 : -5727612);
         g.fill(x + 1, y + 1, x + w - 1, y + h - 1, !enabled ? -2898004 : (hover ? -594995 : -1648460));
         if (enabled) {
            g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 805306368);
         }

         float s = Math.min(0.9F * this.textScale, (float)(w - 4) / Math.max(1, this.font.width(text)));
         int tw = (int)(this.font.width(text) * s);
         this.drawScaled(g, text, x + (w - tw) / 2, y + (h - (int)(8.0F * s)) / 2, s, enabled ? (hover ? -11918512 : -12899814) : -7701400);
         if (enabled) {
            this.addHot(new TomeScreen.Hot(x, y, x + w, y + h, () -> {
               playUi(SoundEvents.UI_BUTTON_CLICK, 1.0F, 0.6F);
               action.run();
            }));
         }
      }
   }

   private void textLink(GuiCtx g, Component text, int x, int y, float scale, int mouseX, int mouseY, boolean alignRight, Runnable action) {
      float s = scale * this.textScale;
      int w = (int)(this.font.width(text) * s);
      int h = (int)Math.ceil(9.0F * s);
      int x0 = alignRight ? x - w : x;
      boolean hover = inside(mouseX, mouseY, x0, y - 1, w, h + 2);
      this.drawScaled(g, text.copy().withStyle(ChatFormatting.UNDERLINE), x0, y, s, hover ? -11918512 : -9742269);
      if (!this.measuring) {
         this.addHot(new TomeScreen.Hot(x0, y - 1, x0 + w, y + h + 1, () -> {
            playUi(SoundEvents.UI_BUTTON_CLICK, 1.0F, 0.6F);
            action.run();
         }));
      }
   }

   private int slider(
      GuiCtx g,
      int x,
      int y,
      int w,
      int h,
      int lw,
      String key,
      int value,
      int min,
      int max,
      int limit,
      String suffix,
      TomeScreen.IntSetter setter,
      float fs,
      int mouseX,
      int mouseY
   ) {
      return this.sliderRaw(g, x, y, w, h, lw, Mc.tr("screen.glyphmagic.tome.create_" + key), value, min, max, limit, suffix, setter, fs, mouseX, mouseY);
   }

   private int sliderRaw(
      GuiCtx g,
      int x,
      int y,
      int w,
      int h,
      int lw,
      Component label,
      int value,
      int min,
      int max,
      int limit,
      String suffix,
      TomeScreen.IntSetter setter,
      float fs,
      int mouseX,
      int mouseY
   ) {
      this.contentBottom = Math.max(this.contentBottom, y + h);
      if (this.measuring) {
         return y + h + 1;
      }

      float s = 0.8F * fs;
      int ty = y + (h - (int)(8.0F * s)) / 2;
      this.drawScaled(g, label, x, ty, s, -9742269);
      String val = value + suffix;
      int vw = (int)(this.font.width("00×") * s) + 2;
      int x0 = x + lw + 4;
      int x1 = x + w - vw - 3;
      int mid = y + h / 2;
      g.fill(x0, mid - 1, x1, mid + 1, -7702432);
      int kx = x0 + Math.round((float)(value - min) / Math.max(1, max - min) * (x1 - x0));
      g.fill(x0, mid - 1, kx, mid + 1, 0xFF000000 | darken(editor.color, 0.8F));
      boolean over = false;
      if (limit >= min && limit < max) {
         int lx = x0 + Math.round((float)(limit - min) / (max - min) * (x1 - x0));
         g.fill(lx, mid - 3, lx + 1, mid + 4, -4894149);
         over = value > limit;
      }

      boolean hover = this.dragSetter == setter || inside(mouseX, mouseY, x0 - 3, y, x1 - x0 + 6, h);
      int kh = Math.max(3, h / 2 - 1);
      g.fill(kx - 2, mid - kh, kx + 3, mid + kh, -14018032);
      g.fill(kx - 1, mid - kh + 1, kx + 2, mid + kh - 1, hover ? -2858 : -1911632);
      this.drawScaled(g, Mc.lit(val), x + w - (int)(this.font.width(val) * s), ty, s, over ? -6671580 : -12899814);
      this.addHot(new TomeScreen.Hot(x0 - 3, y, x1 + 3, y + h, () -> {
         this.dragSetter = setter;
         this.dragX0 = x0;
         this.dragX1 = x1;
         this.dragMin = min;
         this.dragMax = max;
         this.dragSliderTo(this.clickX);
      }));
      return y + h + 1;
   }

   private void dragSliderTo(double mx) {
      if (this.dragSetter != null) {
         double t = Math.max(0.0, Math.min(1.0, (mx - this.dragX0) / Math.max(1, this.dragX1 - this.dragX0)));
         this.dragSetter.set((int)Math.round(this.dragMin + t * (this.dragMax - this.dragMin)));
      }
   }

   private Component saveBlocker() {
      TomeScreen.Editor e = editor;
      if (e.kept() < 3) {
         return Mc.tr("screen.glyphmagic.tome.create_need_drawings");
      }

      Verdict v = e.verdict();
      if (v != null && v.tooClose()) {
         return Mc.tr("screen.glyphmagic.tome.create_too_close", CustomSpellsClient.glyphTitle(v.closest));
      }

      if (CustomSpell.cleanName(e.name).isEmpty()) {
         return Mc.tr("screen.glyphmagic.tome.create_need_name");
      }

      if (e.parts.isEmpty()) {
         return Mc.tr("screen.glyphmagic.tome.create_need_effect");
      }

      for (SpellPart p : e.parts) {
         if (p.type.registry != null && p.id.isEmpty()) {
            return Mc.tr("screen.glyphmagic.tome.create_need_choice", SpellText.typeName(p.type));
         }
      }

      return (e.editingId == null || CustomSpellsClient.byId(e.editingId) == null) && CustomSpellsClient.full()
         ? Mc.tr("screen.glyphmagic.tome.custom_full", 32)
         : null;
   }

   private void save() {
      if (this.saveBlocker() == null) {
         CustomSpell s = editor.build();
         boolean existed = CustomSpellsClient.byId(s.id) != null;
         CustomSpellsClient.put(s);
         editor = new TomeScreen.Editor();
         this.drawStrokes.clear();
         this.drawCurrent = null;
         this.focus = 0;
         this.showToast(Mc.tr(existed ? "screen.glyphmagic.tome.toast_updated" : "screen.glyphmagic.tome.toast_saved", s.name), 12124080);
         playUi(Sounds.CHIME, 1.2F, 0.8F);
         int i = CustomSpellsClient.indexOf(s.id);
         this.updateWidgets();
         this.jumpToPage(i >= 0 ? FIRST_CUSTOM_PAGE + i : CUSTOM_TOC_PAGE, true);
      }
   }

   private void cancelEdit() {
      String id = editor.editingId;
      editor = new TomeScreen.Editor();
      this.drawStrokes.clear();
      this.drawCurrent = null;
      this.focus = 0;
      int i = id == null ? -1 : CustomSpellsClient.indexOf(id);
      this.jumpToPage(i >= 0 ? FIRST_CUSTOM_PAGE + i : CUSTOM_TOC_PAGE, true);
   }

   private void customSpellPage(GuiCtx g, int[] r, CustomSpell spell, int mouseX, int mouseY) {
      int y = r[1] + 2;
      Component name = Mc.lit(spell.name);
      float ts = 1.5F * this.textScale;
      int tw = (int)(this.font.width(name) * ts);
      if (tw > r[2]) {
         ts = ts * r[2] / tw;
         tw = r[2];
      }

      this.drawScaled(g, name, r[0] + (r[2] - tw) / 2, y, ts, 0xFF000000 | darken(spell.color, 0.55F));
      y += (int)(10.0F * ts);
      Component sub = spell.author != null && !spell.author.isEmpty()
         ? Mc.tr("screen.glyphmagic.tome.custom_shared_by", spell.author)
         : Mc.tr("screen.glyphmagic.tome.custom_yours");
      y = this.centered(g, sub, r, y, 0.8F, -9742269) + 3;
      Component summary = SpellText.summary(spell);
      Component details = SpellText.details(spell);
      CustomLimits limits = CustomSpellsClient.serverLimits();
      boolean over = limits != null && limits.exceeds(spell);
      List<String> missing = SpellText.missing(spell);
      Component missingLine = missing.isEmpty() ? null : SpellText.missingLine(missing);
      int bh = (int)(14.0F * this.textScale) + 2;
      int textReserve = this.linesHeight(summary, r[2], 0.85F)
         + 3
         + this.linesHeight(details, r[2], 0.75F)
         + (over ? this.linesHeight(Mc.tr("screen.glyphmagic.tome.custom_limited_here"), r[2], 0.72F) : 0)
         + (missingLine != null ? this.linesHeight(missingLine, r[2], 0.72F) : 0)
         + 6
         + 2 * bh
         + 6;
      int size = Math.max(30, Math.min(r[2], r[1] + r[3] - y - textReserve));
      int px = r[0] + (r[2] - size) / 2;
      if (!this.measuring && !spell.drawings.isEmpty()) {
         GlyphDiagram.panel(g, px, y, size, size);
         GlyphDiagram.draw(g, this.font, (double[][])spell.drawings.get(0), spell.color, px, y, size, this.seconds(), true);
      }

      y += size + 5;
      y = this.paragraph(g, summary, r[0], y, r[2], 0.85F, -12899814) + 3;
      y = this.paragraph(g, details, r[0], y, r[2], 0.75F, -11918512);
      if (over) {
         y = this.paragraph(g, Mc.tr("screen.glyphmagic.tome.custom_limited_here"), r[0], y, r[2], 0.72F, -6660076);
      }

      if (missingLine != null) {
         y = this.paragraph(g, missingLine, r[0], y, r[2], 0.72F, -6671580);
      }

      y += 5;
      int gap = 3;
      if (spell.id.equals(this.deleteConfirmFor)) {
         int bw = (r[2] - gap) / 2;
         this.button(g, r[0], y, bw, bh, Mc.tr("screen.glyphmagic.tome.custom_delete_yes"), true, mouseX, mouseY, () -> {
            CustomSpellsClient.delete(spell.id);
            this.deleteConfirmFor = null;
            this.showToast(Mc.tr("screen.glyphmagic.tome.toast_deleted", spell.name), 16756896);
            this.updateWidgets();
            this.jumpToPage(CUSTOM_TOC_PAGE, true);
         });
         this.button(
            g,
            r[0] + bw + gap,
            y,
            r[2] - bw - gap,
            bh,
            Mc.tr("screen.glyphmagic.tome.custom_delete_no"),
            true,
            mouseX,
            mouseY,
            () -> this.deleteConfirmFor = null
         );
      } else if (spell.id.equals(this.shareMenuFor)) {
         int bw = (r[2] - 2 * gap) / 3;
         this.button(g, r[0], y, bw, bh, Mc.tr("screen.glyphmagic.tome.custom_share_nearby"), true, mouseX, mouseY, () -> {
            CustomSpellsClient.share(spell, 0);
            this.shareMenuFor = null;
         });
         this.button(g, r[0] + bw + gap, y, bw, bh, Mc.tr("screen.glyphmagic.tome.custom_share_all"), true, mouseX, mouseY, () -> {
            CustomSpellsClient.share(spell, 1);
            this.shareMenuFor = null;
         });
         this.button(
            g,
            r[0] + 2 * (bw + gap),
            y,
            r[2] - 2 * (bw + gap),
            bh,
            Mc.tr("screen.glyphmagic.tome.custom_back"),
            true,
            mouseX,
            mouseY,
            () -> this.shareMenuFor = null
         );
      } else {
         int bw = (r[2] - 2 * gap) / 3;
         boolean canShare = CustomSpellsClient.connected() && limits != null && limits.allowCustom && limits.allowSharing;
         this.button(g, r[0], y, bw, bh, Mc.tr("screen.glyphmagic.tome.custom_edit"), true, mouseX, mouseY, () -> {
            editor = TomeScreen.Editor.of(spell, true);
            this.drawStrokes.clear();
            this.jumpToPage(CREATE_PAGE, true);
         });
         this.button(g, r[0] + bw + gap, y, bw, bh, Mc.tr("screen.glyphmagic.tome.custom_redraw"), true, mouseX, mouseY, () -> {
            editor = TomeScreen.Editor.of(spell, false);
            this.drawStrokes.clear();
            this.jumpToPage(CREATE_PAGE, true);
         });
         this.button(
            g,
            r[0] + 2 * (bw + gap),
            y,
            r[2] - 2 * (bw + gap),
            bh,
            Mc.tr("screen.glyphmagic.tome.custom_share"),
            canShare,
            mouseX,
            mouseY,
            () -> this.shareMenuFor = spell.id
         );
         y += bh + gap;
         int bw2 = (r[2] - gap) / 2;
         this.button(g, r[0], y, bw2, bh, Mc.tr("screen.glyphmagic.tome.custom_export"), true, mouseX, mouseY, () -> {
            CustomSpellsClient.exportToClipboard(spell);
            this.showToast(Mc.tr("screen.glyphmagic.tome.toast_exported", spell.name), 12124080);
         });
         this.button(
            g,
            r[0] + bw2 + gap,
            y,
            r[2] - bw2 - gap,
            bh,
            Mc.tr("screen.glyphmagic.tome.custom_delete"),
            true,
            mouseX,
            mouseY,
            () -> this.deleteConfirmFor = spell.id
         );
      }
   }

   private void offerPrompt(GuiCtx g, Offer o, int mouseX, int mouseY) {
      g.fill(0, 0, this.width, this.height, -1728053248);
      int w = Math.min(this.width - 20, (int)(this.bookW * 0.62F));
      float s = this.textScale;
      int line = (int)Math.ceil(10.0F * s);
      Component question = o.imported
         ? Mc.tr("screen.glyphmagic.tome.import_question", o.spell.name)
         : Mc.tr("screen.glyphmagic.tome.offer_question", o.from, o.spell.name);
      Component summary = SpellText.summary(o.spell);
      List<String> missing = SpellText.missing(o.spell);
      int inner = w - 16;
      int dia = Math.min(inner / 3, (int)(60.0F * s));
      int h = 10
         + line
         + 4
         + this.font.split(question, (int)(inner / s)).size() * line
         + 4
         + dia
         + 4
         + this.font.split(summary, (int)(inner / (0.8F * s))).size() * (int)Math.ceil(8.0F * s)
         + (missing.isEmpty() ? 0 : this.font.split(SpellText.missingLine(missing), (int)(inner / (0.75F * s))).size() * (int)Math.ceil(7.5F * s))
         + 6
         + (int)(14.0F * s)
         + 2
         + 10;
      int x = (this.width - w) / 2;
      int y = (this.height - h) / 2;
      g.fill(x - 1, y - 1, x + w + 1, y + h + 1, -14018032);
      g.fill(x, y, x + w, y + h, -924477);
      g.fill(x + 2, y + 2, x + w - 2, y + 3, 1073741824);
      int[] r = new int[]{x + 8, y + 8, inner, h - 16};
      int ty = this.title(g, Mc.tr(o.imported ? "screen.glyphmagic.tome.import_title" : "screen.glyphmagic.tome.offer_title"), r, y + 8, 1.2F) + 4;
      ty = this.centered(g, question, r, ty, 1.0F, -12899814) + 4;
      if (!o.spell.drawings.isEmpty()) {
         int dx = x + (w - dia) / 2;
         GlyphDiagram.panel(g, dx, ty, dia, dia);
         GlyphDiagram.draw(g, this.font, (double[][])o.spell.drawings.get(0), o.spell.color, dx, ty, dia, this.seconds(), true);
      }

      ty += dia + 4;
      ty = this.centered(g, summary, r, ty, 0.8F, 0xFF000000 | darken(o.spell.color, 0.5F));
      if (!missing.isEmpty()) {
         ty = this.centered(g, SpellText.missingLine(missing), r, ty, 0.75F, -6671580);
      }

      ty += 6;
      int bh = (int)(14.0F * s) + 2;
      int bw = (inner - 6) / 2;
      this.button(g, x + 8, ty, bw, bh, Mc.tr("screen.glyphmagic.tome.offer_decline"), true, mouseX, mouseY, () -> {
         CustomSpellsClient.decline(o);
         this.showToast(Mc.tr("screen.glyphmagic.tome.toast_declined", o.spell.name), 13680816);
      });
      this.button(
         g,
         x + w - 8 - bw,
         ty,
         bw,
         bh,
         Mc.tr("screen.glyphmagic.tome.offer_accept"),
         true,
         mouseX,
         mouseY,
         () -> {
            AcceptResult res = CustomSpellsClient.accept(o);
            if (res == AcceptResult.FULL) {
               this.showToast(Mc.tr("screen.glyphmagic.tome.custom_full", 32), 16756896);
            } else {
               Verdict v = GlyphSimilarity.check(o.spell.drawings, CustomSpellsClient.existingGlyphs(o.spell.id));
               if (v.tooClose()) {
                  this.showToast(Mc.tr("screen.glyphmagic.tome.toast_added_close", o.spell.name, CustomSpellsClient.glyphTitle(v.closest)), 16765562);
               } else {
                  this.showToast(
                     Mc.tr(res == AcceptResult.ADDED ? "screen.glyphmagic.tome.toast_added" : "screen.glyphmagic.tome.toast_updated", o.spell.name), 12124080
                  );
               }

               playUi(Sounds.CHIME, 1.2F, 0.8F);
               this.updateWidgets();
            }
         }
      );
   }

   private int title(GuiCtx g, Component text, int[] r, int y, float scale) {
      float s = scale * this.textScale;
      this.drawScaled(g, text, r[0] + (r[2] - (int)(this.font.width(text) * s)) / 2, y, s, -11918512);
      return y + (int)(10.0F * s);
   }

   private int centered(GuiCtx g, Component text, int[] r, int y, float scale, int color) {
      float s = scale * this.textScale;

      for (FormattedCharSequence line : this.font.split(text, (int)(r[2] / s))) {
         int w = (int)(this.font.width(line) * s);
         this.contentBottom = Math.max(this.contentBottom, y + (int)Math.ceil(9.0F * s));
         if (this.measuring) {
            y += (int)Math.ceil(10.0F * s);
         } else {
            g.push();
            g.translate(r[0] + (r[2] - w) / 2.0F, y);
            g.scale(s);
            g.text(this.font, line, 0, 0, color, false);
            g.pop();
            y += (int)Math.ceil(10.0F * s);
         }
      }

      return y;
   }

   private int paragraph(GuiCtx g, Component text, int x, int y, int w, float scale, int color) {
      float s = scale * this.textScale;

      for (FormattedCharSequence line : this.font.split(text, (int)(w / s))) {
         this.contentBottom = Math.max(this.contentBottom, y + (int)Math.ceil(9.0F * s));
         if (this.measuring) {
            y += (int)Math.ceil(10.0F * s);
         } else {
            g.push();
            g.translate(x, y);
            g.scale(s);
            g.text(this.font, line, 0, 0, color, false);
            g.pop();
            y += (int)Math.ceil(10.0F * s);
         }
      }

      return y;
   }

   private int linesHeight(Component text, int w, float scale) {
      float s = scale * this.textScale;
      return this.font.split(text, (int)(w / s)).size() * (int)Math.ceil(10.0F * s);
   }

   private void drawScaled(GuiCtx g, Component text, int x, int y, float s, int color) {
      this.contentBottom = Math.max(this.contentBottom, y + (int)Math.ceil(9.0F * s));
      if (!this.measuring) {
         g.push();
         g.translate(x, y);
         g.scale(s);
         g.text(this.font, text, 0, 0, color, false);
         g.pop();
      }
   }

   private void divider(GuiCtx g, int[] r, int y) {
      if (!this.measuring) {
         int cx = r[0] + r[2] / 2;
         int half = r[2] / 3;
         g.fill(cx - half, y, cx + half, y + 1, 1426063360);
         g.fill(cx - 1, y - 1, cx + 2, y + 2, -8758742);
      }
   }

   private static int darken(int rgb, float f) {
      int r = (int)((rgb >> 16 & 0xFF) * f);
      int g = (int)((rgb >> 8 & 0xFF) * f);
      int b = (int)((rgb & 0xFF) * f);
      return r << 16 | g << 8 | b;
   }

   private static int mix(int a, int b, float t) {
      int r = (int)((a >> 16 & 0xFF) * (1.0F - t) + (b >> 16 & 0xFF) * t);
      int g = (int)((a >> 8 & 0xFF) * (1.0F - t) + (b >> 8 & 0xFF) * t);
      int bl = (int)((a & 0xFF) * (1.0F - t) + (b & 0xFF) * t);
      return r << 16 | g << 8 | bl;
   }

   private static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private float seconds() {
      return (float)(System.nanoTime() - this.openedNanos) / 1.0E9F;
   }

   private void showToast(Component text, int rgb) {
      this.toast = text;
      this.toastColor = rgb;
      this.toastNanos = System.nanoTime();
   }

   private boolean onPracticeSpread() {
      return this.spread == PRACTICE_PAGE / 2;
   }

   private boolean onCreateSpread() {
      return this.spread == CREATE_PAGE / 2;
   }

   private boolean inCanvas(double mx, double my) {
      int[] c = this.canvasRect();
      return mx >= c[0] && mx < c[0] + c[2] && my >= c[1] && my < c[1] + c[3];
   }

   private boolean inCreateCanvas(double mx, double my) {
      int[] c = this.createCanvas;
      return c != null && mx >= c[0] && mx < c[0] + c[2] && my >= c[1] && my < c[1] + c[3];
   }

   public boolean mouseClicked(double mx, double my, int button) {
      return this.modalBlocks(mx, my, button) ? true : this.onClick(mx, my, button) || super.mouseClicked(mx, my, button);
   }

   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      return this.onDrag(mx, my) || super.mouseDragged(mx, my, button, dx, dy);
   }

   public boolean mouseReleased(double mx, double my, int button) {
      return this.onRelease(button) || super.mouseReleased(mx, my, button);
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      return this.onKey(keyCode, GlyphKeys.SPELLBOOK.matches(keyCode, scanCode)) || super.keyPressed(keyCode, scanCode, modifiers);
   }

   public boolean charTyped(char c, int modifiers) {
      return this.onChar(c) || super.charTyped(c, modifiers);
   }

   private boolean modalBlocks(double mx, double my, int button) {
      if (!this.overlayActive()) {
         return false;
      }

      if (button == 0) {
         for (TomeScreen.Hot h : new ArrayList<>(this.modalHots)) {
            if (h.contains(mx, my)) {
               this.clickX = mx;
               this.clickY = my;
               h.action.run();
               break;
            }
         }
      }

      return true;
   }

   private boolean onClick(double mx, double my, int button) {
      if (button != 0) {
         return false;
      }

      boolean wasFocused = this.focus == 1;
      if (this.focus == 1) {
         this.focus = 0;
      }

      for (TomeScreen.Hot h : new ArrayList<>(this.hots)) {
         if (h.contains(mx, my)) {
            this.clickX = mx;
            this.clickY = my;
            h.action.run();
            return true;
         }
      }

      if (wasFocused) {
         return true;
      } else if (this.onPracticeSpread() && this.inCanvas(mx, my)) {
         this.practiceCurrent = new ArrayList();
         this.practiceCurrent.add(new float[]{(float)mx, (float)my});
         this.practiceStrokes.add(this.practiceCurrent);
         return true;
      } else if (this.onCreateSpread() && this.inCreateCanvas(mx, my)) {
         this.drawCurrent = new ArrayList();
         this.drawCurrent.add(new float[]{(float)mx, (float)my});
         this.drawStrokes.add(this.drawCurrent);
         return true;
      } else {
         return false;
      }
   }

   private boolean onDrag(double mx, double my) {
      if (this.dragSetter != null) {
         this.dragSliderTo(mx);
         return true;
      } else if (this.practiceCurrent != null) {
         int[] c = this.canvasRect();
         addPoint(this.practiceCurrent, c, mx, my);
         return true;
      } else if (this.drawCurrent != null && this.createCanvas != null) {
         addPoint(this.drawCurrent, this.createCanvas, mx, my);
         return true;
      } else {
         return false;
      }
   }

   private static void addPoint(List<float[]> stroke, int[] c, double mx, double my) {
      float x = (float)Math.max(c[0] + 1, Math.min(c[0] + c[2] - 1, mx));
      float y = (float)Math.max(c[1] + 1, Math.min(c[1] + c[3] - 1, my));
      float[] last = (float[])stroke.get(stroke.size() - 1);
      if (Math.hypot(x - last[0], y - last[1]) >= 0.75) {
         stroke.add(new float[]{x, y});
      }
   }

   private boolean onRelease(int button) {
      if (button != 0) {
         return false;
      }

      if (this.dragSetter != null) {
         this.dragSetter = null;
         return true;
      }

      if (this.practiceCurrent != null) {
         this.practiceCurrent = null;
         this.recognizePractice();
         return true;
      }

      if (this.drawCurrent != null) {
         if (this.drawCurrent.size() < 2) {
            this.drawStrokes.remove(this.drawCurrent);
         }

         this.drawCurrent = null;
         return true;
      } else {
         return false;
      }
   }

   private void recognizePractice() {
      List<Point> pts = new ArrayList();

      for (int s = 0; s < this.practiceStrokes.size(); s++) {
         for (float[] p : this.practiceStrokes.get(s)) {
            pts.add(new Point(p[0], p[1], s));
         }
      }

      double len = 0.0;

      for (List<float[]> st : this.practiceStrokes) {
         for (int i = 1; i < st.size(); i++) {
            len += Math.hypot(((float[])st.get(i))[0] - ((float[])st.get(i - 1))[0], ((float[])st.get(i))[1] - ((float[])st.get(i - 1))[1]);
         }
      }

      this.practiceResult = len < 6.0 ? null : DrawingController.recognizer().recognize(pts);
   }

   private void clearPractice() {
      this.practiceStrokes.clear();
      this.practiceCurrent = null;
      this.practiceResult = null;
   }

   public boolean mouseScrolled(double mx, double my, double delta) {
      if (delta != 0.0 && this.pickKind != null && CustomSpellsClient.offers().isEmpty()) {
         this.pickScroll = Math.max(0, this.pickScroll - (int)Math.signum(delta) * Math.max(1, this.pickVisible / 3));
         return true;
      }

      if (delta != 0.0 && !this.overlayActive()) {
         int before = this.spread;
         this.turn(delta > 0.0 ? -1 : 1);
         if (this.spread != before) {
            pageTurnSound();
         }

         return true;
      } else {
         return super.mouseScrolled(mx, my, delta);
      }
   }

   private boolean onKey(int keyCode, boolean isSpellbookKey) {
      if (this.focus != 0) {
         if (keyCode == 259) {
            String n = this.focus == 1 ? editor.name : this.pickQuery;
            if (!n.isEmpty()) {
               n = n.substring(0, n.offsetByCodePoints(n.length(), -1));
               if (this.focus == 1) {
                  editor.name = n;
               } else {
                  this.pickQuery = n;
               }
            }

            return true;
         } else if (keyCode == 257) {
            if (this.focus == 2 && this.pickResults.size() == 1 && this.pickTarget != null) {
               this.pickTarget.accept((Option)this.pickResults.get(0));
               this.pickKind = null;
               this.pickTarget = null;
               this.updateWidgets();
            }

            this.focus = 0;
            return true;
         } else if (keyCode == 256) {
            if (this.focus == 2) {
               this.pickKind = null;
               this.pickTarget = null;
               this.updateWidgets();
            }

            this.focus = 0;
            return true;
         } else {
            return true;
         }
      } else if (keyCode != 256 || !CustomSpellsClient.offers().isEmpty() || this.pickKind == null && this.editPart < 0) {
         if (isSpellbookKey) {
            this.onClose();
            return true;
         }

         if (this.overlayActive()) {
            return false;
         }

         int dir = keyCode != 262 && keyCode != 267 ? (keyCode != 263 && keyCode != 266 ? 0 : -1) : 1;
         if (dir != 0) {
            int before = this.spread;
            this.turn(dir);
            if (this.spread != before) {
               pageTurnSound();
            }

            return true;
         } else {
            return false;
         }
      } else {
         if (this.pickKind != null) {
            this.pickKind = null;
            this.pickTarget = null;
            this.updateWidgets();
         } else {
            this.closePanels();
         }

         return true;
      }
   }

   private boolean onChar(int codepoint) {
      if (this.focus == 0) {
         return false;
      }

      if (codepoint >= 32 && codepoint != 127 && codepoint != 167) {
         String add = new String(Character.toChars(codepoint));
         if (this.focus == 1) {
            if (editor.name.length() + add.length() <= 24) {
               editor.name = editor.name + add;
            }
         } else if (this.pickQuery.length() + add.length() <= 40) {
            this.pickQuery = this.pickQuery + add;
         }

         return true;
      } else {
         return true;
      }
   }

   private static void pageTurnSound() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Sounds.BOOK_PAGE_TURN, 1.0F));
   }

   private static void playUi(Object sound, float pitch, float volume) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Sounds.v(sound), pitch, volume));
   }

   public TomeScreen atPage(int page) {
      this.spread = Math.max(0, Math.min(spreads() - 1, page / 2));
      return this;
   }

   public static int practicePage() {
      return PRACTICE_PAGE;
   }

   public static int firstSpellPage() {
      return 4;
   }

   private static final class Editor {
      String editingId;
      String author = "";
      String name = "";
      CustomDelivery delivery = CustomDelivery.PROJECTILE;
      final List<SpellPart> parts = new ArrayList();
      int power = 5;
      int radius = 4;
      int duration = 10;
      int range = 24;
      int speed = 5;
      int multishot = 1;
      int spread = 10;
      int repeat = 0;
      int delay = 0;
      int color = 12739839;
      boolean colorPicked;
      String particle = "";
      String castSound = "";
      String impactSound = "";
      final double[][][] drawings = new double[3][][];
      int slot;
      private Verdict verdict;
      private boolean verdictValid;

      static TomeScreen.Editor of(CustomSpell s, boolean keepDrawings) {
         TomeScreen.Editor e = new TomeScreen.Editor();
         e.editingId = s.id;
         e.author = s.author == null ? "" : s.author;
         e.name = s.name;
         e.delivery = s.delivery;

         for (SpellPart p : s.parts) {
            e.parts.add(p.copy());
         }

         e.power = s.power;
         e.radius = s.radius;
         e.duration = s.duration;
         e.range = s.range;
         e.speed = s.speed;
         e.multishot = s.multishot;
         e.spread = s.spread;
         e.repeat = s.repeat;
         e.delay = s.delay;
         e.color = s.color;
         e.colorPicked = true;
         e.particle = s.particle;
         e.castSound = s.castSound;
         e.impactSound = s.impactSound;
         if (keepDrawings) {
            for (int i = 0; i < 3 && i < s.drawings.size(); i++) {
               e.drawings[i] = (double[][])s.drawings.get(i);
            }

            e.slot = e.kept() < 3 ? e.kept() : 0;
         }

         return e;
      }

      int kept() {
         int n = 0;

         for (double[][] d : this.drawings) {
            if (d != null) {
               n++;
            }
         }

         return n;
      }

      List<double[][]> list() {
         List<double[][]> l = new ArrayList();

         for (double[][] d : this.drawings) {
            if (d != null) {
               l.add(d);
            }
         }

         return l;
      }

      void invalidate() {
         this.verdictValid = false;
      }

      Verdict verdict() {
         if (!this.verdictValid) {
            List<double[][]> l = this.list();
            this.verdict = l.isEmpty() ? null : GlyphSimilarity.check(l, CustomSpellsClient.existingGlyphs(this.editingId));
            this.verdictValid = true;
         }

         return this.verdict;
      }

      CustomSpell build() {
         CustomSpell s = new CustomSpell();
         if (this.editingId != null) {
            s.id = this.editingId;
         }

         s.author = this.author;
         s.name = CustomSpell.cleanName(this.name);
         s.delivery = this.delivery;

         for (SpellPart p : this.parts) {
            s.parts.add(p.copy());
         }

         s.power = this.power;
         s.radius = this.radius;
         s.duration = this.duration;
         s.range = this.range;
         s.speed = this.speed;
         s.multishot = this.multishot;
         s.spread = this.spread;
         s.repeat = this.repeat;
         s.delay = this.delay;
         s.color = this.color;
         s.particle = this.particle;
         s.castSound = this.castSound;
         s.impactSound = this.impactSound;
         s.drawings = this.list();
         return s;
      }
   }

   private static final class Hot {
      final int x0;
      final int y0;
      final int x1;
      final int y1;
      final Runnable action;

      Hot(int x0, int y0, int x1, int y1, Runnable action) {
         this.x0 = x0;
         this.y0 = y0;
         this.x1 = x1;
         this.y1 = y1;
         this.action = action;
      }

      boolean contains(double x, double y) {
         return x >= this.x0 && x < this.x1 && y >= this.y0 && y < this.y1;
      }
   }

   private interface IntSetter {
      void set(int var1);
   }
}
