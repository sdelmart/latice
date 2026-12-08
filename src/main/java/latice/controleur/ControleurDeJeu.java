package latice.controleur;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;
import latice.enumeration.Couleur;
import latice.metier.HistoriqueParties;
import latice.metier.Joueur;
import latice.metier.JoueurArtificiel;
import latice.metier.Partie;
import latice.metier.Plateau;
import latice.metier.Position;
import latice.metier.Sauvegarde;
import latice.metier.SuccesJeu;
import latice.metier.Tuile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Écran de jeu : affiche l'état d'une {@link Partie} et traduit les gestes du joueur (glisser-déposer,
 * boutons) en appels à celle-ci. Toutes les règles vivent dans {@code latice.metier}.
 */
public class ControleurDeJeu {

    private static final Logger LOG = LoggerFactory.getLogger(ControleurDeJeu.class);

    @FXML
    private GridPane rack1;
    @FXML
    private GridPane rack2;
    @FXML
    private Button btnEchange;
    @FXML
    private Button btnPasse;
    @FXML
    private Button btnIndice;
    @FXML
    private Button btnAcheter;
    @FXML
    private Label labelJoueur1;
    @FXML
    private Label labelJoueur2;
    @FXML
    private GridPane gridPaneCentral;
    @FXML
    private Label labelToursJoueur1;
    @FXML
    private Label labelToursJoueur2;
    @FXML
    private Label labelPointsJoueur1;
    @FXML
    private Label labelPointsJoueur2;
    @FXML
    private Label labelActionsJoueur1;
    @FXML
    private Label labelActionsJoueur2;
    @FXML
    private Label labelTourActuel;
    @FXML
    private Button btnParametresLatice;
    @FXML
    private Region fondRegion;
    @FXML
    private VBox carteHudJoueur1;
    @FXML
    private VBox carteHudJoueur2;
    @FXML
    private VBox cadreRack1;
    @FXML
    private VBox cadreRack2;
    @FXML
    private Label labelChrono;
    @FXML
    private Label labelSerie;
    @FXML
    private Pane calqueEffets;

    private Partie partie;
    private Musique musique;
    private boolean modeSolo;
    private Couleur couleurJoueur1 = Couleur.BLEU;
    private Couleur couleurJoueur2 = Couleur.ROUGE;
    private int chronoParTourSecondes;
    private int secondesRestantesTour;
    private Timeline chronoTimeline;
    private boolean modeBestOf3;
    private int victoiresSerieJ1;
    private int victoiresSerieJ2;

    private final Map<Position, Region> overlaysCasesValides = new HashMap<>();
    private final List<Node> marqueursDernierCoup = new ArrayList<>();
    private Node marqueurIndice;
    private boolean nouveauTourPourMarqueurs;
    private Tuile tuileEnCoursDeplacement;
    private Tuile tuileSelectionnee;
    private ImageView vueTuileSelectionnee;
    private boolean tourIAEnCours;
    private boolean transitionTourEnCours;
    private boolean partieTerminee;
    private PauseTransition pauseIA;
    private PauseTransition pauseAutoFinTour;

