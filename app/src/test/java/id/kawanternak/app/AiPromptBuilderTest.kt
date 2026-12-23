package id.kawanternak.app

import id.kawanternak.app.data.db.SpeciesSeeds
import id.kawanternak.app.domain.AiPromptBuilder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPromptBuilderTest {
    @Test
    fun fishOnlyProfileDoesNotLeakRabbitOrCattleTerms() {
        val fish = SpeciesSeeds.defaults().first { it.code == SpeciesSeeds.FISH }.copy(isActive = true)
        val prompt = AiPromptBuilder.buildSystemPrompt(
            language = "id",
            currency = "IDR",
            weightUnit = "kg",
            activeProfiles = listOf(fish),
            locations = emptyList(),
            openSacks = emptyList(),
            aliases = emptyList()
        )
        assertTrue(prompt.contains("FISH"))
        assertFalse(prompt.contains("RABBIT:"))
        assertFalse(prompt.contains("CATTLE_BUFFALO:"))
    }
}
