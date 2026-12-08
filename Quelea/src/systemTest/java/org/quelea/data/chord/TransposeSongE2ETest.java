package org.quelea.data.chord;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import org.quelea.services.languages.LabelGrabber;
import org.quelea.services.utils.QueleaProperties;
import org.quelea.windows.main.Main;
import org.quelea.windows.main.QueleaApp;
import org.quelea.windows.main.actionhandlers.NewSongActionHandler;
import org.quelea.windows.newsong.SongEntryWindow;

import org.testfx.api.FxRobot;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Teste E2E (sistema) da transposição de cifras pela interface do Quelea.
 *
 * Inicia a aplicação real (Main), abre o editor de música pelo mesmo handler do
 * botão "Nova música", e o robô do TestFX clica no botão de transpor, escolhe o novo
 * tom no ComboBox do TransposeDialog e confirma. Verifica, na própria interface, que
 * as linhas de cifra e o campo de tom foram atualizados e que a letra ficou intacta.
 *
 * Executar: bash dev.sh systemTest --tests 'org.quelea.data.chord.TransposeSongE2ETest'
 */
@Tag("sistema")
class TransposeSongE2ETest {

    /** Trecho de "Amazing Grace" (domínio público) em G, com cifras sobre a letra. */
    private static final String LETRA_EM_G = String.join("\n",
            "G          G7       C        G",
            "Amazing grace how sweet the sound",
            "G         Em       D/F#  D",
            "That saved a wretch like me");

    /** A mesma música transposta +2 semitons (G → A), conferida à mão. */
    private static final String LETRA_EM_A = String.join("\n",
            "A          A7       D        A",
            "Amazing grace how sweet the sound",
            "A         F#m       E/G#  E", // Em → F#m: o espaço seguinte é mantido, então as cifras à direita andam 1 coluna
            "That saved a wretch like me");

    private static Application aplicacao;
    private static FxRobot robo;

    @BeforeAll
    static void iniciarAplicacao() throws Exception {
        Path pastaDados = Path.of("build", "systemTest-chord-data").toAbsolutePath().normalize();
        Path pastaUsuario = Files.createDirectories(pastaDados.resolve("usuario-quelea"));

        QueleaProperties.init(pastaUsuario.toString());
        configurarPropriedades(pastaUsuario);
        QueleaProperties.init(pastaUsuario.toString());

        FxToolkit.toolkitContext().setLaunchTimeoutInMillis(120_000);
        FxToolkit.toolkitContext().setSetupTimeoutInMillis(120_000);
        FxToolkit.registerPrimaryStage();
        aplicacao = FxToolkit.setupApplication(Main.class,
                "--userhome=" + pastaUsuario.toAbsolutePath());
        robo = new FxRobot();

        WaitForAsyncUtils.waitFor(120, TimeUnit.SECONDS, () -> FxToolkit.setupFixture(() ->
                QueleaApp.get().getMainWindow() != null && QueleaApp.get().getMainWindow().isShowing()));
        WaitForAsyncUtils.waitForFxEvents();
        // Fecha avisos informativos da inicialização (ex.: primeira execução), que são
        // modais e bloqueariam os cliques no editor.
        FxToolkit.setupFixture(() -> Window.getWindows().stream()
                .filter(w -> w instanceof org.javafx.dialog.Dialog && w.isShowing())
                .toList()
                .forEach(w -> {
                    System.out.println("Fechando aviso de inicializacao: " + ((org.javafx.dialog.Dialog) w).getTitle());
                    ((org.javafx.dialog.Dialog) w).hide();
                }));
    }

    @Test
    void deveTransporMusicaPeloTransposeDialogEAtualizarCifrasETom() throws Exception {
        // 1) Abre o editor de música, como o botão "Nova música" da barra principal.
        SongEntryWindow editor = FxToolkit.setupFixture(() -> {
            new NewSongActionHandler().handle(null);
            return QueleaApp.get().getMainWindow().getSongEntryWindow();
        });
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS, () -> FxToolkit.setupFixture(() -> editor.isShowing()));
        // No Windows, outra aplicação pode estar em primeiro plano; o editor fica por cima
        // para que os cliques reais do robô caiam nele.
        FxToolkit.setupFixture(() -> {
            editor.setAlwaysOnTop(true);
            editor.toFront();
            editor.requestFocus();
        });

