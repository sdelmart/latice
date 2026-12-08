package latice.metier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import latice.enumeration.Couleur;
import latice.enumeration.Symbole;

/**
 * Historique local des parties jouées et de leurs replays, persisté dans une base SQLite embarquée
 * du dossier utilisateur.
 */
public final class HistoriqueParties {

    private static final Logger LOG = LoggerFactory.getLogger(HistoriqueParties.class);
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int MAX_ENTREES = 50;

    private static Path fichierParDefaut() {
        return Donnees.fichier("historique.db");
    }

    private HistoriqueParties() {
    }

    public record CoupReplay(String joueur, int col, int ligne, Couleur couleur, Symbole symbole, int points) {
        public Tuile tuile() {
            return new Tuile(couleur, symbole);
        }
    }

    public record Partie(long id, String nom, LocalDateTime date, String joueur1, int score1,
            String joueur2, int score2, String vainqueur, List<CoupReplay> coups) {

        public Partie {
            nom = nom == null ? "" : nom.trim();
            coups = coups == null ? List.of() : List.copyOf(coups);
        }

        public Partie(LocalDateTime date, String joueur1, int score1, String joueur2, int score2,
                String vainqueur, List<CoupReplay> coups) {
            this(-1L, "", date, joueur1, score1, joueur2, score2, vainqueur, coups);
        }

        public Partie(LocalDateTime date, String joueur1, int score1, String joueur2, int score2, String vainqueur) {
            this(-1L, "", date, joueur1, score1, joueur2, score2, vainqueur, List.of());
        }

        public boolean aUnReplay() {
            return !coups.isEmpty();
        }

        public String resume() {
            String prefixe = nom.isEmpty() ? "" : "« " + nom + " »  •  ";
            String base = prefixe + date.format(FORMAT_DATE) + "  —  " + joueur1 + " (" + score1 + ") vs "
                    + joueur2 + " (" + score2 + ")  →  " + vainqueur;
            if (aUnReplay()) {
                return base + "   [▶ Replay • " + coups.size() + " coups]";
            }
            return base;
        }
    }

    public record StatsJoueur(int partiesJouees, int victoires, int tauxVictoirePct, int meilleurScore, int serieActuelle) {
    }

    public static StatsJoueur statistiquesPour(String nomJoueur) {
        return statistiquesPour(chargerHistorique(), nomJoueur);
    }

    static StatsJoueur statistiquesPour(List<Partie> parties, String nomJoueur) {
        if (nomJoueur == null || nomJoueur.isBlank() || parties == null || parties.isEmpty()) {
            return new StatsJoueur(0, 0, 0, 0, 0);
        }
        int jouees = 0;
        int victoires = 0;
        int meilleurScore = 0;
        int serie = 0;
        boolean serieEnCours = true;

        for (Partie p : parties) {
            boolean estJ1 = nomJoueur.equalsIgnoreCase(p.joueur1());
            boolean estJ2 = nomJoueur.equalsIgnoreCase(p.joueur2());
            if (!estJ1 && !estJ2) {
                continue;
            }
            jouees++;
            int score = estJ1 ? p.score1() : p.score2();
            if (score > meilleurScore) {
                meilleurScore = score;
            }
            boolean aGagne = nomJoueur.equalsIgnoreCase(p.vainqueur());
            if (aGagne) {
                victoires++;
                if (serieEnCours) {
                    serie++;
                }
            } else {
                serieEnCours = false;
            }
        }
        int taux = jouees == 0 ? 0 : (int) Math.round((victoires * 100.0) / jouees);
        return new StatsJoueur(jouees, victoires, taux, meilleurScore, serie);
    }

    public static void enregistrer(String joueur1, int score1, String joueur2, int score2, String vainqueur) {
        enregistrer(fichierParDefaut(), joueur1, score1, joueur2, score2, vainqueur, List.of());
    }

    public static void enregistrer(String joueur1, int score1, String joueur2, int score2,
            String vainqueur, List<CoupReplay> coups) {
        enregistrer(fichierParDefaut(), joueur1, score1, joueur2, score2, vainqueur, coups);
    }

    public static List<Partie> chargerHistorique() {
        return chargerHistorique(fichierParDefaut());
    }

    public static void renommer(long id, String nouveauNom) {
        renommer(fichierParDefaut(), id, nouveauNom);
    }

    public static void supprimer(long id) {
        supprimer(fichierParDefaut(), id);
    }

    public static void vider() {
        vider(fichierParDefaut());
    }

