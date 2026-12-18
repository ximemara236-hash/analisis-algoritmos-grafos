import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * ALGORITMO N.º 33 — BÚSQUEDA EN ANCHURA (BFS)
 *
 * Problema: Plan de evacuación ante lluvias intensas (Fenómeno El Niño costero) en un
 * barrio de Piura. El mapa es una cuadrícula de cuadras:
 *   '.' calle transitable      '#' manzana (no se puede atravesar)
 *   '~' calle inundada         'R' refugio temporal (colegio, coliseo)
 *   'A'..'Z' (excepto R) vivienda de una familia que debe evacuar
 *
 * Se pide: (1) para CADA familia, el refugio más cercano y la ruta con el menor número de
 * cuadras; (2) detectar qué familias quedaron AISLADAS por el agua (necesitan rescate en bote).
 *
 * Solución: BFS MULTIORIGEN. En lugar de lanzar un BFS por cada familia (costo k·(V+E)),
 * se meten TODOS los refugios en la cola con distancia 0 y se expande una sola vez:
 * cada celda queda etiquetada con la distancia a su refugio más próximo en O(V + E).
 * Como el grafo no tiene pesos (cada cuadra cuesta 1), BFS garantiza la ruta mínima.
 */
public class BfsEvacuacion {

    // 4 movimientos: arriba, abajo, izquierda, derecha (no se cruza en diagonal una manzana)
    private static final int[] DF = {-1, 1, 0, 0};
    private static final int[] DC = {0, 0, -1, 1};

    private static final String[] MAPA = {
        "R..#....~~.....B",
        ".#.#.##.~~.##.#.",
        ".#......~~H.#...",
        ".####.#.~~#.#.#.",
        "A...#.#..G.~..#.",
        "##..#.####.~#.#R",
        "...#.....#.~#...",
        ".#.#.###.#.~###.",
        ".#...#C#...~..#D",
        ".###.#~#.#####..",
        "....R#E~.......F"
    };

