package pk.farmapp.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString().take(8)
fun todayStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
fun nowTimeStr(): String = SimpleDateFormat("HH:mm", Locale.US).format(Date())

/** Date string N days ago (yyyy-MM-dd) — keeps seeded demo data recent. */
fun daysAgo(n: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -n)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

/** One day of the 7-day forecast (Open-Meteo `daily` arrays). Date is yyyy-MM-dd. */
data class DailyForecast(
    val date: String = "",
    val max: Double = 0.0,
    val min: Double = 0.0,
    val precipProb: Int = 0,
    val code: Int = -1
)

/** Pakistani Rupees formatting, lakh grouping: Rs 1,25,000 */
fun pkr(amount: Long): String {
    val neg = amount < 0
    var s = kotlin.math.abs(amount).toString()
    val out = StringBuilder()
    var count = 0
    var group = 3 // first group from the right is 3 digits, then groups of 2
    for (i in s.length - 1 downTo 0) {
        out.append(s[i])
        count++
        if (count == group && i > 0) { out.append(','); count = 0; group = 2 }
    }
    return "Rs " + (if (neg) "-" else "") + out.reverse().toString()
}

/**
 * WhatsApp-style short date: ISO "yyyy-MM-dd" (how Crop.date is stored)
 * shown as "dd/MM/yyyy" — exactly the format WhatsApp shows for older
 * chats (e.g. "25/11/2026" in the user's screenshot). Falls back to the
 * raw string if it is not a parseable date. Display-only, no data change.
 */
fun waDate(iso: String): String {
    return try {
        // Strict parse: lenient SimpleDateFormat would silently roll
        // garbage like "2026-13-01" into a wrong date instead of
        // falling back to the raw string.
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val parsed = parser.parse(iso) ?: return iso
        SimpleDateFormat("dd/MM/yyyy", Locale.US).format(parsed)
    } catch (_: Exception) { iso }
}

data class CropEntry(
    val id: String = newId(),
    val kind: String = "KHARCHA", // KHAD, PANI, KHARCHA, BIKRI, SPRAY
    val label: String = "",
    val amount: Long = 0,
    val date: String = todayStr()
) {
    fun toJson() = JSONObject().apply {
        put("id", id); put("kind", kind); put("label", label)
        put("amount", amount); put("date", date)
    }
    companion object {
        fun fromJson(o: JSONObject) = CropEntry(
            o.optString("id", newId()), o.optString("kind", "KHARCHA"),
            o.optString("label", ""), o.optLong("amount", 0),
            o.optString("date", todayStr())
        )
    }
}

