package id.kawanternak.app.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Skema JSON terstruktur hasil AI Bridge sebelum masuk ke layar Validasi 1-Tap.
 * Seluruh properti opsional memiliki nilai bawaan agar toleran terhadap perubahan model AI.
 */
@Serializable
data class AiParseEnvelope(
    val cards: List<DraftCard> = emptyList(),
    @SerialName("follow_up_note") val followUpNote: String = ""
)

@Serializable
data class DraftCard(
    val cardType: String = "CASH", // FEED_SACK_FINISH | FEED_SACK_OPEN | STOCK_MOVE | PRODUCTION | REPRODUCTION | HEALTH | CARE | CASH | WEIGHT
    val speciesCode: String = "CUSTOM",
    val targetLabel: String = "",
    val targetLocation: String = "",
    val qty: Int? = null,
    val qtyReject: Int? = null,
    val weightKg: Double? = null,
    val amount: Double? = null,
    val direction: String? = null, // IN | OUT
    val category: String? = null,
    val movementType: String? = null,
    val metricCode: String? = null, // EGG_PCS | MILK_L | HONEY_KG
    val eventType: String? = null, // MATE | AI | INCUBATE | SPAWN | PALPATE | BIRTH | HATCH | WEAN
    val partnerLabel: String? = null,
    val medicineName: String? = null,
    val withdrawalDays: Int? = null,
    val careType: String? = null,
    val contactName: String? = null,
    val feedName: String? = null,
    val summary: String = "",
    val confidence: Double = 0.85,
    val notes: String = ""
)