    static void renommer(Path fichierDb, long id, String nouveauNom) {
        if (!Files.exists(fichierDb) || id < 0) {
            return;
        }
        String propre = nouveauNom == null ? "" : nouveauNom.trim();
        String sql = "UPDATE parties SET nom = ? WHERE id = ?";
        try (Connection connexion = ouvrirConnexion(fichierDb);
                PreparedStatement stmt = connexion.prepareStatement(sql)) {
            stmt.setString(1, propre);
            stmt.setLong(2, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            LOG.error("Impossible de renommer la partie {} dans {}", id, fichierDb, e);
        }
    }

    static void supprimer(Path fichierDb, long id) {
        if (!Files.exists(fichierDb) || id < 0) {
            return;
        }
        String sql = "DELETE FROM parties WHERE id = ?";
        try (Connection connexion = ouvrirConnexion(fichierDb);
                PreparedStatement stmt = connexion.prepareStatement(sql)) {
            stmt.setLong(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            LOG.error("Impossible de supprimer la partie {} dans {}", id, fichierDb, e);
        }
    }

    static void vider(Path fichierDb) {
        if (!Files.exists(fichierDb)) {
            return;
        }
        try (Connection connexion = ouvrirConnexion(fichierDb);
                Statement stmt = connexion.createStatement()) {
            stmt.executeUpdate("DELETE FROM parties");
        } catch (SQLException e) {
            LOG.error("Impossible de vider l'historique dans {}", fichierDb, e);
        }
    }

    /** Visibilité package pour permettre aux tests de pointer vers une base temporaire plutôt que ~/.latice. */
    static void enregistrer(Path fichierDb, String joueur1, int score1, String joueur2, int score2, String vainqueur) {
        enregistrer(fichierDb, joueur1, score1, joueur2, score2, vainqueur, List.of());
    }

    static void enregistrer(Path fichierDb, String joueur1, int score1, String joueur2, int score2,
            String vainqueur, List<CoupReplay> coups) {
        String sql = "INSERT INTO parties (date, joueur1, score1, joueur2, score2, vainqueur, coups, nom) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connexion = ouvrirConnexion(fichierDb);
                PreparedStatement stmt = connexion.prepareStatement(sql)) {
            stmt.setString(1, LocalDateTime.now().format(FORMAT_DATE));
            stmt.setString(2, joueur1);
            stmt.setInt(3, score1);
            stmt.setString(4, joueur2);
            stmt.setInt(5, score2);
            stmt.setString(6, vainqueur);
            stmt.setString(7, serialiserCoups(coups));
            stmt.setString(8, "");
            stmt.executeUpdate();
        } catch (SQLException e) {
            LOG.error("Impossible d'enregistrer l'historique dans {}", fichierDb, e);
        }
    }

    /** Les parties les plus récentes en premier, au maximum MAX_ENTREES. */
    static List<Partie> chargerHistorique(Path fichierDb) {
        if (!Files.exists(fichierDb)) {
            return Collections.emptyList();
        }
        String sql = "SELECT id, nom, date, joueur1, score1, joueur2, score2, vainqueur, coups FROM parties ORDER BY id DESC LIMIT ?";
        List<Partie> parties = new ArrayList<>();
        try (Connection connexion = ouvrirConnexion(fichierDb);
                PreparedStatement stmt = connexion.prepareStatement(sql)) {
            stmt.setInt(1, MAX_ENTREES);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    parties.add(new Partie(
                            rs.getLong("id"),
                            rs.getString("nom"),
                            LocalDateTime.parse(rs.getString("date"), FORMAT_DATE),
                            rs.getString("joueur1"), rs.getInt("score1"),
                            rs.getString("joueur2"), rs.getInt("score2"),
                            rs.getString("vainqueur"),
                            deserialiserCoups(rs.getString("coups"))));
                }
            }
        } catch (SQLException e) {
            LOG.error("Impossible de lire l'historique depuis {}", fichierDb, e);
        }
        return parties;
    }

    private static String serialiserCoups(List<CoupReplay> coups) {
        if (coups == null || coups.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < coups.size(); i++) {
            CoupReplay c = coups.get(i);
            if (i > 0) {
                sb.append('\n');
            }
            String nomSafe = c.joueur() == null ? "" : c.joueur().replace('\n', ' ').replace('|', '/');
            sb.append(nomSafe).append('|')
                    .append(c.col()).append('|')
                    .append(c.ligne()).append('|')
                    .append(c.couleur().name()).append('|')
                    .append(c.symbole().name()).append('|')
                    .append(c.points());
        }
        return sb.toString();
    }

    private static List<CoupReplay> deserialiserCoups(String brut) {
        if (brut == null || brut.isBlank()) {
            return List.of();
        }
        List<CoupReplay> resultat = new ArrayList<>();
        for (String ligne : brut.split("\n")) {
            String[] parts = ligne.split("\\|", -1);
            if (parts.length != 6) {
                continue;
            }
            try {
                resultat.add(new CoupReplay(
                        parts[0],
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]),
                        Couleur.valueOf(parts[3]),
                        Symbole.valueOf(parts[4]),
                        Integer.parseInt(parts[5])));
            } catch (IllegalArgumentException e) {
                LOG.warn("Coup de replay ignoré (format invalide) : {}", ligne);
            }
        }
        return resultat;
    }

    private static Connection ouvrirConnexion(Path fichierDb) throws SQLException {
        Path dossierParent = fichierDb.toAbsolutePath().getParent();
        if (dossierParent != null) {
            try {
                Files.createDirectories(dossierParent);
            } catch (Exception e) {
                LOG.warn("Impossible de créer le dossier de la base d'historique", e);
            }
        }
        Connection connexion = DriverManager.getConnection("jdbc:sqlite:" + fichierDb);
        try (Statement stmt = connexion.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS parties ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "date TEXT NOT NULL,"
                    + "joueur1 TEXT NOT NULL,"
                    + "score1 INTEGER NOT NULL,"
                    + "joueur2 TEXT NOT NULL,"
                    + "score2 INTEGER NOT NULL,"
                    + "vainqueur TEXT NOT NULL,"
                    + "coups TEXT NOT NULL DEFAULT '',"
                    + "nom TEXT NOT NULL DEFAULT '')");
            try {
                stmt.execute("ALTER TABLE parties ADD COLUMN coups TEXT NOT NULL DEFAULT ''");
            } catch (SQLException ignored) {
                // La colonne existe déjà
            }
            try {
                stmt.execute("ALTER TABLE parties ADD COLUMN nom TEXT NOT NULL DEFAULT ''");
            } catch (SQLException ignored) {
                // La colonne existe déjà
            }
        }
        return connexion;
    }
}