data class Crop(
    val id: String = newId(),
    val name: String = "",
    val variety: String = "", // e.g. "Cherry Tomato" — ref screenshot 02
    val date: String = todayStr(), // sowing date
    val plot: String = "", // e.g. "Plot B-3" — ref screenshot 02
    val quantity: String = "", // e.g. "45 crates" / "30 bags" / "20 maunds" — ref 01
    val profitPct: Int = 0, // e.g. +12% — ref 01
    val soldKg: Double = 0.0, // ref 04: "sold 25 kg @ Rs 290/kg"
    val ratePerKg: Long = 0,
    val photoUri: String = "",
    val partnerName: String = "",
    val partnerPhone: String = "",
    val partnerPct: Int = 0, // 0, 25, 50, 75, 100
    val entries: List<CropEntry> = emptyList(),
    // #6 multi-farm: which farm this crop belongs to ("" = pre-multi-farm
    // data; stateFromJson migrates those to the default farm).
    val farmId: String = "",
    // #7 harvest reminder: katai ki tareekh ("" = none — no reminder).
    val harvestDate: String = ""
) {
    val kharcha: Long get() = entries.filter { it.kind != "BIKRI" }.sumOf { it.amount }
    val bikri: Long get() = entries.filter { it.kind == "BIKRI" }.sumOf { it.amount }
    val profit: Long get() = bikri - kharcha
    /** Partner share of profit (negative = share of loss). 0 when no partner. */
    val partnerShare: Long get() = if (partnerPct == 0) 0 else profit * partnerPct / 100
    val myShare: Long get() = profit - partnerShare
    /** Days since sowing — "Crop age: 45 days" in ref screenshot 02. */
    val ageDays: Int get() {
        return try {
            val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val sown = f.parse(date) ?: return 0
            ((Date().time - sown.time) / 86400000L).toInt().coerceAtLeast(0)
        } catch (_: Exception) { 0 }
    }
    fun toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("variety", variety)
        put("date", date); put("plot", plot); put("quantity", quantity)
        put("profitPct", profitPct); put("soldKg", soldKg); put("ratePerKg", ratePerKg)
        put("photoUri", photoUri)
        put("partnerName", partnerName); put("partnerPhone", partnerPhone)
        put("partnerPct", partnerPct)
        put("farmId", farmId); put("harvestDate", harvestDate)
        put("entries", JSONArray().apply { entries.forEach { put(it.toJson()) } })
    }
    companion object {
        fun fromJson(o: JSONObject): Crop {
            val arr = o.optJSONArray("entries") ?: JSONArray()
            val list = mutableListOf<CropEntry>()
            for (i in 0 until arr.length()) list.add(CropEntry.fromJson(arr.getJSONObject(i)))
            return Crop(
                o.optString("id", newId()), o.optString("name", ""),
                o.optString("variety", ""),
                o.optString("date", todayStr()), o.optString("plot", ""),
                o.optString("quantity", ""), o.optInt("profitPct", 0),
                o.optDouble("soldKg", 0.0), o.optLong("ratePerKg", 0),
                o.optString("photoUri", ""),
                o.optString("partnerName", ""), o.optString("partnerPhone", ""),
                o.optInt("partnerPct", 0), list,
                // optString defaults: old saved JSON has no such keys —
                // stateFromJson migrates "" farmId to the default farm.
                o.optString("farmId", ""), o.optString("harvestDate", "")
            )
        }
    }
}

/**
 * First-run demo data, taken from the user's own reference screenshots
 * (workspace/goals/farm-management-app/designs/user-reference/):
 * - Tomato detail = screenshot 02: Fertilizer 2,400 / Water 1,200 /
 *   Expense 5,600, Bikri 34,200 → Profit 25,000, partner Ahmed Khan 50%
 *   → My Share 12,500 / Partner Share 12,500.
 * - Home list = screenshot 01: Tomato / Onion / Wheat with harvested
 *   dates, quantities and profit %; screenshot 04 adds Potato and the
 *   "sold 25 kg @ Rs 290/kg" lines.
 * The user replaces all of this with real entries; Edit/Delete work on
 * every seeded row exactly like on user-entered rows.
 */
