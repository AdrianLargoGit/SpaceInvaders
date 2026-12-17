# language: es
@aceptacion @movimiento
Característica: Mover la nave dentro de la pantalla
  Como jugador quiero controlar la nave con las flechas y detenerla al soltarlas.

  Antecedentes:
    Dado que comienza una partida sin bombas nuevas

  Esquema del escenario: Desplazamiento horizontal y detención
    Cuando mantengo pulsada la flecha "<direccion>" durante 5 ciclos
    Entonces la nave se ha desplazado <desplazamiento> píxeles horizontalmente
    Y conserva su altura inicial
    Cuando suelto la flecha "<direccion>" y pasan 3 ciclos
    Entonces la nave permanece en la posición alcanzada
    Ejemplos:
      | direccion | desplazamiento |
      | izquierda | -10            |
      | derecha   | 10             |

  Esquema del escenario: La nave se detiene en los bordes
    Cuando mantengo pulsada la flecha "<direccion>" durante 200 ciclos
    Entonces la nave está en el borde "<direccion>" sin salir de la pantalla
    Ejemplos:
      | direccion |
      | izquierda |
      | derecha   |

  Escenario: Una tecla ajena al movimiento no mueve la nave
    Cuando pulso la tecla A y pasan 4 ciclos
    Entonces la nave se ha desplazado 0 píxeles horizontalmente
