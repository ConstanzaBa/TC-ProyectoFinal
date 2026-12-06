# TC  - Proyecto Final  - 2026

Proyecto Final - Técnicas de Compilación 2026

**Integrantes:**

Baigorria, Constanza
Rosales Mercado, Morena Valentina


**Descripción del Proyecto**

Este proyecto constituye la implementación completa de un compilador para un subconjunto del lenguaje C++, desarrollado como proyecto final para la materia Técnicas de Compilación. El compilador incluye análisis léxico, sintáctico, semántico, generación de código intermedio y optimizaciones.



**Funcionalidades Implementadas**

Análisis Léxico: Reconocimiento de tokens y símbolos del lenguaje, tabla de tokens (`<archivo>_tokens.txt`) y reporte de caracteres no reconocidos.
Análisis Sintáctico: Construcción del árbol sintáctico y visualización en ventana.
Análisis Semántico: Tabla de símbolos con ámbitos (incluida la variable declarada en `for (int i = ...)`) y verificación de tipos.
Generación de Código Intermedio: Código de tres direcciones para expresiones, `if`/`else`, `while`, `for`, `break`, `continue`, llamadas y retorno.
Optimización de Código: Eliminación de código muerto, propagación de constantes y simplificación de expresiones.
Detección de Errores: Errores léxicos, sintácticos y semánticos.
Warnings: Variables no utilizadas y otros avisos.
Salida con colores: verde = éxito, amarillo = warnings, rojo = errores (se desactiva con la variable de entorno `NO_COLOR`).

Guía completa de instalación, uso y mensajes en [MANUAL_USUARIO.md](MANUAL_USUARIO.md).

**Requisitos del Sistema**
Java (JDK 10 o superior)
Maven (descarga ANTLR 4.9.3 automáticamente)
Entorno gráfico (el árbol sintáctico se muestra en una ventana Swing)

## Ejemplos

### Ejemplo 1: Código Sin Errores

Archivo de entrada: ejemplo_correcto.cpp

```
// Archivo de prueba SIN errores - SÚPER SIMPLE
// Compatible con la gramática básica

// Variables globales
int contadorGlobal;
double valorPi;
char inicial;
bool activo;

// Función simple que retorna valor
int sumar(int a, int b) {
    int resultado;
    resultado = a + b;
    contadorGlobal = contadorGlobal + 1;
    return resultado;
}

// Función main
int main() {
    int estado;
    int temp;
    int numeros[3];
    
    // Inicializar variables globales
    contadorGlobal = 0;
    valorPi = 3.14;
    inicial = 'M';
    
    // Usar arrays
    numeros[0] = 10;
    numeros[1] = 20;
    numeros[2] = 30;
    
    // Operaciones básicas
    temp = numeros[0] + numeros[1];
    temp = temp * 2;
    temp = temp / 3;
    temp = temp % 5;
    
    // Usar función que retorna valor
    estado = sumar(temp, 5);
    
    // Usar variables globales
    contadorGlobal = estado;
    valorPi = temp;
    inicial = 'X';
    
    // Estructuras de control básicas
    if (estado > 0) {
        int auxiliar;
        auxiliar = estado + 10;
        estado = auxiliar;
    }
    
    return estado;
}
```

