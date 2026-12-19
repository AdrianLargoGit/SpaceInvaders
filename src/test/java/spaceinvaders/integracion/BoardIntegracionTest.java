package spaceinvaders.integracion;

import main.Board;
import main.Commons;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import space_invaders.sprites.Alien;
import space_invaders.sprites.Player;
import space_invaders.sprites.Shot;

import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static spaceinvaders.integracion.SoporteIntegracion.*;

@DisplayName("Nivel 4 - Integración Board y componentes")
class BoardIntegracionTest {

    private Board board;

    @BeforeEach
    void preparar() {
        board = nuevoBoard();
    }

    @AfterEach
    void finalizar() {
        detener(board);
    }

    @Test
    @DisplayName("INT-B01: gameInit crea una formación con una bomba por alien y un jugador independiente")
    void inicializacionDeComponentes() {
        Player anterior = board.getPlayer();
        Shot disparoAnterior = board.getShot();
        List<Alien> formacionAnterior = board.getAliens();

        enEdt(() -> {
            board.gameInit();
            return null;
        });

        assertNotSame(anterior, board.getPlayer());
        assertNotSame(disparoAnterior, board.getShot());
        assertNotSame(formacionAnterior, board.getAliens());
        assertNotNull(board.getShot());
        assertFalse(
                board.getShot().isVisible(),
                "El disparo inicial debe estar inactivo"
        );
        assertEquals(Commons.ALIEN_ROWS * Commons.ALIEN_COLUMNS, board.getAliens().size());
        Set<Alien.Bomb> bombas = new HashSet<>();

        for (int fila = 0; fila < Commons.ALIEN_ROWS; fila++) {
            for (int columna = 0; columna < Commons.ALIEN_COLUMNS; columna++) {
                Alien alien = board.getAliens().get(fila * Commons.ALIEN_COLUMNS + columna);
                Alien.Bomb bomba = alien.getBomb();
                assertNotNull(bomba);
                assertTrue(bombas.add(bomba), "Cada alien debe disponer de su propia bomba");
                assertAll(
                        () -> assertEquals(alien.getX(), bomba.getX()),
                        () -> assertEquals(alien.getY(), bomba.getY()),
                        () -> assertTrue(bomba.isDestroyed()),
                        () -> assertTrue(alien.isVisible())
                );
                assertEquals(
                        Commons.ALIEN_INIT_X + Commons.ALIEN_SEPARATOR * columna,
                        alien.getX(),
                        "La coordenada X debe corresponder a su columna"
                );

                assertEquals(
                        Commons.ALIEN_INIT_Y + Commons.ALIEN_SEPARATOR * fila,
                        alien.getY(),
                        "La coordenada Y debe corresponder a su fila"
                );
            }
        }

        assertAll(
                () -> assertEquals(Commons.BOARD_WIDTH / 2, board.getPlayer().getX()),
                () -> assertEquals(Commons.GROUND - 10, board.getPlayer().getY()),
                () -> assertEquals(Commons.NUMBER_OF_ALIENS_TO_DESTROY, bombas.size())
        );
        evidencia("INT-B01", bombas.size() + " parejas Alien/Bomb distintas; Player y Shot renovados");
    }

    @Test
    @DisplayName("INT-B02: update ejecuta la secuencia completa real en orden")
    void ordenDeLlamadas() {
        detener(board);
        Traza traza = new Traza("INT-B02");
        board = nuevoBoardConTraza(traza);

        Player jugador = new PlayerConTraza(traza);
        board.setPlayer(jugador);
        Alien alien = new AlienConTraza(100, 100, traza);
        colocarAliens(board, alien);

        Shot disparo = new Shot(44, 221);
        board.setShot(disparo); // posición inicial (50,220)
        Alien.Bomb bomba = alien.getBomb();
        bomba.setDestroyed(false);
        bomba.setX(80);
        bomba.setY(150);
        board.setGenerator(randomSecuencia(traza, 0));

        int xInicialJugador = jugador.getX();
        pulsar(board, KeyEvent.VK_RIGHT);
        actualizar(board);

        assertEquals(List.of(
                "Player.act()",
                "Board.update_shots()",
                "Board.update_aliens()",
                "Alien.act(1)",
                "Board.update_bomb()",
                "Random.nextInt(15)=0"
        ), traza.llamadas());

        // Además del orden, se comprueba que las llamadas delegaron a los métodos reales.
        assertAll(
                () -> assertEquals(xInicialJugador + 2, jugador.getX()),
                () -> assertEquals(220 - Commons.SHOT_SPEED, disparo.getY()),
                () -> assertEquals(101, alien.getX()),
                () -> assertEquals(150 + Commons.BOMB_SPEED, bomba.getY())
        );
        evidencia("INT-B02", "orden exacto y efectos reales de los cuatro subsistemas");
    }

