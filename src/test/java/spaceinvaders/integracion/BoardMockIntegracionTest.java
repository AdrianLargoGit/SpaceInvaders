package spaceinvaders.integracion;

import main.Board;
import main.Commons;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import space_invaders.sprites.Alien;
import space_invaders.sprites.Player;
import space_invaders.sprites.Shot;

import javax.swing.Timer;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static spaceinvaders.integracion.SoporteIntegracion.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Nivel 4 - Integración con Mockito y ciclo de pintado")
class BoardMockIntegracionTest {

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
    @DisplayName("INT-M01: update coordina en orden los mocks de Player, Shot, Alien y Random")
    void ordenDeLlamadasConMocks() {
        Player playerMock = mock(Player.class);
        Shot shotMock = mock(Shot.class);
        Alien alienMock = mock(Alien.class);
        Alien.Bomb bombMock = mock(Alien.Bomb.class);
        Random randomMock = mock(Random.class);

        when(shotMock.isVisible()).thenReturn(false);
        when(alienMock.isVisible()).thenReturn(true);
        when(alienMock.getX()).thenReturn(100);
        when(alienMock.getY()).thenReturn(50);
        when(alienMock.getBomb()).thenReturn(bombMock);
        when(bombMock.isDestroyed()).thenReturn(true);
        when(randomMock.nextInt(15)).thenReturn(1);

        board.setPlayer(playerMock);
        board.setShot(shotMock);
        colocarAliens(board, alienMock);
        board.setGenerator(randomMock);

        actualizar(board);

        InOrder orden = inOrder(playerMock, shotMock, alienMock, randomMock);
        orden.verify(playerMock).act();
        orden.verify(shotMock).isVisible();
        orden.verify(alienMock).isVisible();
        orden.verify(alienMock).act(1);
        orden.verify(randomMock).nextInt(15);

        board.setInGame(false);
        clearInvocations(playerMock, shotMock, alienMock, randomMock);
        actualizar(board);

        verifyNoInteractions(playerMock, shotMock, alienMock, randomMock);
        evidencia("INT-M01", "secuencia ordenada con mocks y corte de ejecución con inGame=false");
    }

    @Test
    @DisplayName("INT-M02: update detiene el Timer mockeado al alcanzar la victoria")
    void victoriaDetieneTimerMockeado() {
        Timer timerMock = mock(Timer.class);
        board.setTimer(timerMock);
        board.setDeaths(Commons.NUMBER_OF_ALIENS_TO_DESTROY);
        colocarAliens(board);

        actualizar(board);

        verify(timerMock).stop();
        assertAll(
                () -> assertFalse(board.isInGame()),
                () -> assertEquals("Game won!", board.getMessage())
        );
        evidencia("INT-M02", "victoria verificada sobre Timer simulado");
    }

    @Test
    @DisplayName("INT-M03: update_bomb lanza bomba con Random mockeado e impacta en Player mockeado")
    void bombaConRandomYPlayerMockeados() {
        Random randomMock = mock(Random.class);
        Player playerMock = mock(Player.class);

        when(randomMock.nextInt(15)).thenReturn(Commons.CHANCE);
        when(playerMock.isVisible()).thenReturn(true);
        when(playerMock.getX()).thenReturn(120);
        when(playerMock.getY()).thenReturn(200);

        Alien alien = new Alien(120, 200);
        colocarAliens(board, alien);
        board.setPlayer(playerMock);
        board.setGenerator(randomMock);
        board.getShot().die();

        enEdt(() -> {
            board.update_bomb();
            return null;
        });

        verify(randomMock).nextInt(15);
        verify(playerMock).setImage(any());
        verify(playerMock).setDying(true);
        assertTrue(alien.getBomb().isDestroyed());
        evidencia("INT-M03", "lanzamiento e impacto de bomba verificados con Random y Player mockeados");
    }

    @Test
    @DisplayName("INT-M04: TAdapter delega en Player mockeado y bloquea disparos tras finalizar la partida")
    void adaptadorTecladoConPlayerMockeado() {
        Player playerMock = mock(Player.class);
        when(playerMock.getX()).thenReturn(150);
        when(playerMock.getY()).thenReturn(280);
        board.setPlayer(playerMock);
        board.getShot().die();

        pulsar(board, KeyEvent.VK_LEFT);
        soltar(board, KeyEvent.VK_LEFT);

        verify(playerMock).keyPressed(any(KeyEvent.class));
        verify(playerMock).keyReleased(any(KeyEvent.class));

        board.setInGame(false);
        Shot disparoPrevio = board.getShot();
        pulsar(board, KeyEvent.VK_SPACE);

        assertSame(disparoPrevio, board.getShot(), "No debe crearse disparo cuando inGame es false");
        evidencia("INT-M04", "delegación de TAdapter a Player mockeado y bloqueo de disparo fuera de partida");
    }

