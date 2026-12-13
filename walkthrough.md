# Security Summary

**Reviewed Files**: 28
**Issues Resolved**: 14

### Issues Resolved
| Area | File | Line | What Was Happening | Impact | Status | How It Was Fixed |
|---|---|---|---|---|---|---|
| In-App Update Signature Verification | `app/src/main/java/com/example/data/update/AppUpdateChecker.kt` | 404 | Update archive checks only compared a 4-byte prefix and treated empty or unreadable archive signatures as compatible. | High | Fixed | Enforced fail-closed verification against full 32-byte SHA-256 signing certificate digests and deleted unsigned or mismatched APKs immediately. |
| Release Redirect & Repository URL Validation | `app/src/main/java/com/example/data/update/AppUpdateChecker.kt` | 206 | Redirect tag parsing lacked character and traversal checks, repository URL checks used raw string prefixes, and download streams had no size cap or strict TLS profile. | High | Fixed | Added strict release tag validation, `HttpUrl` pinning to `https://github.com/abodos1-cpu/HAVAL3` without userinfo or `..`, a 150 MB download limit, and `ConnectionSpec.MODERN_TLS`. |
| Package Installer Broadcast Isolation | `app/src/main/java/com/example/data/update/ApkInstallStatusReceiver.kt` | 24 | The install-status receiver forwarded incoming broadcast extras without checking the intent action. | High | Fixed | Required `intent.action` to match `<packageName>.ACTION_APK_INSTALL_STATUS` before emitting events onto the status bus. |
| Package Installer Intent & File Export Safety | `app/src/main/java/com/example/data/update/AppUpdateInstaller.kt` & `app/src/main/java/com/example/ui/CockpitViewModel.kt` | 182 & 1585 | Confirmation prompt intents were launched without checking destination packages, callback intents lacked explicit package targeting, export names were unsanitized, and failed MediaStore inserts left pending entries. | High | Fixed | Targeted callbacks with `setPackage`, verified confirmation prompts resolve to a system installer with no `file://` URI and stripped write grants, sanitized APK filenames, and deleted orphaned pending rows on failure. |
| WebView Confinement & Bridge Hygiene | `app/src/main/java/com/example/ui/components/GoogleLiveWebMap.kt` | 124 | Map WebView allowed file/content access and mixed HTTP/HTTPS content, granted unchecked geolocation prompts, allowed unrestricted top-level navigation, and forwarded unvalidated coordinates to JS. | High | Fixed | Disabled file, content, and mixed-content access; confined geolocation prompts and navigation to `https://localhost`; validated finite GPS inputs; and stopped/detached the JS bridge before `destroy()`. |
| Device & Cloud Backup Exposure | `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/data_extraction_rules.xml` | 12 | Application enabled backups without excluding internal preferences and database files containing vehicle settings, maintenance history, and OBD endpoints. | Medium | Fixed | Set `android:allowBackup="false"` in the manifest and excluded `sharedpref`, `database`, `file`, and `root` domains across both backup XML policies. |
| Dynamic Bluetooth Broadcast Receivers | `app/src/main/java/com/example/data/telemetry/SystemConnectivityMonitor.kt` & `app/src/main/java/com/example/data/telemetry/Obd2Manager.kt` | 91 & 698 | Dynamic receivers on Android 13+ registered with `RECEIVER_EXPORTED`, allowing third-party apps to spoof Bluetooth state broadcasts. | Medium | Fixed | Switched dynamic receiver registrations to `Context.RECEIVER_NOT_EXPORTED` on Android 13+. |
| Audio Stream & Local URI Validation | `app/src/main/java/com/example/data/audio/CarAudioEngine.kt` | 27 | Stream URLs and user-picked local URIs were passed to `MediaPlayer` without scheme checks, and player access raced across threads during release. | Medium | Fixed | Restricted live streams to whitespace-free `https://` URLs and local tracks to `content://` or `android.resource://`, added atomic release guards with `@Volatile`, and validated finite volume values. |
| OBD-II Host Validation & BLE Buffer Bounds | `app/src/main/java/com/example/data/telemetry/Obd2Manager.kt` | 115 | Unvalidated Wi-Fi adapter hosts could trigger malformed socket targets, and BLE incoming chunks appended without a cap. | Medium | Fixed | Enforced strict hostname/IP validation (`isValidObdWifiHost`) and port clamping (`1..65535`), capped the BLE buffer at 4096 characters, and cleaned up scan/deferred state on close. |
| Non-Finite Preference & String Bounds | `app/src/main/java/com/example/data/preferences/CockpitPreferences.kt` | 28 | Kotlin `coerceIn` preserves `NaN`, allowing non-finite numbers and unbounded strings to persist across restarts in DataStore. | Medium | Fixed | Added `isFinite()` sanitization before all float/double clamps and reads/writes, validated OBD host/port preferences, and bounded editable strings. |
| Telemetry Network TLS & Cache Locking | `app/src/main/java/com/example/data/weather/WeatherService.kt` & `app/src/main/java/com/example/data/telemetry/RoadSpeedService.kt` | 16 & 28 | Weather and road-limit HTTP clients lacked strict TLS profiles, finite coordinate guards, and synchronization around shared tile caches. | Medium | Fixed | Enforced `ConnectionSpec.MODERN_TLS`, checked finite lat/lon bounds, synchronized tile/Nominatim caches under a lock, and re-threw `CancellationException`. |
| Background Service ANR & Meter Races | `app/src/main/java/com/example/data/telemetry/TripTrackerService.kt` | 73 | `onTaskRemoved` and `onDestroy` blocked the main thread with `runBlocking` during DataStore flush while distance/time fields updated without synchronization. | Medium | Fixed | Moved lifecycle flushes to non-blocking background IO jobs, guarded accumulators under `meterLock`, and rejected non-finite distance deltas. |
| Database ID Collisions & Input Bounds | `app/src/main/java/com/example/data/local/AppDatabase.kt` | 145 | Custom maintenance item IDs used timestamp alone and lacked blank-title, string-length, or non-finite odometer checks. | Low | Fixed | Combined timestamps with UUID suffixes, rejected blank titles, enforced length caps and minimum intervals, and checked finite non-negative odometer inputs. |
| UI Thread IPC, Audio Alarm Locking & Division Guard | `app/src/main/java/com/example/ui/CockpitViewModel.kt` & `app/src/main/java/com/example/ui/components/CockpitLayoutEditor.kt` | 388, 694 & 214 | `ToneGenerator` was shared across threads while swallowing cancellation, maintenance intervals lacked a positive divisor floor, and default-launcher queries ran synchronously in Compose. | Low | Fixed | Synchronized `ToneGenerator` under `toneLock`, propagated `CancellationException`, clamped interval divisors (`coerceAtLeast(1)`), formatted numbers with `Locale.US`, and moved launcher checks to `Dispatchers.IO`. |

