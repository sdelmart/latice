package latice.controleur;

import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import java.util.prefs.Preferences;

import javafx.scene.media.AudioClip;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Effets sonores courts (clic, pose de tuile...), indépendants de la musique de fond
 * qui reste gérée par {@link Musique} (AudioClip est adapté aux sons brefs, contrairement
 * à MediaPlayer qui est fait pour une piste qui boucle).
 */
public final class EffetsSonores {

    private static final Logger LOG = LoggerFactory.getLogger(EffetsSonores.class);

    public enum Effet {
        CLIC("/sons/clic.wav", 0.30),
        POSE_TUILE("/sons/pose_tuile.wav", 0.45),
        VICTOIRE("/sons/victoire.wav", 0.50),
        ERREUR("/sons/erreur.wav", 0.22),
        CHANGEMENT_TOUR("/sons/changement_tour.wav", 0.26);

        private final String chemin;
        private final double volume;

        Effet(String chemin, double volume) {
            this.chemin = chemin;
            this.volume = volume;
        }

        public String chemin() {
            return chemin;
        }

        public double volume() {
            return volume;
        }
    }

    private static final Preferences PREFS = Preferences.userNodeForPackage(EffetsSonores.class);
    private static final String CLE_ACTIFS = "effets_sonores_actifs";

    private static final Map<Effet, AudioClip> CLIPS = new EnumMap<>(Effet.class);
    private static boolean actifs = PREFS.getBoolean(CLE_ACTIFS, true);

    private EffetsSonores() {
    }

    public static void jouer(Effet effet) {
        if (!actifs) {
            return;
        }
        AudioClip clip = CLIPS.computeIfAbsent(effet, EffetsSonores::charger);
        if (clip != null) {
            clip.play(effet.volume());
        }
    }

    public static void definirActifs(boolean valeur) {
        actifs = valeur;
        PREFS.putBoolean(CLE_ACTIFS, valeur);
    }

    public static boolean sontActifs() {
        return actifs;
    }

    private static AudioClip charger(Effet effet) {
        URL url = EffetsSonores.class.getResource(effet.chemin);
        if (url == null) {
            LOG.warn("Effet sonore introuvable : {}", effet.chemin);
            return null;
        }
        return new AudioClip(url.toExternalForm());
    }
}
