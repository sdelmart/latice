package latice.controleur;

import java.util.prefs.Preferences;

import latice.metier.JoueurArtificiel;

/**
 * Préférences de jeu (aide au placement, animations, difficulté et vitesse de l'IA),
 * persistées entre les lancements via {@link Preferences}.
 */
public final class PreferencesJeu {

    public enum VitesseIA {
        RAPIDE("Rapide", 250),
        NORMALE("Normale", 700),
        POSEE("Posée", 1200);

        private final String nomAffiche;
        private final int delaiMs;

        VitesseIA(String nomAffiche, int delaiMs) {
            this.nomAffiche = nomAffiche;
            this.delaiMs = delaiMs;
        }

        public String nomAffiche() {
            return nomAffiche;
        }

        public int delaiMs() {
            return delaiMs;
        }
    }

    private static final Preferences PREFS = Preferences.userNodeForPackage(PreferencesJeu.class);
    private static final String CLE_AIDE = "aide_placement";
    private static final String CLE_ANIMATIONS = "animations_actives";
    private static final String CLE_DIFFICULTE_IA = "difficulte_ia";
    private static final String CLE_VITESSE_IA = "vitesse_ia";

    private PreferencesJeu() {
    }

    public static boolean aidePlacementActive() {
        return PREFS.getBoolean(CLE_AIDE, true);
    }

    public static void definirAidePlacement(boolean active) {
        PREFS.putBoolean(CLE_AIDE, active);
    }

    public static boolean animationsActives() {
        return PREFS.getBoolean(CLE_ANIMATIONS, true);
    }

    public static void definirAnimations(boolean actives) {
        PREFS.putBoolean(CLE_ANIMATIONS, actives);
    }

    public static JoueurArtificiel.Difficulte difficulteIA() {
        String val = PREFS.get(CLE_DIFFICULTE_IA, JoueurArtificiel.Difficulte.DIFFICILE.name());
        try {
            return JoueurArtificiel.Difficulte.valueOf(val);
        } catch (IllegalArgumentException e) {
            return JoueurArtificiel.Difficulte.DIFFICILE;
        }
    }

    public static void definirDifficulteIA(JoueurArtificiel.Difficulte difficulte) {
        PREFS.put(CLE_DIFFICULTE_IA, difficulte.name());
    }

    public static VitesseIA vitesseIA() {
        String val = PREFS.get(CLE_VITESSE_IA, VitesseIA.NORMALE.name());
        try {
            return VitesseIA.valueOf(val);
        } catch (IllegalArgumentException e) {
            return VitesseIA.NORMALE;
        }
    }

    public static void definirVitesseIA(VitesseIA vitesse) {
        PREFS.put(CLE_VITESSE_IA, vitesse.name());
    }

    public static void reinitialiser() {
        definirAidePlacement(true);
        definirAnimations(true);
        definirDifficulteIA(JoueurArtificiel.Difficulte.DIFFICILE);
        definirVitesseIA(VitesseIA.NORMALE);
    }
}
