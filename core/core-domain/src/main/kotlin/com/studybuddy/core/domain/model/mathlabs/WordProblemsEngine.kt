package com.studybuddy.core.domain.model.mathlabs

import kotlin.random.Random

enum class WordProblemKind {
    ADDITION,
    SUBTRACTION,
    MULTIPLICATION,
    DIVISION,
    TWO_STEP,
}

/**
 * Visual Singapore-style bar model representation for scaffolding a word problem.
 *
 * - [totalLabel]: Label for the full bar (either a number or "?" when finding the whole).
 * - [segments]: Proportional segments inside the bar (e.g. ["24", "18"] or ["6", "6", "6", "6"]).
 */
data class BarModelDiagram(
    val totalLabel: String,
    val segments: List<String>,
)

data class WordProblem(
    val id: String,
    val kind: WordProblemKind,
    val emoji: String,
    val storyEn: String,
    val storyFr: String,
    val storyDe: String,
    val unitEn: String,
    val unitFr: String,
    val unitDe: String,
    val correctAnswer: Int,
    val options: List<Int>,
    val barModel: BarModelDiagram,
    val equationHint: String,
) {
    fun storyFor(locale: String): String = when (locale.lowercase()) {
        "fr" -> storyFr
        "de" -> storyDe
        else -> storyEn
    }

    fun unitFor(locale: String): String = when (locale.lowercase()) {
        "fr" -> unitFr
        "de" -> unitDe
        else -> unitEn
    }
}

/**
 * Pure-Kotlin generator for bilingual (EN / FR / DE) Grade 2-4 Math Word Problems
 * paired with visual Singapore-style Bar Model diagrams.
 */
object WordProblemsEngine {

    const val DEFAULT_SESSION_SIZE = 8

    fun generateSession(
        count: Int = DEFAULT_SESSION_SIZE,
        random: Random = Random.Default,
    ): List<WordProblem> {
        val kinds = listOf(
            WordProblemKind.ADDITION,
            WordProblemKind.SUBTRACTION,
            WordProblemKind.MULTIPLICATION,
            WordProblemKind.DIVISION,
            WordProblemKind.TWO_STEP,
        )
        return List(count) { idx ->
            val kind = kinds[idx % kinds.size]
            generateProblem(kind = kind, index = idx, random = random)
        }.shuffled(random)
    }

    fun generateProblem(
        kind: WordProblemKind,
        index: Int = 0,
        random: Random = Random.Default,
    ): WordProblem = when (kind) {
        WordProblemKind.ADDITION -> buildAddition(index, random)
        WordProblemKind.SUBTRACTION -> buildSubtraction(index, random)
        WordProblemKind.MULTIPLICATION -> buildMultiplication(index, random)
        WordProblemKind.DIVISION -> buildDivision(index, random)
        WordProblemKind.TWO_STEP -> buildTwoStep(index, random)
    }

    private fun buildAddition(
        index: Int,
        random: Random,
    ): WordProblem {
        val a = random.nextInt(14, 48)
        val b = random.nextInt(12, 39)
        val ans = a + b
        return when (random.nextInt(3)) {
            0 -> WordProblem(
                id = "wp_add_${index}_$ans",
                kind = WordProblemKind.ADDITION,
                emoji = "📚",
                storyEn = "Emma read $a pages yesterday and $b pages today. How many pages did she read in all?",
                storyFr = "Emma a lu $a pages hier et $b pages aujourd'hui. Combien de pages a-t-elle lues en tout ?",
                storyDe = "Emma hat gestern $a Seiten und heute $b Seiten gelesen. Wie viele Seiten insgesamt?",
                unitEn = "pages",
                unitFr = "pages",
                unitDe = "Seiten",
                correctAnswer = ans,
                options = buildOptions(ans, listOf(ans - 10, ans + 10, kotlin.math.abs(a - b)), random),
                barModel = BarModelDiagram(totalLabel = "?", segments = listOf("$a", "$b")),
                equationHint = "$a + $b = $ans",
            )
            1 -> WordProblem(
                id = "wp_add_${index}_$ans",
                kind = WordProblemKind.ADDITION,
                emoji = "🍎",
                storyEn = "An orchard picked $a red apples and $b green apples. How many apples altogether?",
                storyFr = "Un verger a cueilli $a pommes rouges et $b pommes vertes. Combien de pommes en tout ?",
                storyDe = "Im Garten wurden $a rote und $b grüne Äpfel gepflückt. Wie viele Äpfel zusammen?",
                unitEn = "apples",
                unitFr = "pommes",
                unitDe = "Äpfel",
                correctAnswer = ans,
                options = buildOptions(ans, listOf(ans - 2, ans + 10, ans - 10), random),
                barModel = BarModelDiagram(totalLabel = "?", segments = listOf("$a", "$b")),
                equationHint = "$a + $b = $ans",
            )
            else -> WordProblem(
                id = "wp_add_${index}_$ans",
                kind = WordProblemKind.ADDITION,
                emoji = "⭐",
                storyEn = "Lucas collected $a hockey cards and received $b more for his birthday. How many now?",
                storyFr = "Lucas avait $a cartes de hockey et en a reçu $b de plus. Combien en a-t-il maintenant ?",
                storyDe = "Lucas hatte $a Sammelkarten und bekam $b dazu. Wie viele Karten hat er jetzt?",
                unitEn = "cards",
                unitFr = "cartes",
                unitDe = "Karten",
                correctAnswer = ans,
                options = buildOptions(ans, listOf(ans + 1, ans - 10, ans + 10), random),
                barModel = BarModelDiagram(totalLabel = "?", segments = listOf("$a", "$b")),
                equationHint = "$a + $b = $ans",
            )
        }
    }

