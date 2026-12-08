package org.quelea.data.chord;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.quelea.data.displayable.SongDisplayable;
import org.quelea.data.displayable.TextSection;
import org.quelea.services.utils.LineTypeChecker;
import org.quelea.services.utils.QueleaProperties;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Teste de integração da transposição de cifras, sem dublês.
 *
 * Integra os componentes reais LineTypeChecker (classifica cada linha), ChordLineTransposer
 * (quebra a linha em cifras e preserva os espaços), ChordTransposer (transpõe cada cifra) e
 * SongDisplayable (modelo da música, que separa seções, letra e cifras). O fluxo
 * {@link #transporMusica} reproduz o laço de BasicSongPanel.transposeSong, que só é
 * acessível pela janela principal e é coberto pelo E2E (TransposeSongE2ETest).
 */
@Tag("integracao")
@DisplayName("Integração ChordTransposer: LineTypeChecker + ChordLineTransposer + SongDisplayable")
class TesteIntegracaoChordTransposer {

    @TempDir
    static Path pastaUsuario;

    /** "Amazing Grace" (domínio público) em G, com títulos de seção, cifras e letra intercaladas. */
    private static final String MUSICA_EM_G = String.join("\n",
            "Verse 1",
            "G          G7       C        G",
            "Amazing grace how sweet the sound",
            "G                   D",
            "That saved a wretch like me",
            "",
            "Verse 2",
            "G        G7         C          G",
            "I once was lost but now am found",
            "G            D          G",
            "Was blind but now I see");

    @BeforeAll
    static void iniciarPropriedades() {
        QueleaProperties.init(pastaUsuario.toString());
    }

    /** Mesmo laço de BasicSongPanel.transposeSong: só as linhas de cifra passam pelo transpositor. */
    private static String transporMusica(String letra, int semitons, String novoTom) {
        StringBuilder novaLetra = new StringBuilder();
        for (String linha : letra.split("\n", -1)) {
            if (new LineTypeChecker(linha).getLineType() == LineTypeChecker.Type.CHORDS) {
                novaLetra.append(new ChordLineTransposer(linha).transpose(semitons, novoTom));
            } else {
                novaLetra.append(linha);
            }
            novaLetra.append('\n');
        }
        return novaLetra.substring(0, novaLetra.length() - 1);
    }

    private static boolean ehCifra(String linha) {
        return new LineTypeChecker(linha).getLineType() == LineTypeChecker.Type.CHORDS;
    }

    /** Colunas em que começa cada cifra da linha. */
    private static List<Integer> colunasDasCifras(String linha) {
        List<Integer> colunas = new ArrayList<>();
        for (int i = 0; i < linha.length(); i++) {
            if (!Character.isWhitespace(linha.charAt(i)) && (i == 0 || Character.isWhitespace(linha.charAt(i - 1)))) {
                colunas.add(i);
            }
        }
        return colunas;
    }

    @Test
    @DisplayName("I1: só as linhas de cifra mudam; letra e títulos ficam intactos (G → A)")
    void somenteLinhasDeCifraMudam() {
        String transposta = transporMusica(MUSICA_EM_G, 2, "A");

        String[] antes = MUSICA_EM_G.split("\n", -1);
        String[] depois = transposta.split("\n", -1);
        assertEquals(antes.length, depois.length, "O número de linhas deve ser preservado");
        int linhasDeCifra = 0;
        for (int i = 0; i < antes.length; i++) {
            if (ehCifra(antes[i])) {
                linhasDeCifra++;
                assertNotEquals(antes[i], depois[i], "A linha de cifra " + i + " deveria mudar");
                assertTrue(ehCifra(depois[i]), "A linha " + i + " continua sendo de cifras");
            } else {
                assertEquals(antes[i], depois[i], "A linha de letra/título " + i + " não pode mudar");
            }
        }
        assertEquals(4, linhasDeCifra);
        assertEquals("A          A7       D        A", depois[1]);
        assertEquals("A            E          A", depois[9]);
    }

    @Test
    @DisplayName("I2: alinhamento preservado quando as cifras mantêm o tamanho (G → A)")
    void alinhamentoPreservado() {
        String[] antes = MUSICA_EM_G.split("\n", -1);
        String[] depois = transporMusica(MUSICA_EM_G, 2, "A").split("\n", -1);
        for (int i = 0; i < antes.length; i++) {
            if (ehCifra(antes[i])) {
                assertEquals(colunasDasCifras(antes[i]), colunasDasCifras(depois[i]),
                        "Cada cifra deve continuar sobre a mesma sílaba na linha " + i);
            }
        }
    }

    @Test
    @DisplayName("I3: grafia coerente com o tom de destino (bemóis em Eb, sustenidos em E)")
    void grafiaCoerenteComTom() {
        String musicaEmC = String.join("\n",
                "C        Am       F    G   E/G#",
                "Linha de letra qualquer");

        String emEb = transporMusica(musicaEmC, 3, "Eb");
        String cifrasEb = emEb.split("\n")[0];
        assertEquals("Eb        Cm       Ab    Bb   G/B", cifrasEb);
        assertFalse(cifrasEb.contains("#"), "Em Eb (tom bemol) não deve haver sustenidos: " + cifrasEb);

        String emE = transporMusica(musicaEmC, 4, "E");
        String cifrasE = emE.split("\n")[0];
        assertEquals("E        C#m       A    B   G#/C", cifrasE);
        assertFalse(cifrasE.matches(".*[A-G]b.*"), "Em E (tom sustenido) não deve haver bemóis: " + cifrasE);
        assertEquals("Linha de letra qualquer", emE.split("\n")[1]);
    }

    @Test
    @DisplayName("I4: cifras com H, ♭ e ♯ aceitas pelo LineTypeChecker são transpostas pela linha")
    // Reprovado na primeira execução: defeitos D-1 a D-3 (ChordTransposer) e D-10 (ChordLineTransposer).
    void notacaoAlternativaNaLinha() {
        String linha = "H    B♭    E♯m";
        assertTrue(ehCifra(linha), "O LineTypeChecker aceita H, ♭ e ♯ como cifras");

        assertEquals("C#    C    Gm", new ChordLineTransposer(linha).transpose(2, null));
    }

    @Test
    @DisplayName("I5: SongDisplayable recarregado com a letra transposta mantém seções e letra")
    void songDisplayableMantemSecoesELetra() {
        SongDisplayable original = new SongDisplayable("Amazing Grace", "John Newton");
        original.setLyrics(MUSICA_EM_G);

        String letraComCifras = original.getLyrics(true, false, false).replace("<>", " ");
        SongDisplayable transposta = new SongDisplayable("Amazing Grace", "John Newton");
        transposta.setLyrics(transporMusica(letraComCifras, 2, "A"));

        TextSection[] secoesAntes = original.getSections();
        TextSection[] secoesDepois = transposta.getSections();
        assertEquals(2, secoesDepois.length);
        for (int i = 0; i < secoesAntes.length; i++) {
            assertEquals(secoesAntes[i].getTitle(), secoesDepois[i].getTitle());
            assertArrayEquals(secoesAntes[i].getText(false, false), secoesDepois[i].getText(false, false),
                    "A letra (sem cifras) da seção " + i + " não pode mudar");
        }
        String[] comCifras = secoesDepois[0].getText(true, false);
        assertEquals("A          A7       D        A", comCifras[0].stripTrailing());
    }

    @Test
    @DisplayName("I6: linha de cifras entre parênteses e com \"x2\" é transposta sem corromper a linha (issue #3)")
    // Reprovado na primeira execução (issue #3); corrigido em fix(ChordLineTransposer).
    void linhaComParentesesERepeticao() {
        String linhaDeCifras = "   ( Am   E   F )   x2";
        String musica = String.join("\n", "Chorus", linhaDeCifras, "Glória, glória, aleluia");
        assertTrue(ehCifra(linhaDeCifras), "O LineTypeChecker aceita parênteses e x2 numa linha de cifras");

        String[] depois = transporMusica(musica, 3, "Cm").split("\n", -1);
        assertEquals("Chorus", depois[0]);
        assertEquals("   ( Cm   G   Ab )   x2", depois[1]);
        assertEquals("Glória, glória, aleluia", depois[2]);
    }
}
