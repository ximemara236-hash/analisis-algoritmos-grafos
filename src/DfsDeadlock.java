import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ALGORITMO N.º 34 — BÚSQUEDA EN PROFUNDIDAD (DFS)
 *
 * Problema: Durante la matrícula en línea, el gestor de base de datos bloquea (LOCK) la fila
 * de vacantes de cada sección mientras una transacción la usa. Si la transacción T1 tiene la
 * sección de Algoritmos y espera Base de Datos, mientras T2 tiene Base de Datos y espera
 * Algoritmos, ninguna avanza nunca: es un INTERBLOQUEO (deadlock) y el sistema se congela.
 *
 * Modelo: GRAFO DE ESPERA (wait-for graph). Hay una arista Ti -> Tj si Ti pide un recurso
 * que Tj tiene bloqueado. Existe deadlock  <=>  el grafo tiene un CICLO.
 *
 * Solución: DFS con tres colores (BLANCO = no visitado, GRIS = en la pila de recursión,
 * NEGRO = terminado). Una arista hacia un vértice GRIS es una ARISTA DE RETROCESO y cierra
 * un ciclo. Además se registran los tiempos de descubrimiento/finalización y se clasifica
 * cada arista (árbol, retroceso, avance, cruce). Cuando se encuentra un ciclo se elige una
 * transacción VÍCTIMA (la más joven del ciclo), se aborta (ROLLBACK) y se vuelve a ejecutar
 * DFS hasta que el grafo quede acíclico.
 */
public class DfsDeadlock {

    enum Color { BLANCO, GRIS, NEGRO }

    /** Una transacción de matrícula. */
    static class Transaccion {
        final String id; final int marcaTiempo; final String alumno;
        final List<String> tiene; final List<String> espera;
        boolean abortada = false;
        Transaccion(String id, int ts, String alumno, List<String> tiene, List<String> espera) {
            this.id = id; this.marcaTiempo = ts; this.alumno = alumno; this.tiene = tiene; this.espera = espera;
        }
    }

    private static List<Transaccion> tx = new ArrayList<>();
    private static List<List<Integer>> ady;
    private static Color[] color;
    private static int[] desc, fin, padre;
    private static int tiempo;
    private static List<Integer> cicloEncontrado;
    private static List<String> clasificacion;

    public static void main(String[] args) {
        // (id, marca de tiempo de inicio, alumno, recursos que TIENE, recursos que ESPERA)
        tx.add(new Transaccion("T1", 100, "Alumno 2024-001", List.of("SEC_ALGORITMOS"), List.of("SEC_BASEDATOS")));
        tx.add(new Transaccion("T2", 105, "Alumno 2024-002", List.of("SEC_BASEDATOS"), List.of("SEC_REDES")));
        tx.add(new Transaccion("T3", 110, "Alumno 2024-003", List.of("SEC_REDES"), List.of("SEC_ALGORITMOS")));
        tx.add(new Transaccion("T4", 112, "Alumno 2024-004", List.of("SEC_IA"), List.of("SEC_REDES")));
        tx.add(new Transaccion("T5", 115, "Alumno 2024-005", List.of("SEC_SO"), List.of("SEC_COMPILADORES")));
        tx.add(new Transaccion("T6", 118, "Alumno 2024-006", List.of("SEC_COMPILADORES"), List.of("SEC_SO")));
        tx.add(new Transaccion("T7", 120, "Alumno 2024-007", List.of("SEC_MATEMATICA"), List.of("SEC_IA")));
        tx.add(new Transaccion("T8", 125, "Alumno 2024-008", List.of(), List.of("SEC_MATEMATICA")));

        System.out.println("==============================================================");
        System.out.println(" DFS - Deteccion de interbloqueos en la matricula en linea");
        System.out.println("==============================================================");
        System.out.println("Tabla de bloqueos:");
        System.out.printf("  %-4s %-6s %-26s %-26s%n", "Tx", "Inicio", "Tiene (LOCK)", "Espera");
        for (Transaccion t : tx)
            System.out.printf("  %-4s %-6d %-26s %-26s%n", t.id, t.marcaTiempo,
                    t.tiene.isEmpty() ? "-" : String.join(",", t.tiene), String.join(",", t.espera));

        int ronda = 1;
        List<String> victimas = new ArrayList<>();
        while (true) {
            construirGrafoDeEspera();
            System.out.printf("%n---------------- RONDA %d de deteccion ----------------%n", ronda);
            imprimirGrafo();

            long t0 = System.nanoTime();
            ejecutarDFS();
            long t1 = System.nanoTime();

            System.out.println("\nTiempos de descubrimiento / finalizacion (d/f):");
            for (int i = 0; i < tx.size(); i++)
                if (!tx.get(i).abortada)
                    System.out.printf("  %s : d=%2d  f=%2d%n", tx.get(i).id, desc[i], fin[i]);
            System.out.println("Clasificacion de aristas:");
            for (String s : clasificacion) System.out.println("  " + s);
            System.out.printf("Tiempo DFS: %.3f ms%n", (t1 - t0) / 1e6);

            if (cicloEncontrado == null) {
                System.out.println("\n>> No hay aristas de retroceso: el grafo es ACICLICO. Sin deadlock.");
                break;
            }
            StringBuilder sb = new StringBuilder();
            for (int v : cicloEncontrado) sb.append(tx.get(v).id).append(" -> ");
            sb.append(tx.get(cicloEncontrado.get(0)).id);
            System.out.println("\n>> DEADLOCK DETECTADO. Ciclo: " + sb);

            // Víctima = la transacción más joven del ciclo (mayor marca de tiempo): ha hecho menos trabajo
            int victima = cicloEncontrado.get(0);
            for (int v : cicloEncontrado)
                if (tx.get(v).marcaTiempo > tx.get(victima).marcaTiempo) victima = v;
            Transaccion tv = tx.get(victima);
            tv.abortada = true;
            victimas.add(tv.id);
            System.out.printf(">> Victima elegida: %s (la mas joven, inicio=%d). ROLLBACK y libera: %s%n",
                    tv.id, tv.marcaTiempo, tv.tiene.isEmpty() ? "-" : String.join(",", tv.tiene));
            ronda++;
        }

        System.out.println("\nRESULTADO FINAL");
        System.out.println("--------------------------------------------------------------");
        System.out.println("Transacciones abortadas (se reintentan luego): " + victimas);
        System.out.print("Orden seguro de confirmacion (COMMIT), por tiempo de finalizacion creciente: ");
        // En el grafo de espera, si Ti espera a Tj, Tj debe terminar primero.
        // El orden por tiempo de finalización creciente da justamente "primero los que no esperan".
        Integer[] orden = new Integer[tx.size()];
        int k = 0;
        for (int i = 0; i < tx.size(); i++) if (!tx.get(i).abortada) orden[k++] = i;
        Integer[] vivos = Arrays.copyOf(orden, k);
        Arrays.sort(vivos, (a, b) -> fin[a] - fin[b]);
        StringBuilder ordenStr = new StringBuilder();
        for (int v : vivos) ordenStr.append(tx.get(v).id).append(" ");
        System.out.println(ordenStr.toString().trim());

        int V = tx.size(), E = 0;
        for (Transaccion t : tx) E += t.espera.size();
        System.out.println("\nANALISIS DE COMPLEJIDAD");
        System.out.println("--------------------------------------------------------------");
        System.out.printf("V = %d transacciones, E <= %d aristas de espera%n", V, E);
        System.out.println("Cada DFS: O(V + E). Con r rondas de resolucion: O(r(V + E)).");
        System.out.println("Espacio: O(V) para colores, tiempos y pila de recursion.");
    }

