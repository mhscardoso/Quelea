# Projeto de testes — ChordTransposer (João)

Classe-alvo: `org.quelea.data.chord.ChordTransposer`, com o consumidor imediato `ChordLineTransposer`.

| Nível | Classe de teste | Casos |
|---|---|---|
| Unitário | `ChordTransposerTest` | 61 |
| Unitário (Mockito) | `ChordLineTransposerTest` | 5 (M1–M5) |
| Unitário (issue #3) | `ChordLineTransposerParentesesTest` | 4 (P1–P4) |
| Integração | `TesteIntegracaoChordTransposer` (`src/integrationTest`) | 6 (I1–I6) |
| Sistema (E2E, TestFX) | `TransposeSongE2ETest` (`src/systemTest`) | 1 |

Executar (Git Bash, na raiz do repositório):

```bash
bash dev.sh test --tests 'org.quelea.data.chord.*' --continue   # também gera o JaCoCo (finalizedBy)
bash dev.sh integrationTest --tests 'org.quelea.data.chord.*'
bash dev.sh systemTest --tests 'org.quelea.data.chord.TransposeSongE2ETest'
```

## 1. Técnica funcional

### 1.1 Classes de equivalência

| Entrada | Classe válida | Classe inválida | Casos |
|---|---|---|---|
| Nota | natural A–G | `H` (notação alemã), letra fora de A–G (`X`) | 1, 36, 61 |
| Acidente | `#`, `b`, `B` maiúsculo na 2ª posição | `♯`, `♭` (Unicode) | 5, 11–15, 37, 38, 57–59 |
| Enarmônico | `A# Db Gb G# D#` (pretos) / `B# Cb E# Fb` (naturais) | — | 11–15, 57 |
| Sufixo | vazio, `m`, `maj7`, `sus4`, `m7` | — | 1–5, 58 |
| Baixo invertido | `X/Y`, `X/Ym7` | `C/` (sem baixo), `/` (só barra), `/G` (sem acorde) | 6–8, 31–33, 53–56, 39, 40, 60 |
| Caixa / espaços | minúscula, espaços nas bordas | — | 9, 10, 58 |
| Nulo / vazio | — | `null`, `""` | 34, 35 |
| Semitons | `< -12`, `-12..-1`, `0`, `1..11`, `>= 12` | — | 16–22, 41–45 |
| Tom de destino | `null`, com `#`, com `b`, natural da lista (`C D E G A B`), natural fora da lista (`F`), menor da lista (`Am Bm Em`), menor fora da lista (`Fm`) | — | 23–29, 48–52 |
| Linha de cifras | só cifras e espaços, indentação, `C/E` | parênteses, hífen e `x2` (aceitos pelo `LineTypeChecker`) | M1–M5, P1–P4, I6 |

### 1.2 Análise de valor limite (semitons)

| Limite | Valor | Esperado (a partir de C) | Caso |
|---|---|---|---|
| fronteira −12 | −13 / −12 / −11 | B / C / C# | 41, 18, 42 |
| fronteira 0 | −1 / 0 / +1 | B / C / C# | 20, 16, 30 |
| fronteira +12 | +11 / +12 / +13 | B / C / C# | 43, 17, 44 |
| extremos do `int` | `Integer.MIN_VALUE` / `Integer.MAX_VALUE` | E / G | 46, 47 |

### 1.3 Tabela de decisão — grafia do resultado (`toSharpFlat`)

Condições: **T** = o tom de destino é sustenido (`isSharpKey(newKey)`); **R** = o acorde transposto é sustenido (`isSharpKey(acorde)`).

| Regra | T | R | Ação | Exemplo | Caso |
|---|---|---|---|---|---|
| 1 | V | V | mantém | C+1 em `C` → C# | 52 |
| 2 | F | F | mantém | G+3 em `F` → Bb | 26 |
| 3 | V | F | `toSharp` (bemol → sustenido; natural fica igual) | C+8 em `E` → G#; C+5 em `D` → F | 48, 49 |
| 4 | F | V | `toFlat` (sustenido → bemol; natural fica igual) | C+1 em `F` → Db | 50 |

Com o baixo, o tom de referência é o próprio acorde principal já transposto: casos 31–33 e 53–56.

### 1.4 Oráculos

Cada caso tem entrada e resultado esperado derivado de um oráculo:

- **O1 – teoria musical:** transpor *n* semitons equivale a transpor *n* mod 12;
- **O2 – contrato com `LineTypeChecker`:** ele aceita `H`, `♭`, `♯`, parênteses, hífen e `x2` numa linha de cifras válida, então a transposição precisa tratá-los;
- **O3 – robustez:** entrada malformada não pode lançar exceção nem ser corrompida silenciosamente (letra inválida volta inalterada; o baixo não pode ser descartado).

## 2. Isolamento (Mockito)

`ChordTransposer` é uma classe de domínio pura: não tem colaboradores, I/O nem estado global. Por isso os testes dela **não usam dublês**, já que não há dependência para isolar. Usar mock ali seria "mockar o que não é dependência".

Para demonstrar isolamento no módulo de transposição, `ChordLineTransposerTest` substitui o `ChordTransposer` por um dublê (`MockedConstruction<ChordTransposer>`) e verifica só a responsabilidade do `ChordLineTransposer`:

- M1: cada acorde vira uma chamada ao `ChordTransposer`, e os espaços entre acordes são preservados;
- M2/M3: semitons e tom (inclusive `null`) são repassados sem alteração;
- M4: a indentação inicial da linha é mantida;
- M5: o acorde com baixo (`C/E`) chega inteiro, sem ser quebrado na barra.

`ChordLineTransposerParentesesTest` usa o `ChordTransposer` **real**, porque o defeito da issue #3 está na interação entre a separação da linha e a transposição de cada token (com o dublê, os tokens `(` e `)` virariam `[(]` e `[)]` e o desalinhamento não apareceria do mesmo jeito).

## 3. Técnica estrutural (JaCoCo, todas-arestas)

| Momento | Arestas cobertas do `ChordTransposer` | % |
|---|---|---|
| Antes (40 casos do grupo) | 59 / 76 | 77,6% |
| Depois (61 casos) | **63 / 76** | **82,9%** |

As 13 arestas restantes são **inalcançáveis**: nenhuma entrada consegue exercitá-las.

| Método | Arestas mortas | Motivo |
|---|---|---|
| `sanitise` | 1 | `chord == null` nunca é verdadeiro: o construtor retorna antes, e `split` não produz `null`. |
| `toSharpFlat` | 3 | O `else` final (`AssertionError`) e as condições redundantes dos dois últimos `else if`: se as duas primeiras regras são falsas, a 3ª/4ª já são verdadeiras. |
| `toSharp` | 4 | `Db`, `Fb`, `Gb`, `Cb` nunca chegam: a tabela `TRANSPOSE_STEPS` só produz `Bb`, `Eb`, `Ab` como bemóis. |
| `toFlat` | 5 | `D#`, `E#`, `G#`, `A#`, `B#` nunca chegam: a tabela só produz `C#`, `F#` como sustenidos. |

O limite teórico com o código atual é 63/76. Para passar disso é preciso remover o código morto, e não escrever mais testes.

## 4. Defeitos encontrados na execução

Execução sobre o código de produção original (sem nenhuma correção), em 07/12/2026.

| Suíte | Executados | Aprovados | Reprovados |
|---|---|---|---|
| `test --tests 'org.quelea.data.chord.*'` | 70 | 57 | 13 |
| `test --tests 'org.quelea.data.*'` (pacote inteiro, com os testes do grupo) | 89 | 76 | 13 |
| `integrationTest --tests 'org.quelea.data.chord.*'` | 6 | 4 | 2 |
| `systemTest --tests '...TransposeSongE2ETest'` | 1 | 1 | 0 |

Cada reprovação foi registrada como um defeito:

| Defeito | Caso | Entrada | Esperado | Obtido | Oráculo | Causa provável |
|---|---|---|---|---|---|---|
| D-1 | 36 | `H` +2 | `C#` | `Bb` | O2 | `indexOf` = −1 tratado como índice válido |
| D-2 | 37 | `B♭` +2 | `C` | `C#♭` | O2 | `♭` não reconhecido como acidente |
| D-3 | 38 | `E♯` +2 | `G` | `F#♯` | O2 | `♯` não reconhecido como acidente |
| D-4 | 39 | `C/` +2 | `D`, sem exceção | `ArrayIndexOutOfBoundsException` | O3 | `split("/")` descarta a parte vazia final |
| D-5 | 40 | `/` +2 | `""`, sem exceção | `ArrayIndexOutOfBoundsException` | O3 | idem D-4 |
| D-6 | 47 | `C` + `Integer.MAX_VALUE` | `G` | `Eb` | O1 | estouro de `int` em `index + semitones` antes do módulo |
| D-7 | 59 | `CB` +2 | `C#` | `Bb` | O2/O3 | `B` maiúsculo aceito como bemol, mas `CB` não é normalizado para `Cb` |
| D-8 | 60 | `/G` +2 | `/A` | `""` | O3 | acorde vazio retorna antes de transpor o baixo |
| D-9 | 61 | `X` +2 | `X` | `Bb` | O3 | mesma causa de D-1 |
| D-10 | I4 | linha `H    B♭    E♯m` +2 | `C#    C    Gm` | `Bb    C#♭♭    F#♯m♯` | O2 | além de D-1..D-3, o `ChordLineTransposer` separa os espaços com `[A-Za-z0-9#/]+`, que não inclui `♭`/`♯`: o símbolo vaza para o "espaço" seguinte e aparece duplicado |
| #3 | P1 | `   ( Am   E   F )` +3 em `Cm` | `   ( Cm   G   Ab )` | `   ( B   Cm   G )AbB` | O2 | ver abaixo |
| #3 | P2 | `   ( C   Am   E   F )` +3 em `Cm` | `   ( Eb   Cm   G   Ab )` | `   ( B   Eb   Cm   G )AbB` | O2 | idem |
| #3 | P3 | `(Am) E` +3 em `Cm` | `(Cm) G` | `(BAm)) G` | O2 | idem |
| #3 | P4 | `Am - E   x2` +3 em `Cm` | `Cm - G   x2` | `Cm - B   GB2` | O2 | idem |
| #3 | I6 | linha `   ( Am   E   F )   x2` numa música | `   ( Cm   G   Ab )   x2` | `   ( B   Cm   G )   AbBB2` | O2 | idem |

**Issue #3 (parênteses).** O `LineTypeChecker.checkChords()` troca `(`, `)` e `-` por espaços e remove `x2` antes de validar, então a linha é aceita como cifras. Já o `ChordLineTransposer.transpose()` separa a linha em duas listas independentes: os tokens, com `split("\\s+")`, em que `(`, `)`, `-` e `x2` viram "acordes"; e os separadores, com `split("[A-Za-z0-9#/]+")`, em que os parênteses ficam colados ao espaço. As duas listas perdem o alinhamento, e cada acorde é escrito no lugar do anterior.

Resumo: 9 defeitos unitários no `ChordTransposer` (D-1 a D-9), 1 defeito de integração no `ChordLineTransposer` (D-10) e a issue #3, também no `ChordLineTransposer`. O E2E passou, porque o seu cenário (G → A) não usa notação alternativa nem parênteses.

## 5. Evidências desta execução

- `primeira-execucao/unitarios/index.html`: relatório JUnit do pacote `org.quelea.data.chord` (70 casos, 13 reprovados);
- `primeira-execucao/integracao/index.html`: relatório JUnit da integração (6 casos, 2 reprovados);
- `primeira-execucao/jacoco/org.quelea.data.chord/index.html`: cobertura JaCoCo (63/76 arestas do `ChordTransposer`).

## 6. Depois da primeira execução

Os defeitos acima foram corrigidos, um commit por causa-raiz, e os casos reprovados continuam na suíte como testes de regressão. As correções criaram três casos novos:

- caso 62 (`C/X` +2 = `D/X`), para o caminho "baixo não reconhecido" criado pela correção de D-9;
- P5 (`C G//chords` +2 = `D A`), que protege a remoção da marcação `//chords`;
- P6 (`H    B♭    E♯m` +2 = `C#    C    Gm`), o D-10 no nível unitário.

Resultados: `fase4-correcao.md` (correções e cobertura), `fase5-mutacao.md`, `fase6-integracao.md` e `fase7-e2e.md`. Texto do relatório: `relatorio-joao.md`.
