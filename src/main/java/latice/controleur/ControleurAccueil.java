package latice.controleur;

import java.io.IOException;
import java.util.Optional;
import java.util.prefs.Preferences;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import latice.metier.SuccesJeu;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;
import latice.enumeration.Couleur;
import latice.metier.GestionProfils;
import latice.metier.HistoriqueParties;
import latice.metier.Sauvegarde;

public class ControleurAccueil {

    private static final Logger LOG = LoggerFactory.getLogger(ControleurAccueil.class);
    private static final Preferences PREFS = Preferences.userNodeForPackage(ControleurAccueil.class);
    private static final String CLE_PSEUDO1 = "dernier_pseudo1";
    private static final String CLE_PSEUDO2 = "dernier_pseudo2";
    private static final String CLE_COULEUR1 = "derniere_couleur1";
    private static final String CLE_COULEUR2 = "derniere_couleur2";

    @FXML private TextField nomJoueur1;
    @FXML private TextField nomJoueur2;
    @FXML private Button boutonParametresAccueil;
    @FXML private Label labelErreur;
    @FXML private Region fondRegion;
    @FXML private Pane floatingPane;
    @FXML private HBox swatchesJoueur1;
    @FXML private HBox swatchesJoueur2;
    @FXML private HBox pucesProfilsJ1;
    @FXML private HBox pucesProfilsJ2;
    @FXML private ListView<String> listeHistorique;
    @FXML private Button boutonRevoirPartie;
    @FXML private Button boutonRenommerReplay;
    @FXML private Button boutonSupprimerReplay;
    @FXML private ListView<String> listeProfils;
    @FXML private Label labelTitreFormProfil;
    @FXML private TextField champNomProfil;
    @FXML private HBox swatchesProfil;
    @FXML private Label labelStatutProfil;
    @FXML private VBox blocStatsProfil;
    @FXML private Label labelStatsProfilLigne1;
    @FXML private Label labelStatsProfilLigne2;
    @FXML private FlowPane grilleSuccesProfil;
    @FXML private Button boutonSupprimerProfil;
    @FXML private Button boutonFormatSimple;
    @FXML private Button boutonFormatBo3;
    @FXML private Button boutonChronoOff;
    @FXML private Button boutonChrono20;
    @FXML private Button boutonChrono30;
    @FXML private Button boutonContinuer;
    @FXML private Button boutonMode2Joueurs;
    @FXML private Button boutonModeSolo;
    @FXML private VBox blocJoueur2;

    @FXML private Region panneauMenu;
    @FXML private Region panneauNouvellePartie;
    @FXML private Region panneauProfils;
    @FXML private Region panneauReplays;
    @FXML private Region panneauCredits;
    @FXML private javafx.scene.layout.GridPane heroMosaicGrid;

    private Musique musique;
    private Couleur couleurJoueur1;
    private Couleur couleurJoueur2;
    private Couleur couleurProfilEdition = Couleur.BLEU;
    private String profilEnEdition;
    private boolean modeSolo = false;
    private boolean modeBestOf3 = false;
    private int chronoSecondes = 0;
    private java.util.List<HistoriqueParties.Partie> partiesHistorique = java.util.List.of();
    private java.util.List<GestionProfils.Profil> profilsCharges = java.util.List.of();