### Safeguards Verified
| Area | File | How It's Protected |
|---|---|---|
| Phone & Messaging Intents | `app/src/main/java/com/example/data/phone/HeadUnitCallBridge.kt` | Sanitizes dialable characters and WhatsApp digits cleanly and invokes standard `ACTION_DIAL` prompts rather than silent privileged call execution. |
| FileProvider Exposure | `app/src/main/res/xml/file_provider_paths.xml` | Restricts content sharing exclusively to the internal `updates/` subdirectory without exposing arbitrary internal files or external storage. |
| Build Secrets Hygiene | `app/build.gradle.kts`, `.env.example` | Relies on the Gradle Secrets plugin and environment configuration with no private API tokens or signing passwords stored in application code. |
| Web Map Referrer Privacy | `app/src/main/java/com/example/ui/components/GoogleLiveWebMap.kt` | Injects `no-referrer` meta policy and restricts tile loading to standard HTTPS endpoints. |

---

## PoC Verification

### 1. Unsigned or Mismatched OTA Update Archive & Spoofed GitHub Redirect Tag

#### Summary
| Field | Value |
|---|---|
| Issue Type | Missing Cryptographic Signature Enforcement & Unchecked Redirect Tag |
| Impact | High |
| Affected File | `app/src/main/java/com/example/data/update/AppUpdateChecker.kt:206, 404` |
| Test Scenario | An archive with empty/mismatched signing certificates or a redirect header pointing to `https://github.com/abodos1-cpu/HAVAL3/releases/tag/../../evil` or an external URL `https://user:pass@github.com/abodos1-cpu/HAVAL3/releases/latest` |

#### How It Was Fixed
`AppUpdateChecker` now validates redirect tags against `VALID_RELEASE_TAG_REGEX` without `..`, pins URLs via `HttpUrl` parsing to `https://github.com/abodos1-cpu/HAVAL3` with no credentials, enforces a 150 MB APK size limit, and performs fail-closed comparisons on full 32-byte SHA-256 certificate digests.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Redirect header or release asset URL enters `parseLatestTagFromRedirectUrl` / `sanitizeRepoUrl` | Input enters updater validator |
| 2 | Reaches guards at `AppUpdateChecker.kt:215-218` and `AppUpdateChecker.kt:517-535` | `..`, userinfo, and foreign repo paths return `null` |
| 3 | Downloaded archive enters `verifyApkArchive` (`AppUpdateChecker.kt:404-414`); empty or mismatched full SHA-256 digests fail `isArchiveSignatureCompatible` | Unsigned file is deleted; mismatched APK is blocked from automatic session install |

#### Conclusion
**Fix Verified** - Neither spoofed GitHub repository URLs/tags nor unsigned or differently signed APK archives can bypass verification or silently replace the installed application.

---

### 2. WebView Local File Access & Cross-Origin Navigation Escape

#### Summary
| Field | Value |
|---|---|
| Issue Type | Permissive WebView Settings & Unconfined Navigation |
| Impact | High |
| Affected File | `app/src/main/java/com/example/ui/components/GoogleLiveWebMap.kt:124` |
| Test Scenario | A page or redirect attempting top-level navigation to `file:///etc/passwd`, `javascript:alert(1)`, or `https://evil.example`, or requesting geolocation permission from `https://evil.com` |

