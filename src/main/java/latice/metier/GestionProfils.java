package latice.metier;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import latice.enumeration.Couleur;

/**
 * Gestion des profils joueurs locaux (pseudo + couleur préférée), persistés dans
 * {@code ~/.latice/profils.properties} via {@link Donnees}.
 */
public final class GestionProfils {

    private static final Logger LOG = LoggerFactory.getLogger(GestionProfils.class);

    public record Profil(String nom, Couleur couleur) {
    }

    private GestionProfils() {
    }

    private static Path fichierParDefaut() {
        return Donnees.fichier("profils.properties");
    }

    public static List<Profil> chargerProfils() {
        return chargerProfils(fichierParDefaut());
    }

    public static void enregistrerProfil(String nom, Couleur couleur) {
        enregistrerProfil(fichierParDefaut(), nom, couleur);
    }

    public static void modifierProfil(String ancienNom, String nouveauNom, Couleur nouvelleCouleur) {
        modifierProfil(fichierParDefaut(), ancienNom, nouveauNom, nouvelleCouleur);
    }

    public static void supprimerProfil(String nom) {
        supprimerProfil(fichierParDefaut(), nom);
    }

    static List<Profil> chargerProfils(Path fichier) {
        Properties props = lireProperties(fichier);
        List<Profil> profils = new ArrayList<>();
        for (String nom : props.stringPropertyNames()) {
            try {
                Couleur c = Couleur.valueOf(props.getProperty(nom));
                profils.add(new Profil(nom, c));
            } catch (IllegalArgumentException e) {
                LOG.warn("Profil ignoré (couleur invalide) : {}", nom);
            }
        }
        profils.sort(Comparator.comparing(Profil::nom, String.CASE_INSENSITIVE_ORDER));
        return profils;
    }

    static void enregistrerProfil(Path fichier, String nom, Couleur couleur) {
        String propre = nom == null ? "" : nom.trim();
        if (propre.isEmpty() || couleur == null) {
            return;
        }
        Properties props = lireProperties(fichier);
        props.setProperty(propre, couleur.name());
        ecrireProperties(fichier, props);
    }

    static void modifierProfil(Path fichier, String ancienNom, String nouveauNom, Couleur nouvelleCouleur) {
        String propre = nouveauNom == null ? "" : nouveauNom.trim();
        if (propre.isEmpty() || nouvelleCouleur == null) {
            return;
        }
        Properties props = lireProperties(fichier);
        if (ancienNom != null && !ancienNom.equals(propre)) {
            props.remove(ancienNom);
        }
        props.setProperty(propre, nouvelleCouleur.name());
        ecrireProperties(fichier, props);
    }

    static void supprimerProfil(Path fichier, String nom) {
        if (nom == null) {
            return;
        }
        Properties props = lireProperties(fichier);
        props.remove(nom);
        ecrireProperties(fichier, props);
    }

    private static Properties lireProperties(Path fichier) {
        Properties props = new Properties();
        if (!Files.exists(fichier)) {
            return props;
        }
        try (InputStream in = Files.newInputStream(fichier)) {
            props.load(in);
        } catch (IOException e) {
            LOG.error("Impossible de lire les profils depuis {}", fichier, e);
        }
        return props;
    }

    private static void ecrireProperties(Path fichier, Properties props) {
        Path parent = fichier.toAbsolutePath().getParent();
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(fichier)) {
                props.store(out, "Profils joueurs Latice");
            }
        } catch (IOException e) {
            LOG.error("Impossible d'enregistrer les profils dans {}", fichier, e);
        }
    }
}
