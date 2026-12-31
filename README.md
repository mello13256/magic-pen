# Glyph Magic 5.0

Mod de magia para Minecraft 1.20.1 (Forge 47.2+). Você risca o ar com a mira e a magia sai.

Criado por Meln.

## Como joga

| Tecla | O que faz |
|---|---|
| **V** | Desenhar. Segure, risque com o botão esquerdo mexendo a mira e solte para conjurar. Ou toque para começar e toque de novo para conjurar |
| **Botão direito** (desenhando) | Guarda a magia numa esfera no inventário |
| **Z** | Apaga os riscos |
| **G** | Desfaz a magia que você está olhando. Segurar: desfaz todas |
| **K** | Abre o tomo, com o **Guia** de tudo: crafts, minérios, criaturas e lugares |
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

Refeito do zero, em doze capítulos: rasgos para fechar, uma aldeia para defender, uma cripta com enigma, três guardiões à sua escolha, a Margem, uma decisão que muda as últimas lutas e dois chefes novos. Contratos do Tomé dão tarefas rápidas com prêmio, com ou sem história.

## O que mais tem

- **Relíquias**: cada guardião deixa uma. Até três ligadas ao mesmo tempo.
- **Tomo 3D**, **oficina** para criar magias com blocos, **portal** de qualquer distância.
- Mana, reações entre elementos e medidor de estilo que devolve mana.

Ajustes em `config/glyphmagic.toml`: dano, mana, quebrar blocos, PvP, item quebrar na gravação e rasgos noturnos.

## Para mexer no código

- `magic/Basics.java`, `Fusions.java` e `Novas.java`: o que cada magia faz
- `resources/glyphmagic/magias.txt`: nomes, textos e receitas das 285
- `world/Engrave.java`: chances e efeitos da gravação
- `story/`: capítulos, cercos, chefes e criaturas
- `client/Fxs.java` e `shaders/core/magia.fsh`: a aparência
- `ferramentas/estruturas.py` e depois `ferramentas/recursos.py`: geram estruturas, texturas, receitas e a dimensão
- `dev/`: testes automáticos que rodam no GitHub (não vão para o .jar)

Licença MIT.
