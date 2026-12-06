# Manual de Usuario — Compilador de un subconjunto de C++

Trabajo Final de Técnicas de Compilación 2026 — Baigorria, Constanza · Rosales Mercado, Morena Valentina

## 1. Instalación

**Requisitos**

| Herramienta | Versión | Para qué |
|---|---|---|
| JDK | 10 o superior | Compilar y ejecutar |
| Maven | 3.6 o superior | Descarga ANTLR 4.9.3, genera el parser y empaqueta el `.jar` |
| Entorno gráfico | — | El árbol sintáctico se abre en una ventana Swing |

**Pasos**

```bash
git clone https://github.com/ConstanzaBa/TC-ProyectoFinal.git
cd TC-ProyectoFinal/demo
mvn clean package
```

Se genera `target/demo-1.0-jar-with-dependencies.jar` (ya incluye ANTLR). También se puede usar `./compilador.sh [archivo.cpp]`, que compila y ejecuta en un solo paso.

## 2. Uso

```bash
java -jar target/demo-1.0-jar-with-dependencies.jar <archivo.cpp>
```

El compilador ejecuta, en orden, estas fases y se detiene en la primera que falle:

1. Análisis léxico (imprime la tabla de tokens)
2. Análisis sintáctico
3. Visualización del árbol sintáctico (se abre una ventana; cerrarla para terminar el programa)
4. Análisis semántico (imprime la tabla de símbolos)
5. Generación de código intermedio (código de tres direcciones)
6. Optimización (hasta alcanzar un punto fijo)
7. Resumen

### Archivos generados

Se crean en el directorio desde el que se ejecuta, usando el nombre del archivo de entrada (`<nombre>`):

| Archivo | Contenido |
|---|---|
| `<nombre>_tokens.txt` | Tabla de tokens: número, tipo, lexema, línea y columna |
| `<nombre>_codigo_intermedio.txt` | Código de tres direcciones sin optimizar |
| `<nombre>_optimizacion_pasada_N.txt` | Código tras la pasada N del optimizador |
| `<nombre>_codigo_optimizado.txt` | Código de tres direcciones optimizado |

## 3. Ejemplos

En la carpeta `demo/` hay tres programas de prueba:

| Archivo | Demuestra |
|---|---|
| `ejemplo_correcto.cpp` | Variables globales, funciones, arrays, `if`, llamadas y retorno |
| `ejemplo_bucles.cpp` | `for` (con declaración en la inicialización), `while`, `break` y `continue` |
| `ejemplo_multiples_errores.cpp` | Errores y warnings semánticos |

```bash
java -jar target/demo-1.0-jar-with-dependencies.jar ejemplo_bucles.cpp
```

Al terminar bien, la última línea es `COMPILACION Y OPTIMIZACION EXITOSA!` (en verde).

## 4. Interpretación de mensajes

La salida usa colores: **verde** = éxito, **amarillo** = warning, **rojo** = error. Para desactivarlos, defina la variable de entorno `NO_COLOR` (por ejemplo `NO_COLOR=1 java -jar ...`).

### Errores (rojo) — detienen la compilación

| Mensaje | Causa | Cómo corregirlo |
|---|---|---|
| `Linea 3, columna 10: caracter no reconocido '@'` | Un carácter que no pertenece al lenguaje | Eliminarlo o reemplazarlo |
| `Linea 15, columna 18: extraneous input ... expecting ';'` | Error de sintaxis (falta un `;`, paréntesis o llave) | Revisar la línea indicada |
| `La variable 'x' ya esta declarada en el ambito '...'` | Dos declaraciones con el mismo nombre en el mismo ámbito | Renombrar o eliminar una |
| `Variable 'x' no declarada en el ambito '...'` | Se usa una variable que no existe en el ámbito visible | Declararla antes de usarla |
| `No se puede asignar valor a 'f' porque no es una variable` | Asignación a una función | Usar una variable |
| Mensaje de tipos incompatibles | Se asigna un valor de tipo no compatible con la variable | Corregir el tipo o convertir el valor |
| `'break' fuera de un bucle` / `'continue' fuera de un bucle` | Se usan fuera de `for` o `while` | Moverlos dentro de un bucle |

### Warnings (amarillo) — no detienen la compilación

| Mensaje | Significado |
|---|---|
| `Variable 'x' declarada pero nunca utilizada en el ambito '...'` | La variable se declara y nunca se lee ni se asigna |

### Ámbitos

Cada función, bloque `{ }` y `for` abre un ámbito propio. Una variable declarada en `for (int i = 0; ...)` solo existe dentro de ese `for`.

## 5. Lectura del código intermedio

| Instrucción | Significado |
|---|---|
| `t1 = a + b` | Operación con un temporal `tN` |
| `if t1 goto THEN_1` / `goto END_IF_1` | Salto condicional e incondicional |
| `FOR_START_n`, `FOR_BODY_n`, `FOR_UPDATE_n`, `FOR_END_n` | Etiquetas de un `for` (`FOR_UPDATE_n` aparece solo si el cuerpo usa `continue`) |
| `WHILE_START_n`, `WHILE_BODY_n`, `WHILE_END_n` | Etiquetas de un `while` |
| `CALL func_f, 10` / `x = RETURN_VALUE` | Llamada a función y captura del valor devuelto |
| `return x` | Retorno de valor |
