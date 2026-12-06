package com.compilador;

import com.compilador.codigoIntermedio.Instruccion;
import com.compilador.optimizacion.Optimizador;

import org.junit.Test;
import org.junit.Before;
import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tests de convergencia del Optimizador.
 *
 * Verifican que:
 *   1. Se alcanza el punto fijo real (máximo de iteraciones útiles).
 *   2. Cada pasada elimina igual o menos instrucciones que la anterior.
 *   3. La última pasada siempre tiene 0 eliminaciones (condición de parada).
 *   4. Programas con optimizaciones en cadena requieren múltiples pasadas.
 */
public class OptimizadorTest {

    // =========================================================================
    // HELPER: construye un programa mínimo envuelto en func_main
    // =========================================================================

    /**
     * Envuelve instrucciones en la estructura mínima de un programa válido.
     * Permite que el optimizador identifique correctamente globales vs locales.
     */
    private List<Instruccion> envolverEnMain(List<Instruccion> cuerpo) {
        List<Instruccion> prog = new ArrayList<>();
        prog.add(Instruccion.etiqueta("PROGRAMA_INICIO"));
        prog.add(Instruccion.etiqueta("func_main"));
        prog.addAll(cuerpo);
        prog.add(Instruccion.etiqueta("PROGRAMA_FIN"));
        return prog;
    }

    // =========================================================================
    // TEST 1: PUNTO FIJO — re-optimizar el resultado no cambia nada
    // =========================================================================

    /**
     * Verifica que al optimizar el resultado ya optimizado se obtienen
     * exactamente 0 eliminaciones (punto fijo alcanzado).
     *
     * Si este test falla significa que el optimizador NO llegó al máximo
     * de iteraciones y dejó trabajo pendiente.
     */
    @Test
    public void testPuntoFijoAlcanzado() {
        // Programa con constant folding + código muerto + temporales muertos
        List<Instruccion> cuerpo = Arrays.asList(
            Instruccion.declare("x", "int"),
            Instruccion.declare("y", "int"),
            Instruccion.binaria("t1", "10", "+", "5"),   // fold → t1 = 15
            Instruccion.binaria("t2", "t1", "*", "2"),   // con t1=15 → t2 = 30
            Instruccion.asignar("x", "t2"),
            Instruccion.saltoIncond("FINAL"),
            Instruccion.etiqueta("CODIGO_MUERTO"),       // nunca se llega
            Instruccion.binaria("t3", "99", "+", "1"),
            Instruccion.asignar("y", "t3"),
            Instruccion.etiqueta("FINAL"),
            Instruccion.retorno("x")
        );

        // Primera optimización
        Optimizador opt1 = new Optimizador(envolverEnMain(cuerpo));
        List<Instruccion> resultado1 = opt1.optimizar();

        // Segunda optimización sobre el resultado ya optimizado
        Optimizador opt2 = new Optimizador(resultado1);
        opt2.optimizar();

        // Verificar punto fijo
        assertEquals(
            "Re-optimizar el resultado debe eliminar 0 instrucciones (punto fijo no alcanzado)",
            0,
            opt2.getCantidadEliminadas()
        );

        assertEquals(
            "El contenido no debe cambiar al re-optimizar",
            opt1.getCantidadOptimizada(),
            opt2.getCantidadOptimizada()
        );
    }

    // =========================================================================
    // TEST 2: CONVERGENCIA DECRECIENTE — cada pasada hace menos que la anterior
    // =========================================================================

    /**
     * Verifica que la cantidad de instrucciones eliminadas por pasada
     * es no-creciente: elimPasada[i] >= elimPasada[i+1].
     *
     * Esto confirma que el optimizador converge hacia el punto fijo
     * y no oscila ni crece.
     */
    @Test
    public void testConvergenciaDecreciente() {
        // Programa diseñado para requerir varias pasadas:
        // - Pasada 1: constant folding (cambia contenido, no elimina líneas)
        // - Pasada 2: dead code tras goto (elimina bloque unreachable)
        // - Pasada 3: temporales muertos que quedaron expuestos
        // - Pasada N: punto fijo (0 eliminaciones)
        List<Instruccion> cuerpo = Arrays.asList(
            Instruccion.declare("resultado", "int"),
            Instruccion.declare("temp", "int"),
            Instruccion.binaria("t1", "3", "+", "7"),    // fold → 10
            Instruccion.binaria("t2", "t1", "*", "4"),   // con t1 propagado → 40
            Instruccion.binaria("t3", "t2", "-", "8"),   // con t2 propagado → 32
            Instruccion.asignar("resultado", "t3"),
            Instruccion.saltoIncond("FIN"),
            Instruccion.etiqueta("UNREACHABLE"),          // bloque muerto
            Instruccion.binaria("t4", "100", "+", "200"),
            Instruccion.asignar("temp", "t4"),
            Instruccion.etiqueta("FIN"),
            Instruccion.retorno("resultado")
        );

        Optimizador opt = new Optimizador(envolverEnMain(cuerpo));
        opt.optimizar();

        List<int[]> stats = opt.getEstadisticasPorPasada();

        // Debe haber más de 1 pasada
        assertTrue(
            "Debe ejecutarse más de 1 pasada para este programa",
            stats.size() > 1
        );

        // Cada pasada elimina <= que la anterior
        for (int i = 1; i < stats.size(); i++) {
            int elimAnterior = stats.get(i - 1)[2];
            int elimActual   = stats.get(i)[2];
            assertTrue(
                String.format(
                    "Pasada %d eliminó %d instrucciones pero la pasada %d ya había eliminado solo %d. " +
                    "La convergencia debe ser decreciente.",
                    i + 1, elimActual, i, elimAnterior
                ),
                elimActual <= elimAnterior
            );
        }
    }

