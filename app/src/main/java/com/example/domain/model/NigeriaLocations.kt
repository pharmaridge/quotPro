// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.model

const val ROLE_ADMIN = "ADMIN"
const val ROLE_ARTISAN = "ARTISAN"
const val ROLE_SITE_ENGINEER = "SITE_ENGINEER"
const val ROLE_SELLER = "SELLER"

val ALL_SELLER_PRODUCT_CATEGORIES: List<String> = (
    ALL_MATERIAL_CATALOG_CATEGORIES + listOf(
        "General Building Materials",
        "Tools & Hardware",
        "Safety & PPE"
    )
).distinct()

val SELLER_PRODUCT_UNITS: List<String> = listOf(
    "bag",
    "piece",
    "length",
    "trip",
    "carton",
    "meter",
    "sheet",
    "roll",
    "pack",
    "bucket",
    "tin",
    "litre",
    "kg",
    "tonne",
    "set",
    "pair",
    "coil",
    "bundle",
    "unit"
)

val NIGERIA_STATE_LGAS: Map<String, List<String>> = linkedMapOf(
    "Abia" to listOf("Aba North", "Aba South", "Arochukwu", "Bende", "Ikwuano", "Isiala Ngwa North", "Isiala Ngwa South", "Isuikwuato", "Obi Ngwa", "Ohafia", "Osisioma", "Ugwunagbo", "Ukwa East", "Ukwa West", "Umuahia North", "Umuahia South", "Umu Nneochi"),
    "Adamawa" to listOf("Demsa", "Fufore", "Ganye", "Gayuk", "Gombi", "Grie", "Hong", "Jada", "Lamurde", "Madagali", "Maiha", "Mayo Belwa", "Michika", "Mubi North", "Mubi South", "Numan", "Shelleng", "Song", "Toungo", "Yola North", "Yola South"),
    "Akwa Ibom" to listOf("Abak", "Eastern Obolo", "Eket", "Esit Eket", "Essien Udim", "Etim Ekpo", "Etinan", "Ibeno", "Ibesikpo Asutan", "Ibiono-Ibom", "Ika", "Ikono", "Ikot Abasi", "Ikot Ekpene", "Ini", "Itu", "Mbo", "Mkpat-Enin", "Nsit-Atai", "Nsit-Ibom", "Nsit-Ubium", "Obot Akara", "Okobo", "Onna", "Oron", "Oruk Anam", "Udung-Uko", "Ukanafun", "Uruan", "Urue-Offong/Oruko", "Uyo"),
    "Anambra" to listOf("Aguata", "Anambra East", "Anambra West", "Anaocha", "Awka North", "Awka South", "Ayamelum", "Dunukofia", "Ekwusigo", "Idemili North", "Idemili South", "Ihiala", "Njikoka", "Nnewi North", "Nnewi South", "Ogbaru", "Onitsha North", "Onitsha South", "Orumba North", "Orumba South", "Oyi"),
    "Bauchi" to listOf("Alkaleri", "Bauchi", "Bogoro", "Damban", "Darazo", "Dass", "Gamawa", "Ganjuwa", "Giade", "Itas/Gadau", "Jama'are", "Katagum", "Kirfi", "Misau", "Ningi", "Shira", "Tafawa Balewa", "Toro", "Warji", "Zaki"),
    "Bayelsa" to listOf("Brass", "Ekeremor", "Kolokuma/Opokuma", "Nembe", "Ogbia", "Sagbama", "Southern Ijaw", "Yenagoa"),
    "Benue" to listOf("Ado", "Agatu", "Apa", "Buruku", "Gboko", "Guma", "Gwer East", "Gwer West", "Katsina-Ala", "Konshisha", "Kwande", "Logo", "Makurdi", "Obi", "Ogbadibo", "Ohimini", "Oju", "Okpokwu", "Otukpo", "Tarka", "Ukum", "Ushongo", "Vandeikya"),
    "Borno" to listOf("Abadam", "Askira/Uba", "Bama", "Bayo", "Biu", "Chibok", "Damboa", "Dikwa", "Gubio", "Guzamala", "Gwoza", "Hawul", "Jere", "Kaga", "Kala/Balge", "Konduga", "Kukawa", "Kwaya Kusar", "Mafa", "Magumeri", "Maiduguri", "Marte", "Mobbar", "Monguno", "Ngala", "Nganzai", "Shani"),
    "Cross River" to listOf("Abi", "Akamkpa", "Akpabuyo", "Bakassi", "Bekwarra", "Biase", "Boki", "Calabar Municipal", "Calabar South", "Etung", "Ikom", "Obanliku", "Obubra", "Obudu", "Odukpani", "Ogoja", "Yakurr", "Yala"),
    "Delta" to listOf("Aniocha North", "Aniocha South", "Bomadi", "Burutu", "Ethiope East", "Ethiope West", "Ika North East", "Ika South", "Isoko North", "Isoko South", "Ndokwa East", "Ndokwa West", "Okpe", "Oshimili North", "Oshimili South", "Patani", "Sapele", "Udu", "Ughelli North", "Ughelli South", "Ukwuani", "Uvwie", "Warri North", "Warri South", "Warri South West"),
    "Ebonyi" to listOf("Abakaliki", "Afikpo North", "Afikpo South", "Ebonyi", "Ezza North", "Ezza South", "Ikwo", "Ishielu", "Ivo", "Izzi", "Ohaozara", "Ohaukwu", "Onicha"),
    "Edo" to listOf("Akoko-Edo", "Egor", "Esan Central", "Esan North-East", "Esan South-East", "Esan West", "Etsako Central", "Etsako East", "Etsako West", "Igueben", "Ikpoba Okha", "Orhionmwon", "Oredo", "Ovia North-East", "Ovia South-West", "Owan East", "Owan West", "Uhunmwonde"),
    "Ekiti" to listOf("Ado Ekiti", "Efon", "Ekiti East", "Ekiti South-West", "Ekiti West", "Emure", "Gbonyin", "Ido Osi", "Ijero", "Ikere", "Ikole", "Ilejemeje", "Irepodun/Ifelodun", "Ise/Orun", "Moba", "Oye"),
    "Enugu" to listOf("Aninri", "Awgu", "Enugu East", "Enugu North", "Enugu South", "Ezeagu", "Igbo Etiti", "Igbo Eze North", "Igbo Eze South", "Isi Uzo", "Nkanu East", "Nkanu West", "Nsukka", "Oji River", "Udenu", "Udi", "Uzo-Uwani"),
    "FCT (Abuja)" to listOf("Abaji", "Abuja Municipal (AMAC)", "Bwari", "Gwagwalada", "Kuje", "Kwali"),
    "Gombe" to listOf("Akko", "Balanga", "Billiri", "Dukku", "Funakaye", "Gombe", "Kaltungo", "Kwami", "Nafada", "Shongom", "Yamaltu/Deba"),
    "Imo" to listOf("Aboh Mbaise", "Ahiazu Mbaise", "Ehime Mbano", "Ezinihitte", "Ideato North", "Ideato South", "Ihitte/Uboma", "Ikeduru", "Isiala Mbano", "Isu", "Mbaitoli", "Ngor Okpala", "Njaba", "Nkwerre", "Nwangele", "Obowo", "Oguta", "Ohaji/Egbema", "Okigwe", "Orlu", "Orsu", "Oru East", "Oru West", "Owerri Municipal", "Owerri North", "Owerri West", "Unuimo"),
    "Jigawa" to listOf("Auyo", "Babura", "Biriniwa", "Birnin Kudu", "Buji", "Dutse", "Gagarawa", "Garki", "Gumel", "Guri", "Gwaram", "Gwiwa", "Hadejia", "Jahun", "Kafin Hausa", "Kaugama", "Kazaure", "Kiri Kasama", "Kiyawa", "Maigatari", "Malam Madori", "Miga", "Ringim", "Roni", "Sule Tankarkar", "Taura", "Yankwashi"),
    "Kaduna" to listOf("Birnin Gwari", "Chikun", "Giwa", "Igabi", "Ikara", "Jaba", "Jema'a", "Kachia", "Kaduna North", "Kaduna South", "Kagarko", "Kajuru", "Kaura", "Kauru", "Kubau", "Kudan", "Lere", "Makarfi", "Sabon Gari", "Sanga", "Soba", "Zangon Kataf", "Zaria"),
    "Kano" to listOf("Ajingi", "Albasu", "Bagwai", "Bebeji", "Bichi", "Bunkure", "Dala", "Dambatta", "Dawakin Kudu", "Dawakin Tofa", "Doguwa", "Fagge", "Gabasawa", "Garko", "Garun Mallam", "Gaya", "Gezawa", "Gwale", "Gwarzo", "Kabo", "Kano Municipal", "Karaye", "Kibiya", "Kiru", "Kumbotso", "Kunchi", "Kura", "Madobi", "Makoda", "Minjibir", "Nasarawa", "Rano", "Rimin Gado", "Rogo", "Shanono", "Sumaila", "Takai", "Tarauni", "Tofa", "Tsanyawa", "Tudun Wada", "Ungogo", "Warawa", "Wudil"),
    "Katsina" to listOf("Bakori", "Batagarawa", "Batsari", "Baure", "Bindawa", "Charanchi", "Dandume", "Danja", "Dan Musa", "Daura", "Dutsi", "Dutsin Ma", "Faskari", "Funtua", "Ingawa", "Jibia", "Kafur", "Kaita", "Kankara", "Kankia", "Katsina", "Kurfi", "Kusada", "Mai'Adua", "Malumfashi", "Mani", "Mashi", "Matazu", "Musawa", "Rimi", "Sabuwa", "Safana", "Sandamu", "Zango"),
    "Kebbi" to listOf("Aleiro", "Arewa Dandi", "Argungu", "Augie", "Bagudo", "Birnin Kebbi", "Bunza", "Dandi", "Fakai", "Gwandu", "Jega", "Kalgo", "Koko/Besse", "Maiyama", "Ngaski", "Sakaba", "Shanga", "Suru", "Wasagu/Danko", "Yauri", "Zuru"),
    "Kogi" to listOf("Adavi", "Ajaokuta", "Ankpa", "Bassa", "Dekina", "Ibaji", "Idah", "Igalamela Odolu", "Ijumu", "Kabba/Bunu", "Kogi", "Lokoja", "Mopa Muro", "Ofu", "Ogori/Magongo", "Okehi", "Okene", "Olamaboro", "Omala", "Yagba East", "Yagba West"),
    "Kwara" to listOf("Asa", "Baruten", "Edu", "Ekiti", "Ifelodun", "Ilorin East", "Ilorin South", "Ilorin West", "Irepodun", "Isin", "Kaiama", "Moro", "Offa", "Oke Ero", "Oyun", "Pategi"),
    "Lagos" to listOf("Agege", "Ajeromi-Ifelodun", "Alimosho", "Amuwo-Odofin", "Apapa", "Badagry", "Epe", "Eti-Osa", "Ibeju-Lekki", "Ifako-Ijaiye", "Ikeja", "Ikorodu", "Kosofe", "Lagos Island", "Lagos Mainland", "Mushin", "Ojo", "Oshodi-Isolo", "Shomolu", "Surulere"),
    "Nasarawa" to listOf("Akwanga", "Awe", "Doma", "Karu", "Keana", "Keffi", "Kokona", "Lafia", "Nasarawa", "Nasarawa Egon", "Obi", "Toto", "Wamba"),
    "Niger" to listOf("Agaie", "Agwara", "Bida", "Borgu", "Bosso", "Chanchaga", "Edati", "Gbako", "Gurara", "Katcha", "Kontagora", "Lapai", "Lavun", "Magama", "Mariga", "Mashegu", "Mokwa", "Moya", "Paikoro", "Rafi", "Rijau", "Shiroro", "Suleja", "Tafa", "Wushishi"),
    "Ogun" to listOf("Abeokuta North", "Abeokuta South", "Ado-Odo/Ota", "Egbado North", "Egbado South", "Ewekoro", "Ifo", "Ijebu East", "Ijebu North", "Ijebu North East", "Ijebu Ode", "Ikenne", "Imeko Afon", "Ipokia", "Obafemi Owode", "Odeda", "Odogbolu", "Ogun Waterside", "Remo North", "Shagamu"),
    "Ondo" to listOf("Akoko North-East", "Akoko North-West", "Akoko South-East", "Akoko South-West", "Akure North", "Akure South", "Ese Odo", "Idanre", "Ifedore", "Ilaje", "Ile Oluji/Okeigbo", "Irele", "Odigbo", "Okitipupa", "Ondo East", "Ondo West", "Ose", "Owo"),
    "Osun" to listOf("Atakunmosa East", "Atakunmosa West", "Aiyedaade", "Aiyedire", "Boluwaduro", "Boripe", "Ede North", "Ede South", "Ife Central", "Ife East", "Ife North", "Ife South", "Egbedore", "Ejigbo", "Ifedayo", "Ifelodun", "Ila", "Ilesa East", "Ilesa West", "Irepodun", "Irewole", "Isokan", "Iwo", "Obokun", "Odo Otin", "Ola Oluwa", "Olorunda", "Osogbo", "Oriade", "Orolu"),
    "Oyo" to listOf("Afijio", "Akinyele", "Atiba", "Atisbo", "Egbeda", "Ibadan North", "Ibadan North-East", "Ibadan North-West", "Ibadan South-East", "Ibadan South-West", "Ibarapa Central", "Ibarapa East", "Ibarapa North", "Ido", "Irepo", "Iseyin", "Itesiwaju", "Iwajowa", "Kajola", "Lagelu", "Ogbomosho North", "Ogbomosho South", "Ogo Oluwa", "Olorunsogo", "Oluyole", "Ona Ara", "Orelope", "Ori Ire", "Oyo East", "Oyo West", "Saki East", "Saki West", "Surulere"),
    "Plateau" to listOf("Barkin Ladi", "Bassa", "Bokkos", "Jos East", "Jos North", "Jos South", "Kanam", "Kanke", "Langtang North", "Langtang South", "Mangu", "Mikang", "Pankshin", "Qua'an Pan", "Riyom", "Shendam", "Wase"),
    "Rivers" to listOf("Abua/Odual", "Ahoada East", "Ahoada West", "Akuku-Toru", "Andoni", "Asari-Toru", "Bonny", "Degema", "Eleme", "Emohua", "Etche", "Gokana", "Ikwerre", "Khana", "Obio/Akpor", "Ogba/Egbema/Ndoni", "Ogu/Bolo", "Okrika", "Omuma", "Opobo/Nkoro", "Oyigbo", "Port Harcourt", "Tai"),
    "Sokoto" to listOf("Binji", "Bodinga", "Dange Shuni", "Gada", "Goronyo", "Gudu", "Gwadabawa", "Illela", "Isa", "Kebbe", "Kware", "Rabah", "Sabon Birni", "Shagari", "Silame", "Sokoto North", "Sokoto South", "Tambuwal", "Tangaza", "Tureta", "Wamako", "Wurno", "Yabo"),
    "Taraba" to listOf("Ardo Kola", "Bali", "Donga", "Gashaka", "Gassol", "Ibi", "Jalingo", "Karim Lamido", "Kurmi", "Lau", "Sardauna", "Takum", "Ussa", "Wukari", "Yorro", "Zing"),
    "Yobe" to listOf("Bade", "Bursari", "Damaturu", "Fika", "Fune", "Geidam", "Gujba", "Gulani", "Jakusko", "Karasuwa", "Machina", "Nangere", "Nguru", "Potiskum", "Tarmuwa", "Yunusari", "Yusufari"),
    "Zamfara" to listOf("Anka", "Bakura", "Birnin Magaji/Kiyaw", "Bukkuyum", "Bungudu", "Gummi", "Gusau", "Kaura Namoda", "Maradun", "Maru", "Shinkafi", "Talata Mafara", "Chafe", "Zurmi")
)

