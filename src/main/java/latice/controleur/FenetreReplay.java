package latice.controleur;

import java.util.ArrayList;
import java.util.List;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;
import latice.metier.HistoriqueParties;
import latice.metier.HistoriqueParties.CoupReplay;
import latice.metier.Plateau;
import latice.metier.Regles;

/**
 * Fenêtre de replay en direct d'une partie enregistrée dans {@link HistoriqueParties} :
 * reconstruit le plateau 9×9 coup par coup avec cartes joueurs actives, lecture auto, pause et pas-à-pas.
 */
public final class FenetreReplay {

    private static final double TAILLE_CASE = 52.0;

    private final HistoriqueParties.Partie partie;
    private final GridPane grillePlateau = new GridPane();
    private final List<ImageView> tuilesAffichees = new ArrayList<>();
    private final Label labelStatut = new Label();
    private final Label labelScoreJ1 = new Label("0 pt");
    private final Label labelScoreJ2 = new Label("0 pt");
    private final Label badgeActifJ1 = new Label("EN TRAIN DE JOUER");
    private final Label badgeActifJ2 = new Label("EN TRAIN DE JOUER");
    private final VBox carteJ1 = new VBox(3);
    private final VBox carteJ2 = new VBox(3);
    private final Button btnLecture = new Button("▶ Lecture");
    private final Button btnVitesse = new Button("1×");

    private Timeline lectureAuto;
    private int indexCoup = 0;
    private boolean vitesseRapide = false;

    private FenetreReplay(HistoriqueParties.Partie partie) {
        this.partie = partie;
    }

    public static void ouvrir(HistoriqueParties.Partie partie) {
        if (partie == null || !partie.aUnReplay()) {
            return;
        }
        new FenetreReplay(partie).afficher();
    }

    private void afficher() {
        // Cartes HUD des 2 joueurs pour voir immédiatement qui joue
        construireCarteJoueur(carteJ1, partie.joueur1(), labelScoreJ1, badgeActifJ1, Pos.CENTER_LEFT);
        construireCarteJoueur(carteJ2, partie.joueur2(), labelScoreJ2, badgeActifJ2, Pos.CENTER_RIGHT);

        Label vs = new Label("✦  VS  ✦");
        vs.getStyleClass().add("hud-vs");
        Label vainqueur = new Label("Gagnant : " + partie.vainqueur());
        vainqueur.getStyleClass().add("hud-sub");
        VBox centreHud = new VBox(2, vs, vainqueur);
        centreHud.setAlignment(Pos.CENTER);
        centreHud.getStyleClass().add("hud-center-badge");
        centreHud.setMinWidth(160);

        HBox barreJoueurs = new HBox(12, carteJ1, centreHud, carteJ2);
        barreJoueurs.setAlignment(Pos.CENTER);
        HBox.setHgrow(carteJ1, Priority.ALWAYS);
        HBox.setHgrow(carteJ2, Priority.ALWAYS);

        labelStatut.getStyleClass().add("hud-accent");
        labelStatut.setStyle("-fx-font-size: 14px;");

        VBox entete = new VBox(8, barreJoueurs, labelStatut);
        entete.setAlignment(Pos.CENTER);

        construirePlateauVide();
        StackPane cadrePlateau = new StackPane(grillePlateau);
        cadrePlateau.getStyleClass().add("board-frame");
        cadrePlateau.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        Button btnDebut = creerBoutonControle("⏮", this::allerAuDebut);
        Button btnPrec = creerBoutonControle("◀", this::coupPrecedent);
        btnLecture.getStyleClass().add("btn-primary");
        btnLecture.setMinWidth(128);
        btnLecture.setOnAction(e -> {
            EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
            basculerLecture();
        });
        Button btnSuiv = creerBoutonControle("▶", this::coupSuivantManuel);
        Button btnFin = creerBoutonControle("⏭", this::allerALaFin);

        btnVitesse.getStyleClass().add("btn-mini-pill");
        btnVitesse.setMinWidth(44);
        btnVitesse.setOnAction(e -> {
            EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
            vitesseRapide = !vitesseRapide;
            btnVitesse.setText(vitesseRapide ? "2×" : "1×");
            if (estEnLecture()) {
                demarrerLecture();
            }
        });

        HBox dock = new HBox(10, btnDebut, btnPrec, btnLecture, btnSuiv, btnFin, btnVitesse);
        dock.setAlignment(Pos.CENTER);
        dock.setMaxWidth(Region.USE_PREF_SIZE);
        dock.getStyleClass().add("action-dock");

        VBox contenu = new VBox(12, entete, cadrePlateau, dock);
        contenu.setAlignment(Pos.CENTER);
        contenu.setPadding(new Insets(16, 22, 16, 22));

        Region fond = new Region();
        fond.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        ThemeVisuel.lierFond(fond);
        Region scrim = new Region();
        scrim.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        scrim.getStyleClass().add("scrim");

        StackPane racine = new StackPane(fond, scrim, contenu);
        racine.setPrefSize(700, 740);

        Scene scene = new Scene(racine);
        scene.getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());