    @Test
    @DisplayName("INT-B03: TAdapter transmite pulsación y liberación al Player utilizado por update")
    void movimientoDesdeEntrada() {
        colocarAliens(board);
        board.getShot().die();
        Player jugador = board.getPlayer();
        int xInicial = jugador.getX();

        pulsar(board, KeyEvent.VK_LEFT);
        actualizar(board);
        assertEquals(xInicial - 2, jugador.getX());

        soltar(board, KeyEvent.VK_LEFT);
        actualizar(board);
        assertEquals(xInicial - 2, jugador.getX());

        pulsar(board, KeyEvent.VK_RIGHT);
        actualizar(board);
        assertEquals(xInicial, jugador.getX());

        soltar(board, KeyEvent.VK_RIGHT);
        actualizar(board);
        assertEquals(xInicial, jugador.getX());
        evidencia("INT-B03", "entrada izquierda, liberación, derecha y liberación propagadas al ciclo");
    }

    @Test
    @DisplayName("INT-B04: TAdapter crea Shot desde la posición del jugador y mantiene un único disparo")
    void disparoDesdeEntrada() {
        colocarAliens(board);
        Shot vacio = board.getShot();
        assertFalse(vacio.isVisible());

        pulsar(board, KeyEvent.VK_SPACE);
        Shot activo = board.getShot();
        assertNotSame(vacio, activo);
        assertTrue(activo.isVisible());
        assertAll(
                () -> assertEquals(board.getPlayer().getX() + 6, activo.getX()),
                () -> assertEquals(board.getPlayer().getY() - 1, activo.getY())
        );

        int yInicial = activo.getY();
        actualizar(board);
        assertEquals(yInicial - Commons.SHOT_SPEED, activo.getY());

        pulsar(board, KeyEvent.VK_SPACE);
        assertSame(activo, board.getShot(), "No se genera otro disparo mientras el primero siga visible");

        // Hacerlo llegar al borde mediante ciclos reales, sin modificar su visibilidad.
        for (int i = 0; i < (Commons.BOARD_HEIGHT / Commons.SHOT_SPEED) + 2
                && activo.isVisible(); i++) {
            actualizar(board);
        }
        assertFalse(activo.isVisible());
        pulsar(board, KeyEvent.VK_SPACE);
        assertNotSame(activo, board.getShot());
        assertTrue(board.getShot().isVisible());
        evidencia("INT-B04", "creación, actualización, exclusión de segundo disparo y rearme");
    }

    @Test
    @DisplayName("INT-B05: la colisión del disparo se procesa antes de mover el Alien")
    void disparoAntesDeMovimientoAlien() {
        Alien alien = new Alien(100, 100);
        colocarAliens(board, alien);
        board.setShot(new Shot(94, 101)); // (100,100): borde izquierdo del alien

        actualizar(board);
        assertAll(
                () -> assertTrue(alien.isDying()),
                () -> assertFalse(board.getShot().isVisible()),
                () -> assertEquals(1, board.getDeaths()),
                () -> assertEquals(101, alien.getX())
        );

        actualizar(board);
        assertEquals(1, board.getDeaths(), "El disparo consumido no puede contabilizar otra baja");
        evidencia("INT-B05", "impacto previo al movimiento; una única baja en dos ciclos");
    }

    @Test
    @DisplayName("INT-B06: una bomba interceptada por Shot no llega a impactar a Player en el mismo ciclo")
    void interceptacionAntesDeGolpe() {
        Alien alien = new Alien(110, 80);
        colocarAliens(board, alien);

        Player jugador = board.getPlayer();
        Alien.Bomb bomba = alien.getBomb();
        bomba.setDestroyed(false);
        bomba.setX(jugador.getX());
        bomba.setY(jugador.getY());
        board.setShot(new Shot(jugador.getX() - 6, jugador.getY() + 1));

        actualizar(board);

        assertAll(
                () -> assertTrue(bomba.isDestroyed()),
                () -> assertFalse(board.getShot().isVisible()),
                () -> assertFalse(jugador.isDying()),
                () -> assertEquals(0, board.getDeaths()),
                () -> assertTrue(board.isInGame())
        );
        evidencia("INT-B06", "intercepción de Bomb antes de update_bomb; jugador ileso");
    }

