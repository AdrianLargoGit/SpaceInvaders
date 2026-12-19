package spaceinvaders.integracion;

import main.Board;
import main.Commons;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import space_invaders.sprites.*;

import javax.swing.Timer;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static spaceinvaders.integracion.SoporteIntegracion.*;

class BoardRecorridosIntegracionTest {

    private Board board;

    @BeforeEach
    void preparar() {
        board = nuevoBoard();
    }

    @AfterEach
    void terminar() {
        detener(board);
    }

    private static void pintar(Board b) {
        enEdt(() -> {
            var imagen = new BufferedImage(
                    Commons.BOARD_WIDTH,
                    Commons.BOARD_HEIGHT,
                    BufferedImage.TYPE_INT_ARGB);

            var g = imagen.createGraphics();

            try {
                b.paintComponent(g);
            } finally {
                g.dispose();
            }

            return null;
        });
    }

    // Solo este cargador oculta player.png.
    // No se modifica ni se elimina ningún recurso del proyecto.
    static class CargadorSinPlayer extends ClassLoader {

        boolean ocultar;

        CargadorSinPlayer() {
            super(Board.class.getClassLoader());
        }

        @Override
        public URL getResource(String nombre) {
            if (ocultar && nombre.equals("images/player.png")) {
                return null;
            }

            return super.getResource(nombre);
        }

        @Override
        protected Class<?> loadClass(String nombre, boolean resolver)
                throws ClassNotFoundException {

            if (!nombre.startsWith("main.")
                    && !nombre.startsWith("space_invaders.")) {
                return super.loadClass(nombre, resolver);
            }

            synchronized (getClassLoadingLock(nombre)) {
                Class<?> clase = findLoadedClass(nombre);

                if (clase == null) {
                    try (InputStream in = getParent().getResourceAsStream(
                            nombre.replace('.', '/') + ".class")) {

                        if (in == null) {
                            throw new ClassNotFoundException(nombre);
                        }

                        byte[] bytes = in.readAllBytes();
                        clase = defineClass(nombre, bytes, 0, bytes.length);

                    } catch (java.io.IOException e) {
                        throw new ClassNotFoundException(nombre, e);
                    }
                }

                if (resolver) {
                    resolveClass(clase);
                }

                return clase;
            }
        }
    }

