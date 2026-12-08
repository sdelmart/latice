package latice.controleur;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import java.util.List;
import java.util.stream.Collectors;
import latice.enumeration.Couleur;
import latice.metier.HistoriqueParties;
import latice.metier.SuccesJeu;

public class ControleurFinDePartie {
    @FXML private VBox blocEntete;
    @FXML private ImageView emblemeSoleil;
    @FXML private Label labelTitre;
    @FXML private Label labelVainqueur;
    @FXML private Label labelSerieFin;
    @FXML private Label labelNouveauxSucces;
    @FXML private Button btnRejouer;
    @FXML private VBox carteJoueur1;
    @FXML private VBox carteJoueur2;
    @FXML private Label badgeVainqueur1;
    @FXML private Label badgeVainqueur2;
    @FXML private Circle pastilleJoueur1;
    @FXML private Circle pastilleJoueur2;
    @FXML private Label labelNomJoueur1;
    @FXML private Label labelNomJoueur2;
    @FXML private Label labelPointsJoueur1;
    @FXML private Label labelPointsJoueur2;
    @FXML private Label labelTuilesJoueur1;
    @FXML private Label labelTuilesJoueur2;
    @FXML private Label labelUniteTuiles1;
    @FXML private Label labelUniteTuiles2;
    @FXML private Button btnRevoirPartie;
    @FXML private MediaView mediaView;
    @FXML private StackPane rootPane;
    @FXML private Region fondRegion;

    private MediaPlayer mediaPlayer;
    private Runnable actionRejouer;
    private Runnable actionMenuPrincipal;
    private HistoriqueParties.Partie partiePourReplay;

    @FXML
    public void initialize() {
        ThemeVisuel.lierFond(fondRegion);
        if (emblemeSoleil != null) {
            Rectangle clip = new Rectangle(52, 52);
            clip.setArcWidth(52);
            clip.setArcHeight(52);
            emblemeSoleil.setClip(clip);
            emblemeSoleil.getStyleClass().add("tile-placed");
        }
        String cheminVideo = getClass().getResource("/video/Confetis.mp4").toExternalForm();
        Media media = new Media(cheminVideo);
        mediaPlayer = new MediaPlayer(media);
        mediaPlayer.setMute(true);
        mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
        mediaView.setMediaPlayer(mediaPlayer);
        mediaView.fitWidthProperty().bind(rootPane.widthProperty());
        mediaView.fitHeightProperty().bind(rootPane.heightProperty());
        mediaPlayer.play();
    }

    public void definirResultat(String nomJoueur1, int pointsJoueur1, int tuilesJoueur1, Couleur couleurJoueur1,
            String nomJoueur2, int pointsJoueur2, int tuilesJoueur2, Couleur couleurJoueur2, String vainqueur) {

        labelNomJoueur1.setText(nomJoueur1);
        labelPointsJoueur1.setText("Points restants : " + pointsJoueur1);
        labelUniteTuiles1.setText(tuilesJoueur1 > 1 ? "tuiles posées" : "tuile posée");
        pastilleJoueur1.setStyle("-fx-fill: " + CouleurUI.hex(couleurJoueur1) + ";");

        labelNomJoueur2.setText(nomJoueur2);
        labelPointsJoueur2.setText("Points restants : " + pointsJoueur2);
        labelUniteTuiles2.setText(tuilesJoueur2 > 1 ? "tuiles posées" : "tuile posée");
        pastilleJoueur2.setStyle("-fx-fill: " + CouleurUI.hex(couleurJoueur2) + ";");

        boolean j1Gagne = vainqueur.equals(nomJoueur1);
        boolean j2Gagne = vainqueur.equals(nomJoueur2);

        if (j1Gagne) {
            labelTitre.setText("VICTOIRE !");
            labelVainqueur.setText(nomJoueur1 + " remporte la partie (" + tuilesJoueur1 + " tuiles contre " + tuilesJoueur2 + ")");
            carteJoueur1.getStyleClass().add("winner-card");
            carteJoueur2.getStyleClass().add("loser-card");
            badgeVainqueur1.setVisible(true);
            badgeVainqueur1.setManaged(true);
        } else if (j2Gagne) {
            labelTitre.setText("VICTOIRE !");
            labelVainqueur.setText(nomJoueur2 + " remporte la partie (" + tuilesJoueur2 + " tuiles contre " + tuilesJoueur1 + ")");
            carteJoueur2.getStyleClass().add("winner-card");
            carteJoueur1.getStyleClass().add("loser-card");
            badgeVainqueur2.setVisible(true);
            badgeVainqueur2.setManaged(true);
        } else {
            labelTitre.setText("ÉGALITÉ !");
            labelVainqueur.setText("Match nul parfait — " + tuilesJoueur1 + " tuiles posées chacun");
        }

        if (PreferencesJeu.animationsActives()) {
            animerEntree(j1Gagne ? carteJoueur1 : (j2Gagne ? carteJoueur2 : null));
            animerCompteur(labelTuilesJoueur1, tuilesJoueur1);
            animerCompteur(labelTuilesJoueur2, tuilesJoueur2);
        } else {
            labelTuilesJoueur1.setText(String.valueOf(tuilesJoueur1));
            labelTuilesJoueur2.setText(String.valueOf(tuilesJoueur2));
        }
    }

