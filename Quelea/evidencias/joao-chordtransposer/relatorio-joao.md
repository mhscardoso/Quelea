# Relatório — parte do João: `ChordTransposer` (transposição de cifras)

> Texto pronto para colar no relatório do grupo, um parágrafo por seção. Os números foram medidos em 07/12/2026. As evidências estão em `Quelea/evidencias/joao-chordtransposer/`.

## Índice das evidências

| Arquivo | Conteúdo |
|---|---|
| `fase3-projeto-de-testes.md` | projeto de testes (classes de equivalência, valor limite, tabela de decisão, oráculos) e defeitos da primeira execução |
| `primeira-execucao/` | relatórios JUnit (unitário e integração) e JaCoCo sobre o código original |
| `fase4-correcao.md`, `unitarios-fase4/`, `jacoco-fase4/` | correções, refatoração e cobertura depois delas |
| `fase5-mutacao.md`, `pit-fase5/` | teste de mutação (PIT) |
| `fase6-integracao.md`, `integracao-fase6/` | teste de integração |
| `fase7-e2e.md`, `e2e-fase7/` | teste de sistema (E2E com TestFX) |

## 2. Escopo

A classe analisada é `org.quelea.data.chord.ChordTransposer`, que transpõe uma cifra (por exemplo, `C#m7` ou `D/F#`) por *n* semitons. Ela separa a nota do sufixo e do baixo invertido, normaliza enarmônicos (`A#` vira `Bb`) e escolhe entre sustenido e bemol conforme o tom de destino. É usada pelo `ChordLineTransposer` (linha de cifras), pelo `TransposeDialog` (escolha do novo tom) e pelo `BasicSongPanel` (editor de música). Foram alterados:
- o código de produção do `ChordTransposer`: correção de 9 defeitos e refatoração, de 307 para 230 linhas, com a API pública (construtor e `transpose(int, String)`) mantida;
- o `transpose` do `ChordLineTransposer`: defeito D-10, achado na integração, e a issue #3 (linhas com parênteses);
- os testes `ChordTransposerTest` (62 casos), `ChordLineTransposerTest` (5 casos com Mockito) e o novo `ChordLineTransposerParentesesTest` (6 casos);
- novos testes: `TesteIntegracaoChordTransposer` (6 casos, em `src/integrationTest`) e o E2E `TransposeSongE2ETest` (em `src/systemTest`).

O `build.gradle` não foi alterado: os testes usam as tasks `integrationTest` e `systemTest` e o alvo do PIT por propriedade (`-PpitTargetClasses`/`-PpitTargetTests`) da configuração do grupo.

## 3. Características de qualidade (ISO/IEC 25010:2011)

**Adequação Funcional — correção funcional.**
- *Medida:* proporção de casos de teste funcionais aprovados, X = A / B, onde A = casos aprovados e B = casos executados.
- *Escala ordinal:* 1 = X < 60%; 2 = 60% a 79%; 3 = 80% a 89%; 4 = 90% a 97%; 5 = X ≥ 98% e nenhum defeito aberto.
- *Meta normativa:* nível ≥ 4.
- *Resultado:* na 1ª execução, X = 57/70 = 81,4% (nível 3) nos testes unitários do pacote `chord`, com 9 defeitos registrados no `ChordTransposer` e 4 reprovações da issue #3. Depois das correções, X = 73/73 = 100% (nível 5), mais 6/6 na integração.
- *Justificativa:* quem transpõe cifras no Quelea costuma ser um operador voluntário, ao vivo, minutos antes ou durante o culto. Uma cifra errada (`Bb` no lugar de `C#`) vai direto para a tela dos músicos, que tocam no tom errado sem tempo de revisar. Por isso, a correção do resultado é a característica mais crítica da classe.

**Manutenibilidade — testabilidade e modificabilidade.**
- *Testabilidade:*
  - medida: X = arestas cobertas / arestas totais (JaCoCo);
  - escala: 1 < 50%; 2 = 50% a 69%; 3 = 70% a 84%; 4 = 85% a 94%; 5 ≥ 95%;
  - meta: nível ≥ 4;
  - resultado: antes, 63/76 = 82,9% (nível 3), com 13 arestas inalcançáveis por nenhuma entrada; depois, 37/37 = 100% (nível 5).
