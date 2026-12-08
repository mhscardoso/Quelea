package org.quelea.data.chord;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários da classe ChordTransposer.
 * Os casos seguem a ordem dos "Itens a serem testados" do Plano de Testes (seção 2.6).
 * Cada caso tem entrada e resultado esperado derivado de um oráculo:
 * O1 (teoria musical), O2 (contrato com LineTypeChecker) ou O3 (robustez).
 * Os casos reprovados na primeira execução foram registrados como defeitos
 * (D-1 a D-9) e permanecem aqui como testes de regressão.
 */
public class ChordTransposerTest {

    private String transpose(String chord, int semitones, String newKey) {
        return new ChordTransposer(chord).transpose(semitones, newKey);
    }

    // ---------------------------------------------------------------
    // Item 1: Separação de nota e sufixo
    // ---------------------------------------------------------------

    @Test // Caso 1: Acorde simples, sem sufixo
    void testSufixo_1() {
        assertEquals("D", transpose("C", 2, null));
    }

    @Test // Caso 2: Sufixo menor é preservado
    void testSufixo_2() {
        assertEquals("Bm", transpose("Am", 2, null));
    }

    @Test // Caso 3: Sufixo composto (maj7) é preservado
    void testSufixo_3() {
        assertEquals("Dmaj7", transpose("Cmaj7", 2, null));
    }

    @Test // Caso 4: Sufixo com número (sus4) é preservado
    void testSufixo_4() {
        assertEquals("Asus4", transpose("Gsus4", 2, null));
    }

    @Test // Caso 5: Nota com alteração (#) e sufixo (m7) são separados corretamente
    void testSufixo_5() {
        assertEquals("Ebm7", transpose("C#m7", 2, null));
    }

    // ---------------------------------------------------------------
    // Item 2: Acordes com baixo invertido
    // ---------------------------------------------------------------

    @Test // Caso 6: Baixo natural transposto junto com o acorde
    void testBaixo_1() {
        assertEquals("D/F#", transpose("C/E", 2, null));
    }

    @Test // Caso 7: Baixo com sustenido
    void testBaixo_2() {
        assertEquals("E/G#", transpose("D/F#", 2, null));
    }

    @Test // Caso 8: Baixo com bemol
    void testBaixo_3() {
        assertEquals("E/G#", transpose("Eb/G", 1, null));
    }

    // ---------------------------------------------------------------
    // Item 3: Normalização da entrada
    // ---------------------------------------------------------------

    @Test // Caso 9: Primeira letra minúscula é convertida para maiúscula
    void testNormalizacao_1() {
        assertEquals("Bm", transpose("am", 2, null));
    }

    @Test // Caso 10: Espaços nas bordas são ignorados
    void testNormalizacao_2() {
        assertEquals("D", transpose("  C  ", 2, null));
    }

    @Test // Caso 11: A# é normalizado para Bb
    void testNormalizacao_3() {
        assertEquals("Bb", transpose("A#", 0, null));
    }

    @Test // Caso 12: Db é normalizado para C#
    void testNormalizacao_4() {
        assertEquals("C#", transpose("Db", 0, null));
    }

    @Test // Caso 13: Gb é normalizado para F#
    void testNormalizacao_5() {
        assertEquals("F#", transpose("Gb", 0, null));
    }

    @Test // Caso 14: G# é normalizado para Ab
    void testNormalizacao_6() {
        assertEquals("Ab", transpose("G#", 0, null));
    }

    @Test // Caso 15: Enarmônicos de notas naturais (B#, Cb, E#, Fb)
    void testNormalizacao_7() {
        assertEquals("C", transpose("B#", 0, null));
        assertEquals("B", transpose("Cb", 0, null));
        assertEquals("F", transpose("E#", 0, null));
        assertEquals("E", transpose("Fb", 0, null));
    }

    // ---------------------------------------------------------------
    // Item 4: Transposição por semitons
    // ---------------------------------------------------------------

    @Test // Caso 16: Zero semitons retorna o mesmo acorde
    void testSemitons_1() {
        assertEquals("C", transpose("C", 0, null));
    }

    @Test // Caso 17: +12 semitons (uma oitava) retorna o mesmo acorde
    void testSemitons_2() {
        assertEquals("C", transpose("C", 12, null));
    }

    @Test // Caso 18: -12 semitons retorna o mesmo acorde
    void testSemitons_3() {
        assertEquals("C", transpose("C", -12, null));
    }