val NIGERIA_STATES: List<String> = NIGERIA_STATE_LGAS.keys.toList()

fun lgasForState(state: String): List<String> {
    val clean = state.trim()
    if (clean.isEmpty()) return emptyList()
    val match = NIGERIA_STATE_LGAS.entries.firstOrNull { it.key.equals(clean, ignoreCase = true) }
    return match?.value ?: emptyList()
}

val MARKET_OR_PLAZA_SUGGESTIONS: List<String> = listOf(
    "Dei-Dei Building Materials Market",
    "Alaba International Market",
    "Coker Building Materials Market",
    "Trade Fair Complex",
    "Odunade Building Materials Market",
    "Ogbete Main Market",
    "Bridge Head Market",
    "Wuse Market",
    "Utako Ultra-Modern Market",
    "Kugbo Building Materials Market",
    "Rumuokoro Building Market",
    "Mile 3 Building Materials Market",
    "Sabon Gari Market",
    "Ariaria International Market",
    "Bodija Market",
    "New Benin Market"
)

fun parseCsvList(raw: String?): List<String> =
    raw.orEmpty()
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

fun encodeCsvList(items: List<String>): String =
    items.map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString(",")

fun formatLocationSummary(state: String, lga: String, marketOrPlaza: String): String =
    listOf(marketOrPlaza.trim(), lga.trim(), state.trim())
        .filter { it.isNotEmpty() }
        .joinToString(", ")

