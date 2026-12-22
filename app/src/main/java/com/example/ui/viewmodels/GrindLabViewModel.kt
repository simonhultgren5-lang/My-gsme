package com.example.ui.viewmodels

import androidx.lifecycle.ViewModel
import com.example.data.models.GrindSimParams
import com.example.data.models.GrindSimResult
import com.example.data.models.LootItem
import com.example.data.models.RarityTier
import com.example.data.repository.GrindSimulatorEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class GrindLabUiState(
    val params: GrindSimParams = GrindSimParams(),
    val simResult: GrindSimResult = GrindSimulatorEngine.simulate(GrindSimParams()),
    val playerLevel: Int = 55,
    val magicFindPercent: Float = 25f,
    val smartLootEnabled: Boolean = true,
    val pityStacks: Int = 0,
    val totalRolls: Int = 0,
    val latestDrop: LootItem? = null,
    val recentDrops: List<LootItem> = emptyList()
)

class GrindLabViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GrindLabUiState())
    val uiState: StateFlow<GrindLabUiState> = _uiState.asStateFlow()

    fun updateDropRate(rate: Float) {
        updateParams { copy(baseDropRatePercent = rate) }
    }

    fun updatePityThreshold(runs: Int) {
        updateParams { copy(pityThresholdRuns = runs) }
    }

    fun updateRunDuration(minutes: Float) {
        updateParams { copy(avgRunMinutes = minutes) }
    }

    fun updateSessionMinutes(minutes: Float) {
        updateParams { copy(sessionMinutes = minutes) }
    }

    fun updatePowerGain(gain: Float) {
        updateParams { copy(targetPowerGainPercent = gain) }
    }

    private fun updateParams(transform: GrindSimParams.() -> GrindSimParams) {
        _uiState.update { state ->
            val updated = state.params.transform()
            state.copy(
                params = updated,
                simResult = GrindSimulatorEngine.simulate(updated)
            )
        }
    }

    fun updatePlayerLevel(level: Int) {
        _uiState.update { it.copy(playerLevel = level.coerceIn(1, 100)) }
    }

    fun updateMagicFind(mf: Float) {
        _uiState.update { it.copy(magicFindPercent = mf) }
    }

    fun toggleSmartLoot(enabled: Boolean) {
        _uiState.update { it.copy(smartLootEnabled = enabled) }
    }

    fun rollEncounter() {
        _uiState.update { state ->
            val item = GrindSimulatorEngine.rollLoot(
                magicFindPercent = state.magicFindPercent,
                pityStacks = state.pityStacks,
                smartLootEnabled = state.smartLootEnabled,
                playerLevel = state.playerLevel
            )
            val resetPity = item.rarity == RarityTier.UNIQUE || item.rarity == RarityTier.MYTHIC
            state.copy(
                latestDrop = item,
                recentDrops = (listOf(item) + state.recentDrops).take(8),
                totalRolls = state.totalRolls + 1,
                pityStacks = if (resetPity) 0 else state.pityStacks + 1
            )
        }
    }

    fun clearRollHistory() {
        _uiState.update {
            it.copy(latestDrop = null, recentDrops = emptyList(), totalRolls = 0, pityStacks = 0)
        }
    }
}
