package spaceinvaders.soporte;

import main.Board;
import main.Commons;
import javax.swing.SwingUtilities;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

/** Adaptador de pruebas: conserva Board, sprites, listeners y dibujo reales.
 * Solo controla reloj y azar; nunca modifica el resultado esperado del juego. */
public final class JuegoControlado implements AutoCloseable {
    public final Board board;

    public JuegoControlado() {
        AtomicReference<Board> ref = new AtomicReference<>();
        enEdt(() -> {
            Board b = new Board();
            b.getTimer().stop();
            b.setSize(Commons.BOARD_WIDTH, Commons.BOARD_HEIGHT);
            b.setGenerator(new Random(20261217));
            ref.set(b);
        });
        board = ref.get();
    }

    public static void enEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) { action.run(); return; }
        try { SwingUtilities.invokeAndWait(action); }
        catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof Error error) throw error;
            if (e.getCause() instanceof RuntimeException error) throw error;
            throw new IllegalStateException(e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    public void azar(int valor) {
        board.setGenerator(new Random(0) {
            @Override public int nextInt(int bound) {
                if (valor < 0 || valor >= bound) throw new IllegalArgumentException();
                return valor;
            }
        });
    }

    public void pulsar(int tecla) { tecla(KeyEvent.KEY_PRESSED, tecla); }
    public void soltar(int tecla) { tecla(KeyEvent.KEY_RELEASED, tecla); }
    private void tecla(int tipo, int codigo) {
        enEdt(() -> {
            KeyEvent event = new KeyEvent(board, tipo, 0, 0, codigo, KeyEvent.CHAR_UNDEFINED);
            for (var listener : board.getKeyListeners()) {
                if (tipo == KeyEvent.KEY_PRESSED) listener.keyPressed(event);
                else listener.keyReleased(event);
            }
        });
    }

    public void ciclos(int cuantos) {
        enEdt(() -> {
            for (int i = 0; i < cuantos; i++) {
                // El mismo listener que usa el Timer del juego, sin esperas de reloj real.
                for (var listener : board.getTimer().getActionListeners()) {
                    listener.actionPerformed(new java.awt.event.ActionEvent(board, 0, "test"));
                }
                dibujar();
            }
        });
    }

    public BufferedImage dibujar() {
        BufferedImage image = new BufferedImage(board.getWidth(), board.getHeight(), BufferedImage.TYPE_INT_RGB);
        enEdt(() -> {
            var g = image.createGraphics();
            try { board.paint(g); } finally { g.dispose(); }
        });
        return image;
    }

    @Override public void close() { enEdt(() -> board.getTimer().stop()); }
}
