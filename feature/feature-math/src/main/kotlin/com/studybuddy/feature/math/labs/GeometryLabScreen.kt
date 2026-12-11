package com.studybuddy.feature.math.labs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.mathlabs.AngleType
import com.studybuddy.core.domain.model.mathlabs.GeometryQuestion
import com.studybuddy.core.domain.model.mathlabs.SymmetryShape
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.components.AvatarCompanionBanner
import com.studybuddy.core.ui.components.StudyBuddyCard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun GeometryLabScreen(
    onNavigateBack: () -> Unit,
    viewModel: GeometryLabViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GeometryLabContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeometryLabContent(
    state: GeometryLabState,
    onIntent: (GeometryLabIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreUiR.string.math_lab_geometry_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (!state.isComplete && state.totalRounds > 0) {
                        Text(
                            text = stringResource(
                                CoreUiR.string.math_lab_progress,
                                state.index + 1,
                                state.totalRounds,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state.isComplete) {
            LabCompleteOverlay(
                correctCount = state.correctCount,
                totalRounds = state.totalRounds,
                sessionPoints = state.sessionPoints,
                onPlayAgain = { onIntent(GeometryLabIntent.PlayAgain) },
                onBack = onNavigateBack,
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }

        val question = state.currentQuestion ?: return@Scaffold
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LinearProgressIndicator(
                    progress = { (state.index + 1).toFloat() / state.totalRounds.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )

                val (mood, message) = labCompanionMood(state.feedback, state.streak)
                AvatarCompanionBanner(mood = mood, message = message, compact = true)

                when (question) {
                    is GeometryQuestion.AreaPerimeter -> AreaPerimeterCard(
                        question = question,
                        isAnswered = state.isAnswered,
                        onPick = { onIntent(GeometryLabIntent.PickNumber(it)) },
                    )
                    is GeometryQuestion.AngleClassify -> AngleClassifyCard(
                        question = question,
                        isAnswered = state.isAnswered,
                        onPick = { onIntent(GeometryLabIntent.PickAngle(it)) },
                    )
                    is GeometryQuestion.SymmetryCheck -> SymmetryCheckCard(
                        question = question,
                        isAnswered = state.isAnswered,
                        onPick = { onIntent(GeometryLabIntent.PickSymmetry(it)) },
                    )
                    is GeometryQuestion.MetricConversion -> MetricConversionCard(
                        question = question,
                        isAnswered = state.isAnswered,
                        onPick = { onIntent(GeometryLabIntent.PickNumber(it)) },
                    )
                }

                if (state.isAnswered) {
                    LabFeedbackCard(
                        feedback = state.feedback,
                        answerText = resolveGeometryAnswerText(question),
                        onNext = { onIntent(GeometryLabIntent.Next) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AreaPerimeterCard(
    question: GeometryQuestion.AreaPerimeter,
    isAnswered: Boolean,
    onPick: (Int) -> Unit,
) {
    val unitSuffix = if (question.askArea) "cm²" else "cm"
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(
                    if (question.askArea) {
                        CoreUiR.string.geometry_prompt_area
                    } else {
                        CoreUiR.string.geometry_prompt_perimeter
                    },
                    question.width,
                    question.height,
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            DotGridRectangleCanvas(
                widthUnits = question.width,
                heightUnits = question.height,
                highlightArea = question.askArea,
            )

            Text(
                text = "${question.width} cm × ${question.height} cm",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )

            NumericOptionGrid(
                options = question.options,
                suffix = unitSuffix,
                enabled = !isAnswered,
                onPick = onPick,
            )
        }
    }
}

@Composable
private fun DotGridRectangleCanvas(
    widthUnits: Int,
    heightUnits: Int,
    highlightArea: Boolean,
) {
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = if (highlightArea) 0.28f else 0.08f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val borderColor = if (highlightArea) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
    ) {
        val cell = min(size.width / (widthUnits + 2f), size.height / (heightUnits + 2f))
        val rectW = cell * widthUnits
        val rectH = cell * heightUnits
        val startX = (size.width - rectW) / 2f
        val startY = (size.height - rectH) / 2f

        drawRect(
            color = fillColor,
            topLeft = Offset(startX, startY),
            size = Size(rectW, rectH),
        )

        for (x in 0..widthUnits) {
            val px = startX + x * cell
            drawLine(
                color = gridColor,
                start = Offset(px, startY),
                end = Offset(px, startY + rectH),
                strokeWidth = 2f,
            )
        }
        for (y in 0..heightUnits) {
            val py = startY + y * cell
            drawLine(
                color = gridColor,
                start = Offset(startX, py),
                end = Offset(startX + rectW, py),
                strokeWidth = 2f,
            )
        }

        drawRect(
            color = borderColor,
            topLeft = Offset(startX, startY),
            size = Size(rectW, rectH),
            style = Stroke(width = if (highlightArea) 4.5f else 8f),
        )
    }
}

@Composable
private fun AngleClassifyCard(
    question: GeometryQuestion.AngleClassify,
    isAnswered: Boolean,
    onPick: (AngleType) -> Unit,
) {
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(CoreUiR.string.geometry_prompt_angle),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            AngleCanvas(degrees = question.degrees)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AngleType.entries.forEach { type ->
                    FilledTonalButton(
                        onClick = { onPick(type) },
                        enabled = !isAnswered,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                    ) {
                        Text(
                            text = stringResource(angleLabelRes(type)),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AngleCanvas(degrees: Int) {
    val rayColor = MaterialTheme.colorScheme.primary
    val arcColor = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = Modifier.size(190.dp)) {
        val vertex = Offset(size.width * 0.42f, size.height * 0.78f)
        val rayLen = size.minDimension * 0.56f
        val baseEnd = Offset(vertex.x + rayLen, vertex.y)
        val rad = degrees * PI / 180.0
        val secondEnd = Offset(
            x = vertex.x + (rayLen * cos(rad)).toFloat(),
            y = vertex.y - (rayLen * sin(rad)).toFloat(),
        )

        if (degrees == 90) {
            val box = rayLen * 0.22f
            drawRect(
                color = arcColor,
                topLeft = Offset(vertex.x, vertex.y - box),
                size = Size(box, box),
                style = Stroke(width = 4f),
            )
        } else {
            val arcR = rayLen * 0.34f
            drawArc(
                color = arcColor,
                startAngle = -degrees.toFloat(),
                sweepAngle = degrees.toFloat(),
                useCenter = false,
                topLeft = Offset(vertex.x - arcR, vertex.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 5f, cap = StrokeCap.Round),
            )
        }

        drawLine(rayColor, vertex, baseEnd, strokeWidth = 8f, cap = StrokeCap.Round)
        drawLine(rayColor, vertex, secondEnd, strokeWidth = 8f, cap = StrokeCap.Round)
        drawCircle(arcColor, radius = 7f, center = vertex)
    }
}

@Composable
private fun SymmetryCheckCard(
    question: GeometryQuestion.SymmetryCheck,
    isAnswered: Boolean,
    onPick: (Boolean) -> Unit,
) {
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(CoreUiR.string.geometry_prompt_symmetry),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            SymmetryCanvas(shape = question.shape, axisVertical = question.axisVertical)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalButton(
                    onClick = { onPick(true) },
                    enabled = !isAnswered,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                ) {
                    Text(
                        text = stringResource(CoreUiR.string.geometry_yes_symmetrical),
                        fontWeight = FontWeight.Bold,
                    )
                }
                FilledTonalButton(
                    onClick = { onPick(false) },
                    enabled = !isAnswered,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                ) {
                    Text(
                        text = stringResource(CoreUiR.string.geometry_no_symmetrical),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SymmetryCanvas(
    shape: SymmetryShape,
    axisVertical: Boolean,
) {
    val fill = MaterialTheme.colorScheme.primaryContainer
    val stroke = MaterialTheme.colorScheme.primary
    val axisColor = MaterialTheme.colorScheme.error

    Canvas(modifier = Modifier.size(185.dp)) {
        val w = size.width
        val h = size.height
        val path = buildSymmetryPath(shape, w, h)
        drawPath(path = path, color = fill)
        drawPath(path = path, color = stroke, style = Stroke(width = 5f))

        val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
        if (axisVertical) {
            drawLine(
                color = axisColor,
                start = Offset(w / 2f, 8f),
                end = Offset(w / 2f, h - 8f),
                strokeWidth = 5f,
                pathEffect = dash,
            )
        } else {
            drawLine(
                color = axisColor,
                start = Offset(8f, h / 2f),
                end = Offset(w - 8f, h / 2f),
                strokeWidth = 5f,
                pathEffect = dash,
            )
        }
    }
}

private fun buildSymmetryPath(
    shape: SymmetryShape,
    w: Float,
    h: Float,
): Path = Path().apply {
    when (shape) {
        SymmetryShape.SQUARE -> {
            moveTo(w * 0.22f, h * 0.22f)
            lineTo(w * 0.78f, h * 0.22f)
            lineTo(w * 0.78f, h * 0.78f)
            lineTo(w * 0.22f, h * 0.78f)
            close()
        }
        SymmetryShape.DIAMOND -> {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.82f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.86f)
            lineTo(w * 0.18f, h * 0.50f)
            close()
        }
        SymmetryShape.HEART -> {
            moveTo(w * 0.50f, h * 0.80f)
            cubicTo(w * 0.12f, h * 0.56f, w * 0.14f, h * 0.20f, w * 0.36f, h * 0.22f)
            cubicTo(w * 0.44f, h * 0.22f, w * 0.50f, h * 0.30f, w * 0.50f, h * 0.36f)
            cubicTo(w * 0.50f, h * 0.30f, w * 0.56f, h * 0.22f, w * 0.64f, h * 0.22f)
            cubicTo(w * 0.86f, h * 0.20f, w * 0.88f, h * 0.56f, w * 0.50f, h * 0.80f)
            close()
        }
        SymmetryShape.BUTTERFLY -> {
            moveTo(w * 0.50f, h * 0.36f)
            cubicTo(w * 0.20f, h * 0.12f, w * 0.12f, h * 0.44f, w * 0.36f, h * 0.52f)
            cubicTo(w * 0.14f, h * 0.66f, w * 0.28f, h * 0.86f, w * 0.50f, h * 0.64f)
            cubicTo(w * 0.72f, h * 0.86f, w * 0.86f, h * 0.66f, w * 0.64f, h * 0.52f)
            cubicTo(w * 0.88f, h * 0.44f, w * 0.80f, h * 0.12f, w * 0.50f, h * 0.36f)
            close()
        }
        SymmetryShape.RIGHT_ARROW -> {
            moveTo(w * 0.16f, h * 0.38f)
            lineTo(w * 0.54f, h * 0.38f)
            lineTo(w * 0.54f, h * 0.22f)
            lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.54f, h * 0.78f)
            lineTo(w * 0.54f, h * 0.62f)
            lineTo(w * 0.16f, h * 0.62f)
            close()
        }
        SymmetryShape.LETTER_L -> {
            moveTo(w * 0.26f, h * 0.18f)
            lineTo(w * 0.44f, h * 0.18f)
            lineTo(w * 0.44f, h * 0.66f)
            lineTo(w * 0.78f, h * 0.66f)
            lineTo(w * 0.78f, h * 0.82f)
            lineTo(w * 0.26f, h * 0.82f)
            close()
        }
        SymmetryShape.SCALENE_TRIANGLE -> {
            moveTo(w * 0.20f, h * 0.78f)
            lineTo(w * 0.34f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.78f)
            close()
        }
        SymmetryShape.CRESCENT -> {
            moveTo(w * 0.68f, h * 0.18f)
            cubicTo(w * 0.22f, h * 0.20f, w * 0.22f, h * 0.80f, w * 0.68f, h * 0.82f)
            cubicTo(w * 0.46f, h * 0.72f, w * 0.46f, h * 0.28f, w * 0.68f, h * 0.18f)
            close()
        }
    }
}

@Composable
private fun MetricConversionCard(
    question: GeometryQuestion.MetricConversion,
    isAnswered: Boolean,
    onPick: (Int) -> Unit,
) {
    StudyBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(CoreUiR.string.geometry_prompt_metric),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = "${question.promptValue} ${question.fromUnit.symbol} = ? ${question.toUnit.symbol}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = "📏 ${question.ruleHint}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }

            NumericOptionGrid(
                options = question.options,
                suffix = question.toUnit.symbol,
                enabled = !isAnswered,
                onPick = onPick,
            )
        }
    }
}

@Composable
private fun NumericOptionGrid(
    options: List<Int>,
    suffix: String,
    enabled: Boolean,
    onPick: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { value ->
                    FilledTonalButton(
                        onClick = { onPick(value) },
                        enabled = enabled,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                    ) {
                        Text(
                            text = "$value $suffix",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun resolveGeometryAnswerText(question: GeometryQuestion): String = when (question) {
    is GeometryQuestion.AreaPerimeter -> {
        val unit = if (question.askArea) "cm²" else "cm"
        stringResource(CoreUiR.string.fractions_correct_answer, "${question.correctAnswer} $unit")
    }
    is GeometryQuestion.AngleClassify -> {
        val label = stringResource(angleLabelRes(question.correctType))
        stringResource(CoreUiR.string.fractions_correct_answer, "$label (${question.degrees}°)")
    }
    is GeometryQuestion.SymmetryCheck -> {
        val label = stringResource(
            if (question.isSymmetrical) {
                CoreUiR.string.geometry_yes_symmetrical
            } else {
                CoreUiR.string.geometry_no_symmetrical
            },
        )
        stringResource(CoreUiR.string.fractions_correct_answer, label)
    }
    is GeometryQuestion.MetricConversion -> {
        stringResource(
            CoreUiR.string.fractions_correct_answer,
            "${question.correctAnswer} ${question.toUnit.symbol}",
        )
    }
}

private fun angleLabelRes(type: AngleType): Int = when (type) {
    AngleType.ACUTE -> CoreUiR.string.geometry_angle_acute
    AngleType.RIGHT -> CoreUiR.string.geometry_angle_right
    AngleType.OBTUSE -> CoreUiR.string.geometry_angle_obtuse
}
