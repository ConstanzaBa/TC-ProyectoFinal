package com.compilador;

import com.compilador.codigoIntermedio.CodigoTresDir;
import com.compilador.optimizacion.Optimizador;
import com.compilador.semantico.SemanticAnalyzer;
import com.compilador.semantico.SemanticError;
import com.compilador.semantico.Scope;

import org.antlr.v4.gui.TreeViewer;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTree;

import javax.swing.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Punto de entrada del compilador.
 *
 * Este método coordina TODAS las fases del proceso de compilación:
 *
 *   1. Análisis Léxico  — generado por ANTLR4 a partir de la sección LEXER de MiLenguaje.g4.
 *   2. Análisis Sintáctico — usa el parser generado por ANTLR para construir el árbol.
 *   3. Construcción y visualización del AST — estructura jerárquica del programa.
 *   4. Análisis Semántico — tabla de símbolos, verificación de tipos, ámbitos, etc.
 *   5. Generación de Código Intermedio (TAC) — representación independiente de la máquina.
 *   6. Optimización — elimina código muerto, propaga constantes, simplifica expresiones y subexpresiones comunes
 *
 * Cada fase puede detener la compilación si encuentra errores.
 */

public class App {

    // Colores ANSI: verde = exito, amarillo = warnings, rojo = errores.
    // Se desactivan si la variable de entorno NO_COLOR esta definida.
    private static final boolean COLOR = System.getenv("NO_COLOR") == null;
    private static final String VERDE    = COLOR ? "\u001B[32m" : "";
    private static final String AMARILLO = COLOR ? "\u001B[33m" : "";
    private static final String ROJO     = COLOR ? "\u001B[31m" : "";
    private static final String RESET    = COLOR ? "\u001B[0m"  : "";

    private static void ok(String msg)   { System.out.println(VERDE    + msg + RESET); }
    private static void warn(String msg) { System.out.println(AMARILLO + msg + RESET); }
    private static void err(String msg)  { System.out.println(ROJO     + msg + RESET); }

