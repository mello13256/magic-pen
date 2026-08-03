# Glyph Magic (nome provisório)

Mod Forge 1.20.1 (MDK, Minecraft Forge 47.2.0). Protótipo funcional do fluxo completo:
desenhar gesto 2D → reconhecer → virar item → lançar → manifestar no ar por 1s → efeito real.

## Estrutura

```
recognizer/
  GlyphRecognizer.java   -> algoritmo $1 Unistroke (puro Java, sem libs externas)
  GlyphRegistry.java     -> onde cadastrar novos glifos (templates)

client/
  DrawingScreen.java     -> tela de desenho 2D (GUI), roda o recognizer ao soltar o mouse

network/
  GlyphNetwork.java, RequestGlyphItemPacket.java
                          -> client avisa o server que reconheceu um glifo, server cria o item

item/
  ArcaneInkwellItem.java -> item que abre a DrawingScreen
  GlyphItem.java          -> o "Ponto Vermelho": item genérico movido a NBT (GlyphId + SpeedFactor),
                             lança o projétil ao usar, desaparece se dropado

entity/
  GlyphProjectileEntity.java    -> voa 1-2 blocos, depois chama GlyphEffects
  GlyphManifestationEntity.java -> reconstrói o desenho como partículas no ar por 20 ticks (1s)
  GlyphEffects.java             -> dispatcher: decide qual efeito real cada glifo dispara
  BarrierEntity.java            -> efeito do glifo Círculo: parede/plataforma sólida física

registry/
  ModItems.java, ModEntities.java, ModEventHandlers.java
```

## Fluxo ponta a ponta

1. Usa o **Tinteiro Arcano** → abre `DrawingScreen` (só client)
2. Desenha com o mouse → ao soltar, `GlyphRecognizer` compara com os templates de `GlyphRegistry`
3. Se reconheceu, calcula `speedFactor` (rápido = mais denso de pontos por distância = maior fator)
   e manda `RequestGlyphItemPacket` pro servidor
4. Servidor valida o `glyphId` e dá o item **Ponto Vermelho** (`GlyphItem`) com a NBT do glifo
5. Botão direito no item → lança `GlyphProjectileEntity` na direção da mira
6. Projétil voa ~6 ticks (curta distância) → dispara `GlyphManifestationEntity`
7. Manifestação mostra um anel de partículas crescendo por 1s (`easeOutBack`) no plano perpendicular
   à direção do lançamento → ao expirar, chama `GlyphEffects.triggerRealEffect`
8. Pro Círculo: spawna `BarrierEntity` — sólida via `canBeCollidedWith()` (mesmo truque de
   boats/shulkers), orientação vertical (parede) ou horizontal (plataforma) dependendo se foi
   conjurada olhando pra baixo. HP e duração escalam com `speedFactor`.

## O que falta pra rodar de verdade

- **Não compilei/testei** — o sandbox aqui não tem acesso ao Maven da Forge
  (`maven.minecraftforge.net` não está liberado na rede). O código segue a API 1.20.1 correta
  pelo que eu conheço dela, mas revisa erros de compilação ao abrir no teu ambiente (CachyOS
  com IntelliJ/VSCode + ForgeGradle vai te dar erros específicos se algo mudou).
- **Modelo 3D**: quando você fizer o modelo, ele entra como:
  - Textura do item `glyph_shard` (troca o placeholder em
    `src/main/resources/assets/glyphmagic/textures/item/glyph_shard.png`), ou
  - Se quiser modelo 3D de verdade (não só textura 2D flat), troca o `models/item/glyph_shard.json`
    de `"parent": "item/generated"` pra um model customizado (Blockbench exporta pra Forge/1.20
    direto em JSON compatível)
- **Próximos glifos**: adiciona um `addTemplate` em `GlyphRegistry`, um `case` novo em
  `GlyphEffects.triggerRealEffect`, e a classe de entidade/efeito correspondente
- **Balanceamento real**: os números (`BASE_HEALTH`, `MAX_FLIGHT_TICKS`, `DEFAULT_THRESHOLD` do
  recognizer) são chutes de protótipo — o threshold de reconhecimento principalmente vai
  precisar de ajuste manual jogando e testando quão "torto" um círculo pode ficar antes de falhar

## Como abrir

1. Instala JDK 17 (se ainda não tiver: `sudo pacman -S jdk17-openjdk` no CachyOS)
2. Importa a pasta como projeto Gradle no IntelliJ (File → Open → seleciona `glyphmagic/`)
3. Deixa o Gradle baixar as dependências da Forge (primeira vez demora, baixa o MDK inteiro)
4. Roda a run configuration `runClient` que o ForgeGradle gera automaticamente