    // =========================================================================
    // TEST 3: ÚLTIMA PASADA CON CERO ELIMINACIONES
    // =========================================================================

    /**
     * La última pasada registrada SIEMPRE debe tener 0 eliminaciones.
     * Esa es exactamente la condición de parada del algoritmo:
     * se ejecutó una pasada completa sin producir ningún cambio.
     */
    @Test
    public void testUltimaPasadaCeroEliminaciones() {
        List<Instruccion> cuerpo = Arrays.asList(
            Instruccion.declare("x", "int"),
            Instruccion.binaria("t1", "5", "+", "5"),
            Instruccion.asignar("x", "t1"),
            Instruccion.retorno("x")
        );

        Optimizador opt = new Optimizador(envolverEnMain(cuerpo));
        opt.optimizar();

        List<int[]> stats = opt.getEstadisticasPorPasada();
        assertFalse("Debe haber al menos una pasada", stats.isEmpty());

        int[] ultimaPasada = stats.get(stats.size() - 1);
        assertEquals(
            "La última pasada debe tener 0 eliminaciones (punto fijo)",
            0,
            ultimaPasada[2]  // [2] = eliminadasEnPasada
        );
    }

    // =========================================================================
    // TEST 4: MÚLTIPLES PASADAS NECESARIAS (cadena de optimizaciones)
    // =========================================================================

    /**
     * Verifica que un programa con optimizaciones en cadena efectivamente
     * requiere más de 1 pasada para converger.
     *
     * La cadena es:
     *   Pasada 1 → constant folding cambia t1=5+3 a t1=8 (sin eliminar líneas)
     *   Pasada 2 → t1 ahora es temporal con valor constante, se propaga y elimina
     *   Pasada N → punto fijo
     *
     * Con la condición antigua (solo tamaño) el loop para después de la pasada 1
     * porque el tamaño no cambió, dejando el trabajo incompleto.
     * Con la condición nueva (contenido) continúa hasta el punto fijo real.
     */
    @Test
    public void testCadenaNecesitaMultiplesPasadas() {
        List<Instruccion> cuerpo = Arrays.asList(
            Instruccion.declare("resultado", "int"),
            // Cadena: t1 se puede doblar en 2 pasadas
            Instruccion.binaria("t1", "4", "+", "6"),    // pasada 1: t1 = 10
            Instruccion.binaria("t2", "t1", "+", "0"),   // pasada 1: t2 = t1+0 = 10
            Instruccion.binaria("t3", "t2", "*", "3"),   // pasada 2: t3 = 10*3 = 30
            Instruccion.asignar("resultado", "t3"),
            Instruccion.retorno("resultado")
        );

        Optimizador opt = new Optimizador(envolverEnMain(cuerpo));
        opt.optimizar();

        assertTrue(
            "Un programa con cadena de optimizaciones debe requerir más de 1 pasada",
            opt.getCantidadPasadas() > 1
        );

        // Y la cantidad final debe ser menor que la original
        assertTrue(
            "El optimizador debe eliminar al menos 1 instrucción",
            opt.getCantidadEliminadas() > 0
        );
    }

    // =========================================================================
    // TEST 5: PROGRAMA SIN NADA QUE OPTIMIZAR — converge sin eliminar nada
    // =========================================================================

