# Teste E2E da transposição (João)

Arquivo: `Quelea/src/systemTest/java/org/quelea/data/chord/TransposeSongE2ETest.java`
Executar, com a task `systemTest` do grupo:

```bash
bash dev.sh systemTest --tests 'org.quelea.data.chord.TransposeSongE2ETest'
```

## Cenário

1. Inicia a aplicação real (`Main`) com o TestFX (`FxToolkit.setupApplication`) e um `userhome` isolado em `build/systemTest-chord-data`.
2. Fecha o aviso modal de inicialização "Couldn't find GStreamer", que bloquearia os cliques.
3. Abre o editor de música pelo mesmo handler do botão "Nova música" (`NewSongActionHandler`). Preenche a letra de "Amazing Grace" (domínio público) em G, com cifras sobre a letra, e o campo Tom = `G`.
4. **O robô do TestFX clica** no botão real de transpor da barra de ferramentas do `BasicSongPanel`.
5. O `TransposeDialog` abre. O teste verifica que a opção pré-selecionada é `Ab (+1)`.
6. **O robô clica** no `ComboBox`, escolhe o item `A (+2)` na lista e **clica** em "Transpose".
7. Verifica na interface:
   - a letra completa ficou igual à versão em A;
   - o campo Tom passou a `A`;
   - as linhas de letra ficaram intactas.

Resultado esperado em A:

```
A          A7       D        A
Amazing grace how sweet the sound
A         F#m       E/G#  E
That saved a wretch like me
```

## Resultado

| Execução | Código de produção | Resultado | Tempo do caso |
|---|---|---|---|
| Primeira execução | original | **aprovado** | 8,6 s |
| Depois das correções | corrigido | **aprovado** | 6,0 s |

O cenário passa também no código original porque usa só cifras comuns (sem `H`, `♭`, `♯` nem parênteses). Ele não serve para achar os defeitos D-1 a D-10, e sim para garantir que o fluxo real da interface continua funcionando depois das correções.

Relatório HTML: `e2e-fase7/index.html`.

## Observações

- O teste usa o mouse real (AWT Robot do TestFX). Durante a execução (~50 s com a inicialização), não mexa no mouse/teclado.
- No Windows, outra aplicação em primeiro plano recebia os cliques. Por isso, o editor e o diálogo são colocados `alwaysOnTop` durante o teste.
- O `ChordLineTransposer` preserva os **espaços** entre as cifras, não as **colunas**: quando `Em` vira `F#m`, as cifras à direita andam uma coluna. O teste registra esse comportamento no resultado esperado.
