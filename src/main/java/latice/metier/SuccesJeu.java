package latice.metier;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Gère les trophées / succès débloqués par joueur (persistés dans {@code ~/.latice/succes.properties}).
 */
public final class SuccesJeu {

    private static final Logger LOG = LoggerFactory.getLogger(SuccesJeu.class);
    private static Path fichier = Path.of(System.getProperty("user.home"), ".latice", "succes.properties");

    public enum Succes {
        PREMIERE_VICTOIRE("Première victoire", "Remporter sa première partie", "🏆"),
        COUP_ROYAL("Coup royal", "Marquer +4 pts ou plus en un seul coup", "☀"),
        VAINQUEUR_BLITZ("Maître du Blitz", "Gagner une partie en mode Chrono", "⏱"),
        TOMBEUR_IA("Tombeur de l'IA", "Battre l'IA en difficulté Difficile", "✦"),
        SERIE_3("Série de 3", "Enchaîner 3 victoires consécutives", "🔥"),
        CHAMPION_BO3("Champion Bo3", "Remporter une série Best-of-3", "👑"),
        VETERAN("Vétéran", "Jouer au moins 10 parties", "★");

        private final String titre;
        private final String description;
        private final String icone;

        Succes(String titre, String description, String icone) {
            this.titre = titre;
            this.description = description;
            this.icone = icone;
        }

        public String titre() {
            return titre;
        }

        public String description() {
            return description;
        }

        public String icone() {
            return icone;
        }
    }

    private SuccesJeu() {
    }

    static void definirFichierPourTests(Path chemin) {
        fichier = chemin;
    }

    public static Set<Succes> obtenirDebloques(String nomJoueur) {
        String cle = cleNormalisee(nomJoueur);
        if (cle.isEmpty()) {
            return EnumSet.noneOf(Succes.class);
        }
        Properties props = charger();
        String valeur = props.getProperty(cle, "");
        EnumSet<Succes> resultat = EnumSet.noneOf(Succes.class);
        if (valeur.isBlank()) {
            return resultat;
        }
        for (String token : valeur.split(",")) {
            String t = token.trim();
            if (!t.isEmpty()) {
                try {
                    resultat.add(Succes.valueOf(t));
                } catch (IllegalArgumentException ignored) {
                    // Ignore d'éventuels anciens identifiants inconnus
                }
            }
        }
        return resultat;
    }

    /** Débloque un succès pour ce joueur et renvoie {@code true} s'il vient tout juste d'être obtenu. */
    public static boolean debloquer(String nomJoueur, Succes succes) {
        String cle = cleNormalisee(nomJoueur);
        if (cle.isEmpty() || succes == null) {
            return false;
        }
        Set<Succes> actuels = obtenirDebloques(nomJoueur);
        if (!actuels.add(succes)) {
            return false;
        }
        sauvegarder(cle, actuels);
        return true;
    }

    /** Vérifie et débloque les succès mérités à la fin d'une partie. Renvoie la liste des nouveaux succès. */
    public static List<Succes> verifierApresPartie(String nomJoueur, boolean aGagne, boolean modeBlitz,
            boolean contreIADifficile, boolean gagneBo3, HistoriqueParties.StatsJoueur stats) {
        List<Succes> nouveaux = new ArrayList<>();
        if (nomJoueur == null || nomJoueur.isBlank() || "IA".equalsIgnoreCase(nomJoueur.trim())) {
            return nouveaux;
        }
        if (aGagne && debloquer(nomJoueur, Succes.PREMIERE_VICTOIRE)) {
            nouveaux.add(Succes.PREMIERE_VICTOIRE);
        }
        if (aGagne && modeBlitz && debloquer(nomJoueur, Succes.VAINQUEUR_BLITZ)) {
            nouveaux.add(Succes.VAINQUEUR_BLITZ);
        }
        if (aGagne && contreIADifficile && debloquer(nomJoueur, Succes.TOMBEUR_IA)) {
            nouveaux.add(Succes.TOMBEUR_IA);
        }
        if (gagneBo3 && debloquer(nomJoueur, Succes.CHAMPION_BO3)) {
            nouveaux.add(Succes.CHAMPION_BO3);
        }
        if (stats != null) {
            if (stats.serieActuelle() >= 3 && debloquer(nomJoueur, Succes.SERIE_3)) {
                nouveaux.add(Succes.SERIE_3);
            }
            if (stats.partiesJouees() >= 10 && debloquer(nomJoueur, Succes.VETERAN)) {
                nouveaux.add(Succes.VETERAN);
            }
        }
        return nouveaux;
    }

    public static List<Succes> tousLesSucces() {
        return Arrays.asList(Succes.values());
    }

    private static String cleNormalisee(String nomJoueur) {
        if (nomJoueur == null) {
            return "";
        }
        return nomJoueur.trim().toLowerCase(Locale.ROOT);
    }

    private static Properties charger() {
        Properties props = new Properties();
        if (!Files.exists(fichier)) {
            return props;
        }
        try (InputStream in = Files.newInputStream(fichier)) {
            props.load(in);
        } catch (IOException e) {
            LOG.warn("Impossible de lire les succès depuis {}", fichier, e);
        }
        return props;
    }

    private static void sauvegarder(String cle, Set<Succes> succes) {
        Properties props = charger();
        String serialized = succes.stream().map(Enum::name).collect(Collectors.joining(","));
        props.setProperty(cle, serialized);
        try {
            Path parent = fichier.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(fichier)) {
                props.store(out, "Succès Latice par joueur");
            }
        } catch (IOException e) {
            LOG.warn("Impossible de sauvegarder les succès dans {}", fichier, e);
        }
    }
}
