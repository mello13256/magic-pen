package com.avisnetwork.glyphmagic.story;

/** A historia. Quem conta e o Velino, o livro falante. Ate o 12 e o caso do Revisor; dai em diante, o do Rei. */
public final class Tale {
   public static final int CASTS = 1, RIFT = 2, MINE = 3, ENGRAVE = 4, VILLAGE = 5, SEALS = 6, CRYPT = 7, CROSS = 8, ANCHORS = 9, PRISON = 10, SCRIBE = 11, EDITOR = 12, FORT = 13, SHIP = 14, SKY = 15, KING = 16, WEAR = 17, END = 18;

   private Tale() {
   }

   /** Quantas vezes o objetivo do capitulo precisa acontecer. */
   public static int need(int c) {
      return switch (c) {
         case CASTS -> 3;
         case MINE -> 4;
         case SEALS -> 3;
         case ANCHORS -> 3;
         default -> 1;
      };
   }

   /** Estrutura que o fio de luz procura, ou null. */
   public static String place(int c) {
      return switch (c) {
         case VILLAGE -> "aldeia";
         case SEALS -> "santuarios";
         case CRYPT -> "cripta";
         case ANCHORS -> "farol";
         case PRISON -> "cela";
         case SCRIBE -> "escritorio";
         case EDITOR -> "biblioteca";
         case FORT -> "fortaleza";
         case SHIP -> "galeao";
         case SKY -> "nau";
         case KING -> "castelo";
         default -> null;
      };
   }

   /** Verdadeiro se o capitulo se passa na Margem. */
   public static boolean beyond(int c) {
      return c >= ANCHORS && c <= EDITOR;
   }

   public static String title(int c) {
      return switch (c) {
         case CASTS -> "A página que sumiu";
         case RIFT -> "Um rasgo no ar";
         case MINE -> "Cheiro de tinta";
         case ENGRAVE -> "Magia de segurar na mão";
         case VILLAGE -> "A aldeia em branco";
         case SEALS -> "Três selos";
         case CRYPT -> "A cripta dos acentos";
         case CROSS -> "Do outro lado da folha";
         case ANCHORS -> "Âncoras";
         case PRISON -> "O homem apagado";
         case SCRIBE -> "O Escriba";
         case EDITOR -> "A última revisão";
         case FORT -> "A fornalha que anda";
         case SHIP -> "O mar que não está";
         case SKY -> "O céu de vidro";
         case KING -> "Seja como eu digo";
         case WEAR -> "O Selo de Verdete";
         default -> "Página em branco";
      };
   }

