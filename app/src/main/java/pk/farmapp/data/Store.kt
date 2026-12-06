package pk.farmapp.data

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val weatherCode: Int = -1,
    val areaName: String = "",
    val daily: List<DailyForecast> = emptyList(),
    val loadError: Boolean = false,
    val uiMessage: String? = null,
    // #2: set when the last save() actually failed to write the file —
    // the UI shows a "Save nahi hua" snackbar with a retry. Runtime flag
    // only: stateToJson never writes it, so it is never persisted.
    val saveFailed: Boolean = false,
    val loaded: Boolean = false
) {
    val totalKharcha: Long get() = crops.sumOf { it.kharcha } + tractor.sumOf { it.amount } + workers.sumOf { it.wage }
    val totalBikri: Long get() = crops.sumOf { it.bikri } + sales.sumOf { it.amount }
    val totalProfit: Long get() = totalBikri - totalKharcha
    // #6: udhar totals are per ACTIVE farm (tractor/workers/sales stay
    // global by MVP scope — see monthTotals in HomeScreens.kt).
    val udharDena: Long get() = udhar.filter { it.farmId == settings.activeFarmId }.sumOf { it.balance.coerceAtLeast(0) }
    val udharLena: Long get() = udhar.filter { it.farmId == settings.activeFarmId }.sumOf { (-it.balance).coerceAtLeast(0) }
}

class FarmViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()
    private val filesDir: File get() = getApplication<Application>().filesDir
    private val plainFile: File get() = File(filesDir, "farm_data.json")
    private val plainBakFile: File get() = File(filesDir, "farm_data.json.bak")
    private val encFile: File get() = File(filesDir, "farm_data.enc")
    private val encBakFile: File get() = File(filesDir, "farm_data.enc.bak")
    private val http = OkHttpClient()
    private val saveMutex = Mutex()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            load()
            fetchWeather()
            fetchAreaName()
        }
    }

    // ---- encrypted storage (C4) ----
    // Farm data lives in farm_data.enc, encrypted with EncryptedFile
    // (AES-256-GCM, Android Keystore MasterKey). The old plaintext
    // farm_data.json is migrated once on load and kept as farm_data.json.bak.

    private fun masterKey(): MasterKey {
        val context = getApplication<Application>()
        return MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private fun encryptedFile(file: File): EncryptedFile {
        val context = getApplication<Application>()
        return EncryptedFile.Builder(
            context, file, masterKey(),
            EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
        ).build()
    }

    private fun readEncrypted(file: File): String {
        encryptedFile(file).openFileInput().use { input ->
            return input.readBytes().toString(Charsets.UTF_8)
        }
    }

    /** Write JSON encrypted, atomically: temp file then rename. */
    private fun writeEncrypted(json: String) {
        val tmp = File(filesDir, "farm_data.enc.tmp")
        encryptedFile(tmp).openFileOutput().use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        }
        if (encFile.exists()) encFile.delete()
        tmp.renameTo(encFile)
    }

    /** Keep a backup copy of the encrypted data file (M15). */
    private fun backupEncFile() {
        try {
            if (encFile.exists()) encFile.copyTo(encBakFile, overwrite = true)
        } catch (_: Exception) { }
    }

    private fun load() {
        try {
            // Migration (C4): plaintext farm_data.json -> encrypted farm_data.enc (once).
            if (!encFile.exists() && plainFile.exists()) {
                try {
                    val migrated = JSONObject(plainFile.readText())
                    writeEncrypted(migrated.toString())
                    if (plainBakFile.exists()) plainBakFile.delete()
                    plainFile.renameTo(plainBakFile)
                } catch (_: Exception) { /* fall through: try reading the plaintext below */ }
            }
            if (!encFile.exists() && !plainFile.exists()) {
                // First run: seed the user's own reference demo data
                // (screenshots 01/02/04) so the app opens looking exactly
                // like the approved design. Every seeded row is editable
                // and deletable like a user-entered row.
                _state.value = seedAppState()
                save()
                return
            }
            val text = if (encFile.exists()) readEncrypted(encFile) else plainFile.readText()
            val o = JSONObject(text)
            _state.update { stateFromJson(o, it) }
            // After every successful load, keep a .bak copy (M15).
            backupEncFile()
        } catch (_: Exception) {
            // Corrupt data file (M15): do NOT silently load empty state —
            // flag it so the UI can offer restore from backup.
            _state.update { it.copy(loaded = true, loadError = true) }
        }
    }

    private fun <T> jsonList(arr: JSONArray?, f: (JSONObject) -> T): List<T> {
        val out = mutableListOf<T>()
        if (arr != null) for (i in 0 until arr.length()) {
            try { out.add(f(arr.getJSONObject(i))) } catch (_: Exception) { }
        }
        return out
    }

    /** Parse a full state JSON object on top of the current state. */
    private fun stateFromJson(o: JSONObject, base: AppState): AppState {
        val parsed = base.copy(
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
            settings = if (o.has("settings")) Settings.fromJson(o.getJSONObject("settings")) else base.settings,
            loaded = true,
            loadError = false
        )
        // #6 migration: data saved before multi-farm has no farms list and
        // no farmId on its records. Build one default farm from the saved
        // farm name/location and attach every record to it — otherwise the
        // farm filter would hide the user's whole history. A stale
        // activeFarmId (farm deleted in another copy) is repaired too.
        var st = parsed.settings
        if (st.farms.isEmpty()) {
            val f = Farm(name = st.farmName.ifBlank { "Meri Farm" }, village = st.village, lat = st.farmLat, lng = st.farmLng)
            st = st.copy(farms = listOf(f), activeFarmId = f.id)
        } else if (st.farms.none { it.id == st.activeFarmId }) {
            st = st.copy(activeFarmId = st.farms.first().id)
        }
        val active = st.activeFarmId
        return parsed.copy(
            crops = parsed.crops.map { if (it.farmId.isBlank()) it.copy(farmId = active) else it },
            udhar = parsed.udhar.map { if (it.farmId.isBlank()) it.copy(farmId = active) else it },
            tubewells = parsed.tubewells.map { if (it.farmId.isBlank()) it.copy(farmId = active) else it },
            settings = st
        )
    }

    /** Serialise the whole state. With stripPin the PIN is blanked (C2, backup export). */
    private fun stateToJson(s: AppState, stripPin: Boolean = false): JSONObject {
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
        o.put("settings", if (stripPin) s.settings.copy(pin = "").toJson() else s.settings.toJson())
        return o
    }

    /** Save current state to the encrypted file (offline-first, app-private storage).
     *  Writes are serialised with a Mutex (Minor 8) so rapid mutations cannot
     *  complete out of order and lose newer writes.
     *  #2: a failed write now sets saveFailed (the UI shows a retry snackbar)
     *  instead of failing silently while the UI already said "Saved". The
     *  .bak copy runs OUTSIDE the main try — a .bak failure must not raise
     *  a false save-failed alarm. #4: after every successful save the
     *  reminder snapshot is refreshed so BootReceiver can re-arm alarms. */
    fun save() {
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                val s = _state.value
                var ok = true
                try {
                    writeEncrypted(stateToJson(s).toString())
                    try { ReminderScheduler.persistSnapshot(getApplication<Application>(), s.reminders) } catch (_: Exception) { }
                    _state.update { it.copy(saveFailed = false) }
                } catch (_: Exception) {
                    ok = false
                    _state.update { it.copy(saveFailed = true) }
                }
                // .bak copy in its own try/catch (backupEncFile swallows its
                // own errors too) — never part of the save success signal.
                if (ok && s.settings.autoBackup) backupEncFile()
            }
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
            _state.update { stateFromJson(o, it) }
            // #4: an imported state carries its own reminders — re-arm them,
            // or they sit in the list and never fire. Its own try/catch:
            // a scheduler failure must not report the import as failed.
            try { ReminderScheduler.rescheduleAll(getApplication<Application>(), _state.value.reminders) } catch (_: Exception) { }
            save(); true
        } catch (_: Exception) { false }
    }

    /** Backup export (C2): the PIN is never written out, and the format carries a version. */
    fun exportJson(): String {
        val s = _state.value
        val o = stateToJson(s, stripPin = true)
        o.put("backupVersion", 2)
        return o.toString()
    }

    /** Save a timestamped copy of the current encrypted data file (M14).
     *  Called before import so the old data can be restored. Returns the
     *  file name, or null on failure. */
    fun backupCurrentState(): String? {
        return try {
            if (!encFile.exists()) return null
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val name = "backup-$stamp.enc"
            encFile.copyTo(File(filesDir, name), overwrite = false)
            name
        } catch (_: Exception) { null }
    }

    /** Clear the corrupt-data flag (M15) once the user has seen the error. */
    fun clearLoadError() { _state.update { it.copy(loadError = false) } }

    /** #2: clear the save-failed flag once the user has seen the warning. */
    fun clearSaveFailed() { _state.update { it.copy(saveFailed = false) } }

    /** Restore from backup (M15): encrypted farm_data.enc.bak first, then the
     *  plaintext farm_data.json.bak. On success the data is re-saved encrypted
     *  and the error flag is cleared. Returns true on success. */
    fun restoreBackup(): Boolean {
        return try {
            val text: String? = when {
                encBakFile.exists() -> {
                    encBakFile.copyTo(encFile, overwrite = true)
                    readEncrypted(encFile)
                }
                plainBakFile.exists() -> {
                    val plain = plainBakFile.readText()
                    JSONObject(plain) // validate before overwriting the encrypted file
                    writeEncrypted(plain)
                    plain
                }
                else -> null
            }
            if (text == null) return false
            val o = JSONObject(text)
            _state.update { stateFromJson(o, it) }
            // #4: same as import — the restored state brings its reminders.
            // Own try/catch: a scheduler failure must not fail the restore.
            try { ReminderScheduler.rescheduleAll(getApplication<Application>(), _state.value.reminders) } catch (_: Exception) { }
            save()
            true
        } catch (_: Exception) { false }
    }

    /** Clear all demo/user entries but keep settings (used by the "Clear demo data" button). */
    fun clearAllData() {
        _state.update {
            it.copy(
                crops = emptyList(), udhar = emptyList(), tubewells = emptyList(),
                reminders = emptyList(), workers = emptyList(), tractor = emptyList(),
                stock = emptyList(), sales = emptyList(), land = emptyList(),
                family = emptyList(), mandi = emptyList()
            )
        }
        save()
    }

    /** One-shot UI message (e.g. "Saved" / "Deleted") shown via SnackbarHost in App.kt. */
    fun showMessage(msg: String) { _state.update { it.copy(uiMessage = msg) } }
    fun clearUiMessage() { _state.update { it.copy(uiMessage = null) } }

    // ---- mutations (every one persists) ----
    fun upsertCrop(c: Crop) {
        // #6: a record with no farm belongs to the active farm.
        val withFarm = if (c.farmId.isBlank()) c.copy(farmId = _state.value.settings.activeFarmId) else c
        val old = _state.value.crops.firstOrNull { it.id == withFarm.id }
        _state.update { it.copy(crops = it.crops.filter { x -> x.id != withFarm.id } + withFarm) }
        // #7: keep the harvest reminder in step with the katai date.
        syncHarvestReminder(old, withFarm)
        save()
    }
    fun deleteCrop(id: String) {
        // #7: a deleted crop must not leave an orphan harvest alarm behind.
        val app = getApplication<Application>()
        _state.value.reminders.filter { it.cropId == id }.forEach { ReminderScheduler.cancel(app, it.id) }
        _state.update { it.copy(crops = it.crops.filter { x -> x.id != id }, reminders = it.reminders.filter { it.cropId != id }) }
        save()
    }

    /** #7: sync the linked harvest reminder with the crop's katai date.
     *  Runs ONLY when the date actually changed: delete-then-create, so
     *  an edit can never leave a duplicate or a stale alarm behind. The
     *  old reminder's alarm is cancelled, not just its list entry — the
     *  alarm lives in AlarmManager and would still fire otherwise.
     *  NOTE: a name-only edit does not retitle the reminder (by design). */
    private fun syncHarvestReminder(old: Crop?, crop: Crop) {
        if (old?.harvestDate == crop.harvestDate) return
        val app = getApplication<Application>()
        _state.value.reminders.filter { it.cropId == crop.id }.forEach { ReminderScheduler.cancel(app, it.id) }
        _state.update { s -> s.copy(reminders = s.reminders.filter { it.cropId != crop.id }) }
        if (crop.harvestDate.isBlank()) return
        val r = Reminder(
            title = "${tr(_state.value.settings.language, "harvestReminder")}: ${crop.name}",
            date = crop.harvestDate, time = "08:00", cropId = crop.id
        )
        _state.update { s -> s.copy(reminders = s.reminders.filter { it.id != r.id } + r) }
        ReminderScheduler.schedule(app, r)
    }
    fun addCropEntry(cropId: String, e: CropEntry) {
        _state.update { s -> s.copy(crops = s.crops.map { if (it.id == cropId) it.copy(entries = it.entries + e) else it }) }; save()
    }
    fun deleteCropEntry(cropId: String, entryId: String) {
        _state.update { s -> s.copy(crops = s.crops.map { if (it.id == cropId) it.copy(entries = it.entries.filter { e -> e.id != entryId }) else it }) }; save()
    }
    fun upsertUdhar(c: UdharContact) {
        // #6: a record with no farm belongs to the active farm.
        val withFarm = if (c.farmId.isBlank()) c.copy(farmId = _state.value.settings.activeFarmId) else c
        _state.update { it.copy(udhar = it.udhar.filter { x -> x.id != withFarm.id } + withFarm) }; save()
    }
    fun deleteUdhar(id: String) { _state.update { it.copy(udhar = it.udhar.filter { x -> x.id != id }) }; save() }
    fun upsertTubewell(t: Tubewell) {
        // #6: a record with no farm belongs to the active farm.
        val withFarm = if (t.farmId.isBlank()) t.copy(farmId = _state.value.settings.activeFarmId) else t
        _state.update { it.copy(tubewells = it.tubewells.filter { x -> x.id != withFarm.id } + withFarm) }; save()
    }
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
    fun updateSettings(s: Settings) {
        val old = _state.value.settings
        // #6: keep the active Farm in step with the single-farm fields the
        // older screens still write (farmName/village/farmLat/farmLng) —
        // the farms list is the source of truth, these are its mirror.
        _state.update { it.copy(settings = s.syncActiveFarm()) }; save()
        if (s.farmLat != old.farmLat || s.farmLng != old.farmLng) refreshLocationData()
    }

    /** #6: mirror the single-farm fields (farmName/village/farmLat/farmLng)
     *  into the ACTIVE Farm entry, so the farms list and the older screens
     *  (profile edit, location save) never disagree. No-op when the active
     *  farm already matches. */
    private fun Settings.syncActiveFarm(): Settings {
        if (farms.isEmpty() || activeFarmId.isBlank()) return this
        return copy(farms = farms.map { f ->
            if (f.id == activeFarmId) f.copy(name = farmName, village = village, lat = farmLat, lng = farmLng) else f
        })
    }

    // ---- farms (multi-farm, #6) ----
    fun setActiveFarm(id: String) {
        if (_state.value.settings.farms.none { it.id == id }) return
        val f = _state.value.settings.farms.first { it.id == id }
        // Switching farms also switches the mirrored single-farm fields,
        // so the header/weather/location all follow the active farm.
        _state.update { it.copy(settings = it.settings.copy(activeFarmId = id, farmName = f.name, village = f.village, farmLat = f.lat, farmLng = f.lng)) }
        save()
        refreshLocationData()
    }

    fun upsertFarm(f: Farm) {
        _state.update { s ->
            val farms = s.settings.farms.filter { it.id != f.id } + f
            val active = if (s.settings.activeFarmId.isBlank()) f.id else s.settings.activeFarmId
            var st = s.settings.copy(farms = farms, activeFarmId = active)
            if (f.id == active) st = st.copy(farmName = f.name, village = f.village, farmLat = f.lat, farmLng = f.lng)
            // TEACHER FIX: records saved while farms was empty (fresh install
            // or corrupt-file first session) carry a blank farmId — attach
            // them to the active farm, or adding the first farm hides them
            // from every list until the next restart (migration only runs
            // on load). Idempotent: after migration no blank farmId exists.
            s.copy(
                settings = st,
                crops = s.crops.map { if (it.farmId.isBlank()) it.copy(farmId = active) else it },
                udhar = s.udhar.map { if (it.farmId.isBlank()) it.copy(farmId = active) else it },
                tubewells = s.tubewells.map { if (it.farmId.isBlank()) it.copy(farmId = active) else it }
            )
        }
        save()
    }

    /** #6: delete a farm. moveToId != null moves its crops/udhar/tubewells
     *  to that farm; null deletes them with the farm. The UI hides delete
     *  for the last farm, so farms never becomes empty through this call. */
    fun deleteFarm(id: String, moveToId: String?) {
        _state.update { s ->
            var next = s
            if (moveToId != null) {
                next = next.copy(
                    crops = next.crops.map { if (it.farmId == id) it.copy(farmId = moveToId) else it },
                    udhar = next.udhar.map { if (it.farmId == id) it.copy(farmId = moveToId) else it },
                    tubewells = next.tubewells.map { if (it.farmId == id) it.copy(farmId = moveToId) else it }
                )
            } else {
                next = next.copy(
                    crops = next.crops.filter { it.farmId != id },
                    udhar = next.udhar.filter { it.farmId != id },
                    tubewells = next.tubewells.filter { it.farmId != id }
                )
            }
            val farms = next.settings.farms.filter { it.id != id }
            var st = next.settings.copy(farms = farms)
            if (st.activeFarmId == id) {
                val first = farms.firstOrNull()
                st = st.copy(
                    activeFarmId = first?.id ?: "",
                    farmName = first?.name ?: st.farmName,
                    village = first?.village ?: st.village,
                    farmLat = first?.lat ?: st.farmLat,
                    farmLng = first?.lng ?: st.farmLng
                )
            }
            next.copy(settings = st)
        }
        save()
    }

    /** Welcome screen (v6): first-run setup — save the farmer's name/farm and never show it again. */
    fun completeOnboarding(name: String, farm: String) {
        val st = _state.value.settings
        // #6: blank farm keeps the saved name — otherwise syncActiveFarm
        // would rename the default farm to "".
        updateSettings(st.copy(farmerName = name.ifBlank { "Kisan" }, farmName = farm.ifBlank { st.farmName }, onboarded = true))
    }

    /** Welcome screen (v6): let the farmer look around with sample data first. */
    fun loadDemo(name: String, farm: String) {
        val seed = seedAppState()
        // NOTE: settings come from the SEED (not the current state) — the
        // seed's crops carry the seed farm's id, so the settings must carry
        // the same farm or the farm filter would hide every seeded row.
        // #6: the typed farm name also renames the default farm, so the
        // farms list and the header never disagree.
        val newSettings = seed.settings.copy(
            onboarded = true,
            farmerName = name.ifBlank { seed.settings.farmerName },
            farmName = farm.ifBlank { seed.settings.farmName }
        ).syncActiveFarm()
        _state.value = seed.copy(
            settings = newSettings,
            loaded = true
        )
        // TEACHER FIX: v6's loadDemo ended with ReminderScheduler.rescheduleAll,
        // which this project's scheduler API does not have — the Student dropped
        // the line and the 2 seeded demo reminders (today 08:00 / 17:00) were
        // never scheduled, so they would show in the list but never fire.
        // Schedule them with the local API instead (schedule() silently
        // skips reminders whose time is already past).
        _state.value.reminders.filter { !it.done }.forEach { ReminderScheduler.schedule(getApplication<Application>(), it) }
        save()
    }

    /** Re-fetch live weather + area name (e.g. right after the user saves a new farm location). */
    fun refreshLocationData() { fetchWeather(); fetchAreaName() }

    /** Saved farm coordinates, or Multan (Punjab) as the default. */
    private fun farmCoords(): Pair<Double, Double> {
        val st = _state.value.settings
        return if (st.farmLat != 0.0) st.farmLat to st.farmLng else 30.18 to 71.47
    }

    /** WMO weather-code -> short Urdu condition word. */
    private fun wmoWord(code: Int): String = when (code) {
        0 -> "صاف"
        1, 2 -> "ہلکے بادل"
        3 -> "ابر آلود"
        45, 48 -> "دھند"
        51, 53, 55 -> "ہلکی بارش"
        56, 57 -> "جمتی بارش"
        61, 63, 65 -> "بارش"
        66, 67 -> "جمتی بارش"
        71, 73, 75, 77 -> "برف"
        80, 81, 82 -> "بارش کے چھینٹے"
        85, 86 -> "برف باری"
        95 -> "گرج چمک"
        96, 99 -> "گرج چمک + اولے"
        else -> ""
    }

    /** Live weather from Open-Meteo (HTTPS only, no key). Falls back silently offline.
     *  Current conditions plus the 7-day forecast (M24). */
    private fun fetchWeather() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val (lat, lng) = farmCoords()
                val req = Request.Builder()
                    .url("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng&current=temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,weather_code&timezone=Asia%2FKarachi&forecast_days=7")
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@launch
                    val body = resp.body?.string() ?: return@launch
                    val o = JSONObject(body)
                    val cur = o.getJSONObject("current")
                    val temp = cur.optDouble("temperature_2m", Double.NaN)
                    val hum = cur.optInt("relative_humidity_2m", -1)
                    val wind = cur.optDouble("wind_speed_10m", Double.NaN)
                    val code = cur.optInt("weather_code", -1)
                    val cond = wmoWord(code)
                    val text = if (!temp.isNaN()) {
                        val parts = mutableListOf<String>()
                        parts += "%.0f°C".format(temp)
                        if (cond.isNotEmpty()) parts += cond
                        if (!wind.isNaN()) parts += "ہوا %.0f km/h".format(wind)
                        if (hum >= 0) parts += "نمی %d%%".format(hum)
                        parts.joinToString("  •  ")
                    } else ""
                    val dailyList = mutableListOf<DailyForecast>()
                    val dailyObj = o.optJSONObject("daily")
                    if (dailyObj != null) {
                        val times = dailyObj.optJSONArray("time")
                        val maxs = dailyObj.optJSONArray("temperature_2m_max")
                        val mins = dailyObj.optJSONArray("temperature_2m_min")
                        val precips = dailyObj.optJSONArray("precipitation_probability_max")
                        val codes = dailyObj.optJSONArray("weather_code")
                        val n = times?.length() ?: 0
                        for (i in 0 until n) {
                            dailyList.add(
                                DailyForecast(
                                    date = times?.optString(i, "") ?: "",
                                    max = maxs?.optDouble(i, 0.0) ?: 0.0,
                                    min = mins?.optDouble(i, 0.0) ?: 0.0,
                                    precipProb = precips?.optInt(i, 0) ?: 0,
                                    code = codes?.optInt(i, -1) ?: -1
                                )
                            )
                        }
                    }
                    if (text.isNotEmpty() || dailyList.isNotEmpty()) withContext(Dispatchers.Main) {
                        _state.update { st ->
                            var next = st
                            if (text.isNotEmpty()) next = next.copy(weather = text, weatherCode = code)
                            if (dailyList.isNotEmpty()) next = next.copy(daily = dailyList)
                            next
                        }
                    }
                }
            } catch (_: Exception) { }
        }
    }

    /** Area / village name for the saved farm coordinates, via OpenStreetMap Nominatim (free, no key). */
    private fun fetchAreaName() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val (lat, lng) = farmCoords()
                val req = Request.Builder()
                    .url("https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lng&zoom=10")
                    .header("User-Agent", "KisanYar/1.2.0 (pk.farmapp)")
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@launch
                    val body = resp.body?.string() ?: return@launch
                    val addr = JSONObject(body).optJSONObject("address") ?: return@launch
                    val place = addr.optString("village")
                        .ifEmpty { addr.optString("town") }
                        .ifEmpty { addr.optString("city") }
                        .ifEmpty { addr.optString("municipality") }
                        .ifEmpty { addr.optString("county") }
                    if (place.isEmpty()) return@launch
                    val stateName = addr.optString("state")
                    val name = if (stateName.isNotEmpty()) "$place, $stateName" else place
                    withContext(Dispatchers.Main) {
                        _state.update { it.copy(areaName = name) }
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