- *Modificabilidade:*
  - medida: X = linhas duplicadas / linhas de código (SonarQube);
  - escala: 5 = 0%; 4 ≤ 3%; 3 ≤ 5%; 2 ≤ 10%; 1 > 10%;
  - meta: nível ≥ 4, isto é, o limite de 3% do *quality gate* "Sonar way";
  - resultado: antes, 6,6% (nível 2).
- *Justificativa:* a classe é pequena, mas concentra regras musicais (enarmônicos, grafia pelo tom). Quem a mantém é a comunidade de voluntários do projeto. Código morto e lógica duplicada aumentam a chance de corrigir um caminho e esquecer o outro, como de fato ocorria com o cálculo de índice do acorde e do baixo.

## 4.1 Teste funcional

Os 62 casos do `ChordTransposerTest` foram derivados por três técnicas:
- **classes de equivalência:** nota, acidente, enarmônico, sufixo, baixo invertido, caixa/espaços, nulo/vazio, semitons e tom de destino;
- **análise de valor limite** dos semitons: −13/−12/−11, −1/0/+1, +11/+12/+13 e os extremos `Integer.MIN_VALUE`/`Integer.MAX_VALUE`;
- **tabela de decisão** com 4 regras para a grafia do resultado (tom sustenido/bemol × acorde sustenido/bemol).

Cada caso tem um resultado esperado derivado de um oráculo:
- O1, teoria musical: transpor *n* semitons equivale a *n* mod 12;
- O2, contrato com o `LineTypeChecker`: ele aceita `H`, `♭`, `♯`, parênteses, hífen e `x2` numa linha de cifras válida;
- O3, robustez: entrada malformada não lança exceção nem é corrompida silenciosamente.

Na 1ª execução, sobre o código original, foram 70 casos unitários no pacote `chord`: 57 aprovados e 13 reprovados. As 9 reprovações do `ChordTransposerTest` viraram 9 defeitos (D-1 a D-9), e as 4 do `ChordLineTransposerParentesesTest` reproduziram a issue #3.

| Defeito | Entrada | Esperado | Obtido | Causa-raiz |
|---|---|---|---|---|
| D-1 | `H`+2 | `C#` | `Bb` | `indexOf = −1` usado como índice |
| D-2 | `B♭`+2 | `C` | `C#♭` | `♭` não reconhecido |
| D-3 | `E♯`+2 | `G` | `F#♯` | `♯` não reconhecido |
| D-4 | `C/` | `D` | `ArrayIndexOutOfBoundsException` | `split` sem limite |
| D-5 | `/` | `""` | `ArrayIndexOutOfBoundsException` | idem |
| D-6 | `C`+`MAX_VALUE` | `G` | `Eb` | estouro de `int` |
| D-7 | `CB`+2 | `C#` | `Bb` | `CB` não normalizado |
| D-8 | `/G`+2 | `/A` | `""` | baixo descartado |
| D-9 | `X`+2 | `X` | `Bb` | mesma causa de D-1 |
| #3 | `   ( Am   E   F )` +3 em Cm | `   ( Cm   G   Ab )` | `   ( B   Cm   G )AbB` | listas de tokens e de separadores desalinhadas |

Todos foram corrigidos, um commit por causa-raiz. Depois das correções, os 73 casos unitários (62 + 5 + 6) são aprovados, e os casos reprovados permanecem como testes de regressão.

## 4.2 Teste estrutural (todas-arestas)

Com o JaCoCo, a cobertura de arestas do `ChordTransposer` subiu de 59/76 (77,6%), com os 40 casos iniciais, para 63/76 (82,9%) com os 61 casos do projeto de testes. As 13 arestas restantes eram **inalcançáveis**:
- 1 em `sanitise`: o teste `chord == null` nunca é verdadeiro;
- 3 em `toSharpFlat`: o `else` com `AssertionError` e duas condições redundantes;
- 4 em `toSharp`: `Db`, `Fb`, `Gb` e `Cb` nunca são produzidos pela tabela de transposição;
- 5 em `toFlat`: `D#`, `E#`, `G#`, `A#` e `B#`, pelo mesmo motivo.

