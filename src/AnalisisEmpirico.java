import java.util.Arrays;
import java.util.Random;

/**
 * ANÁLISIS EMPÍRICO de BFS, DFS, Dijkstra y A*.
 *
 * Complementa el análisis teórico (notación O) midiendo el tiempo real de cada algoritmo
 * cuando el grafo crece. Tres experimentos:
 *
 *  E1. Crecimiento: grillas n x n (hasta 2,25 millones de vértices) con 20 % de obstáculos.
 *      Se mide el tiempo y se normaliza por la cota teórica: si el cociente se mantiene
 *      constante, la cota O(...) describe bien al algoritmo. Además se ajusta la pendiente
 *      de log(tiempo) contra log(V): pendiente ~1 significa crecimiento lineal.
 *
 *  E2. Estructura de datos de Dijkstra: arreglo O(V^2) contra montículo binario
 *      O((V + E) log V), en grafos dispersos (E ~ 5V) y densos (E ~ V^2 / 2).
 *
 *  E3. Calidad de la heurística de A*: h = 0 (Dijkstra), h = Manhattan y Manhattan
 *      inflada por w. Se verifica la cota teórica de A* ponderado: costo <= w * C*.
 *
 * Metodología: semilla fija (42) para que los grafos sean reproducibles, 5 ejecuciones de
 * calentamiento de la JVM (compilación JIT) y mediana de 7 ejecuciones medidas.
 * Los tiempos dependen de la computadora; las proporciones y pendientes no deberían.
 */
public class AnalisisEmpirico {

    static final long SEMILLA = 42L;
    static final int CALENTAMIENTO = 5, REPETICIONES = 7;
    static final int DESPL = 22;                       // clave del montículo = prioridad * 2^22 + nodo
    static final long MASCARA = (1L << DESPL) - 1;

    public static void main(String[] args) {
        System.out.println("================================================================");
        System.out.println(" ANALISIS EMPIRICO - BFS, DFS, Dijkstra y A*");
        System.out.println("================================================================");
        System.out.printf("Java %s | %d nucleos | semilla %d | mediana de %d corridas (+%d de calentamiento)%n",
                System.getProperty("java.version"), Runtime.getRuntime().availableProcessors(),
                SEMILLA, REPETICIONES, CALENTAMIENTO);
        experimentoCrecimiento();
        experimentoEstructuraDijkstra();
        experimentoHeuristica();
    }

    // =====================================================================================
    // E1. Crecimiento del tiempo con el tamaño del grafo
    // =====================================================================================
    static void experimentoCrecimiento() {
        System.out.println();
        System.out.println("E1. CRECIMIENTO: grillas n x n, 4 vecinos, 20% obstaculos, costos 1..9");
        System.out.println("    tiempo en ms (mediana) | normalizado = ns por unidad de la cota teorica");
        System.out.println("----------------------------------------------------------------------------------------------------");
        System.out.printf("%6s %10s %10s | %8s %8s %10s %8s | %7s %7s %7s%n",
                "n", "V", "E", "BFS", "DFS", "Dijkstra", "A*", "BFS/", "DFS/", "Dij/");
        System.out.printf("%6s %10s %10s | %8s %8s %10s %8s | %7s %7s %7s%n",
                "", "", "", "ms", "ms", "ms", "ms", "(V+E)", "(V+E)", "(V+E)lgV");
        System.out.println("----------------------------------------------------------------------------------------------------");
        int[] tamanos = {250, 500, 750, 1000, 1250, 1500};
        double[] lgV = new double[tamanos.length];
        double[][] lgT = new double[4][tamanos.length];
        for (int k = 0; k < tamanos.length; k++) {
            Grilla g = new Grilla(tamanos[k], SEMILLA);
            int meta = g.n * g.n - 1;
            double tBfs = medir(() -> bfs(g));
            double tDfs = medir(() -> dfs(g));
            double tDij = medir(() -> dijkstraGrilla(g, -1, 0.0)[0]);
            double tAst = medir(() -> dijkstraGrilla(g, meta, 1.0)[0]);
            double ve = g.V + g.E, lg = Math.log(g.V) / Math.log(2);
            System.out.printf("%6d %10d %10d | %8.1f %8.1f %10.1f %8.1f | %7.2f %7.2f %7.2f%n",
                    g.n, g.V, g.E, tBfs, tDfs, tDij, tAst,
                    tBfs * 1e6 / ve, tDfs * 1e6 / ve, tDij * 1e6 / (ve * lg));
            lgV[k] = Math.log(g.V);
            lgT[0][k] = Math.log(tBfs); lgT[1][k] = Math.log(tDfs);
            lgT[2][k] = Math.log(tDij); lgT[3][k] = Math.log(tAst);
        }
        System.out.println("----------------------------------------------------------------------------------------------------");
        String[] nombres = {"BFS", "DFS", "Dijkstra", "A*"};
        System.out.print("Pendiente log(tiempo) vs log(V):");
        for (int a = 0; a < 4; a++) System.out.printf("  %s = %.2f", nombres[a], pendiente(lgV, lgT[a]));
        System.out.println();
        System.out.println("  (1.00 = lineal; un factor log V agregaria ~0.07 en este rango de tamanos)");
        Grilla gm = new Grilla(1000, SEMILLA);
        dijkstraGrilla(gm, -1, 0.0);
        System.out.printf("Monticulo de Dijkstra en la grilla 1000 x 1000: maximo %d entradas para V = %d (raiz de V = %d)%n",
                maxMonticulo, gm.V, (int) Math.sqrt(gm.V));
        System.out.println("  El monticulo solo guarda la frontera, que en una grilla crece como el perimetro (~ raiz de V):");
        System.out.println("  cada operacion cuesta log(frontera), no log V.");
    }

