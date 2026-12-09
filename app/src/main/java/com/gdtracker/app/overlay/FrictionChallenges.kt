package com.gdtracker.app.overlay

import kotlin.random.Random

data class MathProblem(
    val expression: String,
    val answer: Int
)

object FrictionChallenges {

    private val mindfulnessStatements = listOf(
        "I choose intentional focus over mindless scrolling right now because my long term goals and mental clarity matter more than five fleeting minutes of distraction.",
        "Every minute I reclaim from my screen builds stronger self discipline and brings me closer to completing the meaningful work that truly deserves my full attention.",
        "Pausing before I unlock this app reminds me that I control my attention and I will use these five extra minutes with clear purpose and restraint."
    )

    fun generateMathProblems(count: Int = 3): List<MathProblem> {
        return List(count) {
            val a = Random.nextInt(11, 24)
            val b = Random.nextInt(4, 12)
            val c = Random.nextInt(12, 48)
            val useSubtraction = Random.nextBoolean()
            if (useSubtraction) {
                val answer = (a * b) - c
                MathProblem(expression = "($a × $b) - $c", answer = answer)
            } else {
                val answer = (a * b) + c
                MathProblem(expression = "($a × $b) + $c", answer = answer)
            }
        }
    }

    fun pickMindfulnessStatement(): String =
        mindfulnessStatements[Random.nextInt(mindfulnessStatements.size)]

    fun wordCount(text: String): Int =
        text.trim().split(Regex("\\s+")).count { it.isNotBlank() }

    fun normalizeForMatch(text: String): String =
        text.trim().replace(Regex("\\s+"), " ")
}