    /**
     * Un programa verdaderamente óptimo (sin nada que eliminar ni folding posible)
     * debe terminar con la última pasada en 0 eliminaciones.
     *
     * Nota: puede tomar 1 o 2 pasadas dependiendo de si el optimizador descubre
     * algo en la primera (ej: DECLAREs de variables locales sin uso posterior).
     * Lo importante es que CONVERGE y la última pasada no cambia nada.
     */
    @Test
    public void testProgramaYaOptimoConverge() {
        // Programa sin expresiones constantes, sin código muerto, sin temporales
        // x es global para que su DECLARE se conserve y no haya nada que eliminar
        List<Instruccion> instrucciones = Arrays.asList(
            Instruccion.etiqueta("PROGRAMA_INICIO"),
            Instruccion.declare("x", "int"),       // global — siempre se conserva
            Instruccion.etiqueta("func_main"),
            Instruccion.asignar("x", "42"),
            Instruccion.retorno("x"),
            Instruccion.etiqueta("PROGRAMA_FIN")
        );

        Optimizador opt = new Optimizador(instrucciones);
        opt.optimizar();

        // Puede tomar 1 o 2 pasadas - lo importante es que converge
        assertTrue(
            "Un programa sin nada que optimizar debe terminar en 1 o 2 pasadas",
            opt.getCantidadPasadas() >= 1 && opt.getCantidadPasadas() <= 2
        );

        // Ninguna pasada debe eliminar instrucciones
        assertEquals(
            "No debe haber ninguna eliminación",
            0,
            opt.getCantidadEliminadas()
        );

        // Verificación general: última pasada siempre en 0
        List<int[]> stats = opt.getEstadisticasPorPasada();
        assertEquals(
            "La última pasada debe tener 0 eliminaciones (punto fijo)",
            0,
            stats.get(stats.size() - 1)[2]
        );
    }

    // =========================================================================
    // TEST 6: CÓDIGO MUERTO ELIMINA INSTRUCCIONES
    // =========================================================================

    /**
     * Verifica que la eliminación de código muerto (después de goto)
     * funciona y reduce la cantidad de instrucciones.
     */
    @Test
    public void testEliminacionCodigoMuerto() {
        List<Instruccion> cuerpo = Arrays.asList(
            Instruccion.declare("x", "int"),
            Instruccion.asignar("x", "1"),
            Instruccion.saltoIncond("FIN"),
            Instruccion.etiqueta("MUERTO"),         // nunca se alcanza
            Instruccion.asignar("x", "999"),        // instrucción muerta
            Instruccion.etiqueta("FIN"),
            Instruccion.retorno("x")
        );

        Optimizador opt = new Optimizador(envolverEnMain(cuerpo));
        opt.optimizar();

        assertTrue(
            "El bloque de código muerto debe ser eliminado",
            opt.getCantidadEliminadas() > 0
        );
    }

    // =========================================================================
    // TEST 7: CONSTANT FOLDING REDUCE INSTRUCCIONES
    // =========================================================================

    /**
     * Verifica que expresiones con solo literales se evalúan en tiempo de
     * compilación, eliminando los temporales intermedios.
     */
    @Test
    public void testConstantFoldingEliminaTemporales() {
        List<Instruccion> cuerpo = Arrays.asList(
            Instruccion.declare("x", "int"),
            Instruccion.binaria("t1", "10", "+", "5"),   // → t1 = 15
            Instruccion.binaria("t2", "15", "*", "2"),   // → t2 = 30
            Instruccion.asignar("x", "t2"),              // x = 30 (t2 muerto)
            Instruccion.retorno("x")
        );

        int original = envolverEnMain(cuerpo).size();

        Optimizador opt = new Optimizador(envolverEnMain(cuerpo));
        opt.optimizar();

        assertTrue(
            "Constant folding debe reducir instrucciones (original=" + original +
            ", optimizado=" + opt.getCantidadOptimizada() + ")",
            opt.getCantidadOptimizada() < original
        );
    }

    // =========================================================================
    // TEST 8: TAMAÑO DECRECE O SE MANTIENE EN CADA PASADA (nunca crece)
    // =========================================================================

    /**
     * La cantidad de instrucciones al final de cada pasada debe ser
     * <= a la del inicio de esa misma pasada. El optimizador nunca
     * puede aumentar el tamaño del código.
     */
    @Test
    public void testTamanioNuncaCrecePorPasada() {
        List<Instruccion> cuerpo = Arrays.asList(
            Instruccion.declare("a", "int"),
            Instruccion.declare("b", "int"),
            Instruccion.declare("c", "int"),
            Instruccion.binaria("t1", "2", "+", "2"),
            Instruccion.binaria("t2", "t1", "*", "3"),
            Instruccion.binaria("t3", "10", "-", "4"),
            Instruccion.asignar("a", "t1"),
            Instruccion.asignar("b", "t2"),
            Instruccion.asignar("c", "t3"),
            Instruccion.saltoIncond("FIN"),
            Instruccion.etiqueta("UNREACHABLE"),
            Instruccion.asignar("a", "0"),
            Instruccion.etiqueta("FIN"),
            Instruccion.retorno("a")
        );

        Optimizador opt = new Optimizador(envolverEnMain(cuerpo));
        opt.optimizar();

        for (int i = 0; i < opt.getEstadisticasPorPasada().size(); i++) {
            int[] stat = opt.getEstadisticasPorPasada().get(i);
            int antes    = stat[0];
            int despues  = stat[1];
            int eliminadas = stat[2];

            assertTrue(
                "Pasada " + (i + 1) + ": el tamaño no puede crecer " +
                "(antes=" + antes + ", despues=" + despues + ")",
                despues <= antes
            );
            assertEquals(
                "Pasada " + (i + 1) + ": eliminadas debe ser antes - despues",
                antes - despues,
                eliminadas
            );
        }
    }
}
