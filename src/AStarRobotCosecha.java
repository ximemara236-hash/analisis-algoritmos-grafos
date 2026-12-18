import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * ALGORITMO N.º 40 — ALGORITMO A* (A-STAR)
 *
 * Problema: Un robot autónomo recoge jabas de mango en un fundo del valle de San Lorenzo
 * (Piura) y debe llevarlas al centro de acopio. El terreno no cuesta lo mismo en todas partes:
 *   '.' sendero afirmado  -> costo 1        'm' tierra suelta    -> costo 3
 *   'a' acequia / barro   -> costo 6        'T' árbol de mango   -> obstáculo
 *   '#' caseta / almacén  -> obstáculo      'S' robot (inicio)    'E' centro de acopio (meta)
 * El robot se mueve en 8 direcciones (diagonal cuesta x1.414) y no puede "cortar esquinas"
 * entre dos obstáculos.
 *
 * Solución: A* minimiza f(n) = g(n) + h(n), con g = costo real acumulado y h = DISTANCIA
 * OCTIL hasta la meta multiplicada por el costo mínimo del terreno (1). Esa h nunca
 * sobreestima (es ADMISIBLE) y cumple la desigualdad triangular (es CONSISTENTE), por lo
 * que A* devuelve la ruta de costo ÓPTIMO expandiendo menos nodos que Dijkstra.
 *
 * Para la investigación se comparan tres variantes sobre el mismo mapa:
 *   1) Dijkstra (A* con h = 0)        2) A* (h octil)        3) A* ponderado (f = g + 3h)
 */
public class AStarRobotCosecha {

    private static final String[] FUNDO = {
        "S......T....T....T...",
        ".TT..T...T....T......",
        "..mmmmmmmmmmmmmmm.T..",
        "T.mmmmmmmmmmmmmmm....",
        "..mmmmmmmmmmmmmmm..T.",
        ".Tmmmmaaaaaammmmm....",
        "..mmmmaa##aammmmm.T..",
        "T.mmmmaa##aammmmm....",
        "..mmmmmmmmmmmmmmm..T.",
        ".TmmmmmmmmmmmmmmmT...",
        "..mmmmmmmmmmmmmmm....",
        "...T....T....T.....TE"
    };

    private static final int[] DF = {-1, 1, 0, 0, -1, -1, 1, 1};
    private static final int[] DC = {0, 0, -1, 1, -1, 1, -1, 1};
    private static final double RAIZ2 = Math.sqrt(2);

    static class Resultado {
        double costo; int expandidos; List<int[]> ruta; char[][] marcas; double ms;
    }

    public static void main(String[] args) {
        int filas = FUNDO.length, cols = FUNDO[0].length();
        char[][] g = new char[filas][];
        int[] ini = null, meta = null;
        for (int i = 0; i < filas; i++) {
            g[i] = FUNDO[i].toCharArray();
            for (int j = 0; j < cols; j++) {
                if (g[i][j] == 'S') ini = new int[]{i, j};
                if (g[i][j] == 'E') meta = new int[]{i, j};
            }
        }

        System.out.println("==============================================================");
        System.out.println(" A* - Robot de cosecha de mango en un fundo de Piura");
        System.out.println("==============================================================");
        System.out.println("Terreno: .=sendero(1) m=tierra(3) a=acequia(6) T=arbol #=caseta");
        imprimir(g);

        Resultado dij = buscar(g, ini, meta, 0.0);
        Resultado ast = buscar(g, ini, meta, 1.0);
        Resultado pon = buscar(g, ini, meta, 3.0);

        System.out.println("\nRUTA OPTIMA ENCONTRADA POR A*  (* = ruta, o = nodos expandidos)");
        imprimir(ast.marcas);
        System.out.print("Ruta: ");
        StringBuilder sb = new StringBuilder();
        for (int[] p : ast.ruta) sb.append("(").append(p[0]).append(",").append(p[1]).append(")");
        System.out.println(sb);

        System.out.println("\nNodos expandidos por Dijkstra (h = 0), para comparar:");
        imprimir(dij.marcas);

        System.out.println("\nCOMPARACION DE VARIANTES");
        System.out.println("--------------------------------------------------------------");
        System.out.printf("  %-26s %-10s %-11s %-9s %s%n", "Variante", "Costo", "Expandidos", "Pasos", "Tiempo");
        fila("Dijkstra (h = 0)", dij);
        fila("A* (h = octil)", ast);
        fila("A* ponderado (w = 3)", pon);
        System.out.printf("%nA* expandio %.1f%% menos nodos que Dijkstra y obtuvo el MISMO costo optimo.%n",
                100.0 * (dij.expandidos - ast.expandidos) / dij.expandidos);
        if (pon.costo > ast.costo + 1e-9)
            System.out.printf("A* ponderado fue mas rapido pero su ruta cuesta %.2f (%.1f%% peor): pierde optimalidad.%n",
                    pon.costo, 100 * (pon.costo - ast.costo) / ast.costo);
        else
            System.out.println("A* ponderado encontro aqui el mismo costo, pero en general no garantiza el optimo.");

        System.out.println("\nANALISIS DE COMPLEJIDAD");
        System.out.println("--------------------------------------------------------------");
        System.out.println("Peor caso (h poco informativa): O((V + E) log V), igual que Dijkstra.");
        System.out.println("Con h admisible y consistente: ruta optima y cada nodo se expande a lo sumo una vez.");
        System.out.println("Cuanto mas cerca esta h del costo real, menos nodos se expanden.");
        System.out.println("Espacio: O(V) (listas abierta y cerrada).");
    }

