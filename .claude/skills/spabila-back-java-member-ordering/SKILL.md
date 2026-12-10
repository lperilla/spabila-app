---
name: spabila-back-java-member-ordering
description: Aplica y verifica convenciones estrictas de ordenamiento de atributos de clase y parámetros en constructores y métodos en Java según visibilidad, alcance y peso lógico.
---

# Convención de Ordenamiento de Atributos y Parámetros en Java

Cuando escribas, generes o refactorices código en Java, debes aplicar estrictamente las siguientes reglas de organización dentro de las clases, constructores y métodos.

## 1. Orden de los Atributos en la Clase

Declara siempre los atributos al inicio de la clase, agrupados por **alcance** y **visibilidad** (de mayor a menor exposición), colocando los campos `final` antes que los mutables dentro de cada grupo:

1. **Constantes (`static final`)**:
   - `public static final`
   - `protected static final`
   - `static final` (package-private)
   - `private static final`
2. **Variables estáticas (`static`)**:
   - `public static` -> `protected static` -> `static` -> `private static`
3. **Atributos de instancia**:
   - `public` -> `protected` -> package-private -> `private`
   - *Nota*: Dentro de los atributos de instancia (especialmente `private`), ordénalos siguiendo el mismo **peso lógico** definido en la sección 2.

## 2. Orden de Parámetros en Constructores y Métodos (Peso Lógico)

Ordena los parámetros de mayor a menor relevancia estructural (de lo indispensable a lo opcional):

1. **Identificadores y claves**: Claves primarias o identificadores únicos (`id`, `uuid`, `codigo`).
2. **Datos principales de negocio (Obligatorios)**: Entidades o valores centrales sin los cuales el objeto o método carece de sentido (`cliente`, `importe`, `nombre`).
3. **Dependencias y contexto**: Servicios, configuraciones o fechas de referencia (`reloj`, `configuracion`, `fechaOperacion`).
4. **Atributos secundarios o descriptivos**: Metadatos y detalles complementarios (`descripcion`, `observaciones`, `etiquetas`).
5. **Opcionales, flags y varargs**: Parámetros que aceptan `null`, booleanos de control (`activo`, `forzar`), callbacks/lambdas (`Consumer`, `Runnable`) y argumentos variables (`String... extras`) al final.

## 3. Desempate por Tipo (Mismo Peso Lógico)

Si dos o más parámetros tienen exactamente la misma importancia de negocio, ordénalos por su naturaleza:
1. Tipos primitivos e inmutables básicos (`long`, `int`, `boolean`, `String`, `BigDecimal`).
2. Objetos de dominio (`Usuario`, `Cuenta`, `Direccion`).
3. Colecciones (`List`, `Set`, `Map`).
4. Interfaces funcionales / Lambdas (`Function`, `Consumer`, `Runnable`).

## 4. Reglas Estructurales Obligatorias

- **Simetría Constructor-Atributos**: El orden de los parámetros del constructor principal debe ser un espejo exacto del orden en que se declararon los atributos de instancia arriba en la clase.
- **Sobrecarga Telescópica**: Al crear constructores o métodos sobrecargados, añade los parámetros adicionales **siempre a la derecha**, manteniendo intacto el orden de los parámetros base.
- **Límite de Parámetros**: Si un constructor o método supera los **4 parámetros**, sugiere o aplica el patrón *Builder* o agrupa los datos en un `record` / objeto de parámetros.

## Ejemplo de Referencia

```java
public class Pedido {

    // 1. Constantes
    public static final String MONEDA_BASE = "EUR";
    private static final int MAX_LINEAS = 50;

    // 2. Atributos de instancia (ordenados por peso lógico)
    private final Long id;                  // 1. Identificador
    private final Cliente cliente;          // 2. Negocio principal
    private final List<LineaPedido> lineas; // 3. Colección principal
    private String observaciones;           // 4. Secundario
    private boolean urgente;                // 5. Flag / Opcional

    // 3. Constructor (espejo exacto de los atributos)
    public Pedido(Long id, Cliente cliente, List<LineaPedido> lineas, String observaciones, boolean urgente) {
        this.id = id;
        this.cliente = cliente;
        this.lineas = lineas;
        this.observaciones = observaciones;
        this.urgente = urgente;
    }

    // 4. Métodos (dato principal -> opciones -> lambda al final)
    public void procesar(BigDecimal importe, boolean notificar, Runnable alFinalizar) {
        // Implementación
    }
}
```
