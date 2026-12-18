import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * ALGORITMO N.º 18 — ALGORITMO DE DIJKSTRA
 *
 * Problema: Enrutamiento OSPF en la red de datos de un campus universitario. Cada router
 * (facultad, biblioteca, data center...) está unido a otros por enlaces de distinta
 * velocidad. OSPF asigna a cada enlace un COSTO = AnchoDeBandaReferencia / AnchoDeBanda
 * (aquí la referencia es 10 Gbps):  10 Gbps -> 1,  1 Gbps -> 10,  100 Mbps -> 100.
 *
 * Se pide: la TABLA DE ENRUTAMIENTO del router central: para cada destino, el costo mínimo
 * y el SIGUIENTE SALTO (next hop) por el que debe salir el paquete. Además, simular la caída
 * de un enlace de fibra y mostrar cómo se recalculan las rutas (reconvergencia OSPF).
 *
 * Solución: Dijkstra con cola de prioridad (montículo binario). Estrategia voraz: se extrae
 * siempre el router no fijado con menor costo acumulado y se RELAJAN sus enlaces.
 * Válido porque todos los costos son positivos. Complejidad O((V + E) log V).
 */
public class DijkstraRedCampus {

    static final String[] ROUTER = {
        "Core-Central", "DataCenter", "Fac-Ing-Industrial", "Biblioteca", "Lab-Informatica",
        "Fac-Economia", "Fac-Medicina", "Fac-Agronomia", "Admision", "Residencia"
    };

    /** Enlace: origen, destino, ancho de banda en Mbps. */
    static final int[][] ENLACES = {
        {0, 1, 10000}, // Core - DataCenter, fibra 10G
        {0, 2, 1000},  // Core - Ing. Industrial, 1G
        {0, 3, 1000},  // Core - Biblioteca, 1G
        {1, 4, 10000}, // DataCenter - Lab Informatica, 10G
        {2, 4, 1000},  // Ing. Industrial - Lab Informatica, 1G
        {3, 5, 100},   // Biblioteca - Economia, 100M
        {2, 5, 1000},  // Ing. Industrial - Economia, 1G
        {4, 6, 1000},  // Lab - Medicina, 1G
        {5, 6, 1000},  // Economia - Medicina, 1G
        {6, 7, 100},   // Medicina - Agronomia, 100M (radioenlace)
        {5, 8, 1000},  // Economia - Admision, 1G
        {8, 7, 1000},  // Admision - Agronomia, 1G
        {1, 9, 10000}, // DataCenter - Residencia, 10G
        {9, 8, 10000}, // Residencia - Admision, 10G
        {3, 9, 100}    // Biblioteca - Residencia, 100M
    };

    static final int REF_MBPS = 10000;

    static class Arista { final int destino, costo; Arista(int d, int c) { destino = d; costo = c; } }

    public static void main(String[] args) {
        System.out.println("==============================================================");
        System.out.println(" DIJKSTRA - Tabla de enrutamiento OSPF del campus");
        System.out.println("==============================================================");
        List<List<Arista>> g = construir(-1);
        System.out.println("Enlaces (costo OSPF = 10000 Mbps / ancho de banda):");
        for (int[] e : ENLACES)
            System.out.printf("  %-18s <-> %-18s %6s  costo %3d%n", ROUTER[e[0]], ROUTER[e[1]],
                    bw(e[2]), REF_MBPS / e[2]);

        System.out.println("\nTRAZA (orden en que Dijkstra fija cada router):");
        Resultado r = dijkstra(g, 0, true);
        imprimirTabla(r, 0);

        // ---- Simulación de falla: cae la fibra DataCenter - Residencia (índice 12) ----
        System.out.println("\n##############################################################");
        System.out.println(" FALLA: se corta la fibra " + ROUTER[1] + " <-> " + ROUTER[9]);
        System.out.println(" OSPF inunda el aviso (LSA) y cada router vuelve a ejecutar Dijkstra");
        System.out.println("##############################################################");
        List<List<Arista>> g2 = construir(12);
        Resultado r2 = dijkstra(g2, 0, false);
        imprimirTabla(r2, 0);

        System.out.println("\nRutas que cambiaron tras la falla:");
        for (int v = 0; v < ROUTER.length; v++)
            if (r.dist[v] != r2.dist[v])
                System.out.printf("  %-18s costo %3d -> %3d   nueva ruta: %s%n", ROUTER[v], r.dist[v], r2.dist[v],
                        ruta(r2.padre, v));

        int V = ROUTER.length, E = ENLACES.length;
        System.out.println("\nANALISIS DE COMPLEJIDAD");
        System.out.println("--------------------------------------------------------------");
        System.out.printf("V = %d routers, E = %d enlaces (%d aristas dirigidas)%n", V, E, 2 * E);
        System.out.printf("Extracciones del monticulo: %d | Relajaciones exitosas: %d%n", r.extracciones, r.relajaciones);
        System.out.println("Tiempo: O((V + E) log V) con cola de prioridad binaria");
        System.out.println("        O(V^2) con arreglo simple (mejor solo si el grafo es muy denso)");
        System.out.println("Espacio: O(V + E)");
    }