    // =====================================================================================
    // E2. Dijkstra con arreglo vs. con montículo binario
    // =====================================================================================
    static void experimentoEstructuraDijkstra() {
        System.out.println();
        System.out.println("E2. ESTRUCTURA DE DATOS EN DIJKSTRA: arreglo O(V^2 + E) vs monticulo O((V + E) log V)");
        System.out.println("-------------------------------------------------------------------------------");
        System.out.printf("%-9s %7s %10s | %12s %12s | %10s%n", "Grafo", "V", "E", "Arreglo ms", "Monticulo ms", "Gana");
        System.out.println("-------------------------------------------------------------------------------");
        for (int v : new int[]{1000, 2000, 4000, 8000, 16000}) filaE2("disperso", GrafoCSR.disperso(v, SEMILLA));
        for (int v : new int[]{500, 1000, 2000, 3000}) filaE2("denso", GrafoCSR.denso(v, SEMILLA));
        System.out.println("-------------------------------------------------------------------------------");
        System.out.println("  Disperso: cada vertice tiene 5 aristas. Denso: cada par dirigido existe con prob. 0.5.");
    }

    static void filaE2(String tipo, GrafoCSR g) {
        long[] check = new long[2];
        double tArr = medir(() -> check[0] = dijkstraArreglo(g));
        double tHeap = medir(() -> check[1] = dijkstraMonticulo(g));
        if (check[0] != check[1]) throw new IllegalStateException("Las dos versiones no coinciden");
        double r = tArr / tHeap;
        String gana = r >= 1 ? String.format("mont. x%.1f", r) : String.format("arreg. x%.1f", 1 / r);
        System.out.printf("%-9s %7d %10d | %12.1f %12.1f | %10s%n", tipo, g.V, g.E, tArr, tHeap, gana);
    }

