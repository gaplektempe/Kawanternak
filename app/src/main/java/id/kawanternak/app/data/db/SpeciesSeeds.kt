package id.kawanternak.app.data.db

/**
 * 6 template spesies bawaan untuk Kawan Ternak v1.
 * Angka lama bunting/tetas/sapih adalah rata-rata biologis umum dan bebas diubah user.
 */
object SpeciesSeeds {
    const val CATTLE_BUFFALO = "CATTLE_BUFFALO"
    const val SHEEP_GOAT = "SHEEP_GOAT"
    const val RABBIT = "RABBIT"
    const val CHICKEN_DUCK = "CHICKEN_DUCK"
    const val FISH = "FISH"
    const val CUSTOM = "CUSTOM"

    fun defaults(): List<SpeciesProfileEntity> = listOf(
        SpeciesProfileEntity(
            code = CATTLE_BUFFALO,
            displayNameId = "Sapi / Kerbau",
            displayNameEn = "Cattle / Buffalo",
            unitModeDefault = "INDIVIDUAL",
            gestationDays = 283,
            incubationDays = null,
            weaningDays = 180,
            enabledPurposesCsv = "GROWOUT",
            defaultTermsJson = """{"id":"individu,ear tag,IB,straw,bunting,susu,penggemukan,timbang","en":"individual,ear tag,AI,straw,pregnant,milk,fattening,weight"}""",
            isActive = false,
            sortOrder = 1
        ),
        SpeciesProfileEntity(
            code = SHEEP_GOAT,
            displayNameId = "Domba / Kambing",
            displayNameEn = "Sheep / Goat",
            unitModeDefault = "INDIVIDUAL",
            gestationDays = 150,
            incubationDays = null,
            weaningDays = 90,
            enabledPurposesCsv = "GROWOUT",
            defaultTermsJson = """{"id":"individu,qurban,bunting,susu,adopsi,penggemukan","en":"individual,fattening,pregnant,milk,fostering"}""",
            isActive = false,
            sortOrder = 2
        ),
        SpeciesProfileEntity(
            code = RABBIT,
            displayNameId = "Kelinci",
            displayNameEn = "Rabbit",
            unitModeDefault = "INDIVIDUAL",
            gestationDays = 31,
            incubationDays = null,
            weaningDays = 35,
            enabledPurposesCsv = "GROWOUT,BREEDING",
            defaultTermsJson = """{"id":"induk,bakalan,palpasi,nest box,fostering,COI,karkas","en":"doe,buck,growout,palpation,nest box,fostering,COI,carcass"}""",
            isActive = false,
            sortOrder = 3
        ),
        SpeciesProfileEntity(
            code = CHICKEN_DUCK,
            displayNameId = "Ayam / Bebek",
            displayNameEn = "Chicken / Duck",
            unitModeDefault = "BATCH",
            gestationDays = null,
            incubationDays = 21,
            weaningDays = null,
            enabledPurposesCsv = "GROWOUT,YIELD",
            defaultTermsJson = """{"id":"flock,kandang,telur,retak,Hen-Day%,candling,tetas,vaksin,afkir","en":"flock,coop,eggs,cracked,Hen-Day%,candling,hatch,vaccine,cull"}""",
            isActive = false,
            sortOrder = 4
        ),
        SpeciesProfileEntity(
            code = FISH,
            displayNameId = "Ikan Air Tawar",
            displayNameEn = "Freshwater Fish",
            unitModeDefault = "POOL",
            gestationDays = null,
            incubationDays = null,
            weaningDays = null,
            enabledPurposesCsv = "GROWOUT",
            defaultTermsJson = """{"id":"kolam,terpal,bioflok,tebar,sortir,grading,ganti air,probiotik,pemijahan,panen kg","en":"pond,tarp,biofloc,stocking,grading,water change,probiotic,spawning,harvest kg"}""",
            isActive = false,
            sortOrder = 5
        ),
        SpeciesProfileEntity(
            code = CUSTOM,
            displayNameId = "Lainnya (Kustom)",
            displayNameEn = "Other (Custom)",
            unitModeDefault = "BATCH",
            gestationDays = null,
            incubationDays = null,
            weaningDays = null,
            enabledPurposesCsv = "GROWOUT",
            defaultTermsJson = """{"id":"puyuh,entok,babi,BSF,lebah,kustom","en":"quail,muscovy,swine,BSF,bees,custom"}""",
            isActive = false,
            isCustom = true,
            sortOrder = 6
        )
    )
}
