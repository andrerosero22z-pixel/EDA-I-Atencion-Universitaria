package eda.atencion.estructuras;

import java.util.Comparator;
import java.util.function.Function;
import java.util.function.IntFunction;

/** Conserva los elementos en orden de ingreso y permite buscarlos por una clave única. */
public final class Registro<TipoElemento, TipoClave extends Comparable<TipoClave>> {
    public enum Metodo {
        LINEAL("Lineal"), BINARIA("Binaria"), HASH("Tabla hash");

        private final String etiqueta;

        Metodo(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        @Override
        public String toString() {
            return etiqueta;
        }
    }

    private final Arreglo<TipoElemento> elementos;
    private final TablaHash<TipoClave, TipoElemento> indicePorClave = new TablaHash<>(17);
    private final Function<TipoElemento, TipoClave> obtenerClave;
    private final IntFunction<TipoElemento[]> crearArreglo;
    private TipoElemento[] copiaOrdenadaPorClave;

    /** Recibe cómo obtener la clave de un elemento y cómo crear un arreglo del tamaño solicitado. */
    public Registro(int capacidadInicial, boolean redimensionable,
                    Function<TipoElemento, TipoClave> obtenerClave,
                    IntFunction<TipoElemento[]> crearArreglo) {
        elementos = new Arreglo<>(capacidadInicial, redimensionable);
        this.obtenerClave = obtenerClave;
        this.crearArreglo = crearArreglo;
    }

    public void insertar(TipoElemento elemento) {
        TipoClave claveDelElemento = obtenerClave.apply(elemento);
        if (indicePorClave.buscar(claveDelElemento) != null) {
            throw new IllegalArgumentException("La clave ya existe.");
        }

        elementos.agregar(elemento);
        indicePorClave.insertar(claveDelElemento, elemento);
        // La copia anterior no contiene el elemento recién insertado.
        copiaOrdenadaPorClave = null;
    }

    public TipoElemento buscar(TipoClave claveBuscada, Metodo metodo) {
        return switch (metodo) {
            case LINEAL -> buscarLineal(claveBuscada);
            case BINARIA -> Algoritmos.binaria(obtenerCopiaOrdenada(), claveBuscada, obtenerClave);
            case HASH -> indicePorClave.buscar(claveBuscada);
        };
    }

    private TipoElemento buscarLineal(TipoClave claveBuscada) {
        for (int i = 0; i < elementos.cantidad(); i++) {
            TipoElemento elemento = elementos.obtener(i);
            TipoClave claveDelElemento = obtenerClave.apply(elemento);
            if (claveBuscada.equals(claveDelElemento)) {
                return elemento;
            }
        }
        return null;
    }

    /** Prepara la copia que usa la búsqueda binaria y la reutiliza hasta la próxima inserción. */
    private TipoElemento[] obtenerCopiaOrdenada() {
        if (copiaOrdenadaPorClave == null) {
            Comparator<TipoElemento> porClave = Comparator.comparing(obtenerClave);
            copiaOrdenadaPorClave = listarOrdenado(porClave);
        }
        return copiaOrdenadaPorClave;
    }

    /** Ordena una copia y conserva el orden de ingreso en el arreglo original. */
    public TipoElemento[] listarOrdenado(Comparator<TipoElemento> criterio) {
        TipoElemento[] copia = listar();
        Algoritmos.ordenarMezcla(copia, criterio);
        return copia;
    }

    public TipoElemento[] listar() {
        return elementos.copiar(crearArreglo);
    }

    public int capacidad() {
        return elementos.capacidad();
    }

    public boolean admiteOtro() {
        return elementos.admiteOtro();
    }
}