    // =====================================================================================
    // E3. Efecto de la heurística en A*
    // =====================================================================================
    static void experimentoHeuristica() {
        System.out.println();
        Grilla g = new Grilla(1000, SEMILLA);
        int meta = g.n * g.n - 1;
        System.out.printf("E3. HEURISTICA DE A*: grilla 1000 x 1000 (V = %d), de (0,0) a (999,999)%n", g.V);
        System.out.println("    f = g + w*h, con h = distancia Manhattan (admisible: el costo minimo por celda es 1)");
        System.out.println("-----------------------------------------------------------------------------------------");
        System.out.printf("%-22s %10s %9s %9s %10s %12s %8s%n",
                "Variante", "Expandidos", "% de V", "Costo", "Costo/C*", "Cota w*C*", "ms");
        System.out.println("-----------------------------------------------------------------------------------------");
        double[] pesos = {0.0, 1.0, 1.5, 2.0, 3.0, 5.0};
        long cOpt = -1;
        for (double w : pesos) {
            long[] r = dijkstraGrilla(g, meta, w);
            double t = medir(() -> dijkstraGrilla(g, meta, w)[0]);
            if (w == 0.0) cOpt = r[1];
            String nombre = w == 0.0 ? "Dijkstra (w = 0)" : w == 1.0 ? "A* (w = 1)" : String.format("A* ponderado w = %.1f", w);
            String cota = w <= 1.0 ? "optimo" : (r[1] <= w * cOpt ? "cumple" : "NO cumple");
            System.out.printf("%-22s %10d %8.1f%% %9d %10.3f %12s %8.1f%n",
                    nombre, r[0], 100.0 * r[0] / g.V, r[1], (double) r[1] / cOpt, cota, t);
        }
        System.out.println("-----------------------------------------------------------------------------------------");
    }

    // =====================================================================================
    // Algoritmos (versiones sin objetos por vértice, para medir el algoritmo y no al recolector)
    // =====================================================================================

    /** BFS desde la esquina (0,0). Devuelve las aristas revisadas. */
    static long bfs(Grilla g) {
        int tot = g.n * g.n;
        int[] dist = new int[tot];
        Arrays.fill(dist, -1);
        int[] cola = new int[tot];
        int ini = 0, fin = 0;
        cola[fin++] = 0; dist[0] = 0;
        int[] vec = new int[4];
        long aristas = 0;
        while (ini < fin) {
            int u = cola[ini++];
            int k = g.vecinos(u, vec);
            for (int i = 0; i < k; i++) {
                int v = vec[i];
                aristas++;
                if (dist[v] < 0) { dist[v] = dist[u] + 1; cola[fin++] = v; }
            }
        }
        return aristas;
    }

    /** DFS iterativo (pila explícita: la recursión desbordaría con millones de vértices). */
    static long dfs(Grilla g) {
        int tot = g.n * g.n;
        byte[] color = new byte[tot];            // 0 blanco, 1 gris, 2 negro
        int[] pila = new int[tot];
        byte[] siguiente = new byte[tot];        // próximo vecino a probar de cada nodo de la pila
        int[] vec = new int[4];
        int tope = 0;
        long aristas = 0;
        pila[tope++] = 0; color[0] = 1;
        while (tope > 0) {
            int u = pila[tope - 1];
            int k = g.vecinos(u, vec);
            if (siguiente[u] < k) {
                int v = vec[siguiente[u]++];
                aristas++;
                if (color[v] == 0) { color[v] = 1; pila[tope++] = v; }
            } else {
                color[u] = 2; tope--;
            }
        }
        return aristas;
    }

    /**
     * Dijkstra / A* sobre la grilla, con montículo binario de primitivos y borrado perezoso.
     * meta = -1 calcula todas las distancias (Dijkstra completo).
     * peso = 0 es Dijkstra; peso = 1 es A*; peso > 1 es A* ponderado (sin reabrir nodos).
     * Devuelve {nodos expandidos, costo hasta la meta}.
     */
    static long[] dijkstraGrilla(Grilla g, int meta, double peso) {
        int tot = g.n * g.n;
        int[] dist = new int[tot];
        Arrays.fill(dist, Integer.MAX_VALUE);
        boolean[] cerrado = new boolean[tot];
        Monticulo pq = new Monticulo(1024);
        int[] vec = new int[4];
        int mf = meta < 0 ? 0 : meta / g.n, mc = meta < 0 ? 0 : meta % g.n;
        dist[0] = 0;
        pq.push(clave(0, 0));
        long expandidos = 0;
        while (pq.n > 0) {
            int u = (int) (pq.pop() & MASCARA);
            if (cerrado[u]) continue;               // entrada obsoleta
            cerrado[u] = true;
            expandidos++;
            if (u == meta) break;
            int k = g.vecinos(u, vec);
            for (int i = 0; i < k; i++) {
                int v = vec[i];
                if (cerrado[v]) continue;
                int nd = dist[u] + g.costo[v];
                if (nd < dist[v]) {
                    dist[v] = nd;
                    long h = 0;
                    if (peso > 0) h = (long) (peso * (Math.abs(v / g.n - mf) + Math.abs(v % g.n - mc)));
                    pq.push(clave(nd + h, v));
                }
            }
        }
        maxMonticulo = pq.max;
        return new long[]{expandidos, meta < 0 ? 0 : dist[meta]};
    }