   public static String text(int c) {
      return switch (c) {
         case CASTS -> "Eu sou o Velino. Velino é pergaminho do bom, feito para durar. Estou durando faz trezentos anos, e boa parte deles foi atrás de uma estante.\n\nTem um problema: ontem eu tinha 412 páginas. Hoje tenho 411. Alguém está me apagando, e não só a mim.\n\nAs dez runas são suas. Me mostra que elas ainda funcionam.";
         case RIFT -> "Quando uma coisa é apagada, ela não some: vai para a Margem, o lado de fora do papel. E às vezes o papel rasga.\n\nTem um rasgo se abrindo aqui perto. O que sai dele é tinta, e está brava.";
         case MINE -> "Os antigos escreviam em pedra com Runita, um cristal azul que guarda magia. Fica no subsolo comum, da altura do mar para baixo.\n\nPicareta de ferro resolve. Ela brilha: apaga a tocha e procura.";
         case ENGRAVE -> "Com Runita dá para fazer uma Mesa de Gravação e prender um feitiço numa espada, num peitoral, até numa enxada.\n\nQuanto mais teclas você acertar, mais forte fica, e mais perto de quebrar tudo. Saiba a hora de parar. Eu nunca soube.";
         case VILLAGE -> "Uma aldeia inteira foi apagada. Os móveis ficaram, as pessoas não. Sobrou a Brasa Viva, que é o que faz de uma aldeia uma aldeia.\n\nSe ela apagar, nem a lembrança fica. Eles vão vir atrás dela.";
         case SEALS -> "Os dez mestres deixaram guardiões nos santuários. Cada um guarda uma relíquia, e três bastam para o que eu estou pensando.\n\nEscolha os que quiser. Quando a redoma subir, use a runa contrária: Fogo contra Gelo, Raio contra Terra, Luz contra Sombra, Vento contra Metal, Arcano contra Sangue.";
         case CRYPT -> "A cripta guarda a receita da Pena da Margem. Os mestres trancaram com pedestais, porque chave qualquer um copia.\n\nConjure olhando para cada pedestal uma magia que tenha a runa dele. Uma fusão acende dois. Eles apagam em 45 segundos.";
         case CROSS -> "Aí está: duas ametistas, duas Runitas, uma pérola do End e uma pena. Uma pena que escreve portas.\n\nDo outro lado é a Margem. Ilhas de papel, um mar de tinta e tudo o que já foi esquecido. Leve comida. Lá ninguém lembrou de inventar comida.";
         case ANCHORS -> "Eles prendem pedaços do nosso mundo aqui com âncoras, e puxam. É por isso que as coisas somem.\n\nTrês faróis, três âncoras. Os copistas vigiam, e eles repetem a última magia que você fez. Pense nisso antes de fazer alguma muito boa.";
         case PRISON -> "Tem uma cela aqui, e eu conheço quem está nela. Eu era o diário dele.\n\nNulo tentou apagar a magia há trezentos anos. Aí apareceu alguém que gostou da ideia, achou a execução fraca e apagou o próprio Nulo.\n\nEle não é mais ninguém. Decide você o que fazer.";
         case SCRIBE -> "O Escriba copia cada coisa que o chefe dele apaga, com letra caprichada, num arquivo que ninguém lê.\n\nEle não tem uma magia que seja dele. Só as suas. Use as que você não gostaria de levar de volta com cuidado.";
         case EDITOR -> "O nome dele é Revisor. Ele não é mau: ele corrige. Para ele uma árvore torta é um erro. Uma piada ruim é um erro. Você, então, é um rascunho.\n\nEle vai riscar suas runas no meio da luta. Improvisa. É a única coisa que ele não sabe corrigir.";
         case FORT -> "O Revisor caiu, e o mundo continuou torto. Ainda bem.\n\nMas ele segurava uma porta. Apareceram em mim páginas verdes que eu nunca vi, sobre um rei chamado Azinhavre. Os dez mestres rasgaram a história dele em três e trancaram cada pedaço num selo.\n\nO primeiro fica embaixo de uma fortaleza. A chave deve estar por lá também.";
         case SHIP -> "Um fragmento já está com a gente. Ele esquenta quando eu falo do rei, então vou parar de falar do rei.\n\nO segundo selo está num galeão enorme, encalhado no oceano. Lá dentro tem uma porta para um mar que não existe mais.\n\nO que mora no Fundo não ficou sabendo que a água acabou. Raio costuma dar a notícia.";
         case SKY -> "Agora olha para cima. Mais. Está vendo aquela coisa que parece um navio e não devia estar aí?\n\nO reino tinha naus que voavam. Uma ainda está no ar, porque ninguém mandou descer. Leva blocos, vento ou coragem.\n\nDo outro lado da porta tem um anjo de vidro. Quando o chão mudar de cor, acredita na auréola dele.";
         case KING -> "Os três fragmentos se encaixam. Eu preferia que não encaixassem tão bem.\n\nO castelo dele ainda está de pé, com o trono no fundo. Se a gente colocar os pedaços lá, a história termina. Se não colocar, ele continua parado no meio de uma palavra, puxando.\n\nEle devolve a sua última magia. Quando a luz branca aparecer, corre para ela.";
         case WEAR -> "Não tinha ninguém dentro. Só a armadura e a ordem.\n\nE agora o amuleto está na sua mão, quentinho, como se já te conhecesse. Botão direito, e ele te veste.\n\nO laço, desenhado no ar, tira tudo. A coroa tira só o elmo. Decora os dois antes. Promete.";
         default -> "Acabou de novo, e desta vez eu conferi o verso da folha.\n\nTenho 411 páginas, umas tantas verdes e uma em branco. Decidi não reclamar da que falta.\n\nOs selos continuam abertos, os santuários acordam de novo e a Margem é sua. A história toda está nas Crônicas, para quando você quiser lembrar.";
      };
   }

   public static String goal(int c) {
      return switch (c) {
         case CASTS -> "Conjure três magias diferentes";
         case RIFT -> "Feche o rasgo: vença as duas ondas";
         case MINE -> "Junte 4 Runitas (minério azul no subsolo)";
         case ENGRAVE -> "Faça uma Mesa de Gravação e grave um feitiço num item";
         case VILLAGE -> "Ache a aldeia, toque na Brasa e defenda por quatro ondas";
         case SEALS -> "Vença três guardiões, à sua escolha";
         case CRYPT -> "Acenda todos os pedestais da cripta ao mesmo tempo";
         case CROSS -> "Faça a Pena da Margem e atravesse";
         case ANCHORS -> "Quebre três âncoras nos faróis da Margem";
         case PRISON -> "Encontre Nulo na cela e decida";
         case SCRIBE -> "Vença o Escriba no escritório dele";
         case EDITOR -> "Vença o Revisor na biblioteca";
         case FORT -> "Ache a chave na fortaleza, abra a porta do selo e vença Morvane";
         case SHIP -> "Ache a chave no galeão, abra a porta do selo e vença Nácar";
         case SKY -> "Ache a chave na nau voadora, abra a porta do selo e vença Serafel";
         case KING -> "Leve os três fragmentos ao trono do castelo e vença o Rei";
         case WEAR -> "Vista o Selo de Verdete";
         default -> "História concluída";
      };
   }

