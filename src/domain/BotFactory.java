package domain;
 
/**
 * Creador de bots.
 *
 * Unico lugar que sabe que perfiles de maquina existen y que bot usa cada uno.
 * Game le pide un bot segun el perfil y no conoce las subclases concretas.
 *
 */
public class BotFactory {
 
    /**
     * Crea el bot correspondiente al perfil de máquina elegido.
     * @param profile perfil de máquina del bot a crear
     * @return el bot creado con ese perfil
     * @throws DOPOSoccerException si el perfil dado no corresponde a ningún perfil de máquina disponible
     */
    public Bot create(String profile) throws DOPOSoccerException {
        if (profile == null) {
            throw new DOPOSoccerException(DOPOSoccerException.NO_OPPONENT);
        }
        if (profile.isEmpty()) {
            throw DOPOSoccerException.unknownBot(profile);
        }
        // "stupid" -> clase domain.Stupid: el nombre del perfil es el nombre de la clase
        String className = "domain." + java.lang.Character.toUpperCase(profile.charAt(0)) + profile.substring(1);
        try {
            Class<?> botClass = Class.forName(className);
            if (Bot.class.isAssignableFrom(botClass)) {
                return (Bot) botClass.getDeclaredConstructor().newInstance();
            }
        } catch (ReflectiveOperationException e) {
            // no hay un bot con ese nombre: se informa abajo como perfil desconocido
        }
        throw DOPOSoccerException.unknownBot(profile);
    }
}