    @Test
    @DisplayName("INT-B14: gameInit propaga el fallo de initPlayer sin crear el nuevo Shot")
    void falloPlayerDuranteGameInit() throws Exception {

        var cargador = new CargadorSinPlayer();
        Class<?> tipo = cargador.loadClass("main.Board");

        // Primero construimos un Board válido y detenemos su temporizador.
        Object copia = enEdt(() -> {
            try {
                Object b = tipo.getConstructor().newInstance();
                ((Timer) tipo.getMethod("getTimer").invoke(b)).stop();
                return b;

            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });

        try {
            Object shotAnterior =
                    tipo.getMethod("getShot").invoke(copia);

            Object aliensAnteriores =
                    tipo.getMethod("getAliens").invoke(copia);

            cargador.ocultar = true;

            var error = enEdt(() ->
                    assertThrows(
                            InvocationTargetException.class,
                            () -> tipo.getMethod("gameInit").invoke(copia)
                    )
            );

            assertInstanceOf(
                    IllegalStateException.class,
                    error.getCause()
            );

            assertTrue(
                    error.getCause().getMessage()
                            .contains("/images/player.png")
            );

            var pila = Arrays.stream(error.getCause().getStackTrace())
                    .map(StackTraceElement::getMethodName)
                    .toList();

            assertTrue(pila.indexOf("initPlayer") >= 0);
            assertTrue(
                    pila.indexOf("gameInit") > pila.indexOf("initPlayer")
            );

            var aliens =
                    (List<?>) tipo.getMethod("getAliens").invoke(copia);

            // La formación se crea antes de intentar construir Player.
            assertNotSame(aliensAnteriores, aliens);
            assertEquals(24, aliens.size());

            // La excepción impide llegar a la asignación del nuevo Shot.
            assertSame(
                    shotAnterior,
                    tipo.getMethod("getShot").invoke(copia)
            );

        } finally {
            enEdt(() -> {
                try {
                    ((Timer) tipo.getMethod("getTimer").invoke(copia)).stop();
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError(e);
                }

                return null;
            });
        }
    }

    @Test
    @DisplayName("INT-B15: una victoria reconocida no se sobrescribe con Invasion")
    void victoriaNoSeSobrescribe() {

        colocarAliens(
                board,
                new Alien(
                        100,
                        Commons.GROUND + Commons.ALIEN_HEIGHT + 1
                )
        );

        board.getShot().die();
        board.setDeaths(Commons.NUMBER_OF_ALIENS_TO_DESTROY);

        actualizar(board);

        assertFalse(board.isInGame());
        assertEquals("Game won!", board.getMessage());
        assertFalse(board.getTimer().isRunning());
    }

    // Criterio propuesto:
    // si el disparo completa las 24 bajas antes de procesar los enemigos
    // y las bombas, prevalece la victoria.
    // Debe acordarse como requisito antes de cerrar este caso.
    @ParameterizedTest(name = "INT-B16: última baja frente a {0}")
    @ValueSource(strings = {"invasion", "bomba"})
    void ultimaBajaFrenteADerrota(String amenaza) {

        int y = amenaza.equals("invasion")
                ? Commons.GROUND + Commons.ALIEN_HEIGHT + 1
                : 100;

        Alien alien = new Alien(100, y);
        colocarAliens(board, alien);

        board.setDeaths(23);
        board.setShot(new Shot(94, y + 1));

        if (amenaza.equals("bomba")) {
            var bomba = alien.getBomb();

            bomba.setX(board.getPlayer().getX());
            bomba.setY(board.getPlayer().getY());
            bomba.setDestroyed(false);
        }

        actualizar(board);
        pintar(board);

        // Se admite que la victoria se reconozca al inicio del ciclo siguiente.
        actualizar(board);

        assertEquals(24, board.getDeaths());
        assertFalse(board.isInGame());
        assertEquals("Game won!", board.getMessage());
    }

    @Test
    @DisplayName("INT-B17: dos disparos no contabilizan dos veces al mismo alien dying")
    void segundoDisparoAntesDeRepintar() {

        Alien alien = new Alien(100, 100);
        colocarAliens(board, alien);

        enEdt(() -> {
            board.setShot(new Shot(94, 101));
            board.update_shots();

            assertTrue(alien.isDying());
            assertTrue(alien.isVisible());

            // No repintamos entre ambos impactos.
            board.setShot(new Shot(94, 101));
            board.update_shots();

            return null;
        });

        assertEquals(1, board.getDeaths());
        assertTrue(board.getShot().isVisible());
    }

    @Test
    @DisplayName("INT-B18: giro izquierdo, descenso, movimiento y lanzamiento")
    void giroIzquierdoYLanzamiento() {

        Alien primero = new Alien(Commons.BORDER_LEFT, 50);
        Alien segundo = new Alien(100, 70);

        colocarAliens(board, primero, segundo);
        board.getShot().die();
        board.setDirection(-1);

        Traza traza = new Traza("INT-B18");
        board.setGenerator(
                randomSecuencia(traza, Commons.CHANCE, 0)
        );

        actualizar(board);

        assertAll(
                () -> assertEquals(1, board.getDirection()),
                () -> assertEquals(
                        Commons.BORDER_LEFT + 1,
                        primero.getX()
                ),
                () -> assertEquals(
                        50 + Commons.GO_DOWN,
                        primero.getY()
                ),
                () -> assertEquals(101, segundo.getX()),
                () -> assertEquals(
                        70 + Commons.GO_DOWN,
                        segundo.getY()
                ),
                () -> assertEquals(
                        primero.getX(),
                        primero.getBomb().getX()
                ),
                () -> assertEquals(
                        primero.getY() + Commons.BOMB_SPEED,
                        primero.getBomb().getY()
                ),
                () -> assertFalse(primero.getBomb().isDestroyed()),
                () -> assertTrue(segundo.getBomb().isDestroyed())
        );

        assertEquals(
                List.of(
                        "Random.nextInt(15)=" + Commons.CHANCE,
                        "Random.nextInt(15)=0"
                ),
                traza.llamadas()
        );
    }

    @Test
    @DisplayName("INT-B19: bomba real, impacto, pintado y fin de partida")
    void bombaHastaFinDePartida() {

        Alien alien = new Alien(100, 50);
        colocarAliens(board, alien);
        board.getShot().die();

        var jugador = board.getPlayer();
        var bomba = alien.getBomb();

        bomba.setX(jugador.getX());
        bomba.setY(jugador.getY());
        bomba.setDestroyed(false);

        actualizar(board);

        assertTrue(jugador.isDying());
        assertTrue(bomba.isDestroyed());

        pintar(board);

        assertFalse(jugador.isVisible());
        assertFalse(board.isInGame());
        assertEquals("Game Over", board.getMessage());

        // El siguiente pintado entra en la rama gameOver.
        pintar(board);

        int x = jugador.getX();
        actualizar(board);

        assertEquals(x, jugador.getX());
        assertFalse(board.getTimer().isRunning());
    }
}