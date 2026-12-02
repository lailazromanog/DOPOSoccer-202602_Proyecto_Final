// Pruebas del boton retroceder y de la tienda con el partido en pausa.
// Cubre: retroceder devuelve el tiempo y las posiciones, se puede retroceder
// varias veces, no se puede retroceder al empezar ni al terminar, y las
// mejoras compradas en pausa se aplican al partido sin curar al jugador.

import org.junit.Test;
import static org.junit.Assert.*;
import domain.*;

public class RewindTest {

    // Tiempo de un cuadro de juego, en segundos
    private static final double FRAME = 0.016;

    // Crea un partido por tiempo de un minuto entre humanos
    private Game newTimeGame(Profile left, Profile right) throws DOPOSoccerException {
        return new Game("time", 1, "Camerun", "Nigeria", "human", left, right);
    }

    // Avanza el partido la cantidad de segundos dada, moviendo a J1 a la derecha
    private void playSeconds(Game game, double seconds) {
        int frames = (int) (seconds / FRAME);
        for (int i = 0; i < frames; i++) {
            game.moveLeftPlayerRight();
            game.update(FRAME);
        }
    }

    // Al empezar el partido todavia no hay a donde retroceder
    @Test
    public void testCannotRewindAtStart() throws Exception {
        Game game = newTimeGame(new Profile(), new Profile());
        assertFalse(game.canRewind());
        try {
            game.rewind();
            fail("Deberia lanzar DOPOSoccerException");
        } catch (DOPOSoccerException e) {
            assertNotNull(e.getMessage());
        }
    }

    // Retroceder devuelve el reloj y la posicion del jugador a unos segundos antes
    @Test
    public void testRewindRestoresTimeAndPosition() throws Exception {
        Game game = newTimeGame(new Profile(), new Profile());
        double xStart = game.getLeftPlayerX();
        for (int i = 0; i < 250; i++) {
            game.update(FRAME);          // 4 segundos quieto
        }
        playSeconds(game, 1);            // 1 segundo caminando a la derecha
        int timeBefore = game.getTimeLeft();
        double xBefore = game.getLeftPlayerX();
        assertTrue(game.canRewind());
        game.rewind();
        assertTrue(game.getTimeLeft() > timeBefore);
        assertTrue(game.getTimeLeft() - timeBefore <= Game.REWIND_SECONDS + 1);
        assertTrue(xBefore > xStart);
        assertEquals(xStart, game.getLeftPlayerX(), 0.01);
    }

    // Se puede retroceder varias veces seguidas y cada vez va mas atras
    @Test
    public void testRewindTwiceGoesFurtherBack() throws Exception {
        Game game = newTimeGame(new Profile(), new Profile());
        playSeconds(game, 9);
        game.rewind();
        int afterFirst = game.getTimeLeft();
        game.rewind();
        assertTrue(game.getTimeLeft() > afterFirst);
    }

    // Despues de retroceder el partido sigue jugandose normalmente
    @Test
    public void testGameContinuesAfterRewind() throws Exception {
        Game game = newTimeGame(new Profile(), new Profile());
        playSeconds(game, 5);
        game.rewind();
        int t = game.getTimeLeft();
        playSeconds(game, 2);
        assertTrue(game.getTimeLeft() < t);
        assertFalse(game.isFinished());
    }

    // Un partido terminado ya no se puede retroceder
    @Test
    public void testCannotRewindFinishedGame() throws Exception {
        Game game = newTimeGame(new Profile(), new Profile());
        playSeconds(game, 4);
        game.finishMatch();
        assertFalse(game.canRewind());
    }

    // Una mejora de supervivencia comprada en pausa sube la vida maxima sin curar al jugador
    @Test
    public void testUpgradeInPauseAppliesWithoutHealing() throws Exception {
        Player player = new Player();
        player.setStats(1, 1, 1, 1);     // vida 100
        player.takeDamage(30);           // queda en 70
        player.changeStats(1, 1, 1, 2);  // vida maxima 110
        assertEquals(110.0, player.getMaxHealth(), 0.001);
        assertEquals(80.0, player.getHealth(), 0.001);
    }

    // Lo comprado en la tienda durante la pausa se aplica al partido en curso
    @Test
    public void testApplyProfileStatsDuringMatch() throws Exception {
        Profile left = new Profile();
        left.addPoints(500);
        Game game = newTimeGame(left, new Profile());
        assertEquals(100.0, game.getLeftPlayerMaxHealth(), 0.001);
        left.upgrade("survival");
        game.applyProfileStats();
        assertEquals(110.0, game.getLeftPlayerMaxHealth(), 0.001);
        assertEquals(110.0, game.getLeftPlayerHealth(), 0.001);
    }

    // Retroceder no deshace una mejora ya pagada en la tienda
    @Test
    public void testRewindKeepsUpgradesBought() throws Exception {
        Profile left = new Profile();
        left.addPoints(500);
        Game game = newTimeGame(left, new Profile());
        playSeconds(game, 5);
        left.upgrade("survival");
        game.applyProfileStats();
        game.rewind();
        assertEquals(110.0, game.getLeftPlayerMaxHealth(), 0.001);
    }
}