    @FXML
    public void initialize() {
        ThemeVisuel.lierFond(fondRegion);
        creerDecorationsFlottantes();
        animerMosaiqueAccueil();
        animerMenuAccueil();

        couleurJoueur1 = lireCouleurSauvegardee(CLE_COULEUR1, Couleur.BLEU);
        couleurJoueur2 = lireCouleurSauvegardee(CLE_COULEUR2, Couleur.ROUGE);
        remplirSwatches(swatchesJoueur1, couleurJoueur1, c -> couleurJoueur1 = c);
        remplirSwatches(swatchesJoueur2, couleurJoueur2, c -> couleurJoueur2 = c);
        remplirSwatches(swatchesProfil, couleurProfilEdition, c -> couleurProfilEdition = c);

        boolean partieSauvegardee = Sauvegarde.charger().isPresent();
        boutonContinuer.setVisible(partieSauvegardee);
        boutonContinuer.setManaged(partieSauvegardee);

        nomJoueur1.setText(PREFS.get(CLE_PSEUDO1, ""));
        nomJoueur2.setText(PREFS.get(CLE_PSEUDO2, ""));

        listeHistorique.setPlaceholder(new Label("Aucune partie enregistrée pour l'instant."));
        listeHistorique.getSelectionModel().selectedIndexProperty().addListener((obs, oldIdx, newIdx) -> {
            mettreAJourBoutonsReplays(newIdx == null ? -1 : newIdx.intValue());
        });
        listeHistorique.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                revoirPartieSelectionnee();
            }
        });

        if (listeProfils != null) {
            listeProfils.setPlaceholder(new Label("Aucun profil créé.\nUtilise le formulaire à droite."));
            listeProfils.getSelectionModel().selectedIndexProperty().addListener((obs, oldIdx, newIdx) -> {
                int i = newIdx == null ? -1 : newIdx.intValue();
                if (i >= 0 && i < profilsCharges.size()) {
                    chargerProfilDansFormulaire(profilsCharges.get(i));
                }
            });
        }
    }

    private void mettreAJourBoutonsReplays(int index) {
        boolean valide = index >= 0 && index < partiesHistorique.size();
        boolean aReplay = valide && partiesHistorique.get(index).aUnReplay();
        if (boutonRevoirPartie != null) {
            boutonRevoirPartie.setDisable(!aReplay);
        }
        if (boutonRenommerReplay != null) {
            boutonRenommerReplay.setDisable(!valide);
        }
        if (boutonSupprimerReplay != null) {
            boutonSupprimerReplay.setDisable(!valide);
        }
    }

    @FXML
    private void revoirPartieSelectionnee() {
        int idx = listeHistorique.getSelectionModel().getSelectedIndex();
        if (idx < 0 || idx >= partiesHistorique.size()) {
            return;
        }
        HistoriqueParties.Partie choisie = partiesHistorique.get(idx);
        if (!choisie.aUnReplay()) {
            return;
        }
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        FenetreReplay.ouvrir(choisie);
    }

    @FXML
    private void renommerReplaySelectionne() {
        int idx = listeHistorique.getSelectionModel().getSelectedIndex();
        if (idx < 0 || idx >= partiesHistorique.size()) {
            return;
        }
        HistoriqueParties.Partie choisie = partiesHistorique.get(idx);
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);

        TextInputDialog dialog = new TextInputDialog(choisie.nom());
        dialog.setTitle("Renommer le replay");
        dialog.setHeaderText("Nom de la partie (" + choisie.joueur1() + " vs " + choisie.joueur2() + ")");
        dialog.setContentText("Nouveau nom :");
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        dialog.getDialogPane().getStyleClass().add("dialog-pane-ocean");
        dialog.getDialogPane().lookupAll(".label").forEach(n -> n.getStyleClass().add("label-light"));

        dialog.showAndWait().ifPresent(nouveauNom -> {
            HistoriqueParties.renommer(choisie.id(), nouveauNom);
            rafraichirListeReplays();
        });
    }

    @FXML
    private void supprimerReplaySelectionne() {
        int idx = listeHistorique.getSelectionModel().getSelectedIndex();
        if (idx < 0 || idx >= partiesHistorique.size()) {
            return;
        }
        HistoriqueParties.Partie choisie = partiesHistorique.get(idx);
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);

        ButtonType supprimer = new ButtonType("Supprimer", ButtonBar.ButtonData.OK_DONE);
        ButtonType annuler = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION,
                "Supprimer définitivement cette partie de tes replays ?", supprimer, annuler);
        alerte.setTitle("Supprimer le replay");
        alerte.setHeaderText(choisie.nom().isEmpty()
                ? choisie.joueur1() + " vs " + choisie.joueur2()
                : choisie.nom());
        alerte.getDialogPane().getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        alerte.getDialogPane().getStyleClass().add("dialog-pane-ocean");
        alerte.getDialogPane().lookupAll(".label").forEach(n -> n.getStyleClass().add("label-light"));

        if (alerte.showAndWait().filter(b -> b == supprimer).isPresent()) {
            HistoriqueParties.supprimer(choisie.id());
            rafraichirListeReplays();
        }
    }

    private void rafraichirListeReplays() {
        partiesHistorique = HistoriqueParties.chargerHistorique();
        listeHistorique.getItems().setAll(
                partiesHistorique.stream().map(HistoriqueParties.Partie::resume).toList());
        mettreAJourBoutonsReplays(listeHistorique.getSelectionModel().getSelectedIndex());
    }

    // --- Gestion des profils ---------------------------------------------------------

    private void rafraichirListeProfils() {
        profilsCharges = GestionProfils.chargerProfils();
        if (listeProfils != null) {
            listeProfils.getItems().setAll(
                    profilsCharges.stream().map(p -> p.nom() + "  (" + p.couleur().name().toLowerCase() + ")").toList());
        }
        rafraichirPucesProfilsNouvellePartie();
    }

    private void rafraichirPucesProfilsNouvellePartie() {
        remplirPucesProfils(pucesProfilsJ1, nomJoueur1, swatchesJoueur1, c -> couleurJoueur1 = c);
        remplirPucesProfils(pucesProfilsJ2, nomJoueur2, swatchesJoueur2, c -> couleurJoueur2 = c);
    }

    private void remplirPucesProfils(HBox conteneur, TextField champNom, HBox conteneurSwatches,
            java.util.function.Consumer<Couleur> onCouleur) {
        if (conteneur == null) {
            return;
        }
        conteneur.getChildren().clear();
        for (GestionProfils.Profil profil : profilsCharges) {
            Button puce = new Button(profil.nom());
            puce.getStyleClass().add("btn-mini-pill");
            puce.setOnAction(e -> {
                EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
                champNom.setText(profil.nom());
                onCouleur.accept(profil.couleur());
                conteneurSwatches.getChildren().clear();
                remplirSwatches(conteneurSwatches, profil.couleur(), onCouleur);
            });
            conteneur.getChildren().add(puce);
        }
    }

    private void chargerProfilDansFormulaire(GestionProfils.Profil profil) {
        profilEnEdition = profil.nom();
        couleurProfilEdition = profil.couleur();
        if (labelTitreFormProfil != null) {
            labelTitreFormProfil.setText("MODIFIER LE PROFIL");
        }
        if (champNomProfil != null) {
            champNomProfil.setText(profil.nom());
        }
        if (swatchesProfil != null) {
            swatchesProfil.getChildren().clear();
            remplirSwatches(swatchesProfil, couleurProfilEdition, c -> couleurProfilEdition = c);
        }
        if (boutonSupprimerProfil != null) {
            boutonSupprimerProfil.setDisable(false);
        }
        afficherStatsProfil(profil.nom());
        masquerStatutProfil();
    }

    private void afficherStatsProfil(String nom) {
        if (blocStatsProfil == null) {
            return;
        }
        HistoriqueParties.StatsJoueur stats = HistoriqueParties.statistiquesPour(nom);
        labelStatsProfilLigne1.setText(stats.partiesJouees() + " partie" + (stats.partiesJouees() > 1 ? "s" : "")
                + "  •  " + stats.victoires() + " victoire" + (stats.victoires() > 1 ? "s" : "")
                + " (" + stats.tauxVictoirePct() + " %)");
        labelStatsProfilLigne2.setText("Record points : " + stats.meilleurScore()
                + "  •  Série en cours : " + stats.serieActuelle());
        if (grilleSuccesProfil != null) {
            grilleSuccesProfil.getChildren().clear();
            java.util.Set<SuccesJeu.Succes> debloques = SuccesJeu.obtenirDebloques(nom);
            for (SuccesJeu.Succes succes : SuccesJeu.tousLesSucces()) {
                boolean obtenu = debloques.contains(succes);
                Label puce = new Label((obtenu ? succes.icone() : "🔒") + " " + succes.titre());
                puce.getStyleClass().add(obtenu ? "succes-chip" : "succes-chip-locked");
                puce.setTooltip(new Tooltip(succes.description() + (obtenu ? " (Débloqué)" : " (Verrouillé)")));
                grilleSuccesProfil.getChildren().add(puce);
            }
        }
        blocStatsProfil.setVisible(true);
        blocStatsProfil.setManaged(true);
    }

    private void masquerStatsProfil() {
        if (blocStatsProfil != null) {
            blocStatsProfil.setVisible(false);
            blocStatsProfil.setManaged(false);
        }
    }

    @FXML
    private void nouveauProfil() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        profilEnEdition = null;
        couleurProfilEdition = Couleur.BLEU;
        if (listeProfils != null) {
            listeProfils.getSelectionModel().clearSelection();
        }
        if (labelTitreFormProfil != null) {
            labelTitreFormProfil.setText("CRÉER UN PROFIL");
        }
        if (champNomProfil != null) {
            champNomProfil.clear();
            champNomProfil.requestFocus();
        }
        if (swatchesProfil != null) {
            swatchesProfil.getChildren().clear();
            remplirSwatches(swatchesProfil, couleurProfilEdition, c -> couleurProfilEdition = c);
        }
        if (boutonSupprimerProfil != null) {
            boutonSupprimerProfil.setDisable(true);
        }
        masquerStatsProfil();
        masquerStatutProfil();
    }

    @FXML
    private void enregistrerProfil() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        String nom = champNomProfil == null ? "" : champNomProfil.getText().trim();
        if (nom.isEmpty()) {
            afficherStatutProfil("Indique un pseudo avant d'enregistrer.");
            return;
        }
        if (profilEnEdition == null) {
            GestionProfils.enregistrerProfil(nom, couleurProfilEdition);
            afficherStatutProfil("Profil « " + nom + " » créé !");
        } else {
            GestionProfils.modifierProfil(profilEnEdition, nom, couleurProfilEdition);
            afficherStatutProfil("Profil « " + nom + " » mis à jour !");
        }
        profilEnEdition = nom;
        rafraichirListeProfils();
        if (boutonSupprimerProfil != null) {
            boutonSupprimerProfil.setDisable(false);
        }
    }

    @FXML
    private void supprimerProfilSelectionne() {
        if (profilEnEdition == null) {
            return;
        }
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        String cible = profilEnEdition;
        GestionProfils.supprimerProfil(cible);
        rafraichirListeProfils();
        nouveauProfil();
        afficherStatutProfil("Profil « " + cible + " » supprimé.");
    }

    private void afficherStatutProfil(String msg) {
        if (labelStatutProfil != null) {
            labelStatutProfil.setText(msg);
            labelStatutProfil.setVisible(true);
            labelStatutProfil.setManaged(true);
        }
    }

    private void masquerStatutProfil() {
        if (labelStatutProfil != null) {
            labelStatutProfil.setVisible(false);
            labelStatutProfil.setManaged(false);
        }
    }

    private void animerMenuAccueil() {
        if (panneauMenu instanceof HBox hbox && hbox.getChildren().size() >= 2) {
            javafx.scene.Node gauche = hbox.getChildren().get(0);
            javafx.scene.Node droite = hbox.getChildren().get(1);

            if (PreferencesJeu.animationsActives()) {
                gauche.setOpacity(0);
                gauche.setTranslateX(-24);
                FadeTransition fg = new FadeTransition(Duration.millis(480), gauche);
                fg.setToValue(1);
                TranslateTransition tg = new TranslateTransition(Duration.millis(480), gauche);
                tg.setToX(0);
                tg.setInterpolator(Interpolator.EASE_OUT);
                new ParallelTransition(fg, tg).play();

                droite.setOpacity(0);
                droite.setTranslateX(24);
                FadeTransition fd = new FadeTransition(Duration.millis(520), droite);
                fd.setToValue(1);
                TranslateTransition td = new TranslateTransition(Duration.millis(520), droite);
                td.setToX(0);
                td.setInterpolator(Interpolator.EASE_OUT);
                ParallelTransition entreeDroite = new ParallelTransition(fd, td);
                entreeDroite.setDelay(Duration.millis(90));
                entreeDroite.play();
            }

            if (droite instanceof VBox menuBox) {
                for (javafx.scene.Node enfant : menuBox.getChildren()) {
                    if (enfant instanceof Button btn) {
                        btn.setOnMouseEntered(e -> {
                            if (!PreferencesJeu.animationsActives()) {
                                return;
                            }
                            TranslateTransition glisse = new TranslateTransition(Duration.millis(140), btn);
                            glisse.setToX(6);
                            glisse.setInterpolator(Interpolator.EASE_OUT);
                            glisse.play();
                        });
                        btn.setOnMouseExited(e -> {
                            TranslateTransition retour = new TranslateTransition(Duration.millis(140), btn);
                            retour.setToX(0);
                            retour.setInterpolator(Interpolator.EASE_OUT);
                            retour.play();
                        });
                    }
                }
            }
        }
    }

    private void animerMosaiqueAccueil() {
        if (heroMosaicGrid == null) {
            return;
        }
        int idx = 0;
        for (javafx.scene.Node n : heroMosaicGrid.getChildren()) {
            if (n instanceof ImageView iv) {
                Rectangle clip = new Rectangle(56, 56);
                clip.setArcWidth(12);
                clip.setArcHeight(12);
                iv.setClip(clip);
                iv.getStyleClass().add("tile-placed");
                if (PreferencesJeu.animationsActives()) {
                    ScaleTransition pulse = new ScaleTransition(Duration.seconds(2.4 + (idx % 3) * 0.35), iv);
                    pulse.setFromX(1.0);
                    pulse.setFromY(1.0);
                    pulse.setToX(1.06);
                    pulse.setToY(1.06);
                    pulse.setAutoReverse(true);
                    pulse.setCycleCount(ScaleTransition.INDEFINITE);
                    pulse.setDelay(Duration.millis(idx * 180L));
                    pulse.play();
                }
                idx++;
            }
        }
    }

    private void creerDecorationsFlottantes() {
        // Décorations discrètes, cantonnées aux bords gauche/droite pour ne jamais recouvrir la carte centrale.
        String[] images = {
            "/images/img_Latice/img/fleur_bleu.png",
            "/images/img_Latice/img/oiseau_rouge.png",
            "/images/img_Latice/img/tortue_vert.png",
            "/images/img_Latice/img/dauphin_cyan.png",
            "/images/img_Latice/img/lezard_magenta.png",
            "/images/img_Latice/img/plume_jaune.png"
        };

        double[][] positions = {
            {52, 72},
            {806, 72},
            {38, 304},
            {820, 304},
            {56, 540},
            {802, 540}
        };

        for (int i = 0; i < images.length; i++) {
            ImageView imageView = new ImageView(new Image(getClass().getResourceAsStream(images[i])));
            Rectangle clip = new Rectangle(42, 42);
            clip.setArcWidth(14);
            clip.setArcHeight(14);
            imageView.setClip(clip);
            imageView.setFitWidth(42);
            imageView.setFitHeight(42);
            imageView.setOpacity(0.68);
            imageView.getStyleClass().add("tile-placed");

            imageView.setLayoutX(positions[i][0]);
            imageView.setLayoutY(positions[i][1]);

            if (PreferencesJeu.animationsActives()) {
                ScaleTransition zoom = new ScaleTransition(Duration.seconds(2.8 + (i % 3) * 0.4), imageView);
                zoom.setFromX(1.0);
                zoom.setFromY(1.0);
                zoom.setToX(1.10);
                zoom.setToY(1.10);
                zoom.setAutoReverse(true);
                zoom.setCycleCount(ScaleTransition.INDEFINITE);
                zoom.play();

                TranslateTransition flotte = new TranslateTransition(Duration.seconds(3.2 + (i % 2) * 0.6), imageView);
                flotte.setByY(i % 2 == 0 ? -9 : 9);
                flotte.setAutoReverse(true);
                flotte.setCycleCount(TranslateTransition.INDEFINITE);
                flotte.play();

                RotateTransition oscille = new RotateTransition(Duration.seconds(4.2 + (i % 3) * 0.5), imageView);
                oscille.setFromAngle(i % 2 == 0 ? -6 : 6);
                oscille.setToAngle(i % 2 == 0 ? 6 : -6);
                oscille.setAutoReverse(true);
                oscille.setCycleCount(RotateTransition.INDEFINITE);
                oscille.play();
            }

            floatingPane.getChildren().add(imageView);
        }
    }

    private Couleur lireCouleurSauvegardee(String cle, Couleur parDefaut) {
        try {
            return Couleur.valueOf(PREFS.get(cle, parDefaut.name()));
        } catch (IllegalArgumentException e) {
            return parDefaut;
        }
    }

    private void remplirSwatches(HBox conteneur, Couleur selection, java.util.function.Consumer<Couleur> onChoix) {
        for (Couleur couleur : Couleur.values()) {
            Button pastille = new Button();
            pastille.getStyleClass().add("swatch");
            pastille.setStyle("-fx-background-color: " + CouleurUI.hex(couleur) + ";");
            if (couleur == selection) {
                pastille.getStyleClass().add("swatch-selectionne");
            }
            pastille.setOnAction(e -> {
                EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
                onChoix.accept(couleur);
                for (javafx.scene.Node n : conteneur.getChildren()) {
                    n.getStyleClass().remove("swatch-selectionne");
                }
                pastille.getStyleClass().add("swatch-selectionne");
            });
            conteneur.getChildren().add(pastille);
        }
    }

    public void mettreMusique(Musique musique) {
        this.musique = musique;
    }

    // --- Mode de jeu -------------------------------------------------------------------

    @FXML
    private void choisirMode2Joueurs() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        modeSolo = false;
        blocJoueur2.setVisible(true);
        blocJoueur2.setManaged(true);
        boutonMode2Joueurs.getStyleClass().add("swatch-selectionne");
        boutonModeSolo.getStyleClass().remove("swatch-selectionne");
    }

    @FXML
    private void choisirModeSolo() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        modeSolo = true;
        blocJoueur2.setVisible(false);
        blocJoueur2.setManaged(false);
        boutonModeSolo.getStyleClass().add("swatch-selectionne");
        boutonMode2Joueurs.getStyleClass().remove("swatch-selectionne");
    }

    // --- Navigation entre panneaux -------------------------------------------------

    @FXML
    private void afficherPanneauMenu() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        basculerVers(panneauMenu);
    }

    @FXML
    private void afficherPanneauNouvellePartie() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        rafraichirListeProfils();
        basculerVers(panneauNouvellePartie);
    }

    @FXML
    private void afficherPanneauProfils() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        rafraichirListeProfils();
        nouveauProfil();
        basculerVers(panneauProfils);
    }

    @FXML
    private void afficherPanneauReplays() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        rafraichirListeReplays();
        basculerVers(panneauReplays);
    }

    @FXML
    private void afficherPanneauCredits() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        basculerVers(panneauCredits);
    }

    private void basculerVers(Region panneauCible) {
        Region[] tous = {panneauMenu, panneauNouvellePartie, panneauProfils, panneauReplays, panneauCredits};
        if (!PreferencesJeu.animationsActives()) {
            for (Region panneau : tous) {
                if (panneau == null) {
                    continue;
                }
                boolean estCible = panneau == panneauCible;
                panneau.setVisible(estCible);
                panneau.setManaged(estCible);
                panneau.setOpacity(estCible ? 1 : 0);
                panneau.setTranslateY(0);
            }
            return;
        }
        for (Region panneau : tous) {
            if (panneau != null && panneau != panneauCible && panneau.isVisible()) {
                FadeTransition sortie = new FadeTransition(Duration.millis(160), panneau);
                sortie.setToValue(0);
                sortie.setOnFinished(e -> {
                    panneau.setVisible(false);
                    panneau.setManaged(false);
                });
                sortie.play();
            }
        }
        panneauCible.setOpacity(0);
        panneauCible.setTranslateY(14);
        panneauCible.setVisible(true);
        panneauCible.setManaged(true);
        FadeTransition entree = new FadeTransition(Duration.millis(230), panneauCible);
        entree.setToValue(1);
        TranslateTransition glisse = new TranslateTransition(Duration.millis(230), panneauCible);
        glisse.setToY(0);
        glisse.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(entree, glisse).play();
    }

    // --- Nouvelle partie -------------------------------------------------------------

    @FXML
    private void validerJouerLatice(Event event) {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        String joueur1 = nomJoueur1.getText().trim();
        String joueur2 = modeSolo ? "IA" : nomJoueur2.getText().trim();

        if (joueur1.isEmpty() || (!modeSolo && joueur2.isEmpty())) {
            afficherErreur("Les pseudos doivent être renseignés.");
            return;
        }
        if (!modeSolo && joueur1.equalsIgnoreCase(joueur2)) {
            afficherErreur("Les deux joueurs doivent avoir des pseudos différents.");
            return;
        }
        masquerErreur();

        if (Sauvegarde.existe() && !confirmerRemplacementDeLaSauvegarde()) {
            return;
        }

        PREFS.put(CLE_PSEUDO1, joueur1);
        PREFS.put(CLE_COULEUR1, couleurJoueur1.name());
        if (!modeSolo) {
            PREFS.put(CLE_PSEUDO2, joueur2);
            PREFS.put(CLE_COULEUR2, couleurJoueur2.name());
        }

        afficherEcranChargement((Stage) nomJoueur1.getScene().getWindow(), joueur1, joueur2);
    }

    private boolean confirmerRemplacementDeLaSauvegarde() {
        ButtonType remplacer = new ButtonType("Remplacer", ButtonBar.ButtonData.OK_DONE);
        ButtonType annuler = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION,
                "Une partie en cours est sauvegardée. Commencer une nouvelle partie la remplacera définitivement.",
                remplacer, annuler);
        alerte.setTitle("Partie sauvegardée");
        alerte.setHeaderText("Remplacer la partie en cours ?");
        alerte.getDialogPane().getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        alerte.getDialogPane().getStyleClass().add("dialog-pane-ocean");
        alerte.getDialogPane().lookupAll(".label").forEach(n -> n.getStyleClass().add("label-light"));
        return alerte.showAndWait().filter(bouton -> bouton == remplacer).isPresent();
    }

    @FXML
    private void continuerPartie() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        Optional<Sauvegarde> sauvegarde = Sauvegarde.charger();
        if (sauvegarde.isEmpty()) {
            boutonContinuer.setVisible(false);
            boutonContinuer.setManaged(false);
            return;
        }
        try {
            Navigation.reprendrePartie((Stage) boutonContinuer.getScene().getWindow(), musique, sauvegarde.get());
        } catch (IOException e) {
            LOG.error("Impossible de reprendre la partie sauvegardée", e);
        }
    }

    private void afficherErreur(String message) {
        labelErreur.setText(message);
        labelErreur.setVisible(true);
        labelErreur.setManaged(true);
    }

    private void masquerErreur() {
        labelErreur.setVisible(false);
        labelErreur.setManaged(false);
    }

    @FXML
    private void ouvrirReglesAccueil() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        ControleurParametres.afficherRegles();
    }

    private void afficherEcranChargement(Stage primaryStage, String joueur1, String joueur2) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ihm/Chargement.fxml"));
            Parent root = loader.load();

            ControleurChargement controleurChargement = loader.getController();

            controleurChargement.mettreSurChargementTermine(() -> {
                try {
                    chargerPlateauDeJeu(primaryStage, joueur1, joueur2);

                } catch (IOException e) {
                    LOG.error("Impossible de charger le plateau de jeu", e);
                }
            });

            Scene scene = new Scene(root);
            primaryStage.setTitle("Chargement du jeu...");
            primaryStage.getIcons().add(new Image(getClass().getResourceAsStream("/images/img_Latice/img/icone.png")));
            primaryStage.setScene(scene);
            primaryStage.show();

        } catch (IOException e) {
            LOG.error("Impossible d'afficher l'écran de chargement", e);
        }
    }

    @FXML
    private void choisirFormatSimple() {
        definirFormat(false);
    }

    @FXML
    private void choisirFormatBo3() {
        definirFormat(true);
    }

    private void definirFormat(boolean bo3) {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        modeBestOf3 = bo3;
        if (boutonFormatSimple != null) {
            boutonFormatSimple.getStyleClass().remove("option-pill-active");
            if (!bo3) {
                boutonFormatSimple.getStyleClass().add("option-pill-active");
            }
        }
        if (boutonFormatBo3 != null) {
            boutonFormatBo3.getStyleClass().remove("option-pill-active");
            if (bo3) {
                boutonFormatBo3.getStyleClass().add("option-pill-active");
            }
        }
    }

    @FXML
    private void choisirChronoOff() {
        definirChrono(0);
    }

    @FXML
    private void choisirChrono20() {
        definirChrono(20);
    }

    @FXML
    private void choisirChrono30() {
        definirChrono(30);
    }

    private void definirChrono(int secondes) {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        chronoSecondes = secondes;
        for (Button b : new Button[] {boutonChronoOff, boutonChrono20, boutonChrono30}) {
            if (b != null) {
                b.getStyleClass().remove("option-pill-active");
            }
        }
        Button actif = secondes == 20 ? boutonChrono20 : (secondes == 30 ? boutonChrono30 : boutonChronoOff);
        if (actif != null) {
            actif.getStyleClass().add("option-pill-active");
        }
    }

    private void chargerPlateauDeJeu(Stage primaryStage, String joueur1, String joueur2) throws IOException {
        Navigation.demarrerPartie(primaryStage, musique, joueur1, joueur2, couleurJoueur1, couleurJoueur2,
                modeSolo, chronoSecondes, modeBestOf3, 0, 0);
    }

    @FXML
    private void ouvrirParametresAccueil() {
        EffetsSonores.jouer(EffetsSonores.Effet.CLIC);
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/ihm/Parametre.fxml"));
            Parent root = fxmlLoader.load();

            ControleurParametres controleurParametres = fxmlLoader.getController();

            controleurParametres.mettreMusique(musique);

            Stage stage = new Stage();
            stage.setTitle("Paramètres");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.show();

        } catch (IOException e) {
            LOG.error("Impossible d'ouvrir les paramètres", e);
        }
    }

    @FXML
    private void quitterApplication() {
        Platform.exit();
    }
}
