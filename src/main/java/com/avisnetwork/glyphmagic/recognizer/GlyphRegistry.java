package com.avisnetwork.glyphmagic.recognizer;

import java.util.ArrayList;
import java.util.List;

/**
 * Ponto único de registro dos glifos do mod. Adicionar um glifo novo = adicionar
 * um template aqui (pontos normalizados de 0-1, formato de um "traço ideal") + um
 * efeito correspondente em GlyphEffects.
 */
public final class GlyphRegistry {

    public static final String CIRCULO_BARREIRA = "circulo_barreira";
    public static final String LINHA_RETA = "linha_reta";

    private static final GlyphRecognizer RECOGNIZER = new GlyphRecognizer();

    static {
        RECOGNIZER.addTemplate(CIRCULO_BARREIRA, circleTemplate(32));
        RECOGNIZER.addTemplate(LINHA_RETA, lineTemplate(32));
        // Próximos glifos entram aqui, ex:
        // RECOGNIZER.addTemplate("triangulo_explosao", triangleTemplate());
    }

    private GlyphRegistry() {}

    public static GlyphRecognizer recognizer() {
        return RECOGNIZER;
    }

    /** Gera um template de círculo perfeito com N pontos - serve de "gabarito" pro glifo Barreira. */
    private static List<GlyphRecognizer.Point> circleTemplate(int n) {
        List<GlyphRecognizer.Point> pts = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            double angle = 2 * Math.PI * i / n;
            pts.add(new GlyphRecognizer.Point(Math.cos(angle) * 100 + 100, Math.sin(angle) * 100 + 100));
        }
        return pts;
    }

    /**
     * Gera um template de linha reta. Como o recognizer é rotation-invariant
     * (ver GlyphRecognizer), isso reconhece linhas em QUALQUER ângulo - o ângulo
     * real do traço é extraído separadamente em DrawingScreen pra decidir Laço vs Corte.
     */
    private static List<GlyphRecognizer.Point> lineTemplate(int n) {
        List<GlyphRecognizer.Point> pts = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            pts.add(new GlyphRecognizer.Point(t * 200, 100));
        }
        return pts;
    }
}
