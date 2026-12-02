package presentation;

import domain.DOPOSoccerException;
import domain.Game;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;
/**
 * Pantalla de la cancha.
 *
 * Ahora SOLO se encarga de: dibujar, leer el teclado y marcar el ritmo (el
 * reloj). Toda la logica y la fisica estan en la fachada del dominio (Game):
 * por eso esta clase unicamente importa Game y le pide ordenes y datos.
 */
// Declaración de uso de IA: esta parte (HUD con país/puntos/niveles y
// guardado de progreso en disco) se desarrolló con ayuda de Claude
// (Anthropic) a partir de prompts escritos por Laila, que los revisó y probó.
// Prompts resumidos:
//  (1) "mostrar país, estadísticas y puntos en el HUD sin agregar clases ni métodos";
//  (2) "guardar el progreso del jugador en disco al abrir/cerrar sin cambiar
//      el diagrama salvo un método Progress.save()";
//  (3) "igualar la rama Laila con main para integrar lo de Juan".
public class FieldPanel extends JPanel {

    private BufferedImage fieldImage;
    private Game game;   // la fachada: lo unico del dominio que usamos
    private GameGUI gui;

    // imagenes de los personajes (cabeza y zapato, por separado)
    private BufferedImage p1Head;
    private BufferedImage p1Shoe;
    private BufferedImage p2Head;
    private BufferedImage p2Shoe;
    private Image auraGif;   //aura animada
    private Image tornadoGif; //remolino animado del tiro de poder Tornado

    // constantes de dibujo, tomadas de la fachada (el mundo logico es 769x450)
    private static final int WIDTH = Game.WIDTH;
    private static final int HEIGHT = Game.HEIGHT;
    private static final int PLAYER_DIAMETER = Game.PLAYER_DIAMETER;
    private static final int BALL_DIAMETER = Game.BALL_DIAMETER;
    private static final int LEFT_POST = Game.LEFT_POST;
    private static final int RIGHT_POST = Game.RIGHT_POST;
    private static final int GOAL_TOP = Game.GOAL_TOP;
    private static final int GOAL_BOTTOM = Game.GOAL_BOTTOM;

    private Set<Integer> pressedKeys;
    private Timer gameLoop;
    private boolean paused = false;

    // menu de pausa: botones que se dibujan sobre la cancha y se pueden clicar o usar con su tecla
    private static final String[] PAUSE_OPTIONS = {
        "Reanudar  (P)",
        "Retroceder " + Game.REWIND_SECONDS + " s  (R)",
        "Tienda de mejoras  (T)",
        "Terminar partido  (ESC)"
    };
    private static final int OPTION_RESUME = 0;
    private static final int OPTION_REWIND = 1;
    private static final int OPTION_SHOP = 2;
    private static final int OPTION_FINISH = 3;

    // aviso corto que aparece unos segundos en pantalla (por ejemplo al retroceder)
    private String notice;
    private int noticeFrames;
    private static final int NOTICE_DURATION = 90;   // cuadros, cerca de un segundo y medio

