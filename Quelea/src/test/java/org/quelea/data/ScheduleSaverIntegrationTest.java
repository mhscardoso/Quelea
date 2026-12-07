package org.quelea.data;

import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;
import org.quelea.data.displayable.TimerDisplayable;
import org.quelea.services.utils.QueleaProperties;
import org.quelea.windows.main.QueleaApp;
import org.quelea.windows.main.StatusPanel;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ScheduleSaverIntegrationTest {

    @TempDir
    Path pasta;

    @BeforeAll
    static void inicializar() {
        QueleaProperties.init(System.getProperty("user.home"));
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // JavaFX já inicializado.
        }
    }

    @Test
    void deveSalvarERecarregarAgendaComTimer() {
        File arquivo = pasta.resolve("agenda.qsch").toFile();
        Schedule original = new Schedule();
        original.add(criarTimer("Contagem inicial", 300));
        original.setFile(arquivo);
        assertTrue(original.isModified());

        salvar(original);

        assertTrue(arquivo.isFile());
        assertFalse(original.isModified());

        Schedule carregada = Schedule.fromFile(arquivo);

        assertNotNull(carregada);
        assertEquals(arquivo, carregada.getFile());
        assertFalse(carregada.isModified());
        assertEquals(1, carregada.getSize());

        TimerDisplayable timer = assertInstanceOf(
                TimerDisplayable.class, carregada.getDisplayable(0));
        assertEquals("Contagem inicial", timer.getName());
        assertEquals(300, timer.getSeconds());
        assertEquals("Começa em", timer.getPretext());
        assertEquals("Aguarde & participe", timer.getPosttext());
        assertEquals(-1, timer.getTheme().getTextPosition());
        assertEquals(0, timer.getTheme().getTextAlignment());
    }

    @Test
    void devePreservarOrdemDosItensAoSalvarERecarregar() {
        File arquivo = pasta.resolve("ordem.qsch").toFile();
        Schedule original = new Schedule();
        original.add(criarTimer("Primeiro", 60));
        original.add(criarTimer("Segundo", 120));
        original.setFile(arquivo);

        salvar(original);

        Schedule carregada = Schedule.fromFile(arquivo);

        assertNotNull(carregada);
        assertEquals(2, carregada.getSize());
        assertEquals("Primeiro",
                ((TimerDisplayable) carregada.getDisplayable(0)).getName());
        assertEquals("Segundo",
                ((TimerDisplayable) carregada.getDisplayable(1)).getName());
    }

    @Test
    void deveSalvarERecarregarAgendaVazia() {
        File arquivo = pasta.resolve("vazia.qsch").toFile();
        Schedule original = new Schedule();
        original.setFile(arquivo);

        salvar(original);

        Schedule carregada = Schedule.fromFile(arquivo);
        assertNotNull(carregada);
        assertTrue(carregada.isEmpty());
    }

    @Test
    void deveInformarFalhaQuandoPastaNaoExiste() {
        File arquivo = pasta.resolve("nao-existe").resolve("agenda.qsch").toFile();
        Schedule original = new Schedule();
        original.add(criarTimer("Contagem", 60));
        original.setFile(arquivo);

        salvar(original, false);

        assertFalse(arquivo.exists());
        assertTrue(original.isModified());
    }

    @Test
    void naoDeveCarregarArquivoInexistente() {
        assertNull(Schedule.fromFile(pasta.resolve("sumiu.qsch").toFile()));
    }

    @Test
    void naoDeveCarregarArquivoCorrompido() throws IOException {
        Path arquivo = Files.writeString(
                pasta.resolve("corrompido.qsch"), "isto nao e um zip");

        assertNull(Schedule.fromFile(arquivo.toFile()));
    }

    private static TimerDisplayable criarTimer(String nome, int segundos) {
        return new TimerDisplayable(nome, segundos, "Começa em",
                "Aguarde & participe", ThemeDTO.DEFAULT_THEME);
    }

    /** Salva com o ScheduleSaver real; somente a interface gráfica é simulada. */
    private static void salvar(Schedule agenda) {
        salvar(agenda, true);
    }

    private static void salvar(Schedule agenda, boolean sucessoEsperado) {
        QueleaApp app = mock(QueleaApp.class, RETURNS_DEEP_STUBS);
        StatusPanel status = mock(StatusPanel.class);
        SaveCallback callback = mock(SaveCallback.class);
        when(app.getMainWindow().getMainPanel().getSchedulePanel()
                .getScheduleList().getSchedule()).thenReturn(agenda);
        when(app.getStatusGroup().addPanel(anyString())).thenReturn(status);

        try (MockedStatic<QueleaApp> appMock = mockStatic(QueleaApp.class)) {
            appMock.when(QueleaApp::get).thenReturn(app);

            new ScheduleSaver().saveSchedule(false, callback);

            verify(callback, timeout(5000)).saved(sucessoEsperado);
            verify(status, timeout(5000)).done();
        }
    }
}