package com.studybuddy.core.domain.model.mathlabs

import kotlin.random.Random

enum class AngleType {
    ACUTE,
    RIGHT,
    OBTUSE,
}

enum class SymmetryShape {
    HEART,
    BUTTERFLY,
    SQUARE,
    RIGHT_ARROW,
    LETTER_L,
    SCALENE_TRIANGLE,
    DIAMOND,
    CRESCENT,
}

enum class MetricUnit(val symbol: String) {
    CENTIMETER("cm"),
    METER("m"),
    GRAM("g"),
    KILOGRAM("kg"),
    MILLILITER("mL"),
    LITER("L"),
}

sealed interface GeometryQuestion {
    val id: String

    data class AreaPerimeter(
        override val id: String,
        val width: Int,
        val height: Int,
        val askArea: Boolean,
        val correctAnswer: Int,
        val options: List<Int>,
    ) : GeometryQuestion

    data class AngleClassify(
        override val id: String,
        val degrees: Int,
        val correctType: AngleType,
    ) : GeometryQuestion

    data class SymmetryCheck(
        override val id: String,
        val shape: SymmetryShape,
        val axisVertical: Boolean,
        val isSymmetrical: Boolean,
    ) : GeometryQuestion

    data class MetricConversion(
        override val id: String,
        val promptValue: Int,
        val fromUnit: MetricUnit,
        val toUnit: MetricUnit,
        val correctAnswer: Int,
        val options: List<Int>,
        val ruleHint: String,
    ) : GeometryQuestion
}

/**
 * Pure-Kotlin generator for Grade 2-4 Geometry & Canadian Metric Measurement practice:
 * - Dot-grid Area & Perimeter (rectangles)
 * - Angles (Acute < 90°, Right = 90°, Obtuse > 90°)
 * - Line of Symmetry (vertical & horizontal mirror-fold checks)
 * - Canadian Metric Unit Conversions (cm/m, g/kg, mL/L)
 */
object GeometryMeasurementEngine {

    const val DEFAULT_SESSION_SIZE = 8

    private data class SymmetryTemplate(
        val shape: SymmetryShape,
        val axisVertical: Boolean,
        val isSymmetrical: Boolean,
    )

    private val symmetryTemplates = listOf(
        SymmetryTemplate(SymmetryShape.HEART, axisVertical = true, isSymmetrical = true),
        SymmetryTemplate(SymmetryShape.HEART, axisVertical = false, isSymmetrical = false),
        SymmetryTemplate(SymmetryShape.BUTTERFLY, axisVertical = true, isSymmetrical = true),
        SymmetryTemplate(SymmetryShape.SQUARE, axisVertical = true, isSymmetrical = true),
        SymmetryTemplate(SymmetryShape.SQUARE, axisVertical = false, isSymmetrical = true),
        SymmetryTemplate(SymmetryShape.RIGHT_ARROW, axisVertical = false, isSymmetrical = true),
        SymmetryTemplate(SymmetryShape.RIGHT_ARROW, axisVertical = true, isSymmetrical = false),
        SymmetryTemplate(SymmetryShape.LETTER_L, axisVertical = true, isSymmetrical = false),
        SymmetryTemplate(SymmetryShape.SCALENE_TRIANGLE, axisVertical = true, isSymmetrical = false),
        SymmetryTemplate(SymmetryShape.DIAMOND, axisVertical = true, isSymmetrical = true),
        SymmetryTemplate(SymmetryShape.CRESCENT, axisVertical = false, isSymmetrical = true),
        SymmetryTemplate(SymmetryShape.CRESCENT, axisVertical = true, isSymmetrical = false),
    )

    fun generateSession(
        count: Int = DEFAULT_SESSION_SIZE,
        random: Random = Random.Default,
    ): List<GeometryQuestion> {
        val results = mutableListOf<GeometryQuestion>()
        repeat(count) { idx ->
            val question = when (idx % 4) {
                0 -> generateAreaPerimeter(idx, askArea = (idx / 4) % 2 == 0, random = random)
                1 -> generateAngle(idx, random)
                2 -> generateSymmetry(idx, random)
                else -> generateMetricConversion(idx, random)
            }
            results.add(question)
        }
        return results.shuffled(random)
    }

    fun generateAreaPerimeter(
        index: Int = 0,
        askArea: Boolean = true,
        random: Random = Random.Default,
    ): GeometryQuestion.AreaPerimeter {
        val width = random.nextInt(2, 7)
        val height = random.nextInt(2, 6)
        val area = width * height
        val perimeter = 2 * (width + height)
        val correct = if (askArea) area else perimeter
        val distractors = if (askArea) {
            listOf(perimeter, width + height, area + width, (area - height).coerceAtLeast(1))
        } else {
            listOf(area, width + height, perimeter + 2, (perimeter - 2).coerceAtLeast(1))
        }
        return GeometryQuestion.AreaPerimeter(
            id = "geo_ap_${index}_${width}x${height}_$askArea",
            width = width,
            height = height,
            askArea = askArea,
            correctAnswer = correct,
            options = buildOptions(correct, distractors, random),
        )
    }

