package latice.controleur;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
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
import latice.metier.HistoriqueParties;
import latice.metier.JoueurArtificiel;
import latice.metier.Sauvegarde;

public class ControleurParametres {

    @FXML private Slider sliderVolume;
    @FXML private Label labelVolumePct;
    @FXML private Button btnMuet;
    @FXML private HBox conteneurMusiques;
    @FXML private GridPane grilleFonds;
    @FXML private Region fondRegion;
    @FXML private CheckBox caseEffetsSonores;

    @FXML private Button btnOngletAudioVisuel;
    @FXML private Button btnOngletJeuIA;
    @FXML private VBox ongletAudioVisuel;
    @FXML private VBox ongletJeuIA;

    @FXML private CheckBox caseAidePlacement;
    @FXML private CheckBox caseAnimations;
    @FXML private HBox conteneurDifficulteIA;
    @FXML private HBox conteneurVitesseIA;
    @FXML private Button btnViderHistorique;
    @FXML private Button btnSupprimerSauvegarde;
    @FXML private Label labelStatutDonnees;

    private Musique musique;
    private double dernierVolumeNonNul = 0.5;

    public void mettreMusique(Musique musique) {
        this.musique = musique;
        if (sliderVolume != null && musique != null) {
            definirControlesMusique();
        }
    }

    @FXML
    private void initialize() {
        ThemeVisuel.lierFond(fondRegion);

        construireSelecteurMusiques();
        construireGalerieFonds();
        construireSelecteurDifficulteIA();
        construireSelecteurVitesseIA();
        rafraichirBoutonsDonnees();

        caseEffetsSonores.setSelected(EffetsSonores.sontActifs());
        caseEffetsSonores.selectedProperty().addListener((obs, oldVal, actif) -> {
            EffetsSonores.definirActifs(actif);
            if (actif) {
                EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
            }
        });

        caseAidePlacement.setSelected(PreferencesJeu.aidePlacementActive());
        caseAidePlacement.selectedProperty().addListener((obs, oldVal, actif) -> {
            EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
            PreferencesJeu.definirAidePlacement(actif);
        });

        caseAnimations.setSelected(PreferencesJeu.animationsActives());
        caseAnimations.selectedProperty().addListener((obs, oldVal, actif) -> {
            EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
            PreferencesJeu.definirAnimations(actif);
        });

        sliderVolume.valueProperty().addListener((obs, oldVal, newVal) -> {
            double v = newVal.doubleValue();
            if (v > 0.01) {
                dernierVolumeNonNul = v;
            }
            mettreAJourAffichageVolume(v);
            if (this.musique != null) {
                this.musique.definirVolume(v);
            }
        });

        if (musique != null) {
            definirControlesMusique();
        } else {
            mettreAJourAffichageVolume(sliderVolume.getValue());
        }
    }

