package eda.atencion.estructuras;

/** Tabla hash manual con direccionamiento abierto y sondeo lineal. */
public final class TablaHash<TipoClave, TipoValor> {
    private static final double OCUPACION_MAXIMA = 0.65;
    // La clave y su valor ocupan el mismo índice en ambos arreglos.
    private Object[] claves;
    private Object[] valores;
    private int ocupadas;

    public TablaHash(int capacidad) {
        int inicial = Math.max(3, capacidad);
        claves = new Object[inicial];
        valores = new Object[inicial];
    }

    /**
     * Si una clave distinta ocupa la celda calculada, avanza a la siguiente
     * posición. Termina al encontrar la clave o una celda vacía.
     */
    private int buscarPosicion(Object clave) {
        int indice = Math.floorMod(clave.hashCode(), claves.length);
        while (claves[indice] != null && !claves[indice].equals(clave)) {
            indice = (indice + 1) % claves.length;
        }
        return indice;
    }

    public void insertar(TipoClave clave, TipoValor valor) {
        int indice = buscarPosicion(clave);
        if (claves[indice] == null) {
            if (ocupadas + 1 > claves.length * OCUPACION_MAXIMA) {
                ampliar();
                indice = buscarPosicion(clave);
            }
            ocupadas++;
        }
        claves[indice] = clave;
        valores[indice] = valor;
    }

    @SuppressWarnings("unchecked")
    public TipoValor buscar(TipoClave clave) {
        int indice = buscarPosicion(clave);
        return (TipoValor) valores[indice];
    }

    /** Recalcula las posiciones porque cambió el tamaño de la tabla. */
    private void ampliar() {
        Object[] clavesAnteriores = claves;
        Object[] valoresAnteriores = valores;
        int capacidad = Math.multiplyExact(clavesAnteriores.length, 2);
        claves = new Object[capacidad];
        valores = new Object[capacidad];
        for (int i = 0; i < clavesAnteriores.length; i++) {
            if (clavesAnteriores[i] != null) {
                int destino = buscarPosicion(clavesAnteriores[i]);
                claves[destino] = clavesAnteriores[i];
                valores[destino] = valoresAnteriores[i];
            }
        }
    }
}