fun normalizeRoleToken(raw: String?): String = when (raw?.trim()?.uppercase()) {
    ROLE_ADMIN -> ROLE_ADMIN
    ROLE_SITE_ENGINEER, "ENGINEER" -> ROLE_SITE_ENGINEER
    ROLE_SELLER, "VENDOR", "MERCHANT", "SHOP" -> ROLE_SELLER
    else -> ROLE_ARTISAN
}

fun roleDisplayName(role: String?): String = when (normalizeRoleToken(role)) {
    ROLE_ADMIN -> "App Owner (Admin)"
    ROLE_SITE_ENGINEER -> "Engineer"
    ROLE_SELLER -> "Seller"
    else -> "Artisan"
}

fun isValidCoordinates(latitude: Double?, longitude: Double?): Boolean {
    if (latitude == null || longitude == null) return false
    if (!latitude.isFinite() || !longitude.isFinite()) return false
    return latitude in -90.0..90.0 && longitude in -180.0..180.0
}

fun formatCoordinates(latitude: Double?, longitude: Double?, decimals: Int = 5): String {
    if (!isValidCoordinates(latitude, longitude)) return ""
    val fmt = "%.${decimals.coerceIn(2, 6)}f"
    return "${String.format(java.util.Locale.US, fmt, latitude)}, ${String.format(java.util.Locale.US, fmt, longitude)}"
}

