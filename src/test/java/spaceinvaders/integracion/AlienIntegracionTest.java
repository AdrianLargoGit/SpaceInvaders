package spaceinvaders.integracion;

import main.Commons;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import space_invaders.sprites.Alien;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Nivel 4 - Integración Alien / Bomb")
class AlienIntegracionTest {

    @Test
    @DisplayName("INT-A01: las coordenadas del Alien llegan a su Bomb")
    void inicializacionConjunta() {
        Alien alien = new Alien(100, 120);
        Alien.Bomb bomba = alien.getBomb();

        assertNotNull(bomba);
        assertAll(
                () -> assertEquals(100, alien.getX()),
                () -> assertEquals(120, alien.getY()),
                () -> assertEquals(100, bomba.getX()),
                () -> assertEquals(120, bomba.getY()),
                () -> assertTrue(bomba.isDestroyed()),
                () -> assertSame(bomba, alien.getBomb())
        );
        SoporteIntegracion.evidencia("INT-A01", "Alien y su Bomb comparten la posición inicial (100,120)");
    }

    @Test
    @DisplayName("INT-A02: las correcciones de coordenadas se propagan a Bomb")
    void normalizacionPropagada() {
        comprobarCoordenadas(-15, 80, 0, 80);
        comprobarCoordenadas(150, -8, 150, 0);
        comprobarCoordenadas(Commons.BOARD_WIDTH + 10, 90, Commons.BOARD_WIDTH, 90);
        comprobarCoordenadas(120, Commons.BOARD_HEIGHT + 20, 120, Commons.BOARD_HEIGHT);
        comprobarCoordenadas(-10, Commons.BOARD_HEIGHT + 1, 0, Commons.BOARD_HEIGHT);
        comprobarCoordenadas(Commons.BOARD_WIDTH + 1, -30, Commons.BOARD_WIDTH, 0);
        SoporteIntegracion.evidencia("INT-A02", "propagación en seis combinaciones de coordenadas fuera de rango");
    }

    private void comprobarCoordenadas(int x, int y, int esperadoX, int esperadoY) {
        Alien alien = new Alien(x, y);
        Alien.Bomb bomba = alien.getBomb();
        assertNotNull(bomba);

        String datos = "Entrada (" + x + "," + y + ")";
        assertAll(datos,
                () -> assertEquals(esperadoX, alien.getX()),
                () -> assertEquals(esperadoY, alien.getY()),
                () -> assertEquals(esperadoX, bomba.getX()),
                () -> assertEquals(esperadoY, bomba.getY()),
                () -> assertTrue(bomba.isDestroyed())
        );
    }

    @Test
    @DisplayName("INT-A03: cada Alien mantiene su propia instancia Bomb")
    void bombasIndependientes() {
        Alien primero = new Alien(80, 40);
        Alien segundo = new Alien(140, 60);
        Alien.Bomb bombaPrimera = primero.getBomb();
        Alien.Bomb bombaSegunda = segundo.getBomb();

        assertNotSame(bombaPrimera, bombaSegunda);
        bombaPrimera.setDestroyed(false);
        bombaPrimera.setY(100);

        assertAll(
                () -> assertSame(bombaPrimera, primero.getBomb()),
                () -> assertSame(bombaSegunda, segundo.getBomb()),
                () -> assertFalse(bombaPrimera.isDestroyed()),
                () -> assertTrue(bombaSegunda.isDestroyed()),
                () -> assertEquals(60, bombaSegunda.getY()),
                () -> assertEquals(40, primero.getY())
        );
        SoporteIntegracion.evidencia("INT-A03", "el estado de una Bomb no se propaga a otra ni a su Alien");
    }
}
