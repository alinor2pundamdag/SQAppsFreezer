package com.sqappsfreezer.ui

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sqappsfreezer.data.AppEntry
import com.sqappsfreezer.data.FreezeLevel
import com.sqappsfreezer.data.FreezeLog
import com.sqappsfreezer.data.SQDatabase
import com.sqappsfreezer.data.effectivePackage
import com.sqappsfreezer.engine.Blocklist
import com.sqappsfreezer.engine.CapabilityScanner
import com.sqappsfreezer.engine.EngineRouter
import com.sqappsfreezer.notify.ActionsNotifier
import com.sqappsfreezer.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class UiState(
    val capabilities: com.sqappsfreezer.engine.DeviceCapabilities? = null,
    val engineStatus: String = "Scanning…",
    val apps: List<AppEntry> = emptyList(),
    val frozenCount: Int = 0,
    val totalCount: Int = 0,
    val logs: List<FreezeLog> = emptyList(),
    val busyPackage: String? = null,
    val message: String? = null,
    // Phase 3: profiles
    val profiles: List<com.sqappsfreezer.data.Profile> = emptyList(),
    val activeProfileId: Long? = null,
    val busyProfileId: Long? = null,
    // Phase 6: zombie suggestions
    val zombies: List<com.sqappsfreezer.engine.ZombieCandidate> = emptyList(),
    // Live RAM monitor
    val ram: com.sqappsfreezer.ui.RamStats = com.sqappsfreezer.ui.RamStats(),
    // Automation + setup
    val schedules: List<com.sqappsfreezer.data.Schedule> = emptyList(),
    val setup: SetupStatus = SetupStatus(),
    // Clones / dual apps (detected via Shizuku, transient)
    val cloneApps: List<AppEntry> = emptyList(),
    // RAM detail (per-app PSS)
    val ramApps: List<com.sqappsfreezer.ui.RamAppEntry> = emptyList(),
    val ramAppsTotalKb: Long = 0
)