    /** Ti -> Tj si Ti espera un recurso que Tj tiene bloqueado (solo transacciones activas). */
    private static void construirGrafoDeEspera() {
        Map<String, Integer> dueno = new LinkedHashMap<>();
        for (int i = 0; i < tx.size(); i++)
            if (!tx.get(i).abortada)
                for (String r : tx.get(i).tiene) dueno.put(r, i);
        ady = new ArrayList<>();
        for (int i = 0; i < tx.size(); i++) {
            List<Integer> lista = new ArrayList<>();
            if (!tx.get(i).abortada)
                for (String r : tx.get(i).espera) {
                    Integer j = dueno.get(r);
                    if (j != null && j != i) lista.add(j);
                }
            ady.add(lista);
        }
    }

    private static void imprimirGrafo() {
        System.out.println("Grafo de espera (Ti -> Tj : Ti espera a Tj):");
        for (int i = 0; i < tx.size(); i++) {
            if (tx.get(i).abortada) continue;
            StringBuilder sb = new StringBuilder();
            for (int j : ady.get(i)) sb.append(tx.get(j).id).append(" ");
            System.out.printf("  %s -> %s%n", tx.get(i).id, sb.length() == 0 ? "(no espera a nadie)" : sb.toString().trim());
        }
    }

    private static void ejecutarDFS() {
        int n = tx.size();
        color = new Color[n];
        desc = new int[n]; fin = new int[n]; padre = new int[n];
        Arrays.fill(color, Color.BLANCO);
        Arrays.fill(padre, -1);
        tiempo = 0;
        cicloEncontrado = null;
        clasificacion = new ArrayList<>();
        for (int u = 0; u < n; u++)
            if (!tx.get(u).abortada && color[u] == Color.BLANCO) visitar(u);
    }

    /** DFS recursivo (la pila de llamadas actúa como pila LIFO). */
    private static void visitar(int u) {
        color[u] = Color.GRIS;
        desc[u] = ++tiempo;
        for (int v : ady.get(u)) {
            String arista = tx.get(u).id + " -> " + tx.get(v).id;
            if (color[v] == Color.BLANCO) {
                clasificacion.add(arista + " : ARBOL");
                padre[v] = u;
                visitar(v);
            } else if (color[v] == Color.GRIS) {
                clasificacion.add(arista + " : RETROCESO  <-- cierra un ciclo");
                if (cicloEncontrado == null) {
                    // Reconstruye el ciclo subiendo por los padres desde u hasta v
                    List<Integer> ciclo = new ArrayList<>();
                    for (int w = u; w != v; w = padre[w]) ciclo.add(0, w);
                    ciclo.add(0, v);
                    cicloEncontrado = ciclo;
                }
            } else if (desc[u] < desc[v]) {
                clasificacion.add(arista + " : AVANCE");
            } else {
                clasificacion.add(arista + " : CRUCE");
            }
        }
        color[u] = Color.NEGRO;
        fin[u] = ++tiempo;
    }
}