    @Test // Caso 19: Transposição positiva com volta no ciclo (B + 1 = C)
    void testSemitons_4() {
        assertEquals("C", transpose("B", 1, null));
    }

    @Test // Caso 20: Transposição negativa com volta no ciclo (C - 1 = B)
    void testSemitons_5() {
        assertEquals("B", transpose("C", -1, null));
    }

    @Test // Caso 21: Transposição negativa gerando bemol (C - 2 = Bb)
    void testSemitons_6() {
        assertEquals("Bb", transpose("C", -2, null));
    }

    @Test // Caso 22: Mais de uma oitava (C + 14 = D)
    void testSemitons_7() {
        assertEquals("D", transpose("C", 14, null));
    }

    // ---------------------------------------------------------------
    // Item 5: Escolha entre sustenido e bemol pelo tom de destino
    // ---------------------------------------------------------------

    @Test // Caso 23: Tom de destino com # força sustenido (C + 3 em D# = D#)
    void testTomDestino_1() {
        assertEquals("D#", transpose("C", 3, "D#"));
    }

    @Test // Caso 24: Tom de destino com b força bemol (C + 6 em Gb = Gb)
    void testTomDestino_2() {
        assertEquals("Gb", transpose("C", 6, "Gb"));
    }

    @Test // Caso 25: Tom natural da lista de sustenidos (E) força sustenido
    void testTomDestino_3() {
        assertEquals("F#", transpose("D", 4, "E"));
    }

    @Test // Caso 26: Tom natural fora da lista (F) força bemol
    void testTomDestino_4() {
        assertEquals("Bb", transpose("G", 3, "F"));
    }

    @Test // Caso 27: Tom menor da lista (Bm) força sustenido
    void testTomDestino_5() {
        assertEquals("F#", transpose("E", 2, "Bm"));
    }

    @Test // Caso 28: Tom menor fora da lista (Fm) força bemol
    void testTomDestino_6() {
        assertEquals("Ab", transpose("F", 3, "Fm"));
    }

    @Test // Caso 29: Grafia forçada mantém o sufixo (C#m7 + 2 em F = Ebm7)
    void testTomDestino_7() {
        assertEquals("Ebm7", transpose("C#m7", 2, "F"));
    }

    // ---------------------------------------------------------------
    // Item 6: Grafia padrão sem tom de destino
    // ---------------------------------------------------------------

    @Test // Caso 30: Tabela interna: C#, Eb, F#, Ab, Bb
    void testGrafiaPadrao_1() {
        assertEquals("C#", transpose("C", 1, null));
        assertEquals("Eb", transpose("C", 3, null));
        assertEquals("F#", transpose("C", 6, null));
        assertEquals("Ab", transpose("C", 8, null));
        assertEquals("Bb", transpose("C", 10, null));
    }

    // ---------------------------------------------------------------
    // Item 7: Coerência do baixo com o acorde principal
    // ---------------------------------------------------------------

    @Test // Caso 31: Sem tom de destino, baixo segue a grafia (sustenido) do acorde principal
    void testBaixoCoerente_1() {
        assertEquals("F#/A#", transpose("C/E", 6, null));
    }

    @Test // Caso 32: Com tom bemol, acorde e baixo ficam em bemol
    void testBaixoCoerente_2() {
        assertEquals("Gb/Bb", transpose("C/E", 6, "Gb"));
    }

    @Test // Caso 33: Acorde principal em bemol converte baixo sustenido para natural equivalente
    void testBaixoCoerente_3() {
        assertEquals("Bb/D", transpose("A/C#", 1, null));
    }

    // ---------------------------------------------------------------
    // Item 8: Entradas nulas e vazias
    // ---------------------------------------------------------------

    @Test // Caso 34: Acorde nulo retorna nulo sem exceção
    void testNulo_1() {
        assertNull(transpose(null, 2, null));
    }

    @Test // Caso 35: String vazia retorna vazia sem exceção
    void testNulo_2() {
        assertEquals("", transpose("", 2, null));
    }

    // ---------------------------------------------------------------
    // Item 9: Casos de limite (notação alternativa e barra sem acorde)
    // ---------------------------------------------------------------

    @Test // Caso 36: Nota H (notação alemã) é lida como B: H + 2 = C#.
          // Oráculo: LineTypeChecker aceita H como cifra válida, então o transpositor precisa aceitá-la.
          // Defeito D-1: na primeira execução retornou "Bb". Corrigido junto com D-9 (nota H e letra inválida).
    void testLimite_1() {
        assertEquals("C#", transpose("H", 2, null));
    }