fun seedAppState(): AppState {
    // #6 multi-farm: the seeded demo data belongs to one default farm,
    // so the farm filter never hides it on a fresh install.
    val defaultFarm = Farm(name = "Ali Farm", village = "Kasur, Punjab")
    val tomato = Crop(
        name = "Tomato", variety = "Cherry Tomato", date = daysAgo(20),
        plot = "Plot B-3", quantity = "45 crates", profitPct = 12,
        soldKg = 25.0, ratePerKg = 290,
        partnerName = "Ahmed Khan", partnerPhone = "+92 300 1234567", partnerPct = 50,
        farmId = defaultFarm.id,
        entries = listOf(
            CropEntry(kind = "KHAD", label = "Fertilizer", amount = 2400, date = daysAgo(20)),
            CropEntry(kind = "PANI", label = "Water", amount = 1200, date = daysAgo(12)),
            CropEntry(kind = "KHARCHA", label = "Expense", amount = 5600, date = daysAgo(8)),
            CropEntry(kind = "BIKRI", label = "Bikri", amount = 34200, date = daysAgo(5))
        )
    )
    val onion = Crop(
        name = "Onion", date = daysAgo(12), quantity = "30 bags", profitPct = 5,
        soldKg = 25.0, ratePerKg = 152, farmId = defaultFarm.id,
        entries = listOf(
            CropEntry(kind = "KHAD", label = "Fertilizer", amount = 1000, date = daysAgo(12)),
            CropEntry(kind = "PANI", label = "Water", amount = 500, date = daysAgo(8)),
            CropEntry(kind = "KHARCHA", label = "Expense", amount = 1500, date = daysAgo(5)),
            CropEntry(kind = "BIKRI", label = "Bikri", amount = 5850, date = daysAgo(2))
        )
    )
    val wheat = Crop(
        name = "Wheat", date = daysAgo(20), quantity = "20 maunds", profitPct = 18,
        farmId = defaultFarm.id,
        entries = listOf(
            CropEntry(kind = "KHAD", label = "Fertilizer", amount = 2000, date = daysAgo(20)),
            CropEntry(kind = "PANI", label = "Water", amount = 1000, date = daysAgo(15)),
            CropEntry(kind = "KHARCHA", label = "Expense", amount = 2000, date = daysAgo(12)),
            CropEntry(kind = "BIKRI", label = "Bikri", amount = 12100, date = daysAgo(3))
        )
    )
    val potato = Crop(
        name = "Potato", date = daysAgo(12), quantity = "30 kg", profitPct = 8,
        soldKg = 30.0, ratePerKg = 153, farmId = defaultFarm.id,
        entries = listOf(
            CropEntry(kind = "KHAD", label = "Fertilizer", amount = 1200, date = daysAgo(12)),
            CropEntry(kind = "PANI", label = "Water", amount = 600, date = daysAgo(8)),
            CropEntry(kind = "KHARCHA", label = "Expense", amount = 1800, date = daysAgo(5)),
            CropEntry(kind = "BIKRI", label = "Bikri", amount = 8200, date = daysAgo(2))
        )
    )
    return AppState(
        crops = listOf(tomato, onion, wheat, potato),
        udhar = listOf(
            UdharContact(
                name = "Ahmed Khan", phone = "+92 300 1234567", farmId = defaultFarm.id,
                tx = listOf(
                    UdharTx(type = "DIYA", amount = 5000, date = daysAgo(5), note = "Khad"),
                    UdharTx(type = "LIYA", amount = 2000, date = daysAgo(2), note = "Wapsi")
                )
            ),
            UdharContact(
                name = "Ali Raza", phone = "+92 321 7654321", farmId = defaultFarm.id,
                tx = listOf(UdharTx(type = "DIYA", amount = 10000, date = daysAgo(3)))
            )
        ),
        tubewells = listOf(
            Tubewell(customer = "Ch. Ahmed", ratePerHour = 1000, startDate = daysAgo(1), startTime = "10:00", endDate = daysAgo(1), endTime = "13:30", farmId = defaultFarm.id)
        ),
        reminders = listOf(
            Reminder(title = "Tamatar ko pani dein", date = todayStr(), time = "08:00"),
            Reminder(title = "Onion mein khad dalein", date = todayStr(), time = "17:00")
        ),
        mandi = listOf(
            MandiRate(crop = "Tomato", rate = 290),
            MandiRate(crop = "Onion", rate = 152),
            MandiRate(crop = "Potato", rate = 153)
        ),
        settings = Settings(
            farmerName = "Muhammad Ali", farmName = "Ali Farm",
            village = "Kasur, Punjab", phone = "+92 300 1234567",
            language = "ur", theme = "green",
            farms = listOf(defaultFarm), activeFarmId = defaultFarm.id,
            // Fresh install only: the welcome screen shows until setup is done.
            onboarded = false
        ),
        loaded = true
    )
}

data class UdharTx(
    val id: String = newId(),
    val type: String = "DIYA", // DIYA (given) / LIYA (taken)
    val amount: Long = 0,
    val date: String = todayStr(),
    val note: String = ""
) {
    fun toJson() = JSONObject().apply {
        put("id", id); put("type", type); put("amount", amount)
        put("date", date); put("note", note)
    }
    companion object {
        fun fromJson(o: JSONObject) = UdharTx(
            o.optString("id", newId()), o.optString("type", "DIYA"),
            o.optLong("amount", 0), o.optString("date", todayStr()), o.optString("note", "")
        )
    }
}

