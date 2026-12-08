package latice.metier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SuccesJeuTest {

    @Test
    void debloquerEtVerifierApresPartie(@TempDir Path tempDir) {
        SuccesJeu.definirFichierPourTests(tempDir.resolve("succes.properties"));

        assertTrue(SuccesJeu.obtenirDebloques("Scott").isEmpty());
        assertTrue(SuccesJeu.debloquer("Scott", SuccesJeu.Succes.COUP_ROYAL));
        assertFalse(SuccesJeu.debloquer("Scott", SuccesJeu.Succes.COUP_ROYAL));

        HistoriqueParties.StatsJoueur stats = new HistoriqueParties.StatsJoueur(10, 6, 1, 14, 3);
        List<SuccesJeu.Succes> nouveaux = SuccesJeu.verifierApresPartie(
                "Scott", true, true, true, true, stats);

        assertEquals(6, nouveaux.size());
        Set<SuccesJeu.Succes> tous = SuccesJeu.obtenirDebloques("Scott");
        assertEquals(7, tous.size());
        assertTrue(tous.contains(SuccesJeu.Succes.CHAMPION_BO3));
        assertTrue(tous.contains(SuccesJeu.Succes.VAINQUEUR_BLITZ));
        assertTrue(tous.contains(SuccesJeu.Succes.TOMBEUR_IA));
    }
}