        TextField campoTom = editor.getDetailedSongPanel().getKeyField();
        FxToolkit.setupFixture(() -> {
            editor.getBasicSongPanel().getTitleField().setText("Amazing Grace (E2E)");
            editor.getBasicSongPanel().getLyricsField().getTextArea().replaceText(LETRA_EM_G);
            campoTom.setText("G");
        });
        WaitForAsyncUtils.waitForFxEvents();

        // 2) Clica no botão real de transpor da barra de ferramentas da letra.
        String dicaTranspor = LabelGrabber.INSTANCE.getLabel("transpose.tooltip");
        Button botaoTranspor = robo.from(editor.getScene().getRoot())
                .lookup((Node n) -> n instanceof Button b && b.getTooltip() != null
                        && dicaTranspor.equals(b.getTooltip().getText()))
                .queryButton();
        robo.clickOn(botaoTranspor);

        // 3) O TransposeDialog abre com os tons possíveis a partir de G.
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS, () -> FxToolkit.setupFixture(() ->
                Window.getWindows().stream().anyMatch(w -> w instanceof TransposeDialog && w.isShowing())));
        Window dialogo = robo.window(w -> w instanceof TransposeDialog && w.isShowing());
        FxToolkit.setupFixture(() -> {
            ((TransposeDialog) dialogo).setAlwaysOnTop(true);
            dialogo.requestFocus();
        });
        robo.targetWindow(dialogo);

        ComboBox<String> comboTom = robo.from(dialogo.getScene().getRoot())
                .lookup(".combo-box").queryComboBox();
        assertEquals("Ab (+1)", FxToolkit.setupFixture(() -> comboTom.getSelectionModel().getSelectedItem()),
                "O diálogo deveria abrir sugerindo +1 semitom a partir de G.");

        // 4) Escolhe "A (+2)" clicando no ComboBox e no item da lista.
        robo.clickOn(comboTom);
        robo.clickOn("A (+2)");
        assertEquals("A (+2)", FxToolkit.setupFixture(() -> comboTom.getSelectionModel().getSelectedItem()));

        // 5) Confirma no botão "Transpor" do diálogo.
        String rotuloTranspor = LabelGrabber.INSTANCE.getLabel("transpose.label");
        robo.clickOn(robo.from(dialogo.getScene().getRoot())
                .lookup((Node n) -> n instanceof Button b && rotuloTranspor.equals(b.getText()))
                .queryButton());
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS, () -> FxToolkit.setupFixture(() -> !dialogo.isShowing()));
        WaitForAsyncUtils.waitForFxEvents();

        // 6) Verifica o resultado na interface: cifras e tom atualizados, letra intacta.
        String letraNaTela = FxToolkit.setupFixture(() ->
                editor.getBasicSongPanel().getLyricsField().getTextArea().getText());
        assertEquals(LETRA_EM_A, letraNaTela.stripTrailing());
        assertEquals("A", FxToolkit.setupFixture(() -> campoTom.getText()));

        String[] linhas = letraNaTela.split("\n");
        assertEquals("Amazing grace how sweet the sound", linhas[1]);
        assertEquals("That saved a wretch like me", linhas[3]);
    }

    private static void configurarPropriedades(Path pastaUsuario) throws IOException {
        Path arquivo = pastaUsuario.resolve("quelea.properties");
        Properties propriedades = new Properties();
        if (Files.exists(arquivo)) {
            try (InputStream entrada = Files.newInputStream(arquivo)) {
                propriedades.load(entrada);
            }
        }
        propriedades.setProperty("disable.video", "true");
        propriedades.setProperty("single.monitor.warning", "false");
        propriedades.setProperty("check.update", "false");
        try (OutputStream saida = Files.newOutputStream(arquivo)) {
            propriedades.store(saida, "Configuracao do teste E2E de transposicao");
        }
    }

    @AfterAll
    static void encerrarAplicacao() throws Exception {
        try {
            if (aplicacao != null && robo != null) {
                FxToolkit.cleanupAfterTest(robo, aplicacao);
            } else if (FxToolkit.isFXApplicationThreadRunning()) {
                FxToolkit.cleanupStages();
            }
        } finally {
            Platform.exit();
        }
    }
}