data class UdharContact(
    val id: String = newId(),
    val name: String = "",
    val phone: String = "",
    val tx: List<UdharTx> = emptyList(),
    // #6 multi-farm: which farm this contact belongs to ("" = pre-multi-farm data).
    val farmId: String = ""
) {
    val diya: Long get() = tx.filter { it.type == "DIYA" }.sumOf { it.amount }
    val liya: Long get() = tx.filter { it.type == "LIYA" }.sumOf { it.amount }
    val balance: Long get() = diya - liya // positive = they owe us
    fun toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("phone", phone)
        put("tx", JSONArray().apply { tx.forEach { put(it.toJson()) } })
        put("farmId", farmId)
    }
    companion object {
        fun fromJson(o: JSONObject): UdharContact {
            val arr = o.optJSONArray("tx") ?: JSONArray()
            val list = mutableListOf<UdharTx>()
            for (i in 0 until arr.length()) list.add(UdharTx.fromJson(arr.getJSONObject(i)))
            return UdharContact(o.optString("id", newId()), o.optString("name", ""),
                o.optString("phone", ""), list, o.optString("farmId", ""))
        }
    }
}

data class Tubewell(
    val id: String = newId(),
    val customer: String = "",
    val ratePerHour: Long = 0,
    val startDate: String = todayStr(),
    val startTime: String = "10:00",
    val endDate: String = todayStr(),
    val endTime: String = "11:00",
    // #6 multi-farm: which farm this entry belongs to ("" = pre-multi-farm data).
    val farmId: String = ""
) {
    /** Hours between start and end, as a decimal. */
    val hours: Double get() {
        return try {
            val f = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val s = f.parse("$startDate $startTime") ?: return 0.0
            val e = f.parse("$endDate $endTime") ?: return 0.0
            (e.time - s.time) / 3600000.0
        } catch (_: Exception) { 0.0 }
    }
    val bill: Long get() = (hours * ratePerHour).toLong()
    fun toJson() = JSONObject().apply {
        put("id", id); put("customer", customer); put("ratePerHour", ratePerHour)
        put("startDate", startDate); put("startTime", startTime)
        put("endDate", endDate); put("endTime", endTime)
        put("farmId", farmId)
    }
    companion object {
        fun fromJson(o: JSONObject) = Tubewell(
            o.optString("id", newId()), o.optString("customer", ""),
            o.optLong("ratePerHour", 0), o.optString("startDate", todayStr()),
            o.optString("startTime", "10:00"), o.optString("endDate", todayStr()),
            o.optString("endTime", "11:00"), o.optString("farmId", "")
        )
    }
}

data class Reminder(
    val id: String = newId(),
    val title: String = "",
    val date: String = todayStr(),
    val time: String = "08:00",
    val done: Boolean = false,
    // #7 harvest reminder: the crop this reminder belongs to ("" = a plain
    // hand-made reminder, not linked to any crop).
    val cropId: String = ""
) {
    fun toJson() = JSONObject().apply {
        put("id", id); put("title", title); put("date", date)
        put("time", time); put("done", done); put("cropId", cropId)
    }
    companion object {
        fun fromJson(o: JSONObject) = Reminder(
            o.optString("id", newId()), o.optString("title", ""),
            o.optString("date", todayStr()), o.optString("time", "08:00"),
            o.optBoolean("done", false), o.optString("cropId", "")
        )
    }
}

data class Worker(val id: String = newId(), val name: String = "", val date: String = todayStr(), val present: Boolean = true, val wage: Long = 0) {
    fun toJson() = JSONObject().apply { put("id", id); put("name", name); put("date", date); put("present", present); put("wage", wage) }
    companion object { fun fromJson(o: JSONObject) = Worker(o.optString("id", newId()), o.optString("name", ""), o.optString("date", todayStr()), o.optBoolean("present", true), o.optLong("wage", 0)) }
}

data class TractorEntry(val id: String = newId(), val label: String = "", val kind: String = "Diesel", val amount: Long = 0, val date: String = todayStr()) {
    fun toJson() = JSONObject().apply { put("id", id); put("label", label); put("kind", kind); put("amount", amount); put("date", date) }
    companion object { fun fromJson(o: JSONObject) = TractorEntry(o.optString("id", newId()), o.optString("label", ""), o.optString("kind", "Diesel"), o.optLong("amount", 0), o.optString("date", todayStr())) }
}

