package com.studybuddy.feature.conjugation.atelier

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class VerbRepairTest {
    @Test
    fun `elles builds an auxiliary then a participle and a feminine plural ending`() {
        val round = verbRepairs.first()
        assertEquals("Hier, elles sont allé au parc.", round.draftSentence)
        var step = RepairStep.AUXILIARY
        assertEquals(step, round.select(step, "ont"))
        step = round.select(step, "sont")
        assertEquals("Hier, elles sont ___ au parc.", round.sentence(step))
        assertEquals(step, round.select(step, "aller"))
        step = round.select(step, "allé")
        assertEquals("Hier, elles sont allé___ au parc.", round.sentence(step))
        assertEquals(step, round.select(step, "s"))
        step = round.select(step, "es")
        assertEquals("Hier, elles sont allées au parc.", round.sentence(step))
        assertEquals(RepairStep.DONE, step)
    }

    @Test
    fun `every step has one valid choice and keeps the subject visible`() {
        for (round in verbRepairs) {
            for (step in RepairStep.entries) {
                val options = round.options(step)
                assertTrue(round.sentence(step).contains(" ${round.subject} "))
                assertEquals(options.distinct(), options)
                if (step == RepairStep.DONE) {
                    assertNotEquals(round.draftSentence, round.sentence(step))
                    assertTrue(options.isEmpty())
                } else {
                    val advances = options.filter { round.select(step, it) != step }
                    assertEquals(step.ordinal + 1, round.select(step, advances.single()).ordinal)
                }
            }
        }
    }

    @Test
    fun `etre agrees while avoir followed by a direct object does not`() {
        assertEquals(
            listOf(
                "Hier, elles sont allées au parc.",
                "Hier, elle est venue à la fête.",
                "Hier, elles ont choisi un livre.",
                "Hier, ils sont partis en voyage.",
                "Hier, elle a fini le puzzle.",
                "Hier, elles sont parties en voyage.",
            ),
            verbRepairs.map { it.sentence(RepairStep.DONE) },
        )
    }
}
