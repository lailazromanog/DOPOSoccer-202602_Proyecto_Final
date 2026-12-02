package presentation;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import javax.imageio.ImageIO;

/**
 * Localiza y carga las imagenes del juego sin depender de la carpeta
 * desde la que se ejecuta el programa. Primero busca la carpeta de
 * recursos en la carpeta de trabajo actual y, si no la encuentra, sube
 * por las carpetas que contienen las clases compiladas hasta dar con ella.
 * Asi funciona igual al ejecutar desde VS Code, desde la consola o con
 * el script de pruebas.
 */
public class ImageLoader {

    /** Nombre de la carpeta que guarda las imagenes del juego. */
    private static final String RESOURCES_FOLDER = "resources";

    /** Cantidad maxima de carpetas que se sube buscando la carpeta de recursos. */
    private static final int MAX_LEVELS = 5;

    /**
     * Constructor privado porque esta clase solo ofrece utilidades
     * estaticas y no se debe instanciar.
     */
    private ImageLoader(){
    }

    /**
     * Carga una imagen ubicada dentro de la carpeta de recursos del juego.
     * @param relativePath ruta de la imagen dentro de la carpeta de recursos, por ejemplo menu.png
     * @return la imagen leida, lista para dibujarse
     * @throws IOException si la imagen no existe en ninguna de las carpetas revisadas o si el archivo no es una imagen valida
     */
    public static BufferedImage loadImage(String relativePath) throws IOException {
        //se ubica el archivo real en disco
        File file = findFile(relativePath);

        //se lee la imagen; ImageIO devuelve null si el formato no se reconoce
        BufferedImage image = ImageIO.read(file);
        if(image == null){
            throw new IOException("El archivo " + file.getAbsolutePath() + " existe pero no es una imagen valida.");
        }else{
            return image;
        }
    }

    /**
     * Busca un archivo dentro de la carpeta de recursos del juego, primero
     * en la carpeta de trabajo y luego subiendo desde la carpeta donde
     * estan las clases compiladas.
     * @param relativePath ruta del archivo dentro de la carpeta de recursos
     * @return el archivo encontrado en disco
     * @throws IOException si el archivo no se encuentra en ninguna de las carpetas revisadas
     */
    public static File findFile(String relativePath) throws IOException {
        //primer intento: la carpeta de recursos junto a la carpeta de trabajo
        File fromWorkingDir = new File(RESOURCES_FOLDER, relativePath);
        if(fromWorkingDir.isFile()){
            return fromWorkingDir;
        }

        //segundo intento: subir desde la carpeta de las clases compiladas
        File classesFolder = getClassesFolder();
        File current = classesFolder;
        for(int i = 0; i < MAX_LEVELS; i++){
            if(current != null){
                File candidate = new File(new File(current, RESOURCES_FOLDER), relativePath);
                if(candidate.isFile()){
                    return candidate;
                }else{
                    current = current.getParentFile();
                }
            }
        }

        //si se llega aqui la imagen no existe en ninguna carpeta revisada
        String classesText;
        if(classesFolder != null){
            classesText = classesFolder.getAbsolutePath();
        }else{
            classesText = "desconocida";
        }
        throw new IOException("No se encontro la imagen " + RESOURCES_FOLDER + "/" + relativePath
                + ". Se busco en " + fromWorkingDir.getAbsolutePath()
                + " y en las carpetas superiores a " + classesText
                + ". Verifica que la carpeta resources este en la raiz del proyecto, junto a src.");
    }

    /**
     * Obtiene la carpeta o el archivo jar desde el que se cargaron las
     * clases compiladas del juego.
     * @return la carpeta de clases compiladas, o null si no se puede determinar
     */
    private static File getClassesFolder(){
        File result = null;
        ProtectionDomain domain = ImageLoader.class.getProtectionDomain();
        if(domain != null){
            CodeSource source = domain.getCodeSource();
            if(source != null){
                URL location = source.getLocation();
                if(location != null){
                    try{
                        //toURI decodifica espacios y tildes de rutas como las de OneDrive
                        result = new File(location.toURI());
                    }catch(URISyntaxException e){
                        System.out.println("No se pudo leer la ubicacion de las clases: " + e.getMessage());
                        result = null;
                    }
                }
            }
        }
        return result;
    }
}
