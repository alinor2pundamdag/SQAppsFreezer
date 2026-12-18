package com.sqappsfreezer.watchdog

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.sqappsfreezer.data.FreezeLevel
import com.sqappsfreezer.data.FreezeLog
import com.sqappsfreezer.data.SQDatabase
import com.sqappsfreezer.data.effectivePackage
import com.sqappsfreezer.engine.EngineRouter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Phase 6: Quick Settings tiles.
 * - PanicTile: one-tap unfreeze-all (lifesaver).
 * - GamingTile: applies the "Gaming" profile (or freezes all non-essential).
 */
class PanicTile : TileService() {
    override fun onClick() {
        super.onClick()
        val tile = qsTile ?: return
        tile.state = Tile.STATE_ACTIVE
        tile.updateTile()
        CoroutineScope(Dispatchers.IO).launch {
            val db = SQDatabase.get(this@PanicTile)
            val router = EngineRouter(this@PanicTile)
            db.appDao().observeFrozen().first().forEach { app ->
                val result = router.unfreeze(app.effectivePackage(), app.userId)
                db.appDao().upsert(app.copy(isFrozen = !result.success, lastActionTime = System.currentTimeMillis()))
                db.logDao().insert(
                    FreezeLog(
                        packageName = app.packageName,
                        action = "UNFREEZE",
                        level = app.freezeLevel,
                        engine = "QS_TILE",
                        trigger = "PANIC",
                        success = result.success,
                        message = result.message
                    )
                )
            }
        }
    }

    companion object {
        fun requestAdd(context: Context) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                val statusBar = context.getSystemService(android.app.StatusBarManager::class.java)
                statusBar?.requestAddTileService(
                    ComponentName(context, PanicTile::class.java),
                    "Panic Unfreeze",
                    Icon.createWithResource(context, android.R.drawable.ic_lock_lock),
                    context.mainExecutor,
                    java.util.function.Consumer { /* result ignored */ }
                )
            }
        }
    }
}

class GamingTile : TileService() {
    companion object {
        fun requestAdd(context: Context) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                val statusBar = context.getSystemService(android.app.StatusBarManager::class.java)
                statusBar?.requestAddTileService(
                    ComponentName(context, GamingTile::class.java),
                    "Freeze Gaming Profile",
                    Icon.createWithResource(context, android.R.drawable.ic_lock_lock),
                    context.mainExecutor,
                    java.util.function.Consumer { /* result ignored */ }
                )
            }
        }
    }
    override fun onClick() {
        super.onClick()
        val tile = qsTile ?: return
        tile.state = Tile.STATE_ACTIVE
        tile.updateTile()
        CoroutineScope(Dispatchers.IO).launch {
            val db = SQDatabase.get(this@GamingTile)
            val router = EngineRouter(this@GamingTile)
            // SAFETY: only apply a profile explicitly named "Gaming". No dangerous "freeze all" fallback.
            val gamingProfile = db.profileDao().observeAll().first()
                .firstOrNull { it.name.equals("Gaming", ignoreCase = true) }
            val gamingPackages: List<String> = gamingProfile
                ?.let { com.sqappsfreezer.data.ProfileRepository.parsePackages(it.packageNamesJson) }
                ?: emptyList()
            val gamingLevel = gamingProfile?.let { FreezeLevel.fromCode(it.freezeLevel) } ?: FreezeLevel.HARD_FREEZE
            val toFreeze = gamingPackages
            toFreeze.forEach { pkg ->
                val result = router.freeze(pkg, gamingLevel)
                val entry = db.appDao().get(pkg)
                if (entry != null) {
                    db.appDao().upsert(entry.copy(
                        isFrozen = if (result.success) true else entry.isFrozen,
                        freezeLevel = if (result.success) gamingLevel.code else entry.freezeLevel,
                        profileId = if (result.success) gamingProfile?.id ?: entry.profileId else entry.profileId,
                        lastActionTime = System.currentTimeMillis()
                    ))
                }
                db.logDao().insert(
                    FreezeLog(
                        packageName = pkg,
                        action = "FREEZE",
                        level = gamingLevel.code,
                        engine = "QS_TILE",
                        trigger = "SCHEDULE",
                        success = result.success,
                        message = result.message
                    )
                )
            }
        }
    }
}
