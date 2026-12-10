package eda.atencion.estructuras;

import java.util.function.IntFunction;

/** Secuencia basada en un arreglo cuyo modo determina si puede crecer. */
public final class Arreglo<TipoElemento> {
    private Object[] datos;
    private int cantidad;
    private final boolean redimensionable;

    public Arreglo(int capacidad, boolean redimensionable) {
        if (capacidad < 1) throw new IllegalArgumentException("La capacidad debe ser positiva.");
        datos = new Object[capacidad];
        this.redimensionable = redimensionable;
    }

    /**
     * Agrega al final. En modo fijo avisa si está lleno. En modo dinámico,
     * cada ampliación copia los elementos a un arreglo del doble de capacidad.
     */
    public void agregar(TipoElemento elemento) {
        if (cantidad == datos.length) {
            if (!redimensionable) {
                throw new IllegalStateException("El arreglo fijo está lleno.");
            }
            Object[] datosAmpliados = new Object[Math.multiplyExact(datos.length, 2)];
            for (int i = 0; i < cantidad; i++) {
                datosAmpliados[i] = datos[i];
            }
            datos = datosAmpliados;
        }
        datos[cantidad] = elemento;
        cantidad++;
    }

    @SuppressWarnings("unchecked")
    public TipoElemento obtener(int indice) {
        if (indice < 0 || indice >= cantidad) throw new IndexOutOfBoundsException(indice);
        return (TipoElemento) datos[indice];
    }

    public int cantidad() {
        return cantidad;
    }

    public int capacidad() {
        return datos.length;
    }

    public boolean admiteOtro() {
        return redimensionable || cantidad < datos.length;
    }

    /** Copia los registros ocupados en el orden de inserción. */
    public TipoElemento[] copiar(IntFunction<TipoElemento[]> crearArreglo) {
        TipoElemento[] copia = crearArreglo.apply(cantidad);
        for (int i = 0; i < cantidad; i++) {
            copia[i] = obtener(i);
        }
        return copia;
    }
}