    @FXML
    private void initialize() {
        ThemeVisuel.lierFond(fondRegion);
        labelTourActuel.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                configurerRaccourcisClavier(newScene);
            }
        });
    }

    public void definirChronoParTour(int secondes) {
        this.chronoParTourSecondes = Math.max(0, secondes);
    }

    public void definirSerie(boolean bestOf3, int victoiresJ1, int victoiresJ2) {
        this.modeBestOf3 = bestOf3;
        this.victoiresSerieJ1 = Math.max(0, victoiresJ1);
        this.victoiresSerieJ2 = Math.max(0, victoiresJ2);
    }

    private void configurerRaccourcisClavier(Scene scene) {
        scene.setOnKeyPressed(e -> {
            if (tourIAEnCours || transitionTourEnCours || partieTerminee) {
                return;
            }
            if (e.getCode() == KeyCode.A && !btnAcheter.isDisable()) {
                actionAcheter(null);
            } else if (e.getCode() == KeyCode.E && !btnEchange.isDisable()) {
                actionEchanger(null);
            } else if (e.getCode() == KeyCode.P && !btnPasse.isDisable()) {
                actionPasse(null);
            } else if (e.getCode() == KeyCode.H && btnIndice != null && !btnIndice.isDisable()) {
                actionIndice(null);
            } else if (e.getCode() == KeyCode.ESCAPE) {
                deselectionnerTuile();
            }
        });
    }

    /** Point d'entrée unique : affiche la partie (neuve ou reprise) et lance le premier tour. */
    public void demarrer(Partie partie, Musique musique, Couleur couleurJoueur1, Couleur couleurJoueur2,
            boolean modeSolo) {
        this.partie = partie;
        this.musique = musique;
        this.couleurJoueur1 = couleurJoueur1;
        this.couleurJoueur2 = couleurJoueur2;
        this.modeSolo = modeSolo;

        labelJoueur1.setText(partie.joueur1().nom());
        labelJoueur2.setText(partie.joueur2().nom());
        labelJoueur1.setStyle(labelJoueur1.getStyle() + " -fx-text-fill: " + CouleurUI.hex(couleurJoueur1) + ";");
        labelJoueur2.setStyle(labelJoueur2.getStyle() + " -fx-text-fill: " + CouleurUI.hex(couleurJoueur2) + ";");

        construireCasesDuPlateau(partie.plateau());
        partie.tuilesPlacees().forEach(this::afficherTuileSurPlateau);
        rafraichirRacks();
        configurerDragAndDrop();
        demarrerTour();
    }

    public Partie partie() {
        return partie;
    }

    // --- Affichage ------------------------------------------------------------------------------

    private void construireCasesDuPlateau(Plateau plateau) {
        gridPaneCentral.getChildren().clear();
        overlaysCasesValides.clear();
        for (int ligne = 0; ligne < plateau.tailleplateau(); ligne++) {
            for (int col = 0; col < plateau.tailleplateau(); col++) {
                String image = switch (plateau.casePlateau(ligne, col)) {
                    case SOLEIL -> "/images/img_Latice/img/bg_sun.png";
                    case LUNE -> "/images/img_Latice/img/bg_moon.png";
                    case NORMALE -> "/images/img_Latice/img/bg_sea.png";
                };
                ImageView imageView = new ImageView(new Image(getClass().getResourceAsStream(image)));
                imageView.setFitWidth(62);
                imageView.setFitHeight(62);
                Rectangle clip = new Rectangle(62, 62);
                clip.setArcWidth(8);
                clip.setArcHeight(8);
                imageView.setClip(clip);

                Region overlay = new Region();
                overlay.setPrefSize(62, 62);
                overlay.setMaxSize(62, 62);
                overlay.setMouseTransparent(true);
                overlay.setVisible(false);
                overlay.getStyleClass().add("case-valide-overlay");

                StackPane cellule = new StackPane(imageView, overlay);
                final Position posCase = new Position(col, ligne);
                cellule.setOnMouseClicked(e -> {
                    if (tuileSelectionnee != null && !tourIAEnCours && !transitionTourEnCours && !partieTerminee) {
                        if (partie.peutPlacer(posCase, tuileSelectionnee)) {
                            Tuile aPoser = tuileSelectionnee;
                            deselectionnerTuile();
                            appliquerPlacement(posCase, aPoser);
                            if (partie.estTerminee()) {
                                terminerPartie();
                            }
                        } else {
                            EffetsSonores.jouer(EffetsSonores.Effet.ERREUR);
                        }
                    }
                });
                gridPaneCentral.add(cellule, col, ligne);
                overlaysCasesValides.put(posCase, overlay);
            }
        }
    }

    private void afficherTuileSurPlateau(Position pos, Tuile tuile) {
        afficherTuileSurPlateau(pos, tuile, false);
    }

    private void afficherTuileSurPlateau(Position pos, Tuile tuile, boolean animer) {
        ImageView imageView = new ImageView(new Image(getClass().getResourceAsStream(tuile.cheminImage())));
        imageView.setFitWidth(62);
        imageView.setFitHeight(62);
        Rectangle clip = new Rectangle(62, 62);
        clip.setArcWidth(10);
        clip.setArcHeight(10);
        imageView.setClip(clip);
        imageView.getStyleClass().add("tile-placed");
        gridPaneCentral.add(imageView, pos.posX(), pos.posY());
        if (animer && PreferencesJeu.animationsActives()) {
            ScaleTransition pop = new ScaleTransition(Duration.millis(190), imageView);
            pop.setFromX(0.72);
            pop.setFromY(0.72);
            pop.setToX(1.0);
            pop.setToY(1.0);
            FadeTransition fade = new FadeTransition(Duration.millis(190), imageView);
            fade.setFromValue(0.25);
            fade.setToValue(1.0);
            new ParallelTransition(pop, fade).play();
        }
    }

    private void rafraichirRacks() {
        remplirRack(rack1, partie.joueur1());
        remplirRack(rack2, partie.joueur2());
    }

    private void remplirRack(GridPane rack, Joueur proprietaire) {
        rack.getChildren().clear();
        int ligne = 0;
        for (Tuile tuile : proprietaire.rack().obtenirTuilesRack()) {
            ImageView imageView = new ImageView(new Image(getClass().getResourceAsStream(tuile.cheminImage())));
            imageView.setFitWidth(88);
            imageView.setFitHeight(88);
            Rectangle clip = new Rectangle(88, 88);
            clip.setArcWidth(14);
            clip.setArcHeight(14);
            imageView.setClip(clip);
            imageView.getStyleClass().add("rack-tile");
            rack.add(imageView, 0, ligne++);
            imageView.setOnMouseClicked(event -> {
                if (tourIAEnCours || transitionTourEnCours || partieTerminee || partie.joueurCourant() != proprietaire) {
                    return;
                }
                if (tuileSelectionnee == tuile) {
                    deselectionnerTuile();
                } else {
                    selectionnerTuile(tuile, imageView);
                }
            });
            imageView.setOnMousePressed(event -> {
                if (!tourIAEnCours && !transitionTourEnCours && !partieTerminee && partie.joueurCourant() == proprietaire) {
                    surlignerCasesValides(tuile);
                }
            });
            imageView.setOnMouseReleased(event -> {
                if (tuileSelectionnee == null) {
                    nettoyerSurlignage();
                } else {
                    surlignerCasesValides(tuileSelectionnee);
                }
            });
            imageView.setOnDragDetected(event -> {
                if (tourIAEnCours || transitionTourEnCours || partieTerminee || partie.joueurCourant() != proprietaire) {
                    event.consume();
                    return;
                }
                deselectionnerTuile();
                Dragboard dragboard = imageView.startDragAndDrop(TransferMode.MOVE);
                ClipboardContent content = new ClipboardContent();
                content.putString(tuile.toString());
                dragboard.setContent(content);
                WritableImage apercu = creerApercuTuileDrag(tuile);
                dragboard.setDragView(apercu, apercu.getWidth() / 2.0, apercu.getHeight() / 2.0);
                tuileEnCoursDeplacement = tuile;
                surlignerCasesValides(tuile);
                event.consume();
            });
            imageView.setOnDragDone(event -> nettoyerSurlignage());
        }
    }

    private void selectionnerTuile(Tuile tuile, ImageView vue) {
        deselectionnerTuile();
        tuileSelectionnee = tuile;
        vueTuileSelectionnee = vue;
        vue.getStyleClass().add("rack-tile-selected");
        surlignerCasesValides(tuile);
    }

    private void deselectionnerTuile() {
        if (vueTuileSelectionnee != null) {
            vueTuileSelectionnee.getStyleClass().remove("rack-tile-selected");
            vueTuileSelectionnee = null;
        }
        tuileSelectionnee = null;
        effacerMarqueurIndice();
        nettoyerSurlignage();
    }

    private WritableImage creerApercuTuileDrag(Tuile tuile) {
        ImageView preview = new ImageView(new Image(getClass().getResourceAsStream(tuile.cheminImage())));
        preview.setFitWidth(64);
        preview.setFitHeight(64);
        Rectangle clip = new Rectangle(64, 64);
        clip.setArcWidth(12);
        clip.setArcHeight(12);
        preview.setClip(clip);
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        return preview.snapshot(params, null);
    }

    private void rafraichir() {
        Joueur j1 = partie.joueur1();
        Joueur j2 = partie.joueur2();
        boolean tourJ1 = partie.joueurCourant() == j1;
        labelToursJoueur1.setText("Tours : " + partie.toursRestants(j1));
        labelToursJoueur2.setText("Tours : " + partie.toursRestants(j2));
        labelPointsJoueur1.setText("Points: " + j1.points());
        labelPointsJoueur2.setText("Points: " + j2.points());
        labelActionsJoueur1.setText("Actions sup. : " + j1.nbActionsSup);
        labelActionsJoueur2.setText("Actions sup. : " + j2.nbActionsSup);
        int actionsRest = partie.actionsRestantes();
        String suffixeActions = (partie.tuilesPoseesCeTour() > 0 && actionsRest > 0)
                ? " (encore " + actionsRest + " action" + (actionsRest > 1 ? "s" : "") + ")"
                : "";
        labelTourActuel.setText("Tour de " + partie.joueurCourant().nom() + suffixeActions);
        if (labelSerie != null) {
            labelSerie.setVisible(modeBestOf3);
            labelSerie.setManaged(modeBestOf3);
            if (modeBestOf3) {
                labelSerie.setText("Série " + victoiresSerieJ1 + " - " + victoiresSerieJ2 + " (Bo3)");
            }
        }
        appliquerStyleActif(carteHudJoueur1, tourJ1, "hud-player-active", null);
        appliquerStyleActif(carteHudJoueur2, !tourJ1, "hud-player-active", null);
        appliquerStyleActif(cadreRack1, tourJ1, "rack-active", "rack-inactive");
        appliquerStyleActif(cadreRack2, !tourJ1, "rack-active", "rack-inactive");
        mettreAJourEtatBoutons();
    }

    private void appliquerStyleActif(Region noeud, boolean actif, String classeActif, String classeInactif) {
        if (noeud == null) {
            return;
        }
        noeud.getStyleClass().remove(classeActif);
        if (classeInactif != null) {
            noeud.getStyleClass().remove(classeInactif);
        }
        if (actif) {
            noeud.getStyleClass().add(classeActif);
        } else if (classeInactif != null) {
            noeud.getStyleClass().add(classeInactif);
        }
    }

    private void mettreAJourEtatBoutons() {
        boolean tourHumain = !tourIAEnCours && !transitionTourEnCours && !partieTerminee;
        boolean peutAcheterOuEchanger = tourHumain && partie.peutAcheterOuEchanger();
        boolean assezDePoints = partie.joueurCourant().points() >= latice.metier.Regles.COUT_ACTION_SUPPLEMENTAIRE;
        btnAcheter.setDisable(!peutAcheterOuEchanger || !assezDePoints);
        btnEchange.setDisable(!peutAcheterOuEchanger);
        btnPasse.setDisable(!tourHumain);
        if (btnIndice != null) {
            btnIndice.setDisable(!tourHumain);
        }
    }

    private void activerBoutons(boolean actifs) {
        if (!actifs) {
            btnEchange.setDisable(true);
            btnAcheter.setDisable(true);
            btnPasse.setDisable(true);
            if (btnIndice != null) {
                btnIndice.setDisable(true);
            }
        } else {
            mettreAJourEtatBoutons();
        }
    }

    // --- Aide au placement -------------------------------------------------------------------------

    private void surlignerCasesValides(Tuile tuile) {
        nettoyerSurlignage();
        if (!PreferencesJeu.aidePlacementActive()) {
            return;
        }
        for (Map.Entry<Position, Region> entree : overlaysCasesValides.entrySet()) {
            if (partie.peutPlacer(entree.getKey(), tuile)) {
                entree.getValue().setVisible(true);
            }
        }
    }

    private void nettoyerSurlignage() {
        for (Region overlay : overlaysCasesValides.values()) {
            overlay.setVisible(false);
        }
    }

    // --- Glisser-déposer ---------------------------------------------------------------------------

    private void configurerDragAndDrop() {
        gridPaneCentral.setOnDragOver(event -> {
            if (event.getGestureSource() != gridPaneCentral
                    && (event.getDragboard().hasString() || event.getDragboard().hasImage())) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });

        gridPaneCentral.setOnDragDropped(event -> {
            boolean succes = false;
            if ((event.getDragboard().hasString() || event.getDragboard().hasImage())
                    && tuileEnCoursDeplacement != null) {
                Position pos = positionSousLeCurseur(event.getX(), event.getY());
                if (partie.peutPlacer(pos, tuileEnCoursDeplacement)) {
                    appliquerPlacement(pos, tuileEnCoursDeplacement);
                    succes = true;
                }
            }
            event.setDropCompleted(succes);
            if (!succes) {
                EffetsSonores.jouer(EffetsSonores.Effet.ERREUR);
            }
            tuileEnCoursDeplacement = null;
            event.consume();
            if (succes && partie.estTerminee()) {
                terminerPartie();
            }
        });
    }

    private Position positionSousLeCurseur(double x, double y) {
        int taille = partie.plateau().tailleplateau();
        int col = (int) (x / (gridPaneCentral.getWidth() / taille));
        int ligne = (int) (y / (gridPaneCentral.getHeight() / taille));
        return new Position(Math.max(0, Math.min(taille - 1, col)), Math.max(0, Math.min(taille - 1, ligne)));
    }

    /** Pose la tuile du joueur courant (humain ou IA) et met l'affichage à jour. */
    private void appliquerPlacement(Position pos, Tuile tuile) {
        Joueur joueur = partie.joueurCourant();
        boolean surSoleil = partie.plateau().casePlateau(pos.posY(), pos.posX()) == Plateau.TypeCase.SOLEIL;
        effacerMarqueurIndice();
        if (nouveauTourPourMarqueurs) {
            effacerMarqueursDernierCoup();
            nouveauTourPourMarqueurs = false;
        }
        EffetsSonores.jouer(EffetsSonores.Effet.POSE_TUILE);
        int pointsGagnes = partie.placer(pos, tuile);
        afficherTuileSurPlateau(pos, tuile, true);
        ajouterMarqueurDernierCoup(pos);
        if (pointsGagnes > 0) {
            afficherPopupPoints(pos, pointsGagnes, surSoleil);
            if (!tourIAEnCours && pointsGagnes >= 4
                    && SuccesJeu.debloquer(joueur.nom(), SuccesJeu.Succes.COUP_ROYAL)) {
                afficherToastSucces("🏆 Succès : Coup royal !");
            }
        }
        remplirRack(joueur == partie.joueur1() ? rack1 : rack2, joueur);
        rafraichir();

        // Validation automatique du tour pour un joueur humain dès qu'il ne peut plus poser
        if (!tourIAEnCours && !partie.estTerminee()
                && (partie.actionsRestantes() == 0 || !aUnCoupLegal(joueur))) {
            planifierFinTourAutomatique();
        }
    }

    private void ajouterMarqueurDernierCoup(Position pos) {
        if (calqueEffets == null) {
            return;
        }
        Region anneau = new Region();
        anneau.setPrefSize(62, 62);
        anneau.setMaxSize(62, 62);
        anneau.setMouseTransparent(true);
        anneau.getStyleClass().add("last-move-ring");
        anneau.setLayoutX(pos.posX() * 64.0);
        anneau.setLayoutY(pos.posY() * 64.0);
        calqueEffets.getChildren().add(anneau);
        marqueursDernierCoup.add(anneau);
    }

    private void effacerMarqueursDernierCoup() {
        if (calqueEffets != null && !marqueursDernierCoup.isEmpty()) {
            calqueEffets.getChildren().removeAll(marqueursDernierCoup);
        }
        marqueursDernierCoup.clear();
    }

    private void effacerMarqueurIndice() {
        if (calqueEffets != null && marqueurIndice != null) {
            calqueEffets.getChildren().remove(marqueurIndice);
            marqueurIndice = null;
        }
    }

    private void afficherToastSucces(String message) {
        if (calqueEffets == null) {
            return;
        }
        Label toast = new Label(message);
        toast.getStyleClass().add("succes-toast");
        toast.setMouseTransparent(true);
        toast.setLayoutX(150);
        toast.setLayoutY(16);
        calqueEffets.getChildren().add(toast);
        FadeTransition fondu = new FadeTransition(Duration.millis(2200), toast);
        fondu.setFromValue(1.0);
        fondu.setToValue(0.0);
        fondu.setDelay(Duration.millis(900));
        fondu.setOnFinished(e -> calqueEffets.getChildren().remove(toast));
        fondu.play();
    }

    @FXML
    private void actionIndice(ActionEvent event) {
        if (tourIAEnCours || transitionTourEnCours || partieTerminee) {
            return;
        }
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        Joueur joueur = partie.joueurCourant();
        var coupOpt = JoueurArtificiel.choisirCoup(
                partie.plateau(), joueur.rack().obtenirTuilesRack(),
                partie.tuilesPlacees(), JoueurArtificiel.Difficulte.DIFFICILE);
        if (coupOpt.isEmpty()) {
            EffetsSonores.jouer(EffetsSonores.Effet.ERREUR);
            afficherToastSucces("Aucun coup possible — échangez ou passez");
            return;
        }
        JoueurArtificiel.Coup coup = coupOpt.get();
        GridPane rackActif = joueur == partie.joueur1() ? rack1 : rack2;
        int idx = joueur.rack().obtenirTuilesRack().indexOf(coup.tuile());
        if (idx >= 0 && idx < rackActif.getChildren().size()
                && rackActif.getChildren().get(idx) instanceof ImageView vue) {
            selectionnerTuile(coup.tuile(), vue);
        }
        effacerMarqueurIndice();
        if (calqueEffets != null) {
            Region cible = new Region();
            cible.setPrefSize(62, 62);
            cible.setMaxSize(62, 62);
            cible.setMouseTransparent(true);
            cible.getStyleClass().add("hint-target-ring");
            cible.setLayoutX(coup.position().posX() * 64.0);
            cible.setLayoutY(coup.position().posY() * 64.0);
            calqueEffets.getChildren().add(cible);
            marqueurIndice = cible;
            if (PreferencesJeu.animationsActives()) {
                ScaleTransition pulse = new ScaleTransition(Duration.millis(420), cible);
                pulse.setFromX(0.92);
                pulse.setFromY(0.92);
                pulse.setToX(1.06);
                pulse.setToY(1.06);
                pulse.setAutoReverse(true);
                pulse.setCycleCount(4);
                pulse.play();
            }
        }
    }

    private void afficherPopupPoints(Position pos, int points, boolean surSoleil) {
        if (calqueEffets == null) {
            return;
        }
        String texte = (surSoleil ? "☀ " : "") + "+" + points + " pt" + (points > 1 ? "s" : "") + " !";
        Label popup = new Label(texte);
        popup.getStyleClass().add("score-popup");
        popup.setMouseTransparent(true);
        double x = pos.posX() * 64.0 + 8.0;
        double y = pos.posY() * 64.0 + 12.0;
        popup.setLayoutX(x);
        popup.setLayoutY(y);
        calqueEffets.getChildren().add(popup);

        TranslateTransition monte = new TranslateTransition(Duration.millis(880), popup);
        monte.setByY(-42);
        monte.setInterpolator(Interpolator.EASE_OUT);
        FadeTransition fondu = new FadeTransition(Duration.millis(880), popup);
        fondu.setFromValue(1.0);
        fondu.setToValue(0.0);
        ParallelTransition anim = new ParallelTransition(monte, fondu);
        anim.setOnFinished(e -> calqueEffets.getChildren().remove(popup));
        anim.play();
    }

    private boolean aUnCoupLegal(Joueur joueur) {
        return JoueurArtificiel.choisirCoup(
                partie.plateau(), joueur.rack().obtenirTuilesRack(), partie.tuilesPlacees()).isPresent();
    }

    private void planifierFinTourAutomatique() {
        transitionTourEnCours = true;
        activerBoutons(false);
        int delaiMs = PreferencesJeu.animationsActives() ? 320 : 60;
        pauseAutoFinTour = new PauseTransition(Duration.millis(delaiMs));
        pauseAutoFinTour.setOnFinished(e -> {
            transitionTourEnCours = false;
            if (!partieTerminee) {
                partie.finirTour();
                rafraichirRacks();
                demarrerTour();
            }
        });
        pauseAutoFinTour.play();
    }

    // --- Actions du tour ----------------------------------------------------------------------------

    @FXML
    private void actionPasse(ActionEvent event) {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        if (tourIAEnCours || transitionTourEnCours || partieTerminee) {
            return;
        }
        partie.finirTour();
        rafraichirRacks();
        demarrerTour();
    }

    @FXML
    private void actionEchanger(ActionEvent event) {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        if (tourIAEnCours || transitionTourEnCours || partieTerminee) {
            return;
        }
        if (!partie.peutAcheterOuEchanger()) {
            EffetsSonores.jouer(EffetsSonores.Effet.ERREUR);
            return;
        }
        partie.echanger();
        rafraichirRacks();
        demarrerTour();
    }

    @FXML
    private void actionAcheter(ActionEvent event) {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        if (tourIAEnCours || transitionTourEnCours || partieTerminee) {
            return;
        }
        if (!partie.acheterActionSupplementaire()) {
            LOG.info("Achat d'action refusé");
            EffetsSonores.jouer(EffetsSonores.Effet.ERREUR);
        }
        rafraichir();
    }

    private void demarrerTour() {
        arreterChrono();
        deselectionnerTuile();
        nouveauTourPourMarqueurs = true;
        if (partie.estTerminee()) {
            terminerPartie();
            return;
        }
        boolean tourDeLIA = modeSolo && partie.joueurCourant() == partie.joueur2();
        activerBoutons(!tourDeLIA);
        rafraichir();
        EffetsSonores.jouer(EffetsSonores.Effet.CHANGEMENT_TOUR);
        Sauvegarde.enregistrer(partie.instantane(modeSolo, couleurJoueur1, couleurJoueur2));
        if (tourDeLIA) {
            jouerTourIA();
        } else {
            demarrerChronoTour();
        }
    }

    private void demarrerChronoTour() {
        if (chronoParTourSecondes <= 0 || labelChrono == null) {
            if (labelChrono != null) {
                labelChrono.setVisible(false);
                labelChrono.setManaged(false);
            }
            return;
        }
        secondesRestantesTour = chronoParTourSecondes;
        labelChrono.setVisible(true);
        labelChrono.setManaged(true);
        mettreAJourAffichageChrono();

        chronoTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            secondesRestantesTour--;
            mettreAJourAffichageChrono();
            if (secondesRestantesTour <= 0) {
                arreterChrono();
                if (!tourIAEnCours && !transitionTourEnCours && !partieTerminee) {
                    EffetsSonores.jouer(EffetsSonores.Effet.ERREUR);
                    deselectionnerTuile();
                    partie.finirTour();
                    rafraichirRacks();
                    demarrerTour();
                }
            }
        }));
        chronoTimeline.setCycleCount(Timeline.INDEFINITE);
        chronoTimeline.play();
    }

    private void mettreAJourAffichageChrono() {
        if (labelChrono == null) {
            return;
        }
        labelChrono.setText("⏱ " + Math.max(0, secondesRestantesTour) + "s");
        labelChrono.getStyleClass().remove("chrono-urgent");
        if (secondesRestantesTour <= 5) {
            labelChrono.getStyleClass().add("chrono-urgent");
        }
    }

    private void arreterChrono() {
        if (chronoTimeline != null) {
            chronoTimeline.stop();
            chronoTimeline = null;
        }
    }

    // --- Mode solo (IA) -----------------------------------------------------------------------------

    private void jouerTourIA() {
        tourIAEnCours = true;
        activerBoutons(false);
        // En mode Difficile, l'IA dépense aussi ses points pour acheter jusqu'à 2 actions sup.
        if (PreferencesJeu.difficulteIA() == JoueurArtificiel.Difficulte.DIFFICILE) {
            int achetees = 0;
            while (achetees < 2 && partie.peutAcheterOuEchanger() && partie.acheterActionSupplementaire()) {
                achetees++;
            }
            if (achetees > 0) {
                rafraichir();
            }
        }
        planifierProchainCoupIA();
    }

    private void planifierProchainCoupIA() {
        pauseIA = new PauseTransition(Duration.millis(PreferencesJeu.vitesseIA().delaiMs()));
        pauseIA.setOnFinished(e -> executerCoupIA());
        pauseIA.play();
    }

    private void executerCoupIA() {
        Joueur ia = partie.joueurCourant();
        var coupOpt = JoueurArtificiel.choisirCoup(partie.plateau(), ia.rack().obtenirTuilesRack(),
                partie.tuilesPlacees(), PreferencesJeu.difficulteIA());
        if (coupOpt.isPresent()) {
            appliquerPlacement(coupOpt.get().position(), coupOpt.get().tuile());
            if (partie.estTerminee()) {
                tourIAEnCours = false;
                terminerPartie();
                return;
            }
            if (partie.actionsRestantes() > 0 && aUnCoupLegal(ia)) {
                planifierProchainCoupIA();
                return;
            }
        }
        tourIAEnCours = false;
        if (partie.estTerminee()) {
            terminerPartie();
            return;
        }
        partie.finirTour();
        demarrerTour();
    }

    // --- Fin de partie ------------------------------------------------------------------------------

    private void terminerPartie() {
        arreterChrono();
        if (partieTerminee) {
            return;
        }
        partieTerminee = true;
        String vainqueur = partie.vainqueur().map(Joueur::nom).orElse("Égalité");
        EffetsSonores.jouer(EffetsSonores.Effet.VICTOIRE);
        HistoriqueParties.enregistrer(partie.joueur1().nom(), partie.joueur1().points(),
                partie.joueur2().nom(), partie.joueur2().points(), vainqueur, partie.journalCoups());
        Sauvegarde.supprimer();

        int v1 = victoiresSerieJ1 + (modeBestOf3 && vainqueur.equals(partie.joueur1().nom()) ? 1 : 0);
        int v2 = victoiresSerieJ2 + (modeBestOf3 && vainqueur.equals(partie.joueur2().nom()) ? 1 : 0);
        boolean modeBlitz = chronoParTourSecondes > 0;
        boolean iaDifficile = modeSolo && PreferencesJeu.difficulteIA() == JoueurArtificiel.Difficulte.DIFFICILE;

        List<SuccesJeu.Succes> nouveauxSucces = new ArrayList<>();
        String nomJ1 = partie.joueur1().nom();
        String nomJ2 = partie.joueur2().nom();
        nouveauxSucces.addAll(SuccesJeu.verifierApresPartie(nomJ1, vainqueur.equals(nomJ1),
                modeBlitz, iaDifficile, modeBestOf3 && v1 >= 2, HistoriqueParties.statistiquesPour(nomJ1)));
        if (!modeSolo) {
            nouveauxSucces.addAll(SuccesJeu.verifierApresPartie(nomJ2, vainqueur.equals(nomJ2),
                    modeBlitz, false, modeBestOf3 && v2 >= 2, HistoriqueParties.statistiquesPour(nomJ2)));
        }

        afficherFinDePartie(vainqueur, v1, v2, nouveauxSucces);
        if (labelTourActuel.getScene() != null) {
            ((Stage) labelTourActuel.getScene().getWindow()).close();
        }
    }

    private void afficherFinDePartie(String vainqueur, int v1, int v2, List<SuccesJeu.Succes> nouveauxSucces) {
        Joueur j1 = partie.joueur1();
        Joueur j2 = partie.joueur2();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ihm/FinDePartie.fxml"));
            Parent root = loader.load();
            ControleurFinDePartie controller = loader.getController();
            controller.definirResultat(
                    j1.nom(), j1.points(), partie.tuilesPosees(j1), couleurJoueur1,
                    j2.nom(), j2.points(), partie.tuilesPosees(j2), couleurJoueur2,
                    vainqueur);
            controller.definirSerieEtSucces(modeBestOf3, v1, v2, nouveauxSucces);
            controller.definirPartiePourReplay(new HistoriqueParties.Partie(
                    java.time.LocalDateTime.now(), j1.nom(), j1.points(), j2.nom(), j2.points(),
                    vainqueur, partie.journalCoups()));

            boolean serieContinue = modeBestOf3 && v1 < 2 && v2 < 2;
            Stage stage = new Stage();
            controller.mettreSurRejouer(() -> {
                try {
                    Navigation.demarrerPartie(stage, musique, j1.nom(), j2.nom(),
                            couleurJoueur1, couleurJoueur2, modeSolo, chronoParTourSecondes,
                            modeBestOf3, serieContinue ? v1 : 0, serieContinue ? v2 : 0);
                } catch (IOException e) {
                    LOG.error("Impossible de relancer une partie", e);
                }
            });
            controller.mettreSurMenuPrincipal(() -> {
                try {
                    Navigation.ouvrirMenuPrincipal(stage, musique);
                } catch (IOException e) {
                    LOG.error("Impossible d'ouvrir le menu principal", e);
                }
            });

            stage.setTitle("Fin de la partie");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.show();
        } catch (IOException e) {
            LOG.error("Impossible d'afficher l'écran de fin de partie", e);
        }
    }

    // --- Menu principal & Paramètres ----------------------------------------------------------------

    @FXML
    private void retourMenuPrincipal() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        arreterChrono();
        if (pauseIA != null) {
            pauseIA.stop();
        }
        if (pauseAutoFinTour != null) {
            pauseAutoFinTour.stop();
        }
        if (partie != null && !partieTerminee) {
            Sauvegarde.enregistrer(partie.instantane(modeSolo, couleurJoueur1, couleurJoueur2));
        }
        if (labelTourActuel.getScene() == null) {
            return;
        }
        Stage stage = (Stage) labelTourActuel.getScene().getWindow();
        try {
            Navigation.ouvrirMenuPrincipal(stage, musique);
        } catch (IOException e) {
            LOG.error("Impossible de revenir au menu principal", e);
        }
    }

    @FXML
    private void ouvrirParametresLatice() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/ihm/Parametre.fxml"));
            Parent root = fxmlLoader.load();
            ControleurParametres controleur = fxmlLoader.getController();
            controleur.mettreMusique(musique);
            Stage stage = new Stage();
            stage.setTitle("Paramètres");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.show();
        } catch (IOException e) {
            LOG.error("Impossible d'ouvrir les paramètres", e);
        }
    }
}
