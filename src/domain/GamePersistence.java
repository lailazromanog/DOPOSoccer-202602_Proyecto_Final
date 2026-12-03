package domain;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.StreamCorruptedException;

/**
 * Guarda y abre partidas en archivos con serializacion de Java
 *
 * La fachada no sabe de archivos; esta clase se
 * encarga de escribir y leer el objeto Game completo.
 */
public class GamePersistence {

    /**
     * Guarda el partido dado en el archivo dado, serializando el
     * objeto completo del partido.
     * @param game partido que se quiere guardar
     * @param file archivo donde se va a guardar el partido
     * @throws DOPOSoccerException si no hay partida, si no se eligió archivo o si ocurre un error al escribir el archivo
     */
    public void save(Game game, File file) throws DOPOSoccerException {
        if (game == null) {
            throw new DOPOSoccerException(DOPOSoccerException.NO_GAME_TO_SAVE);
        }
        if (file == null) {
            throw new DOPOSoccerException(DOPOSoccerException.NO_FILE_TO_SAVE);
        }
        if (file.getName().equals(Progress.FILE)) {
            throw new DOPOSoccerException(DOPOSoccerException.PROGRESS_FILE_SAVE);
        }
        try {
            ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file));
            oos.writeObject(game);
            oos.close();
        } catch (IOException e) {
            throw DOPOSoccerException.gameNotSaved(e.getMessage());
        }
    }

    
    /**
     * Abre el partido guardado en el archivo dado, reconstruyendo el
     * objeto completo del partido a partir de su serialización. Revisa
     * que lo que hay en el archivo sea de verdad una partida, para que un
     * archivo de otro tipo (por ejemplo progreso.dat) dé un mensaje claro
     * en lugar de un error interno.
     * @param file archivo del que se quiere abrir el partido
     * @return el partido reconstruido a partir del archivo
     * @throws DOPOSoccerException si el archivo no existe, no se puede leer, o no contiene una partida de DOPOSoccer
     */
    public Game open(File file) throws DOPOSoccerException {
        if (file == null || !file.isFile()) {
            throw DOPOSoccerException.gameFileNotFound(file);
        }
        ObjectInputStream ois = null;
        try {
            ois = new ObjectInputStream(new FileInputStream(file));
            Object content = ois.readObject();
            if (!(content instanceof Game)) {
                throw DOPOSoccerException.notAGame(file.getName());
            }
            return (Game) content;
        } catch (StreamCorruptedException e) {
            throw DOPOSoccerException.damagedGameFile(file.getName());
        } catch (IOException e) {
            throw DOPOSoccerException.gameNotOpened(e.getMessage());
        } catch (ClassNotFoundException e) {
            throw DOPOSoccerException.invalidGameFile(e.getMessage());
        } finally {
            closeQuietly(ois);
        }
    }

    /**
     * Cierra el lector del archivo si quedó abierto, aunque la lectura
     * haya fallado, para no dejar el archivo bloqueado (en Windows un
     * archivo abierto no se puede borrar ni volver a escribir).
     * @param ois lector del archivo, o nulo si no se alcanzó a abrir
     */
    private void closeQuietly(ObjectInputStream ois) {
        if (ois == null) {
            return;
        }
        try {
            ois.close();
        } catch (IOException e) {
            // no se puede hacer nada mas: la lectura ya termino
        }
    }
}