data class SetupStatus(
    val notificationsGranted: Boolean = false,
    val usageAccess: Boolean = false,
    val batteryExempt: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val shizukuRunning: Boolean = false,
    val shizukuPermitted: Boolean = false,
    val exactAlarmAllowed: Boolean = true
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val db = SQDatabase.get(app)
    private val router = EngineRouter(app)
    private val profileRepo = com.sqappsfreezer.data.ProfileRepository(db)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var binderReceivedListener: rikka.shizuku.Shizuku.OnBinderReceivedListener? = null
    private var binderDeadListener: rikka.shizuku.Shizuku.OnBinderDeadListener? = null
    private var ramDetailJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            val caps = withContext(Dispatchers.IO) {
                try { CapabilityScanner.scan(app) } catch (e: Exception) { null }
            }
            _state.value = _state.value.copy(capabilities = caps ?: _state.value.capabilities)
            refreshEngineStatus()
            loadInstalledApps()
        }
        viewModelScope.launch {
            try {
                db.appDao().observeAll().collect { apps ->
                    _state.value = _state.value.copy(
                        apps = apps,
                        frozenCount = apps.count { it.isFrozen },
                        totalCount = apps.size
                    )
                }
            } catch (e: Exception) { /* DB failure must not crash the app */ }
        }
        viewModelScope.launch {
            try {
                // Clone rows are persisted in the DB, so this flow reacts to
                // every freeze/unfreeze — the Thaw/Freeze button always shows
                // the true state, and it survives app restarts.
                db.appDao().observeClones().collect { clones ->
                    _state.value = _state.value.copy(cloneApps = clones)
                }
            } catch (e: Exception) { }
        }
        viewModelScope.launch {
            try {
                db.logDao().observeRecent(50).collect { logs ->
                    _state.value = _state.value.copy(logs = logs)
                }
            } catch (e: Exception) { }
        }
        viewModelScope.launch {
            try {
                profileRepo.observeProfiles().collect { profiles ->
                    _state.value = _state.value.copy(profiles = profiles)
                }
            } catch (e: Exception) { }
        }
        viewModelScope.launch {
            try {
                db.scheduleDao().observeAll().collect { list ->
                    _state.value = _state.value.copy(schedules = list)
                }
            } catch (e: Exception) { }
        }
        // Shizuku binder lifecycle: auto-refresh status when Shizuku connects or dies.
        // Keep references so onCleared() can remove them (no static VM leak).
        binderReceivedListener = rikka.shizuku.Shizuku.OnBinderReceivedListener {
            refreshSetupStatus(); refreshEngineStatus()
        }
        binderDeadListener = rikka.shizuku.Shizuku.OnBinderDeadListener {
            refreshSetupStatus(); refreshEngineStatus()
        }
        try {
            binderReceivedListener?.let { rikka.shizuku.Shizuku.addBinderReceivedListener(it) }
            binderDeadListener?.let { rikka.shizuku.Shizuku.addBinderDeadListener(it) }
        } catch (e: Exception) { }
        _state.value = _state.value.copy(
            activeProfileId = profilePrefs.getLong("active_profile_id", -1L).takeIf { it > 0L }
        )
        refreshSetupStatus()
    }

    override fun onCleared() {
        try { binderReceivedListener?.let { rikka.shizuku.Shizuku.removeBinderReceivedListener(it) } } catch (e: Exception) { }
        try { binderDeadListener?.let { rikka.shizuku.Shizuku.removeBinderDeadListener(it) } } catch (e: Exception) { }
        ramJob?.cancel()
        ramDetailJob?.cancel()
        super.onCleared()
    }

    // ---- Setup / permissions ----

    /** Runs on IO — never blocks the main thread (avoids ANR from binder/PM queries). */
    fun refreshSetupStatus() {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                try {
                    val pm = android.content.pm.PackageManager.PERMISSION_GRANTED
                    val notif = if (android.os.Build.VERSION.SDK_INT >= 33) {
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            app, android.Manifest.permission.POST_NOTIFICATIONS
                        ) == pm
                    } else true
                    val usage = try {
                        val appOps = app.getSystemService(android.content.Context.APP_OPS_SERVICE) as android.app.AppOpsManager
                        appOps.checkOpNoThrow(
                            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                            android.os.Process.myUid(), app.packageName
                        ) == android.app.AppOpsManager.MODE_ALLOWED
                    } catch (e: Exception) { false }
                    val battery = try {
                        (app.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager)
                            .isIgnoringBatteryOptimizations(app.packageName)
                    } catch (e: Exception) { false }
                    val caps = try {
                        com.sqappsfreezer.engine.CapabilityScanner.scan(app)
                    } catch (e: Exception) { null }
                    SetupStatus(
                        notificationsGranted = notif,
                        usageAccess = usage,
                        batteryExempt = battery,
                        accessibilityEnabled = caps?.accessibilityEnabled ?: false,
                        shizukuRunning = caps?.shizukuRunning ?: false,
                        shizukuPermitted = caps?.shizukuPermitted ?: false,
                        exactAlarmAllowed = com.sqappsfreezer.watchdog.ScheduleAlarmScheduler.canScheduleExact(app)
                    ) to caps
                } catch (e: Exception) {
                    SetupStatus() to null
                }
            }
            _state.value = _state.value.copy(
                setup = res.first,
                capabilities = res.second ?: _state.value.capabilities
            )
            if (res.first.usageAccess) scanZombies()
        }
    }

    // ---- Schedules ----

    fun createSchedule(name: String, triggerType: String, profileId: Long, hour: Int, minute: Int) {
        viewModelScope.launch {
            val json = org.json.JSONObject().put("hour", hour).put("minute", minute).toString()
            val id = db.scheduleDao().upsert(
                com.sqappsfreezer.data.Schedule(
                    name = name, triggerType = triggerType, profileId = profileId,
                    conditionJson = json, isActive = true
                )
            )
            val all = db.scheduleDao().getAll()
            com.sqappsfreezer.watchdog.ScheduleAlarmScheduler.rescheduleAll(getApplication(), all)
            _state.value = _state.value.copy(message = "Schedule '$name' created")
        }
    }

    fun toggleSchedule(schedule: com.sqappsfreezer.data.Schedule) {
        viewModelScope.launch {
            db.scheduleDao().upsert(schedule.copy(isActive = !schedule.isActive))
            com.sqappsfreezer.watchdog.ScheduleAlarmScheduler.rescheduleAll(getApplication(), db.scheduleDao().getAll())
        }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch {
            com.sqappsfreezer.watchdog.ScheduleAlarmScheduler.cancel(getApplication(), id)
            db.scheduleDao().delete(id)
            _state.value = _state.value.copy(message = "Schedule deleted")
        }
    }

    fun runScheduleNow(id: Long) {
        viewModelScope.launch {
            val s = db.scheduleDao().getById(id) ?: return@launch
            val n = com.sqappsfreezer.watchdog.ScheduleRunner.applySchedule(getApplication(), s)
            _state.value = _state.value.copy(message = "Applied '${s.name}' (${n} apps)")
        }
    }

    fun rescheduleAllAlarms() {
        viewModelScope.launch {
            com.sqappsfreezer.watchdog.ScheduleAlarmScheduler.rescheduleAll(
                getApplication(), db.scheduleDao().getAll()
            )
        }
    }

    // ---- Integrity / health ----

    fun runIntegrityCheck() {
        viewModelScope.launch {
            // Guard: with Shizuku offline, EngineRouter.isFrozen reports
            // "not frozen" for everything — checking would flip every frozen
            // row to unfrozen in the DB. Refuse instead.
            val shizukuLive = withContext(Dispatchers.IO) {
                try { com.sqappsfreezer.engine.ShizukuEngine(getApplication()).isAvailable() } catch (e: Exception) { false }
            }
            if (!shizukuLive) {
                _state.value = _state.value.copy(message = "Integrity check needs Shizuku — start Shizuku first")
                return@launch
            }
            val apps = _state.value.apps
            var drift = 0
            apps.forEach { app ->
                // Skip clone rows: their disable-state persists per user and checking
                // each would cost one shell call per clone at startup.
                if (app.isClone) return@forEach
                val actual = withContext(Dispatchers.IO) { router.isFrozen(app.effectivePackage(), app.userId) }
                if (actual != app.isFrozen) {
                    db.appDao().update(app.copy(isFrozen = actual))
                    drift++
                    db.logDao().insert(
                        com.sqappsfreezer.data.FreezeLog(
                            packageName = app.packageName, action = if (actual) "FREEZE" else "UNFREEZE",
                            level = app.freezeLevel, engine = "INTEGRITY", trigger = "WATCHDOG",
                            success = true, message = "Reconciled (was ${app.isFrozen}, now $actual)"
                        )
                    )
                }
            }
            _state.value = _state.value.copy(
                message = if (drift == 0) "Integrity OK — no drift" else "Integrity: fixed $drift drift(s)"
            )
        }
    }

    fun scanZombies() {
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                com.sqappsfreezer.engine.ZombieDetector.scan(getApplication())
            }
            _state.value = _state.value.copy(zombies = found)
        }
    }

    // ---- Phase 3: Profiles ----

    private val profilePrefs: android.content.SharedPreferences
        get() = getApplication<Application>().getSharedPreferences("sq_profiles", android.content.Context.MODE_PRIVATE)

    private fun persistActiveProfile(id: Long?) {
        profilePrefs.edit().apply {
            if (id == null) remove("active_profile_id") else putLong("active_profile_id", id)
        }.apply()
    }

    fun createProfile(name: String, level: FreezeLevel, packages: List<String>) {
        viewModelScope.launch {
            val clean = packages.distinct().filter { it.isNotBlank() }
            if (clean.isEmpty()) {
                _state.value = _state.value.copy(message = "Pick at least one app for '${name.trim()}'")
                return@launch
            }
            profileRepo.create(name.trim().ifBlank { "Profile" }, level, clean)
            _state.value = _state.value.copy(message = "Profile '${name.trim()}' created (${clean.size} apps)")
        }
    }

    fun updateProfile(profileId: Long, name: String, level: FreezeLevel, packages: List<String>) {
        viewModelScope.launch {
            val existing = profileRepo.get(profileId) ?: return@launch
            val clean = packages.distinct().filter { it.isNotBlank() }
            profileRepo.update(
                existing.copy(
                    name = name.trim().ifBlank { existing.name },
                    freezeLevel = level.code,
                    packageNamesJson = org.json.JSONArray(clean).toString()
                )
            )
            _state.value = _state.value.copy(message = "Profile updated (${clean.size} apps)")
        }
    }

    /** Freeze every freezable member of the profile, reporting the real success count. */
    fun applyProfile(profileId: Long) {
        viewModelScope.launch {
            val profile = profileRepo.get(profileId) ?: return@launch
            val level = FreezeLevel.fromCode(profile.freezeLevel)
            val appMap = _state.value.apps.associateBy { it.packageName }
            val targets = profileRepo.packagesOf(profile).filter { pkg ->
                val e = appMap[pkg]
                e == null || (!e.isBlocked && !e.isSystem)
            }
            if (targets.isEmpty()) {
                _state.value = _state.value.copy(message = "Profile '${profile.name}' has no freezable apps")
                return@launch
            }
            _state.value = _state.value.copy(busyProfileId = profileId, message = "Applying '${profile.name}'…")
            var ok = 0
            for (pkg in targets) {
                val userId = appMap[pkg]?.userId ?: 0
                val result = withContext(Dispatchers.IO) {
                    try { router.freeze(pkg, level, userId) }
                    catch (e: Exception) { com.sqappsfreezer.engine.FreezeResult(false, e.message ?: "error") }
                }
                if (result.success) ok++
                db.appDao().get(pkg)?.let { e ->
                    db.appDao().update(
                        e.copy(
                            // Only flip frozen state on success — a failed
                            // re-freeze must not mark a frozen app unfrozen.
                            isFrozen = if (result.success) true else e.isFrozen,
                            freezeLevel = if (result.success) level.code else e.freezeLevel,
                            lastFrozenTime = if (result.success) System.currentTimeMillis() else e.lastFrozenTime,
                            lastActionTime = System.currentTimeMillis(),
                            profileId = if (result.success) profileId else e.profileId
                        )
                    )
                }
                db.logDao().insert(
                    FreezeLog(
                        packageName = pkg, action = "FREEZE", level = level.code,
                        engine = "PROFILE", trigger = "PROFILE", success = result.success, message = result.message
                    )
                )
            }
            persistActiveProfile(profileId)
            Haptics.done(getApplication())
            ActionsNotifier.result(
                getApplication(), 2101, "Profile applied",
                "Froze $ok of ${targets.size} app(s) — '${profile.name}'"
            )
            _state.value = _state.value.copy(
                busyProfileId = null, activeProfileId = profileId,
                message = "Profile '${profile.name}': $ok/${targets.size} frozen"
            )
            refreshEngineStatus()
        }
    }

    /** Unfreeze every member of the profile. */
    fun thawProfile(profileId: Long) {
        viewModelScope.launch {
            val profile = profileRepo.get(profileId) ?: return@launch
            val appMap = _state.value.apps.associateBy { it.packageName }
            val targets = profileRepo.packagesOf(profile)
            if (targets.isEmpty()) return@launch
            _state.value = _state.value.copy(busyProfileId = profileId, message = "Thawing '${profile.name}'…")
            var ok = 0
            for (pkg in targets) {
                val userId = appMap[pkg]?.userId ?: 0
                val result = withContext(Dispatchers.IO) {
                    try { router.unfreeze(pkg, userId) }
                    catch (e: Exception) { com.sqappsfreezer.engine.FreezeResult(false, e.message ?: "error") }
                }
                if (result.success) ok++
                db.appDao().get(pkg)?.let { e ->
                    db.appDao().update(e.copy(isFrozen = !result.success, lastActionTime = System.currentTimeMillis()))
                }
                db.logDao().insert(
                    FreezeLog(
                        packageName = pkg, action = "UNFREEZE", level = profile.freezeLevel,
                        engine = "PROFILE", trigger = "PROFILE", success = result.success, message = result.message
                    )
                )
            }
            Haptics.done(getApplication())
            ActionsNotifier.result(
                getApplication(), 2102, "Profile thawed",
                "Unfroze $ok of ${targets.size} app(s) — '${profile.name}'"
            )
            _state.value = _state.value.copy(
                busyProfileId = null, message = "Profile '${profile.name}': $ok/${targets.size} thawed"
            )
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            // Cascade: remove schedules that use this profile (and cancel
            // their alarms) and clear AppEntry.profileId — otherwise orphan
            // schedules fire forever and apps keep a dangling profile ref.
            val orphanSchedules = db.scheduleDao().getByProfile(profileId)
            orphanSchedules.forEach { s ->
                try { com.sqappsfreezer.watchdog.ScheduleAlarmScheduler.cancel(getApplication(), s.id) } catch (e: Exception) { }
            }
            db.scheduleDao().deleteByProfile(profileId)
            db.appDao().clearProfileId(profileId)
            profileRepo.delete(profileId)
            val wasActive = _state.value.activeProfileId == profileId
            if (wasActive) persistActiveProfile(null)
            _state.value = _state.value.copy(
                activeProfileId = if (wasActive) null else _state.value.activeProfileId,
                message = "Profile deleted"
            )
        }
    }

    fun exportProfile(profileId: Long): String? {
        val profile = _state.value.profiles.firstOrNull { it.id == profileId } ?: return null
        return profileRepo.exportJson(profile)
    }

    fun importProfileJson(text: String) {
        viewModelScope.launch {
            val id = profileRepo.importJson(text)
            _state.value = _state.value.copy(
                message = if (id > 0) "Profile imported" else "Import failed: invalid JSON"
            )
        }
    }

    fun refreshEngineStatus() {
        viewModelScope.launch {
            val status = withContext(Dispatchers.IO) {
                try { router.statusText() } catch (e: Exception) { "OFFLINE — engine error" }
            }
            _state.value = _state.value.copy(engineStatus = status)
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            try {
            val pm = getApplication<Application>().packageManager
            val self = getApplication<Application>().packageName
            val installed = withContext(Dispatchers.IO) {
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
                    .filter { it.packageName != self }
                    .map { info ->
                        val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        val launcherIntent = android.content.Intent(android.content.Intent.ACTION_MAIN)
                            .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
                            .setPackage(info.packageName)
                        val hasLauncher = pm.queryIntentActivities(launcherIntent, 0).isNotEmpty()
                        // Protect core system apps, launcher, keyboard, Shizuku, self.
                        val blocked = Blocklist.isProtected(getApplication(), info.packageName) ||
                            (isSystem && !hasLauncher)
                        AppEntry(
                            packageName = info.packageName,
                            appName = pm.getApplicationLabel(info).toString(),
                            isFrozen = !info.enabled,
                            isBlocked = blocked,
                            isSystem = isSystem,
                            hasLauncher = hasLauncher
                        )
                    }
            }
            // IGNORE keeps existing freezeLevel / isException / frozen state on re-scan.
            db.appDao().insertIgnore(installed)
            // Prune rows whose apps were uninstalled so Freeze-All never
            // targets ghosts. Clone rows use synthetic keys (pkg@u999) that
            // never appear in the installed set — exclude them from pruning.
            // (Mutable-field refresh for existing rows is NOT done here;
            // insertIgnore keeps the stored row as-is.)
            val installedPkgs = installed.map { it.packageName }.toSet()
            // L4 Nuclear freezes by uninstalling for user 0 — the package is
            // legitimately absent from the installed list. Never prune those
            // rows or the app can never be unfrozen from here.
            val nuclearFrozen = try {
                db.appDao().allPackageNames().filter { pkg ->
                    db.appDao().get(pkg)?.let { it.isFrozen && it.freezeLevel == FreezeLevel.NUCLEAR.code } == true
                }.toSet()
            } catch (e: Exception) { emptySet<String>() }
            val stale = try {
                db.appDao().allPackageNames().filter { it !in installedPkgs && !it.contains('@') && it !in nuclearFrozen }
            } catch (e: Exception) { emptyList() }
            stale.forEach { db.appDao().delete(it) }
            // Prune old freeze logs so the DB does not grow without bound.
            try {
                val cutoff = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
                db.logDao().pruneOlderThan(cutoff)
            } catch (e: Exception) { }
            } catch (e: Exception) {
                // Never let a package-manager hiccup crash the app.
            }
        }
    }

    // ---- Bulk (Installed Apps) ----

    fun freezeAll(level: FreezeLevel) {
        Haptics.tick(getApplication())
        viewModelScope.launch {
            val targets = _state.value.apps.filter {
                !it.isSystem && !it.isBlocked && !it.isException && !it.isFrozen && !it.isClone
            }
            _state.value = _state.value.copy(message = "Freeze-all: ${targets.size} apps…")
            // Parallel with a 4-permit semaphore: 4 concurrent Shizuku shell calls.
            val sem = kotlinx.coroutines.sync.Semaphore(4)
            val results = kotlinx.coroutines.coroutineScope {
                targets.map { app ->
                    async {
                        sem.withPermit {
                            // One failing app must never cancel the whole batch.
                            runCatching {
                                val result = withContext(Dispatchers.IO) { router.freeze(app.effectivePackage(), level, app.userId) }
                            db.appDao().get(app.packageName)?.let { e ->
                                db.appDao().update(
                                    e.copy(
                                        isFrozen = if (result.success) true else e.isFrozen,
                                        freezeLevel = if (result.success) level.code else e.freezeLevel,
                                        lastFrozenTime = if (result.success) System.currentTimeMillis() else e.lastFrozenTime,
                                        lastActionTime = System.currentTimeMillis()
                                    )
                                )
                            }
                            db.logDao().insert(
                                FreezeLog(
                                    packageName = app.packageName,
                                    action = "FREEZE",
                                    level = level.code,
                                    engine = "ROUTER",
                                    trigger = "BULK",
                                    success = result.success,
                                    message = result.message
                                )
                            )
                                result.success
                            }.getOrDefault(false)
                        }
                    }
                }.awaitAll()
            }
            val ok = results.count { it }
            Haptics.done(getApplication())
            ActionsNotifier.result(
                getApplication(), ActionsNotifier.ID_FREEZE_ALL,
                "Freeze All complete",
                "Froze $ok of ${targets.size} app(s)."
            )
            _state.value = _state.value.copy(message = "Freeze-all done ($ok/${targets.size} apps)")
            refreshEngineStatus()
        }
    }

    fun unfreezeAll() {
        Haptics.tick(getApplication())
        viewModelScope.launch {
            val targets = _state.value.apps.filter { it.isFrozen }
            _state.value = _state.value.copy(message = "Unfreeze-all: ${targets.size} apps…")
            // Parallel with a 4-permit semaphore: 4 concurrent Shizuku shell calls.
            val sem = kotlinx.coroutines.sync.Semaphore(4)
            val results = kotlinx.coroutines.coroutineScope {
                targets.map { app ->
                    async {
                        sem.withPermit {
                            // One failing app must never cancel the whole batch.
                            runCatching {
                                val result = withContext(Dispatchers.IO) { router.unfreeze(app.effectivePackage(), app.userId) }
                            db.appDao().get(app.packageName)?.let { e ->
                                db.appDao().update(e.copy(isFrozen = !result.success, lastActionTime = System.currentTimeMillis()))
                            }
                            db.logDao().insert(
                                FreezeLog(
                                    packageName = app.packageName,
                                    action = "UNFREEZE",
                                    level = app.freezeLevel,
                                    engine = "ROUTER",
                                    trigger = "BULK",
                                    success = result.success,
                                    message = result.message
                                )
                            )
                                result.success
                            }.getOrDefault(false)
                        }
                    }
                }.awaitAll()
            }
            val ok = results.count { it }
            Haptics.done(getApplication())
            ActionsNotifier.result(
                getApplication(), ActionsNotifier.ID_UNFREEZE_ALL,
                "Unfreeze All complete",
                "Unfroze $ok of ${targets.size} app(s)."
            )
            _state.value = _state.value.copy(message = "Unfreeze-all done ($ok/${targets.size} apps)")
        }
    }

    fun toggleException(pkg: String) {
        viewModelScope.launch {
            db.appDao().get(pkg)?.let { e ->
                db.appDao().update(e.copy(isException = !e.isException))
                _state.value = _state.value.copy(
                    message = if (!e.isException) "${e.appName} added to exceptions" else "${e.appName} removed from exceptions"
                )
            }
        }
    }

    // ---- Clones / dual apps (Shizuku) ----

    fun scanClones() {
        viewModelScope.launch {
            _state.value = _state.value.copy(message = "Scanning clones…")
            val shizukuLive = withContext(Dispatchers.IO) {
                try { com.sqappsfreezer.engine.ShizukuEngine(getApplication()).isAvailable() } catch (e: Exception) { false }
            }
            val found = if (shizukuLive) withContext(Dispatchers.IO) {
                try { com.sqappsfreezer.engine.CloneScanner.detect(getApplication()) } catch (e: Exception) { emptyList() }
            } else emptyList()
            val pm = getApplication<Application>().packageManager
            val scanned = mutableSetOf<String>()
            for (c in found) {
                val key = "${c.pkg}@u${c.userId}"
                scanned.add(key)
                val label = try { pm.getApplicationLabel(pm.getApplicationInfo(c.pkg, 0)).toString() } catch (e: Exception) { c.pkg }
                val existing = db.appDao().get(key)
                val row = if (existing != null) {
                    // Keep user state (isFrozen/freezeLevel/isException); refresh display fields.
                    existing.copy(
                        appName = "$label (${c.userName})",
                        realPackage = c.pkg,
                        userId = c.userId,
                        isClone = true,
                        hasLauncher = true
                    )
                } else {
                    AppEntry(
                        packageName = key,
                        appName = "$label (${c.userName})",
                        realPackage = c.pkg,
                        userId = c.userId,
                        isClone = true,
                        hasLauncher = true,
                        isFrozen = c.frozen,
                        freezeLevel = FreezeLevel.HARD_FREEZE.code
                    )
                }
                db.appDao().upsert(row)
            }
            // Prune clone rows that no longer exist on the device.
            // Only prune when Shizuku was live — an offline scan must never
            // wipe persisted clone rows (incl. their frozen state).
            // NUCLEAR-frozen clones are kept: they are uninstalled-for-user,
            // so a normal package listing cannot see them.
            if (shizukuLive) {
                db.appDao().cloneRows()
                    .filter { it.packageName !in scanned && it.freezeLevel != FreezeLevel.NUCLEAR.code }
                    .forEach { db.appDao().delete(it.packageName) }
            }
            // cloneApps refreshes reactively via observeClones collector.
            _state.value = _state.value.copy(
                message = when {
                    found.isNotEmpty() -> "Found ${found.size} clone(s)"
                    !shizukuLive -> "No clones found — Shizuku is OFFLINE (start Shizuku, then scan again)"
                    else -> "No clones found — this device has no dual apps / second user"
                }
            )
        }
    }

    // ---- RAM detail (per-app PSS) ----

    fun refreshRamDetail() {
        // Single-flight: cancel any in-flight scan so slow dumpsys calls
        // cannot pile up and write results out of order.
        ramDetailJob?.cancel()
        val app = getApplication<Application>()
        ramDetailJob = viewModelScope.launch {
            val res: List<com.sqappsfreezer.ui.RamAppEntry> = withContext(Dispatchers.IO) {
                try {
                    val pm = app.packageManager
                    fun labelOf(pkg: String): String = try {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    } catch (e: Exception) { pkg }

                    val rows = ArrayList<com.sqappsfreezer.ui.RamAppEntry>()

                    // Primary: Shizuku `dumpsys meminfo` (sees ALL running processes).
                    val engine = com.sqappsfreezer.engine.ShizukuEngine(app)
                    if (engine.isAvailable()) {
                        val out = engine.shell("dumpsys meminfo")
                        var inSection = false
                        val rx = Regex("^\\s*([\\d,]+)\\s*[kK][bB]?\\s*:\\s*(\\S+)")
                        out.lineSequence().forEach { line ->
                            if (line.contains("Total PSS by process", ignoreCase = true)) { inSection = true; return@forEach }
                            if (inSection) {
                                if (line.isBlank() || !line.contains(":")) { inSection = false; return@forEach }
                                val m = rx.find(line) ?: return@forEach
                                val kb = m.groupValues[1].replace(",", "").toLongOrNull() ?: return@forEach
                                val raw = m.groupValues[2]
                                val pkg = raw.substringBefore(":")
                                rows.add(com.sqappsfreezer.ui.RamAppEntry(pkg, labelOf(pkg), kb))
                            }
                        }
                    }

                    // Fallback (own processes only) if dumpsys gave nothing.
                    if (rows.isEmpty()) {
                        val am = app.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                        val procs = am.runningAppProcesses ?: emptyList()
                        val mem = am.getProcessMemoryInfo(procs.map { it.pid }.toIntArray())
                        procs.forEachIndexed { i, p ->
                            val mi = mem.getOrNull(i) ?: return@forEachIndexed
                            val pkg = p.processName.substringBefore(":")
                            rows.add(com.sqappsfreezer.ui.RamAppEntry(pkg, labelOf(pkg), mi.totalPss.toLong()))
                        }
                    }

                    rows.groupBy { it.packageName }
                        .map { (_, v) -> v.first().copy(pssKb = v.sumOf { it.pssKb }) }
                        .sortedByDescending { it.pssKb }
                } catch (e: Exception) {
                    emptyList()
                }
            }
            _state.value = _state.value.copy(ramApps = res, ramAppsTotalKb = res.sumOf { it.pssKb })
        }
    }

    // ---- Live RAM monitor (1Hz, only while Monitor tab is visible) ----

    private var ramJob: kotlinx.coroutines.Job? = null

    fun startRamMonitor() {
        if (ramJob?.isActive == true) return
        ramJob = viewModelScope.launch {
            while (isActive) {
                val s = withContext(Dispatchers.IO) { readRam(getApplication()) }
                _state.value = _state.value.let { st ->
                    val hist = (st.ram.history + s.percent).takeLast(60)
                    st.copy(ram = s.copy(history = hist))
                }
                kotlinx.coroutines.delay(1000)
            }
        }
    }

    fun stopRamMonitor() {
        ramJob?.cancel()
        ramJob = null
    }

    private fun readRam(context: Application): RamStats {
        val am = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val mi = android.app.ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        var cached = 0L
        var swapTotal = 0L
        var swapUsed = 0L
        try {
            java.io.File("/proc/meminfo").forEachLine { line ->
                val parts = line.split(":", limit = 2)
                if (parts.size == 2) {
                    val key = parts[0].trim()
                    val kb = parts[1].trim().split(Regex("\\s+")).firstOrNull()?.toLongOrNull() ?: 0L
                    val b = kb * 1024L
                    when (key) {
                        "Cached" -> cached += b
                        "SReclaimable" -> cached += b
                        "Shmem" -> cached -= b
                        "SwapTotal" -> swapTotal = b
                        "SwapFree" -> swapUsed = b
                    }
                }
            }
            if (swapTotal > 0) swapUsed = (swapTotal - swapUsed).coerceAtLeast(0)
        } catch (e: Exception) {
            // /proc/meminfo unavailable on some OEMs -> ActivityManager only.
        }
        val total = mi.totalMem
        val avail = mi.availMem
        val used = (total - avail).coerceAtLeast(0)
        val percent = if (total > 0) used.toFloat() / total * 100f else 0f
        val free = (total - used - cached).coerceAtLeast(0)
        return RamStats(
            totalB = total, availB = avail, usedB = used, cachedB = cached.coerceAtLeast(0),
            freeB = free, swapTotalB = swapTotal, swapUsedB = swapUsed,
            percent = percent, lowMemory = mi.lowMemory
        )
    }

    fun freeze(pkg: String, level: FreezeLevel, userId: Int = 0) {
        viewModelScope.launch {
            // Clone rows are keyed "pkg@uN" in the DB; user-0 rows use the bare package.
            val rowKey = if (userId != 0) "${pkg}@u${userId}" else pkg
            _state.value = _state.value.copy(busyPackage = rowKey, message = null)
            val result = withContext(Dispatchers.IO) { router.freeze(pkg, level, userId) }
            val entry = db.appDao().get(rowKey)
            if (entry != null) {
                db.appDao().update(
                    entry.copy(
                        isFrozen = if (result.success) true else entry.isFrozen,
                        freezeLevel = if (result.success) level.code else entry.freezeLevel,
                        lastFrozenTime = if (result.success) System.currentTimeMillis() else entry.lastFrozenTime,
                        lastActionTime = System.currentTimeMillis()
                    )
                )
            }
            db.logDao().insert(
                FreezeLog(
                    packageName = pkg,
                    action = "FREEZE",
                    level = level.code,
                    engine = "ROUTER",
                    trigger = "MANUAL",
                    success = result.success,
                    message = result.message
                )
            )
            _state.value = _state.value.copy(
                busyPackage = null,
                message = result.message.ifBlank { if (result.success) "Frozen" else "Freeze failed" }
            )
            refreshEngineStatus()
        }
    }

    fun unfreeze(pkg: String, userId: Int = 0) {
        viewModelScope.launch {
            // Clone rows are keyed "pkg@uN" in the DB; user-0 rows use the bare package.
            val rowKey = if (userId != 0) "${pkg}@u${userId}" else pkg
            _state.value = _state.value.copy(busyPackage = rowKey, message = null)
            val result = withContext(Dispatchers.IO) { router.unfreeze(pkg, userId) }
            val entry = db.appDao().get(rowKey)
            if (entry != null) {
                db.appDao().update(
                    entry.copy(
                        isFrozen = !result.success,
                        lastActionTime = System.currentTimeMillis()
                    )
                )
            }
            db.logDao().insert(
                FreezeLog(
                    packageName = pkg,
                    action = "UNFREEZE",
                    level = entry?.freezeLevel ?: FreezeLevel.HARD_FREEZE.code,
                    engine = "ROUTER",
                    trigger = "MANUAL",
                    success = result.success,
                    message = result.message
                )
            )
            _state.value = _state.value.copy(
                busyPackage = null,
                message = result.message.ifBlank { if (result.success) "Unfrozen" else "Unfreeze failed" }
            )
        }
    }

    fun panicUnfreezeAll() {
        viewModelScope.launch {
            val frozen = _state.value.apps.filter { it.isFrozen }
            if (frozen.isEmpty()) {
                _state.value = _state.value.copy(message = "Nothing is frozen")
                return@launch
            }
            _state.value = _state.value.copy(message = "Panic: unfreezing ${frozen.size} apps…")
            var ok = 0
            for (app in frozen) {
                val result = withContext(Dispatchers.IO) {
                    try { router.unfreeze(app.effectivePackage(), app.userId) }
                    catch (e: Exception) { com.sqappsfreezer.engine.FreezeResult(false, e.message ?: "error") }
                }
                if (result.success) ok++
                db.appDao().get(app.packageName)?.let { e ->
                    db.appDao().update(e.copy(isFrozen = !result.success, lastActionTime = System.currentTimeMillis()))
                }
                db.logDao().insert(
                    FreezeLog(
                        packageName = app.packageName, action = "UNFREEZE", level = app.freezeLevel,
                        engine = "ROUTER", trigger = "PANIC", success = result.success, message = result.message
                    )
                )
            }
            Haptics.done(getApplication())
            ActionsNotifier.result(
                getApplication(), 2103, "Panic unfreeze",
                "Unfroze $ok of ${frozen.size} app(s)"
            )
            _state.value = _state.value.copy(message = "Panic unfreeze done ($ok/${frozen.size})")
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
