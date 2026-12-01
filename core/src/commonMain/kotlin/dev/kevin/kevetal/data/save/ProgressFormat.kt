package dev.kevin.kevetal.data.save

import dev.kevin.kevetal.domain.model.DailyProgress
import dev.kevin.kevetal.domain.model.GameSettings
import dev.kevin.kevetal.domain.model.Progress
import dev.kevin.kevetal.domain.session.SavedRun
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Format de la sauvegarde (version 1). Chaque champ est relu avec tolérance : une valeur absente
 * ou abîmée reprend sa valeur par défaut, jamais de plantage.
 */
object ProgressFormat : SaveFormat<Progress> {
    override val version: Int = 1

    override val migrations: Map<Int, (JsonObject) -> JsonObject> = emptyMap()

    private const val MAX_LEVEL = 100_000L
    private const val MAX_CELLS = 100
    private const val MAX_NOTE = 1022L
    private const val MAX_COUNT = 9_999L
    private const val MAX_DAY = 1_000_000L
    private const val MAX_WRITES = 1_000_000_000_000L

    override fun default(): Progress = Progress()

    override fun sanitize(raw: JsonObject): Progress {
        val defaults = Progress()
        val level = Lenient.int(raw["level"], 1, MAX_LEVEL, 1).toInt()
        val stars =
            (raw["stars"] as? JsonArray)
                .orEmpty()
                .map { Lenient.int(it, 1, 3, 1).toInt() }
                .take(level - 1)
        val settings = raw["settings"] as? JsonObject
        val daily = raw["daily"] as? JsonObject
        return Progress(
            level = level,
            // Les étoiles manquantes (sauvegarde tronquée) valent une étoile : le niveau reste gagné.
            stars = stars + List(level - 1 - stars.size) { 1 },
            run = run(raw["run"]),
            daily =
                DailyProgress(
                    runDay = Lenient.int(daily?.get("runDay"), 0, MAX_DAY, 0),
                    run = run(daily?.get("run")),
                    lastWin = Lenient.int(daily?.get("lastWin"), -1, MAX_DAY, -1),
                    streak = Lenient.int(daily?.get("streak"), 0, MAX_COUNT, 0).toInt(),
                    bestStreak = Lenient.int(daily?.get("bestStreak"), 0, MAX_COUNT, 0).toInt(),
                ),
            settings =
                GameSettings(
                    music = Lenient.num(settings?.get("music"), 0.0, 1.0, defaults.settings.music),
                    sfx = Lenient.num(settings?.get("sfx"), 0.0, 1.0, defaults.settings.sfx),
                    haptics = Lenient.bool(settings?.get("haptics"), defaults.settings.haptics),
                ),
            writes = Lenient.int(raw["writes"], 0, MAX_WRITES, 0),
        )
    }

    private fun run(e: JsonElement?): SavedRun? {
        val o = e as? JsonObject ?: return null
        val text = Lenient.string(o["values"]) ?: return null
        if (text.isEmpty() || text.length > MAX_CELLS || text.any { it !in '0'..'9' }) return null
        val notes =
            (o["notes"] as? JsonArray)
                ?.map { Lenient.int(it, 0, MAX_NOTE, 0).toInt() }
                ?.takeIf { it.size == text.length }
                .orEmpty()
        return SavedRun(
            values = text.map { it - '0' },
            notes = notes,
            hints = Lenient.int(o["hints"], 0, MAX_COUNT, 0).toInt(),
            mistakes = Lenient.int(o["mistakes"], 0, MAX_COUNT, 0).toInt(),
        )
    }

    override fun encode(data: Progress): String =
        buildJsonObject {
            put("version", version)
            put("level", data.level)
            put("stars", JsonArray(data.stars.map { JsonPrimitive(it) }))
            data.run?.let { put("run", encodeRun(it)) }
            put(
                "daily",
                buildJsonObject {
                    put("runDay", data.daily.runDay)
                    data.daily.run?.let { put("run", encodeRun(it)) }
                    put("lastWin", data.daily.lastWin)
                    put("streak", data.daily.streak)
                    put("bestStreak", data.daily.bestStreak)
                },
            )
            put(
                "settings",
                buildJsonObject {
                    put("music", data.settings.music)
                    put("sfx", data.settings.sfx)
                    put("haptics", data.settings.haptics)
                },
            )
            put("writes", data.writes)
        }.toString()

    private fun encodeRun(run: SavedRun): JsonObject =
        buildJsonObject {
            put("values", run.values.joinToString(""))
            put("notes", buildJsonArray { run.notes.forEach { add(JsonPrimitive(it)) } })
            put("hints", run.hints)
            put("mistakes", run.mistakes)
        }
}