**Salida esperada:**
```
Iniciando compilacion de: ejemplo_correcto.cpp
============================================================

=== 1. ANALISIS LEXICO ===
   TABLA DE TOKENS
   +------+----------------+----------------------+-------+---------+
   | NUM  | TIPO           | LEXEMA               | LINEA | COLUMNA |
   +------+----------------+----------------------+-------+---------+
   | 1    | INT            | int                  | 5     | 0       |
   | 2    | ID             | contadorGlobal       | 5     | 4       |
   | 3    | PYC            | ;                    | 5     | 18      |
   | 4    | DOUBLE         | double               | 6     | 0       |
   | 5    | ID             | valorPi              | 6     | 7       |
   | 6    | PYC            | ;                    | 6     | 14      |
   ...
   | 165  | ID             | estado               | 55    | 11      |
   | 166  | PYC            | ;                    | 55    | 17      |
   | 167  | LC             | }                    | 56    | 0       |
   +------+----------------+----------------------+-------+---------+
   Tabla de tokens guardada en: ejemplo_correcto_tokens.txt
 Analisis lexico completado sin errores.
   Tokens procesados: 167

=== 2. ANALISIS SINTACTICO ===
 Analisis sintactico completado sin errores.
   Arbol sintactico generado correctamente

=== 3. VISUALIZACION DEL AST ===
   Ventana del arbol sintactico abierta

=== 4. ANALISIS SEMANTICO ===
   Tabla de simbolos construida:

=== TABLA DE SIMBOLOS ===
NOMBRE          TIPO       CATEGORIA       LINEA      COLUMNA    AMBITO          DETALLES
--------------------------------------------------------------------------------------------
contadorGlobal  int        variable        5          0          global          [private]
valorPi         double     variable        6          0          global          [private]
inicial         char       variable        7          0          global          [private]
activo          bool       variable        8          0          global          [private]
sumar           int        funcion         11         0          global          [private] [int, int]
main            int        funcion         19         0          global          [private] []
a               int        parametro       11         14         sumar           
b               int        parametro       11         21         sumar           
resultado       int        variable        12         4          sumar           [private]
estado          int        variable        20         4          main            [private]
temp            int        variable        21         4          main            [private]
numeros         int        variable        22         4          main            [arr:3] [private]
auxiliar        int        variable        50         8          main            [private]
 Analisis semantico completado sin errores.

=== 5. GENERACION DE CODIGO INTERMEDIO ===
 Iniciando recorrido del AST con CodigoTresDir...

   0: PROGRAMA_INICIO:
   1: // Declaracion de variables globales
   2: DECLARE contadorGlobal int
   3: DECLARE valorPi double
   4: DECLARE inicial char
   5: DECLARE activo bool
   ...
  48: END_IF_1:
  49: return estado
  50: PROGRAMA_FIN:
  Codigo intermedio guardado en: ejemplo_correcto_codigo_intermedio.txt

=== 6. OPTIMIZACION DE CODIGO ===
   Aplicando optimizaciones al codigo intermedio...
   Pasada 0 guardada en: ejemplo_correcto_optimizacion_pasada_0.txt
   Pasada 1 guardada en: ejemplo_correcto_optimizacion_pasada_1.txt
   Pasada 2 guardada en: ejemplo_correcto_optimizacion_pasada_2.txt
Optimizacion completada:
   Instrucciones originales:  51
   Instrucciones optimizadas: 46
   Instrucciones eliminadas:  5
   Reduccion de codigo:       9.80%
   Pasadas ejecutadas:        2

   Detalle por pasada:
   +---------+----------+----------+-----------+
   | Pasada  |  Antes   | Despues  | Eliminadas|
   +---------+----------+----------+-----------+
   | Pasada 1 | 51       | 46       | 5         |
   | Pasada 2 | 46       | 46       | 0         | (menor)
   +---------+----------+----------+-----------+

   Codigo optimizado:

   0: PROGRAMA_INICIO:
   1: // Declaracion de variables globales
   2: DECLARE contadorGlobal int
   3: DECLARE valorPi double
   4: DECLARE inicial char
   5: DECLARE activo bool
   ...
  43: END_IF_1:
  44: return estado
  45: PROGRAMA_FIN:
  Codigo optimizado guardado en: ejemplo_correcto_codigo_optimizado.txt

=== 7. RESUMEN DE COMPILACION ===
   Archivo procesado:         ejemplo_correcto.cpp
   Tokens analizados:         167
   Simbolos en tabla:         13
   Instrucciones generadas:   51
   Instrucciones optimizadas: 46
   Tabla de tokens:           ejemplo_correcto_tokens.txt
   Archivo codigo intermedio: ejemplo_correcto_codigo_intermedio.txt
   Archivo codigo optimizado: ejemplo_correcto_codigo_optimizado.txt
    COMPILACION Y OPTIMIZACION EXITOSA!
```

### Ejemplo 2: Código Con Errores

Archivo de entrada: ejemplo_multiples_errores.cpp
```
// Variables globales
int variableGlobal;
int variableGlobal; // ERROR: Variable duplicada en el mismo ámbito
double valorGlobal;
char caracterGlobal;

// Función con múltiples errores
int miFuncion(int parametro1, double parametro2) {
    int variableLocal;
    int variableLocal; // ERROR: Variable duplicada en función
    
    // Variables nunca utilizadas (WARNING)
    int variableNoUsada1;
    string variableNoUsada2;
    double variableNoUsada3;
    
    parametro1 = 100; // OK: asignación a parámetro
    variableLocal = parametro1 + 5; // OK: uso de variable
    
    // ERROR: Asignación a variable no declarada
    variableFantasma = 42;
    
    // ERROR: Asignación a una función (no es variable)
    miFuncion = 10;
    
    // OK: usar variable global
    valorGlobal = 3.14;
    
    return variableLocal;
}

void funcionVoid() {
    int x;
    int y;
    int z; // WARNING: declarada pero no usada
    
    x = 10; // OK
    y = x + 5; // OK: uso de variables
    
    // ERROR: variable no declarada
    w = x + y;
}

// Función main para completar el programa
int main() {
    int resultado;
    int valor;
    
    resultado = miFuncion(5, 3.14); // OK: uso de función
    valor = resultado + 10;         // OK: uso de variables
    
    // ERROR: variable no declarada
    variableFinal = valor;
    
    // OK: usar variable global
    variableGlobal = valor;
    
    return resultado;
}
```

**Salida esperada:**