   public static String[] start(int c) {
      return switch (c) {
         case CASTS -> new String[]{"Ei. Aqui embaixo. Na sua mão. Isso, o livro.", "Sou o Velino, e alguém arrancou uma página de mim enquanto eu dormia.", "Me ajuda? Começa mostrando que as runas funcionam: três magias diferentes, qualquer uma."};
         case RIFT -> new String[]{"Funcionam! Até demais. Isso ia ser um tapete bonito.", "Espera. Está ouvindo esse chiado?", "Alguma coisa está rasgando o ar. ATRÁS DE VOCÊ. Ou do lado. Olha em volta!"};
         case MINE -> new String[]{"Fechou. Bonito trabalho, e só sujou o mundo inteiro de tinta.", "Aquilo era um Borrão. Veio da Margem, e quem mora lá não costuma visitar.", "Vamos precisar de Runita. Desce numa caverna: é o minério que brilha azul."};
         case ENGRAVE -> new String[]{"Isso, essa mesma! Que saudade desse cheiro.", "Agora faz uma Mesa de Gravação: Runita, obsidiana e um livro. Não eu.", "Toma uma esfera e um lacre para treinar. O lacre não deixa o item quebrar."};
         case VILLAGE -> new String[]{"Olha só, magia com cabo. Os mestres iam detestar. Eu adorei.", "Perdi mais uma página. Nela tinha uma aldeia, com nome e tudo.", "Me segura na mão que eu mostro o caminho."};
         case SEALS -> new String[]{"A Brasa ficou acesa. Alguém ainda vai voltar para casa por causa disso.", "Para ir atrás de quem faz isso, a gente precisa das relíquias dos mestres. Três.", "Qualquer santuário serve. Dica: a redoma deles só quebra com a runa contrária."};
         case CRYPT -> new String[]{"Três relíquias! Clica com o botão direito nelas para ligar.", "Agora a receita da Pena. Está numa cripta, atrás do pior tipo de tranca: uma que exige pensar."};
         case CROSS -> new String[]{"Todos de uma vez! Eu sabia. Quer dizer, eu esperava.", "Pena da Margem: uma pena, uma pérola do End, duas ametistas e duas Runitas. O desenho está no Guia, aqui dentro.", "Usa ela e atravessa. Eu vou fechar os olhos."};
         case ANCHORS -> new String[]{"A Margem. Tudo o que o mundo esqueceu vem parar aqui.", "Se cair, cai na tinta. Suja, mas não mata.", "Está vendo aqueles faróis de cabeça para baixo? São as âncoras. Três delas. Vamos."};
         case PRISON -> new String[]{"Soltou! O mundo deu um tranco daqueles bons.", "Tem outra coisa. Eu sinto alguém que eu conhecia. Ele está preso aqui perto.", "...Eu fui o diário dele. Desculpa não ter dito antes."};
         case SCRIBE -> new String[]{"Pronto. Está decidido, e eu acho que você fez o que podia.", "Agora o Escriba. Ele copia tudo, então cuidado com o que você mostra para ele."};
         case EDITOR -> new String[]{"\"Fim do expediente\", ele disse. Trezentos anos sem férias.", "Só falta o chefe. A biblioteca fica no meio de tudo.", "Ei. Se ele me apagar, você escreve outro livro? Pode ter piada ruim."};
         case FORT -> new String[]{"Acabou. Olha o céu. Está torto. Está perfeito.", "...Espera. Tem página verde aqui. Eu não tenho página verde.", "\"Azinhavre.\" O Revisor apagava esse nome toda noite. Agora não tem mais ninguém apagando."};
         case SHIP -> new String[]{"Ela estava só esperando alguém trazer metal. Novecentos anos.", "Guarda esse fragmento. O próximo está no mar. Num navio. Num navio muito grande."};
         case SKY -> new String[]{"Desculpa, Nácar. De verdade.", "Falta um. Esse não está embaixo de nada: está lá em cima. Leva alguma coisa para não cair."};
         case KING -> new String[]{"Ele quebrou primeiro para não ter que olhar. Agora pode descansar.", "Os três pedaços estão cantando. Juro. Bem baixinho.", "Me segura na mão. O castelo é por ali, e o trono está esperando a gente."};
         case WEAR -> new String[]{"\"Só mais uma correção\", ele disse. No fim, era só isso que tinha sobrado dele.", "Você pegou o amuleto. Claro que pegou. Eu também pegaria.", "Tá. Veste. Mas aprende o laço primeiro: ele é a saída."};
         default -> new String[]{"Ficou bem em você. Isso me preocupa um pouco.", "Se um dia você quiser corrigir só mais uma coisinha, desenha o laço. Combinado?", "Obrigado por ter lido até aqui. Quase ninguém lê."};
      };
   }