Na refatoração, esse código morto foi removido. Os `switch` de conversão viraram tabelas `Map.of` com só as entradas alcançáveis, e `toSharpFlat` foi reduzido a uma comparação (`sharp == isSharpKey(chord)`). O total de arestas caiu de 76 para 37, e a cobertura passou a **37/37 (100%)**, com 320/320 instruções e 61/61 linhas. A correção do D-9 criou um caminho novo, "baixo não reconhecido", coberto pelo caso 62 (`C/X`+2 = `D/X`). O `ChordLineTransposer` corrigido tem 6/6 arestas cobertas.

## 4.3 Teste de mutação (PIT)

O PIT 1.30.2 (versão da configuração do grupo) foi executado com os mutadores padrão sobre o `ChordTransposer` já corrigido (`bash dev.sh pitest -PpitTargetClasses=org.quelea.data.chord.ChordTransposer -PpitTargetTests=org.quelea.data.chord.ChordTransposerTest,org.quelea.data.chord.ChordLineTransposerTest`). Ele gerou **35 mutantes: 33 mortos e 2 sobreviventes, escore de 94%** (meta ≥ 80%), com 61/61 linhas cobertas. Os dois sobreviventes são **equivalentes**: ambos removem um atalho (`contains("b")` em `isSharpKey` e `sharp == isSharpKey(chord)` em `toSharpFlat`) cujo resultado o código seguinte já garante, porque nenhuma chave de `SHARP_KEYS`, `SHARP_OF` ou `FLAT_OF` muda o resultado nesses casos. Sem os equivalentes, o escore é 100% (33/33). Os mutadores foram:
- RemoveConditional: 17 (15 EQUAL_ELSE, 2 ORDER_ELSE);
- EmptyObjectReturnVals: 8;
- ConditionalsBoundary, Math, BooleanTrue, BooleanFalse e NullReturnVals: 2 cada.

Os casos de classes inválidas e de limite foram os que mais mataram mutantes: `X`, `null`, `/` e `C/X`. Os mutantes aritméticos de `Math.floorMod(index + semitones % 12, 12)` morreram já com o caso `Am`+2. Como limitação, o conjunto padrão do PIT não gera mutantes para o `switch` de `accidental(char)`, que é coberto pelos casos 5, 37, 38 e 59.

## 5. Isolamento com Mockito

O `ChordTransposer` é uma classe de domínio pura: não tem colaboradores, I/O nem estado global. Por isso, seus testes **não usam dublês**. Não há dependência a isolar, e um mock ali só testaria o próprio mock. O isolamento foi demonstrado no consumidor imediato, o `ChordLineTransposer`. O `ChordLineTransposerTest` usa `MockedConstruction<ChordTransposer>` para substituir cada `new ChordTransposer(...)` criado internamente por um dublê que devolve `[acorde]`. Assim, os 5 casos verificam só a responsabilidade da linha:
- quebrar a linha em cifras e preservar os espaços entre elas;
- repassar semitons e tom (inclusive `null`) sem alteração;
- manter a indentação inicial;
- não quebrar `C/E` na barra.

Esse isolamento explica também por que o D-10 e a issue #3 não apareciam no teste com Mockito: os dois dependem da interação com o transpositor real. A #3 ganhou um teste unitário próprio, com o transpositor real (`ChordLineTransposerParentesesTest`). Com a correção, o caso M1 passou a esperar 2 transpositores criados em vez de 3, porque o token vazio que o `split` criava no início da linha deixou de existir.

## 6. Teste de integração

