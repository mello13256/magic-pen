# Glyph Magic

Mod de Minecraft **Forge 1.20.1**: sua mão se solta, você desenha um glifo no ar e a magia acontece.
São **14 magias** que se combinam em até três por feitiço, num total de **1.288 feitiços**.

Baseado no Drawn Magic (Glyphcast), de ZombieFighter, continuado com permissão do autor.

## Como jogar

| Tecla | O que faz |
|---|---|
| V | solta a mão / cancela |
| Botão esquerdo | desenha |
| R | sela o glifo e começa o próximo (combinar) |
| Botão direito | conjura |
| K | abre o Tomo de Magias |

O primeiro glifo é a **base**. Os outros são **infusões**: mudam como a base age.

## Onde fica cada coisa

- `spell/Spell.java`: a lista das 14 magias (glifo, cor e recarga)
- `magic/Cores.java`: o que cada magia faz como base
- `magic/Infusions.java`: o que cada magia faz dentro de outra
- `magic/Formula.java`: base + infusões, nome, cor e recarga da combinação
- `magic/MagicEngine.java`: recebe os pedidos, cobra a recarga e toca os feitiços ativos
- `client/FxRenderer.java`: efeitos visuais grandes
- `client/TomeScreen.java`: o livro
- `assets/glyphmagic/lang/`: os textos (os três arquivos estão em português; o inglês original do criador está em `ferramentas/textos_em_ingles.json`)

## Testes

- `gradle runServer -Pautoteste=servidor`: confere cada magia contra mobs e conjura as 1.288 combinações
- `gradle runClient -Pautoteste=cliente`: joga sozinho e tira fotos (precisa do mundo criado pelo passo anterior em `run/saves/autoteste`)

O GitHub Actions roda os dois a cada envio.