    @Test
    @DisplayName("INT-B07: Bomb recibe la posición actualizada de Alien y luego evoluciona independientemente")
    void lanzamientoTrasMovimiento() {
        Alien alien = new Alien(100, 50);
        colocarAliens(board, alien);
        board.getShot().die();
        board.setGenerator(randomConLanzamiento());
        Alien.Bomb bomba = alien.getBomb();

        actualizar(board);

        assertAll(
                () -> assertSame(bomba, alien.getBomb()),
                () -> assertFalse(bomba.isDestroyed()),
                () -> assertEquals(101, alien.getX()),
                () -> assertEquals(alien.getX(), bomba.getX()),
                () -> assertEquals(alien.getY() + Commons.BOMB_SPEED, bomba.getY())
        );

        int xBomba = bomba.getX();
        int yBomba = bomba.getY();
        board.setGenerator(randomSinLanzamiento());
        actualizar(board);

        assertAll(
                () -> assertEquals(102, alien.getX()),
                () -> assertEquals(xBomba, bomba.getX()),
                () -> assertEquals(yBomba + Commons.BOMB_SPEED, bomba.getY()),
                () -> assertFalse(bomba.isDestroyed())
        );
        evidencia("INT-B07", "lanzamiento desde posición posterior a Alien.act; bomba independiente en el siguiente tick");
    }

    @Test
    @DisplayName("INT-B08: el impacto en Player utiliza su nueva posición tras act")
    void movimientoAntesDeImpacto() {
        Player jugador = board.getPlayer();
        jugador.setX(100);
        jugador.setY(200);
        Alien alien = new Alien(250, 80);
        colocarAliens(board, alien);
        board.getShot().die();

        Alien.Bomb bomba = alien.getBomb();
        bomba.setDestroyed(false);
        bomba.setX(100 + Commons.PLAYER_WIDTH + 1);
        bomba.setY(200);

        pulsar(board, KeyEvent.VK_RIGHT);
        actualizar(board);

        assertAll(
                () -> assertEquals(102, jugador.getX()),
                () -> assertTrue(jugador.isDying()),
                () -> assertTrue(bomba.isDestroyed()),
                () -> assertEquals(0, board.getDeaths())
        );
        evidencia("INT-B08", "la colisión usa la posición que Player.act actualiza antes de update_bomb");
    }

    @Test
    @DisplayName("INT-B09: el giro de la formación se propaga al punto de lanzamiento de Bomb")
    void descensoAntesDelLanzamiento() {
        int bordeDerecho = Commons.BOARD_WIDTH - Commons.BORDER_RIGHT;
        Alien primero = new Alien(bordeDerecho, 50);
        Alien segundo = new Alien(100, 70);
        colocarAliens(board, primero, segundo);
        board.getShot().die();
        board.setDirection(1);
        Traza traza = new Traza("INT-B09");
        board.setGenerator(randomSecuencia(traza, Commons.CHANCE, 0));

        actualizar(board);

        assertAll(
                () -> assertEquals(-1, board.getDirection()),
                () -> assertEquals(bordeDerecho - 1, primero.getX()),
                () -> assertEquals(50 + Commons.GO_DOWN, primero.getY()),
                () -> assertEquals(99, segundo.getX()),
                () -> assertEquals(70 + Commons.GO_DOWN, segundo.getY()),
                () -> assertEquals(primero.getX(), primero.getBomb().getX()),
                () -> assertEquals(primero.getY() + Commons.BOMB_SPEED, primero.getBomb().getY()),
                () -> assertFalse(primero.getBomb().isDestroyed()),
                () -> assertTrue(segundo.getBomb().isDestroyed())
        );
        assertEquals(List.of("Random.nextInt(15)=" + Commons.CHANCE, "Random.nextInt(15)=0"),
                traza.llamadas());
        evidencia("INT-B09", "descenso y giro previos al lanzamiento; sorteo individual de cada alien");
    }

