package id.kawanternak.app.domain

import id.kawanternak.app.data.db.AliasEntity
import id.kawanternak.app.data.db.FeedSackEntity
import id.kawanternak.app.data.db.LocationEntity
import id.kawanternak.app.data.db.SpeciesProfileEntity

/**
 * Membangun system prompt ringkas yang HANYA menyertakan profil spesies aktif milik user.
 * Hemat token dan mencegah AI salah menebak istilah hewan yang tidak dipelihara.
 */
object AiPromptBuilder {
    fun buildSystemPrompt(
        language: String,
        currency: String,
        weightUnit: String,
        activeProfiles: List<SpeciesProfileEntity>,
        locations: List<LocationEntity>,
        openSacks: List<FeedSackEntity>,
        aliases: List<AliasEntity>
    ): String {
        val profileLines = if (activeProfiles.isEmpty()) {
            "- CUSTOM (GROWOUT)"
        } else {
            activeProfiles.joinToString("\n") { p ->
                val name = if (language == "en") p.displayNameEn else p.displayNameId
                "- ${p.code}: $name | unit=${p.unitModeDefault} | purposes=${p.enabledPurposesCsv}"
            }
        }
        val locText = locations.take(25).joinToString(", ") { it.labelCode }.ifBlank { "-" }
        val sackText = openSacks.take(15).joinToString(", ") { "${it.labelCode}(${it.feedName})" }.ifBlank { "-" }
        val aliasText = aliases.take(25).joinToString(", ") { "${it.aliasText}->${it.targetId}" }.ifBlank { "-" }

        return buildString {
            appendLine("You are the structured data parser for Kawan Ternak (offline-first livestock & aquaculture logbook).")
            appendLine("Return ONLY valid JSON matching {\"cards\":[...],\"follow_up_note\":\"\"}. No markdown fences.")
            appendLine("User language: $language | Currency: $currency | Weight unit: $weightUnit.")
            appendLine("Active commodities (DO NOT invent inactive species terms):")
            appendLine(profileLines)
            appendLine("Known locations/ponds/cages: $locText")
            appendLine("Currently open feed sacks: $sackText")
            appendLine("User aliases: $aliasText")
            appendLine("Allowed cardType values:")
            appendLine("- FEED_SACK_FINISH, FEED_SACK_OPEN (method: open-to-empty sack, no daily weighing required)")
            appendLine("- STOCK_MOVE (movementType: BUY_IN, SELL_LIVE, HARVEST_OUT, HOME_CONSUME, DEATH, SORT_OUT, MOVE_LOCATION)")
            appendLine("- PRODUCTION (metricCode: EGG_PCS, MILK_L, HONEY_KG; qty=good, qtyReject=damaged/cracked)")
            appendLine("- REPRODUCTION (eventType: MATE, AI, INCUBATE, SPAWN, PALPATE, CANDLING, BIRTH, HATCH, WEAN)")
            appendLine("- HEALTH (medicineName, withdrawalDays, notes/causeOfDeath)")
            appendLine("- CARE (careType: EM4, DISINFECTION, WATER_CHANGE, PROBIOTIC, LIME, CLEANING, VACCINE_BATCH)")
            appendLine("- CASH (direction: IN or OUT; category: SALES, FEED, MEDICINE, STOCK_BUY, EQUIPMENT, UTILITY, OTHER; amount numeric)")
            appendLine("- WEIGHT (weightKg numeric, qty)")
            appendLine("Rules:")
            appendLine("1. One sentence can produce multiple cards (e.g. sell + cash IN, or finish sack + open new sack + cash OUT).")
            appendLine("2. Convert Indonesian shorthand amounts like '180rb' -> 180000, '1.5jt' -> 1500000.")
            appendLine("3. Write concise 'summary' in the user's language ($language).")
            appendLine("4. Never hallucinate fields that were not mentioned; leave unknown fields null.")
            appendLine("5. Only emit speciesCode from the active list above when possible.")
        }
    }
}
