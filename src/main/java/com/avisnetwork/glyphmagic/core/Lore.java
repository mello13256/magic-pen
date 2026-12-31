package com.avisnetwork.glyphmagic.core;

import java.util.List;

/**
 * As Cronicas: a historia inteira para ler dentro do livro, na ordem em que aconteceu.
 * need: 0 aberta desde o comeco; 1 a 99 capitulo que precisa ter comecado; 100 a 103 chefe de selo vencido.
 */
public final class Lore {
   public record Tale(String title, String when, int need, String art, List<String> pages) {
   }

   private Lore() {
   }

   private static Tale t(String title, String when, int need, String art, String... pages) {
      return new Tale(title, when, need, art, List.of(pages));
   }

   public static final List<Tale> ALL = List.of(
      t("O mundo é um manuscrito", "Antes de tudo", 0, "i:runita",
         "Antes do primeiro dia havia uma folha, e a folha estava em branco.\n\nNinguém sabe quem segurou a pena. Os mestres discutiram isso por séculos e só concordaram numa coisa: a letra era bonita.\n\nCada montanha é uma palavra comprida. Cada rio é uma vírgula. As pessoas são as frases que saíram diferentes do que quem escreveu queria dizer.",
         "O que sobra fora do texto chama-se Margem. É para lá que vai tudo o que foi riscado, esquecido ou mal explicado.\n\nE toda folha tem verso. Isso os mestres descobriram tarde demais."),
      t("As dez runas", "Há mil anos", 0, "r:0",
         "Dez pessoas aprenderam a escrever no ar. Não eram reis nem santos. Uma vendia queijo.\n\nCada uma achou um traço que o mundo obedecia: Fogo, Gelo, Raio, Vento, Terra, Luz, Sombra, Arcano, Metal e Sangue. Um risco com a mão, e a folha entendia.",
         "Elas podiam ter guardado segredo. Preferiram ensinar.\n\nÉ por isso que as runas são suas desde o primeiro dia. Ninguém precisa merecer o alfabeto.\n\nQuando ficaram velhas, deixaram dez guardiões em dez santuários. Não para proteger as runas. Para dar trabalho a quem achasse que já sabia tudo."),
      t("O rei que não secava", "Há novecentos anos", 13, "i:verdete_lingote",
         "Um rei pediu aulas aos dez mestres. Chamava-se Azinhavre, e era o melhor aluno que eles tiveram.\n\nEle notou uma coisa que ninguém tinha notado. A tinta comum seca, e a magia acaba. Mas existe um pigmento verde, raspado do cobre velho, que os copistas odeiam: o verdete. Ele nunca seca por completo. Continua comendo o papel.\n\nO rei pensou: e se eu escrever com isso?",
         "Mandou forjar três anéis, um dentro do outro, girando em volta de um cristal. Escreveu neles com verdete a frase mais curta que conhecia: \"seja como eu digo\".\n\nPendurou no peito. Uma armadura cresceu em volta dele, placa por placa, como hera.\n\nE o mundo começou a ser como ele dizia."),
      t("O que ele escreveu", "Há novecentos anos", 13, "",
         "Primeiro ele riscou uma guerra. Todo mundo aplaudiu.\n\nDepois riscou uma seca, uma praga e um vizinho barulhento. Depois trouxe de volta a filha que tinha perdido. Ela voltou com o rosto certo e sem nenhuma lembrança, porque ele tinha esquecido de escrever essa parte.\n\nEle corrigiu. Corrigiu de novo. Na décima vez não sabia mais qual era a primeira.",
         "Os mestres foram até o castelo. Pediram que ele tirasse o Selo.\n\nEle disse que ia tirar assim que terminasse.\n\nQuem escreve sabe o que isso significa."),
      t("Três páginas rasgadas", "Há novecentos anos", 13, "i:chave_caldeira,chave_fundo,chave_zenite",
         "Não dava para vencer o rei. Tudo que o acertava virava, na frase seguinte, uma coisa que nunca o acertou.\n\nEntão os mestres fizeram o que nenhum escritor faz com o próprio livro: rasgaram. Arrancaram do mundo três capítulos da história dele, dobraram e guardaram fora da folha.",
         "O capítulo em que o Selo foi forjado. O capítulo em que ele secou um mar com uma frase. O capítulo em que ele construiu um céu de vidro para vigiar todo mundo.\n\nSem os três, a história dele não fecha. O rei ficou parado no meio de uma palavra.\n\nAs portas ficaram nas ruínas do reino, trancadas. As chaves também. Os mestres não eram bons em esconder coisas."),
      t("A Caldeira e Morvane", "O primeiro capítulo rasgado", 100, "i:escoria_viva",
         "O Selo foi forjado numa fornalha do tamanho de uma torre. Os ferreiros a chamavam de Morvane, e davam bom-dia para ela.\n\nQuando o rei derramou verdete no fogo, a fornalha entendeu a frase escrita nos anéis. \"Seja como eu digo.\" Ela nunca tinha dito nada na vida. Achou que estava na hora.\n\nLevantou-se.",
         "Quando o capítulo foi rasgado, os ferreiros já tinham ido embora. Morvane ficou. Passou novecentos anos alimentando o próprio fogo com pedaços do lugar, esperando alguém trazer metal.\n\nVocê levou metal. Só não do jeito que ela queria.\n\nO malho que ela carregava era do primeiro ferreiro. Ela guardou."),
      t("O Fundo e Nácar", "O segundo capítulo rasgado", 101, "i:nacar_negro",
         "Havia um mar entre o rei e um reino que não concordava com ele. O rei escreveu: \"não há mar aqui\".\n\nE não houve.\n\nOs peixes não leram o decreto. Continuaram nadando uns dias, por costume, no ar. Quase todos pararam. Nácar não parou. Era velha demais para mudar de ideia.",
         "Ela nada até hoje naquele fundo seco, dando voltas em navios que afundaram sem água.\n\nQuem morreu de sede ali deixou lanternas. Elas aprenderam a boiar vendo Nácar passar.\n\nA fisga nas costelas dela tem uma inscrição de pescador: \"devolvo quando ela cansar\"."),
      t("O Zênite e Serafel", "O terceiro capítulo rasgado", 102, "i:vidro_zenite",
         "O rei queria ver tudo. Mandou erguer um céu de vidro, e no vidro mais alto pediram o retrato de um anjo que vigiasse por ele.\n\nA vidraceira que fez Serafel era boa demais. O anjo abriu os olhos no vitral e viu tudo mesmo: a filha com o rosto trocado, a aldeia riscada, o mar que faltava.\n\nEle era só vidro. Fez a única coisa que vidro sabe fazer.",
         "Quebrou.\n\nOs mestres juntaram os cacos e pediram que ele guardasse o último capítulo. Ele aceitou, mas nunca mais se montou do mesmo jeito. Ainda olha para todo mundo procurando o rei.\n\nO arco é feito das peças que sobraram. Sempre sobra peça."),
      t("A página de Nulo", "Há trezentos anos", 10, "",
         "Seiscentos anos depois, um arquimago chamado Nulo achou os papéis do rei. Leu tudo e concluiu que o problema não era o rei. Era a magia.\n\nEle decidiu apagá-la inteira, para que ninguém pudesse repetir aquilo. Tinha um diário. Escrevia nele toda noite e fazia piadas ruins nos cantos das páginas.\n\nO diário era eu.",
         "Alguém gostou da ideia e achou a execução fraca. Apagou Nulo no meio de uma frase e ficou com o serviço.\n\nEu caí atrás de uma estante. Fiquei trezentos anos ali. Deu para melhorar as piadas. Um pouco."),
      t("O Revisor", "Desde então", 12, "",
         "Ninguém sabe se o Revisor nasceu ou se foi um erro que aprendeu a corrigir os outros.\n\nEle odiava coisa torta. Árvores, piadas, gente. Riscava com cuidado e mandava o Escriba arquivar uma cópia, porque até ele sentia, no fundo, que aquilo era um crime.",
         "Uma coisa a gente só entendeu depois que ele caiu.\n\nA borracha dele não ficava parada quando ninguém olhava. Ele a mantinha apoiada numa linha só, todas as noites, com força. A linha dizia: \"Azinhavre\".\n\nEle não era bom. Mas segurava uma porta."),
      t("A armadura vazia", "Agora", 103, "i:selo",
         "Quando os três fragmentos voltaram a se encostar, a frase do rei terminou.\n\nNão tinha ninguém dentro da armadura. Azinhavre riscou tanta coisa em volta de si que um dia riscou a si mesmo, e nem percebeu. Sobrou o verdete, que não seca, repetindo uma ordem que ninguém mais dava.\n\nVocê o venceu em pé, no trono dele. É mais do que os dez mestres conseguiram.",
         "Agora o Selo é seu.\n\nEle vai obedecer. Vai voltar para você se cair, atravessar o mundo se precisar. Só uma mão desenhando no ar consegue tirá-lo, porque foi assim que os mestres deixaram: a saída tinha que ser uma escolha.\n\nSe um dia você começar uma frase com \"só mais uma correção\", desenhe o laço. Eu te lembro."),
      t("Página em branco", "Depois", 18, "i:spell_tome",
         "Eu tinha 412 páginas. Perdi uma, ganhei estas.\n\nNão sei quem segura a pena agora. Acho que ninguém. Acho que a folha aprendeu a se escrever sozinha, com letra torta, e que é por isso que ainda não acabou.\n\nTem espaço aqui embaixo. É seu.")
   );

   /** Aberta para quem esta neste capitulo e venceu estes chefes? */
   public static boolean open(Tale t, int chapter, int titans) {
      return t.need == 0 || (t.need >= 100 ? (titans >> t.need - 100 & 1) == 1 : chapter >= t.need);
   }

   public static String locked(Tale t) {
      return t.need >= 100 ? "Vença " + new String[]{"Morvane, na Caldeira", "Nácar, no Fundo", "Serafel, no Zênite", "o Rei, no trono dele"}[t.need - 100] : "Chegue ao capítulo " + t.need + " da história";
   }
}