    public static void main(String[] args) {

        if (args.length != 1) {
            System.out.println("Uso: java -jar compilador.jar <archivo.cpp>");
            return;
        }

        try {

            String archivo = args[0];

            // Nombre base (sin extension) para todos los archivos de salida
            String nombreBase = Paths.get(archivo).getFileName().toString();
            if (nombreBase.contains(".")) {
                nombreBase = nombreBase.substring(0, nombreBase.lastIndexOf('.'));
            }

            System.out.println("Iniciando compilacion de: " + archivo);
            System.out.println("============================================================");

            /**
             * ============================================================
             * 1. ANALISIS LEXICO
             * ============================================================
             *
             * El lexer convierte caracteres a tokens.
             * ANTLR genera automáticamente MiLenguajeLexer a partir de las
             * reglas léxicas definidas en la sección LEXER de MiLenguaje.g4.
             *
             * Aquí también se instala un "ErrorListener" para capturar los
             * errores que reporta ANTLR (tokens mal formados). Además, cada
             * token de tipo OTRO (carácter no reconocido) se informa como
             * error léxico, y se genera la tabla de tokens del programa
             * (se muestra por consola y se guarda en <nombre>_tokens.txt).
             */

            CharStream input = CharStreams.fromFileName(archivo, StandardCharsets.UTF_8);
            MiLenguajeLexer lexer = new MiLenguajeLexer(input);

            List<String> erroresLexicos = new ArrayList<>();

            // Se reemplazan los listeners por uno propio para acumular errores
            lexer.removeErrorListeners();
            lexer.addErrorListener(new BaseErrorListener() {
                @Override
                public void syntaxError(Recognizer<?, ?> recognizer,
                                        Object offendingSymbol,
                                        int line,
                                        int charPositionInLine,
                                        String msg,
                                        RecognitionException e) {
                    erroresLexicos.add("Linea " + line + ", columna " + charPositionInLine + ": " + msg);
                }
            });

            CommonTokenStream tokens = new CommonTokenStream(lexer);
            tokens.fill();

            int cantidadTokens = 0;
            for (Token t : tokens.getTokens()) {
                if (t.getType() != Token.EOF) cantidadTokens++;
            }

            // La regla OTRO de la gramatica captura cualquier caracter que no
            // pertenece al lenguaje: cada uno es un error lexico.
            for (Token t : tokens.getTokens()) {
                if (t.getType() == MiLenguajeLexer.OTRO) {
                    erroresLexicos.add("Linea " + t.getLine() + ", columna " + t.getCharPositionInLine()
                            + ": caracter no reconocido '" + t.getText() + "'");
                }
            }

            System.out.println("\n=== 1. ANALISIS LEXICO ===");

            String archivoTokens = nombreBase + "_tokens.txt";
            String tablaTokens = construirTablaTokens(tokens, lexer);
            System.out.println(tablaTokens);
            try (PrintWriter pw = new PrintWriter(archivoTokens, StandardCharsets.UTF_8)) {
                pw.println(tablaTokens);
            }
            System.out.println("   Tabla de tokens guardada en: " + archivoTokens);

            if (!erroresLexicos.isEmpty()) {
                err("ERRORES LEXICOS:");
                erroresLexicos.forEach(e -> err("  " + e));
                err("Compilacion detenida debido a errores lexicos.");
                return;
            }

            ok(" Analisis lexico completado sin errores.");
            System.out.println("   Tokens procesados: " + cantidadTokens);

            /**
             * ============================================================
             * 2. ANALISIS SINTACTICO
             * ============================================================
             *
             * El parser toma los tokens del lexer y verifica que cumplan
             * la gramática definida en MiLenguaje.g4 (sección PARSER).
             *
             * Si la secuencia de tokens no coincide con ninguna producción,
             * se genera un error sintáctico.
             *
             * El resultado exitoso es un árbol de análisis (ParseTree).
             */

            System.out.println("\n=== 2. ANALISIS SINTACTICO ===");

            MiLenguajeParser parser = new MiLenguajeParser(tokens);

            List<String> erroresSintacticos = new ArrayList<>();

            // Listener para errores sintácticos
            parser.removeErrorListeners();
            parser.addErrorListener(new BaseErrorListener() {
                @Override
                public void syntaxError(Recognizer<?, ?> recognizer,
                                        Object offendingSymbol,
                                        int line,
                                        int charPositionInLine,
                                        String msg,
                                        RecognitionException e) {
                    erroresSintacticos.add("Linea " + line + ", columna " + charPositionInLine + ": " + msg);
                }
            });

            // Regla inicial de la gramática: "programa"
            MiLenguajeParser.ProgramaContext arbol = parser.programa();

            if (!erroresSintacticos.isEmpty()) {
                err("ERRORES SINTACTICOS:");
                erroresSintacticos.forEach(e -> err("  " + e));
                err("Compilacion detenida debido a errores sintacticos.");
                return;
            }

            ok(" Analisis sintactico completado sin errores.");
            System.out.println("   Arbol sintactico generado correctamente");

            /**
             * ============================================================
             * 3. VISUALIZACION DEL AST
             * ============================================================
             *
             * El AST (Árbol de Sintaxis Abstracta) representa la estructura
             * jerárquica del programa. ANTLR genera un árbol concreto (ParseTree),
             * y aquí se muestra gráficamente usando TreeViewer.
             */

            System.out.println("\n=== 3. VISUALIZACION DEL AST ===");
            mostrarArbol(arbol, parser);
            System.out.println("   Ventana del arbol sintactico abierta");

            /**
             * ============================================================
             * 4. ANALISIS SEMANTICO
             * ============================================================
             *
             * El visitor SemanticAnalyzer recorre el AST y construye:
             *   - Tabla de símbolos (variables, funciones, tipos, ámbitos)
             *   - Verificación de tipos
             *   - Detección de variables no declaradas
             *   - Detección de redeclaraciones
             *   - Validación de asignaciones y de break/continue dentro de bucles
             *   - Warnings por variables declaradas y no usadas
             *
             * Si encuentra errores semánticos, la compilación se detiene.
             */

            System.out.println("\n=== 4. ANALISIS SEMANTICO ===");

            SemanticAnalyzer analyzer = new SemanticAnalyzer();
            analyzer.visit(arbol);

            System.out.println("   Tabla de simbolos construida:");
            analyzer.getTablaSimbolos().imprimirTabla();

            // Errores semanticos
            if (analyzer.hayErrores()) {
                err("ERRORES SEMANTICOS:");
                for (SemanticError e : analyzer.getErrores()) {
                    err("   Error: " + e.getMensaje());
                }

                if (analyzer.hayAdvertencias()) {
                    warn("WARNINGS SEMANTICOS:");
                    for (SemanticError w : analyzer.getAdvertencias()) {
                        warn("   Warning: " + w.getMensaje());
                    }
                }

                err("Compilacion detenida debido a errores semanticos.");
                return;
            }

            // Solo warnings (sin errores)
            if (analyzer.hayAdvertencias()) {
                warn("WARNINGS SEMANTICOS:");
                for (SemanticError w : analyzer.getAdvertencias()) {
                    warn("   Warning: " + w.getMensaje());
                }
                warn("   El codigo tiene warnings, pero se puede continuar.");
            }

            ok(" Analisis semantico completado sin errores.");

            /**
             * ============================================================
             * 5. GENERACION DE CODIGO INTERMEDIO (TAC)
             * ============================================================
             *
             * El visitor CodigoTresDir transforma el AST en instrucciones
             * de tres direcciones (Three Address Code).
             *
             */

            System.out.println("\n=== 5. GENERACION DE CODIGO INTERMEDIO ===");
            System.out.println(" Iniciando recorrido del AST con CodigoTresDir...");

            CodigoTresDir generador = new CodigoTresDir();
            generador.visit(arbol);

            generador.imprimir();

            String archivoSalida = nombreBase + "_codigo_intermedio.txt";

            try (PrintWriter pw = new PrintWriter(archivoSalida, StandardCharsets.UTF_8)) {
                pw.println("// Codigo de tres direcciones generado");
                for (String linea : generador.getLineas()) {
                    pw.println(linea);
                }
            }

            System.out.println("  Codigo intermedio guardado en: " + archivoSalida);

            /**
             * ============================================================
             * 6. OPTIMIZACION
             * ============================================================
             *
             * El Optimizador aplica varias pasadas sobre el TAC:
             *
             *   - Propagación de constantes
             *   - Eliminación de código muerto
             *   - Simplificación algebraica
             *   - Eliminación de subexpresiones comunes
             *
             * Cada pasada genera un archivo para inspección.
             */

            System.out.println("\n=== 6. OPTIMIZACION DE CODIGO ===");
            System.out.println("   Aplicando optimizaciones al codigo intermedio...");

            Optimizador optimizador = new Optimizador(generador);
            // Pasan nombreBase para que guarde un archivo por cada pasada:
            //   {nombreBase}_optimizacion_pasada_1.txt, _pasada_2.txt, etc.
            optimizador.optimizar(nombreBase);

            ok("Optimizacion completada:");
            System.out.printf("   Instrucciones originales:  %d%n", optimizador.getCantidadOriginal());
            System.out.printf("   Instrucciones optimizadas: %d%n", optimizador.getCantidadOptimizada());
            System.out.printf("   Instrucciones eliminadas:  %d%n", optimizador.getCantidadEliminadas());
            System.out.printf("   Reduccion de codigo:       %.2f%%%n", optimizador.getPorcentajeReduccion());
            System.out.printf("   Pasadas ejecutadas:        %d%n", optimizador.getCantidadPasadas());
            System.out.println();
            System.out.println("   Detalle por pasada:");
            System.out.println("   +---------+----------+----------+-----------+");
            System.out.println("   | Pasada  |  Antes   | Despues  | Eliminadas|");
            System.out.println("   +---------+----------+----------+-----------+");
            int pasadaNum = 1;
            int elimPrev = Integer.MAX_VALUE;
            for (int[] stat : optimizador.getEstadisticasPorPasada()) {
                int antes = stat[0], despues = stat[1], elim = stat[2];
                String tendencia = "";
                if (pasadaNum > 1) {
                    tendencia = elim < elimPrev ? " (menor)" : elim == 0 ? " (punto fijo)" : " (igual)";
                }
                System.out.printf("   | Pasada %d | %-8d | %-8d | %-9d |%s%n",
                    pasadaNum, antes, despues, elim, tendencia);
                elimPrev = elim;
                pasadaNum++;
            }
            System.out.println("   +---------+----------+----------+-----------+");

            System.out.println();
            optimizador.imprimir();

            String archivoOptimizado = nombreBase + "_codigo_optimizado.txt";

            try (PrintWriter pwOpt = new PrintWriter(archivoOptimizado, StandardCharsets.UTF_8)) {
                pwOpt.println("// Codigo optimizado generado");
                for (String linea : optimizador.getLineas()) {
                    pwOpt.println(linea);
                }
            }

            System.out.println("  Codigo optimizado guardado en: " + archivoOptimizado);

            /**
             * ============================================================
             * 7. RESUMEN DE COMPILACION
             * ============================================================
             *
             * Se imprimen estadísticas útiles:
             *   - Tokens procesados
             *   - Símbolos en tabla
             *   - Instrucciones TAC generadas
             *   - Instrucciones eliminadas por optimización
             *
             * Si todo salió bien: compilación exitosa.
             */

            System.out.println("\n=== 7. RESUMEN DE COMPILACION ===");
            System.out.println("   Archivo procesado:         " + archivo);
            System.out.println("   Tokens analizados:         " + cantidadTokens);
            System.out.println("   Simbolos en tabla:         " + contarSimbolos(analyzer));
            System.out.println("   Instrucciones generadas:   " + optimizador.getCantidadOriginal());
            System.out.println("   Instrucciones optimizadas: " + optimizador.getCantidadOptimizada());
            System.out.println("   Tabla de tokens:           " + archivoTokens);
            System.out.println("   Archivo codigo intermedio: " + archivoSalida);
            System.out.println("   Archivo codigo optimizado: " + archivoOptimizado);
            ok("    COMPILACION Y OPTIMIZACION EXITOSA!");

        } catch (IOException e) {
            err("Error al leer archivo: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Error inesperado:");
            e.printStackTrace(System.out);
        }
    }

