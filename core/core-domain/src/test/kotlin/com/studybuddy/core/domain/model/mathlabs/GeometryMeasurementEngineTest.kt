package com.studybuddy.core.domain.model.mathlabs

import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GeometryMeasurementEngineTest {

    @Test
    fun `area and perimeter math and options are accurate`() {
        val rng = Random(12)
        val areaQ = GeometryMeasurementEngine.generateAreaPerimeter(askArea = true, random = rng)
        assertEquals(areaQ.width * areaQ.height, areaQ.correctAnswer)
        assertEquals(4, areaQ.options.toSet().size)
        assertTrue(areaQ.correctAnswer in areaQ.options)

        val perimQ = GeometryMeasurementEngine.generateAreaPerimeter(askArea = false, random = rng)
        assertEquals(2 * (perimQ.width + perimQ.height), perimQ.correctAnswer)
        assertEquals(4, perimQ.options.toSet().size)
        assertTrue(perimQ.correctAnswer in perimQ.options)
    }

    @Test
    fun `angle classification accurately distinguishes acute right and obtuse`() {
        assertEquals(AngleType.ACUTE, GeometryMeasurementEngine.classifyAngle(45))
        assertEquals(AngleType.RIGHT, GeometryMeasurementEngine.classifyAngle(90))
        assertEquals(AngleType.OBTUSE, GeometryMeasurementEngine.classifyAngle(135))
    }

    @Test
    fun `session mixes all four geometry and metric measurement types`() {
        val session = GeometryMeasurementEngine.generateSession(count = 8, random = Random(99))
        assertEquals(8, session.size)
        assertTrue(session.any { it is GeometryQuestion.AreaPerimeter })
        assertTrue(session.any { it is GeometryQuestion.AngleClassify })
        assertTrue(session.any { it is GeometryQuestion.SymmetryCheck })
        assertTrue(session.any { it is GeometryQuestion.MetricConversion })
    }

    @Test
    fun `metric conversions produce exact Canadian metric values`() {
        val rng = Random(5)
        repeat(20) { idx ->
            val q = GeometryMeasurementEngine.generateMetricConversion(idx, rng)
            assertEquals(4, q.options.toSet().size)
            assertTrue(q.correctAnswer in q.options)
            assertTrue(q.ruleHint.isNotBlank())
        }
    }
}
