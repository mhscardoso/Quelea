# Teste de integração da transposição (João)

Arquivo: `Quelea/src/integrationTest/java/org/quelea/data/chord/TesteIntegracaoChordTransposer.java`
Executar: `bash dev.sh integrationTest --tests 'org.quelea.data.chord.*'`

Os componentes integrados são reais, **sem dublês**:
- `LineTypeChecker`, que classifica cada linha como título, cifra ou letra;
- `ChordLineTransposer`, que quebra a linha em cifras e preserva os espaços;
- `ChordTransposer`, que transpõe cada cifra;
- `SongDisplayable`, o modelo da música, com seções, letra e cifras.

O fluxo reproduz o laço de `BasicSongPanel.transposeSong`. A versão pela janela real é coberta pelo E2E (`fase7-e2e.md`). A música usada é "Amazing Grace" (domínio público), com 2 estrofes, títulos de seção e linhas de cifra e de letra intercaladas.

| Caso | Verificação | Primeira execução | Depois das correções |
|---|---|---|---|
| I1 | G → A: só as 4 linhas de cifra mudam; letra, títulos e linha em branco ficam idênticos, e o número de linhas é preservado | aprovado | aprovado |
| I2 | G → A: cada cifra continua na mesma coluna, sobre a mesma sílaba, quando a cifra transposta tem o mesmo tamanho | aprovado | aprovado |
| I3 | C → Eb (tom bemol): `Eb Cm Ab Bb G/B`, sem `#`. C → E (tom sustenido): `E C#m A B G#/C`, sem bemóis | aprovado | aprovado |
| I4 | A linha `H    B♭    E♯m`, aceita pelo `LineTypeChecker`, vira `C#    C    Gm` | **reprovado**: `Bb    C#♭♭    F#♯m♯` | aprovado |
| I5 | `SongDisplayable` recarregado com a letra transposta mantém as 2 seções, os títulos e a letra sem cifras | aprovado | aprovado |
| I6 | A linha `   ( Am   E   F )   x2` (issue #3), em Cm, vira `   ( Cm   G   Ab )   x2` | **reprovado**: `   ( B   Cm   G )   AbBB2` | aprovado |

## Defeitos encontrados na integração

| Defeito | Caso | Entrada | Esperado | Obtido | Oráculo | Causa-raiz | Correção |
|---|---|---|---|---|---|---|---|
| D-10 | I4 | linha `H    B♭    E♯m` +2 | `C#    C    Gm` | `Bb    C#♭♭    F#♯m♯` (com D-1..D-3 ainda abertos); `C#    C♭    Gm♯` só com o `ChordTransposer` corrigido | O2 (o `LineTypeChecker` aceita ♭/♯) | a regex dos separadores (`[A-Za-z0-9#/]+`) não incluía `♭`/`♯`, que vazavam para o "espaço" seguinte | `fix(ChordLineTransposer)`: tokens casados com `[A-Za-z0-9#/♭♯]+` |
| #3 | I6 | linha `   ( Am   E   F )   x2` +3 em Cm | `   ( Cm   G   Ab )   x2` | `   ( B   Cm   G )   AbBB2` | O2 (o `LineTypeChecker` ignora parênteses e `x2`) | as listas de tokens (`split("\\s+")`) e de separadores desalinham com `(`, `)` e `x2` | `fix(ChordLineTransposer)`: um único `Matcher` substitui só os acordes |

Os dois defeitos só aparecem com o `ChordTransposer` real: o `ChordLineTransposerTest` usa um dublê do transpositor. Por isso, a #3 também ganhou testes unitários com o transpositor real (`ChordLineTransposerParentesesTest`, P1–P6).

Resultado final: **6/6 aprovados**. Relatório HTML: `integracao-fase6/index.html` (o da primeira execução fica em `primeira-execucao/integracao/index.html`).

Comportamento registrado: o `ChordLineTransposer` preserva os **espaços** entre as cifras. Quando uma cifra muda de tamanho (`Em` → `F#m`), as cifras à direita andam uma coluna. O alinhamento só é garantido quando os tamanhos se mantêm (I2).
