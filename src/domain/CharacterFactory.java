package domain;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Creador de personajes.
 *
 * Guarda un registro país, poder y apariencia. Crea el poder por su nombre
 * de clase, así que no depende de ningún poder concreto.
 *
 * Extensible: agregar un personaje nuevo es crear su subclase de Power y
 * registrarlo con register(). 
 */
public class CharacterFactory {

    // País , nombre de la clase del poder, tipo de apariencia. 
    private static final Map<String, String[]> CHARACTERS = new LinkedHashMap<String, String[]>();

    static {
        register("Camerun", "Lightning", "camerun");
        register("Nigeria", "Tornado", "nigeria");
        register("Estados Unidos", "Illusion", "usa");
        register("Corea del Sur", "BlueAura", "corea");
    }

    /**
     * Registra un personaje nuevo para que la fábrica lo pueda crear.
     * @param country país del personaje
     * @param powerClass nombre de la clase de su poder, dentro del paquete domain (por ejemplo "Tornado")
     * @param appearance tipo de apariencia, que es el nombre de sus imágenes
     */
    public static void register(String country, String powerClass, String appearance) {
        CHARACTERS.put(country, new String[] {powerClass, appearance});
    }

    /**
     * Crea el personaje correspondiente al país elegido, con su tiro
     * de poder propio y su apariencia.
     * @param country país del personaje a crear
     * @return el personaje creado para ese país
     * @throws DOPOSoccerException si el país dado no corresponde a ningún personaje disponible
     */
    public Character create(String country) throws DOPOSoccerException {
        if ("Camerún".equals(country)) {
            country = "Camerun";   // se acepta con y sin tilde
        }
        String[] data = CHARACTERS.get(country);
        if (data == null) {
            throw DOPOSoccerException.unknownCountry(country);
        }
        return new Character(country, country, createPower(data[0]), new Appereance(data[1]));
    }

    /**
     * Crea el poder a partir del nombre de su clase.
     * @param powerClass nombre de la clase del poder dentro del paquete domain
     * @return el poder creado
     * @throws DOPOSoccerException si no existe un poder con ese nombre
     */
    private Power createPower(String powerClass) throws DOPOSoccerException {
        try {
            Class<?> type = Class.forName("domain." + powerClass);
            if (Power.class.isAssignableFrom(type)) {
                return (Power) type.getDeclaredConstructor().newInstance();
            }
        } catch (ReflectiveOperationException e) {
            // no hay un poder con ese nombre: se informa abajo
        }
        throw DOPOSoccerException.noPower(powerClass);
    }
}
