# Atención universitaria — EDA I con inicio de sesión

Aplicación de escritorio en Java 17 o superior y Swing. Incorpora dos perfiles al registro y las búsquedas de la Semana 2.

## Ejecutar

- **Desde NetBeans:** extrae el ZIP, abre esta carpeta como proyecto de Maven y pulsa **Ejecutar proyecto (F6)**. Si el IDE solicita la clase principal, selecciona `eda.atencion.Main`.
- **Desde el JAR incluido:** abre `AtencionUniversitaria.jar` con Java 17 o superior o ejecuta `java -jar AtencionUniversitaria.jar`. El JAR contiene las clases de la aplicación y no requiere dependencias de ejecución.
- **Pruebas:** en NetBeans, usa **Test Project**. Desde Maven, ejecuta `mvn test`. JUnit solo se usa para las pruebas.

## Cómo probar las dos cuentas

1. Abre el JAR por primera vez y configura tu cuenta de **encargado**. Elige un usuario, una contraseña de al menos ocho caracteres y una dependencia, por ejemplo Biblioteca.
2. Desde **Estudiantes**, registra a `E20`. En **Cuentas**, crea su acceso con un usuario y una contraseña. Puedes crear un acceso para estudiantes que ya estaban registrados.
3. Cierra sesión y entra con la cuenta del estudiante. En **Mis solicitudes**, elige Biblioteca y envía un pedido. El código del estudiante viene de su sesión. El pedido comienza pendiente y con prioridad normal.
4. Entra nuevamente como encargado. En **Solicitudes**, consulta el pedido por su número. Los encargados consultan los pedidos de su propia dependencia y los estudiantes consultan sus propios pedidos.
5. Como encargado, usa **Evaluación** para comparar los métodos y el selector del encabezado para alternar entre arreglos fijos y redimensionables. El fijo admite hasta 64 elementos por registro. El redimensionable empieza en 64 y duplica su capacidad al llenarse.

## Datos locales

La carpeta `out` contiene `estudiantes.csv`, `solicitudes.csv` y `usuarios.csv`. Las cuentas guardan el rol, la referencia al estudiante o la dependencia, una sal aleatoria y la huella de la contraseña. La aplicación conserva las cuentas y los registros entre ejecuciones. El bloqueo local evita que dos ventanas escriban en la misma carpeta al mismo tiempo.

Para reutilizar los datos de la Semana 2, copia `estudiantes.csv` y `solicitudes.csv` a la carpeta `out` de esta versión mientras la aplicación está cerrada. Los encabezados son compatibles. El programa admite una carpeta de datos alternativa como primer argumento del JAR.

## Estructuras y algoritmos

| Parte | Implementación |
|---|---|
| Registro | Arreglo fijo o redimensionable implementado manualmente. |
| Lineal | Recorre los registros por su orden de ingreso. O(n) en el peor caso y O(1) de espacio auxiliar. |
| Binaria | Prepara una vista ordenada por la clave y la reutiliza hasta el próximo registro. La consulta sobre la vista preparada es O(log n) en el peor caso y O(1) de espacio auxiliar. |
| Ordenamiento | Ordenamiento por mezcla sobre una copia. O(n log n) en tiempo y O(n) de espacio auxiliar. |
| Hash | Tabla manual con sondeo lineal y reubicación al crecer. La consulta es O(1) en promedio con buena dispersión y O(n) en el peor caso. |
| Persistencia | Dos CSV locales. Cada alta guarda su archivo antes de actualizar el registro en memoria. Los índices se reconstruyen al abrir la aplicación. |

## Recorrido del código

- `Main` localiza los archivos y abre `PantallaAcceso`.
- `GestorAcceso` crea las cuentas y comprueba las credenciales. `SesionAtencion` aplica el alcance de cada rol en las operaciones.
- `GestorAtencion` valida los registros y coordina el guardado. `Registro`, `Arreglo`, `TablaHash` y `Algoritmos` implementan las estructuras y búsquedas.
- `RepositorioArchivos` conserva los datos académicos y `RepositorioCuentas` conserva los accesos. Ambos reutilizan `ArchivoCsv`.

Los turnos, el historial y las rutas se integran en etapas posteriores. La consigna pide desarrollar personalmente la lógica y documentar el apoyo de IA. Este código sirve como referencia de implementación y revisión.