    fun generateAngle(
        index: Int = 0,
        random: Random = Random.Default,
    ): GeometryQuestion.AngleClassify {
        val type = AngleType.entries[random.nextInt(AngleType.entries.size)]
        val degrees = when (type) {
            AngleType.ACUTE -> listOf(30, 40, 45, 55, 65).random(random)
            AngleType.RIGHT -> 90
            AngleType.OBTUSE -> listOf(110, 120, 130, 140, 150).random(random)
        }
        return GeometryQuestion.AngleClassify(
            id = "geo_ang_${index}_$degrees",
            degrees = degrees,
            correctType = classifyAngle(degrees),
        )
    }

    fun classifyAngle(degrees: Int): AngleType = when {
        degrees < 90 -> AngleType.ACUTE
        degrees == 90 -> AngleType.RIGHT
        else -> AngleType.OBTUSE
    }

    fun generateSymmetry(
        index: Int = 0,
        random: Random = Random.Default,
    ): GeometryQuestion.SymmetryCheck {
        val template = symmetryTemplates.random(random)
        return GeometryQuestion.SymmetryCheck(
            id = "geo_sym_${index}_${template.shape.name}_${template.axisVertical}",
            shape = template.shape,
            axisVertical = template.axisVertical,
            isSymmetrical = template.isSymmetrical,
        )
    }

    fun generateMetricConversion(
        index: Int = 0,
        random: Random = Random.Default,
    ): GeometryQuestion.MetricConversion {
        return when (random.nextInt(6)) {
            0 -> {
                val meters = random.nextInt(1, 9)
                val cm = meters * 100
                GeometryQuestion.MetricConversion(
                    id = "geo_met_${index}_m2cm_$meters",
                    promptValue = meters,
                    fromUnit = MetricUnit.METER,
                    toUnit = MetricUnit.CENTIMETER,
                    correctAnswer = cm,
                    options = buildOptions(cm, listOf(meters * 10, meters * 1000, cm + 100), random),
                    ruleHint = "1 m = 100 cm",
                )
            }
            1 -> {
                val meters = random.nextInt(2, 10)
                val cm = meters * 100
                GeometryQuestion.MetricConversion(
                    id = "geo_met_${index}_cm2m_$cm",
                    promptValue = cm,
                    fromUnit = MetricUnit.CENTIMETER,
                    toUnit = MetricUnit.METER,
                    correctAnswer = meters,
                    options = buildOptions(
                        meters,
                        listOf(meters * 10, meters + 1, (meters - 1).coerceAtLeast(1)),
                        random,
                    ),
                    ruleHint = "100 cm = 1 m",
                )
            }
            2 -> {
                val kg = random.nextInt(1, 7)
                val g = kg * 1000
                GeometryQuestion.MetricConversion(
                    id = "geo_met_${index}_kg2g_$kg",
                    promptValue = kg,
                    fromUnit = MetricUnit.KILOGRAM,
                    toUnit = MetricUnit.GRAM,
                    correctAnswer = g,
                    options = buildOptions(g, listOf(kg * 100, kg * 10, g + 1000), random),
                    ruleHint = "1 kg = 1000 g",
                )
            }
            3 -> {
                val kg = random.nextInt(2, 8)
                val g = kg * 1000
                GeometryQuestion.MetricConversion(
                    id = "geo_met_${index}_g2kg_$g",
                    promptValue = g,
                    fromUnit = MetricUnit.GRAM,
                    toUnit = MetricUnit.KILOGRAM,
                    correctAnswer = kg,
                    options = buildOptions(kg, listOf(kg * 10, kg * 100, kg + 1), random),
                    ruleHint = "1000 g = 1 kg",
                )
            }
            4 -> {
                val liters = random.nextInt(1, 7)
                val ml = liters * 1000
                GeometryQuestion.MetricConversion(
                    id = "geo_met_${index}_l2ml_$liters",
                    promptValue = liters,
                    fromUnit = MetricUnit.LITER,
                    toUnit = MetricUnit.MILLILITER,
                    correctAnswer = ml,
                    options = buildOptions(ml, listOf(liters * 100, liters * 10, ml + 500), random),
                    ruleHint = "1 L = 1000 mL",
                )
            }
            else -> {
                val liters = random.nextInt(2, 8)
                val ml = liters * 1000
                GeometryQuestion.MetricConversion(
                    id = "geo_met_${index}_ml2l_$ml",
                    promptValue = ml,
                    fromUnit = MetricUnit.MILLILITER,
                    toUnit = MetricUnit.LITER,
                    correctAnswer = liters,
                    options = buildOptions(liters, listOf(liters * 10, liters * 100, liters + 2), random),
                    ruleHint = "1000 mL = 1 L",
                )
            }
        }
    }

    private fun buildOptions(
        correct: Int,
        candidates: List<Int>,
        random: Random,
    ): List<Int> {
        val set = linkedSetOf(correct)
        candidates.forEach { c ->
            if (c > 0 && set.size < 4) set.add(c)
        }
        var step = 1
        while (set.size < 4) {
            if (set.size < 4) set.add(correct + step)
            if (correct - step > 0 && set.size < 4) set.add(correct - step)
            step++
        }
        return set.toList().shuffled(random)
    }
}
