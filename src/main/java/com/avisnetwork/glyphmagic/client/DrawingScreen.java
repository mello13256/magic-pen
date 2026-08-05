package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.network.GlyphNetwork;
import com.avisnetwork.glyphmagic.network.RequestDirectCastPacket;
import com.avisnetwork.glyphmagic.network.RequestGlyphItemPacket;
import com.avisnetwork.glyphmagic.recognizer.GlyphRecognizer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela onde o jogador desenha o glifo com o mouse antes de virar item.
 * Fluxo: mouseDown -> acumula pontos -> mouseUp -> roda GlyphRecognizer -> se reconheceu,
 * manda packet pro servidor pedir o item correspondente e fecha a tela.
 */
public class DrawingScreen extends Screen {

    private static final int CANVAS_MARGIN = 40;

    private final List<GlyphRecognizer.Point> currentStroke = new ArrayList<>();
    private final List<List<GlyphRecognizer.Point>> completedStrokes = new ArrayList<>();
    private boolean isDrawing = false;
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

        // Borda do canvas
        graphics.fill(canvasX - 2, canvasY - 2, canvasX + canvasW + 2, canvasY, 0xFFAA00FF);
        graphics.fill(canvasX - 2, canvasY + canvasH, canvasX + canvasW + 2, canvasY + canvasH + 2, 0xFFAA00FF);
        graphics.fill(canvasX - 2, canvasY - 2, canvasX, canvasY + canvasH + 2, 0xFFAA00FF);
        graphics.fill(canvasX + canvasW, canvasY - 2, canvasX + canvasW + 2, canvasY + canvasH + 2, 0xFFAA00FF);
        graphics.fill(canvasX, canvasY, canvasX + canvasW, canvasY + canvasH, 0x66000000);

        // Traços já finalizados (nesta sessão de desenho, se permitirmos multi-stroke depois)
        PoseStack pose = graphics.pose();
        for (List<GlyphRecognizer.Point> stroke : completedStrokes) {
            drawStroke(graphics, stroke, 0xFF884BFF);
        }
        if (!currentStroke.isEmpty()) {
            drawStroke(graphics, currentStroke, 0xFFDD44FF);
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

    /** Desenha uma linha simples entre dois pontos usando quads finos (sem lib de linha do GuiGraphics). */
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
        if (button == 0 && isInsideCanvas(mouseX, mouseY)) {
            isDrawing = true;
            currentStroke.clear();
            addPoint(mouseX, mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDrawing && button == 0 && isInsideCanvas(mouseX, mouseY)) {
            addPoint(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (isDrawing && button == 0) {
            isDrawing = false;
            onStrokeFinished();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void addPoint(double mouseX, double mouseY) {
        currentStroke.add(new GlyphRecognizer.Point(mouseX, mouseY));
    }

    private boolean isInsideCanvas(double x, double y) {
        return x >= canvasX && x <= canvasX + canvasW && y >= canvasY && y <= canvasY + canvasH;
    }

    private void onStrokeFinished() {
        if (currentStroke.size() < 5) {
            currentStroke.clear();
            return;
        }

        GlyphRecognizer.Result result = com.avisnetwork.glyphmagic.recognizer.GlyphRegistry
                .recognizer().recognize(new ArrayList<>(currentStroke));

        float speedFactor = computeSpeedFactor();

        if (!result.matched()) {
            feedbackMessage = "§cNão reconhecido, tente novamente";
            feedbackTicks = 40;
            completedStrokes.clear();
            currentStroke.clear();
            return;
        }

        if (result.glyphId().equals(com.avisnetwork.glyphmagic.recognizer.GlyphRegistry.CIRCULO_BARREIRA)) {
            feedbackMessage = "§aReconhecido!";
            feedbackTicks = 40;
            GlyphNetwork.CHANNEL.sendToServer(new RequestGlyphItemPacket(result.glyphId(), speedFactor));
            this.onClose();
            return;
        }

        if (result.glyphId().equals(com.avisnetwork.glyphmagic.recognizer.GlyphRegistry.LINHA_RETA)) {
            GlyphRecognizer.Point first = currentStroke.get(0);
            GlyphRecognizer.Point last = currentStroke.get(currentStroke.size() - 1);
            double dx = last.x() - first.x();
            double dy = last.y() - first.y();
            // Ângulo no sentido matemático (y invertido pq tela cresce pra baixo).
            double rawAngle = Math.toDegrees(Math.atan2(-dy, dx));
            // Normaliza pra 0-180 (uma linha e sua "oposta" de 180° são a mesma linha).
            double normalizedAngle = ((rawAngle % 180) + 180) % 180;
            boolean isHorizontal = normalizedAngle < 15 || normalizedAngle > 165;

            if (isHorizontal && dx > 0) {
                // Laço: horizontal, desenhado da esquerda pra direita.
                feedbackMessage = "§bLaço conjurado!";
                feedbackTicks = 40;
                GlyphNetwork.CHANNEL.sendToServer(new RequestDirectCastPacket("laco", 0f, speedFactor));
                this.onClose();
                return;
            }
            if (dx < 0) {
                // Corte: qualquer ângulo, desenhado da direita pra esquerda.
                feedbackMessage = "§cCorte conjurado!";
                feedbackTicks = 40;
                GlyphNetwork.CHANNEL.sendToServer(new RequestDirectCastPacket("corte", (float) normalizedAngle, speedFactor));
                this.onClose();
                return;
            }
        }

        // Reconheceu uma forma mas não bateu com nenhuma combinação válida de ângulo/direção.
        feedbackMessage = "§cGesto não corresponde a nenhuma magia";
        feedbackTicks = 40;
        completedStrokes.clear();
        currentStroke.clear();
    }

    /** Traço com poucos pontos por unidade de distância = desenhado rápido. Clampa em 0.5-2.0. */
    private float computeSpeedFactor() {
        double length = 0;
        for (int i = 1; i < currentStroke.size(); i++) {
            var a = currentStroke.get(i - 1);
            var b = currentStroke.get(i);
            length += Math.hypot(b.x() - a.x(), b.y() - a.y());
        }
        double density = currentStroke.size() / Math.max(1.0, length); // pontos por pixel
        // Densidade alta = mouse se moveu devagar (mais amostras por distância) = precisão.
        // Densidade baixa = mouse rápido = mais poder, menos precisão.
        float factor = (float) Math.max(0.5, Math.min(2.0, 1.0 / (density * 40)));
        return factor;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
