package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.network.GlyphNetwork;
import com.avisnetwork.glyphmagic.network.RequestDirectCastPacket;
import com.avisnetwork.glyphmagic.network.RequestGlyphItemPacket;
import com.avisnetwork.glyphmagic.recognizer.GlyphRecognizer;
import com.avisnetwork.glyphmagic.recognizer.GlyphRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela onde o jogador desenha glifos com o mouse.
 *
 * Botão esquerdo (azul) = magias de defesa: Círculo -> Barreira, Linha horizontal -> Laço.
 * Botão direito (vermelho) = magias de ataque: Linha em qualquer ângulo -> Corte.
 *
 * O jogador pode desenhar VÁRIOS traços (soltando e clicando de novo) antes de
 * conjurar - só aperta ESPAÇO quando terminar. Isso permite combinar traços em
 * feitiços compostos (por enquanto só um: Círculo esquerdo + linha horizontal
 * direita = Orbe Corte-Barreira).
 */
public class DrawingScreen extends Screen {

    private static final int CANVAS_MARGIN = 40;
    private static final int COLOR_LEFT = 0xFF4488FF;  // azul - defesa
    private static final int COLOR_RIGHT = 0xFFFF4444; // vermelho - ataque

    /** Um traço já finalizado (mouse solto), com o botão usado pra desenhar ele. */
    private record DrawnStroke(List<GlyphRecognizer.Point> points, int button) {}

    private final List<GlyphRecognizer.Point> currentStroke = new ArrayList<>();
    private final List<DrawnStroke> completedStrokes = new ArrayList<>();
    private boolean isDrawing = false;
    private int drawButton = -1;
    private String feedbackMessage = "";
    private int feedbackTicks = 0;

    private int canvasX, canvasY, canvasW, canvasH;

    public DrawingScreen() {
        super(Component.translatable("screen.glyphmagic.drawing"));
    }

