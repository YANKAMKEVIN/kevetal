package dev.kevin.kevetal

import dev.kevin.kevetal.domain.campaign.LevelCodec
import dev.kevin.kevetal.domain.model.GameState
import dev.kevin.kevetal.domain.model.Level
import dev.kevin.kevetal.domain.model.MoveResult
import dev.kevin.kevetal.domain.model.Progress
import dev.kevin.kevetal.domain.repository.ProgressRepository
import dev.kevin.kevetal.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

/** 2 x 2 paniers, tous vides : ligne 1 = 1 + 3 (4), ligne 2 = 2 + 4 (6), colonnes 3 et 7. */
val SQUARE: Level = LevelCodec.decode("###/#13/#24")

/**
 * Trois étals qui se croisent, sans panier offert :
 * ```
 * # # # #
 * # # 1 2
 * # 1 2 4
 * # 3 4 #
 * ```
 */
val CROSS: Level = LevelCodec.decode("####/##12/#124/#34#")

fun cell(
    level: Level,
    x: Int,
    y: Int,
): Int = level.index(x, y)

/** Pose une suite de chiffres (case, chiffre), en échouant si un coup n'est pas accepté. */
fun GameState.put(vararg moves: Pair<Int, Int>): GameState =
    moves.fold(this) { s, (c, d) -> (Rules.place(s, c, d) as MoveResult.Moved).state }

/** Remplit toute la grille avec sa solution. */
fun GameState.solve(): GameState = level.whites.filter { values[it] == 0 }.fold(this) { s, c -> s.put(c to level.solution[c]) }
