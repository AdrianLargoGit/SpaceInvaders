# language: es
@aceptacion @bombas
Característica: Ser eliminado por una bomba alienígena
  Como jugador pierdo la partida cuando una bomba alcanza mi nave.

  Antecedentes:
    Dado que comienza una partida sin bombas nuevas

  Escenario: Una bomba impacta en la nave y termina la partida
    Dado una bomba alienígena descendiendo hacia la nave
    Cuando transcurren 8 ciclos
    Entonces la nave ha sido eliminada
    Y la partida termina con el mensaje "Game Over"
    Y la bomba que impactó queda destruida

  Escenario: Una bomba que pasa al lado no elimina la nave
    Dado una bomba alienígena descendiendo al lado de la nave
    Cuando transcurren 10 ciclos
    Entonces la nave sigue viva y la partida continúa

  Escenario: La nave no se mueve después de ser eliminada
    Dado una bomba alienígena descendiendo hacia la nave
    Cuando transcurren 8 ciclos
    Y intento moverme después de perder
    Entonces la nave permanece en la posición alcanzada