fun parseCoordinatePair(latText: String, lngText: String): Pair<Double?, Double?>? {
    val cleanLat = latText.trim()
    val cleanLng = lngText.trim()
    if (cleanLat.isEmpty() && cleanLng.isEmpty()) return Pair(null, null)
    val lat = cleanLat.toDoubleOrNull() ?: return null
    val lng = cleanLng.toDoubleOrNull() ?: return null
    return if (isValidCoordinates(lat, lng)) Pair(lat, lng) else null
}

fun buildGeoIntentUri(latitude: Double, longitude: Double, label: String = ""): String {
    val latStr = String.format(java.util.Locale.US, "%.6f", latitude)
    val lngStr = String.format(java.util.Locale.US, "%.6f", longitude)
    val cleanLabel = label.trim()
    return if (cleanLabel.isNotEmpty()) {
        val encodedLabel = java.net.URLEncoder.encode(cleanLabel, "UTF-8").replace("+", "%20")
        "geo:$latStr,$lngStr?q=$latStr,$lngStr($encodedLabel)"
    } else {
        "geo:$latStr,$lngStr?q=$latStr,$lngStr"
    }
}

fun buildOpenStreetMapUrl(latitude: Double, longitude: Double, zoom: Int = 16): String {
    val latStr = String.format(java.util.Locale.US, "%.6f", latitude)
    val lngStr = String.format(java.util.Locale.US, "%.6f", longitude)
    val z = zoom.coerceIn(4, 19)
    return "https://www.openstreetmap.org/?mlat=$latStr&mlon=$lngStr#map=$z/$latStr/$lngStr"
}

