package domain;

/**
 * Excepción propia de DOPOSoccer.
 *
 * Señala un error específico del juego, como un valor de configuración
 * inválido o un problema al guardar o abrir una partida, con un mensaje
 * claro y detallado para mostrárselo al jugador.
 *
 */
public class DOPOSoccerException extends Exception {

    // El personaje no tiene nombre. 
    public static final String EMPTY_NAME = "El nombre del personaje no puede estar vacío.";

    // El personaje no tiene país. 
    public static final String EMPTY_COUNTRY = "El país del personaje no puede estar vacío.";


    // No se eligió el tipo de partido ya sea por tiempo o por goles 
    public static final String NO_MATCH_TYPE = "Debes elegir el tipo de partido: por tiempo o por goles.";

    // No se eligió el rival ya sea humano o máquina
    public static final String NO_OPPONENT = "Debes elegir el rival: humano o una de las máquinas.";

    // Faltan los perfiles de los jugadores. 
    public static final String PROFILES_REQUIRED = "Los perfiles de ambos jugadores son obligatorios para asociarlos al partido.";

    // El nombre de la estadística es nulo. 
    public static final String NULL_STAT = "El nombre de la estadística no puede ser nulo. Las estadísticas existentes son: speed, kick, jump y survival.";

    // Se intentó guardar sin partida. 
    public static final String NO_GAME_TO_SAVE = "No hay ninguna partida para guardar.";

    // No se eligió archivo para guardar. 
    public static final String NO_FILE_TO_SAVE = "Debes elegir un archivo donde guardar la partida.";

    // El campo del valor del partido está vacío. 
    public static final String EMPTY_MATCH_VALUE = "Escribe un valor para el partido: los minutos o los goles para ganar.";

    // El valor escrito no es un número entero. 
    public static final String MATCH_VALUE_NOT_NUMBER = "El valor debe ser un número entero válido.";

    // Se quiere guardar una partida que ya terminó
    public static final String FINISHED_GAME_SAVE = "No se puede guardar una partida que ya terminó.";

    // Se quiere abrir una partida que ya terminó
    public static final String FINISHED_GAME_OPEN = "Esa partida ya terminó y no se puede continuar. Elige una partida guardada antes del final.";

    // Se quiere guardar la partida encima del archivo del progreso
    public static final String PROGRESS_FILE_SAVE = "No puedes guardar la partida en progreso.dat: ese archivo guarda los puntos y niveles de los jugadores. Usa otro nombre.";


    /**
     * Crea la excepción con el mensaje que describe el error ocurrido.
     * @param mensaje mensaje claro y detallado que describe el error ocurrido
     */
    public DOPOSoccerException(String mensaje){
        super(mensaje);
    }