   /** O que se ouve quando um chefe de selo troca de fase. */
   public static String rage(int boss, int phase) {
      boolean last = phase == 3;
      return switch (boss) {
         case 0 -> last ? "Ela abriu as três chaminés. CUIDADO COM O CHÃO!" : "Morvane se alimenta das próprias brasas.";
         case 1 -> last ? "Nácar esqueceu que está cansada." : "A luz dela mudou. Não olha para a isca!";
         case 2 -> last ? "Todos os cacos brilham de uma vez." : "Uma asa quebrou. Ele usa os pedaços.";
         default -> last ? "\"SÓ MAIS UMA CORREÇÃO.\"" : "\"Isto não aconteceu. Isto também não.\"";
      };
   }

   public static String fallen(int boss) {
      return switch (boss) {
         case 0 -> "O fogo apaga devagar. Ela parece aliviada.";
         case 1 -> "Nácar para, enfim, e faz um barulho parecido com o mar.";
         case 2 -> "Os cacos caem sem fazer som. A auréola fica por último.";
         default -> "A armadura se ajoelha, vazia. O amuleto rola até o seu pé.";
      };
   }

   public static String taunt(int rune, boolean won) {
      if (won) {
         return switch (rune) {
            case 8 -> "Então... era só isso... brincar...";
            case 11 -> "Fim... do expediente. Enfim.";
            case 12 -> "Mas... ficou... torto... E ninguém... reclamou?";
            default -> "O guardião se desfaz e deixa uma relíquia. Botão direito liga.";
         };
      }

      return switch (rune) {
         case 0 -> "O Guardião do Fogo se acende!";
         case 1 -> "O Guardião do Gelo abre os olhos.";
         case 2 -> "O Guardião do Raio estala!";
         case 3 -> "O Guardião do Vento já estava atrás de você.";
         case 4 -> "O Guardião da Terra se levanta. Devagar.";
         case 5 -> "O Guardião da Luz cumpre a última ordem.";
         case 6 -> "O Guardião da Sombra respira.";
         case 7 -> "O Guardião Arcano dobra o ar.";
         case 9 -> "O Guardião do Metal range. Faz tempo que ninguém põe óleo.";
         case 10 -> "O Guardião do Sangue sente o seu coração batendo.";
         case 11 -> "Senha 4.512. Assunto? Ah. É você. Deixa eu anotar isso...";
         case 12 -> "Um rascunho, um diário e uma piada ruim. Vamos corrigir isso.";
         default -> "Um diário e uma criança. Me devolvam o que é meu.";
      };
   }

   /** O que o Velino comenta quando a gravacao acaba: 0 deu, 1 falhou, 2 quebrou. */
   public static String engraving(int out, int k) {
      String[] ok = {"Pegou! Olha o brilho disso.", "Letra firme. Gostei.", "Isso aí vai fazer barulho.", "Uma obra. Não deixa cair no pé."};
      String[] no = {"Quase. Magia é teimosa.", "Não pegou. Acontece com os melhores, e com você.", "A esfera se apagou. O item sobreviveu, pelo menos."};
      String[] snap = {"Eu ia falar para parar umas três teclas atrás.", "Um minuto de silêncio pelo item.", "Ganância: 1, você: 0. Guarda os cacos, eles servem."};
      String[] l = out == 0 ? ok : out == 1 ? no : snap;
      return l[Math.floorMod(k, l.length)];
   }

   // ---- a escolha ----

   public static final String[] MEET = {"Eu tinha um nome. Alguém riscou.", "Você tem um livro que me conhece, e isso é mais do que eu tenho. Me solte, e eu luto ao seu lado contra quem fez isso.", "Ou pegue o que restou da minha magia e me deixe aqui. Eu faria isso, no seu lugar. É por isso que estou aqui."};
   public static final String FREE = "Soltar Nulo", TAKE = "Pegar a magia dele";
   public static final String FREE_TEXT = "Ele luta ao seu lado nas duas últimas batalhas", TAKE_TEXT = "Suas magias ficam 15% mais fortes, para sempre";
}