    @Test // Caso 37: Bemol Unicode (♭) equivale a "b": B♭ + 2 = C.
          // Oráculo: LineTypeChecker aceita ♭ como cifra válida, então o transpositor precisa aceitá-lo.
          // Defeito D-2: na primeira execução retornou "C#♭". Corrigido com a normalização dos acidentes (D-2, D-3, D-7).
    void testLimite_2() {
        assertEquals("C", transpose("B♭", 2, null));
    }

    @Test // Caso 38: Sustenido Unicode (♯) equivale a "#": E♯ (= F) + 2 = G.
          // Oráculo: LineTypeChecker aceita ♯ como cifra válida, então o transpositor precisa aceitá-lo.
          // Defeito D-3: na primeira execução retornou "F#♯". Corrigido com a normalização dos acidentes (D-2, D-3, D-7).
    void testLimite_3() {
        assertEquals("G", transpose("E♯", 2, null));
    }

    @Test // Caso 39: Barra sem baixo ("C/") é tratada como "C": C/ + 2 = D, sem exceção.
          // Oráculo: requisito de robustez — entrada malformada não pode lançar exceção.
          // Defeito D-4: na primeira execução lançou ArrayIndexOutOfBoundsException. Corrigido com o tratamento da barra (D-4, D-5, D-8).
    void testLimite_4() {
        assertEquals("D", assertDoesNotThrow(() -> transpose("C/", 2, null)));
    }

    @Test // Caso 40: Entrada composta só pela barra ("/") não lança exceção e devolve "".
          // Oráculo: requisito de robustez — entrada malformada não pode lançar exceção.
          // Defeito D-5: na primeira execução lançou ArrayIndexOutOfBoundsException. Corrigido com o tratamento da barra (D-4, D-5, D-8).
    void testLimite_5() {
        assertEquals("", assertDoesNotThrow(() -> transpose("/", 2, null)));
    }

    // ---------------------------------------------------------------
    // Item 10: Faixas de semitons (classes de equivalência e valor limite)
    // Partições: < -12 | -12..-1 | 0 | 1..11 | >= 12 | extremos de int
    // ---------------------------------------------------------------

    @Test // Caso 41: Logo abaixo de -12 (C - 13 = B)
    void testFaixaSemitons_1() {
        assertEquals("B", transpose("C", -13, null));
    }

    @Test // Caso 42: Limite inferior da faixa negativa curta (C - 11 = C#)
    void testFaixaSemitons_2() {
        assertEquals("C#", transpose("C", -11, null));
    }

    @Test // Caso 43: Limite superior da faixa positiva curta (C + 11 = B)
    void testFaixaSemitons_3() {
        assertEquals("B", transpose("C", 11, null));
    }

    @Test // Caso 44: Logo acima de 12 (C + 13 = C#)
    void testFaixaSemitons_4() {
        assertEquals("C#", transpose("C", 13, null));
    }

    @Test // Caso 45: Múltiplos de oitava (+24 e -24) retornam o mesmo acorde
    void testFaixaSemitons_5() {
        assertEquals("C", transpose("C", 24, null));
        assertEquals("C", transpose("C", -24, null));
    }

    @Test // Caso 46: Menor int possível (Integer.MIN_VALUE ≡ +4 mod 12 → C vira E)
    void testFaixaSemitons_6() {
        assertEquals("E", transpose("C", Integer.MIN_VALUE, null));
    }

    @Test // Caso 47: Maior int possível (Integer.MAX_VALUE ≡ +7 mod 12): C vira G.
          // Oráculo: teoria musical — transpor n semitons equivale a transpor n mod 12.
          // Defeito D-6: na primeira execução retornou "Eb". Corrigido com Math.floorMod e redução prévia dos semitons.
    void testFaixaSemitons_7() {
        assertEquals("G", transpose("C", Integer.MAX_VALUE, null));
    }

    // ---------------------------------------------------------------
    // Item 11: Tabela de decisão da grafia pelo tom de destino
    // (tom sustenido/bemol × resultado sustenido/bemol/natural)
    // ---------------------------------------------------------------

    @Test // Caso 48: Tom sustenido (E) + resultado bemol (Ab) → converte para G#
    void testDecisaoGrafia_1() {
        assertEquals("G#", transpose("C", 8, "E"));
    }