    /**
     * Crea la excepción que avisa que una estadística ya llegó a su nivel máximo y no se puede mejorar más.
     * @param stat nombre de la estadística que ya no se puede mejorar
     * @param maxLevel nivel máximo permitido para las estadísticas
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException maxLevelReached(String stat, int maxLevel) {
        return new DOPOSoccerException("La estadística '" + stat + "' ya está en su máximo nivel: " + maxLevel + " y no se puede mejorar más.");
    }

    /**
     * Crea la excepción para una estadística que no existe.
     * @param stat nombre de estadística recibido
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException unknownStat(String stat) {
        return new DOPOSoccerException("Estadística desconocida: '" + stat + "'. Las válidas son speed, kick, jump y survival.");
    }

    /**
     * Crea la excepción para un nivel de estadística fuera del rango permitido.
     * @param stat nombre de la estadística
     * @param level nivel recibido
     * @param min nivel mínimo permitido
     * @param max nivel máximo permitido
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException invalidLevel(String stat, int level, int min, int max) {
        return new DOPOSoccerException("Nivel inválido para la estadística '" + stat + "': " + level + ". Debe estar entre " + min + " y " + max + ".");
    }

    /**
     * Crea la excepción para cuando no alcanzan los puntos para mejorar una estadística.
     * @param stat estadística que se quería mejorar
     * @param cost precio de la mejora
     * @param points puntos que tiene el jugador
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException notEnoughPoints(String stat, int cost, int points) {
        return new DOPOSoccerException("Puntos insuficientes para mejorar '" + stat + "'. Cuesta " + cost + " puntos y tienes " + points + ". Faltan " + (cost - points) + ".");
    }

    /**
     * Crea la excepción para cuando se quieren sumar puntos negativos.
     * @param who a quién se le suman los puntos, por ejemplo "al perfil" o "al jugador"
     * @param amount cantidad recibida
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException negativePoints(String who, int amount) {
        return new DOPOSoccerException("No se pueden sumar puntos negativos " + who + ". Cantidad recibida: " + amount + ".");
    }

    /**
     * Crea la excepción para un daño negativo.
     * @param damage daño recibido
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException negativeDamage(double damage) {
        return new DOPOSoccerException("El daño recibido no puede ser negativo. Valor recibido: " + damage + ".");
    }

    /**
     * Crea la excepción para un personaje sin poder asignado.
     * @param name nombre del personaje
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException noPower(String name) {
        return new DOPOSoccerException("El personaje '" + name + "' debe tener un poder asignado.");
    }

    /**
     * Crea la excepción para un personaje sin apariencia asignada.
     * @param name nombre del personaje
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException noAppearance(String name) {
        return new DOPOSoccerException("El personaje '" + name + "' debe tener una apariencia asignada.");
    }

    /**
     * Crea la excepción para un país que no tiene personaje.
     * @param country país recibido
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException unknownCountry(String country) {
        return new DOPOSoccerException("País no reconocido: " + country);
    }

    /**
     * Crea la excepción para un perfil de máquina que no existe.
     * @param profile perfil recibido
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException unknownBot(String profile) {
        return new DOPOSoccerException("Perfil de máquina no reconocido: " + profile);
    }

    /**
     * Crea la excepción para un tipo de partido que no existe.
     * @param matchType tipo recibido
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException unknownMatchType(String matchType) {
        return new DOPOSoccerException("Tipo de partido no reconocido: " + matchType);
    }

    /**
     * Crea la excepción para un valor de partido fuera del rango permitido.
     * @param value valor recibido
     * @param max valor máximo permitido
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException matchValueOutOfRange(int value, int max) {
        return new DOPOSoccerException("El valor del partido debe estar entre 1 y " + max + ". Recibido: " + value);
    }

    /**
     * Crea la excepción para un valor escrito menor o igual a cero.
     * @param text texto escrito por el jugador
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException matchValueTooSmall(String text) {
        return new DOPOSoccerException("El valor debe ser un número mayor que 0. Escribiste: " + text);
    }

    /**
     * Crea la excepción para un valor escrito mayor al máximo.
     * @param text texto escrito por el jugador
     * @param max valor máximo permitido
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException matchValueTooBig(String text, int max) {
        return new DOPOSoccerException("El valor no puede ser mayor a " + max + ". Escribiste: " + text);
    }

    /**
     * Crea la excepción para un número de jugador que no existe.
     * @param player número recibido
     * @param left número del jugador izquierdo
     * @param right número del jugador derecho
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException invalidPlayer(int player, int left, int right) {
        return new DOPOSoccerException("Número de jugador inválido: " + player + ". Los válidos son: " + left + " para el jugador izquierdo y " + right + " para el derecho.");
    }

    /**
     * Crea la excepción para cuando no se pudo guardar el progreso.
     * @param cause detalle del error de escritura
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException progressNotSaved(String cause) {
        return new DOPOSoccerException("No se pudo guardar el progreso: " + cause);
    }

    /**
     * Crea la excepción para cuando no se pudo guardar la partida.
     * @param cause detalle del error de escritura
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException gameNotSaved(String cause) {
        return new DOPOSoccerException("No se pudo guardar la partida: " + cause);
    }

    /**
     * Crea la excepción para un archivo de partida que no existe.
     * @param file archivo buscado
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException gameFileNotFound(Object file) {
        return new DOPOSoccerException("No se encontró el archivo de la partida: " + file);
    }

    /**
     * Crea la excepción para un archivo que no contiene una partida.
     * @param fileName nombre del archivo
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException notAGame(String fileName) {
        return new DOPOSoccerException("El archivo " + fileName
                + " no es una partida de DOPOSoccer. Elige un archivo guardado con la tecla G durante un partido.");
    }

    /**
     * Crea la excepción para un archivo dañado o que no es una partida.
     * @param fileName nombre del archivo
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException damagedGameFile(String fileName) {
        return new DOPOSoccerException("El archivo " + fileName + " no es una partida de DOPOSoccer o está dañado.");
    }

    /**
     * Crea la excepción para cuando no se pudo abrir la partida.
     * @param cause detalle del error de lectura
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException gameNotOpened(String cause) {
        return new DOPOSoccerException("No se pudo abrir la partida: " + cause);
    }

    /**
     * Crea la excepción para un archivo de una versión que el juego no reconoce.
     * @param cause detalle del error
     * @return la excepción con el mensaje que explica la razón
     */
    public static DOPOSoccerException invalidGameFile(String cause) {
        return new DOPOSoccerException("El archivo no es una partida válida: " + cause);
    }
}
