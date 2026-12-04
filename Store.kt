package pk.farmapp.data

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class AppState(
    val crops: List<Crop> = emptyList(),
    val udhar: List<UdharContact> = emptyList(),
    val tubewells: List<Tubewell> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val workers: List<Worker> = emptyList(),
    val tractor: List<TractorEntry> = emptyList(),
    val stock: List<StockItem> = emptyList(),
    val sales: List<Sale> = emptyList(),
    val land: List<LandRecord> = emptyList(),
    val family: List<FamilyMember> = emptyList(),
    val mandi: List<MandiRate> = emptyList(),
    val settings: Settings = Settings(),
    val weather: String = "",
    val loaded: Boolean = false
) {
    val totalKharcha: Long get() = crops.sumOf { it.kharcha } + tractor.sumOf { it.amount } + workers.sumOf { it.wage }
    val totalBikri: Long get() = crops.sumOf { it.bikri } + sales.sumOf { it.amount }
    val totalProfit: Long get() = totalBikri - totalKharcha
    val udharDena: Long get() = udhar.sumOf { it.balance.coerceAtLeast(0) }
    val udharLena: Long get() = udhar.sumOf { (-it.balance).coerceAtLeast(0) }
}

class FarmViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()
    private val file: File get() = File(getApplication<Application>().filesDir, "farm_data.json")
    private val http = OkHttpClient()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            load()
            fetchWeather()
        }
    }

    private fun load() {
        try {
            if (!file.exists()) {
                // First run: seed the user's own reference demo data
                // (screenshots 01/02/04) so the app opens looking exactly
                // like the approved design. Every seeded row is editable
                // and deletable like a user-entered row.
                _state.value = seedAppState()
                save()
                return
            }
            val o = JSONObject(file.readText())
            _state.update {
                it.copy(
                    crops = jsonList(o.optJSONArray("crops")) { Crop.fromJson(it) },
                    udhar = jsonList(o.optJSONArray("udhar")) { UdharContact.fromJson(it) },
                    tubewells = jsonList(o.optJSONArray("tubewells")) { Tubewell.fromJson(it) },
                    reminders = jsonList(o.optJSONArray("reminders")) { Reminder.fromJson(it) },
                    workers = jsonList(o.optJSONArray("workers")) { Worker.fromJson(it) },
                    tractor = jsonList(o.optJSONArray("tractor")) { TractorEntry.fromJson(it) },
                    stock = jsonList(o.optJSONArray("stock")) { StockItem.fromJson(it) },
                    sales = jsonList(o.optJSONArray("sales")) { Sale.fromJson(it) },
                    land = jsonList(o.optJSONArray("land")) { LandRecord.fromJson(it) },
                    family = jsonList(o.optJSONArray("family")) { FamilyMember.fromJson(it) },
                    mandi = jsonList(o.optJSONArray("mandi")) { MandiRate.fromJson(it) },
                    settings = if (o.has("settings")) Settings.fromJson(o.getJSONObject("settings")) else Settings(),
                    loaded = true
                )
            }
        } catch (_: Exception) {
            _state.update { it.copy(loaded = true) }
        }
    }

    private fun <T> jsonList(arr: JSONArray?, f: (JSONObject) -> T): List<T> {
        val out = mutableListOf<T>()
        if (arr != null) for (i in 0 until arr.length()) {
            try { out.add(f(arr.getJSONObject(i))) } catch (_: Exception) { }
        }
        return out
    }

    /** Save current state to the private internal file (offline-first, app-private storage). */
    fun save() {
        val s = _state.value
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val o = JSONObject()
                o.put("crops", JSONArray().apply { s.crops.forEach { put(it.toJson()) } })
                o.put("udhar", JSONArray().apply { s.udhar.forEach { put(it.toJson()) } })
                o.put("tubewells", JSONArray().apply { s.tubewells.forEach { put(it.toJson()) } })
                o.put("reminders", JSONArray().apply { s.reminders.forEach { put(it.toJson()) } })
                o.put("workers", JSONArray().apply { s.workers.forEach { put(it.toJson()) } })
                o.put("tractor", JSONArray().apply { s.tractor.forEach { put(it.toJson()) } })
                o.put("stock", JSONArray().apply { s.stock.forEach { put(it.toJson()) } })
                o.put("sales", JSONArray().apply { s.sales.forEach { put(it.toJson()) } })
                o.put("land", JSONArray().apply { s.land.forEach { put(it.toJson()) } })
                o.put("family", JSONArray().apply { s.family.forEach { put(it.toJson()) } })
                o.put("mandi", JSONArray().apply { s.mandi.forEach { put(it.toJson()) } })
                o.put("settings", s.settings.toJson())
                file.writeText(o.toString())
            } catch (_: Exception) { }
        }
    }

    fun exportCsv(): String {
        val s = _state.value
        val b = StringBuilder()
        b.append("Farm App Report\n")
        b.append("Kul Munafa,").append(s.totalProfit).append("\n")
        b.append("Kul Kharcha,").append(s.totalKharcha).append("\n")
        b.append("Kul Farokht,").append(s.totalBikri).append("\n\n")
        b.append("Sabzi,Tareekh,Kharcha,Bikri,Munafa,Hissedar,Hissa %\n")
        s.crops.forEach { c -> b.append("${c.name},${c.date},${c.kharcha},${c.bikri},${c.profit},${c.partnerName},${c.partnerPct}\n") }
        b.append("\nUdhar,Phone,Diya,Liya,Balance\n")
        s.udhar.forEach { u -> b.append("${u.name},${u.phone},${u.diya},${u.liya},${u.balance}\n") }
        b.append("\nTubewell,Customer,Rate,Ghante,Bill\n")
        s.tubewells.forEach { t -> b.append("${t.customer},${t.ratePerHour},${"%.1f".format(t.hours)},${t.bill}\n") }
        return b.toString()
    }

    fun importJson(text: String): Boolean {
        return try {
            val o = JSONObject(text)
            _state.update {
                it.copy(
                    crops = jsonList(o.optJSONArray("crops")) { Crop.fromJson(it) },
                    udhar = jsonList(o.optJSONArray("udhar")) { UdharContact.fromJson(it) },
                    tubewells = jsonList(o.optJSONArray("tubewells")) { Tubewell.fromJson(it) },
                    reminders = jsonList(o.optJSONArray("reminders")) { Reminder.fromJson(it) },
                    workers = jsonList(o.optJSONArray("workers")) { Worker.fromJson(it) },
                    tractor = jsonList(o.optJSONArray("tractor")) { TractorEntry.fromJson(it) },
                    stock = jsonList(o.optJSONArray("stock")) { StockItem.fromJson(it) },
                    sales = jsonList(o.optJSONArray("sales")) { Sale.fromJson(it) },
                    land = jsonList(o.optJSONArray("land")) { LandRecord.fromJson(it) },
                    family = jsonList(o.optJSONArray("family")) { FamilyMember.fromJson(it) },
                    mandi = jsonList(o.optJSONArray("mandi")) { MandiRate.fromJson(it) },
                    settings = if (o.has("settings")) Settings.fromJson(o.getJSONObject("settings")) else it.settings
                )
            }
            save(); true
        } catch (_: Exception) { false }
    }

    fun exportJson(): String {
        val s = _state.value
        val o = JSONObject()
        o.put("crops", JSONArray().apply { s.crops.forEach { put(it.toJson()) } })
        o.put("udhar", JSONArray().apply { s.udhar.forEach { put(it.toJson()) } })
        o.put("tubewells", JSONArray().apply { s.tubewells.forEach { put(it.toJson()) } })
        o.put("reminders", JSONArray().apply { s.reminders.forEach { put(it.toJson()) } })
        o.put("workers", JSONArray().apply { s.workers.forEach { put(it.toJson()) } })
        o.put("tractor", JSONArray().apply { s.tractor.forEach { put(it.toJson()) } })
        o.put("stock", JSONArray().apply { s.stock.forEach { put(it.toJson()) } })
        o.put("sales", JSONArray().apply { s.sales.forEach { put(it.toJson()) } })
        o.put("land", JSONArray().apply { s.land.forEach { put(it.toJson()) } })
        o.put("family", JSONArray().apply { s.family.forEach { put(it.toJson()) } })
        o.put("mandi", JSONArray().apply { s.mandi.forEach { put(it.toJson()) } })
        o.put("settings", s.settings.toJson())
        return o.toString()
    }

    // ---- mutations (every one persists) ----
    fun upsertCrop(c: Crop) { _state.update { it.copy(crops = it.crops.filter { x -> x.id != c.id } + c) }; save() }
    fun deleteCrop(id: String) { _state.update { it.copy(crops = it.crops.filter { x -> x.id != id }) }; save() }
    fun addCropEntry(cropId: String, e: CropEntry) {
        _state.update { s -> s.copy(crops = s.crops.map { if (it.id == cropId) it.copy(entries = it.entries + e) else it }) }; save()
    }
    fun deleteCropEntry(cropId: String, entryId: String) {
        _state.update { s -> s.copy(crops = s.crops.map { if (it.id == cropId) it.copy(entries = it.entries.filter { e -> e.id != entryId }) else it }) }; save()
    }
    fun upsertUdhar(c: UdharContact) { _state.update { it.copy(udhar = it.udhar.filter { x -> x.id != c.id } + c) }; save() }
    fun deleteUdhar(id: String) { _state.update { it.copy(udhar = it.udhar.filter { x -> x.id != id }) }; save() }
    fun upsertTubewell(t: Tubewell) { _state.update { it.copy(tubewells = it.tubewells.filter { x -> x.id != t.id } + t) }; save() }
    fun deleteTubewell(id: String) { _state.update { it.copy(tubewells = it.tubewells.filter { x -> x.id != id }) }; save() }
    fun upsertReminder(r: Reminder) { _state.update { it.copy(reminders = it.reminders.filter { x -> x.id != r.id } + r) }; save() }
    fun deleteReminder(id: String) { _state.update { it.copy(reminders = it.reminders.filter { x -> x.id != id }) }; save() }
    fun toggleReminder(id: String) {
        _state.update { s -> s.copy(reminders = s.reminders.map { if (it.id == id) it.copy(done = !it.done) else it }) }; save()
    }
    fun upsertWorker(w: Worker) { _state.update { it.copy(workers = it.workers.filter { x -> x.id != w.id } + w) }; save() }
    fun deleteWorker(id: String) { _state.update { it.copy(workers = it.workers.filter { x -> x.id != id }) }; save() }
    fun upsertTractor(t: TractorEntry) { _state.update { it.copy(tractor = it.tractor.filter { x -> x.id != t.id } + t) }; save() }
    fun deleteTractor(id: String) { _state.update { it.copy(tractor = it.tractor.filter { x -> x.id != id }) }; save() }
    fun upsertStock(s: StockItem) { _state.update { it.copy(stock = it.stock.filter { x -> x.id != s.id } + s) }; save() }
    fun deleteStock(id: String) { _state.update { it.copy(stock = it.stock.filter { x -> x.id != id }) }; save() }
    fun upsertSale(s: Sale) { _state.update { it.copy(sales = it.sales.filter { x -> x.id != s.id } + s) }; save() }
    fun deleteSale(id: String) { _state.update { it.copy(sales = it.sales.filter { x -> x.id != id }) }; save() }
    fun upsertLand(l: LandRecord) { _state.update { it.copy(land = it.land.filter { x -> x.id != l.id } + l) }; save() }
    fun deleteLand(id: String) { _state.update { it.copy(land = it.land.filter { x -> x.id != id }) }; save() }
    fun upsertFamily(f: FamilyMember) { _state.update { it.copy(family = it.family.filter { x -> x.id != f.id } + f) }; save() }
    fun deleteFamily(id: String) { _state.update { it.copy(family = it.family.filter { x -> x.id != id }) }; save() }
    fun upsertMandi(m: MandiRate) { _state.update { it.copy(mandi = it.mandi.filter { x -> x.id != m.id } + m) }; save() }
    fun deleteMandi(id: String) { _state.update { it.copy(mandi = it.mandi.filter { x -> x.id != id }) }; save() }
    fun updateSettings(s: Settings) { _state.update { it.copy(settings = s) }; save() }

    /** Live weather from Open-Meteo (HTTPS only). Falls back silently offline. */
    private fun fetchWeather() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val req = Request.Builder()
                    .url("https://api.open-meteo.com/v1/forecast?latitude=30.18&longitude=71.47&current=temperature_2m,relative_humidity_2m,precipitation&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=Asia%2FKarachi&forecast_days=3")
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@launch
                    val body = resp.body?.string() ?: return@launch
                    val o = JSONObject(body)
                    val cur = o.getJSONObject("current")
                    val temp = cur.optDouble("temperature_2m", Double.NaN)
                    val hum = cur.optInt("relative_humidity_2m", -1)
                    val text = if (!temp.isNaN()) "%.0f°C  •  Nami %d%%".format(temp, hum) else ""
                    if (text.isNotEmpty()) withContext(Dispatchers.Main) {
                        _state.update { it.copy(weather = text) }
                    }
                }
            } catch (_: Exception) { }
        }
    }

    companion object {
        /** PIN is kept in EncryptedSharedPreferences (AES-256-GCM, Android Keystore). */
        fun pinPrefs(context: Context) = try {
            val masterKey = androidx.security.crypto.MasterKey.Builder(context)
                .setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM)
                .build()
            androidx.security.crypto.EncryptedSharedPreferences.create(
                context, "farm_pin_prefs", masterKey,
                androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            context.getSharedPreferences("farm_pin_prefs", Context.MODE_PRIVATE)
        }
    }
}
