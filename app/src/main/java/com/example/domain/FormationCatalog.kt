package com.example.domain

/** Single positional slot on a normalized pitch (0f..1f left->right, 0f=attacking top -> 1f=GK bottom). */
data class FormationSlot(
    val slotIndex: Int,
    val positionCode: String,
    val label: String,
    val pitchX: Float,
    val pitchY: Float,
    val line: String // GK, DEF, MID, FWD
)

data class FormationTemplate(
    val code: String,
    val displayName: String,
    val summary: String,
    val slots: List<FormationSlot>
)

/**
 * Complete catalog of popular football formations + dynamic Custom Formation generator.
 * Pitch coordinates: X in [0.10..0.90] (LB left -> RB right), Y in [0.12..0.88] (ST top -> GK bottom).
 */
object FormationCatalog {

    val allCodes: List<String> = listOf(
        "4-3-3", "4-4-2", "4-2-3-1", "3-4-3", "3-5-2",
        "4-1-4-1", "4-5-1", "5-3-2", "5-4-1", "4-3-2-1", "Custom"
    )

    private fun slot(idx: Int, code: String, label: String, x: Float, y: Float, line: String) =
        FormationSlot(idx, code, label, x, y, line)

    private fun row(
        startIdx: Int,
        codes: List<Pair<String, String>>,
        y: Float,
        line: String,
        padX: Float = 0.14f
    ): List<FormationSlot> {
        val count = codes.size
        if (count == 1) {
            return listOf(slot(startIdx, codes[0].first, codes[0].second, 0.50f, y, line))
        }
        val span = 1f - padX * 2f
        return codes.mapIndexed { i, (c, l) ->
            val x = padX + span * (i.toFloat() / (count - 1).toFloat())
            slot(startIdx + i, c, l, x, y, line)
        }
    }