    /** Dijkstra con arreglo: busca el mínimo recorriendo los V vértices. O(V^2 + E). */
    static long dijkstraArreglo(GrafoCSR g) {
        long[] dist = new long[g.V];
        Arrays.fill(dist, Long.MAX_VALUE);
        boolean[] fijado = new boolean[g.V];
        dist[0] = 0;
        for (int it = 0; it < g.V; it++) {
            int u = -1;
            long best = Long.MAX_VALUE;
            for (int x = 0; x < g.V; x++) if (!fijado[x] && dist[x] < best) { best = dist[x]; u = x; }
            if (u < 0) break;
            fijado[u] = true;
            for (int e = g.ini[u]; e < g.ini[u + 1]; e++) {
                int v = g.dst[e];
                long nd = best + g.w[e];
                if (nd < dist[v]) dist[v] = nd;
            }
        }
        return suma(dist);
    }

    /** Dijkstra con montículo binario y borrado perezoso. O((V + E) log V). */
    static long dijkstraMonticulo(GrafoCSR g) {
        long[] dist = new long[g.V];
        Arrays.fill(dist, Long.MAX_VALUE);
        boolean[] fijado = new boolean[g.V];
        Monticulo pq = new Monticulo(1024);
        dist[0] = 0;
        pq.push(clave(0, 0));
        while (pq.n > 0) {
            int u = (int) (pq.pop() & MASCARA);
            if (fijado[u]) continue;
            fijado[u] = true;
            for (int e = g.ini[u]; e < g.ini[u + 1]; e++) {
                int v = g.dst[e];
                long nd = dist[u] + g.w[e];
                if (nd < dist[v]) { dist[v] = nd; pq.push(clave(nd, v)); }
            }
        }
        return suma(dist);
    }

    // =====================================================================================
    // Estructuras de apoyo
    // =====================================================================================

    /** Grilla n x n: celda libre con 80 % de probabilidad; costo 1 (70 %) o 2..9 (30 %). */
    static final class Grilla {
        final int n;
        final boolean[] libre;
        final int[] costo;
        final int V;
        final long E;

        Grilla(int n, long semilla) {
            this.n = n;
            int tot = n * n;
            libre = new boolean[tot];
            costo = new int[tot];
            Random r = new Random(semilla);
            for (int i = 0; i < tot; i++) {
                libre[i] = r.nextDouble() >= 0.20;
                costo[i] = r.nextDouble() < 0.70 ? 1 : 2 + r.nextInt(8);
            }
            libre[0] = true;
            libre[tot - 1] = true;
            int v = 0;
            long e = 0;
            int[] vec = new int[4];
            for (int i = 0; i < tot; i++) if (libre[i]) { v++; e += vecinos(i, vec); }
            V = v;
            E = e;
        }

        /** Escribe en vec los vecinos libres de u (arriba, abajo, izquierda, derecha). */
        int vecinos(int u, int[] vec) {
            int k = 0, c = u % n;
            if (u >= n && libre[u - n]) vec[k++] = u - n;
            if (u < n * n - n && libre[u + n]) vec[k++] = u + n;
            if (c > 0 && libre[u - 1]) vec[k++] = u - 1;
            if (c < n - 1 && libre[u + 1]) vec[k++] = u + 1;
            return k;
        }
    }

    /** Grafo dirigido en formato CSR (listas de adyacencia compactas). */
    static final class GrafoCSR {
        final int V, E;
        final int[] ini, dst, w;

        GrafoCSR(int V, int[] ini, int[] dst, int[] w) {
            this.V = V; this.E = dst.length; this.ini = ini; this.dst = dst; this.w = w;
        }