    @Override
    protected void init() {
        super.init();
        canvasX = CANVAS_MARGIN;
        canvasY = CANVAS_MARGIN;
        canvasW = this.width - CANVAS_MARGIN * 2;
        canvasH = this.height - CANVAS_MARGIN * 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        graphics.fill(canvasX - 2, canvasY - 2, canvasX + canvasW + 2, canvasY, 0xFFAA00FF);
        graphics.fill(canvasX - 2, canvasY + canvasH, canvasX + canvasW + 2, canvasY + canvasH + 2, 0xFFAA00FF);
        graphics.fill(canvasX - 2, canvasY - 2, canvasX, canvasY + canvasH + 2, 0xFFAA00FF);
        graphics.fill(canvasX + canvasW, canvasY - 2, canvasX + canvasW + 2, canvasY + canvasH + 2, 0xFFAA00FF);
        graphics.fill(canvasX, canvasY, canvasX + canvasW, canvasY + canvasH, 0x66000000);

        for (DrawnStroke stroke : completedStrokes) {
            drawStroke(graphics, stroke.points(), stroke.button() == 1 ? COLOR_RIGHT : COLOR_LEFT);
        }
        if (!currentStroke.isEmpty()) {
            drawStroke(graphics, currentStroke, drawButton == 1 ? COLOR_RIGHT : COLOR_LEFT);
        }

        graphics.drawCenteredString(this.font, Component.translatable("screen.glyphmagic.instructions"),
                this.width / 2, 12, 0xFFFFFF);

        if (feedbackTicks > 0) {
            feedbackTicks--;
            graphics.drawCenteredString(this.font, feedbackMessage, this.width / 2, this.height - 20, 0xFFFF55);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawStroke(GuiGraphics graphics, List<GlyphRecognizer.Point> stroke, int color) {
        for (int i = 1; i < stroke.size(); i++) {
            GlyphRecognizer.Point a = stroke.get(i - 1);
            GlyphRecognizer.Point b = stroke.get(i);
            drawLine(graphics, (int) a.x(), (int) a.y(), (int) b.x(), (int) b.y(), color);
        }
    }

    private void drawLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.hypot(dx, dy);
        if (length == 0) return;
        double steps = Math.max(1, length);
        for (int i = 0; i <= steps; i++) {
            double t = i / steps;
            int px = (int) (x1 + dx * t);
            int py = (int) (y1 + dy * t);
            graphics.fill(px - 1, py - 1, px + 1, py + 1, color);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if ((button == 0 || button == 1) && isInsideCanvas(mouseX, mouseY)) {
            isDrawing = true;
            drawButton = button;
            currentStroke.clear();
            addPoint(mouseX, mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDrawing && button == drawButton && isInsideCanvas(mouseX, mouseY)) {
            addPoint(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (isDrawing && button == drawButton) {
            isDrawing = false;
            if (currentStroke.size() >= 5) {
                completedStrokes.add(new DrawnStroke(new ArrayList<>(currentStroke), drawButton));
            }
            currentStroke.clear();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 32) { // GLFW_KEY_SPACE
            // Espaço é o keybind padrão de pulo. Consumir o evento aqui não é suficiente -
            // o estado "pressionado" do keybind vaza pro jogo assim que a tela fecha,
            // fazendo o jogador pular. Zera o estado manualmente pra evitar isso.
            net.minecraft.client.Minecraft.getInstance().options.keyJump.setDown(false);
            finalizeDrawing();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void addPoint(double mouseX, double mouseY) {
        currentStroke.add(new GlyphRecognizer.Point(mouseX, mouseY));
    }

    private boolean isInsideCanvas(double x, double y) {
        return x >= canvasX && x <= canvasX + canvasW && y >= canvasY && y <= canvasY + canvasH;
    }

    private void feedback(String message) {
        feedbackMessage = message;
        feedbackTicks = 40;
    }

    // ---- Finalização e conjuração ----

    private void finalizeDrawing() {
        if (isDrawing) {
            if (currentStroke.size() >= 5) {
                completedStrokes.add(new DrawnStroke(new ArrayList<>(currentStroke), drawButton));
            }
            currentStroke.clear();
            isDrawing = false;
        }

        if (completedStrokes.isEmpty()) {
            feedback("§cDesenhe algo antes de apertar ESPAÇO");
            return;
        }

        if (completedStrokes.size() == 1) {
            castSingle(completedStrokes.get(0));
        } else if (completedStrokes.size() == 2) {
            tryCombo(completedStrokes);
        } else {
            feedback("§cCombinação não reconhecida (máx. 2 traços por enquanto)");
        }

        completedStrokes.clear();
    }

    private void castSingle(DrawnStroke stroke) {
        List<GlyphRecognizer.Point> pts = stroke.points();
        float speedFactor = computeSpeedFactor(pts);

        if (stroke.button() == 0) {
            if (isCircle(pts)) {
                feedback("§aBarreira conjurada!");
                GlyphNetwork.CHANNEL.sendToServer(new RequestGlyphItemPacket(GlyphRegistry.CIRCULO_BARREIRA, speedFactor));
                this.onClose();
                return;
            }
            if (isStraightLine(pts) && isHorizontal(pts)) {
                feedback("§bLaço conjurado!");
                GlyphNetwork.CHANNEL.sendToServer(new RequestDirectCastPacket("laco", 0f, speedFactor, 0f));
                this.onClose();
                return;
            }
        } else {
            if (isStraightLine(pts)) {
                float angle = (float) computeAngle(pts);
                float lengthFactor = computeLengthFactor(pts);
                feedback("§cCorte conjurado!");
                GlyphNetwork.CHANNEL.sendToServer(new RequestDirectCastPacket("corte", angle, speedFactor, lengthFactor));
                this.onClose();
                return;
            }
        }

        feedback("§cGesto não reconhecido, tente novamente");
    }

    private void tryCombo(List<DrawnStroke> strokes) {
        DrawnStroke circleStroke = null;
        DrawnStroke lineStroke = null;
        for (DrawnStroke s : strokes) {
            if (s.button() == 0 && isCircle(s.points())) circleStroke = s;
            if (s.button() == 1 && isStraightLine(s.points()) && isHorizontal(s.points())) lineStroke = s;
        }

        if (circleStroke != null && lineStroke != null) {
            feedback("§2Orbe Corte-Barreira conjurada!");
            GlyphNetwork.CHANNEL.sendToServer(new RequestGlyphItemPacket(GlyphRegistry.CORTE_BARREIRA, 1.0f));
            this.onClose();
        } else {
            feedback("§cCombinação não reconhecida");
        }
    }

    // ---- Reconhecimento geométrico (sem $1 pra linhas - ver GlyphRegistry) ----

    private boolean isCircle(List<GlyphRecognizer.Point> points) {
        GlyphRecognizer.Result result = GlyphRegistry.recognizer().recognize(new ArrayList<>(points));
        return result.matched() && result.glyphId().equals(GlyphRegistry.CIRCULO_BARREIRA);
    }

    /** Reto o suficiente: distância direta (início->fim) é quase igual ao caminho percorrido. */
    private boolean isStraightLine(List<GlyphRecognizer.Point> stroke) {
        GlyphRecognizer.Point first = stroke.get(0);
        GlyphRecognizer.Point last = stroke.get(stroke.size() - 1);
        double straightDist = Math.hypot(last.x() - first.x(), last.y() - first.y());

        double pathLen = 0;
        for (int i = 1; i < stroke.size(); i++) {
            GlyphRecognizer.Point a = stroke.get(i - 1);
            GlyphRecognizer.Point b = stroke.get(i);
            pathLen += Math.hypot(b.x() - a.x(), b.y() - a.y());
        }
        if (pathLen < 1e-6) return false;

        double straightness = straightDist / pathLen; // 1.0 = perfeitamente reto
        return straightness > 0.85 && straightDist > 30;
    }

    private boolean isHorizontal(List<GlyphRecognizer.Point> stroke) {
        double angle = computeAngle(stroke);
        return angle < 15 || angle > 165;
    }

    /** Ângulo normalizado 0-180 (uma linha e sua "oposta" de 180° são a mesma linha). */
    private double computeAngle(List<GlyphRecognizer.Point> stroke) {
        GlyphRecognizer.Point first = stroke.get(0);
        GlyphRecognizer.Point last = stroke.get(stroke.size() - 1);
        double dx = last.x() - first.x();
        double dy = last.y() - first.y();
        double rawAngle = Math.toDegrees(Math.atan2(-dy, dx));
        return ((rawAngle % 180) + 180) % 180;
    }

    /** 0.0 (traço curto) a 1.0 (traço longo), normalizado pela largura do canvas. */
    private float computeLengthFactor(List<GlyphRecognizer.Point> stroke) {
        GlyphRecognizer.Point first = stroke.get(0);
        GlyphRecognizer.Point last = stroke.get(stroke.size() - 1);
        double straightDist = Math.hypot(last.x() - first.x(), last.y() - first.y());
        double ratio = straightDist / Math.max(1, canvasW);
        return (float) Math.max(0, Math.min(1, ratio));
    }

    private float computeSpeedFactor(List<GlyphRecognizer.Point> stroke) {
        double length = 0;
        for (int i = 1; i < stroke.size(); i++) {
            GlyphRecognizer.Point a = stroke.get(i - 1);
            GlyphRecognizer.Point b = stroke.get(i);
            length += Math.hypot(b.x() - a.x(), b.y() - a.y());
        }
        double density = stroke.size() / Math.max(1.0, length);
        return (float) Math.max(0.5, Math.min(2.0, 1.0 / (density * 40)));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