#### How It Was Fixed
Disabled `allowFileAccess`, `allowContentAccess`, file/universal file URL access, and `MIXED_CONTENT_NEVER_ALLOW`, and added `isAllowedWebMapOrigin` and `isAllowedWebMapNavigation` to confine geolocation grants and top-level WebView navigation strictly to `https://localhost`.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Top-level navigation or geolocation prompt reaches `WebViewClient` / `WebChromeClient` | Request enters WebView handlers |
| 2 | `shouldOverrideUrlLoading` (`isAllowedWebMapNavigation`) and `onGeolocationPermissionsShowPrompt` (`isAllowedWebMapOrigin`) evaluate the scheme, host, port, and userinfo (`GoogleLiveWebMap.kt:29-44`) | Anything other than `https://localhost` is denied or blocked |
| 3 | WebSettings enforce `allowFileAccess = false` and `MIXED_CONTENT_NEVER_ALLOW` (`GoogleLiveWebMap.kt:124-131`) | **Handled Safely** |

#### Conclusion
**Fix Verified** - Untrusted origins, mixed HTTP resources, and `file://` / `javascript:` top-level navigations are blocked before rendering or accessing location APIs.

---

### 3. Spoofed Install-Status Broadcast & `file://` Confirmation Prompt Intent

#### Summary
| Field | Value |
|---|---|
| Issue Type | Unverified Broadcast Action & Unchecked Installer Prompt Intent |
| Impact | High |
| Affected File | `app/src/main/java/com/example/data/update/ApkInstallStatusReceiver.kt:24` & `app/src/main/java/com/example/data/update/AppUpdateInstaller.kt:182` |
| Test Scenario | A spoofed broadcast with action `com.evil.SPOOFED_ACTION`, or a `STATUS_PENDING_USER_ACTION` payload carrying a `file:///sdcard/Download/fake.apk` prompt `Intent` |

#### How It Was Fixed
`ApkInstallStatusReceiver` enforces the package-scoped action before emitting to `ApkInstallStatusBus`, and `CockpitViewModel.onPackageInstallerStatusBroadcast` verifies prompt intents via `AppUpdateInstaller.isSafePackageInstallerPromptIntent` while stripping write URI grants.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Spoofed intent enters `ApkInstallStatusReceiver.onReceive` (`ApkInstallStatusReceiver.kt:23`) | Action compared against `<packageName>.ACTION_APK_INSTALL_STATUS` at line 24–25; rejected immediately |
| 2 | Valid-action `STATUS_PENDING_USER_ACTION` enters `CockpitViewModel.onPackageInstallerStatusBroadcast` (`CockpitViewModel.kt:1590`) | `isSafePackageInstallerPromptIntent` (`AppUpdateInstaller.kt:182-202`) checks for `file://` scheme and verifies target activity belongs to a system package installer |
| 3 | Unsafe prompt is rejected and falls back cleanly to internal `FileProvider` install URI (`CockpitViewModel.kt:1627`) | **Handled Safely** |

#### Conclusion
**Fix Verified** - Untrusted broadcasts cannot enter the installer status stream, and confirmation prompts cannot redirect users to arbitrary non-system activities or `file://` APKs.

---

### 4. Corrupt Non-Finite Preference Scales & Malformed OBD-II Wi-Fi Host Input

#### Summary
| Field | Value |
|---|---|
| Issue Type | Input Validation Bypass (`NaN`/`Infinity` Clamping & Host Format Validation) |
| Impact | Medium |
| Affected File | `app/src/main/java/com/example/data/preferences/CockpitPreferences.kt:28` & `app/src/main/java/com/example/data/telemetry/Obd2Manager.kt:115` |
| Test Scenario | Writing `Float.NaN` / `Float.POSITIVE_INFINITY` into UI scale/offset setters or setting OBD Wi-Fi host to `"192.168.0.10; rm -rf /"` or `"user@192.168.0.1"` |

#### How It Was Fixed
Wrapped every floating-point and double preference helper with `finiteFloat` / `finiteDouble` checks prior to `.coerceIn(...)` and guarded OBD Wi-Fi connections and preference persistence with `isValidObdWifiHost` plus port clamping (`1..65535`).

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Non-finite float arrives at `clampMiddleWidgetScale` / `resolveHudGlassColor` or malformed host arrives at `setObdWifiEndpoint` / `WifiTcpObdTransport.open` | Value enters validator |
| 2 | `finiteFloat` replaces `NaN`/`Infinity` with safe finite default before clamping (`CockpitPreferences.kt:28-32, 285-300`); `isValidObdWifiHost` rejects `;`, `@`, whitespace, and `..` (`Obd2Manager.kt:115-121`) | Malformed values normalized or rejected |
| 3 | Downstream layout rendering and TCP socket target receive only finite values and valid hostnames/IPs | **Handled Safely** |

#### Conclusion
**Fix Verified** - `NaN`/`Infinity` propagation and malformed OBD Wi-Fi endpoint strings are blocked at both the UI preference boundary and telemetry transport layer.
