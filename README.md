# NAH I'D WIN TOTEM
Mod para Minecraft Java 1.21.1 + Forge 52.1.0 + Java 21. *"You thought you could kill me?"*

> **Estado:** código-fonte completo, **ainda não compilado nem testado no jogo**. Não há JAR neste pacote.

## Gerar o JAR
**No seu computador** (precisa de JDK 21 e internet):

    Windows:      gradlew.bat build
    Linux/macOS:  ./gradlew build

O JAR sai em `build/libs/`. A primeira compilação baixa o Forge e o Minecraft e demora.

**Sem instalar nada:** envie a pasta para um repositório no GitHub (incluindo `.github/`),
abra a aba *Actions*, espere "Compilar mod" e baixe o artefato `nahidwin-jar`.

Para testar em desenvolvimento: `gradlew runClient` (ou `runServer`).

## Instalar
1. Instale o Forge 52.1.0 para Minecraft 1.21.1.
2. Copie o JAR para a pasta `mods/`. Em multiplayer, servidor **e** clientes precisam do mod.

## Como funciona
Quando um Totem da Imortalidade comum salva você, o totem desperta: a tela escurece, a câmera se volta
para ele, os inimigos congelam, os olhos acendem e uma onda de energia se espalha. Ele fica ao seu lado
por 90 s (configurável) atacando sozinho e usando habilidades.

| Habilidade | Efeito | Quando ele escolhe |
|---|---|---|
| Soul Crusher | suspende e arremessa os inimigos | 4 ou mais ameaças |
| Divine Judgment | símbolo e coluna de energia no alvo principal | boss ou alvo único |
| Rupture | onda pelo terreno, blocos flutuantes | 2 ou mais ameaças |
| Eternal Grasp | mãos espectrais prendem e ferem | 3 ou mais, ou você quase morto |
| Wrath of the Fallen | fúria: mais rápido, ataques e recargas acelerados | raiva alta |
| Final Verdict | silêncio, símbolo no céu, ataque simultâneo | boss, 8+ ameaças ou emergência |

**Humores:** CALM, CURIOUS, ANNOYED, ANGRY, FURIOUS, PROTECTIVE. Dano em você aumenta a raiva;
com vida baixa ele se coloca entre você e a ameaça. Cada humor muda cor, partículas, movimento e ritmo.

**Inimigos:** zumbis (golpe sagrado), esqueletos (enfraquece e destrói flechas), creepers (desarma e
arremessa), aranhas (prende), pillagers (marca), endermen (impede teleporte), Wither Skeletons (remove
Wither), mobs hostis de outros mods (classe `Enemy`) e bosses (dano limitado, imunes a controle).
Neutros só viram alvo se atacarem você.

## Comandos
`/nahidwin awaken | rage | calm | attack | final | reset | info`

Exigem cheats/OP nível 2 (exceto `info`); ajuste em `commandPermissionLevel`. Nenhum exige morrer.

## Configuração
`config/nahidwin-common.toml` (regras) e `config/nahidwin-client.toml` (câmera, tela, volume) são
criados na primeira execução. Há exemplos em `config-exemplo/`.

**Blocos:** Rupture só quebra o que está na tag `data/nahidwin/tags/block/breakable.json` (folhas, flores,
grama alta, neve, teias...). Respeita `mobGriefing`, proteção de spawn, modo aventura e mods de claim
que cancelam `BlockEvent.BreakEvent`. Amplie a tag por datapack se quiser mais destruição.

## Roteiro de teste
1. O jogo abre e o log mostra `O totem esta dormindo`, sem erros de `nahidwin`.
2. `/summon zombie` algumas vezes e `/nahidwin awaken`: tela escura, câmera, olhos, onda, título.
3. `/nahidwin attack` várias vezes, depois `rage`, `final`, `info`, `calm`, `reset`.
4. Em Survival, segure um totem e tome dano fatal: o despertar deve acontecer sozinho.
5. `/summon wither` e confira que ele não morre num golpe.
6. Num mundo com cercas, baús e plantas, use Rupture: só plantas devem quebrar.
7. Em servidor dedicado, com dois jogadores: nenhum totem deve ferir o outro jogador ou seus pets.

## Organização
`ai/` decisões e ameaças · `combat/` habilidades e dano · `session/` ciclo de vida · `entity/` ·
`client/` animações e efeitos · `network/` · `config/` · `command/` · `tools/` geradores de texturas e sons.
