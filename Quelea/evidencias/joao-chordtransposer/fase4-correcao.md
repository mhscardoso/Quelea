# Correção e refatoração do ChordTransposer e do ChordLineTransposer (João)

Classes:
- `Quelea/src/main/java/org/quelea/data/chord/ChordTransposer.java`
- `Quelea/src/main/java/org/quelea/data/chord/ChordLineTransposer.java`

A API pública foi mantida: `new ChordTransposer(String)`, `transpose(int, String)`, `new ChordLineTransposer(String)` e `transpose(int, String)`. Elas são usadas por `TransposeDialog` e `BasicSongPanel`.

## 1. Correções (um commit por causa-raiz)

| Commit | Defeitos | Causa-raiz | Correção |
|---|---|---|---|
| `fix(ChordTransposer): lê H como B e mantém nota desconhecida` | D-1 (`H`), D-9 (`X`) | `indexOf` = −1 usado como índice | `H` lido como `B`; nota não reconhecida (acorde ou baixo) volta inalterada |
| `fix(ChordTransposer): normaliza os acidentes ♭, ♯ e B maiúsculo` | D-2 (`♭`), D-3 (`♯`), D-7 (`CB`) | acidente não normalizado antes da tabela de enarmônicos | `b`, `B` e `♭` viram `b`; `#` e `♯` viram `#` |
| `fix(ChordTransposer): trata barra sem acorde ou sem baixo` | D-4 (`C/`), D-5 (`/`), D-8 (`/G`) | `split("/")` descarta partes vazias; acorde vazio retornava antes do baixo | `split("/", -1)`; baixo vazio ignorado; baixo transposto mesmo sem acorde principal |
| `fix(ChordTransposer): evita estouro de int nos semitons` | D-6 (`Integer.MAX_VALUE`) | `index + semitones` estoura antes do módulo | `Math.floorMod(index + semitones % 12, 12)` |
| `fix(ChordLineTransposer): reconhece ♭/♯ e preserva parênteses` | D-10, issue #3 | a linha era separada em duas listas independentes (tokens por `\s+`, separadores por `[A-Za-z0-9#/]+`), que desalinhavam com `(`, `)`, `-`, `x2`, `♭` e `♯` | um único `Matcher` com `[A-Za-z0-9#/♭♯]+` substitui só os tokens de acorde; parênteses, hífens, espaços e `x2` ficam onde estavam |

Na correção do `ChordLineTransposer`, a remoção do `//chords` e a indentação continuam iguais (casos P5 e M4). O caso M1 do teste com Mockito passou a esperar 2 `ChordTransposer` criados em vez de 3: o terceiro vinha do token vazio que o `split("\\s+")` criava no início da linha, e que deixou de existir.

## 2. Refatoração (manutenibilidade)

Commit `refactor(ChordTransposer): remove duplicação e código morto`:

- O cálculo de índice duplicado em `transpose` (acorde e baixo, a duplicação de 6,6% apontada pelo SonarQube) foi extraído para `transposeNote(String, int)`.
- A double-brace initialization (`new ArrayList<>() {{ addAll(...) }}`, que cria uma subclasse anônima) foi trocada por `List.of(...)`, que é imutável.
- Os `switch` de `sanitise`, `toSharp` e `toFlat` viraram tabelas `Map.of` (`NATURALISED`, `SHARP_OF`, `FLAT_OF`), e os `sharpKeys` viraram uma lista constante (`SHARP_KEYS`).
- Código morto removido:
  - `chord == null` em `sanitise`;
  - os casos inalcançáveis de `toSharp` (`Db`, `Fb`, `Gb`, `Cb`) e de `toFlat` (`D#`, `E#`, `G#`, `A#`, `B#`). Os mapas só têm o que `TRANSPOSE_STEPS` consegue produzir;
  - em `toSharpFlat`, as duas condições redundantes e o `else` com `AssertionError` foram trocados por `if (sharp == isSharpKey(chord)) return chord;` seguido de uma única conversão.
- Os campos de `ChordTail` agora são `final`, e os métodos auxiliares sem estado agora são `static`.

## 3. Resultados

| Medida | Primeira execução (código original) | Depois das correções |
|---|---|---|
| Testes `org.quelea.data.chord.*` | 70 casos: 57 aprovados, 13 reprovados | **73/73 aprovados** (+ caso 62, P5 e P6) |
| Testes `org.quelea.data.*` | 89 casos: 76 aprovados, 13 reprovados | **92/92 aprovados** |
| Integração `org.quelea.data.chord.*` | 6 casos: 4 aprovados, 2 reprovados | **6/6 aprovados** |
| Arestas JaCoCo do `ChordTransposer` | 63/76 (82,9%), sendo 13 inalcançáveis | **37/37 (100%)** |
| Instruções / linhas do `ChordTransposer` | 405/430 / 98/108 | **320/320 / 61/61 (100%)** |
| Arestas JaCoCo do `ChordLineTransposer` | 12/14 | **6/6 (100%)** |

O total de arestas do `ChordTransposer` caiu de 76 para 37. As 13 arestas inalcançáveis foram eliminadas, e os `switch` de `toSharp`, `toFlat` e `sanitise` foram trocados por consultas a mapas, que não geram arestas. O caso 62 (`C/X` +2 vale `D/X`) foi criado porque a correção de D-9 introduziu o caminho "baixo não reconhecido", que nenhum caso anterior exercitava.

Executar:

```bash
bash dev.sh test --tests 'org.quelea.data.*'   # o JaCoCo roda em seguida (finalizedBy)
```

Relatórios HTML:
- `unitarios-fase4/index.html` (JUnit, pacote `org.quelea.data.chord`);
- `jacoco-fase4/org.quelea.data.chord/index.html` (JaCoCo).