    public void definirSerieEtSucces(boolean modeBestOf3, int victoiresJ1, int victoiresJ2,
            List<SuccesJeu.Succes> nouveauxSucces) {
        if (labelSerieFin != null) {
            labelSerieFin.setVisible(modeBestOf3);
            labelSerieFin.setManaged(modeBestOf3);
            if (modeBestOf3) {
                boolean terminee = victoiresJ1 >= 2 || victoiresJ2 >= 2;
                if (terminee) {
                    String champion = victoiresJ1 >= 2 ? labelNomJoueur1.getText() : labelNomJoueur2.getText();
                    labelTitre.setText("SÉRIE REMPORTÉE !");
                    labelSerieFin.setText("👑 " + champion + " gagne la série " + victoiresJ1 + " - " + victoiresJ2);
                    if (btnRejouer != null) {
                        btnRejouer.setText("NOUVELLE SÉRIE");
                    }
                } else {
                    labelSerieFin.setText("Série Best-of-3 : " + victoiresJ1 + " - " + victoiresJ2);
                    if (btnRejouer != null) {
                        btnRejouer.setText("MANCHE SUIVANTE ▶");
                    }
                }
            }
        }
        if (labelNouveauxSucces != null && nouveauxSucces != null && !nouveauxSucces.isEmpty()) {
            String resume = nouveauxSucces.stream()
                    .map(s -> s.icone() + " " + s.titre())
                    .collect(Collectors.joining("   •   "));
            labelNouveauxSucces.setText("Nouveau succès : " + resume);
            labelNouveauxSucces.setVisible(true);
            labelNouveauxSucces.setManaged(true);
        }
    }

    public void definirPartiePourReplay(HistoriqueParties.Partie partie) {
        this.partiePourReplay = partie;
        boolean dispo = partie != null && partie.aUnReplay();
        if (btnRevoirPartie != null) {
            btnRevoirPartie.setVisible(dispo);
            btnRevoirPartie.setManaged(dispo);
        }
    }

    private void animerEntree(VBox carteGagnante) {
        if (emblemeSoleil != null) {
            RotateTransition rot = new RotateTransition(Duration.seconds(14), emblemeSoleil);
            rot.setByAngle(360);
            rot.setCycleCount(RotateTransition.INDEFINITE);
            rot.setInterpolator(Interpolator.LINEAR);
            rot.play();

            ScaleTransition pulse = new ScaleTransition(Duration.seconds(1.8), emblemeSoleil);
            pulse.setFromX(1.0);
            pulse.setFromY(1.0);
            pulse.setToX(1.10);
            pulse.setToY(1.10);
            pulse.setAutoReverse(true);
            pulse.setCycleCount(ScaleTransition.INDEFINITE);
            pulse.play();
        }

        if (blocEntete != null) {
            blocEntete.setOpacity(0);
            blocEntete.setScaleX(0.88);
            blocEntete.setScaleY(0.88);
            FadeTransition ft = new FadeTransition(Duration.millis(420), blocEntete);
            ft.setToValue(1);
            ScaleTransition st = new ScaleTransition(Duration.millis(420), blocEntete);
            st.setToX(1);
            st.setToY(1);
            st.setInterpolator(Interpolator.EASE_OUT);
            new ParallelTransition(ft, st).play();
        }

        animerCarte(carteJoueur1, 120, carteGagnante == carteJoueur1);
        animerCarte(carteJoueur2, 220, carteGagnante == carteJoueur2);
    }

    private void animerCarte(VBox carte, int delaiMs, boolean gagnante) {
        carte.setOpacity(0);
        carte.setTranslateY(24);
        FadeTransition ft = new FadeTransition(Duration.millis(380), carte);
        ft.setToValue(1);
        TranslateTransition tt = new TranslateTransition(Duration.millis(380), carte);
        tt.setToY(gagnante ? -6 : 0);
        tt.setInterpolator(Interpolator.EASE_OUT);
        ParallelTransition entree = new ParallelTransition(ft, tt);
        entree.setDelay(Duration.millis(delaiMs));
        if (gagnante) {
            entree.setOnFinished(e -> {
                ScaleTransition rebond = new ScaleTransition(Duration.millis(260), carte);
                rebond.setToX(1.04);
                rebond.setToY(1.04);
                rebond.setInterpolator(Interpolator.EASE_OUT);
                rebond.play();
            });
        }
        entree.play();
    }

    private void animerCompteur(Label label, int cible) {
        if (cible <= 0) {
            label.setText("0");
            return;
        }
        label.setText("0");
        Timeline timeline = new Timeline();
        int pas = Math.min(cible, 16);
        for (int i = 1; i <= pas; i++) {
            final int valeur = (int) Math.round((cible * (double) i) / pas);
            timeline.getKeyFrames().add(new KeyFrame(Duration.millis(180 + i * 32L), e -> label.setText(String.valueOf(valeur))));
        }
        timeline.play();
    }

    private void arreterVideo() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
            mediaPlayer = null;
        }
    }

    public void mettreSurRejouer(Runnable action) {
        this.actionRejouer = action;
    }

    public void mettreSurMenuPrincipal(Runnable action) {
        this.actionMenuPrincipal = action;
    }

    @FXML
    private void revoirPartie() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        if (partiePourReplay != null && partiePourReplay.aUnReplay()) {
            FenetreReplay.ouvrir(partiePourReplay);
        }
    }

    @FXML
    private void rejouer() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        arreterVideo();
        if (actionRejouer != null) {
            actionRejouer.run();
        }
    }

    @FXML
    private void retourMenuPrincipal() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        arreterVideo();
        if (actionMenuPrincipal != null) {
            actionMenuPrincipal.run();
        }
    }
}
