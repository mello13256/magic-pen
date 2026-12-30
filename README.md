# Glyph Magic 4.0

Mod de magia para Minecraft 1.20.1 (Forge 47.2+). Você risca o ar com a mira e a magia sai.

Continuação, com permissão, do Drawn Magic (Glyphcast) do ZombieFighter.

## Como joga

| Tecla | O que faz |
|---|---|
| **V** | Desenhar. Segure, risque com o botão esquerdo mexendo a mira e solte para conjurar. Ou toque para começar e toque de novo para conjurar |
| **Botão direito** (desenhando) | Guarda a magia numa esfera no inventário |
| **Z** | Apaga os riscos |
| **G** | Desfaz a magia que você está olhando. Segurar: desfaz todas |
| **K** | Abre o tomo |

Oito runas simples, um risco cada: Fogo (triângulo), Gelo (ponta), Raio (zigue-zague), Vento (risco reto), Terra (quadrado), Luz (círculo), Sombra (caracol) e Arcano (oito deitado).

- Repetir a mesma runa **evolui** a magia: Bola de Fogo, Dragão de Fogo, Sol.
- Runas diferentes **se fundem**: Sombra + Arcano = Buraco Negro.
- Até três por magia, em qualquer ordem: **164 magias**.
- No laço telecinético: roda do mouse puxa e afasta, botão esquerdo arremessa, V solta.

## O que mais tem

- **Tomo 3D** com guia, runas, mesa de mistura, lista das 164 e história. Dá para trocar o desenho de qualquer runa e dar um desenho próprio a qualquer magia.
- **Oficina**: crie magias encaixando blocos. A força só diminui ou volta ao normal; o resto é livre.
- **Portal** de qualquer distância e dimensão, com vista do outro lado. Fica aberto até você fechar.
- **Modo História** (opcional): oito santuários, oito guardiões, Nulo e um livro que fala.
- **Estruturas** no mundo: santuários, torres e a cidadela.
- Mana, reações entre elementos e medidor de estilo que devolve mana.

Ajustes (dano, mana, quebrar blocos, PvP) em `config/glyphmagic.toml`.

## Para mexer no código

- `magic/Basics.java` e `magic/Fusions.java`: o que cada magia faz
- `resources/glyphmagic/magias.txt`: nomes, textos e receitas das 164
- `client/Fxs.java` e `shaders/core/magia.fsh`: a aparência
- `ferramentas/estruturas.py`: desenha as estruturas e gera os arquivos
- `dev/`: testes automáticos que rodam no GitHub (não vão para o .jar)

Licença MIT.
