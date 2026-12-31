package com.avisnetwork.glyphmagic.core;

import java.util.List;

/**
 * O guia do tomo: so texto e nomes, para o servidor de testes tambem poder conferir.
 * O campo art diz o que desenhar em cima do texto: "r:" receitas (alternando), "m:" criatura, "i:" fila de itens,
 * "t:" teclas da gravacao, "o:" runas contrarias.
 */
public final class Guide {
   public record Page(String title, String art, String text) {
   }

   public record Topic(String name, String icon, List<Page> pages) {
   }

   public static final int RUNITA = 3, TABLE = 4, ENGRAVE = 5, QUILL = 7, ESTELITA = 10, NULITA = 11;

   private Guide() {
   }

   private static Page p(String title, String art, String text) {
      return new Page(title, art, text);
   }

   private static Topic t(String name, String icon, Page... l) {
      return new Topic(name, icon, List.of(l));
   }

   private static String gear(String g) {
      return "r:" + g + "_espada," + g + "_picareta," + g + "_machado," + g + "_pa," + g + "_enxada," + g + "_capacete," + g + "_peitoral," + g + "_calca," + g + "_bota";
   }

   public static final List<Topic> ALL = List.of(
      t("Por onde ir", "spell_tome",
         p("O caminho", "", "1. Treine as dez runas e teste misturas.\n\n2. Com picareta de ferro, desça atrás de Runita.\n\n3. Faça a Mesa de Gravação e prenda um feitiço na sua arma.\n\n4. Vença guardiões nos santuários e junte relíquias.\n\n5. Faça a Pena da Margem e atravesse.\n\n6. Traga Estelita e Nulita de lá.\n\nA história passa por tudo isso e aponta o caminho."),
         p("O tomo", "r:spell_tome", "Perdeu o livro? Faça outro.\n\nA tecla do tomo abre estas páginas mesmo sem ele no inventário.")),
      t("Mana", "frasco_tinta",
         p("De onde vem", "", "Você começa com 120 de mana, e ela volta sozinha.\n\nVariar as magias sobe o medidor de estilo, e estilo devolve mana mais rápido.\n\nCapítulos da história, armaduras de Runita, Estelita e Nulita e a Relíquia Arcana aumentam o máximo.\n\nLança de Sangue e Pacto de Sangue não gastam mana: cobram corações."),
         p("Frasco de Tinta", "r:frasco_tinta,frasco_tinta_baga", "Beba para recuperar 60 de mana na hora.\n\nO saco de tinta pode ser trocado por bagas brilhantes.")),
      t("Esferas", "magic_orb",
         p("Magia guardada", "i:magic_orb", "Desenhou e ainda não soltou? O botão direito guarda a magia numa esfera.\n\nUsar a esfera solta a magia na hora, sem desenhar e sem gastar mana.\n\nBaús, contratos e guardiões também dão esferas prontas.\n\nÉ a esfera que vai na Mesa de Gravação: guarde as melhores.")),
      t("Runita", "runita",
         p("Onde achar", "i:runita_minerio,runita_minerio_ardosia", "Minério azul que brilha no escuro, no subsolo do mundo normal. Tem mais perto da altura 0.\n\nPrecisa de picareta de ferro ou melhor.\n\nSó nasce em terreno que ninguém tinha visitado antes da versão 5. Se o seu mundo é antigo, ande até um lugar novo.\n\nA Margem também tem."),
         p("Pó e bloco", "r:po_runita,runita_do_po,runita_bloco,runita_do_bloco,lampada_runica", "Uma Runita vira três pós, mas são precisos quatro pós para voltar.\n\nO pó faz Frasco de Tinta e Lâmpada Rúnica.")),
      t("Mesa de Gravar", "mesa_gravacao",
         p("Como fazer", "r:mesa_gravacao_simples,mesa_gravacao", "São duas receitas para a mesma mesa. A mais barata usa bancada, pedra lisa e uma obsidiana só. A outra troca isso por ametista e mais obsidiana.\n\nTem uma pronta em cada ferraria abandonada."),
         p("Os quatro espaços", "i:runita_espada,magic_orb,estelita_lingote,lacre", "1. Item: arma, ferramenta, arco, armadura ou escudo.\n\n2. Esfera com a magia.\n\n3. Material: um para magia de uma runa, dois para duas, três para três.\n\n4. Lacre, se quiser proteger o item.")),
      t("Como gravar", "lacre",
         p("O minigame", "t:", "Aperte as teclas que aparecem no círculo, uma por vez, antes de o tempo acabar.\n\nCada acerto deixa a gravura mais forte. A partir de três, espaço sela quando você quiser.\n\nTrês erros selam sozinhos, do jeito que estiver. O máximo é 30 teclas."),
         p("As chances", "", "Verde: o feitiço pega.\nAmarelo: falha, e o item fica inteiro.\nVermelho: o item quebra.\n\nMais teclas, mais erros e magias de duas ou três runas aumentam o risco.\n\nItem melhor e material melhor diminuem.\n\nA esfera e o material se gastam em qualquer resultado. Fechar a mesa no meio conta como tentativa."),
         p("Materiais", "i:minecraft:amethyst_shard,po_runita,runita,fragmento_instavel,minecraft:echo_shard,estelita_lingote,nulita_lingote", "Do pior para o melhor, da esquerda para a direita.\n\nO Fragmento Instável sobra de item quebrado. Ele dá 3 de força de graça, mas a chance de quebrar sobe bastante."),
         p("Lacre", "r:lacre,lacre_barro", "Com ele na mesa, o item não quebra: no máximo falha.\n\nSó se gasta quando o item ia mesmo quebrar.")),
      t("Itens gravados", "runita_espada",
         p("Armas e ferramentas", "i:runita_espada,runita_machado,runita_picareta", "A magia dispara no golpe, com um descanso entre uma vez e outra.\n\nAgachar + botão direito solta a magia na mira, por 60% da mana.\n\nMagias de movimento e controle, como o Portal, só saem agachando."),
         p("Arcos", "i:minecraft:bow,minecraft:crossbow,minecraft:trident", "A magia acontece onde a flecha ou o tridente acertar."),
         p("Armaduras e escudo", "i:runita_capacete,runita_peitoral,runita_calca,runita_bota,minecraft:shield", "A magia dispara em quem te bater. Uma peça responde por golpe, e as outras ficam para os próximos.\n\nVale misturar: escudo de Luz, peitoral de Gelo, bota de Raio.")),
      t("Pena da Margem", "pena_margem",
         p("Como fazer", "r:pena_margem", "Uma pena, uma pérola do End, duas ametistas e duas Runitas.\n\nBotão direito abre um portal na sua frente: atravesse.\n\nUsada lá dentro, ela abre o caminho de volta para onde você estava. Dura 48 usos.")),
      t("A Margem", "relva_tinta",
         p("O lugar", "i:folhelho,relva_rascunho,relva_tinta,tinta_seca", "Ilhas de papel sobre um mar de tinta, sempre no fim da tarde. É para lá que vai o que foi apagado.\n\nCair na tinta não mata: ela é água escura.\n\nLeve comida, blocos para fazer pontes e a Pena para voltar."),
         p("Os biomas", "", "Campos de Rascunho: claros e abertos, com pilhas de papel. Bom lugar para começar.\n\nFloresta de Tinta: árvores roxas e muita Traça.\n\nErmo Apagado: quase branco, cheio de Borrões e Copistas. É onde tem mais Nulita.\n\nMar de Tinta: pedras no meio da tinta e grupos de Borrões.")),
      t("Criaturas", "ovo_borrao",
         p("Borrão", "m:borrao", "Encosta em você e te deixa lento e no escuro. Quando morre, vira dois menores.\n\nMagia de área resolve os três de uma vez.\n\nPode deixar saco de tinta e pó de Runita."),
         p("Traça", "m:traca", "Voa em zigue-zague e come a sua mana para se curar. Tem pouca vida.\n\nPode deixar linha, papel e pó de Runita."),
         p("Copista", "m:copista", "Repete em você a última magia que você fez. Solte uma fraca antes de brigar.\n\nQuando apanha, às vezes vira a página e aparece em outro lugar.\n\nPode deixar Runita, Estelita, livro e Lacre."),
         p("Dobradura", "m:dobradura", "Um tsuru de papel. Não faz mal a ninguém.\n\nDeixa papel, se você tiver coragem.")),
      t("Estelita", "estelita_lingote",
         p("Onde achar", "i:estelita_minerio", "Só na Margem, dentro das ilhas.\n\nPrecisa de picareta de diamante ou de Runita."),
         p("Lingote", "r:estelita_smelting,estelita_blasting", "Derreta a Estelita Bruta na fornalha. O alto-forno faz o mesmo em metade do tempo.\n\nO lingote é ótimo material para gravar.")),
      t("Nulita", "nulita_lingote",
         p("Onde achar", "i:nulita_minerio", "Só na Margem, em veios pequenos. O Ermo Apagado tem mais.\n\nPrecisa de picareta de diamante ou de Runita, e demora para quebrar.\n\nA Biblioteca do Revisor guarda alguma nos baús."),
         p("Lingote", "r:nulita_lingote", "Quatro fragmentos e quatro lingotes de Estelita, em qualquer ordem.\n\nÉ o melhor material de gravação que existe.")),
      t("Equipamentos", "nulita_peitoral",
         p("De Runita", gear("runita"), "Cada peça vestida dá 6 de mana máxima.\n\nConjunto completo: a mana volta 40% mais rápido."),
         p("De Estelita", gear("estelita"), "Cada peça vestida dá 10 de mana máxima.\n\nConjunto completo: magias custam 20% menos."),
         p("De Nulita", gear("nulita"), "Feito na mesa de ferraria: um Lacre, a peça de Estelita e um lingote de Nulita. A gravura da peça continua nela.\n\nCada peça vestida dá 15 de mana máxima. Conjunto completo: magias 20% mais fortes.")),
      t("Guardiões", "altar",
         p("Como acordar", "i:altar", "Cada runa tem um santuário com um altar. Toque no altar e o guardião aparece.\n\nCada um deixa a relíquia da sua runa.\n\nNa história são só três, e você escolhe quais."),
         p("A redoma", "o:", "No meio da luta ele se fecha numa redoma. Ela só quebra com a runa contrária.\n\nOs pares valem nos dois sentidos.")),
      t("Relíquias", "reliquia_arcano",
         p("Como usar", "i:reliquia_fogo,reliquia_gelo,reliquia_raio,reliquia_vento,reliquia_terra", "Botão direito liga e desliga. Até três ligadas ao mesmo tempo.\n\nLigada, ela também deixa as magias da runa dela 15% mais fortes.\n\nFogo: o fogo não te machuca.\nGelo: quem te bate fica lento.\nRaio: você corre mais.\nVento: pula mais alto e não se machuca caindo.\nTerra: aguenta mais pancada."),
         p("As outras cinco", "i:reliquia_luz,reliquia_sombra,reliquia_arcano,reliquia_metal,reliquia_sangue", "Luz: enxerga no escuro.\nSombra: agachado, você fica invisível.\nArcano: mais 30 de mana máxima.\nMetal: itens caídos voam até você.\nSangue: seus golpes curam.")),
      t("Lugares", "lampada_runica",
         p("No mundo normal", "", "Santuários: um para cada runa.\n\nAldeia apagada: tem a Brasa Viva para defender.\n\nCripta: pedestais com runas. Olhe para cada um e conjure uma magia que tenha a runa dele. Uma fusão acende dois. Eles apagam em 45 segundos.\n\nObservatório: baús lá no alto.\n\nFerraria: Mesa de Gravação pronta e armas já gravadas."),
         p("Na Margem", "", "Farol de cabeça para baixo: tem uma âncora, com guardas.\n\nCela: onde Nulo está preso.\n\nEscritório: o altar do Escriba.\n\nBiblioteca: o altar do Revisor e os melhores baús.\n\nRuína: um arco quebrado com baú.\n\nNinho: Traças sem parar, e um baú no fundo.")),
      t("Invasões", "brasa_viva",
         p("Rasgos", "", "De noite, a céu aberto, o ar pode rasgar perto de você. Vença as ondas e ele fecha e paga.\n\nSó começa depois que você já conjurou doze magias diferentes. Dá para desligar no arquivo de configuração do mod."),
         p("Brasa e âncora", "i:brasa_viva,ancora", "Brasa Viva: toque nela para começar. São quatro ondas, e nenhum inimigo pode ficar encostado nela.\n\nÂncora: tocar chama duas ondas, sempre com Copistas. Vença e ela se quebra.")),
      t("Contratos", "minecraft:paper",
         p("Serviço rápido", "", "Na aba História, com ou sem história começada, o Velino oferece tarefas: conjurar com uma runa, vencer inimigos com magia, gravar um item, fechar um rasgo.\n\nCada um paga de 2 a 4 Runitas e uma esfera.\n\nA cada três, vem um Lacre. A cada cinco, dois diamantes, ou dois lingotes de Estelita depois que você atravessar na história.\n\nNão gostou? Clique em Trocar."))
   );

   /** O assunto que explica um item do mod, ou -1. */
   public static int about(String item) {
      return item.startsWith("runita_minerio") || item.equals("runita") || item.equals("po_runita") ? RUNITA
         : item.startsWith("mesa_") ? TABLE
         : item.equals("lacre") || item.equals("fragmento_instavel") ? ENGRAVE
         : item.equals("pena_margem") ? QUILL
         : item.equals("estelita_bruta") || item.equals("estelita_lingote") ? ESTELITA
         : item.equals("nulita_fragmento") || item.equals("nulita_lingote") ? NULITA
         : item.startsWith("estelita_") || item.startsWith("nulita_") || item.startsWith("runita_") ? 12
         : -1;
   }
}