    @Test
    @DisplayName("INT-B10: una baja producida por Shot desencadena la victoria en la siguiente actualización")
    void ultimaBajaYVictoria() {
        Alien alien = new Alien(100, 100);
        colocarAliens(board, alien);
        board.setDeaths(Commons.NUMBER_OF_ALIENS_TO_DESTROY - 1);
        board.setShot(new Shot(94, 101));

        actualizar(board);
        assertAll(
                () -> assertEquals(Commons.NUMBER_OF_ALIENS_TO_DESTROY, board.getDeaths()),
                () -> assertTrue(alien.isDying()),
                () -> assertTrue(board.isInGame(), "La condición de victoria se comprueba al inicio de update")
        );

        actualizar(board);
        assertAll(
                () -> assertFalse(board.isInGame()),
                () -> assertEquals("Game won!", board.getMessage()),
                () -> assertEquals(Commons.NUMBER_OF_ALIENS_TO_DESTROY, board.getDeaths())
        );
        evidencia("INT-B10", "la colisión aporta la última baja y Board verifica la victoria en el tick posterior");
    }

    @Test
    @DisplayName("INT-B11: un disparo creado por el teclado alcanza a un Alien mediante varios ciclos")
    void disparoRealizadoHastaImpacto() {
        Alien alien = new Alien(175, 260);
        colocarAliens(board, alien);
        board.getShot().die();
        pulsar(board, KeyEvent.VK_SPACE);

        Shot disparo = board.getShot();
        assertTrue(disparo.isVisible());
        assertEquals(board.getPlayer().getX() + 6, disparo.getX());

        int ciclos = 0;
        while (disparo.isVisible() && ciclos < 10) {
            actualizar(board);
            ciclos++;
        }

        assertAll(
                () -> assertTrue(alien.isDying()),
                () -> assertFalse(disparo.isVisible()),
                () -> assertEquals(1, board.getDeaths())
        );
        assertTrue(ciclos > 1, "El impacto debe resultar de varios ciclos reales");
        evidencia("INT-B11", "teclado → Shot → ciclos de Board → Alien, impacto tras " + ciclos + " ciclos");
    }

    @Test
    @DisplayName("INT-B12: el descenso de la formación desemboca en invasión")
    void descensoEInvasion() {
        int bordeDerecho = Commons.BOARD_WIDTH - Commons.BORDER_RIGHT;
        int limiteInvasion = Commons.GROUND + Commons.ALIEN_HEIGHT;
        Alien alien = new Alien(bordeDerecho, limiteInvasion - Commons.GO_DOWN + 1);
        colocarAliens(board, alien);
        board.getShot().die();
        board.setDirection(1);

        actualizar(board);

        assertAll(
                () -> assertEquals(-1, board.getDirection()),
                () -> assertEquals(limiteInvasion + 1, alien.getY()),
                () -> assertEquals(bordeDerecho - 1, alien.getX()),
                () -> assertFalse(board.isInGame()),
                () -> assertEquals("Invasion!", board.getMessage())
        );
        evidencia("INT-B12", "el giro causa descenso y el nuevo estado de Alien activa la condición de invasión");
    }

    @Test
    @DisplayName("INT-B13: Bomb se destruye en el suelo y se rearma desde la nueva posición de Alien")
    void destruccionYReutilizacionDeBomba() {
        Alien alien = new Alien(100, 50);
        colocarAliens(board, alien);
        board.getShot().die();
        Alien.Bomb bomba = alien.getBomb();
        bomba.setDestroyed(false);
        bomba.setX(80);
        bomba.setY(Commons.GROUND - Commons.BOMB_HEIGHT - Commons.BOMB_SPEED);

        actualizar(board);
        assertAll(
                () -> assertTrue(bomba.isDestroyed()),
                () -> assertEquals(Commons.GROUND - Commons.BOMB_HEIGHT, bomba.getY())
        );

        board.setGenerator(randomConLanzamiento());
        actualizar(board);
        assertAll(
                () -> assertSame(bomba, alien.getBomb()),
                () -> assertFalse(bomba.isDestroyed()),
                () -> assertEquals(alien.getX(), bomba.getX()),
                () -> assertEquals(alien.getY() + Commons.BOMB_SPEED, bomba.getY())
        );
        evidencia("INT-B13", "reutilización de la misma bomba después de llegar al suelo");
    }
}