    @FXML
    private void afficherOngletAudioVisuel() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        activerOnglet(true);
    }

    @FXML
    private void afficherOngletJeuIA() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        rafraichirBoutonsDonnees();
        activerOnglet(false);
    }

    private void activerOnglet(boolean audioVisuel) {
        ongletAudioVisuel.setVisible(audioVisuel);
        ongletAudioVisuel.setManaged(audioVisuel);
        ongletJeuIA.setVisible(!audioVisuel);
        ongletJeuIA.setManaged(!audioVisuel);

        btnOngletAudioVisuel.getStyleClass().remove("settings-tab-active");
        btnOngletJeuIA.getStyleClass().remove("settings-tab-active");
        if (audioVisuel) {
            btnOngletAudioVisuel.getStyleClass().add("settings-tab-active");
        } else {
            btnOngletJeuIA.getStyleClass().add("settings-tab-active");
        }
    }

    private void construireSelecteurDifficulteIA() {
        if (conteneurDifficulteIA == null) {
            return;
        }
        conteneurDifficulteIA.getChildren().clear();
        for (JoueurArtificiel.Difficulte diff : JoueurArtificiel.Difficulte.values()) {
            Button btn = new Button(diff.nomAffiche());
            btn.getStyleClass().add("option-pill");
            btn.setUserData(diff);
            btn.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(btn, Priority.ALWAYS);
            btn.setOnAction(e -> {
                EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
                PreferencesJeu.definirDifficulteIA(diff);
                rafraichirSelectionDifficulteIA();
            });
            conteneurDifficulteIA.getChildren().add(btn);
        }
        rafraichirSelectionDifficulteIA();
    }

    private void rafraichirSelectionDifficulteIA() {
        if (conteneurDifficulteIA == null) {
            return;
        }
        JoueurArtificiel.Difficulte active = PreferencesJeu.difficulteIA();
        for (javafx.scene.Node n : conteneurDifficulteIA.getChildren()) {
            n.getStyleClass().remove("option-pill-active");
            if (active.equals(n.getUserData())) {
                n.getStyleClass().add("option-pill-active");
            }
        }
    }

    private void construireSelecteurVitesseIA() {
        if (conteneurVitesseIA == null) {
            return;
        }
        conteneurVitesseIA.getChildren().clear();
        for (PreferencesJeu.VitesseIA vitesse : PreferencesJeu.VitesseIA.values()) {
            Button btn = new Button(vitesse.nomAffiche());
            btn.getStyleClass().add("option-pill");
            btn.setUserData(vitesse);
            btn.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(btn, Priority.ALWAYS);
            btn.setOnAction(e -> {
                EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
                PreferencesJeu.definirVitesseIA(vitesse);
                rafraichirSelectionVitesseIA();
            });
            conteneurVitesseIA.getChildren().add(btn);
        }
        rafraichirSelectionVitesseIA();
    }

    private void rafraichirSelectionVitesseIA() {
        if (conteneurVitesseIA == null) {
            return;
        }
        PreferencesJeu.VitesseIA active = PreferencesJeu.vitesseIA();
        for (javafx.scene.Node n : conteneurVitesseIA.getChildren()) {
            n.getStyleClass().remove("option-pill-active");
            if (active.equals(n.getUserData())) {
                n.getStyleClass().add("option-pill-active");
            }
        }
    }

    private void rafraichirBoutonsDonnees() {
        if (btnSupprimerSauvegarde != null) {
            btnSupprimerSauvegarde.setDisable(!Sauvegarde.existe());
        }
        if (btnViderHistorique != null) {
            btnViderHistorique.setDisable(HistoriqueParties.chargerHistorique().isEmpty());
        }
    }

    private boolean confirmerAction(String titre, String message) {
        ButtonType confirmer = new ButtonType("Confirmer", ButtonBar.ButtonData.OK_DONE);
        ButtonType annuler = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION, message, confirmer, annuler);
        alerte.setTitle(titre);
        alerte.setHeaderText(titre);
        alerte.getDialogPane().getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        alerte.getDialogPane().getStyleClass().add("dialog-pane-ocean");
        alerte.getDialogPane().lookupAll(".label").forEach(n -> n.getStyleClass().add("label-light"));
        return alerte.showAndWait().filter(b -> b == confirmer).isPresent();
    }

    @FXML
    private void viderHistorique() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        if (!confirmerAction("Vider l'historique", "Supprimer définitivement toutes les parties de l'historique ?")) {
            return;
        }
        HistoriqueParties.vider();
        rafraichirBoutonsDonnees();
        afficherStatutDonnees("Historique vidé.");
    }

    @FXML
    private void supprimerSauvegarde() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        if (!confirmerAction("Effacer la sauvegarde", "Supprimer la partie actuellement sauvegardée ?")) {
            return;
        }
        Sauvegarde.supprimer();
        rafraichirBoutonsDonnees();
        afficherStatutDonnees("Sauvegarde supprimée.");
    }

    private void afficherStatutDonnees(String texte) {
        if (labelStatutDonnees != null) {
            labelStatutDonnees.setText(texte);
            labelStatutDonnees.setVisible(true);
            labelStatutDonnees.setManaged(true);
        }
    }

    private void definirControlesMusique() {
        double vol = musique.recupereVolume();
        if (vol > 0.01) {
            dernierVolumeNonNul = vol;
        }
        sliderVolume.setValue(vol);
        mettreAJourAffichageVolume(vol);
        rafraichirSelectionMusique();
    }

    private void mettreAJourAffichageVolume(double volume) {
        int pct = (int) Math.round(volume * 100);
        if (labelVolumePct != null) {
            labelVolumePct.setText(pct + " %");
        }
        if (btnMuet != null) {
            btnMuet.setText(pct == 0 ? "🔇" : (pct < 45 ? "🔉" : "🔊"));
        }
    }

    private void construireSelecteurMusiques() {
        if (conteneurMusiques == null) {
            return;
        }
        conteneurMusiques.getChildren().clear();
        for (PisteMusicale piste : PisteMusicale.values()) {
            Button btn = new Button("♫  " + piste.nomAffiche());
            btn.getStyleClass().add("option-pill");
            btn.setUserData(piste);
            btn.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(btn, Priority.ALWAYS);
            btn.setOnAction(e -> {
                EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
                if (this.musique != null) {
                    this.musique.changerPiste(piste);
                }
                rafraichirSelectionMusique();
            });
            conteneurMusiques.getChildren().add(btn);
        }
        rafraichirSelectionMusique();
    }

    private void rafraichirSelectionMusique() {
        if (conteneurMusiques == null) {
            return;
        }
        PisteMusicale active = musique != null ? musique.pisteActuelle() : PisteMusicale.parDefaut();
        for (javafx.scene.Node n : conteneurMusiques.getChildren()) {
            n.getStyleClass().remove("option-pill-active");
            if (active.equals(n.getUserData())) {
                n.getStyleClass().add("option-pill-active");
            }
        }
    }

    private void construireGalerieFonds() {
        if (grilleFonds == null) {
            return;
        }
        grilleFonds.getChildren().clear();
        FondEcran[] fonds = FondEcran.values();
        int colonnes = 3;
        for (int i = 0; i < fonds.length; i++) {
            FondEcran fond = fonds[i];
            Region apercu = new Region();
            apercu.setPrefSize(142, 62);
            apercu.setMinSize(142, 62);
            apercu.setMaxSize(142, 62);
            apercu.getStyleClass().addAll("bg-preview-thumb", fond.classeCss());

            Label nom = new Label(fond.toString());
            nom.getStyleClass().add("bg-preview-label");

            VBox carte = new VBox(5, apercu, nom);
            carte.setAlignment(Pos.CENTER);
            carte.getStyleClass().add("bg-preview-card");
            carte.setUserData(fond);
            carte.setOnMouseClicked(e -> {
                EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
                ThemeVisuel.definirFond(fond);
                rafraichirSelectionFond();
            });

            grilleFonds.add(carte, i % colonnes, i / colonnes);
        }
        rafraichirSelectionFond();
    }

    private void rafraichirSelectionFond() {
        if (grilleFonds == null) {
            return;
        }
        FondEcran actif = ThemeVisuel.fondActuel();
        for (javafx.scene.Node n : grilleFonds.getChildren()) {
            n.getStyleClass().remove("bg-preview-active");
            if (actif.equals(n.getUserData())) {
                n.getStyleClass().add("bg-preview-active");
            }
        }
    }

    @FXML
    private void basculerMuet() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        if (sliderVolume.getValue() > 0.01) {
            dernierVolumeNonNul = sliderVolume.getValue();
            sliderVolume.setValue(0);
        } else {
            sliderVolume.setValue(Math.max(0.25, dernierVolumeNonNul));
        }
    }

    @FXML
    private void testerEffetSonore() {
        if (!EffetsSonores.sontActifs()) {
            EffetsSonores.definirActifs(true);
            caseEffetsSonores.setSelected(true);
        }
        EffetsSonores.jouer(EffetsSonores.Effet.POSE_TUILE);
    }

    @FXML
    private void reinitialiserParametres() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        ThemeVisuel.definirFond(FondEcran.parDefaut());
        rafraichirSelectionFond();
        EffetsSonores.definirActifs(true);
        caseEffetsSonores.setSelected(true);
        sliderVolume.setValue(0.5);
        if (musique != null && musique.pisteActuelle() != PisteMusicale.parDefaut()) {
            musique.changerPiste(PisteMusicale.parDefaut());
            rafraichirSelectionMusique();
        }
        PreferencesJeu.reinitialiser();
        caseAidePlacement.setSelected(true);
        caseAnimations.setSelected(true);
        rafraichirSelectionDifficulteIA();
        rafraichirSelectionVitesseIA();
    }

    public static void afficherRegles() {
        VBox listeCartes = new VBox(12);
        listeCartes.setPadding(new Insets(4, 10, 8, 4));
        listeCartes.getChildren().addAll(
                creerCarteRegle("/images/img_Latice/img/bg_moon.png", "1. Objectif & matériel",
                        "Latice se joue sur un plateau 9×9 à 2 joueurs (ou en Solo contre l'IA). Chaque joueur dispose d'une pioche de 36 tuiles (6 couleurs × 6 symboles), d'un rack de 5 tuiles visibles et de 10 tours de jeu. Le but : poser plus de tuiles que son adversaire — ou vider toutes ses tuiles en premier !"),
                creerCarteRegle("/images/img_Latice/img/fleur_bleu.png", "2. Règle de placement (Mosaïque)",
                        "La toute première tuile se pose sur la case Lune au centre.\nEnsuite, chaque tuile posée doit toucher au moins une tuile (haut, bas, gauche ou droite — jamais uniquement en diagonale) et partager la MÊME COULEUR ou le MÊME SYMBOLE avec TOUTES les tuiles qu'elle touche.\nExemple : entre une Fleur Bleue et un Dauphin Rouge, une Fleur Rouge est valide (même symbole que l'une, même couleur que l'autre)."),
                creerCarteRegle("/images/img_Latice/img/bg_sun.png", "3. Points & cases Soleil",
                        "Les points ne sont pas le score final : ce sont une monnaie pour rejouer dans le même tour !\n• 2 tuiles adjacentes : +1 point\n• 3 tuiles adjacentes : +2 points\n• 4 tuiles adjacentes : +4 points\n• Case Soleil : +2 points bonus (cumulable avec les adjacences)."),
                creerCarteRegle("/images/img_Latice/img/plume_jaune.png", "4. Acheter des actions supplémentaires",
                        "Avant de poser ta première tuile du tour, clique sur « ACHETER (2 pts) » pour gagner une action supplémentaire (cumulable tant que tu as des points).\nTu peux alors poser 2, 3 tuiles ou plus dans le même tour ! Le tour se valide automatiquement dès que toutes tes actions sont jouées."),
                creerCarteRegle("/images/img_Latice/img/dauphin_cyan.png", "5. Échanger son rack ou Passer",
                        "Avant d'avoir posé une tuile, tu peux :\n• ÉCHANGER : remet tes 5 tuiles sous ta pioche, en pioche 5 nouvelles et termine ton tour.\n• PASSE : termine ton tour immédiatement.\nEn fin de tour, ton rack se remplit automatiquement jusqu'à 5 tuiles."),
                creerCarteRegle("/images/img_Latice/img/tortue_vert.png", "6. Fin de partie & Vainqueur",
                        "• Victoire immédiate : vider entièrement son rack et sa pioche fait gagner aussitôt.\n• Fin des 10 tours : après 10 tours par joueur, le vainqueur est celui qui a posé le PLUS DE TUILES sur le plateau (égalité si même nombre)."),
                creerCarteRegle("/images/img_Latice/img/oiseau_rouge.png", "7. Astuces stratégiques",
                        "• Vise les cases Soleil tôt dans la partie pour accumuler des points.\n• Dépense tes points en actions supplémentaires : des points non utilisés ne font pas gagner !\n• Maintiens une tuile dans ton rack pour illuminer en or toutes les cases jouables.")
        );

        ScrollPane scrollPane = new ScrollPane(listeCartes);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("scroll-ocean");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        Label titre = new Label("RÈGLES DU JEU");
        titre.getStyleClass().add("panel-title");
        Label separateur = new Label("✦  ───────────  ✦");
        separateur.getStyleClass().add("title-divider");
        Label sousTitre = new Label("Maîtrise les tuiles, les soleils et la mer");
        sousTitre.getStyleClass().add("subtitle");

        VBox entete = new VBox(3, titre, separateur, sousTitre);
        entete.setAlignment(Pos.CENTER);

        Stage reglesStage = new Stage();
        Button boutonFermer = new Button("COMPRIS !");
        boutonFermer.getStyleClass().add("btn-primary");
        boutonFermer.setOnAction(e -> {
            EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
            reglesStage.close();
        });

        VBox contenu = new VBox(14, entete, scrollPane, boutonFermer);
        contenu.setAlignment(Pos.CENTER);
        contenu.setPadding(new Insets(22, 24, 22, 24));

        Region fond = new Region();
        fond.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        fond.getStyleClass().add(ThemeVisuel.fondActuel().classeCss());
        Region scrim = new Region();
        scrim.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        scrim.getStyleClass().add("scrim");

        StackPane racine = new StackPane(fond, scrim, contenu);
        racine.setPrefSize(650, 620);

        Scene scene = new Scene(racine);
        scene.getStylesheets().add(ControleurParametres.class.getResource("/css/theme.css").toExternalForm());
        reglesStage.setTitle("Règles du jeu — Latice");
        reglesStage.getIcons().add(new Image(ControleurParametres.class.getResourceAsStream("/images/img_Latice/img/icone.png")));
        reglesStage.setScene(scene);
        reglesStage.setResizable(false);
        reglesStage.show();
    }

    private static HBox creerCarteRegle(String cheminImage, String titreTexte, String description) {
        ImageView icone = new ImageView(new Image(ControleurParametres.class.getResourceAsStream(cheminImage)));
        icone.setFitWidth(46);
        icone.setFitHeight(46);
        Rectangle clip = new Rectangle(46, 46);
        clip.setArcWidth(12);
        clip.setArcHeight(12);
        icone.setClip(clip);
        icone.getStyleClass().add("tile-placed");

        Label titre = new Label(titreTexte);
        titre.getStyleClass().add("rule-card-title");
        Label corps = new Label(description);
        corps.getStyleClass().add("rule-card-body");
        corps.setWrapText(true);

        VBox texte = new VBox(4, titre, corps);
        HBox.setHgrow(texte, Priority.ALWAYS);

        HBox carte = new HBox(14, icone, texte);
        carte.setAlignment(Pos.CENTER_LEFT);
        carte.getStyleClass().add("rule-card");
        return carte;
    }

    @FXML
    private void fermerFenetre() {
        ((Stage) sliderVolume.getScene().getWindow()).close();
    }
}