    private fun buildSubtraction(
        index: Int,
        random: Random,
    ): WordProblem {
        val total = random.nextInt(45, 96)
        val taken = random.nextInt(14, total - 10)
        val ans = total - taken
        return when (random.nextInt(2)) {
            0 -> WordProblem(
                id = "wp_sub_${index}_$ans",
                kind = WordProblemKind.SUBTRACTION,
                emoji = "🧁",
                storyEn = "A bakery made $total muffins and sold $taken in the morning. How many muffins are left?",
                storyFr = "Une boulangerie a préparé $total muffins et en a vendu $taken. Combien en reste-t-il ?",
                storyDe = "Eine Bäckerei buk $total Muffins und verkaufte $taken. Wie viele bleiben übrig?",
                unitEn = "muffins",
                unitFr = "muffins",
                unitDe = "Muffins",
                correctAnswer = ans,
                options = buildOptions(ans, listOf(ans + 10, ans - 10, total + taken), random),
                barModel = BarModelDiagram(totalLabel = "$total", segments = listOf("$taken", "?")),
                equationHint = "$total - $taken = $ans",
            )
            else -> WordProblem(
                id = "wp_sub_${index}_$ans",
                kind = WordProblemKind.SUBTRACTION,
                emoji = "🚌",
                storyEn = "A bus started with $total students. $taken got off at the museum. How many stayed?",
                storyFr = "Un bus avait $total élèves. $taken descendent au musée. Combien restent à bord ?",
                storyDe = "Im Schulbus saßen $total Kinder. $taken steigen am Museum aus. Wie viele bleiben drin?",
                unitEn = "students",
                unitFr = "élèves",
                unitDe = "Kinder",
                correctAnswer = ans,
                options = buildOptions(ans, listOf(ans - 2, ans + 10, ans - 10), random),
                barModel = BarModelDiagram(totalLabel = "$total", segments = listOf("$taken", "?")),
                equationHint = "$total - $taken = $ans",
            )
        }
    }

    private fun buildMultiplication(
        index: Int,
        random: Random,
    ): WordProblem {
        val groups = random.nextInt(3, 8)
        val each = random.nextInt(4, 10)
        val ans = groups * each
        return when (random.nextInt(2)) {
            0 -> WordProblem(
                id = "wp_mul_${index}_$ans",
                kind = WordProblemKind.MULTIPLICATION,
                emoji = "🖍️",
                storyEn = "There are $groups boxes with $each crayons in each box. How many crayons in total?",
                storyFr = "Il y a $groups boîtes contenant $each crayons chacune. Combien de crayons en tout ?",
                storyDe = "Es gibt $groups Stifteboxen mit je $each Stiften darin. Wie viele Stifte sind es zusammen?",
                unitEn = "crayons",
                unitFr = "crayons",
                unitDe = "Stifte",
                correctAnswer = ans,
                options = buildOptions(ans, listOf(groups + each, ans + each, (ans - each).coerceAtLeast(1)), random),
                barModel = BarModelDiagram(totalLabel = "?", segments = List(groups) { "$each" }),
                equationHint = "$groups × $each = $ans",
            )
            else -> WordProblem(
                id = "wp_mul_${index}_$ans",
                kind = WordProblemKind.MULTIPLICATION,
                emoji = "🌷",
                storyEn = "Maya planted $groups rows of $each tulips each. How many tulips did she plant?",
                storyFr = "Maya a planté $groups rangées de $each tulipes. Combien de tulipes a-t-elle plantées ?",
                storyDe = "Maya pflanzte $groups Reihen mit je $each Tulpen. Wie viele Tulpen hat sie gepflanzt?",
                unitEn = "tulips",
                unitFr = "tulipes",
                unitDe = "Tulpen",
                correctAnswer = ans,
                options = buildOptions(
                    ans,
                    listOf(groups + each, ans + groups, (ans - groups).coerceAtLeast(1)),
                    random,
                ),
                barModel = BarModelDiagram(totalLabel = "?", segments = List(groups) { "$each" }),
                equationHint = "$groups × $each = $ans",
            )
        }
    }