O `TesteIntegracaoChordTransposer` integra, sem dublês, o `LineTypeChecker`, o `ChordLineTransposer`, o `ChordTransposer` e o `SongDisplayable`. Ele reproduz o laço do `BasicSongPanel.transposeSong` sobre "Amazing Grace" (domínio público): 2 estrofes, com títulos de seção e linhas de cifra e de letra intercaladas. Os 6 cenários verificam:
- (I1) de G para A, só as 4 linhas de cifra mudam; letra, títulos e linhas em branco ficam idênticos;
- (I2) cada cifra continua na mesma coluna, sobre a mesma sílaba, quando o tamanho da cifra se mantém;
- (I3) a grafia é coerente com o tom: em Eb só há bemóis (`Eb Cm Ab Bb G/B`), e em E só sustenidos (`E C#m A B G#/C`);
- (I4) uma linha com `H`, `B♭` e `E♯m` é transposta corretamente;
- (I5) o `SongDisplayable` recarregado mantém as seções e a letra sem cifras;
- (I6) uma linha `   ( Am   E   F )   x2` (issue #3) é transposta sem corromper parênteses e `x2`.

Na 1ª execução, I4 e I6 reprovaram. No I4, além de D-1 a D-3, o `♭`/`♯` aparecia duplicado: a regex de separadores do `ChordLineTransposer` não incluía esses símbolos, o que foi registrado como **D-10**. O I6 reproduziu a #3. A correção do `ChordLineTransposer` resolveu os dois, e o resultado final é 6/6 aprovados. Também foi registrado que o `ChordLineTransposer` preserva os espaços, e não as colunas: quando `Em` vira `F#m`, as cifras à direita andam uma coluna.

## 7. Teste de sistema (E2E)

O E2E usa **TestFX** em vez de Selenium porque o Quelea é uma aplicação desktop JavaFX, não uma página web. O Selenium controla navegadores via WebDriver e não enxerga a árvore de nós do JavaFX. O TestFX inicia a aplicação real, localiza controles JavaFX (botões, `ComboBox`, janelas) e os aciona com mouse e teclado reais. O `TransposeSongE2ETest` fica em `src/systemTest` e roda com a task do grupo (`bash dev.sh systemTest --tests 'org.quelea.data.chord.TransposeSongE2ETest'`). Ele segue este roteiro:
1. inicia o Quelea;
2. abre o editor de música pelo mesmo handler do botão "Nova música";
3. preenche "Amazing Grace" em G;
4. clica no botão de transpor, confere que o `TransposeDialog` sugere `Ab (+1)`, escolhe `A (+2)` no `ComboBox` e clica em "Transpose";
5. verifica na interface que a letra inteira passou para A, que o campo Tom virou `A` e que as linhas de letra ficaram intactas.

Foi aprovado antes e depois das correções, com cerca de 6 a 9 s por caso e menos de 1 minuto incluindo a inicialização. Dois ajustes foram necessários no Windows:
- fechar o aviso modal "Couldn't find GStreamer" da inicialização;
- manter o editor e o diálogo `alwaysOnTop`, porque, com outra janela em primeiro plano, os cliques do robô caíam fora do Quelea.

## 8. Análise estática (SonarQube)

A análise "antes" do `ChordTransposer` apontou 0 issues de Security, Reliability e Maintainability e **6,6% de duplicação**, concentrada no cálculo de índice repetido para o acorde e para o baixo em `transpose`. As correções aplicadas foram:
- extração do cálculo para `transposeNote(String, int)`, que elimina a duplicação;
- troca da *double-brace initialization* (subclasse anônima de `ArrayList`) por `List.of`;
- remoção do código morto: o `AssertionError` inalcançável, as condições redundantes, os casos impossíveis dos `switch` e o teste de `null` desnecessário;
- campos de `ChordTail` como `final`, e métodos sem estado como `static`.

Além disso, foram corrigidos os 10 defeitos funcionais (D-1 a D-10) e a issue #3, que a análise estática não detectou. O "depois" do SonarQube depende de uma nova análise sobre a branch com as correções. A expectativa é 0% de duplicação nessa classe.

## 9. Lições aprendidas

- **O SonarQube "limpo" não significava código correto:** 0 issues e, ainda assim, 10 defeitos e a issue #3, todos encontrados por testes com oráculo explícito (teoria musical, contrato com o `LineTypeChecker` e robustez).
- **Cobertura de arestas abaixo de 100% pode indicar código morto, e não teste faltando:** as 13 arestas inalcançáveis só foram resolvidas removendo código. Depois, a cobertura chegou a 100% com menos arestas e menos linhas (307 para 230).
- **Cada nível de teste achou o que os outros não achavam:** os unitários encontraram D-1 a D-9; a integração encontrou o D-10, escondido pelo isolamento com Mockito; o E2E mostrou problemas de ambiente (aviso modal, janela em segundo plano) que só existem na aplicação real.
- **O escore de mutação alto foi consequência direta dos testes de classe inválida e de limite.** Os casos "estranhos" (`X`, `/`, `null`, `C/X`) foram os que mais mataram mutantes, e os únicos sobreviventes são equivalentes.
