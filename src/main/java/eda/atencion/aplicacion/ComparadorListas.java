package eda.atencion.aplicacion;

import eda.atencion.estructuras.ListaCircular;
import eda.atencion.estructuras.ListaDoble;
import eda.atencion.estructuras.ListaSimple;
import java.util.Arrays;
import java.util.Locale;

/** Mide las listas por separado para mostrar el costo de seguir sus enlaces. */
final class ComparadorListas {
    private static final int CONSULTAS = 1000;
    private static final int REPETICIONES = 5;
    private static volatile long resultado;

    private ComparadorListas() {}

    static String medir() {
        StringBuilder salida = new StringBuilder("Semana 3 · Listas enlazadas\n");
        salida.append("Mediana de cinco mediciones después de calentar cada operación.\n");
        for (int cantidad : new int[] {100, 1000, 10000}) {
            agregarMediciones(salida, cantidad);
        }
        ListaCircular<Integer> ventanillas = new ListaCircular<>();
        ventanillas.agregar(1);
        ventanillas.agregar(2);
        ventanillas.agregar(3);
        double circular = tiempo(() -> recorrerVentanillas(ventanillas));
        salida.append(String.format(Locale.ROOT, "1 000 pasos circulares en 3 ventanillas: %.3f ms%n%n", circular));
        salida.append("Lista simple: agregar al final O(1), buscar/modificar/eliminar O(n).\n");
        salida.append("Lista doble: agregar al final y mover el cursor O(1). Recorrer n nodos O(n).\n");
        salida.append("Lista circular: avanzar O(1). Recorrer k turnos O(k).\n");
        salida.append("Espacio: O(n) para n nodos. Un enlace por nodo en simple/circular y dos en doble.\n");
        return salida.toString();
    }

    private static void agregarMediciones(StringBuilder salida, int cantidad) {
        Integer[] arreglo = new Integer[cantidad];
        ListaSimple<Integer> simple = new ListaSimple<>();
        ListaDoble<Integer> doble = new ListaDoble<>();
        for (int id = 0; id < cantidad; id++) {
            arreglo[id] = id;
            simple.agregar(arreglo[id]);
            doble.agregar(arreglo[id]);
        }
        double tiempoArreglo = tiempo(() -> buscarEnArreglo(arreglo));
        double tiempoSimple = tiempo(() -> buscarEnLista(simple, cantidad));
        double tiempoDoble = tiempo(() -> recorrerEnAmbosSentidos(doble));
        salida.append(String.format(Locale.ROOT,
                "%d nodos | 1 000 búsquedas lineales: arreglo %.3f ms, lista simple %.3f ms%n"
                        + "  Recorrido doble de ida y vuelta: %.3f ms%n",
                cantidad, tiempoArreglo, tiempoSimple, tiempoDoble));
    }

    private static void buscarEnArreglo(Integer[] arreglo) {
        long suma = 0;
        for (int consulta = 0; consulta < CONSULTAS; consulta++) {
            int id = claveDePrueba(consulta, arreglo.length);
            for (Integer valor : arreglo) {
                if (valor == id) {
                    suma += valor;
                    break;
                }
            }
        }
        resultado = suma;
    }

    private static void buscarEnLista(ListaSimple<Integer> lista, int cantidad) {
        long suma = 0;
        for (int consulta = 0; consulta < CONSULTAS; consulta++) {
            int id = claveDePrueba(consulta, cantidad);
            Integer valor = lista.buscar(numero -> numero == id);
            if (valor != null) {
                suma += valor;
            }
        }
        resultado = suma;
    }

    private static int claveDePrueba(int consulta, int cantidad) {
        int clave = (consulta * 37) % cantidad;
        return consulta % 2 == 0 ? clave : clave + cantidad;
    }

    private static void recorrerEnAmbosSentidos(ListaDoble<Integer> lista) {
        ListaDoble.Cursor<Integer> cursor = lista.desdePrimero();
        long suma = cursor.actual();
        while (cursor.tieneSiguiente()) {
            cursor.siguiente();
            suma += cursor.actual();
        }
        while (cursor.tieneAnterior()) {
            cursor.anterior();
            suma += cursor.actual();
        }
        resultado = suma;
    }

    private static void recorrerVentanillas(ListaCircular<Integer> ventanillas) {
        long suma = 0;
        for (int turno = 0; turno < CONSULTAS; turno++) {
            suma += ventanillas.actual();
            ventanillas.avanzar();
        }
        resultado = suma;
    }

    private static double tiempo(Runnable operacion) {
        operacion.run();
        long[] tiempos = new long[REPETICIONES];
        for (int i = 0; i < REPETICIONES; i++) {
            long inicio = System.nanoTime();
            operacion.run();
            tiempos[i] = System.nanoTime() - inicio;
        }
        Arrays.sort(tiempos);
        return tiempos[tiempos.length / 2] / 1_000_000.0;
    }
}
