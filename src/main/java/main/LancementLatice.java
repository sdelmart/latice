package main;

import java.awt.Taskbar;
import java.io.InputStream;

import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.application.Application;
import javafx.stage.Stage;
import latice.controleur.Musique;
import latice.controleur.Navigation;

public class LancementLatice extends Application {

    private static final Logger LOG = LoggerFactory.getLogger(LancementLatice.class);
    private final Musique musique = new Musique();

    @Override
    public void start(Stage primaryStage) throws Exception {
        appliquerIconeDock();
        musique.demarrerAvecPreferences();
        Navigation.ouvrirMenuPrincipal(primaryStage, musique);
        primaryStage.setOnCloseRequest(event -> musique.arreterMusique());
    }

    private void appliquerIconeDock() {
        if (!Taskbar.isTaskbarSupported()) {
            return;
        }
        Taskbar taskbar = Taskbar.getTaskbar();
        if (!taskbar.isSupported(Taskbar.Feature.ICON_IMAGE)) {
            return;
        }
        try (InputStream in = getClass().getResourceAsStream("/images/img_Latice/img/icone.png")) {
            if (in != null) {
                taskbar.setIconImage(ImageIO.read(in));
            }
        } catch (Exception e) {
            LOG.debug("Impossible de définir l'icône du Dock", e);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
