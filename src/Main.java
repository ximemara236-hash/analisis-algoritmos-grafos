import java.util.Scanner;

/**
 * Menú principal del trabajo final de Análisis de Algoritmos (SI3337).
 * Ejecuta cualquiera de los 4 ejemplos o el análisis empírico. Cada clase también tiene su propio main()
 * y se puede ejecutar por separado.
 */
public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.println();
            System.out.println("==============================================================");
            System.out.println(" ANALISIS DE ALGORITMOS - Trabajo final (Grafos)");
            System.out.println("==============================================================");
            System.out.println(" 1. BFS      (N.33) - Rutas de evacuacion por lluvias en Piura");
            System.out.println(" 2. DFS      (N.34) - Deteccion de deadlocks en la matricula");
            System.out.println(" 3. Dijkstra (N.18) - Tabla de enrutamiento OSPF del campus");
            System.out.println(" 4. A*       (N.40) - Robot de cosecha de mango");
            System.out.println(" 5. Ejecutar los cuatro");
            System.out.println(" 6. Analisis empirico (mide tiempos; tarda ~30 s)");
            System.out.println(" 0. Salir");
            System.out.print("Opcion: ");
            String op = sc.hasNextLine() ? sc.nextLine().trim() : "0";
            System.out.println();
            switch (op) {
                case "1": BfsEvacuacion.main(args); break;
                case "2": DfsDeadlock.main(args); break;
                case "3": DijkstraRedCampus.main(args); break;
                case "4": AStarRobotCosecha.main(args); break;
                case "5":
                    BfsEvacuacion.main(args); DfsDeadlock.main(args);
                    DijkstraRedCampus.main(args); AStarRobotCosecha.main(args); break;
                case "6": AnalisisEmpirico.main(args); break;
                case "0": System.out.println("Fin."); return;
                default: System.out.println("Opcion no valida.");
            }
        }
    }
}
