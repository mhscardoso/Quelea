package org.quelea.data.chord;

import org.junit.jupiter.api.Test;
import org.quelea.services.utils.LineTypeChecker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes unitários de ChordLineTransposer com o ChordTransposer real (sem dublê),
 * para linhas de cifra com parênteses, hífens e marcações de repetição (issue #3).
 *
 * Oráculo: contrato com LineTypeChecker. Ele ignora "(", ")", "-" e marcações como
 * "x2" antes de validar a linha, então uma linha assim é uma linha de cifras válida.
 * O ChordLineTransposer precisa transpor só as cifras e manter esses símbolos
 * (e os espaços) exatamente onde estavam.
 *
 * Os testes usam tom de destino Cm (+3 a partir de Am), em que a grafia é bemol.
 *
 * P1 a P4 reprovaram na primeira execução (ver fase3-projeto-de-testes.md) e foram
 * corrigidos em fix(ChordLineTransposer), que passou a substituir só os tokens de
 * acorde da linha. P5 e P6 protegem comportamentos que a correção precisava manter.
 */
public class ChordLineTransposerParentesesTest {

    private static String transporLinha(String linha, int semitons, String novoTom) {
        assertTrue(new LineTypeChecker(linha).getLineType() == LineTypeChecker.Type.CHORDS,
                "Pré-condição: o LineTypeChecker aceita a linha como cifras: " + linha);
        return new ChordLineTransposer(linha).transpose(semitons, novoTom);
    }

    @Test // Caso P1 (issue #3): cifras entre parênteses, Am → Cm (+3)
    void testParenteses_1() {
        assertEquals("   ( Cm   G   Ab )", transporLinha("   ( Am   E   F )", 3, "Cm"));
    }

    @Test // Caso P2 (issue #3): quatro cifras entre parênteses, Am → Cm (+3)
    void testParenteses_2() {
        assertEquals("   ( Eb   Cm   G   Ab )", transporLinha("   ( C   Am   E   F )", 3, "Cm"));
    }

    @Test // Caso P3 (issue #3): parênteses colados nas cifras, sem espaço
    void testParenteses_3() {
        assertEquals("(Cm) G", transporLinha("(Am) E", 3, "Cm"));
    }

    @Test // Caso P4 (issue #3): hífen e marcação de repetição "x2" ficam intactos
    void testHifenERepeticao() {
        assertEquals("Cm - G   x2", transporLinha("Am - E   x2", 3, "Cm"));
    }

    @Test // Caso P5: marcação "//chords" no fim da linha é removida, como antes da correção
    void testMarcacaoChords() {
        assertEquals("D A", new ChordLineTransposer("C G//chords").transpose(2, null));
    }

    @Test // Caso P6 (D-10): ♭ e ♯ Unicode fazem parte da cifra e não vazam para os espaços
    void testAcidentesUnicode() {
        assertEquals("C#    C    Gm", transporLinha("H    B♭    E♯m", 2, null));
    }
}
