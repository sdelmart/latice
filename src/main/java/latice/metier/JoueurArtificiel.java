package latice.metier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Logique de décision de l'IA (aucune dépendance JavaFX) : pour chaque tuile de son rack
 * et chaque case du plateau, garde les coups autorisés par {@link Regles} (les mêmes règles que pour
 * un joueur humain) et sélectionne un coup selon le niveau de {@link Difficulte}.
 */
public final class JoueurArtificiel {

    public enum Difficulte {
        FACILE("Facile"),
        NORMALE("Normale"),
        DIFFICILE("Difficile");

        private final String nomAffiche;

        Difficulte(String nomAffiche) {
            this.nomAffiche = nomAffiche;
        }

        public String nomAffiche() {
            return nomAffiche;
        }
    }

    public record Coup(Position position, Tuile tuile, int score) {
    }

    private JoueurArtificiel() {
    }

    public static Optional<Coup> choisirCoup(Plateau plateau, List<Tuile> tuilesRack,
            Map<Position, Tuile> tuilesPlacees) {
        return choisirCoup(plateau, tuilesRack, tuilesPlacees, Difficulte.DIFFICILE);
    }

    public static Optional<Coup> choisirCoup(Plateau plateau, List<Tuile> tuilesRack,
            Map<Position, Tuile> tuilesPlacees, Difficulte difficulte) {

        List<Coup> coupsLegaux = new ArrayList<>();
        int taille = plateau.tailleplateau();

        for (Tuile tuile : tuilesRack) {
            for (int ligne = 0; ligne < taille; ligne++) {
                for (int col = 0; col < taille; col++) {
                    Position pos = new Position(col, ligne);
                    if (!Regles.estPlacementValide(plateau, tuilesPlacees, pos, tuile)) {
                        continue;
                    }
                    int score = Regles.pointsGagnes(plateau, tuilesPlacees, pos);
                    coupsLegaux.add(new Coup(pos, tuile, score));
                }
            }
        }
        if (coupsLegaux.isEmpty()) {
            return Optional.empty();
        }

        Difficulte niveau = difficulte != null ? difficulte : Difficulte.DIFFICILE;
        return switch (niveau) {
            case FACILE -> Optional.of(coupsLegaux.get(ThreadLocalRandom.current().nextInt(coupsLegaux.size())));
            case NORMALE -> {
                coupsLegaux.sort(Comparator.comparingInt(Coup::score).reversed());
                int plafond = Math.max(1, (coupsLegaux.size() + 1) / 2);
                yield Optional.of(coupsLegaux.get(ThreadLocalRandom.current().nextInt(plafond)));
            }
            case DIFFICILE -> coupsLegaux.stream().max(Comparator.comparingInt(Coup::score));
        };
    }
}