    val templates: List<FormationTemplate> = listOf(
        FormationTemplate(
            code = "4-3-3",
            displayName = "4-3-3",
            summary = "Classic wingers & single pivot",
            slots = buildList {
                add(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
                addAll(row(1, listOf("LB" to "Left Back", "CB" to "Centre Back", "CB" to "Centre Back", "RB" to "Right Back"), 0.70f, "DEF"))
                addAll(row(5, listOf("CM" to "Central Midfielder", "CDM" to "Defensive Midfielder", "CM" to "Central Midfielder"), 0.48f, "MID", 0.22f))
                // Slightly drop CDM to hold pivot shape
                this[6] = this[6].copy(pitchY = 0.54f)
                addAll(row(8, listOf("LW" to "Left Winger", "ST" to "Striker", "RW" to "Right Winger"), 0.20f, "FWD", 0.18f))
                this[9] = this[9].copy(pitchY = 0.15f)
            }
        ),
        FormationTemplate(
            code = "4-4-2",
            displayName = "4-4-2",
            summary = "Balanced two-striker classic",
            slots = buildList {
                add(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
                addAll(row(1, listOf("LB" to "Left Back", "CB" to "Centre Back", "CB" to "Centre Back", "RB" to "Right Back"), 0.70f, "DEF"))
                addAll(row(5, listOf("LM" to "Left Midfielder", "CM" to "Central Midfielder", "CM" to "Central Midfielder", "RM" to "Right Midfielder"), 0.45f, "MID"))
                addAll(row(9, listOf("ST" to "Striker", "ST" to "Striker"), 0.18f, "FWD", 0.34f))
            }
        ),
        FormationTemplate(
            code = "4-2-3-1",
            displayName = "4-2-3-1",
            summary = "Double pivot & #10 playmaker",
            slots = buildList {
                add(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
                addAll(row(1, listOf("LB" to "Left Back", "CB" to "Centre Back", "CB" to "Centre Back", "RB" to "Right Back"), 0.71f, "DEF"))
                addAll(row(5, listOf("CDM" to "Defensive Midfielder", "CDM" to "Defensive Midfielder"), 0.55f, "MID", 0.34f))
                addAll(row(7, listOf("LAM" to "Left Attacking Mid", "CAM" to "Attacking Midfielder", "RAM" to "Right Attacking Mid"), 0.35f, "MID", 0.18f))
                add(slot(10, "ST", "Striker", 0.50f, 0.15f, "FWD"))
            }
        ),
        FormationTemplate(
            code = "3-4-3",
            displayName = "3-4-3",
            summary = "High-pressing back three",
            slots = buildList {
                add(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
                addAll(row(1, listOf("LCB" to "Left Centre Back", "CB" to "Centre Back", "RCB" to "Right Centre Back"), 0.70f, "DEF", 0.24f))
                addAll(row(4, listOf("LM" to "Left Wing-Mid", "CM" to "Central Midfielder", "CM" to "Central Midfielder", "RM" to "Right Wing-Mid"), 0.46f, "MID"))
                addAll(row(8, listOf("LW" to "Left Winger", "ST" to "Striker", "RW" to "Right Winger"), 0.18f, "FWD", 0.20f))
                this[9] = this[9].copy(pitchY = 0.14f)
            }
        ),
        FormationTemplate(
            code = "3-5-2",
            displayName = "3-5-2",
            summary = "Wing-backs & midfield overload",
            slots = buildList {
                add(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
                addAll(row(1, listOf("LCB" to "Left Centre Back", "CB" to "Centre Back", "RCB" to "Right Centre Back"), 0.72f, "DEF", 0.24f))
                add(slot(4, "LWB", "Left Wing Back", 0.12f, 0.52f, "MID"))
                addAll(row(5, listOf("CM" to "Central Midfielder", "CDM" to "Defensive Midfielder", "CM" to "Central Midfielder"), 0.44f, "MID", 0.30f))
                this[6] = this[6].copy(pitchY = 0.52f)
                add(slot(8, "RWB", "Right Wing Back", 0.88f, 0.52f, "MID"))
                addAll(row(9, listOf("ST" to "Striker", "ST" to "Striker"), 0.18f, "FWD", 0.34f))
            }
        ),
        FormationTemplate(
            code = "4-1-4-1",
            displayName = "4-1-4-1",
            summary = "Compact block with anchor",
            slots = buildList {
                add(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
                addAll(row(1, listOf("LB" to "Left Back", "CB" to "Centre Back", "CB" to "Centre Back", "RB" to "Right Back"), 0.72f, "DEF"))
                add(slot(5, "CDM", "Defensive Midfielder", 0.50f, 0.55f, "MID"))
                addAll(row(6, listOf("LM" to "Left Midfielder", "CM" to "Central Midfielder", "CM" to "Central Midfielder", "RM" to "Right Midfielder"), 0.36f, "MID"))
                add(slot(10, "ST", "Striker", 0.50f, 0.15f, "FWD"))
            }
        ),
        FormationTemplate(
            code = "4-5-1",
            displayName = "4-5-1",
            summary = "Five-player midfield control",
            slots = buildList {
                add(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
                addAll(row(1, listOf("LB" to "Left Back", "CB" to "Centre Back", "CB" to "Centre Back", "RB" to "Right Back"), 0.71f, "DEF"))
                addAll(row(5, listOf("LM" to "Left Midfielder", "CM" to "Central Midfielder", "CDM" to "Defensive Midfielder", "CM" to "Central Midfielder", "RM" to "Right Midfielder"), 0.44f, "MID", 0.11f))
                this[7] = this[7].copy(pitchY = 0.50f)
                add(slot(10, "ST", "Striker", 0.50f, 0.16f, "FWD"))
            }
        ),
        FormationTemplate(
            code = "5-3-2",
            displayName = "5-3-2",
            summary = "Rock-solid back five",
            slots = buildList {
                add(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
                addAll(row(1, listOf("LWB" to "Left Wing Back", "LCB" to "Left Centre Back", "CB" to "Centre Back", "RCB" to "Right Centre Back", "RWB" to "Right Wing Back"), 0.69f, "DEF", 0.10f))
                this[1] = this[1].copy(pitchY = 0.63f)
                this[5] = this[5].copy(pitchY = 0.63f)
                addAll(row(6, listOf("CM" to "Central Midfielder", "CM" to "Central Midfielder", "CM" to "Central Midfielder"), 0.43f, "MID", 0.24f))
                addAll(row(9, listOf("ST" to "Striker", "ST" to "Striker"), 0.18f, "FWD", 0.34f))
            }
        ),
        FormationTemplate(
            code = "5-4-1",
            displayName = "5-4-1",
            summary = "Ultra-compact counter shape",
            slots = buildList {
                add(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
                addAll(row(1, listOf("LWB" to "Left Wing Back", "LCB" to "Left Centre Back", "CB" to "Centre Back", "RCB" to "Right Centre Back", "RWB" to "Right Wing Back"), 0.70f, "DEF", 0.10f))
                this[1] = this[1].copy(pitchY = 0.64f)
                this[5] = this[5].copy(pitchY = 0.64f)
                addAll(row(6, listOf("LM" to "Left Midfielder", "CM" to "Central Midfielder", "CM" to "Central Midfielder", "RM" to "Right Midfielder"), 0.44f, "MID"))
                add(slot(10, "ST", "Striker", 0.50f, 0.16f, "FWD"))
            }
        ),
        FormationTemplate(
            code = "4-3-2-1",
            displayName = "4-3-2-1",
            summary = "Christmas tree narrow attack",
            slots = buildList {
                add(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
                addAll(row(1, listOf("LB" to "Left Back", "CB" to "Centre Back", "CB" to "Centre Back", "RB" to "Right Back"), 0.72f, "DEF"))
                addAll(row(5, listOf("CM" to "Central Midfielder", "CDM" to "Defensive Midfielder", "CM" to "Central Midfielder"), 0.52f, "MID", 0.22f))
                addAll(row(8, listOf("LAM" to "Left Inside Forward", "RAM" to "Right Inside Forward"), 0.32f, "MID", 0.33f))
                add(slot(10, "ST", "Striker", 0.50f, 0.14f, "FWD"))
            }
        )
    )

    fun byCode(code: String, customDef: Int = 4, customMid: Int = 4, customFwd: Int = 2): FormationTemplate {
        val exact = templates.firstOrNull { it.code.equals(code, ignoreCase = true) }
        if (exact != null) return exact
        return buildCustom(customDef, customMid, customFwd)
    }

    /** Parses strings like "4-2-2-2" or "3-4-1-2" or defaults to 4-4-2 custom layout. */
    fun parseCustomOrTemplate(formationCode: String): FormationTemplate {
        val exact = templates.firstOrNull { it.code.equals(formationCode, ignoreCase = true) }
        if (exact != null) return exact
        val parts = formationCode.split("-").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..6 }
        if (parts.sum() == 10 && parts.size in 2..4) {
            return buildCustomFromLines(parts)
        }
        return buildCustom(4, 4, 2)
    }

    fun buildCustom(defCount: Int, midCount: Int, fwdCount: Int): FormationTemplate {
        val safeDef = defCount.coerceIn(1, 6)
        val safeMid = midCount.coerceIn(1, 6)
        val safeFwd = (10 - safeDef - safeMid).coerceIn(1, 5)
        val adjustedMid = (10 - safeDef - safeFwd).coerceIn(1, 6)
        return buildCustomFromLines(listOf(safeDef, adjustedMid, safeFwd))
    }

    private fun buildCustomFromLines(counts: List<Int>): FormationTemplate {
        val code = counts.joinToString("-")
        val yPositions = when (counts.size) {
            2 -> listOf(0.62f, 0.28f)
            3 -> listOf(0.69f, 0.45f, 0.18f)
            else -> listOf(0.72f, 0.52f, 0.33f, 0.15f)
        }
        val slots = mutableListOf(slot(0, "GK", "Goalkeeper", 0.50f, 0.88f, "GK"))
        var nextIdx = 1
        counts.forEachIndexed { lineIdx, count ->
            val lineType = when {
                lineIdx == 0 -> "DEF"
                lineIdx == counts.lastIndex -> "FWD"
                else -> "MID"
            }
            val posPairs = (0 until count).map { i ->
                when (lineType) {
                    "DEF" -> when {
                        count == 1 -> "CB" to "Centre Back"
                        i == 0 -> "LB" to "Left Back"
                        i == count - 1 -> "RB" to "Right Back"
                        else -> "CB" to "Centre Back"
                    }
                    "FWD" -> when {
                        count == 1 -> "ST" to "Striker"
                        count == 2 -> "ST" to "Striker"
                        i == 0 -> "LW" to "Left Winger"
                        i == count - 1 -> "RW" to "Right Winger"
                        else -> "ST" to "Striker"
                    }
                    else -> when {
                        count == 1 -> "CM" to "Central Midfielder"
                        lineIdx == 1 && counts.size == 4 -> "CDM" to "Defensive Midfielder"
                        lineIdx == 2 && counts.size == 4 -> "CAM" to "Attacking Midfielder"
                        i == 0 && count >= 4 -> "LM" to "Left Midfielder"
                        i == count - 1 && count >= 4 -> "RM" to "Right Midfielder"
                        else -> "CM" to "Central Midfielder"
                    }
                }
            }
            slots.addAll(row(nextIdx, posPairs, yPositions[lineIdx], lineType))
            nextIdx += count
        }
        return FormationTemplate(code = code, displayName = "$code (Custom)", summary = "Custom tactical shape", slots = slots)
    }

    val allPositionCodes: List<String> = listOf(
        "GK", "LB", "LCB", "CB", "RCB", "RB", "LWB", "RWB",
        "CDM", "LM", "CM", "RM", "LAM", "CAM", "RAM",
        "LW", "ST", "CF", "RW"
    )

    fun isGoalkeeper(positionCode: String): Boolean =
        positionCode.equals("GK", ignoreCase = true)

    fun broadPositionFromSlot(positionCode: String): String = when (positionCode.uppercase()) {
        "GK" -> "GK"
        "LB", "LCB", "CB", "RCB", "RB", "LWB", "RWB", "DEF" -> "DEF"
        "LW", "RW", "ST", "CF", "FWD" -> "FWD"
        else -> "MID"
    }
}