```
Iniciando compilacion de: ejemplo_multiples_errores.cpp
============================================================

=== 1. ANALISIS LEXICO ===
   TABLA DE TOKENS
   +------+----------------+----------------------+-------+---------+
   | NUM  | TIPO           | LEXEMA               | LINEA | COLUMNA |
   +------+----------------+----------------------+-------+---------+
   | 1    | INT            | int                  | 2     | 0       |
   | 2    | ID             | variableGlobal       | 2     | 4       |
   | 3    | PYC            | ;                    | 2     | 18      |
   | 4    | INT            | int                  | 3     | 0       |
   | 5    | ID             | variableGlobal       | 3     | 4       |
   | 6    | PYC            | ;                    | 3     | 18      |
   ...
   | 130  | ID             | resultado            | 58    | 11      |
   | 131  | PYC            | ;                    | 58    | 20      |
   | 132  | LC             | }                    | 59    | 0       |
   +------+----------------+----------------------+-------+---------+
   Tabla de tokens guardada en: ejemplo_multiples_errores_tokens.txt
 Analisis lexico completado sin errores.
   Tokens procesados: 132

=== 2. ANALISIS SINTACTICO ===
 Analisis sintactico completado sin errores.
   Arbol sintactico generado correctamente

=== 3. VISUALIZACION DEL AST ===
   Ventana del arbol sintactico abierta

=== 4. ANALISIS SEMANTICO ===
   Tabla de simbolos construida:

=== TABLA DE SIMBOLOS ===
NOMBRE          TIPO       CATEGORIA       LINEA      COLUMNA    AMBITO          DETALLES
--------------------------------------------------------------------------------------------
variableGlobal  int        variable        2          0          global          [private]
valorGlobal     double     variable        4          0          global          [private]
caracterGlobal  char       variable        5          0          global          [private]
miFuncion       int        funcion         8          0          global          [private] [int, double]
funcionVoid     void       funcion         32         0          global          [private] []
main            int        funcion         45         0          global          [private] []
parametro1      int        parametro       8          18         miFuncion       
parametro2      double     parametro       8          37         miFuncion       
variableLocal   int        variable        9          4          miFuncion       [private]
variableNoUsada1int        variable        13         4          miFuncion       [private]
variableNoUsada2string     variable        14         4          miFuncion       [private]
variableNoUsada3double     variable        15         4          miFuncion       [private]
x               int        variable        33         4          funcionVoid     [private]
y               int        variable        34         4          funcionVoid     [private]
z               int        variable        35         4          funcionVoid     [private]
resultado       int        variable        46         4          main            [private]
valor           int        variable        47         4          main            [private]
ERRORES SEMANTICOS:
   Error: La variable 'variableGlobal' ya esta declarada en el ambito 'global' (linea 3, columna 0)
   Error: La variable 'variableLocal' ya esta declarada en el ambito 'miFuncion' (linea 10, columna 4)
   Error: Variable 'variableFantasma' no declarada en el ambito 'miFuncion' (linea 21)
   Error: No se puede asignar valor a 'miFuncion' porque no es una variable (linea 24)
   Error: Variable 'w' no declarada en el ambito 'funcionVoid' (linea 41)
   Error: Variable 'variableFinal' no declarada en el ambito 'main' (linea 53)
WARNINGS SEMANTICOS:
   Warning: Variable 'variableNoUsada1' declarada pero nunca utilizada en el ambito 'miFuncion' (linea 13)
   Warning: Variable 'variableNoUsada2' declarada pero nunca utilizada en el ambito 'miFuncion' (linea 14)
   Warning: Variable 'variableNoUsada3' declarada pero nunca utilizada en el ambito 'miFuncion' (linea 15)
   Warning: Variable 'z' declarada pero nunca utilizada en el ambito 'funcionVoid' (linea 35)
Compilacion detenida debido a errores semanticos.
```

## Optimizaciones Implementadas
1. Eliminación de Código Muerto

Elimina código inalcanzable después de saltos incondicionales.

2. Propagación de Constantes

Reemplaza variables con valores constantes conocidos.

3. Simplificación de Expresiones

Evalúa expresiones constantes en tiempo de compilación:

5 + 3 → 8
10 * 2 → 20
15 - 7 → 8

4. Eliminación de Sentencias Redundantes

Elimina asignaciones innecesarias como temp = temp.

5. Eliminación de variables y temporales sin uso

Elimina asignaciones cuyo resultado no se vuelve a leer. El análisis es consciente de los bucles:
las variables leídas dentro de un bucle (por ejemplo el contador `i` en la condición del `for`)
se consideran vivas, por lo que el incremento `i = i + 1` nunca se elimina.

Las pasadas se repiten hasta alcanzar un punto fijo.

## Archivos Generados

El compilador genera los siguientes archivos:

archivo_codigo_intermedio.txt: Código de tres direcciones sin optimizar.

archivo_codigo_optimizado.txt: Código de tres direcciones optimizado.

archivo_optimizacion_pasada_N.txt: Estado del código tras cada pasada del optimizador.

archivo_tokens.txt: Tabla de tokens (número, tipo, lexema, línea y columna).

## Ejemplo 3: Bucles (`for`, `while`, `break`, `continue`)

Archivo de entrada: ejemplo_bucles.cpp (con sus salidas generadas en `demo/`).
`break` salta a `FOR_END_n` / `WHILE_END_n`; `continue` salta a `FOR_UPDATE_n` (en un `for`,
para ejecutar el incremento antes de reevaluar la condición) o a `WHILE_START_n`.


