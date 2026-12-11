package eda.atencion.estructuras;

/** Cada nodo enlaza con su anterior y su siguiente. */
public final class ListaDoble<TipoElemento> {
    private static final class Nodo<TipoElemento> {
        private final TipoElemento elemento;
        private Nodo<TipoElemento> anterior;
        private Nodo<TipoElemento> siguiente;

        private Nodo(TipoElemento elemento) {
            this.elemento = elemento;
        }
    }

    private Nodo<TipoElemento> primero;
    private Nodo<TipoElemento> ultimo;

    public void agregar(TipoElemento elemento) {
        Nodo<TipoElemento> nuevo = new Nodo<>(elemento);
        nuevo.anterior = ultimo;
        if (ultimo == null) {
            primero = nuevo;
        } else {
            ultimo.siguiente = nuevo;
        }
        ultimo = nuevo;
    }

    public Cursor<TipoElemento> desdePrimero() {
        return primero == null ? null : new Cursor<>(primero);
    }

    /** Mueve la consulta entre nodos sin cambiar los enlaces de la lista. */
    public static final class Cursor<TipoElemento> {
        private Nodo<TipoElemento> nodo;

        private Cursor(Nodo<TipoElemento> nodo) {
            this.nodo = nodo;
        }

        public TipoElemento actual() {
            return nodo.elemento;
        }

        public boolean tieneAnterior() {
            return nodo.anterior != null;
        }

        public boolean tieneSiguiente() {
            return nodo.siguiente != null;
        }

        public void anterior() {
            if (tieneAnterior()) {
                nodo = nodo.anterior;
            }
        }

        public void siguiente() {
            if (tieneSiguiente()) {
                nodo = nodo.siguiente;
            }
        }
    }
}
