# FlowMeter | Smart Water Flow Meter

FlowMeter is a student project at **BMS Institute of Technology and Management (BMSIT), Bengaluru**. The team built a gravity-fed prototype to study how accurately a pulse-based water meter measures a short pour as the flow rate changes.

## Project team

| Student | Institution |
| --- | --- |
| Arnav Paniya | BMSIT&M |
| Chinmay Ravindra Gowda | BMSIT&M |
| Niharika M | BMSIT&M |

### Under the guidance of

- **Dr. Vijayalakshmi G V** — Professor, [Electronics and Communication Engineering, BMSIT&M](https://bmsit.ac.in/dep-ece.php)
- **[Dr. Alex Noel Joseph Raj](https://www.linkedin.com/in/alex-noel-joseph-raj-25b35b13/)** — Senior Engineer, Cyber AI Hub, Momentum One Zero (formerly ECIT), Queen’s University Belfast, Northern Ireland, United Kingdom

## Research question

When the valve opening changes, does the meter still report the same volume for a measured **1,000 mL** pour? The team compares three observations for each trial.

1. The volume collected at the outlet, measured with a graduated container.
2. The pulse count recorded locally by the ESP32.
3. The volume and flow rate displayed on the Android phone.

These observations help distinguish a missing sensor signal from a delayed network update. The [one-litre test guide](DEMO.md) covers setup, data collection and troubleshooting. Use the [trial record](docs/TRIAL_RECORD.md) to compare repeated pours.

## Prototype

```text
Water path    Inverted reservoir → vertical pipe → valve → flow sensor → outlet
Signal path   Flow sensor → ESP32 GPIO 27 → Wi-Fi → Supabase → Android app
                                └→ USB Serial Monitor
```

The reservoir supplies water by gravity. The valve controls the discharge rate. As the reservoir drains, the available pressure changes, so each trial records the actual discharge time as well as the valve position.

| Component | Role |
| --- | --- |
| Pulse-output flow sensor | Generates electrical transitions as water moves through the meter. The firmware assumes a YF-S201. Confirm the installed model before calibration. |
| ESP32 | Counts rising edges for volume and reports falling edges and pin state for diagnostics. Firmware 1.2.0 samples the counter every 100 ms. |
| Supabase | Stores readings in PostgreSQL. Realtime delivers new rows and REST provides history and fallback polling. |
| Android app | Uses Kotlin and Jetpack Compose to show live flow, volume, device status, history and alerts. The pour test exports a CSV. Analytics also supports PDF reports. |

## Measurement method

The app takes a baseline while the valve is closed. It subtracts that baseline from the final rising-edge count on the same ESP32 boot. A restart interrupts the test. Falling edges are recorded separately to avoid double counting.

With calibration factor **K** in pulses per litre and time in seconds:

```text
Test volume (mL)       = 1,000 × (final count − baseline count) / K
Interval flow (mL/s)   = 1,000 × interval pulses / (K × interval duration)
Absolute error (%)     = 100 × |measured mL − reference mL| / reference mL
```

The starting value of **450 pulses/L** gives about **2.22 mL per pulse**. For example, 450 pulses over 10 seconds imply 1,000 mL at an average of 100 mL/s. This is a calculation example. The installed sensor still needs physical calibration.

The firmware uploads cumulative snapshots independently of sampling. During flow it targets roughly 300 ms between uploads and about one second while idle. Network delays can combine several measurement windows into one update. The phone can recover total pulse differences within a boot even if it misses an intermediate update. It cannot reconstruct every short-lived peak.

## Validation status

| Check | Evidence |
| --- | --- |
| First physical demonstration | The team reported passing 1 L through the sensor. All 85 samples in the supplied serial log showed zero pulses. All 85 uploads returned HTTP 201. The cause remains unresolved. |
| Earlier database history | The full December 7, 2026 dataset contained 857 rows and 22 pulses across multiple boot periods. Those rows cannot be attributed to one controlled pour. |
| Software verification | The firmware compiled. Automated tests covered a simulated 450-pulse pour, zero pulses, missed updates, resets and the Android test controls. |
| Next physical test | Verify the signal and flow direction, then compare the measured outlet volume with the serial counter and app CSV at several valve openings. |

A zero-pulse reading alone cannot distinguish still water from a missing signal. Physical accuracy, minimum detectable flow and end-to-end display latency remain unverified.

## Build and run

### Android

Use Android Studio with Android SDK 37. The app supports Android API 24 and above. Add the following values to the untracked root `local.properties` file alongside any existing Android SDK settings, or provide them as environment variables.

```properties
SUPABASE_URL=https://PROJECT.supabase.co
SUPABASE_ANON_KEY=YOUR_PUBLISHABLE_OR_ANON_KEY
```

From the repository root, build the APK and run local checks.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
```

With an emulator or test phone connected, run `./gradlew connectedDebugAndroidTest`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### ESP32 and Supabase

Follow the [hardware and firmware checklist](DEMO.md#before-the-demo). Configure the board with the same Supabase project as the app and a registered device UUID. Keep Wi-Fi passwords in the untracked `Secrets.h`. Do not put service-role credentials in the firmware or Android app.

The configured project already has the diagnostics migration. For a separate project, the SQL files here require existing `devices` and `sensor_readings` tables. They are incremental upgrades. Verify device registration, access policies and Realtime publication before testing.

| Database fields | Meaning |
| --- | --- |
| `device_id`, `boot_id`, `sample_ms` | Identify a snapshot so repeated uploads do not create duplicate rows. |
| `timestamp`, `sampling_interval` | Database arrival time and elapsed measurement interval in seconds. |
| `flow_rate`, `total_volume` | Stored in L/min and L. The default display uses mL/s and mL. |
| `pulse_count`, `total_pulses`, `calibration_factor` | Interval count, rising edges since boot and pulses per litre. |
| `falling_edges`, `signal_high`, `reset_reason` | Signal and restart diagnostics. Older records may omit these fields. |

## Repository guide

- [Android source](app/src/main/java/com/arnav/flowmeter) — screens, data processing, Supabase client and reports
- [ESP32 firmware](esp32/FlowMeter_ESP32/FlowMeter_ESP32.ino) and [configuration template](esp32/FlowMeter_ESP32/Secrets.example.h)
- [Telemetry upgrade](esp32/supabase_upgrade.sql) and [pour-test migration](supabase/migrations/20270101150000_flow_demo_diagnostics.sql)
- [Unit tests](app/src/test/java/com/arnav/flowmeter) and [Android UI tests](app/src/androidTest/java/com/arnav/flowmeter)
- [Original proposal](docs/ORIGINAL_PROPOSAL.md) — archived design and early roadmap, including the proposed web frontend
