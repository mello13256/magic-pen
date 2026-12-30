package com.avisnetwork.glyphmagic.story;

import com.avisnetwork.glyphmagic.core.Rune;

/** A historia: quem conta e o Tome, o tomo falante. */
public final class Tale {
   public static final Rune[] ORDER = {Rune.VENTO, Rune.TERRA, Rune.GELO, Rune.RAIO, Rune.LUZ, Rune.SOMBRA, Rune.ARCANO};
   public static final int FIRST = 3, LAST = 10, END = 11;

   private Tale() {
   }

   public static Rune rune(int chapter) {
      return chapter >= FIRST && chapter < LAST ? ORDER[chapter - FIRST] : null;
   }

   public static String title(int c) {
      return switch (c) {
         case 1 -> "Um livro que fala";
         case 2 -> "Duas vezes é melhor";
         case 3 -> "O vento não pede licença";
         case 4 -> "Pedra sobre pedra";
         case 5 -> "Silêncio branco";
         case 6 -> "O céu está bravo";
         case 7 -> "A mestra que ficou";
         case 8 -> "O que mora no escuro";
         case 9 -> "A última página";
         case 10 -> "Nulo";
         default -> "Fim. Ou quase";
      };
   }

   public static String text(int c) {
      return switch (c) {
         case 1 -> "Eu sou o Tomé. Tomo, Tomé, entendeu? Tive trezentos anos para pensar nessa piada.\n\nOito mestres esconderam as runas do mundo por medo de um só homem. Sobrou uma comigo: a do Fogo. Começa por ela.";
         case 2 -> "Os mestres passavam décadas nisso e você riscou um triângulo torto e deu certo. Estou um pouco ofendido.\n\nAgora o segredo que eles guardavam: a mesma runa, repetida, evolui.";
         case 3 -> "O mestre Zéfiro nunca parou quieto. Trancou a runa do Vento num pavilhão sem paredes, porque parede, dizia ele, é falta de educação.\n\nO guardião dele continua lá. Também não para quieto.";
         case 4 -> "Dona Rocha construiu o santuário sozinha, no braço, e reclamou de cada pedra. A runa da Terra está no meio do círculo.\n\nO guardião é lento. O punho dele, não.";
         case 5 -> "Inverno, o mestre do Gelo, falou onze palavras na vida inteira. Nove foram \"fecha a porta\".\n\nSe congelar, não entre em pânico. Você nem vai conseguir.";
         case 6 -> "Voltagem inventou as torres de cobre e perdeu as sobrancelhas quatro vezes. A runa do Raio ainda estala lá dentro.\n\nDica de amigo: não fique parado.";
         case 7 -> "Aurora foi a única que não fugiu do Nulo. Ela ficou para dar tempo aos outros.\n\nO guardião dela não é mau. Só não sabe que a guerra acabou.";
         case 8 -> "Aqui eu fico quieto. Preciso te contar uma coisa antes: eu não fui escrito pelos mestres.\n\nEu era o diário do Nulo. Cada feitiço que ele roubou, fui eu que anotei. Desculpa não ter dito antes.";
         case 9 -> "Você voltou. Podia ter me largado numa lareira, e voltou.\n\nFalta o Arcano, a runa que mexe no que as outras são. Era dela que ele precisava para apagar a magia toda. Se for sua, não é dele.";
         case 10 -> "Ele sente as oito juntas. A cidadela abriu de novo.\n\nNulo usa todas as runas, porque roubou todas. Mas nunca aprendeu a misturar por diversão. Você, sim.";
         default -> "Ele caiu, e a magia ficou.\n\nRestam páginas em branco em mim, e pela primeira vez isso não me assusta. Escreve alguma coisa. Pode ser torto.";
      };
   }

   public static String goal(int c) {
      Rune r = rune(c);
      return c == 1 ? "Conjure uma Bola de Fogo: segure a tecla e desenhe um triângulo" : c == 2 ? "Conjure o Dragão de Fogo: dois triângulos no mesmo desenho" : r != null ? "Vença o guardião no Santuário de " + r.title : c == LAST ? "Enfrente Nulo na cidadela" : "História concluída";
   }

   public static String[] start(int c) {
      return switch (c) {
         case 1 -> new String[]{"Ei. Aqui embaixo. Na sua mão. Isso, o livro.", "Sou o Tomé. Longa história, literalmente.", "Vamos ver se você leva jeito: desenha um triângulo no ar."};
         case 2 -> new String[]{"...Funcionou. De primeira. Ok.", "Agora faz dois triângulos antes de soltar a tecla. E dá um passo para trás."};
         case 3 -> new String[]{"UM DRAGÃO. Você fez um DRAGÃO.", "Certo. Hora de buscar as outras runas. A primeira é a do Vento.", "Me segura na mão que eu mostro o caminho."};
         case 4 -> new String[]{"Vento! Desenhe um risco reto, em qualquer ângulo: o corte sai igualzinho.", "Fogo com Vento, aliás... tenta. Longe da sua casa.", "Próxima parada: Dona Rocha."};
         case 5 -> new String[]{"Runa da Terra. É um quadrado, combina com ela.", "Agora leva um casaco."};
         case 6 -> new String[]{"Gelo conquistado. Fecha a porta.", "O próximo santuário fica fazendo barulho. Você vai ouvir."};
         case 7 -> new String[]{"Raio! Minhas páginas ficaram arrepiadas.", "A próxima é a da Aurora. Vai com respeito."};
         case 8 -> new String[]{"Ela teria gostado de você.", "...Antes da Sombra, abre a página da história. Tem uma coisa lá que eu devia ter contado."};
         case 9 -> new String[]{"Você ainda está me segurando. Obrigado.", "Só falta uma. O Arcano."};
         case 10 -> new String[]{"As oito runas. Ninguém junta as oito desde...", "Ele acordou. Eu sinto daqui.", "Vamos terminar isso."};
         default -> new String[]{"Acabou. Acabou mesmo.", "Sabe o que ele nunca escreveu em mim? \"Obrigado\".", "Então escrevo eu: obrigado."};
      };
   }

   public static String taunt(int rune, boolean won) {
      if (won) {
         return rune == 8 ? "Então... era só isso... brincar..." : "O guardião se desfaz e a runa é sua.";
      }

      return switch (rune) {
         case 0 -> "O Guardião do Fogo se acende!";
         case 1 -> "O Guardião do Gelo abre os olhos.";
         case 2 -> "O Guardião do Raio estala!";
         case 3 -> "O Guardião do Vento já estava atrás de você.";
         case 4 -> "O Guardião da Terra se levanta. Devagar.";
         case 5 -> "O Guardião da Luz cumpre a última ordem dela.";
         case 6 -> "O Guardião da Sombra respira.";
         case 7 -> "O Guardião Arcano dobra o ar.";
         default -> "Um diário e uma criança. Me devolvam o que é meu.";
      };
   }
}