    static class Resultado {
        int[] dist, padre; int extracciones, relajaciones;
    }

    static Resultado dijkstra(List<List<Arista>> g, int origen, boolean traza) {
        int n = g.size();
        Resultado r = new Resultado();
        r.dist = new int[n];
        r.padre = new int[n];
        boolean[] fijado = new boolean[n];
        Arrays.fill(r.dist, Integer.MAX_VALUE);
        Arrays.fill(r.padre, -1);
        r.dist[origen] = 0;

        // Cola de prioridad de pares {costo, router}: siempre sale el de menor costo
        PriorityQueue<int[]> pq = new PriorityQueue<>((a, b) -> Integer.compare(a[0], b[0]));
        pq.add(new int[]{0, origen});
        int paso = 1;
        while (!pq.isEmpty()) {
            int[] actual = pq.poll();
            int u = actual[1];
            if (fijado[u]) continue;           // entrada obsoleta (lazy deletion)
            fijado[u] = true;
            r.extracciones++;
            StringBuilder relajadas = new StringBuilder();
            for (Arista a : g.get(u)) {
                int v = a.destino;
                if (fijado[v]) continue;
                int nuevo = r.dist[u] + a.costo;
                if (nuevo < r.dist[v]) {        // RELAJACIÓN
                    r.dist[v] = nuevo;
                    r.padre[v] = u;
                    pq.add(new int[]{nuevo, v});
                    r.relajaciones++;
                    relajadas.append(ROUTER[v]).append("=").append(nuevo).append(" ");
                }
            }
            if (traza)
                System.out.printf("  Paso %2d: fija %-18s (costo %3d) | relaja: %s%n", paso++, ROUTER[u], r.dist[u],
                        relajadas.length() == 0 ? "-" : relajadas.toString().trim());
        }
        return r;
    }

    static void imprimirTabla(Resultado r, int origen) {
        System.out.println("\nTABLA DE ENRUTAMIENTO de " + ROUTER[origen]);
        System.out.printf("  %-18s %-6s %-18s %s%n", "Destino", "Costo", "Siguiente salto", "Ruta completa");
        for (int v = 0; v < ROUTER.length; v++) {
            if (v == origen) continue;
            if (r.dist[v] == Integer.MAX_VALUE) {
                System.out.printf("  %-18s %-6s %-18s %s%n", ROUTER[v], "inf", "-", "INALCANZABLE");
                continue;
            }
            int salto = v;
            while (r.padre[salto] != origen) salto = r.padre[salto];
            System.out.printf("  %-18s %-6d %-18s %s%n", ROUTER[v], r.dist[v], ROUTER[salto], ruta(r.padre, v));
        }
    }

    static String ruta(int[] padre, int v) {
        List<String> camino = new ArrayList<>();
        for (int x = v; x != -1; x = padre[x]) camino.add(0, ROUTER[x]);
        return String.join(" > ", camino);
    }

    /** Lista de adyacencia no dirigida; enlaceCaido = índice del enlace a omitir (-1 = ninguno). */
    static List<List<Arista>> construir(int enlaceCaido) {
        List<List<Arista>> g = new ArrayList<>();
        for (int i = 0; i < ROUTER.length; i++) g.add(new ArrayList<>());
        for (int i = 0; i < ENLACES.length; i++) {
            if (i == enlaceCaido) continue;
            int[] e = ENLACES[i];
            int costo = REF_MBPS / e[2];
            g.get(e[0]).add(new Arista(e[1], costo));
            g.get(e[1]).add(new Arista(e[0], costo));
        }
        return g;
    }

    static String bw(int mbps) { return mbps >= 1000 ? (mbps / 1000) + "G" : mbps + "M"; }
}
