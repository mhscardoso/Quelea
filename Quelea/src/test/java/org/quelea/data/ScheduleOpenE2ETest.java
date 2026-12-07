package org.quelea.data;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.ListView;
import javafx.stage.Window;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import org.quelea.data.displayable.TimerDisplayable;
import org.quelea.services.utils.QueleaProperties;
import org.quelea.windows.main.Main;
import org.quelea.windows.main.QueleaApp;
import org.quelea.windows.main.schedule.ScheduleList;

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

class ScheduleOpenE2ETest {

    private static Path pastaDadosE2E;

    private static Application aplicacao;
    private static FxRobot robo;
    private static Path pastaUsuario;
    private static Path arquivoAgenda;

    @BeforeAll
    static void iniciarAplicacao() throws Exception {
        pastaDadosE2E = Path.of("build", "systemTest-data")
        .toAbsolutePath()
        .normalize();

    Files.createDirectories(pastaDadosE2E);

    pastaUsuario = Files.createDirectories(
            pastaDadosE2E.resolve("usuario-quelea"));

    arquivoAgenda = pastaDadosE2E.resolve("agenda-e2e.qsch");

        // Cria a configuração inicial do Quelea.
        QueleaProperties.init(pastaUsuario.toString());

        // Desativa recursos que podem atrapalhar a execução automatizada.
        configurarPropriedades();

        // Recarrega as propriedades já modificadas.
        QueleaProperties.init(pastaUsuario.toString());

        // Cria um arquivo real de programação para o teste abrir.
        criarAgendaDeTeste();

        // A inicialização do Quelea pode levar mais tempo que uma janela simples.
        FxToolkit.toolkitContext().setLaunchTimeoutInMillis(120_000);
        FxToolkit.toolkitContext().setSetupTimeoutInMillis(120_000);

        FxToolkit.registerPrimaryStage();

        // Inicia a aplicação real passando o caminho do arquivo .qsch.
        aplicacao = FxToolkit.setupApplication(
                Main.class,
                "--userhome=" + pastaUsuario.toAbsolutePath(),
                arquivoAgenda.toAbsolutePath().toString()
        );

        robo = new FxRobot();
    }

    @Test
    void deveAbrirAgendaNaInicializacaoEExibirItensNaJanelaPrincipal()
            throws Exception {

        // Aguarda o processamento da abertura assíncrona da agenda.
        WaitForAsyncUtils.waitFor(
                90,
                TimeUnit.SECONDS,
                ScheduleOpenE2ETest::agendaFoiCarregada
        );

        ScheduleList listaDaAgenda = FxToolkit.setupFixture(() ->
                QueleaApp.get()
                        .getMainWindow()
                        .getMainPanel()
                        .getSchedulePanel()
                        .getScheduleList()
        );

        assertNotNull(listaDaAgenda);

        // Confere se a lista real da interface está preenchida.
        ListView<?> listaVisual = listaDaAgenda.getListView();

        assertEquals(
                2,
                FxToolkit.setupFixture(() -> listaVisual.getItems().size())
        );

        // Confere se a janela principal está efetivamente aberta.
        Window janelaPrincipal = FxToolkit.setupFixture(
                () -> QueleaApp.get().getMainWindow()
        );

        assertTrue(FxToolkit.setupFixture(janelaPrincipal::isShowing));

        // O TestFX localiza o componente na janela real da aplicação.
        robo.targetWindow(janelaPrincipal);

        assertTrue(
                robo.lookup(".list-view").queryAll().contains(listaVisual),
                "A lista da programação deveria estar presente na interface."
        );

        // Confere os dados que chegaram à programação exibida.
        Schedule agendaExibida = FxToolkit.setupFixture(
                listaDaAgenda::getSchedule
        );

        assertEquals(2, agendaExibida.getSize());

        TimerDisplayable primeiro = assertInstanceOf(
                TimerDisplayable.class,
                agendaExibida.getDisplayable(0)
        );

        TimerDisplayable segundo = assertInstanceOf(
                TimerDisplayable.class,
                agendaExibida.getDisplayable(1)
        );

        assertEquals("Primeiro timer E2E", primeiro.getName());
        assertEquals("Segundo timer E2E", segundo.getName());
    }

    private static boolean agendaFoiCarregada() throws Exception {
        return FxToolkit.setupFixture(() -> {
            if (QueleaApp.get().getMainWindow() == null) {
                return false;
            }

            ScheduleList lista = QueleaApp.get()
                    .getMainWindow()
                    .getMainPanel()
                    .getSchedulePanel()
                    .getScheduleList();

            return lista.getSchedule().getSize() == 2
                    && lista.getListView().getItems().size() == 2;
        });
    }

    private static void criarAgendaDeTeste() {
        Schedule agenda = new Schedule();

        agenda.add(new TimerDisplayable(
                "Primeiro timer E2E",
                120,
                "Começa em",
                "Aguarde",
                ThemeDTO.DEFAULT_THEME
        ));

        agenda.add(new TimerDisplayable(
                "Segundo timer E2E",
                300,
                "Começa em",
                "Participe",
                ThemeDTO.DEFAULT_THEME
        ));

        agenda.setFile(arquivoAgenda.toFile());

        assertTrue(
                agenda.writeToFile(),
                "O arquivo de programação usado no teste deveria ser criado."
        );
    }

    private static void configurarPropriedades() throws IOException {
        Path arquivoPropriedades = pastaUsuario.resolve("quelea.properties");

        Properties propriedades = new Properties();

        if (Files.exists(arquivoPropriedades)) {
            try (InputStream entrada = Files.newInputStream(arquivoPropriedades)) {
                propriedades.load(entrada);
            }
        }

        propriedades.setProperty("disable.video", "true");
        propriedades.setProperty("single.monitor.warning", "false");
        propriedades.setProperty("check.update", "false");

        try (OutputStream saida = Files.newOutputStream(arquivoPropriedades)) {
            propriedades.store(saida, "Configuracao do teste E2E");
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