    /**
     * Construye la tabla de tokens (numero, tipo, lexema, linea, columna)
     * a partir del flujo de tokens ya procesado por el lexer.
     */
    private static String construirTablaTokens(CommonTokenStream tokens, Lexer lexer) {
        StringBuilder sb = new StringBuilder();
        String sep = "   +------+----------------+----------------------+-------+---------+";
        sb.append("   TABLA DE TOKENS\n").append(sep).append('\n');
        sb.append(String.format("   | %-4s | %-14s | %-20s | %-5s | %-7s |%n",
                "NUM", "TIPO", "LEXEMA", "LINEA", "COLUMNA"));
        sb.append(sep).append('\n');
        int n = 1;
        for (Token t : tokens.getTokens()) {
            if (t.getType() == Token.EOF) continue;
            String tipo = lexer.getVocabulary().getSymbolicName(t.getType());
            String lexema = t.getText().replace("\n", "\\n");
            if (lexema.length() > 20) lexema = lexema.substring(0, 17) + "...";
            sb.append(String.format("   | %-4d | %-14s | %-20s | %-5d | %-7d |%n",
                    n++, tipo, lexema, t.getLine(), t.getCharPositionInLine()));
        }
        sb.append(sep);
        return sb.toString();
    }

    private static int contarSimbolos(SemanticAnalyzer analyzer) {
        int count = 0;
        for (Scope scope : analyzer.getTablaSimbolos().getHistorial()) {
            count += scope.getSimbolos().size();
        }
        return count;
    }

    private static void mostrarArbol(ParseTree tree, Parser parser) {
        JFrame frame = new JFrame("Arbol Sintactico");
        TreeViewer viewer = new TreeViewer(Arrays.asList(parser.getRuleNames()), tree);
        viewer.setScale(1.2);
        frame.add(new JScrollPane(viewer));
        frame.setSize(1200, 800);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }
}