data class StockItem(val id: String = newId(), val name: String = "", val category: String = "Beej", val qty: Double = 0.0, val unit: String = "kg", val lowAt: Double = 5.0) {
    fun toJson() = JSONObject().apply { put("id", id); put("name", name); put("category", category); put("qty", qty); put("unit", unit); put("lowAt", lowAt) }
    companion object { fun fromJson(o: JSONObject) = StockItem(o.optString("id", newId()), o.optString("name", ""), o.optString("category", "Beej"), o.optDouble("qty", 0.0), o.optString("unit", "kg"), o.optDouble("lowAt", 5.0)) }
}

data class Sale(val id: String = newId(), val buyer: String = "", val crop: String = "", val amount: Long = 0, val date: String = todayStr(), val udhar: Boolean = false) {
    fun toJson() = JSONObject().apply { put("id", id); put("buyer", buyer); put("crop", crop); put("amount", amount); put("date", date); put("udhar", udhar) }
    companion object { fun fromJson(o: JSONObject) = Sale(o.optString("id", newId()), o.optString("buyer", ""), o.optString("crop", ""), o.optLong("amount", 0), o.optString("date", todayStr()), o.optBoolean("udhar", false)) }
}

data class LandRecord(val id: String = newId(), val name: String = "", val acres: Double = 0.0, val crop: String = "") {
    fun toJson() = JSONObject().apply { put("id", id); put("name", name); put("acres", acres); put("crop", crop) }
    companion object { fun fromJson(o: JSONObject) = LandRecord(o.optString("id", newId()), o.optString("name", ""), o.optDouble("acres", 0.0), o.optString("crop", "")) }
}

data class FamilyMember(val id: String = newId(), val name: String = "", val role: String = "Dekh sakta hai") {
    fun toJson() = JSONObject().apply { put("id", id); put("name", name); put("role", role) }
    companion object { fun fromJson(o: JSONObject) = FamilyMember(o.optString("id", newId()), o.optString("name", ""), o.optString("role", "Dekh sakta hai")) }
}

data class MandiRate(val id: String = newId(), val crop: String = "", val rate: Long = 0, val date: String = todayStr()) {
    fun toJson() = JSONObject().apply { put("id", id); put("crop", crop); put("rate", rate); put("date", date) }
    companion object { fun fromJson(o: JSONObject) = MandiRate(o.optString("id", newId()), o.optString("crop", ""), o.optLong("rate", 0), o.optString("date", todayStr())) }
}

/** #6 multi-farm (MVP): one farm = one name/village/location. The id is a
 *  stable UUID (never the name) — it is also the partition key if Firebase
 *  sync ever lands. lat/lng mirror Settings.farmLat/farmLng for the
 *  ACTIVE farm; Settings.syncActiveFarm() keeps the two in step. */
data class Farm(
    val id: String = newId(),
    val name: String = "",
    val village: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val photoUri: String = ""
) {
    fun toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("village", village)
        put("lat", lat); put("lng", lng); put("photoUri", photoUri)
    }
    companion object {
        fun fromJson(o: JSONObject) = Farm(
            o.optString("id", newId()), o.optString("name", ""),
            o.optString("village", ""), o.optDouble("lat", 0.0),
            o.optDouble("lng", 0.0), o.optString("photoUri", "")
        )
    }
}