    public static void main(String[] args) {
        int filas = MAPA.length, cols = MAPA[0].length();
        char[][] g = new char[filas][];
        for (int i = 0; i < filas; i++) g[i] = MAPA[i].toCharArray();

        System.out.println("==============================================================");
        System.out.println(" BFS MULTIORIGEN - Plan de evacuacion por lluvias (Piura)");
        System.out.println("==============================================================");
        System.out.println("Mapa del barrio  (R=refugio, #=manzana, ~=inundado, letras=familias)\n");
        imprimirMapa(g);

        int[][] dist = new int[filas][cols];
        int[][] padre = new int[filas][cols];      // celda anterior en el camino hacia el refugio
        int[][] refugioDe = new int[filas][cols];  // qué refugio "capturó" cada celda
        for (int[] fila : dist) java.util.Arrays.fill(fila, -1);

        // ---------- BFS multiorigen ----------
        long t0 = System.nanoTime();
        ArrayDeque<int[]> cola = new ArrayDeque<>();
        int numRefugio = 0;
        List<int[]> refugios = new ArrayList<>();
        for (int i = 0; i < filas; i++)
            for (int j = 0; j < cols; j++)
                if (g[i][j] == 'R') {
                    dist[i][j] = 0;
                    padre[i][j] = -1;
                    refugioDe[i][j] = numRefugio++;
                    refugios.add(new int[]{i, j});
                    cola.add(new int[]{i, j});
                }

        int verticesVisitados = 0, aristasRevisadas = 0, nivelActual = 0;
        System.out.println("\nExpansion por niveles (cada nivel = 1 cuadra mas lejos):");
        StringBuilder nivelLog = new StringBuilder();
        int enNivel = 0;
        while (!cola.isEmpty()) {
            int[] u = cola.poll();                       // FIFO: primero en entrar, primero en salir
            verticesVisitados++;
            int f = u[0], c = u[1];
            if (dist[f][c] != nivelActual) {
                nivelLog.append(String.format("  Nivel %2d: %3d celdas%n", nivelActual, enNivel));
                nivelActual = dist[f][c];
                enNivel = 0;
            }
            enNivel++;
            for (int k = 0; k < 4; k++) {
                int nf = f + DF[k], nc = c + DC[k];
                if (nf < 0 || nc < 0 || nf >= filas || nc >= cols) continue;
                aristasRevisadas++;
                char t = g[nf][nc];
                if (t == '#' || t == '~') continue;      // no transitable
                if (dist[nf][nc] != -1) continue;        // ya descubierto (distancia ya es mínima)
                dist[nf][nc] = dist[f][c] + 1;
                padre[nf][nc] = f * cols + c;
                refugioDe[nf][nc] = refugioDe[f][c];
                cola.add(new int[]{nf, nc});
            }
        }
        nivelLog.append(String.format("  Nivel %2d: %3d celdas%n", nivelActual, enNivel));
        long t1 = System.nanoTime();
        System.out.print(nivelLog);

        System.out.println("\nMapa de distancias (cuadras hasta el refugio mas cercano):\n");
        imprimirDistancias(g, dist);

        // ---------- Rutas por familia ----------
        System.out.println("\nRUTAS DE EVACUACION");
        System.out.println("--------------------------------------------------------------");
        List<Character> aisladas = new ArrayList<>();
        for (int i = 0; i < filas; i++)
            for (int j = 0; j < cols; j++) {
                char ch = g[i][j];
                if (!Character.isLetter(ch) || ch == 'R') continue;
                if (dist[i][j] == -1) { aisladas.add(ch); continue; }
                List<int[]> ruta = reconstruir(i, j, padre, cols);
                int[] r = refugios.get(refugioDe[i][j]);
                StringBuilder sb = new StringBuilder();
                for (int[] p : ruta) sb.append("(").append(p[0]).append(",").append(p[1]).append(")");
                System.out.printf("Familia %c en (%d,%d) -> Refugio en (%d,%d) | %d cuadras%n",
                        ch, i, j, r[0], r[1], dist[i][j]);
                System.out.println("   Ruta: " + sb);
            }

        System.out.println("\nFAMILIAS AISLADAS (sin ruta por tierra, enviar bote de rescate):");
        if (aisladas.isEmpty()) System.out.println("   Ninguna");
        else for (char ch : aisladas) System.out.println("   Familia " + ch);

        // Dibuja la ruta de la familia mas lejana
        int maxF = -1, maxC = -1;
        for (int i = 0; i < filas; i++)
            for (int j = 0; j < cols; j++)
                if (Character.isLetter(g[i][j]) && g[i][j] != 'R' && dist[i][j] > 0
                        && (maxF == -1 || dist[i][j] > dist[maxF][maxC])) { maxF = i; maxC = j; }
        if (maxF != -1) {
            System.out.printf("%nRuta dibujada (*) de la familia mas lejana: %c%n%n", g[maxF][maxC]);
            char[][] copia = new char[filas][];
            for (int i = 0; i < filas; i++) copia[i] = g[i].clone();
            for (int[] p : reconstruir(maxF, maxC, padre, cols))
                if (copia[p[0]][p[1]] == '.') copia[p[0]][p[1]] = '*';
            imprimirMapa(copia);
        }

        int transitables = 0;
        for (char[] fila : g) for (char ch : fila) if (ch != '#' && ch != '~') transitables++;
        System.out.println("\nANALISIS DE COMPLEJIDAD");
        System.out.println("--------------------------------------------------------------");
        System.out.printf("Celdas transitables V = %d | Vertices procesados = %d%n", transitables, verticesVisitados);
        System.out.printf("Aristas revisadas E = %d (cota 4V = %d)%n", aristasRevisadas, 4 * transitables);
        System.out.println("Tiempo teorico: O(V + E)   Espacio: O(V)");
        System.out.printf("Tiempo medido: %.3f ms%n", (t1 - t0) / 1e6);
    }

    /** Sigue los punteros "padre" desde la vivienda hasta el refugio. */
    private static List<int[]> reconstruir(int f, int c, int[][] padre, int cols) {
        List<int[]> ruta = new ArrayList<>();
        int actual = f * cols + c;
        while (actual != -1) {
            int af = actual / cols, ac = actual % cols;
            ruta.add(new int[]{af, ac});
            actual = padre[af][ac];
        }
        return ruta;
    }

    private static void imprimirMapa(char[][] g) {
        System.out.print("    ");
        for (int j = 0; j < g[0].length; j++) System.out.printf("%3d", j);
        System.out.println();
        for (int i = 0; i < g.length; i++) {
            System.out.printf("%2d  ", i);
            for (char ch : g[i]) System.out.print("  " + ch);
            System.out.println();
        }
    }

    private static void imprimirDistancias(char[][] g, int[][] d) {
        System.out.print("    ");
        for (int j = 0; j < g[0].length; j++) System.out.printf("%3d", j);
        System.out.println();
        for (int i = 0; i < g.length; i++) {
            System.out.printf("%2d  ", i);
            for (int j = 0; j < g[i].length; j++) {
                char ch = g[i][j];
                if (ch == '#' || ch == '~') System.out.print("  " + ch);
                else if (d[i][j] == -1) System.out.print("  X");
                else System.out.printf("%3d", d[i][j]);
            }
            System.out.println();
        }
    }
}
