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
    /** Combo: círculo (esquerdo) + linha horizontal (direito) = Orbe Corte-Barreira. */
    public static final String CORTE_BARREIRA = "corte_barreira";

    private static final GlyphRecognizer RECOGNIZER = new GlyphRecognizer();

    static {
        RECOGNIZER.addTemplate(CIRCULO_BARREIRA, circleTemplate(32));
        // Linhas (Laço/Corte) não usam mais o $1 - são detectadas por um teste
        // geométrico direto (ver DrawingScreen.isStraightLine), porque a escala
        // não-uniforme do $1 amplifica demais qualquer tremor de mão numa linha.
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
}