    @Test // Caso 49: Tom sustenido (D) + resultado natural fora da lista (F) → mantém F
    void testDecisaoGrafia_2() {
        assertEquals("F", transpose("C", 5, "D"));
    }

    @Test // Caso 50: Tom bemol (F) + resultado sustenido (C#) → converte para Db
    void testDecisaoGrafia_3() {
        assertEquals("Db", transpose("C", 1, "F"));
    }

    @Test // Caso 51: Tom menor da lista (Am) + resultado bemol (Bb) → converte para A#
    void testDecisaoGrafia_4() {
        assertEquals("A#", transpose("C", 10, "Am"));
    }

    @Test // Caso 52: Tom natural da lista (C) + resultado sustenido (C#) → mantém C#
    void testDecisaoGrafia_5() {
        assertEquals("C#", transpose("C", 1, "C"));
    }

    // ---------------------------------------------------------------
    // Item 12: Baixo invertido — caminhos complementares
    // ---------------------------------------------------------------

    @Test // Caso 53: Acorde principal bemol converte baixo C# para Db (A/C + 1 = Bb/Db)
    void testBaixoComplementar_1() {
        assertEquals("Bb/Db", transpose("A/C", 1, null));
    }

    @Test // Caso 54: Acorde principal bemol converte baixo F# para Gb (D/F + 1 = Eb/Gb)
    void testBaixoComplementar_2() {
        assertEquals("Eb/Gb", transpose("D/F", 1, null));
    }

    @Test // Caso 55: Transposição negativa com volta no ciclo também no baixo (C/A - 5 = G/E)
    void testBaixoComplementar_3() {
        assertEquals("G/E", transpose("C/A", -5, null));
    }

    @Test // Caso 56: Sufixo no baixo é preservado (C/Em7 + 2 = D/F#m7)
    void testBaixoComplementar_4() {
        assertEquals("D/F#m7", transpose("C/Em7", 2, null));
    }

    // ---------------------------------------------------------------
    // Item 13: Normalização — casos complementares
    // ---------------------------------------------------------------

    @Test // Caso 57: D# é normalizado para Eb
    void testNormalizacaoComplementar_1() {
        assertEquals("Eb", transpose("D#", 0, null));
    }

    @Test // Caso 58: Minúscula com sustenido e sufixo (c#m + 2 = Ebm)
    void testNormalizacaoComplementar_2() {
        assertEquals("Ebm", transpose("c#m", 2, null));
    }

    // ---------------------------------------------------------------
    // Item 14: Entradas inválidas e notação alternativa — complementares
    // ---------------------------------------------------------------

    @Test // Caso 59: Bemol digitado em maiúscula ("CB" = Cb = B): CB + 2 = C#.
          // Oráculo: o próprio código aceita 'B' maiúsculo como bemol na 2ª posição, então "CB" deve ser Cb.
          // Defeito D-7: na primeira execução retornou "Bb". Corrigido com a normalização dos acidentes (D-2, D-3, D-7).
    void testInvalido_1() {
        assertEquals("C#", transpose("CB", 2, null));
    }

    @Test // Caso 60: Só o baixo ("/G"): o baixo é transposto, /G + 2 = /A.
          // Oráculo: requisito de robustez — entrada malformada não pode ser corrompida
          // silenciosamente (o baixo não pode ser descartado).
          // Defeito D-8: na primeira execução retornou "" (o baixo era descartado). Corrigido com o tratamento da barra (D-4, D-5, D-8).
    void testInvalido_2() {
        assertEquals("/A", transpose("/G", 2, null));
    }

    @Test // Caso 61: Letra fora de A–G ("X") volta inalterada.
          // Oráculo: requisito de robustez — entrada malformada não pode ser corrompida
          // silenciosamente (letra inválida volta inalterada).
          // Defeito D-9: na primeira execução retornou "Bb". Corrigido junto com D-1 (nota H e letra inválida).
    void testInvalido_3() {
        assertEquals("X", transpose("X", 2, null));
    }

    // ---------------------------------------------------------------
    // Item 15: Caminhos introduzidos pelas correções
    // ---------------------------------------------------------------

    @Test // Caso 62: Baixo com letra fora de A–G volta inalterado e o acorde principal é transposto.
          // Oráculo: requisito de robustez (letra inválida volta inalterada; o baixo não é descartado).
          // Criado porque a correção de D-9 introduziu o caminho "baixo não reconhecido".
    void testCorrecao_1() {
        assertEquals("D/X", transpose("C/X", 2, null));
    }
}
