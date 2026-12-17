# language: es
@aceptacion @disparo
Característica: Disparar a los alienígenas
  Como jugador quiero destruir enemigos disparando hacia arriba de uno en uno.

  Antecedentes:
    Dado que comienza una partida sin bombas nuevas

  Escenario: El primer disparo sale de la nave y asciende
    Cuando pulso espacio
    Entonces hay un disparo visible que nace sobre la nave
    Cuando transcurren 3 ciclos
    Entonces el disparo ha ascendido 12 píxeles

  Escenario: No se puede disparar de nuevo mientras haya un proyectil activo
    Cuando pulso espacio
    Y vuelvo a pulsar espacio
    Entonces se conserva el mismo proyectil activo

  Escenario: Un disparo alcanza y elimina a un alienígena
    Dado un alienígena en la trayectoria de tiro
    Cuando pulso espacio
    Y transcurren 20 ciclos
    Entonces el alienígena ha sido eliminado por el disparo
    Y el contador de bajas vale 1

  Escenario: Un disparo que sale por arriba permite volver a disparar
    Dado que no hay enemigos en la trayectoria de tiro
    Cuando pulso espacio
    Y transcurren 80 ciclos
    Entonces el proyectil desaparece sin sumar bajas
    Cuando vuelvo a pulsar espacio
    Entonces hay un proyectil nuevo visible

  Escenario: No se puede disparar después de perder
    Dado una bomba alienígena descendiendo hacia la nave
    Cuando transcurren 8 ciclos
    Y pulso espacio
    Entonces no hay ningún disparo activo