        /** 4 aristas aleatorias por vértice + un ciclo i -> i+1 que garantiza alcanzar a todos. */
        static GrafoCSR disperso(int V, long semilla) {
            Random r = new Random(semilla);
            int[] ini = new int[V + 1], dst = new int[5 * V], w = new int[5 * V];
            int e = 0;
            for (int u = 0; u < V; u++) {
                ini[u] = e;
                dst[e] = (u + 1) % V; w[e++] = 1 + r.nextInt(100);
                for (int k = 0; k < 4; k++) { dst[e] = r.nextInt(V); w[e++] = 1 + r.nextInt(100); }
            }
            ini[V] = e;
            return new GrafoCSR(V, ini, dst, w);
        }

        /** Cada par dirigido (u, v) existe con probabilidad 0.5. */
        static GrafoCSR denso(int V, long semilla) {
            int[] ini = new int[V + 1];
            int total = 0;
            for (int u = 0; u < V; u++) {               // primera pasada: contar
                Random r = new Random(semilla * 31 + u);
                ini[u] = total;
                for (int v = 0; v < V; v++) if (v != u && r.nextBoolean()) { r.nextInt(100); total++; }
            }
            ini[V] = total;
            int[] dst = new int[total], w = new int[total];
            int e = 0;
            for (int u = 0; u < V; u++) {               // segunda pasada: llenar (misma secuencia)
                Random r = new Random(semilla * 31 + u);
                for (int v = 0; v < V; v++) if (v != u && r.nextBoolean()) { dst[e] = v; w[e++] = 1 + r.nextInt(100); }
            }
            return new GrafoCSR(V, ini, dst, w);
        }
    }

    /** Montículo binario mínimo de enteros long (sin objetos por elemento). */
    static final class Monticulo {
        long[] a;
        int n, max;

        Monticulo(int cap) { a = new long[cap]; }

        void push(long x) {
            if (n == a.length) a = Arrays.copyOf(a, n * 2);
            int i = n++;
            if (n > max) max = n;
            while (i > 0) {
                int p = (i - 1) >> 1;
                if (a[p] <= x) break;
                a[i] = a[p];
                i = p;
            }
            a[i] = x;
        }

        long pop() {
            long top = a[0];
            long x = a[--n];
            int i = 0;
            while (true) {
                int l = 2 * i + 1;
                if (l >= n) break;
                int r = l + 1;
                int m = (r < n && a[r] < a[l]) ? r : l;
                if (a[m] >= x) break;
                a[i] = a[m];
                i = m;
            }
            if (n > 0) a[i] = x;
            return top;
        }
    }

    // =====================================================================================
    // Utilidades de medición
    // =====================================================================================

    interface Tarea { long correr(); }

    static int maxMonticulo;                         // tamaño máximo alcanzado por el último montículo
    static long sumidero;                            // evita que la JVM elimine el trabajo "inútil"

    /** Mediana del tiempo (ms) de REPETICIONES corridas, después de CALENTAMIENTO corridas. */
    static double medir(Tarea t) {
        for (int i = 0; i < CALENTAMIENTO; i++) sumidero += t.correr();
        double[] ms = new double[REPETICIONES];
        for (int i = 0; i < REPETICIONES; i++) {
            long t0 = System.nanoTime();
            sumidero += t.correr();
            ms[i] = (System.nanoTime() - t0) / 1e6;
        }
        Arrays.sort(ms);
        return ms[REPETICIONES / 2];
    }

    static long clave(long prioridad, int nodo) { return (prioridad << DESPL) | nodo; }

    static long suma(long[] d) {
        long s = 0;
        for (long x : d) if (x != Long.MAX_VALUE) s += x;
        return s;
    }

    /** Pendiente de la recta de mínimos cuadrados y = a + b x. */
    static double pendiente(double[] x, double[] y) {
        int n = x.length;
        double mx = 0, my = 0;
        for (int i = 0; i < n; i++) { mx += x[i]; my += y[i]; }
        mx /= n; my /= n;
        double num = 0, den = 0;
        for (int i = 0; i < n; i++) { num += (x[i] - mx) * (y[i] - my); den += (x[i] - mx) * (x[i] - mx); }
        return num / den;
    }
}
