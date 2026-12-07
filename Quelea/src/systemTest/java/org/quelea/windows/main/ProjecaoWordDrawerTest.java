package org.quelea.windows.main;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import javafx.geometry.BoundingBox;
import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.control.ToggleButton;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.quelea.data.displayable.SongDisplayable;
import org.quelea.services.utils.QueleaProperties;
import org.quelea.services.utils.UserFileChecker;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.framework.junit5.Stop;
import org.testfx.util.WaitForAsyncUtils;

@Tag("sistema")
@ExtendWith(ApplicationExtension.class)
class ProjecaoWordDrawerTest {
    @TempDir static Path preferencias;
    private MainWindow window;
    private LivePanel live;
    private DisplayCanvas canvas;

    @Start
    void iniciar(Stage primaryStage) {
        QueleaProperties.init(preferencias.toString());
        new UserFileChecker(QueleaProperties.get().getQueleaUserHome()).checkUserFiles();
        var bounds = new BoundingBox(0, 0, 800, 600);
        DisplayStage projetor = new DisplayStage(bounds, false);
        QueleaApp.get().setProjectionWindow(projetor);
        QueleaApp.get().setStageWindow(new DisplayStage(bounds, true));
        window = new MainWindow(true, false);
        live = window.getMainPanel().getLivePanel();
        canvas = projetor.getCanvas();
        live.registerDisplayCanvas(canvas);
        live.registerDisplayWindow(projetor);
        projetor.show();
        window.show();
        window.toFront();
        live.getLyricsPanel().updateCanvas();
        SongDisplayable song = new SongDisplayable("Projeção", "Teste");
        song.setNoDBUpdate();
        song.setLyrics("Primeira estrofe\n\nSegunda estrofe");
        live.setDisplayable(song, 0);
    }

    @Test
    void trocaLimpaERestauraSlide(FxRobot robot) throws Exception {
        robot.targetWindow(window);
        aguardarProjecao("Primeira estrofe", "Segunda estrofe", false);
        var lista = live.getLyricsPanel().getLyricsList();
        var segunda = robot.from(lista).lookup(".list-cell")
                .match(node -> node instanceof ListCell<?> cell && cell.getIndex() == 1).query();
        robot.clickOn(segunda);
        aguardarProjecao("Segunda estrofe", "Primeira estrofe", false);
        var clear = robot.from(live).lookup(".toggle-button")
                .match(node -> node instanceof ToggleButton button && button.getTooltip() != null
                        && button.getTooltip().getText().endsWith("(F7)")).query();
        robot.clickOn(clear);
        aguardarProjecao("Segunda estrofe", "Primeira estrofe", true);
        robot.clickOn(clear);
        aguardarProjecao("Segunda estrofe", "Primeira estrofe", false);
    }

    private void aguardarProjecao(String atual, String outra, boolean limpa) throws Exception {
        WaitForAsyncUtils.waitFor(8, TimeUnit.SECONDS, () -> WaitForAsyncUtils.asyncFx(() ->
                canvas.isCleared() == limpa && textoVisivel(atual) == !limpa && !textoVisivel(outra)
        ).get());
    }

    private boolean textoVisivel(String letra) {
        return canvas.lookupAll("Text").stream().filter(Text.class::isInstance).map(Text.class::cast)
                .anyMatch(texto -> letra.equals(texto.getText().trim()) && visivel(texto));
    }

    private static boolean visivel(Node node) {
        for (Node parent = node; parent != null; parent = parent.getParent()) {
            if (!parent.isVisible() || parent.getOpacity() == 0) {
                return false;
            }
        }
        return true;
    }

    @Stop
    void encerrar() {
        if (window != null) window.hide();
        QueleaApp.get().getProjectionWindow().hide();
        QueleaApp.get().getStageWindow().hide();
    }
}