data class Settings(
    val farmerName: String = "",
    val farmName: String = "",
    val phone: String = "",
    val village: String = "",
    val language: String = "ur", // ur, pa, sk, ru
    val theme: String = "green", // green, blue, brown
    val darkMode: Boolean = false,
    // Auto Backup: when on, every save also refreshes the local .bak copy
    // (used by restore-after-corruption). When off, no backup copy is kept.
    val autoBackup: Boolean = true,
    // Wi-Fi Only Sync: respected by Firebase sync once it lands (no sync yet).
    val wifiOnlySync: Boolean = true,
    val farmLat: Double = 0.0,
    val farmLng: Double = 0.0,
    val pin: String = "",
    // User's own photos — saved as private file paths (see PhotoPicker.kt).
    // profilePhotoUri = farmer's photo, farmPhotoUri = farm's photo.
    val profilePhotoUri: String = "",
    val farmPhotoUri: String = "",
    // Manual size controls (Settings > Size Settings, user request build 50):
    // the user sets these himself; they are saved and applied every time.
    // Crop: the user's own custom ratio (1..16 each), used by the Custom chip.
    val cropCustomX: Int = 1,
    val cropCustomY: Int = 1,
    // Entry forms: title / text size (sp) and field height (dp). Defaults
    // stay compact (18/14/48) — nothing oversized unless the user raises it.
    val formTitleSize: Int = 18,
    val formTextSize: Int = 14,
    val formFieldHeightDp: Int = 48,
    // Splash: logo width as a fraction of screen width, and show time (ms).
    // Defaults behave exactly as before (big logo ~1.8s).
    val splashLogoSize: Float = 0.8f,
    val splashDurationMs: Int = 1800,
    // Card size + cards per row (Settings > Size Settings, user correction
    // build 71): applies to EVERY card/list screen — Sabziyan, Udhar Khata
    // and all others. cardSize: "small" / "normal" / "large".
    // cardsPerRow: how many cards show in one row: 1 / 2 / 3 / 4 / 5 / 10.
    // Default 1: lists open as flat WhatsApp-style rows; the user can
    // still pick 2/3/4/5/10 in Settings whenever they want the grid back.
    val cardSize: String = "normal",
    val cardsPerRow: Int = 1,
    // Onboarding (v6 welcome screen): true once the farmer finished the
    // first-run setup. Default TRUE so existing users (whose saved JSON has
    // no such key) never see the welcome screen; seedAppState() sets it
    // FALSE so only a truly fresh install sees it.
    val onboarded: Boolean = true,
    // #6 multi-farm: the farms list + which one is active. Old saved JSON
    // has no such keys — stateFromJson migrates it to one default farm.
    val farms: List<Farm> = emptyList(),
    val activeFarmId: String = ""
) {
    fun toJson() = JSONObject().apply {
        put("farmerName", farmerName); put("farmName", farmName); put("phone", phone)
        put("village", village); put("language", language); put("theme", theme)
        put("darkMode", darkMode); put("autoBackup", autoBackup); put("wifiOnlySync", wifiOnlySync)
        put("farmLat", farmLat); put("farmLng", farmLng)
        put("pin", pin); put("profilePhotoUri", profilePhotoUri); put("farmPhotoUri", farmPhotoUri)
        put("cropCustomX", cropCustomX); put("cropCustomY", cropCustomY)
        put("formTitleSize", formTitleSize); put("formTextSize", formTextSize); put("formFieldHeightDp", formFieldHeightDp)
        put("splashLogoSize", splashLogoSize.toDouble()); put("splashDurationMs", splashDurationMs)
        put("cardSize", cardSize); put("cardsPerRow", cardsPerRow)
        put("onboarded", onboarded)
        put("farms", JSONArray().apply { farms.forEach { put(it.toJson()) } })
        put("activeFarmId", activeFarmId)
    }
    companion object {
        fun fromJson(o: JSONObject): Settings {
            // #6: farms array (old JSON has none — emptyList, migrated later).
            val farms = mutableListOf<Farm>()
            val arr = o.optJSONArray("farms")
            if (arr != null) for (i in 0 until arr.length()) {
                try { farms.add(Farm.fromJson(arr.getJSONObject(i))) } catch (_: Exception) { }
            }
            return Settings(
            o.optString("farmerName", ""), o.optString("farmName", ""),
            o.optString("phone", ""), o.optString("village", ""),
            o.optString("language", "ur"), o.optString("theme", "green"),
            o.optBoolean("darkMode", false), o.optBoolean("autoBackup", true),
            o.optBoolean("wifiOnlySync", true), o.optDouble("farmLat", 0.0),
            o.optDouble("farmLng", 0.0), o.optString("pin", ""),
            o.optString("profilePhotoUri", ""), o.optString("farmPhotoUri", ""),
            // Backward-compat: old saved JSON without these keys loads with
            // the defaults; out-of-range values are clamped to the UI ranges.
            o.optInt("cropCustomX", 1).coerceIn(1, 16),
            o.optInt("cropCustomY", 1).coerceIn(1, 16),
            o.optInt("formTitleSize", 18).coerceIn(14, 24),
            o.optInt("formTextSize", 14).coerceIn(12, 20),
            o.optInt("formFieldHeightDp", 48).coerceIn(40, 64),
            o.optDouble("splashLogoSize", 0.8).toFloat().coerceIn(0.4f, 1.0f),
            o.optInt("splashDurationMs", 1800).coerceIn(500, 5000),
            // cardSize: unknown saved value falls back to "normal".
            // cardsPerRow: only 1/2/3/4/5/10 are valid; anything else → 1.
            // TEACHER FIX: 1 added — the old single-column full-width view
            // was the app's look before this round and must stay reachable.
            o.optString("cardSize", "normal").takeIf { it in listOf("small", "normal", "large") } ?: "normal",
            o.optInt("cardsPerRow", 1).let { v -> if (v in listOf(1, 2, 3, 4, 5, 10)) v else 1 },
            // Migration: JSON saved before onboarding existed has no key —
            // those users already set the app up, so default TRUE.
            o.optBoolean("onboarded", true),
            farms,
            o.optString("activeFarmId", "")
            )
        }
    }
}

