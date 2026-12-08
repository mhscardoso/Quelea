package org.quelea.data.chord;

import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários de ChordLineTransposer com ChordTransposer isolado pelo Mockito.
 *
 * ChordTransposer é uma classe de domínio pura (sem colaboradores externos), por isso
 * seus próprios testes não usam dublês. Para demonstrar o isolamento, aqui o
 * ChordTransposer é substituído por um dublê (MockedConstruction): cada acorde
 * "transposto" vira "[acorde]". Assim, os testes verificam só a responsabilidade do
 * ChordLineTransposer, que é separar a linha em acordes, repassar semitons e tom e
 * preservar os espaços entre os acordes.
 */
public class ChordLineTransposerTest {

    /** Cria o dublê: cada acorde "transposto" vira "[acorde]". */
    private MockedConstruction<ChordTransposer> mockTransposer() {
        return mockConstruction(ChordTransposer.class, (mock, context) -> {
            String chord = (String) context.arguments().get(0);
            when(mock.transpose(anyInt(), any())).thenReturn("[" + chord + "]");
        });
    }

    @Test // Caso M1: Cada acorde da linha é delegado ao ChordTransposer, com espaços preservados
    void testDelegacao_1() {
        try (MockedConstruction<ChordTransposer> mocked = mockTransposer()) {
            String result = new ChordLineTransposer("C  G").transpose(2, "D");

            assertEquals("[C]  [G]", result);
            // Só os acordes C e G são delegados. Antes da correção da issue #3, o split("\s+")
            // criava também um ChordTransposer para o token vazio do início da linha (eram 3).
            assertEquals(2, mocked.constructed().size());
        }
    }

    @Test // Caso M2: Semitons e tom de destino são repassados sem alteração a cada acorde
    void testDelegacao_2() {
        try (MockedConstruction<ChordTransposer> mocked = mockTransposer()) {
            new ChordLineTransposer("Am F").transpose(-3, "Gm");

            for (ChordTransposer transposer : mocked.constructed()) {
                verify(transposer, times(1)).transpose(-3, "Gm");
            }
        }
    }

    @Test // Caso M3: Tom de destino nulo é repassado como nulo
    void testDelegacao_3() {
        try (MockedConstruction<ChordTransposer> mocked = mockTransposer()) {
            new ChordLineTransposer("E").transpose(5, null);

            List<ChordTransposer> constructed = mocked.constructed();
            verify(constructed.get(constructed.size() - 1)).transpose(eq(5), isNull());
        }
    }

    @Test // Caso M4: Linha que começa com espaços mantém a indentação original
    void testIndentacao() {
        try (MockedConstruction<ChordTransposer> ignored = mockTransposer()) {
            assertEquals("  [Am]   [F]", new ChordLineTransposer("  Am   F").transpose(1, null));
        }
    }

    @Test // Caso M5: Acorde com baixo (C/E) chega inteiro ao ChordTransposer, sem ser quebrado na barra
    void testAcordeComBaixo() {
        try (MockedConstruction<ChordTransposer> ignored = mockTransposer()) {
            assertEquals("[C/E] [G]", new ChordLineTransposer("C/E G").transpose(2, null));
        }
    }
}
