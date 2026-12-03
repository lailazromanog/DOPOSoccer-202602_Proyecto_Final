// Pruebas de las excepciones propias del juego (DOPOSoccerException).
// Verifican los casos nuevos de error que antes terminaban en un
// NullPointerException y ahora dan un mensaje claro al jugador, y que
// los mensajes llevan bien escritas las tildes y la ñ.

import org.junit.Test;
import static org.junit.Assert.*;
import domain.*;
import java.io.File;

public class ExceptionTest {

    // Camerún con tilde también debe crear el personaje
    @Test
    public void shouldCreateCameroonWithAccent() throws DOPOSoccerException {
        assertNotNull(new CharacterFactory().create("Camerún"));
    }

    // Crear un bot sin perfil debe avisar que hay que elegir el rival
    @Test
    public void shouldNotCreateBotWithoutProfile() {
        try {
            new BotFactory().create(null);
            fail("Debió lanzar DOPOSoccerException");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.NO_OPPONENT, e.getMessage());
        }
    }

    // Crear un partido sin tipo debe avisar que hay que elegir el tipo
    @Test
    public void shouldNotCreateMatchWithoutType() {
        Player left = new Player();
        Player right = new Player();
        try {
            new MatchFactory().create(null, 3, left, right, new Ball(), null, null, new Score(left, right));
            fail("Debió lanzar DOPOSoccerException");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.NO_MATCH_TYPE, e.getMessage());
        }
    }

    // Crear el juego sin rival debe lanzar la excepción propia
    @Test
    public void shouldNotCreateGameWithoutOpponent() {
        try {
            new Game("time", 1, "Camerun", "Nigeria", null, new Profile(), new Profile());
            fail("Debió lanzar DOPOSoccerException");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.NO_OPPONENT, e.getMessage());
        }
    }

    // Crear el juego sin perfiles debe lanzar la excepción propia
    @Test
    public void shouldNotCreateGameWithoutProfiles() {
        try {
            new Game("time", 1, "Camerun", "Nigeria", "human", null, new Profile());
            fail("Debió lanzar DOPOSoccerException");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.PROFILES_REQUIRED, e.getMessage());
        }
    }

    // Guardar sin partida debe avisar que no hay nada que guardar
    @Test
    public void shouldNotSaveNullGame() {
        try {
            new GamePersistence().save(null, new File("no_se_crea.dat"));
            fail("Debió lanzar DOPOSoccerException");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.NO_GAME_TO_SAVE, e.getMessage());
        }
        assertFalse(new File("no_se_crea.dat").exists());
    }

    // Guardar sin archivo debe avisar que hay que elegir uno
    @Test
    public void shouldNotSaveWithoutFile() throws DOPOSoccerException {
        Game game = new Game("time", 1, "Camerun", "Nigeria", "human", new Profile(), new Profile());
        try {
            new GamePersistence().save(game, null);
            fail("Debió lanzar DOPOSoccerException");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.NO_FILE_TO_SAVE, e.getMessage());
        }
    }

    // Los mensajes deben tener tildes y ñ bien escritas
    @Test
    public void messagesShouldHaveAccents() {
        assertTrue(DOPOSoccerException.negativeDamage(-1).getMessage().contains("daño"));
        assertTrue(DOPOSoccerException.unknownCountry("Peru").getMessage().startsWith("País"));
        assertTrue(DOPOSoccerException.unknownBot("x").getMessage().contains("máquina"));
        assertTrue(DOPOSoccerException.maxLevelReached("kick", 5).getMessage().contains("máximo"));
    }
    // No se puede guardar una partida que ya terminó
    @Test
    public void shouldNotSaveFinishedGame() throws DOPOSoccerException {
        Game game = new Game("time", 1, "Camerun", "Nigeria", "human", new Profile(), new Profile());
        game.finishMatch();
        try {
            game.saveTo(new File("terminada.dat"));
            fail("Debió lanzar DOPOSoccerException");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.FINISHED_GAME_SAVE, e.getMessage());
        }
        assertFalse(new File("terminada.dat").exists());
    }

    // No se puede guardar la partida encima del archivo del progreso
    @Test
    public void shouldNotSaveOverProgressFile() throws DOPOSoccerException {
        Game game = new Game("time", 1, "Camerun", "Nigeria", "human", new Profile(), new Profile());
        File folder = new File("carpeta_prueba_excepciones");
        folder.mkdir();
        File file = new File(folder, "progreso.dat");
        try {
            game.saveTo(file);
            fail("Debió lanzar DOPOSoccerException");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.PROGRESS_FILE_SAVE, e.getMessage());
        }
        assertFalse(file.exists());
        folder.delete();
    }

    // No se puede abrir para continuar una partida que ya terminó
    @Test
    public void shouldNotOpenFinishedGame() throws Exception {
        Game game = new Game("time", 1, "Camerun", "Nigeria", "human", new Profile(), new Profile());
        File file = new File("partida_terminada_prueba.dat");
        java.io.ObjectOutputStream out = new java.io.ObjectOutputStream(new java.io.FileOutputStream(file));
        game.finishMatch();
        out.writeObject(game);   // se escribe directo porque saveTo ya no deja guardarla
        out.close();
        try {
            new Progress().openGame(file);
            fail("Debió lanzar DOPOSoccerException");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.FINISHED_GAME_OPEN, e.getMessage());
        } finally {
            file.delete();
        }
    }
}