    /**
     * Crea la pantalla de la cancha para el partido dado, cargando la
     * imagen de la cancha y los sprites de ambos personajes, y pone a
     * correr el ciclo del juego a sesenta cuadros por segundo.
     * @param gui ventana principal que recibe la orden de mostrar la pantalla de fin
     * @param game partido que se va a jugar en esta pantalla
     * @param resW ancho de la ventana según la resolución elegida
     * @param resH alto de la ventana según la resolución elegida
     */
    public FieldPanel(GameGUI gui, Game game, int resW, int resH) {
        this.gui = gui;
        this.game = game;
        // ImageLoader encuentra la carpeta resources aunque el programa se ejecute desde otra carpeta
        try {
            fieldImage = ImageLoader.loadImage("cancha.png");
        } catch (IOException e) {
            GameLogger.error("No se pudo cargar la cancha", e);
        }

        //carga los sprites segun la clave de cada jugador (la da la apariencia del dominio)
        String sprite1 = game.getLeftPlayerSprite();
        String sprite2 = game.getRightPlayerSprite();
        try {
            p1Head = ImageLoader.loadImage("personajes/cabeza/" + sprite1 + "_derecha.png");
            p1Shoe = ImageLoader.loadImage("personajes/zapato/" + sprite1 + "_derecha.png");
            p2Head = ImageLoader.loadImage("personajes/cabeza/" + sprite2 + "_izquierda.png");
            p2Shoe = ImageLoader.loadImage("personajes/zapato/" + sprite2 + "_izquierda.png");
        } catch (IOException e) {
            GameLogger.error("No se pudieron cargar los personajes", e);
        }
        //los GIF se cargan con ImageIcon para conservar la animacion
        auraGif = loadGif("aura_azul.gif");
        tornadoGif = loadGif("tornado.gif");
        setPreferredSize(new Dimension(resW, resH));

        pressedKeys = new HashSet<>();
        addKeyListener(new KeyAdapter(){
            /**
             * Atiende cada tecla presionada: las teclas de acción
             * inmediata (pausar, terminar, usar poder, guardar) se
             * ejecutan al instante, y las demás quedan registradas
             * como presionadas para que el ciclo del juego las lea en
             * cada cuadro.
             * @param e evento de tecla presionada
             */
            @Override
            public void keyPressed(KeyEvent e){
                int code = e.getKeyCode();
                if(code == KeyEvent.VK_P){
                    paused = !paused;              // P: pausar / reanudar
                    pressedKeys.clear();           // que no queden teclas "pegadas" de antes de la pausa
                }else if(code == KeyEvent.VK_ESCAPE){
                    game.finishMatch();            // ESC: terminar el partido
                }else if(code == KeyEvent.VK_R){
                    rewindGame();                  // R: retroceder unos segundos (jugando o en pausa)
                }else if(code == KeyEvent.VK_T){
                    openShop();                    // T: tienda de mejoras (pausa el partido)
                }else if(code == KeyEvent.VK_Q){
                    if(!paused){
                        game.usePowerLeftPlayer();  // Q: poder J1 (no funciona en pausa)
                    }
                }else if(code == KeyEvent.VK_M){
                    if(!paused){
                        game.usePowerRightPlayer(); // M: poder J2 (no funciona en pausa)
                    }
                }else if(code == KeyEvent.VK_G){
                    saveGame();    // G: guardar la partida
                }else{
                    pressedKeys.add(code);
                }
            }
            /**
             * Quita la tecla soltada del conjunto de teclas presionadas.
             * @param e evento de tecla soltada
             */
            @Override
            public void keyReleased(KeyEvent e){
                pressedKeys.remove(e.getKeyCode());
            }
        });
        addMouseListener(new MouseAdapter(){
            /**
             * Atiende los clics sobre los botones del menú de pausa,
             * pasando la posición del clic de la ventana al mundo lógico.
             * @param e evento de clic del ratón
             */
            @Override
            public void mousePressed(MouseEvent e){
                if(!paused || game.isFinished()){
                    return;
                }
                int x = (int) (e.getX() * WIDTH / (double) getWidth());
                int y = (int) (e.getY() * HEIGHT / (double) getHeight());
                for(int i = 0; i < PAUSE_OPTIONS.length; i++){
                    if(pauseButton(i).contains(x, y)){
                        runPauseOption(i);
                    }
                }
            }
        });
        setFocusable(true);

        gameLoop = new Timer(16, new java.awt.event.ActionListener(){
            /**
             * Avanza un cuadro del juego: si el partido no está
             * pausado ni terminado, procesa las teclas presionadas y
             * le pide a la fachada que avance la física y las reglas;
             * siempre vuelve a dibujar la pantalla; y si el partido ya
             * terminó, detiene el ciclo y muestra la pantalla de fin.
             * @param e evento de cada disparo del reloj del ciclo del juego
             */
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e){
                if(!paused && !game.isFinished()){
                    processKeys();
                    game.update(16/1000.0);        // la fachada avanza un frame
                }
                repaint();
                if(game.isFinished()){
                    gameLoop.stop();
                    gui.showEndScreen(game); //pantalla de fin con navegación
                }
            }
        });
        gameLoop.start();
    }

    /**
     * Carga un GIF animado de la carpeta de recursos con ImageIcon, que
     * conserva la animación. Si no lo encuentra lo registra en el log y
     * el juego sigue sin ese GIF.
     * @param name nombre del archivo dentro de la carpeta de recursos
     * @return la imagen animada, o nula si no se encontró
     */
    private Image loadGif(String name){
        try {
            File file = ImageLoader.findFile(name);
            return new ImageIcon(file.getAbsolutePath()).getImage();
        } catch (IOException e) {
            GameLogger.error("No se pudo cargar " + name, e);
            return null;
        }
    }

    /** Lee las teclas presionadas y le manda las ordenes a la fachada. */
    private void processKeys(){
        // Jugador 1: A/D/W/S
        if(pressedKeys.contains(KeyEvent.VK_A)){ game.moveLeftPlayerLeft(); }
        if(pressedKeys.contains(KeyEvent.VK_D)){ game.moveLeftPlayerRight(); }
        if(pressedKeys.contains(KeyEvent.VK_W)){ game.jumpLeftPlayer(); }
        if(pressedKeys.contains(KeyEvent.VK_S)){
            game.kickLeftPlayer();
            pressedKeys.remove(KeyEvent.VK_S);     // patear es one-shot
        }
        // Jugador 2: flechas
        if(pressedKeys.contains(KeyEvent.VK_LEFT)){  game.moveRightPlayerLeft(); }
        if(pressedKeys.contains(KeyEvent.VK_RIGHT)){ game.moveRightPlayerRight(); }
        if(pressedKeys.contains(KeyEvent.VK_UP)){    game.jumpRightPlayer(); }
        if(pressedKeys.contains(KeyEvent.VK_DOWN)){
            game.kickRightPlayer();
            pressedKeys.remove(KeyEvent.VK_DOWN);
        }
    }

    /**
     * Dibuja toda la pantalla de la cancha en cada cuadro: escala el
     * dibujo lógico al tamaño real de la ventana y pinta la cancha,
     * los jugadores, el balón, los arcos, el marcador y la pantalla de
     * fin o de pausa, según corresponda.
     * @param g contexto gráfico sobre el que se dibuja el panel
     */
    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        // escala el dibujo 769x450 (logico) al tamaño real de la ventana
        Graphics2D g2 = (Graphics2D) g;
        g2.scale(getSize().width / (double) WIDTH, getSize().height / (double) HEIGHT);
        drawField(g);
        drawPlayers(g);
        drawBall(g);
        drawFakeBalls(g);
        drawGoals(g);
        drawHUD(g);
        drawPlayersInfo(g);
        if(game.isFinished()){
            drawMatchEnd(g);
        }else if(paused){
            drawPaused(g);
        }
        drawNotice(g);
    }

    /**
     * Ejecuta la opción del menú de pausa dada.
     * @param option número de la opción, una de las constantes OPTION_
     */
    private void runPauseOption(int option){
        if(option == OPTION_RESUME){
            paused = false;
            pressedKeys.clear();
        } else if(option == OPTION_REWIND){
            rewindGame();
        } else if(option == OPTION_SHOP){
            openShop();
        } else if(option == OPTION_FINISH){
            game.finishMatch();
        }
        requestFocusInWindow();
    }

    /**
     * Retrocede el partido unos segundos, restaurando el estado que tenía
     * (posiciones, balón, marcador, tiempo, vida y poder). Funciona
     * jugando o en pausa; si está en pausa, sigue en pausa para que se
     * vea a dónde volvió. Si todavía no hay a dónde retroceder lo avisa
     * en pantalla, y si ocurre un error lo muestra y lo registra en el log.
     */
    private void rewindGame(){
        if(game.isFinished()){
            return;
        }
        if(!game.canRewind()){
            showNotice("Aun no hay a donde retroceder");
            return;
        }
        try {
            game.rewind();
            pressedKeys.clear();
            showNotice("<< Retrocediste " + Game.REWIND_SECONDS + " segundos");
        } catch (DOPOSoccerException ex) {
            GameLogger.error("No se pudo retroceder el partido", ex);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Pausa el partido y abre la tienda de mejoras en una ventana encima
     * de la cancha, para gastar los puntos acumulados sin esperar al final
     * del partido. Al cerrarla, las mejoras compradas se aplican de
     * inmediato a los jugadores y el partido queda en pausa, listo para
     * reanudar.
     */
    private void openShop(){
        if(gui == null || game.isFinished()){
            return;
        }
        paused = true;
        pressedKeys.clear();
        JDialog dialog = new JDialog(gui, "Tienda de mejoras", true);
        dialog.setContentPane(new ShopPanel(gui, dialog));
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);   // la ventana es modal: el codigo sigue cuando se cierra
        try {
            game.applyProfileStats();
            showNotice("Mejoras aplicadas. P para seguir jugando");
        } catch (DOPOSoccerException ex) {
            GameLogger.error("No se pudieron aplicar las mejoras al partido", ex);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        pressedKeys.clear();
        requestFocusInWindow();
    }

    /**
     * Muestra un aviso corto en pantalla durante un momento.
     * @param text texto del aviso
     */
    private void showNotice(String text){
        notice = text;
        noticeFrames = NOTICE_DURATION;
    }

    /**
     * Dibuja el aviso corto, si hay uno vigente, en la parte de abajo de
     * la cancha, y descuenta un cuadro de su duración.
     * @param g contexto gráfico sobre el que se dibuja
     */
    private void drawNotice(Graphics g){
        if(notice == null || noticeFrames <= 0){
            return;
        }
        noticeFrames--;
        g.setFont(new Font("Arial", Font.BOLD, 16));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(notice);
        int x = (WIDTH - w) / 2;
        int y = HEIGHT - 22;
        g.setColor(new Color(0, 0, 0, 180));
        g.fillRoundRect(x - 12, y - fm.getAscent() - 4, w + 24, fm.getHeight() + 8, 14, 14);
        g.setColor(new Color(0xF2C94C));
        g.drawString(notice, x, y);
    }

    /**
     * Entrega el rectángulo, en coordenadas del mundo lógico, del botón
     * del menú de pausa dado. Lo usan tanto el dibujo como el clic, para
     * que siempre coincidan.
     * @param option número de la opción del menú
     * @return el rectángulo del botón
     */
    private Rectangle pauseButton(int option){
        int w = 270;
        int h = 36;
        int x = (WIDTH - w) / 2;
        int y = 140 + option * (h + 10);
        return new Rectangle(x, y, w, h);
    }

    /**
     * Pausa el juego, pide al jugador un archivo y guarda la partida
     * en él. Si ocurre un error al guardar, lo muestra al jugador y lo
     * registra en el log. Al terminar deja la pausa como estaba antes.
     */
    private void saveGame(){
        boolean wasPaused = paused;
        paused = true;   // que no avance mientras elijo el archivo
        JFileChooser chooser = new JFileChooser();
        int result = chooser.showSaveDialog(this);
        if(result == JFileChooser.APPROVE_OPTION){
            try {
                game.saveTo(chooser.getSelectedFile());
            } catch (DOPOSoccerException ex) {
                GameLogger.error("No se pudo guardar la partida", ex);
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
        paused = wasPaused;   // si estaba en pausa, sigue en pausa
        pressedKeys.clear();
        requestFocusInWindow();
    }

    /**
     * Dibuja la imagen de la cancha, si se pudo cargar.
     * @param g contexto gráfico sobre el que se dibuja
     */
    private void drawField(Graphics g){
        if(fieldImage != null){
            g.drawImage(fieldImage, 0, 0, WIDTH, HEIGHT, this);
        }
    }

        /**
         * Dibuja a los dos jugadores en su posición actual, cada uno
         * mirando hacia el arco contrario.
         * @param g contexto gráfico sobre el que se dibuja
         */
        private void drawPlayers(Graphics g){
        // J1 mira a la derecha (frontDir = 1), J2 a la izquierda (frontDir = -1)
        drawCharacter(g, p1Head, p1Shoe,
                (int) game.getLeftPlayerX(), (int) game.getLeftPlayerY(),
                game.isLeftPlayerAura(), 1, game.getLeftPlayerEffect(),
                game.isLeftPlayerStunned(), game.getLeftPlayerStunTime());
        drawCharacter(g, p2Head, p2Shoe,
                (int) game.getRightPlayerX(), (int) game.getRightPlayerY(),
                game.isRightPlayerAura(), -1, game.getRightPlayerEffect(),
                game.isRightPlayerStunned(), game.getRightPlayerStunTime());
    }

    /**
     * Dibuja un personaje en la posición dada: primero su aura si la
     * tiene activa, para que quede detrás, luego su cabeza y su zapato
     * por separado, y al final el brillo de su efecto activo encima.
     * @param g contexto gráfico sobre el que se dibuja
     * @param head imagen de la cabeza del personaje
     * @param shoe imagen del zapato del personaje
     * @param x posición horizontal del personaje
     * @param y posición vertical del personaje
     * @param aura verdadero si el personaje tiene el aura de su poder activa
     * @param frontDir dirección hacia la que mira el personaje, uno hacia la derecha o menos uno hacia la izquierda
     * @param effect nombre del efecto activo del personaje, o nulo si no tiene ninguno
     * @param stunned verdadero si el personaje está aturdido
     * @param stunTime tiempo restante del aturdimiento del personaje en segundos
     */
    private void drawCharacter(Graphics g, BufferedImage head, BufferedImage shoe, int x, int y, boolean aura, int frontDir, String effect, boolean stunned, double stunTime){
        int d = PLAYER_DIAMETER;
        int bottom = y + d;          // el piso del jugador (abajo del hitbox)
        int cx = x + d / 2;          // centro horizontal

        //aura animada (GIF) primero, para que quede DETRAS del personaje
        if(aura && auraGif != null){
            int auraSize = (int)(d * 1.7);           // un poco mas grande que el jugador
            int auraX = cx - auraSize / 2;           // centrada en horizontal
            int auraY = (y + d / 2) - auraSize / 2;  // centrada en el cuerpo
            g.drawImage(auraGif, auraX, auraY, auraSize, auraSize, this);
        }

        // cabeza: un poco mas grande que el hitbox (estilo cabezon)
        if(head != null){
            int headW = 66;
            int headH = headW * head.getHeight() / head.getWidth();
            int headX = cx - headW / 2;
            int headY = bottom - headH - 4;
            g.drawImage(head, headX, headY, headW, headH, this);
        }

        // zapato: pegado al piso, corrido un poco hacia el frente
        if(shoe != null){
            int shoeW = 44;
            int shoeH = shoeW * shoe.getHeight() / shoe.getWidth();
            int shoeX = cx - shoeW / 2 + frontDir * 8;
            int shoeY = bottom - shoeH;
            g.drawImage(shoe, shoeX, shoeY, shoeW, shoeH, this);
        }
        
        // brillo del efecto activo, encima del personaje para que se note
        drawEffect(g, effect, x, y);
        drawEffectLabel(g, effect, x, y);

        // aturdido: el personaje parpadea en gris
        drawStun(g, stunned, stunTime, x, y);
    }

    /**
     * Dibuja encima del personaje un brillo semitransparente con el color
     * del efecto que tiene activo, para que ambos jugadores vean que está
     * bajo un efecto. No dibuja nada si el personaje no tiene efecto o si
     * el efecto todavía no tiene un color asignado.
     * @param g contexto gráfico sobre el que se dibuja
     * @param effect nombre del efecto activo del personaje, o nulo si no tiene ninguno
     * @param x posición horizontal del personaje
     * @param y posición vertical del personaje
     */
    private void drawEffect(Graphics g, String effect, int x, int y){
        if(effect == null){
            return;
        }
        Color color = effectColor(effect);
        if(color == null){
            return;
        }
        int d = PLAYER_DIAMETER;
        int glowSize = (int)(d * 1.3);                 // un poco mas grande que el jugador
        int glowX = x + d / 2 - glowSize / 2;          // centrado en horizontal
        int glowY = y + d / 2 - glowSize / 2;          // centrado en el cuerpo
        g.setColor(color);
        g.fillOval(glowX, glowY, glowSize, glowSize);
    }

    /**
     * Dibuja encima del personaje aturdido un velo gris que parpadea,
     * para que ambos jugadores vean que no puede jugar. El parpadeo
     * cambia cada sexta parte de segundo del tiempo restante del
     * aturdimiento. No dibuja nada si el personaje no está aturdido.
     * @param g contexto gráfico sobre el que se dibuja
     * @param stunned verdadero si el personaje está aturdido
     * @param stunTime tiempo restante del aturdimiento en segundos
     * @param x posición horizontal del personaje
     * @param y posición vertical del personaje
     */
    private void drawStun(Graphics g, boolean stunned, double stunTime, int x, int y){
        if(!stunned){
            return;
        }
        int phase = (int) (stunTime * 6);
        if(phase % 2 != 0){
            return; //fase apagada del parpadeo
        }
        int d = PLAYER_DIAMETER;
        int veilSize = (int)(d * 1.3);
        int veilX = x + d / 2 - veilSize / 2;
        int veilY = y + d / 2 - veilSize / 2;
        g.setColor(new Color(110, 110, 110, 190));
        g.fillOval(veilX, veilY, veilSize, veilSize);
    }

    /**
     * Entrega el color semitransparente con el que se dibuja el efecto
     * dado sobre el personaje. Para que un efecto nuevo se vea basta con
     * agregarle aquí su color.
     * @param effect nombre del efecto activo del personaje
     * @return el color del efecto, o nulo si el efecto no tiene un color asignado
     */
    private Color effectColor(String effect){
        if(effect.equals("pushed")){
            return new Color(60, 140, 255, 110);      // azul del Aura Azul
        } else if(effect.equals("electrocuted")){
            return new Color(255, 230, 40, 110);      // amarillo del Rayo
        } else if(effect.equals("unconscious")){
            return new Color(150, 150, 170, 140);     // gris del Tornado
        } else if(effect.equals("confused")){
            return new Color(170, 60, 220, 120);      // morado de la Ilusion
        } else {
            return null;
        }
    }

    /**
     * Entrega el texto corto que se escribe encima del personaje para el
     * efecto dado, para que se sepa qué le pasa además del color. Para
     * que un efecto nuevo tenga su letrero basta con agregarlo aquí.
     * @param effect nombre del efecto activo del personaje
     * @return el texto del efecto, o nulo si el efecto no tiene letrero
     */
    private String effectLabel(String effect){
        if(effect.equals("unconscious")){
            return "INCONSCIENTE";
        } else if(effect.equals("confused")){
            return "CONFUNDIDO";
        } else if(effect.equals("electrocuted")){
            return "ELECTROCUTADO";
        } else {
            return null;
        }
    }

    /**
     * Escribe encima de la cabeza del personaje el nombre del efecto que
     * tiene activo, con un fondo oscuro para que se lea sobre la cancha.
     * No dibuja nada si el personaje no tiene efecto o si el efecto no
     * tiene letrero.
     * @param g contexto gráfico sobre el que se dibuja
     * @param effect nombre del efecto activo del personaje, o nulo si no tiene ninguno
     * @param x posición horizontal del personaje
     * @param y posición vertical del personaje
     */
    private void drawEffectLabel(Graphics g, String effect, int x, int y){
        if(effect == null){
            return;
        }
        String text = effectLabel(effect);
        if(text == null){
            return;
        }
        g.setFont(new Font("Arial", Font.BOLD, 10));
        FontMetrics fm = g.getFontMetrics();
        int textW = fm.stringWidth(text);
        int textX = x + PLAYER_DIAMETER / 2 - textW / 2;
        int textY = y - 22;                               // por encima de la cabeza
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRoundRect(textX - 4, textY - fm.getAscent(), textW + 8, fm.getHeight(), 8, 8);
        Color color = effectColor(effect);
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue()));
        g.drawString(text, textX, textY - 1);
    }

    /**
     * Entrega el color con el que se dibuja el balón mientras viaja el
     * tiro de poder dado. Para que un tiro nuevo se vea basta con
     * agregarle aquí su color.
     * @param shotName nombre del tiro de poder en vuelo
     * @return el color del tiro de poder, o nulo si el tiro no tiene un color asignado
     */
    private Color shotColor(String shotName){
        if(shotName.equals("Blue Aura")){
            return new Color(60, 140, 255);           // azul del Aura Azul
        } else if(shotName.equals("Lightning")){
            return new Color(255, 230, 40);           // amarillo del Rayo
        } else {
            return null;
        }
    }

    /**
     * Entrega la imagen animada con la que se dibuja el balón mientras
     * viaja el tiro de poder dado. Para que un tiro nuevo tenga su propio
     * gif basta con agregarle aquí su imagen.
     * @param shotName nombre del tiro de poder en vuelo
     * @return la imagen animada del tiro de poder, o nula si el tiro no tiene una asignada
     */
    private Image shotGif(String shotName){
        if(shotName.equals("Tornado")){
            return tornadoGif;
        } else {
            return null;
        }
    }

    /**
     * Dibuja los balones señuelo del poder Ilusión exactamente igual
     * que el balón real, blancos con borde negro, para que ningún
     * jugador pueda distinguir cuál es el verdadero.
     * @param g contexto gráfico sobre el que se dibuja
     */
    private void drawFakeBalls(Graphics g){
        int d = BALL_DIAMETER;
        java.util.List<double[]> fakes = game.getFakeBalls();
        for(int i = 0; i < fakes.size(); i++){
            double[] position = fakes.get(i);
            int x = (int) position[0];
            int y = (int) position[1];
            g.setColor(Color.WHITE);
            g.fillOval(x, y, d, d);
            g.setColor(Color.BLACK);
            g.drawOval(x, y, d, d);
        }
    }
    

    /**
     * Dibuja el balón en su posición actual. Si el tiro de poder en vuelo
     * tiene un gif propio, dibuja ese gif en la posición del balón. Si no
     * tiene gif pero sí tiene color asignado, dibuja primero una estela
     * detrás del balón y lo pinta con ese color.
     * @param g contexto gráfico sobre el que se dibuja
     */
    private void drawBall(Graphics g){
        int d = BALL_DIAMETER;
        int x = (int) game.getBallX();
        int y = (int) game.getBallY();

        // nombre del tiro de poder en vuelo, si lo hay
        String shotName = null;
        if(game.isPowerShotActive()){
            shotName = game.getPowerShotName();
        }

        // si el tiro tiene un gif propio, se dibuja ese en vez del balon
        Image gif = null;
        if(shotName != null){
            gif = shotGif(shotName);
        }
        if(gif != null){
            int size = (int)(d * 2.4);          // un poco mas grande que el balon, para que se note
            int gx = x + d / 2 - size / 2;      // centrado en horizontal
            int gy = y + d / 2 - size / 2;      // centrado en vertical
            g.drawImage(gif, gx, gy, size, size, this);
            return;
        }

        // si no tiene gif propio, se dibuja con el color del tiro, si lo tiene
        Color shot = null;
        if(shotName != null){
            shot = shotColor(shotName);
        }

        if(shot != null){
            // estela: circulos cada vez mas transparentes hacia atras del balon
            double vx = game.getBallVelocityX();
            double vy = game.getBallVelocityY();
            for(int i = 5; i >= 1; i--){
                int trailX = (int)(x - vx * i * 0.8);
                int trailY = (int)(y - vy * i * 0.8);
                int alpha = 150 - i * 25;
                g.setColor(new Color(shot.getRed(), shot.getGreen(), shot.getBlue(), alpha));
                g.fillOval(trailX, trailY, d, d);
            }
            g.setColor(shot);
        } else {
            g.setColor(Color.WHITE);
        }
        g.fillOval(x, y, d, d);
        g.setColor(Color.BLACK);
        g.drawOval(x, y, d, d);

        // chispas del Rayo encima del balon, para que se vea cubierto de electricidad
        if(game.isPowerShotActive() && game.getPowerShotName().equals("Lightning")){
            drawSparks(g, x, y);
        }
    }

    
    /**
     * Dibuja chispas eléctricas en zigzag que salen del borde del balón
     * en varias direcciones. Cada cuadro las dibuja con un ángulo y un
     * quiebre al azar para que parezcan parpadear.
     * @param g contexto gráfico sobre el que se dibuja
     * @param x posición horizontal del balón
     * @param y posición vertical del balón
     */
    private void drawSparks(Graphics g, int x, int y){
        int d = BALL_DIAMETER;
        int sparks = 6;                          // cantidad de chispas alrededor del balon
        int segments = 3;                        // tramos del zigzag de cada chispa
        double segmentLength = d * 0.25;         // largo de cada tramo
        double centerX = x + d / 2.0;
        double centerY = y + d / 2.0;

        Graphics2D g2 = (Graphics2D) g;
        g2.setStroke(new BasicStroke(2));
        g2.setColor(new Color(255, 250, 150));   // amarillo claro de la chispa

        for(int i = 0; i < sparks; i++){
            // cada chispa sale en su propia direccion, con un poco de azar
            double angle = i * 2 * Math.PI / sparks + Math.random() * 0.5;
            double startX = centerX + Math.cos(angle) * d / 2.0;
            double startY = centerY + Math.sin(angle) * d / 2.0;

            for(int j = 0; j < segments; j++){
                // cada tramo se quiebra un poco hacia un lado o hacia el otro
                double turn = (Math.random() - 0.5) * 1.2;
                double endX = startX + Math.cos(angle + turn) * segmentLength;
                double endY = startY + Math.sin(angle + turn) * segmentLength;
                g2.drawLine((int) startX, (int) startY, (int) endX, (int) endY);
                startX = endX;
                startY = endY;
            }
        }

        // se devuelve el grosor normal para no afectar lo que se dibuja despues
        g2.setStroke(new BasicStroke(1));
    }


    /**
     * Dibuja los dos arcos de la cancha, con sus postes y sus travesaños.
     * @param g contexto gráfico sobre el que se dibuja
     */
    private void drawGoals(Graphics g){
        g.setColor(Color.WHITE);
        int grosor = 6;
        g.fillRect(LEFT_POST - grosor/2, GOAL_TOP, grosor, GOAL_BOTTOM - GOAL_TOP);
        g.fillRect(RIGHT_POST - grosor/2, GOAL_TOP, grosor, GOAL_BOTTOM - GOAL_TOP);
        g.fillRect(0, GOAL_TOP - grosor/2, LEFT_POST, grosor);
        g.fillRect(RIGHT_POST, GOAL_TOP - grosor/2, WIDTH - RIGHT_POST, grosor);
    }

    /**
     * Dibuja la barra superior del juego: el marcador, el tiempo
     * restante y las barras de poder y de vida de ambos jugadores.
     * @param g contexto gráfico sobre el que se dibuja
     */
    private void drawHUD(Graphics g){
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, WIDTH, 64);

        g.setFont(new Font("Arial", Font.BOLD, 24));
        g.setColor(Color.WHITE);
        FontMetrics fm = g.getFontMetrics();
        String scoreText = game.getLeftScore() + " - " + game.getRightScore();
        int sw = fm.stringWidth(scoreText);
        g.drawString(scoreText, (WIDTH - sw) / 2, 28);

        g.setFont(new Font("Arial", Font.PLAIN, 14));
        FontMetrics fmSmall = g.getFontMetrics();
        g.drawString("J1", WIDTH/2 - sw/2 - fmSmall.stringWidth("J1") - 8, 28);
        g.drawString("J2", WIDTH/2 + sw/2 + 8, 28);

        drawClock(g);

        int barW = 100, barY = 34;
        int barX1 = 15;
        int barX2 = WIDTH - barW - 15;
        // barras de poder (naranja, con borde)
        drawBar(g, barX1, barY, barW, 10, game.getLeftPlayerPower(), new Color(0xE8A033), true);
        drawBar(g, barX2, barY, barW, 10, game.getRightPlayerPower(), new Color(0xE8A033), true);
        // barras de vida (verde)
        drawLifeBar(g, barX1, 46, barW, 14, game.getLeftPlayerHealth(), game.getLeftPlayerMaxHealth(), game.isLeftPlayerStunned(), game.getLeftPlayerStunTime());
        drawLifeBar(g, barX2, 46, barW, 14, game.getRightPlayerHealth(), game.getRightPlayerMaxHealth(), game.isRightPlayerStunned(), game.getRightPlayerStunTime());
    }

    /**
     * Dibuja debajo del marcador lo que corresponde al tipo de partido: en
     * un partido por goles, cuántos goles hacen falta para ganar (no tiene
     * reloj); en un partido por tiempo, el tiempo que queda; y si el tiempo
     * se acabó con empate, el aviso de muerte súbita en rojo, para que se
     * entienda que el partido sigue hasta el próximo gol.
     * @param g contexto gráfico sobre el que se dibuja
     */
    private void drawClock(Graphics g){
        String text;
        Color color = Color.WHITE;
        if(game.getGoalLimit() > 0){
            text = "A " + game.getGoalLimit() + " goles";
        } else if(game.isGoldenGoal()){
            text = "MUERTE SUBITA";
            color = new Color(0xFF5A5F);
        } else {
            int t = game.getTimeLeft();
            text = String.format("%d:%02d", t/60, t%60);
        }
        g.setFont(new Font("Arial", Font.BOLD, 15));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(color);
        g.drawString(text, (WIDTH - fm.stringWidth(text)) / 2, 52);
        g.setColor(Color.WHITE);
    }

    /**
     * Dibuja la barra de vida de un jugador con el color que le
     * corresponde a su vida y un texto centrado. Si el jugador no está
     * aturdido el texto muestra su vida actual y su vida máxima, y si
     * está aturdido muestra el aviso de aturdimiento con el tiempo que
     * le falta para recuperarse.
     * @param g contexto gráfico sobre el que se dibuja
     * @param x posición horizontal de la barra
     * @param y posición vertical de la barra
     * @param w ancho total de la barra
     * @param h alto de la barra
     * @param health vida actual del jugador
     * @param maxHealth vida máxima del jugador
     * @param stunned verdadero si el jugador está aturdido
     * @param stunTime tiempo restante del aturdimiento en segundos
     */
    private void drawLifeBar(Graphics g, int x, int y, int w, int h, double health, double maxHealth, boolean stunned, double stunTime){
        double ratio = health / maxHealth;
        drawBar(g, x, y, w, h, ratio, lifeColor(ratio), true);

        String text;
        if (stunned){
            text = String.format("ATURDIDO %.1f", stunTime); //%.1f flotante de un decimal stunTime es el valor que va en ese %
        } else {
            text = (int) Math.ceil(health) + "/" + (int) Math.round(maxHealth); // Math.ceil: funcion techo
        }
        g.setFont(new Font("Arial", Font.BOLD, 11));
        FontMetrics fm = g.getFontMetrics();
        int textX = x + (w - fm.stringWidth(text)) / 2;
        int textY = y + (h + fm.getAscent()) / 2 - 1;
        g.setColor(Color.WHITE);
        g.drawString(text, textX, textY);
    }

    /**
     * Entrega el color de la barra de vida según la proporción de vida
     * que le queda al jugador: verde si le queda más de la mitad,
     * amarillo si le queda entre la mitad y la cuarta parte, y rojo si
     * le queda menos de la cuarta parte.
     * @param ratio proporción de vida que queda, entre cero y uno
     * @return el color con el que se dibuja el relleno de la barra de vida
     */
    private Color lifeColor(double ratio){
        if(ratio > 0.5){
            return new Color(0x3ddc84);
        } else if(ratio > 0.25){
            return new Color(0xF2C94C);
        } else {
            return new Color(0xE5484D);
        }
    }

    /**
     * Dibuja una barra con un fondo gris y un relleno según la
     * proporción dada, con un borde opcional alrededor.
     * @param g contexto gráfico sobre el que se dibuja
     * @param x posición horizontal de la barra
     * @param y posición vertical de la barra
     * @param w ancho total de la barra
     * @param h alto de la barra
     * @param ratio proporción llena de la barra, entre cero y uno
     * @param fill color de relleno de la barra
     * @param border verdadero para dibujar un borde alrededor de la barra
     */
    private void drawBar(Graphics g, int x, int y, int w, int h, double ratio, Color fill, boolean border){
        g.setColor(Color.DARK_GRAY);
        g.fillRect(x, y, w, h);
        g.setColor(fill);
        g.fillRect(x, y, (int)(w * ratio), h);
        if(border){
            g.setColor(Color.WHITE);
            g.drawRect(x, y, w, h);
        }
    }

    /**
     * Dibuja en la barra superior la información de cada jugador: el
     * país de su personaje, sus puntos y sus estadísticas. El jugador 1
     * se muestra junto a sus barras a la izquierda y el jugador 2 junto
     * a las suyas a la derecha, sin tocar las barras de poder y vida.
     * @param g contexto gráfico sobre el que se dibuja
     */
    private void drawPlayersInfo(Graphics g){
        int leftX = 125;
        int rightX = WIDTH - 125;
        drawPlayerInfo(g, countryName(game.getLeftPlayerSprite()), pointsOf(1), statsOf(1), leftX, true);
        drawPlayerInfo(g, countryName(game.getRightPlayerSprite()), pointsOf(2), statsOf(2), rightX, false);
    }

    /**
     * Entrega los puntos acumulados en el perfil del jugador, que son los
     * que puede gastar en la tienda (los del partido se suman al final).
     * @param player número del jugador en el progreso, 1 para el izquierdo y 2 para el derecho
     * @return los puntos acumulados del jugador, o cero si no se pueden leer
     */
    private int pointsOf(int player){
        if(gui == null){
            return 0;
        }
        try {
            return gui.getProgress().getPoints(player);
        } catch (DOPOSoccerException e) {
            return 0;
        }
    }

    /**
     * Traduce la clave de la imagen del personaje al nombre de su país.
     * @param sprite clave de la imagen del personaje
     * @return el nombre del país del personaje, o la clave si no se reconoce
     */
    private String countryName(String sprite){
        if(sprite.equals("camerun")) return "Camerun";
        if(sprite.equals("nigeria")) return "Nigeria";
        if(sprite.equals("usa")) return "Estados Unidos";
        if(sprite.equals("corea")) return "Corea del Sur";
        return sprite;
    }

    /**
     * Arma el texto de estadísticas de un jugador con los niveles de su
     * progreso: velocidad, patada, salto y supervivencia.
     * @param player número del jugador en el progreso, 1 para el izquierdo y 2 para el derecho
     * @return el texto con los niveles, o vacío si no se pueden leer
     */
    private String statsOf(int player){
        if(gui == null){
            return "";
        }
        try {
            return "VEL " + gui.getProgress().getLevel(player, "speed")
                    + "  PAT " + gui.getProgress().getLevel(player, "kick")
                    + "  SAL " + gui.getProgress().getLevel(player, "jump")
                    + "  SUP " + gui.getProgress().getLevel(player, "survival");
        } catch (DOPOSoccerException e) {
            return "";
        }
    }

    /**
     * Dibuja el bloque de información de un jugador en tres líneas:
     * país, puntos y estadísticas.
     * @param g contexto gráfico sobre el que se dibuja
     * @param country país del personaje del jugador
     * @param points puntos acumulados en el perfil del jugador
     * @param statsText texto con las estadísticas del jugador
     * @param x borde desde el que se alinea el texto
     * @param alignLeft verdadero para alinear a la izquierda desde x, falso para alinear a la derecha hasta x
     */
    private void drawPlayerInfo(Graphics g, String country, int points, String statsText, int x, boolean alignLeft){
        String countryText = country.toUpperCase();
        String pointsText = "Puntos: " + points;

        g.setFont(new Font("Arial", Font.BOLD, 13));
        g.setColor(Color.WHITE);
        drawAligned(g, countryText, x, 17, alignLeft);

        g.setFont(new Font("Arial", Font.PLAIN, 11));
        g.setColor(new Color(0xE8A033));
        drawAligned(g, pointsText, x, 32, alignLeft);

        g.setColor(new Color(220, 220, 220));
        drawAligned(g, statsText, x, 46, alignLeft);
    }

    /**
     * Dibuja un texto alineado a la izquierda o a la derecha de x.
     * @param g contexto gráfico sobre el que se dibuja
     * @param text texto a dibujar
     * @param x borde de alineación
     * @param y línea base del texto
     * @param alignLeft verdadero para alinear a la izquierda, falso para alinear a la derecha
     */
    private void drawAligned(Graphics g, String text, int x, int y, boolean alignLeft){
        int w = g.getFontMetrics().stringWidth(text);
        if(alignLeft){
            g.drawString(text, x, y);
        } else {
            g.drawString(text, x - w, y);
        }
    }

    /**
     * Dibuja la pantalla de fin de partido sobre la cancha: el
     * resultado, el marcador final y los puntos obtenidos por cada jugador.
     * @param g contexto gráfico sobre el que se dibuja
     */
    private void drawMatchEnd(Graphics g){
        g.setColor(new Color(0, 0, 0, 180));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        int w = game.getWinner();
        String result;
        if(w == 1){
            result = "Gana Jugador 1";
        }else if(w == 2){
            result = "Gana Jugador 2";
        }else{
            result = "EMPATE";
        }

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 40));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(result, (WIDTH - fm.stringWidth(result))/2, HEIGHT/2 - 20);

        g.setFont(new Font("Arial", Font.BOLD, 28));
        String scoreText = game.getLeftScore() + " - " + game.getRightScore();
        FontMetrics fm2 = g.getFontMetrics();
        g.drawString(scoreText, (WIDTH - fm2.stringWidth(scoreText))/2, HEIGHT/2 + 30);

        g.setFont(new Font("Arial", Font.PLAIN, 20));
        String puntos = "Puntos   J1: " + game.getLeftPlayerPoints() + "    J2: " + game.getRightPlayerPoints();
        FontMetrics fm3 = g.getFontMetrics();
        g.drawString(puntos, (WIDTH - fm3.stringWidth(puntos))/2, HEIGHT/2 + 72);
    }

    /**
     * Dibuja la pantalla de pausa sobre la cancha: el título, los botones
     * del menú (reanudar, retroceder, tienda y terminar) y una línea con
     * los controles de cada jugador. El botón de retroceder se ve apagado
     * si todavía no hay a dónde retroceder.
     * @param g contexto gráfico sobre el que se dibuja
     */
    private void drawPaused(Graphics g){
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 40));
        FontMetrics fm = g.getFontMetrics();
        String text = "PAUSA";
        g.drawString(text, (WIDTH - fm.stringWidth(text))/2, 120);

        g.setFont(new Font("Arial", Font.BOLD, 16));
        FontMetrics fmButton = g.getFontMetrics();
        for(int i = 0; i < PAUSE_OPTIONS.length; i++){
            Rectangle r = pauseButton(i);
            boolean enabled = true;
            if(i == OPTION_REWIND){
                enabled = game.canRewind();
            }
            if(!enabled){
                g.setColor(new Color(70, 70, 70, 220));
            } else if(i == OPTION_RESUME){
                g.setColor(new Color(0xF28C28));
            } else {
                g.setColor(new Color(0x3a4a57));
            }
            g.fillRoundRect(r.x, r.y, r.width, r.height, 18, 18);
            if(enabled){
                g.setColor(Color.WHITE);
            } else {
                g.setColor(new Color(150, 150, 150));
            }
            String label = PAUSE_OPTIONS[i];
            int textX = r.x + (r.width - fmButton.stringWidth(label)) / 2;
            int textY = r.y + (r.height + fmButton.getAscent()) / 2 - 3;
            g.drawString(label, textX, textY);
        }

        g.setFont(new Font("Arial", Font.PLAIN, 13));
        g.setColor(new Color(0xbcd4df));
        FontMetrics fmHelp = g.getFontMetrics();
        String help1 = "J1: A / D moverse, W saltar, S patear, Q poder";
        String help2 = "J2: flechas moverse, arriba saltar, abajo patear, M poder     G: guardar partida";
        g.drawString(help1, (WIDTH - fmHelp.stringWidth(help1))/2, 352);
        g.drawString(help2, (WIDTH - fmHelp.stringWidth(help2))/2, 370);
    }
}