    private fun buildDivision(
        index: Int,
        random: Random,
    ): WordProblem {
        val shares = random.nextInt(3, 8)
        val ans = random.nextInt(3, 10)
        val total = shares * ans
        return when (random.nextInt(2)) {
            0 -> WordProblem(
                id = "wp_div_${index}_$ans",
                kind = WordProblemKind.DIVISION,
                emoji = "🍪",
                storyEn = "Noah shares $total cookies equally among $shares friends. How many does each get?",
                storyFr = "Noah partage $total biscuits également entre $shares amis. Combien chacun reçoit-il ?",
                storyDe = "Noah teilt $total Kekse gerecht unter $shares Freunden auf. Wie viele bekommt jedes Kind?",
                unitEn = "cookies",
                unitFr = "biscuits",
                unitDe = "Kekse",
                correctAnswer = ans,
                options = buildOptions(ans, listOf(ans + 1, (ans - 1).coerceAtLeast(1), shares), random),
                barModel = BarModelDiagram(totalLabel = "$total", segments = List(shares) { "?" }),
                equationHint = "$total ÷ $shares = $ans",
            )
            else -> WordProblem(
                id = "wp_div_${index}_$ans",
                kind = WordProblemKind.DIVISION,
                emoji = "⚽",
                storyEn = "A gym has $total soccer balls packed equally into $shares bags. How many balls per bag?",
                storyFr = "Un gymnase range $total ballons également dans $shares sacs. Combien de ballons par sac ?",
                storyDe = "Es liegen $total Bälle gleichmäßig in $shares Taschen. Wie viele Bälle pro Tasche?",
                unitEn = "balls",
                unitFr = "ballons",
                unitDe = "Bälle",
                correctAnswer = ans,
                options = buildOptions(ans, listOf(ans + 2, (ans - 1).coerceAtLeast(1), ans + 1), random),
                barModel = BarModelDiagram(totalLabel = "$total", segments = List(shares) { "?" }),
                equationHint = "$total ÷ $shares = $ans",
            )
        }
    }

    private fun buildTwoStep(
        index: Int,
        random: Random,
    ): WordProblem {
        val packs = random.nextInt(2, 6)
        val perPack = random.nextInt(4, 9)
        val extra = random.nextInt(3, 10)
        val addExtra = random.nextBoolean()
        val product = packs * perPack
        val ans = if (addExtra) product + extra else (product - extra).coerceAtLeast(1)

        return if (addExtra) {
            WordProblem(
                id = "wp_two_${index}_$ans",
                kind = WordProblemKind.TWO_STEP,
                emoji = "🎨",
                storyEn = "Chloé buys $packs packs of $perPack stickers, plus $extra extra. How many in total?",
                storyFr = "Chloé achète $packs paquets de $perPack autocollants, plus $extra. Combien en tout ?",
                storyDe = "Chloé kauft $packs Packungen mit je $perPack Stickern plus $extra extra. Wie viele gesamt?",
                unitEn = "stickers",
                unitFr = "autocollants",
                unitDe = "Sticker",
                correctAnswer = ans,
                options = buildOptions(ans, listOf(product, (product - extra).coerceAtLeast(1), ans + perPack), random),
                barModel = BarModelDiagram(
                    totalLabel = "?",
                    segments = List(packs) { "$perPack" } + "+$extra",
                ),
                equationHint = "($packs × $perPack) + $extra = $ans",
            )
        } else {
            val safeExtra = extra.coerceAtMost(product - 2)
            val safeAns = product - safeExtra
            WordProblem(
                id = "wp_two_${index}_$safeAns",
                kind = WordProblemKind.TWO_STEP,
                emoji = "🍓",
                storyEn = "Léo picks $packs baskets of $perPack berries and eats $safeExtra. How many are left?",
                storyFr = "Léo cueille $packs paniers de $perPack baies et mange $safeExtra. Combien en reste ?",
                storyDe = "Léo pflückt $packs Körbe mit je $perPack Beeren und isst $safeExtra. Wie viele bleiben?",
                unitEn = "berries",
                unitFr = "baies",
                unitDe = "Beeren",
                correctAnswer = safeAns,
                options = buildOptions(safeAns, listOf(product, product + safeExtra, safeAns + 2), random),
                barModel = BarModelDiagram(
                    totalLabel = "$packs × $perPack = $product",
                    segments = listOf("$safeExtra", "?"),
                ),
                equationHint = "($packs × $perPack) - $safeExtra = $safeAns",
            )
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
        var offset = 1
        while (set.size < 4) {
            val plus = correct + offset
            if (set.size < 4) set.add(plus)
            val minus = correct - offset
            if (minus > 0 && set.size < 4) set.add(minus)
            offset++
        }
        return set.toList().shuffled(random)
    }
}
