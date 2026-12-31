# Glyph Magic 6.0

Mod de magia para Minecraft 1.20.1 (Forge 47.2+). Você risca o ar com a mira e a magia sai.

Criado por Meln.

## Como joga

| Tecla | O que faz |
|---|---|
| **V** | Desenhar. Segure, risque com o botão esquerdo mexendo a mira e solte para conjurar. Ou toque para começar e toque de novo para conjurar |
| **Botão direito** (desenhando) | Guarda a magia numa esfera no inventário |
| **Z** | Apaga os riscos |
| **G** | Desfaz a magia que você está olhando. Segurar: desfaz todas |
| **K** | Abre o **Grimório Velino**, com o **Guia** de tudo: crafts, minérios, criaturas e lugares |
| **Agachar + botão direito** | Solta a magia gravada no item que você segura |

Dez runas, um risco cada, **todas suas desde o começo**: Fogo (triângulo), Gelo (ponta), Raio (zigue-zague), Vento (risco reto), Terra (quadrado), Luz (círculo), Sombra (caracol), Arcano (oito deitado), Metal (U, um ímã) e Sangue (estrela).

- Repetir a mesma runa **evolui** a magia: Bola de Fogo, Dragão de Fogo, Sol.
- Runas diferentes **se fundem**: Sombra + Arcano = Buraco Negro.
- Até três por magia, em qualquer ordem: **285 magias**.

## Gravar feitiços em itens

1. Mine **Runita** (minério azul, no subsolo do mundo normal) e faça a **Mesa de Gravação**.
2. Ponha o item (arma, ferramenta, arco, armadura), uma **esfera** com a magia e o **material**.
3. Acerte as teclas que aparecem, entre W A S D F E R T G Q. Espaço sela.

Cada tecla certa deixa a gravura mais forte e aumenta a chance de falhar ou de **quebrar o item**. Item e material melhores seguram mais. Três erros encerram a tentativa. O **Lacre** impede que o item quebre.

Materiais, do pior ao melhor: ametista, pó de Runita, Runita, fragmento instável, fragmento de eco, Estelita, Nulita.

## A Margem

Dimensão nova: ilhas de papel sobre um mar de tinta, com quatro biomas, quatro criaturas e seis estruturas. Entre com a **Pena da Margem** (pena, pérola do End, 2 ametistas, 2 Runitas). Usada lá dentro, ela traz você de volta.

Lá ficam a **Estelita** e a **Nulita**, com ferramentas e armaduras próprias.

## Modo História

Refeito do zero, em doze capítulos: rasgos para fechar, uma aldeia para defender, uma cripta com enigma, três guardiões à sua escolha, a Margem, uma decisão que muda as últimas lutas e dois chefes novos. Contratos do Velino dão tarefas rápidas com prêmio, com ou sem história.

Depois do Revisor a história continua por mais cinco capítulos: três selos e um rei que não se lembra de quem era. No Grimório, a aba **Crônicas** guarda doze textos com a história do mundo, que vão se abrindo conforme você joga.

## Masmorras

Cinco construções gigantes, com andares, baús e guardas: **fortaleza** e **castelo** no chão, **galeão** no mar, **nau voadora** e **catedral** numa ilha no céu. A **Carta das Masmorras** aponta a mais próxima. Só nascem em terreno que ninguém visitou ainda.

## Os três selos

Fortaleza, galeão e nau escondem uma porta e a chave dela. Cada porta leva a uma dimensão com uma arena e um chefe:

| Selo | Chefe | Deixa |
|---|---|---|
| Caldeira | Morvane, a Fornalha que Anda | Malho do Primeiro Ferreiro |
| Fundo | Nácar, a Maré sem Mar | Fisga do Mar que Falta |
| Zênite | Serafel, o Vitral Partido | Arco de Serafel |

A **Ampulheta da Última Hora** fica no altar da catedral. Os quatro itens deixam palavras no inimigo; juntas, elas explodem. Com os três fragmentos, o trono do castelo acorda o **Rei Azinhavre**, que deixa o amuleto.

## O Selo de Verdete

Um amuleto que veste uma armadura inteira: magias 40% mais fortes, 35% mais mana, mais vida e defesa. As magias ficam verdes. Ele é amaldiçoado: se cair, volta voando, e só passa a ser de outra pessoa se ela o pegar. A armadura só sai com uma runa desenhada no ar: a **Coroa** tira ou põe o elmo e o **Laço** tira tudo. O desenho das duas está no Guia.

## O que mais tem

- **Relíquias**: cada guardião deixa uma. Até três ligadas ao mesmo tempo.
- **Grimório 3D**, **oficina** para criar magias com blocos, **portal** de qualquer distância.
- Mana, reações entre elementos e medidor de estilo que devolve mana.

Funciona junto do **VulkanMod** (port de Forge 0.8 para 1.20.1).

Ajustes em `config/glyphmagic.toml`: dano, mana, quebrar blocos, PvP, item quebrar na gravação e rasgos noturnos.

## Para mexer no código

- `magic/Basics.java`, `Fusions.java` e `Novas.java`: o que cada magia faz
- `resources/glyphmagic/magias.txt`: nomes, textos e receitas das 285
- `world/Engrave.java`: chances e efeitos da gravação
- `story/`: capítulos, cercos, chefes e criaturas
- `client/Fxs.java` e `ferramentas/shaders/`: a aparência (depois de mexer no shader, rode `ferramentas/shaders.py`)
- `ferramentas/estruturas.py` e depois `ferramentas/recursos.py`: geram estruturas, texturas, receitas e a dimensão; `recursos6.py` e `masmorras.py grava` fazem o mesmo para a 6.0, nessa ordem
- `dev/`: testes automáticos que rodam no GitHub (não vão para o .jar)

Licença MIT.
