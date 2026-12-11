# SQAppsFreezer — Phase 2 Verification + Phase 3 Test Guide

APK: `Download/SQAppsFreezer-v1.0.0.apk` (v1.0.0, 19MB, permanent key)

## Phase 2 Verification (totoong freeze test)

### Setup
1. Install **Shizuku** (Play Store) → buksan → i-activate via Wireless debugging
2. Buksan **SQAppsFreezer** → Dashboard → dapat `LIVE — Shizuku connected`
   - Kung `DEGRADED — permission needed`: tap ang Shizuku permission prompt sa Shizuku app
   - Kung `OFFLINE`: i-activate ulit ang Shizuku (per reboot kailangan)

### Freeze test (L3 — default)
1. Pumili ng **hindi-critical** na app (hal. isang laro na hindi mo ginagamit)
2. Apps tab → piliin ang app → level **L3 Hard Freeze** → **Freeze**
3. **Dapat mangyari:**
   - Monitor tab: `FREEZE ... OK`
   - App List: badge `❄ FROZEN`
   - Launcher: mawawala o magiging grey ang icon, hindi ma-launch
   - Settings > Apps > [app]: nakalagay **Disabled**
4. **Reboot test:** i-reboot ang phone → pagbalik, frozen pa rin = totoong durable freeze ✅
   - Pag bumalik ang app: Accessibility fallback lang ang ginamit (hindi Shizuku L3)

### L4 Nuclear test (optional, ingat)
1. Apps tab → level **L4 Nuclear** → Freeze → tap ulit para i-confirm
2. Dapat mawala ang app sa drawer
3. Thaw para ibalik (`pm install-existing`)

### Panic test
1. Dashboard → **PANIC — Unfreeze All**
2. Dapat ma-thaw lahat ng frozen apps

## Phase 3 (Profiles) — status
- **Hindi pa kasama sa v1.0.0 APK.** Ang Profiles UI/CRUD/bulk ops ay Phase 3 code na gagawin pagkatapos ng Phase 2 verification.
- Pag pasado ang Phase 2 test mo, sabihin mo lang "Phase 3 na" at itutuloy ko ang code + rebuild.

## Troubleshooting
- Freeze FAIL sa Monitor: i-check kung LIVE ang Shizuku; i-activate ulit
- App nag-launch pa rin after L3: hindi Shizuku ang engine — i-check ang Dashboard pill
- Nawala ang launcher/keyboard: PANIC Unfreeze agad, huwag i-freeze ang system apps (naka-blocklist na sa app)
