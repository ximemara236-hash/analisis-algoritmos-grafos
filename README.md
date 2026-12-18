# Algoritmos de grafos: BFS, DFS, Dijkstra y A*

![Java 21](https://img.shields.io/badge/Java-21-orange) ![Sin dependencias](https://img.shields.io/badge/dependencias-ninguna-brightgreen) ![UNP](https://img.shields.io/badge/UNP-2026--2-blue)

Cuatro problemas reales resueltos con cuatro algoritmos de grafos, implementados en Java sin librerías externas.

| Campo | Detalle |
|---|---|
| Universidad | Universidad Nacional de Piura |
| Facultad / Escuela | Ingeniería Industrial, Ingeniería Informática |
| Curso | Análisis de Algoritmos (SI3337), semestre 2026-2 |
| Alumna | Madrid Ramos, Ximena Anthonella |
| Docente | Walter Paiva Ayala |

## Contenido

| N.º | Algoritmo | Problema | Código | Tiempo |
|---|---|---|---|---|
| 33 | BFS | Rutas de evacuación por lluvias en un barrio de Piura | [BfsEvacuacion.java](src/BfsEvacuacion.java) | O(V + E) |
| 34 | DFS | Deadlocks en la matrícula en línea | [DfsDeadlock.java](src/DfsDeadlock.java) | O(V + E) |
| 18 | Dijkstra | Tabla de enrutamiento OSPF del campus | [DijkstraRedCampus.java](src/DijkstraRedCampus.java) | O((V + E) log V) |
| 40 | A* | Ruta de un robot de cosecha de mango | [AStarRobotCosecha.java](src/AStarRobotCosecha.java) | O((V + E) log V) en el peor caso |

Los cuatro comparten el mismo esquema de exploración. Lo que cambia es la frontera: cola FIFO en BFS, pila LIFO en DFS, montículo por g(n) en Dijkstra y montículo por g(n) + h(n) en A*.

## Cómo ejecutar

Requisito: JDK 21.

~~~bash
git clone https://github.com/ximemara236-hash/analisis-algoritmos-grafos.git
cd analisis-algoritmos-grafos
javac -encoding UTF-8 -d out src/*.java
java -cp out Main
~~~

[Main.java](src/Main.java) muestra un menú para elegir el ejemplo o el análisis empírico. Cada clase también tiene su propio main(). En Visual Studio Code o NetBeans basta con abrir el proyecto y ejecutar Main.java.

## Estructura

~~~text
analisis-algoritmos-grafos/
├── src/
│   ├── Main.java
│   ├── BfsEvacuacion.java
│   ├── DfsDeadlock.java
│   ├── DijkstraRedCampus.java
│   ├── AStarRobotCosecha.java
│   └── AnalisisEmpirico.java
├── salidas/      salida de cada programa (.txt)
├── docs/         informe final (Word) y presentación (PPTX)
├── .gitignore
└── README.md
~~~

## Resultados

### BFS: evacuación por lluvias

Los tres refugios entran juntos a la cola (BFS multiorigen), así que un solo recorrido sirve para las ocho familias.

| Familia | Refugio más cercano | Cuadras |
|---|---|---|
| G | (0,0) | 13 |
| H | (5,15) | 12 |
| B | (5,15) | 5 |
| F | (5,15) | 5 |
| A | (0,0) | 4 |
| D | (5,15) | 3 |
| C, E | Aisladas por el agua | Enviar bote |

### DFS: deadlocks en la matrícula

Cada transacción es un vértice y Ti → Tj significa que Ti espera un recurso bloqueado por Tj. Un ciclo es un deadlock.

~~~mermaid
graph LR
  T1 --> T2 --> T3 --> T1
  T4 --> T3
  T7 --> T4
  T8 --> T7
  T5 --> T6 --> T5
~~~

| Ronda | Ciclo encontrado | Víctima (la más joven) |
|---|---|---|
| 1 | T1 → T2 → T3 → T1 | T3 |
| 2 | T5 → T6 → T5 | T6 |
| 3 | Ninguno | Ninguna |

Orden seguro de COMMIT: T2, T1, T4, T5, T7, T8.

### Dijkstra: enrutamiento OSPF del campus

Costo desde el router central, antes y después de cortarse la fibra DataCenter–Residencia.

| Destino | Costo | Costo tras la falla |
|---|---|---|
| DataCenter | 1 | 1 |
| Lab. Informática | 2 | 2 |
| Residencia | 2 | **31** |
| Admisión | 3 | **30** |
| Fac. Ing. Industrial | 10 | 10 |
| Biblioteca | 10 | 10 |
| Fac. Medicina | 12 | 12 |
| Fac. Economía | 13 | **20** |
| Fac. Agronomía | 13 | **40** |

A Economía conviene ir por cuatro saltos de 10 Gbps (costo 13) y no por dos de 1 Gbps (costo 20).

### A*: robot de cosecha

| Variante | Costo de la ruta | Nodos expandidos | ¿Óptima? |
|---|---|---|---|
| Dijkstra (h = 0) | 32,07 | 188 | Sí |
| A* (h = distancia octil) | 32,07 | 76 | Sí |
| A* ponderado (g + 3h) | 49,04 | 26 | No |

A* llega al mismo óptimo que Dijkstra con 59,6 % menos nodos. Inflar la heurística reduce aún más el trabajo, pero la ruta sale 52,9 % más cara.

## Análisis empírico

[AnalisisEmpirico.java](src/AnalisisEmpirico.java) complementa la complejidad teórica con mediciones sobre grafos grandes:

1. **Crecimiento:** tiempo de los cuatro algoritmos en grillas de hasta 1500 × 1500 celdas.
2. **Estructura de datos en Dijkstra:** arreglo simple contra montículo binario, en grafos dispersos y densos.
3. **Heurística de A\*:** nodos expandidos y costo de la ruta con distintos pesos de h.

Se ejecuta con la opción 6 del menú. Los tiempos dependen de la computadora.

## Documentación

El informe completo, con pseudocódigo y análisis de complejidad, y la presentación están en [docs/](docs).

## Referencias principales

- Dijkstra, E. W. (1959). A note on two problems in connexion with graphs. *Numerische Mathematik*, 1, 269–271.
- Hart, P. E., Nilsson, N. J., & Raphael, B. (1968). A formal basis for the heuristic determination of minimum cost paths. *IEEE Transactions on Systems Science and Cybernetics*, 4(2), 100–107.
- Moore, E. F. (1959). The shortest path through a maze. *Proceedings of the International Symposium on the Theory of Switching*, 285–292.
- Tarjan, R. (1972). Depth-first search and linear graph algorithms. *SIAM Journal on Computing*, 1(2), 146–160.
- Cormen, T. H., Leiserson, C. E., Rivest, R. L., & Stein, C. (2022). *Introduction to algorithms* (4.ª ed.). MIT Press.