        Stage stage = new Stage();
        stage.setTitle("Replay — " + partie.joueur1() + " vs " + partie.joueur2());
        stage.getIcons().add(new Image(getClass().getResourceAsStream("/images/img_Latice/img/icone.png")));
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setOnCloseRequest(e -> arreterLecture());
        stage.show();

        mettreAJourStatut();
        demarrerLecture();
    }

    private void construireCarteJoueur(VBox carte, String nom, Label labelScore, Label badgeActif, Pos alignement) {
        Label lblNom = new Label(nom);
        lblNom.getStyleClass().add("hud-player-name");
        lblNom.setStyle("-fx-font-size: 20px;");

        labelScore.getStyleClass().add("hud-label");
        badgeActif.getStyleClass().add("replay-turn-badge");
        badgeActif.setVisible(false);

        carte.setAlignment(alignement);
        carte.setMaxWidth(240);
        carte.getStyleClass().add("hud-player-card");
        carte.getChildren().setAll(lblNom, labelScore, badgeActif);
    }

    private void construirePlateauVide() {
        grillePlateau.getChildren().clear();
        grillePlateau.setHgap(2);
        grillePlateau.setVgap(2);
        grillePlateau.setAlignment(Pos.CENTER);
        grillePlateau.getStyleClass().add("board-grid");

        Plateau plateau = new Plateau(Regles.TAILLE_PLATEAU);
        for (int ligne = 0; ligne < plateau.tailleplateau(); ligne++) {
            for (int col = 0; col < plateau.tailleplateau(); col++) {
                String image = switch (plateau.casePlateau(ligne, col)) {
                    case SOLEIL -> "/images/img_Latice/img/bg_sun.png";
                    case LUNE -> "/images/img_Latice/img/bg_moon.png";
                    case NORMALE -> "/images/img_Latice/img/bg_sea.png";
                };
                ImageView iv = creerImageTuile(image, 7);
                grillePlateau.add(iv, col, ligne);
            }
        }
    }

    private ImageView creerImageTuile(String chemin, double rayon) {
        ImageView iv = new ImageView(new Image(getClass().getResourceAsStream(chemin)));
        iv.setFitWidth(TAILLE_CASE);
        iv.setFitHeight(TAILLE_CASE);
        Rectangle clip = new Rectangle(TAILLE_CASE, TAILLE_CASE);
        clip.setArcWidth(rayon);
        clip.setArcHeight(rayon);
        iv.setClip(clip);
        return iv;
    }

    private Button creerBoutonControle(String texte, Runnable action) {
        Button b = new Button(texte);
        b.getStyleClass().add("btn-secondary");
        b.setMinWidth(44);
        b.setOnAction(e -> {
            EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
            action.run();
        });
        return b;
    }

    private boolean estEnLecture() {
        return lectureAuto != null && lectureAuto.getStatus() == Timeline.Status.RUNNING;
    }

    private void basculerLecture() {
        if (estEnLecture()) {
            arreterLecture();
        } else {
            if (indexCoup >= partie.coups().size()) {
                allerAuDebut();
            }
            demarrerLecture();
        }
    }

    private void demarrerLecture() {
        arreterLecture();
        int delaiMs = vitesseRapide ? 420 : 900;
        lectureAuto = new Timeline(new KeyFrame(Duration.millis(delaiMs), e -> {
            if (indexCoup < partie.coups().size()) {
                avancerUnCoup(true);
            } else {
                arreterLecture();
            }
        }));
        lectureAuto.setCycleCount(Timeline.INDEFINITE);
        lectureAuto.play();
        btnLecture.setText("⏸ Pause");
    }

    private void arreterLecture() {
        if (lectureAuto != null) {
            lectureAuto.stop();
            lectureAuto = null;
        }
        btnLecture.setText("▶ Lecture");
    }

    private void allerAuDebut() {
        arreterLecture();
        grillePlateau.getChildren().removeAll(tuilesAffichees);
        tuilesAffichees.clear();
        indexCoup = 0;
        mettreAJourStatut();
    }

    private void coupPrecedent() {
        arreterLecture();
        if (indexCoup <= 0 || tuilesAffichees.isEmpty()) {
            return;
        }
        ImageView derniere = tuilesAffichees.remove(tuilesAffichees.size() - 1);
        grillePlateau.getChildren().remove(derniere);
        indexCoup--;
        surlignerDerniereTuile();
        mettreAJourStatut();
    }

    private void coupSuivantManuel() {
        arreterLecture();
        if (indexCoup < partie.coups().size()) {
            avancerUnCoup(true);
        }
    }

    private void allerALaFin() {
        arreterLecture();
        while (indexCoup < partie.coups().size()) {
            avancerUnCoup(false);
        }
        surlignerDerniereTuile();
        mettreAJourStatut();
    }

    private void avancerUnCoup(boolean animerEtSon) {
        CoupReplay coup = partie.coups().get(indexCoup);
        ImageView iv = creerImageTuile(coup.tuile().cheminImage(), 9);
        iv.getStyleClass().add("tile-placed");
        grillePlateau.add(iv, coup.col(), coup.ligne());
        tuilesAffichees.add(iv);
        indexCoup++;
        surlignerDerniereTuile();

        if (animerEtSon) {
            EffetsSonores.jouer(EffetsSonores.Effet.POSE_TUILE);
            if (PreferencesJeu.animationsActives()) {
                ScaleTransition pop = new ScaleTransition(Duration.millis(190), iv);
                pop.setFromX(0.7);
                pop.setFromY(0.7);
                pop.setToX(1.0);
                pop.setToY(1.0);
                FadeTransition fade = new FadeTransition(Duration.millis(190), iv);
                fade.setFromValue(0.2);
                fade.setToValue(1.0);
                new ParallelTransition(pop, fade).play();
            }
        }
        mettreAJourStatut();
        if (indexCoup >= partie.coups().size()) {
            arreterLecture();
        }
    }

    private void surlignerDerniereTuile() {
        for (ImageView iv : tuilesAffichees) {
            iv.getStyleClass().remove("case-valide");
        }
        if (!tuilesAffichees.isEmpty()) {
            tuilesAffichees.get(tuilesAffichees.size() - 1).getStyleClass().add("case-valide");
        }
    }

    private void mettreAJourStatut() {
        int total = partie.coups().size();
        int score1 = 0;
        int score2 = 0;
        for (int i = 0; i < indexCoup; i++) {
            CoupReplay c = partie.coups().get(i);
            if (partie.joueur1().equals(c.joueur())) {
                score1 += c.points();
            } else {
                score2 += c.points();
            }
        }
        labelScoreJ1.setText("Points gagnés : " + score1 + "  (final : " + partie.score1() + ")");
        labelScoreJ2.setText("Points gagnés : " + score2 + "  (final : " + partie.score2() + ")");

        carteJ1.getStyleClass().remove("hud-player-active");
        carteJ2.getStyleClass().remove("hud-player-active");
        badgeActifJ1.setVisible(false);
        badgeActifJ2.setVisible(false);

        if (indexCoup == 0) {
            labelStatut.setText("Début de la partie (0 / " + total + " coups)");
            return;
        }
        CoupReplay dernier = partie.coups().get(indexCoup - 1);
        boolean estJ1 = partie.joueur1().equals(dernier.joueur());
        if (estJ1) {
            carteJ1.getStyleClass().add("hud-player-active");
            badgeActifJ1.setVisible(true);
        } else {
            carteJ2.getStyleClass().add("hud-player-active");
            badgeActifJ2.setVisible(true);
        }

        String bonus = dernier.points() > 0 ? " (+" + dernier.points() + " pts)" : "";
        labelStatut.setText("Coup " + indexCoup + " / " + total + "  —  " + dernier.joueur() + " joue en ("
                + (dernier.col() + 1) + ", " + (dernier.ligne() + 1) + ")" + bonus);
    }
}