fun buildGoogleMapsDirectionsUrl(latitude: Double, longitude: Double): String {
    val latStr = String.format(java.util.Locale.US, "%.6f", latitude)
    val lngStr = String.format(java.util.Locale.US, "%.6f", longitude)
    return "https://www.google.com/maps/dir/?api=1&destination=$latStr,$lngStr"
}

fun defaultNigeriaMapCenter(state: String?): Pair<Double, Double> {
    val key = state?.trim()?.lowercase().orEmpty()
    return when (key) {
        "fct (abuja)", "abuja", "fct" -> 9.0765 to 7.3986
        "lagos" -> 6.5244 to 3.3792
        "rivers" -> 4.8156 to 7.0498
        "kano" -> 12.0022 to 8.5920
        "oyo" -> 7.3775 to 3.9470
        "enugu" -> 6.4584 to 7.5464
        "anambra" -> 6.2209 to 7.0722
        "abia" -> 5.1066 to 7.3667
        "edo" -> 6.3350 to 5.6037
        "delta" -> 5.5160 to 5.7500
        "kaduna" -> 10.5105 to 7.4165
        "ogun" -> 7.1475 to 3.3619
        "kwara" -> 8.4799 to 4.5418
        "plateau" -> 9.8965 to 8.8583
        "imo" -> 5.4840 to 7.0351
        "akwa ibom" -> 5.0377 to 7.9128
        "cross river" -> 4.9757 to 8.3417
        "ondo" -> 7.2571 to 5.2058
        "osun" -> 7.7827 to 4.5418
        "ekiti" -> 7.6211 to 5.2214
        "benue" -> 7.7337 to 8.5214
        "nasarawa" -> 8.4966 to 8.5153
        "niger" -> 9.6139 to 6.5569
        "kogi" -> 7.7969 to 6.7405
        "bauchi" -> 10.3158 to 9.8442
        "borno" -> 11.8311 to 13.1510
        "adamawa" -> 9.2035 to 12.4954
        "taraba" -> 8.8937 to 11.3596
        "gombe" -> 10.2897 to 11.1673
        "yobe" -> 11.7470 to 11.9608
        "katsina" -> 12.9908 to 7.6018
        "sokoto" -> 13.0059 to 5.2476
        "kebbi" -> 12.4539 to 4.1975
        "zamfara" -> 12.1628 to 6.6641
        "jigawa" -> 11.7562 to 9.3389
        "bayelsa" -> 4.9267 to 6.2676
        "ebonyi" -> 6.3249 to 8.1137
        else -> 9.0820 to 8.6753 // Geographic center of Nigeria
    }
}

