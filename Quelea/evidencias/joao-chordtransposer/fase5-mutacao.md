# Teste de mutação (PIT) do ChordTransposer (João)

Executar, com o alvo por propriedade da configuração do grupo:

```bash
bash dev.sh pitest -PpitTargetClasses=org.quelea.data.chord.ChordTransposer -PpitTargetTests=org.quelea.data.chord.ChordTransposerTest,org.quelea.data.chord.ChordLineTransposerTest
```

- Classe-alvo: `org.quelea.data.chord.ChordTransposer`, já corrigida e refatorada.
- Testes: `ChordTransposerTest` (62 casos) e `ChordLineTransposerTest` (5 casos).
- Mutadores: conjunto padrão (DEFAULTS) do PIT 1.30.2 com o pitest-junit5-plugin 1.2.3, a versão fixada no `build.gradle` do grupo.

## Resultado

| Medida | Valor |
|---|---|
| Mutantes gerados | **35** |
| Mortos | **33** |
| Sobreviventes | **2** (ambos equivalentes, ver abaixo) |
| Sem cobertura | 0 |
| **Escore de mutação** | **94% (33/35)** (meta ≥ 80%) |
| Escore sem os equivalentes | 100% (33/33) |
| Cobertura de linhas (classe mutada) | 61/61 (100%) |
| Força dos testes (test strength) | 94% (33/35) |
| Tempo | 19 s |

| Mutador | Gerados | Mortos |
|---|---|---|
| RemoveConditional (EQUAL_ELSE) | 15 | 13 |
| EmptyObjectReturnVals | 8 | 8 |
| RemoveConditional (ORDER_ELSE) | 2 | 2 |
| ConditionalsBoundary | 2 | 2 |
| Math | 2 | 2 |
| BooleanTrueReturnVals | 2 | 2 |
| BooleanFalseReturnVals | 2 | 2 |
| NullReturnVals | 2 | 2 |

## Mutantes sobreviventes (equivalentes)

Os dois sobreviventes removem um "atalho" cujo resultado o código seguinte já garante. Nenhuma entrada consegue distinguir o mutante do original, então não há teste que os mate.

| Linha | Método | Mutação | Por que é equivalente |
|---|---|---|---|
| `if(chord.contains("b")) return false;` | `isSharpKey` | condição trocada por `false` | sem o atalho, o método cai em `SHARP_KEYS.contains(chord)`. Nenhuma chave de `SHARP_KEYS` (`D E G A B C Em Bm Am`) contém `b`, então o resultado continua `false` |
| `if(sharp == isSharpKey(chord)) return chord;` | `toSharpFlat` | condição trocada por `false` | sem o atalho, o acorde passa por `getOrDefault`. Se `sharp` é verdadeiro e o acorde já é sustenido/natural, ele não é chave de `SHARP_OF` (`Bb Eb Ab`); se `sharp` é falso e o acorde já é bemol, ele não é chave de `FLAT_OF` (`C# F#`). Nos dois casos, o acorde volta igual |

Os casos que mais mataram mutantes vieram das classes inválidas e dos limites do projeto de testes: o caso 61 (`X`), o caso 34 (`null`), o caso 40 (`/`) e o caso 62 (`C/X`). Os dois mutantes de `Math` em `Math.floorMod(index + semitones % 12, 12)` morreram já com o caso 2 (`Am`+2). O caso 47 (`Integer.MAX_VALUE`) protege a mesma linha contra a regressão do D-6.

Limitação: o PIT não gera mutantes para o `switch` de `accidental(char)` no conjunto DEFAULTS. Esse método é exercitado pelos casos 5, 37, 38 e 59, e tem 100% de arestas pelo JaCoCo.

Relatório HTML: `pit-fase5/index.html`.