/** Punjabi desi calendar — approximate mapping of Gregorian dates to desi months. */
object DesiCalendar {
    // (month name, start month 0-based, start day) — Chet starts ~14 Mar
    private val months = listOf(
        "Chet" to (2 to 14), "Vaisakh" to (3 to 14), "Jeth" to (4 to 15),
        "Harh" to (5 to 15), "Sawan" to (6 to 17), "Bhadon" to (7 to 17),
        "Assu" to (8 to 17), "Katak" to (9 to 18), "Maghar" to (10 to 17),
        "Poh" to (11 to 16), "Magh" to (0 to 14), "Phaggan" to (1 to 13)
    )
    val monthNames = listOf("Chet", "Vaisakh", "Jeth", "Harh", "Sawan", "Bhadon", "Assu", "Katak", "Maghar", "Poh", "Magh", "Phaggan")

    fun desiMonthDay(dateStr: String): Pair<String, Int> {
        return try {
            val p = dateStr.split("-")
            val cal = Calendar.getInstance()
            cal.set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt())
            desiMonthDay(cal)
        } catch (_: Exception) { "Vaisakh" to 1 }
    }

    fun desiMonthDay(cal: Calendar): Pair<String, Int> {
        val m = cal.get(Calendar.MONTH)
        val d = cal.get(Calendar.DAY_OF_MONTH)
        // Find the latest month start <= this date in the desi year order.
        var best = "Chet" to 1
        var bestKey = -1
        for ((name, start) in months) {
            val sm = start.first
            val sd = start.second
            // Key within a Mar->Mar year: Mar=0 ... Feb=11
            val key = ((sm - 2 + 12) % 12) * 100 + sd
            val curKey = ((m - 2 + 12) % 12) * 100 + d
            if (key <= curKey && key > bestKey) { bestKey = key; best = name to 1 }
        }
        // Day-of-month inside desi month: days since its start + 1 (approx, 30/31 day months ignored)
        val (name, _) = best
        val start = months.first { it.first == name }.second
        val startCal = Calendar.getInstance()
        startCal.set(cal.get(Calendar.YEAR), start.first, start.second)
        if (startCal.after(cal)) startCal.add(Calendar.YEAR, -1)
        val day = ((cal.timeInMillis - startCal.timeInMillis) / 86400000L).toInt() + 1
        return name to day.coerceIn(1, 32)
    }

    fun todayDesi(): String {
        val (m, d) = desiMonthDay(Calendar.getInstance())
        return "$d $m"
    }
}