    @Test
    @DisplayName("INT-M05: paintComponent integra doDrawing con drawAliens, drawPlayer, drawShot y drawBombing")
    void pintadoEnPartidaActualizaEstadosDying() {
        Alien alien = new Alien(100, 100);
        alien.setDying(true);
        alien.getBomb().setDestroyed(false);
        colocarAliens(board, alien);

        Player jugador = board.getPlayer();
        jugador.setDying(true);
        Shot disparo = new Shot(100, 200);
        board.setShot(disparo);

        BufferedImage lienzo = new BufferedImage(Commons.BOARD_WIDTH, Commons.BOARD_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gSpy = spy(lienzo.createGraphics());
        try {
            enEdt(() -> {
                board.paintComponent(gSpy);
                return null;
            });
        } finally {
            gSpy.dispose();
        }

        assertAll(
                () -> assertFalse(alien.isVisible(), "drawAliens debe llamar a alien.die()"),
                () -> assertFalse(jugador.isVisible(), "drawPlayer debe llamar a player.die()"),
                () -> assertFalse(board.isInGame(), "drawPlayer debe finalizar la partida tras morir el jugador")
        );
        verify(gSpy).drawImage(
                eq(alien.getImage()),
                eq(alien.getX()),
                eq(alien.getY()),
                eq(board)
        );

        verify(gSpy).drawImage(
                eq(jugador.getImage()),
                eq(jugador.getX()),
                eq(jugador.getY()),
                eq(board)
        );

        verify(gSpy).drawImage(
                eq(disparo.getImage()),
                eq(disparo.getX()),
                eq(disparo.getY()),
                eq(board)
        );

        Alien.Bomb bomba = alien.getBomb();

        verify(gSpy).drawImage(
                eq(bomba.getImage()),
                eq(bomba.getX()),
                eq(bomba.getY()),
                eq(board)
        );
        evidencia("INT-M05", "paintComponent ejecuta los 4 métodos draw* y propaga die() a Alien y Player");
    }

    @Test
    @DisplayName("INT-M06: paintComponent detiene el Timer mockeado y dibuja gameOver cuando inGame es false")
    void pintadoGameOverDetieneTimer() {
        Timer timerMock = mock(Timer.class);
        when(timerMock.isRunning()).thenReturn(true);
        board.setTimer(timerMock);
        board.setInGame(false);
        board.setMessage("Game Over");

        BufferedImage lienzo = new BufferedImage(Commons.BOARD_WIDTH, Commons.BOARD_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gSpy = spy(lienzo.createGraphics());
        try {
            enEdt(() -> {
                board.paintComponent(gSpy);
                return null;
            });
        } finally {
            gSpy.dispose();
        }

        verify(timerMock).stop();
        verify(gSpy).drawString(eq("Game Over"), anyInt(), anyInt());
        evidencia("INT-M06", "doDrawing detiene el Timer y delega en gameOver al perder");
    }

    @Test
    @DisplayName("INT-M07: el Timer ejecuta el ciclo completo y solicita repintado")
    void cicloDeJuegoDesdeTimer() {

        detener(board);

        BoardCiclo observado = enEdt(() -> {
            BoardCiclo b = new BoardCiclo();
            b.getTimer().stop();
            b.eventos.clear();
            return b;
        });

        board = observado;

        Player playerMock = mock(Player.class);
        board.setPlayer(playerMock);
        colocarAliens(board);

        ActionListener[] listeners =
                board.getTimer().getActionListeners();

        assertTrue(
                listeners.length > 0,
                "El Timer debe tener un ActionListener GameCycle"
        );

        enEdt(() -> {
            listeners[0].actionPerformed(
                    new ActionEvent(
                            board.getTimer(),
                            ActionEvent.ACTION_PERFORMED,
                            "tick"
                    )
            );

            return null;
        });

        verify(playerMock).act();

        assertEquals(
                java.util.List.of(
                        "update",
                        "shots",
                        "aliens",
                        "bomb",
                        "repaint"
                ),
                observado.eventos
        );

        evidencia(
                "INT-M07",
                "El listener ejecuta update completo y solicita repaint al terminar"
        );
    }

    static class BoardCiclo extends Board {

        final java.util.List<String> eventos =
                new java.util.ArrayList<>();

        @Override
        public void update() {
            eventos.add("update");
            super.update();
        }

        @Override
        public void update_shots() {
            eventos.add("shots");
            super.update_shots();
        }

        @Override
        public void update_aliens() {
            eventos.add("aliens");
            super.update_aliens();
        }

        @Override
        public void update_bomb() {
            eventos.add("bomb");
            super.update_bomb();
        }

        @Override
        public void repaint() {
            // Swing puede llamar a repaint durante el constructor de JPanel,
            // antes de que se inicialice la lista.
            if (eventos != null) {
                eventos.add("repaint");
            }

            super.repaint();
        }
    }
}
