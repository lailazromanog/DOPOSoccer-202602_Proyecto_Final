package domain;
 
/**
 * Creador de partidos.
 *
 * Unico lugar que sabe que tipos de partido existen
 * Game le pide un Match segun el modo y no conoce las subclases concretas.
 */
public class MatchFactory {
 
    /**
     * Crea el partido correspondiente al tipo de partido elegido.
     * @param matchType tipo de partido a crear, por tiempo o por goles
     * @param value minutos de duración del partido si es por tiempo, o número de goles para ganar si es por goles
     * @param leftPlayer jugador que defiende el lado izquierdo de la cancha
     * @param rightPlayer jugador que defiende el lado derecho de la cancha
     * @param ball balón del partido
     * @param leftGoal arco izquierdo de la cancha
     * @param rightGoal arco derecho de la cancha
     * @param score marcador del partido
     * @return el partido creado con ese tipo
     * @throws DOPOSoccerException si el tipo de partido dado no corresponde a ningún tipo de partido disponible o si el valor del partido es menor que uno o mayor que el maximo permitido
     */
    public Match create(String matchType, int value, Player leftPlayer, Player rightPlayer,
                        Ball ball, Goal leftGoal, Goal rightGoal, Score score) throws DOPOSoccerException {
        if (value < 1 || value > Game.MAX_MATCH_VALUE) {
            throw DOPOSoccerException.matchValueOutOfRange(value, Game.MAX_MATCH_VALUE);
        }
        if (matchType == null) {
            throw new DOPOSoccerException(DOPOSoccerException.NO_MATCH_TYPE);
        }
        if (matchType.isEmpty()) {
            throw DOPOSoccerException.unknownMatchType(matchType);
        }
        // "time" -> clase domain.Time, "goals" -> clase domain.Goals
        String className = "domain." + java.lang.Character.toUpperCase(matchType.charAt(0)) + matchType.substring(1);
        try {
            Class<?> matchClass = Class.forName(className);
            if (Match.class.isAssignableFrom(matchClass)) {
                // cada modo de juego decide qué significa value y cómo arma su cronómetro
                return (Match) matchClass
                        .getConstructor(Player.class, Player.class, Ball.class, Goal.class, Goal.class, Score.class, int.class)
                        .newInstance(leftPlayer, rightPlayer, ball, leftGoal, rightGoal, score, value);
            }
        } catch (ReflectiveOperationException e) {
            // no hay un modo de juego con ese nombre: se informa abajo como tipo desconocido
        }
        throw DOPOSoccerException.unknownMatchType(matchType);
    }
}