    private static void fila(String nombre, Resultado r) {
        System.out.printf("  %-26s %-10.2f %-11d %-9d %.3f ms%n", nombre, r.costo, r.expandidos, r.ruta.size() - 1, r.ms);
    }

    /** Distancia octil: movimientos rectos y diagonales con costo mínimo de terreno = 1. */
    private static double heuristica(int f, int c, int[] meta) {
        int dx = Math.abs(f - meta[0]), dy = Math.abs(c - meta[1]);
        return (dx + dy) + (RAIZ2 - 2) * Math.min(dx, dy);
    }

    private static int costoTerreno(char t) {
        switch (t) {
            case 'm': return 3;
            case 'a': return 6;
            case 'T': case '#': return -1;
            default: return 1; // '.', 'S', 'E'
        }
    }

    /** peso = 0 -> Dijkstra, 1 -> A*, >1 -> A* ponderado. */
    private static Resultado buscar(char[][] g, int[] ini, int[] meta, double peso) {
        long t0 = System.nanoTime();
        int filas = g.length, cols = g[0].length;
        double[][] gCosto = new double[filas][cols];
        int[][] padre = new int[filas][cols];
        boolean[][] cerrado = new boolean[filas][cols];
        for (double[] fila : gCosto) Arrays.fill(fila, Double.POSITIVE_INFINITY);
        for (int[] fila : padre) Arrays.fill(fila, -1);

        // Lista ABIERTA: {f, g, fila, col}; desempata por mayor g (más cerca de la meta)
        PriorityQueue<double[]> abierta = new PriorityQueue<>((a, b) ->
                a[0] != b[0] ? Double.compare(a[0], b[0]) : Double.compare(b[1], a[1]));
        gCosto[ini[0]][ini[1]] = 0;
        abierta.add(new double[]{peso * heuristica(ini[0], ini[1], meta), 0, ini[0], ini[1]});
        int expandidos = 0;

        while (!abierta.isEmpty()) {
            double[] n = abierta.poll();
            int f = (int) n[2], c = (int) n[3];
            if (cerrado[f][c]) continue;
            cerrado[f][c] = true;          // pasa a la lista CERRADA
            expandidos++;
            if (f == meta[0] && c == meta[1]) break;

            for (int k = 0; k < 8; k++) {
                int nf = f + DF[k], nc = c + DC[k];
                if (nf < 0 || nc < 0 || nf >= filas || nc >= cols) continue;
                int costo = costoTerreno(g[nf][nc]);
                if (costo < 0 || cerrado[nf][nc]) continue;
                boolean diagonal = k >= 4;
                // No cortar esquinas: en diagonal, ambas celdas ortogonales deben ser transitables
                if (diagonal && (costoTerreno(g[f][nc]) < 0 || costoTerreno(g[nf][c]) < 0)) continue;
                double paso = diagonal ? costo * RAIZ2 : costo;
                double nuevoG = gCosto[f][c] + paso;
                if (nuevoG < gCosto[nf][nc] - 1e-12) {
                    gCosto[nf][nc] = nuevoG;
                    padre[nf][nc] = f * cols + c;
                    abierta.add(new double[]{nuevoG + peso * heuristica(nf, nc, meta), nuevoG, nf, nc});
                }
            }
        }

        Resultado r = new Resultado();
        r.ms = (System.nanoTime() - t0) / 1e6;
        r.costo = gCosto[meta[0]][meta[1]];
        r.expandidos = expandidos;
        r.ruta = new ArrayList<>();
        for (int x = meta[0] * cols + meta[1]; x != -1; x = padre[x / cols][x % cols])
            r.ruta.add(0, new int[]{x / cols, x % cols});
        r.marcas = new char[filas][];
        for (int i = 0; i < filas; i++) {
            r.marcas[i] = g[i].clone();
            for (int j = 0; j < cols; j++)
                if (cerrado[i][j] && g[i][j] != 'S' && g[i][j] != 'E') r.marcas[i][j] = 'o';
        }
        for (int[] p : r.ruta)
            if (g[p[0]][p[1]] != 'S' && g[p[0]][p[1]] != 'E') r.marcas[p[0]][p[1]] = '*';
        return r;
    }

    private static void imprimir(char[][] g) {
        System.out.print("    ");
        for (int j = 0; j < g[0].length; j++) System.out.printf("%3d", j);
        System.out.println();
        for (int i = 0; i < g.length; i++) {
            System.out.printf("%2d  ", i);
            for (char ch : g[i]) System.out.print("  " + ch);
            System.out.println();
        }
    }
}
