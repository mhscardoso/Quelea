package org.quelea.data;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.stage.FileChooser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.quelea.services.languages.LabelGrabber;
import org.quelea.services.utils.FileFilters;
import org.quelea.services.utils.QueleaProperties;
import org.quelea.services.utils.Utils;
import org.quelea.windows.main.QueleaApp;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ScheduleSaverCaminhosTest {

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
        // Carrega rótulos e filtros antes de simular QueleaProperties.
        LabelGrabber.INSTANCE.getLabel("saving.schedule");
        Objects.requireNonNull(FileFilters.SCHEDULE);
    }

    @Test
    void naoDeveSalvarQuandoSelecaoForCancelada() {
        Schedule schedule = mock(Schedule.class);
        QueleaProperties props = mock(QueleaProperties.class);
        SaveCallback callback = mock(SaveCallback.class);
        QueleaApp app = criarApp(schedule);

        try (MockedStatic<QueleaApp> appMock = mockStatic(QueleaApp.class);
             MockedStatic<QueleaProperties> propsMock = mockStatic(QueleaProperties.class);
             MockedConstruction<FileChooser> chooser = simularSeletor(null)) {
            appMock.when(QueleaApp::get).thenReturn(app);
            propsMock.when(QueleaProperties::get).thenReturn(props);

            new ScheduleSaver().saveSchedule(false, callback);

            verify(callback, timeout(3000)).saved(false);
            verify(schedule, never()).setFile(any());
            verify(schedule, never()).writeToFile();
            verify(props, never()).setLastScheduleFileDirectory(any());
        }
    }

    @Test
    void salvarComoDeveUsarUltimoDiretorioEIncluirExtensao() {
        File anterior = pasta.resolve("anterior.qsch").toFile();
        File escolhido = pasta.resolve("nova").toFile();
        File esperado = new File(escolhido.getAbsoluteFile() + ".qsch");
        Schedule schedule = mock(Schedule.class);
        when(schedule.getFile()).thenReturn(anterior);
        QueleaProperties props = criarPropriedades(pasta.toFile());
        SaveCallback callback = mock(SaveCallback.class);
        QueleaApp app = criarApp(schedule);

        try (MockedStatic<QueleaApp> appMock = mockStatic(QueleaApp.class);
             MockedStatic<QueleaProperties> propsMock = mockStatic(QueleaProperties.class);
             MockedConstruction<FileChooser> chooser = simularSeletor(escolhido)) {
            appMock.when(QueleaApp::get).thenReturn(app);
            propsMock.when(QueleaProperties::get).thenReturn(props);

            new ScheduleSaver().saveSchedule(true, callback);

            FileChooser seletor = chooser.constructed().get(0);
            verify(seletor).setInitialDirectory(pasta.toFile());
            verify(props).setLastScheduleFileDirectory(pasta.toFile());
            verify(schedule).setFile(esperado);
            // Espera pelo callback (não synchronized) antes de verificar o schedule,
            // para o verify com timeout não bloquear a thread de salvamento.
            verify(callback, timeout(3000)).saved(anyBoolean());
            verify(schedule).writeToFile();
        }
    }

    @Test
    void naoDeveDuplicarExtensaoNemDefinirDiretorioInexistente() {
        File escolhido = pasta.resolve("pronta.qsch").toFile();
        Schedule schedule = mock(Schedule.class);
        QueleaProperties props = criarPropriedades(null);
        QueleaApp app = criarApp(schedule);

        try (MockedStatic<QueleaApp> appMock = mockStatic(QueleaApp.class);
             MockedStatic<QueleaProperties> propsMock = mockStatic(QueleaProperties.class);
             MockedConstruction<FileChooser> chooser = simularSeletor(escolhido)) {
            appMock.when(QueleaApp::get).thenReturn(app);
            propsMock.when(QueleaProperties::get).thenReturn(props);

            new ScheduleSaver().saveSchedule(false, null);

            verify(chooser.constructed().get(0), never()).setInitialDirectory(any());
            verify(schedule).setFile(escolhido);
        }
    }

    @Test
    void noWindowsDeveAceitarArquivoExistenteSemOutraConfirmacao() throws IOException {
        File existente = Files.createFile(pasta.resolve("existente.qsch")).toFile();
        Schedule schedule = mock(Schedule.class);
        QueleaProperties props = criarPropriedades(null);
        QueleaApp app = criarApp(schedule);

        try (MockedStatic<QueleaApp> appMock = mockStatic(QueleaApp.class);
             MockedStatic<QueleaProperties> propsMock = mockStatic(QueleaProperties.class);
             MockedStatic<Utils> utilsMock = mockStatic(Utils.class);
             MockedConstruction<FileChooser> chooser = simularSeletor(existente)) {
            appMock.when(QueleaApp::get).thenReturn(app);
            propsMock.when(QueleaProperties::get).thenReturn(props);
            utilsMock.when(Utils::isWindows).thenReturn(true);

            new ScheduleSaver().saveSchedule(false, null);

            verify(schedule).setFile(existente);
        }
    }

    private static QueleaApp criarApp(Schedule schedule) {
        QueleaApp app = mock(QueleaApp.class, RETURNS_DEEP_STUBS);
        when(app.getMainWindow().getMainPanel().getSchedulePanel()
                .getScheduleList().getSchedule()).thenReturn(schedule);
        return app;
    }

    private static QueleaProperties criarPropriedades(File ultimoDiretorio) {
        QueleaProperties props = mock(QueleaProperties.class);
        when(props.getLastScheduleFileDirectory()).thenReturn(ultimoDiretorio);
        when(props.getScheduleExtension()).thenReturn("qsch");
        return props;
    }

    private static MockedConstruction<FileChooser> simularSeletor(File escolhido) {
        return mockConstruction(FileChooser.class, (seletor, contexto) -> {
            when(seletor.getExtensionFilters()).thenReturn(FXCollections.observableArrayList());
            when(seletor.showSaveDialog(any())).thenReturn(escolhido);
        });
    }
}