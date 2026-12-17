package spaceinvaders.aceptacion;

import io.cucumber.java.After;
import io.cucumber.java.es.*;
import main.Commons;
import space_invaders.sprites.*;
import spaceinvaders.soporte.JuegoControlado;
import java.awt.event.KeyEvent;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Estado propio de cada escenario. Las precondiciones preparan posiciones;
 * las acciones usan TAdapter y GameCycle reales, y los Entonces solo observan. */
public class PasosAceptacion {
    private JuegoControlado juego;
    private int xInicial, yInicial, xAlcanzado, yDisparo;
    private Shot primero;
    private Alien objetivo;
    private Alien.Bomb bomba;

    @Dado("que comienza una partida sin bombas nuevas")
    public void comenzar() {
        juego = new JuegoControlado(); juego.azar(0);
        xInicial = juego.board.getPlayer().getX(); yInicial = juego.board.getPlayer().getY();
    }
    @After public void cerrar() { if (juego != null) juego.close(); }
    private int flecha(String direccion) {
        return switch (direccion) {
            case "izquierda" -> KeyEvent.VK_LEFT;
            case "derecha" -> KeyEvent.VK_RIGHT;
            default -> throw new IllegalArgumentException(direccion);
        };
    }
    @Cuando("mantengo pulsada la flecha {string} durante {int} ciclos")
    public void mover(String dir, int ciclos) {
        juego.pulsar(flecha(dir)); juego.ciclos(ciclos); xAlcanzado = juego.board.getPlayer().getX();
    }
    @Entonces("la nave se ha desplazado {int} píxeles horizontalmente")
    public void desplazamiento(int delta) { assertEquals(xInicial + delta, juego.board.getPlayer().getX()); }
    @Entonces("conserva su altura inicial")
    public void altura() { assertEquals(yInicial, juego.board.getPlayer().getY()); }
    @Cuando("suelto la flecha {string} y pasan {int} ciclos")
    public void soltar(String dir, int ciclos) { juego.soltar(flecha(dir)); juego.ciclos(ciclos); }
    @Entonces("la nave permanece en la posición alcanzada")
    public void parada() { assertEquals(xAlcanzado, juego.board.getPlayer().getX()); }
    @Entonces("la nave está en el borde {string} sin salir de la pantalla")
    public void borde(String dir) {
        int esperado = dir.equals("izquierda") ? 0 : Commons.BOARD_WIDTH - juego.board.getPlayer().getImage().getWidth(null);
        assertEquals(esperado, juego.board.getPlayer().getX()); altura();
    }
    @Cuando("pulso la tecla A y pasan {int} ciclos")
    public void otraTecla(int ciclos) { juego.pulsar(KeyEvent.VK_A); juego.ciclos(ciclos); }
    @Cuando("pulso espacio")
    public void disparar() {
        juego.pulsar(KeyEvent.VK_SPACE); primero = juego.board.getShot(); yDisparo = primero.getY();
    }
    @Cuando("vuelvo a pulsar espacio")
    public void repetirDisparo() { juego.pulsar(KeyEvent.VK_SPACE); }
    @Entonces("hay un disparo visible que nace sobre la nave")
    public void origenDisparo() {
        assertTrue(primero.isVisible()); assertEquals(xInicial + 6, primero.getX()); assertEquals(yInicial - 1, primero.getY());
    }
    @Cuando("transcurren {int} ciclos")
    public void ciclos(int cuantos) { juego.ciclos(cuantos); }
    @Entonces("el disparo ha ascendido {int} píxeles")
    public void ascenso(int delta) { assertEquals(yDisparo - delta, primero.getY()); assertTrue(primero.isVisible()); }
    @Entonces("se conserva el mismo proyectil activo")
    public void mismoDisparo() { assertSame(primero, juego.board.getShot()); assertTrue(primero.isVisible()); }
    @Dado("un alienígena en la trayectoria de tiro")
    public void objetivo() {
        objetivo = new Alien(195, 210); juego.board.setAliens(List.of(objetivo));
    }
    @Entonces("el alienígena ha sido eliminado por el disparo")
    public void eliminado() { assertTrue(objetivo.isDying()); assertFalse(objetivo.isVisible()); assertFalse(primero.isVisible()); }
    @Entonces("el contador de bajas vale {int}")
    public void bajas(int valor) { assertEquals(valor, juego.board.getDeaths()); }
    @Dado("que no hay enemigos en la trayectoria de tiro")
    public void sinEnemigos() { juego.board.setAliens(List.of()); }
    @Entonces("el proyectil desaparece sin sumar bajas")
    public void salida() { assertFalse(primero.isVisible()); bajas(0); }
    @Entonces("hay un proyectil nuevo visible")
    public void nuevo() { assertNotSame(primero, juego.board.getShot()); assertTrue(juego.board.getShot().isVisible()); }
    @Dado("una bomba alienígena descendiendo hacia la nave")
    public void amenaza() { prepararBomba(xInicial + 7); }
    @Dado("una bomba alienígena descendiendo al lado de la nave")
    public void noAmenaza() { prepararBomba(xInicial - 3); }
    private void prepararBomba(int x) {
        bomba = juego.board.getAliens().get(0).getBomb();
        bomba.setX(x); bomba.setY(yInicial - 3); bomba.setDestroyed(false);
    }
    @Entonces("la nave ha sido eliminada")
    public void naveEliminada() { assertTrue(juego.board.getPlayer().isDying()); assertFalse(juego.board.getPlayer().isVisible()); }
    @Entonces("la partida termina con el mensaje {string}")
    public void fin(String mensaje) {
        assertFalse(juego.board.isInGame()); assertEquals(mensaje, juego.board.getMessage()); assertFalse(juego.board.getTimer().isRunning());
    }
    @Entonces("la bomba que impactó queda destruida")
    public void bombaDestruida() { assertTrue(bomba.isDestroyed()); }
    @Entonces("la nave sigue viva y la partida continúa")
    public void sigueViva() { assertTrue(juego.board.getPlayer().isVisible()); assertFalse(juego.board.getPlayer().isDying()); assertTrue(juego.board.isInGame()); }
    @Entonces("no hay ningún disparo activo")
    public void noDisparo() { assertFalse(juego.board.getShot().isVisible()); }
    @Cuando("intento moverme después de perder")
    public void moverTrasPerder() {
        assertFalse(juego.board.isInGame()); xAlcanzado = juego.board.getPlayer().getX();
        juego.pulsar(KeyEvent.VK_RIGHT); juego.ciclos(5);
    }
}
