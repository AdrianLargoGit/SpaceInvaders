package spaceinvaders.integracion;

import main.Board;
import main.Commons;
import space_invaders.sprites.Alien;
import space_invaders.sprites.Player;

import javax.swing.SwingUtilities;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.function.Supplier;

/** Preparación reproducible, dobles de prueba y trazas de las interacciones. */
final class SoporteIntegracion {

    private SoporteIntegracion() {
    }

    static <T> T enEdt(Supplier<T> accion) {
        FutureTask<T> tarea = new FutureTask<>(accion::get);
        try {
            if (SwingUtilities.isEventDispatchThread()) {
                tarea.run();
            } else {
                SwingUtilities.invokeAndWait(tarea);
            }
            return tarea.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Ejecución interrumpida", e);
        } catch (ExecutionException e) {
            Throwable causa = e.getCause();
            if (causa instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (causa instanceof Error error) {
                throw error;
            }
            throw new AssertionError("Error en el EDT", causa);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw new AssertionError("Error al acceder al EDT", e);
        }
    }

    static Board nuevoBoard() {
        return prepararBoard(Board::new);
    }

    static BoardConTraza nuevoBoardConTraza(Traza traza) {
        return prepararBoard(() -> new BoardConTraza(traza));
    }

    private static <T extends Board> T prepararBoard(Supplier<T> constructor) {
        // El timer se detiene dentro del mismo evento en el que se crea el Board.
        // No puede entrar un tick de Swing mientras se prepara ese evento.
        return enEdt(() -> {
            T board = constructor.get();
            board.getTimer().stop();
            board.setDeaths(0);
            board.setDirection(1);
            board.setInGame(true);
            board.setGenerator(randomSinLanzamiento());
            return board;
        });
    }

    static void detener(Board board) {
        if (board != null && board.getTimer() != null) {
            enEdt(() -> {
                board.getTimer().stop();
                return null;
            });
        }
    }

    static void actualizar(Board board) {
        enEdt(() -> {
            board.update();
            return null;
        });
    }

    static void colocarAliens(Board board, Alien... aliens) {
        board.setAliens(new ArrayList<>(List.of(aliens)));
    }

    static void pulsar(Board board, int tecla) {
        enviarTecla(board, KeyEvent.KEY_PRESSED, tecla);
    }

    static void soltar(Board board, int tecla) {
        enviarTecla(board, KeyEvent.KEY_RELEASED, tecla);
    }

    private static void enviarTecla(Board board, int tipo, int tecla) {
        enEdt(() -> {
            KeyEvent evento = new KeyEvent(board, tipo, System.currentTimeMillis(),
                    0, tecla, KeyEvent.CHAR_UNDEFINED);
            KeyListener[] receptores = board.getKeyListeners();
            if (receptores.length == 0) {
                throw new AssertionError("Board no tiene KeyListener");
            }
            for (KeyListener receptor : receptores) {
                if (tipo == KeyEvent.KEY_PRESSED) {
                    receptor.keyPressed(evento);
                } else {
                    receptor.keyReleased(evento);
                }
            }
            return null;
        });
    }

    static Random randomSinLanzamiento() {
        return randomFijo(Commons.CHANCE == 0 ? 1 : 0);
    }

    static Random randomConLanzamiento() {
        return randomFijo(Commons.CHANCE);
    }

    // Sustituye exclusivamente la fuente aleatoria; la lógica de Board sigue siendo real.
    static Random randomFijo(int resultado) {
        return new Random(0) {
            @Override
            public int nextInt(int bound) {
                if (resultado < 0 || resultado >= bound) {
                    throw new AssertionError("Valor del doble fuera del rango solicitado");
                }
                return resultado;
            }
        };
    }

    static Random randomSecuencia(Traza traza, int... resultados) {
        return new Random(0) {
            private int posicion;

            @Override
            public int nextInt(int bound) {
                if (posicion >= resultados.length) {
                    throw new AssertionError("Se produjeron más sorteos que los previstos");
                }
                int valor = resultados[posicion++];
                if (valor < 0 || valor >= bound) {
                    throw new AssertionError("Valor del doble fuera del rango solicitado");
                }
                traza.anotar("Random.nextInt(" + bound + ")=" + valor);
                return valor;
            }
        };
    }

    static void evidencia(String id, String resultado) {
        System.out.println("[" + id + "] Resultado comprobado: " + resultado);
    }

    static final class Traza {
        private final String id;
        private final List<String> llamadas = new ArrayList<>();

        Traza(String id) {
            this.id = id;
        }

        void anotar(String llamada) {
            llamadas.add(llamada);
            System.out.println("[" + id + "] " + llamada);
        }

        List<String> llamadas() {
            return List.copyOf(llamadas);
        }
    }

    /** Espías manuales: registran llamadas y delegan al comportamiento real. */
    static final class BoardConTraza extends Board {
        private final Traza traza;

        BoardConTraza(Traza traza) {
            this.traza = traza;
        }

        @Override
        public void update_shots() {
            traza.anotar("Board.update_shots()");
            super.update_shots();
        }

        @Override
        public void update_aliens() {
            traza.anotar("Board.update_aliens()");
            super.update_aliens();
        }

        @Override
        public void update_bomb() {
            traza.anotar("Board.update_bomb()");
            super.update_bomb();
        }
    }

    static final class PlayerConTraza extends Player {
        private final Traza traza;

        PlayerConTraza(Traza traza) {
            this.traza = traza;
        }

        @Override
        public void act() {
            traza.anotar("Player.act()");
            super.act();
        }
    }

    static final class AlienConTraza extends Alien {
        private final Traza traza;

        AlienConTraza(int x, int y, Traza traza) {
            super(x, y);
            this.traza = traza;
        }

        @Override
        public void act(int direccion) {
            traza.anotar("Alien.act(" + direccion + ")");
            super.act(direccion);
        }
    }
}