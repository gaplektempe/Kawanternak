package id.kawanternak.app.domain

/**
 * Menghitung koefisien inbreeding Wright (F) untuk pasangan calon indukan menggunakan
 * relasi kekerabatan (coancestry / kinship) rekursif dengan memoization + batas kedalaman
 * agar aman dari siklus silsilah tidak sengaja.
 *
 * Nilai acuan:
 * - Tidak berkerabat = 0.0 (0%)
 * - Saudara tiri (half-sibling) = 0.125 (12.5%)
 * - Saudara kandung (full-sibling) = 0.25 (25%)
 * - Induk x anak = 0.25 (25%)
 */
data class PedigreeNode(
    val id: String,
    val fatherId: String? = null,
    val motherId: String? = null
)

object InbreedingCalculator {
    fun calculatePairCoi(
        fatherId: String?,
        motherId: String?,
        pedigree: Map<String, PedigreeNode>,
        maxDepth: Int = 10
    ): Double {
        if (fatherId.isNullOrBlank() || motherId.isNullOrBlank()) return 0.0
        val memo = HashMap<Pair<String, String>, Double>()
        val depthMemo = HashMap<String, Int>()
        val visiting = HashSet<String>()

        fun depthOf(id: String): Int {
            depthMemo[id]?.let { return it }
            if (!visiting.add(id)) return 0
            val node = pedigree[id]
            val d = if (node == null) {
                0
            } else {
                val fd = node.fatherId?.takeIf { it.isNotBlank() && it != id }?.let(::depthOf) ?: -1
                val md = node.motherId?.takeIf { it.isNotBlank() && it != id }?.let(::depthOf) ?: -1
                maxOf(fd, md) + 1
            }
            visiting.remove(id)
            depthMemo[id] = d
            return d
        }

        fun inbreedingOf(id: String, remaining: Int): Double {
            if (remaining <= 0) return 0.0
            val node = pedigree[id] ?: return 0.0
            val f = node.fatherId?.takeIf { it.isNotBlank() && it != id } ?: return 0.0
            val m = node.motherId?.takeIf { it.isNotBlank() && it != id } ?: return 0.0
            return kinship(f, m, remaining - 1)
        }

        fun kinship(a: String, b: String, remaining: Int): Double {
            if (remaining <= 0) return 0.0
            val key = if (a <= b) a to b else b to a
            memo[key]?.let { return it }

            val result = if (a == b) {
                0.5 * (1.0 + inbreedingOf(a, remaining))
            } else {
                val nodeA = pedigree[a]
                val nodeB = pedigree[b]
                val aHasParents = nodeA != null && (!nodeA.fatherId.isNullOrBlank() || !nodeA.motherId.isNullOrBlank())
                val bHasParents = nodeB != null && (!nodeB.fatherId.isNullOrBlank() || !nodeB.motherId.isNullOrBlank())
                if (!aHasParents && !bHasParents) {
                    0.0
                } else {
                    val expandA = when {
                        aHasParents && !bHasParents -> true
                        !aHasParents && bHasParents -> false
                        else -> depthOf(a) >= depthOf(b)
                    }
                    if (expandA) {
                        val fa = nodeA!!.fatherId?.takeIf { it.isNotBlank() && it != a }
                        val ma = nodeA.motherId?.takeIf { it.isNotBlank() && it != a }
                        val kf = if (fa != null) kinship(fa, b, remaining - 1) else 0.0
                        val km = if (ma != null) kinship(ma, b, remaining - 1) else 0.0
                        0.5 * (kf + km)
                    } else {
                        val fb = nodeB!!.fatherId?.takeIf { it.isNotBlank() && it != b }
                        val mb = nodeB.motherId?.takeIf { it.isNotBlank() && it != b }
                        val kf = if (fb != null) kinship(a, fb, remaining - 1) else 0.0
                        val km = if (mb != null) kinship(a, mb, remaining - 1) else 0.0
                        0.5 * (kf + km)
                    }
                }
            }
            memo[key] = result
            return result
        }

        return kinship(fatherId, motherId, maxDepth)
    }
}
