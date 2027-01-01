# One-litre pour test

**BMS Institute of Technology and Management (BMSIT)**

**Student team** — Arnav Paniya, Chinmay Ravindra Gowda and Niharika M

**Under the guidance of**

- **Dr. Vijayalakshmi G V** — Professor, [Electronics and Communication Engineering, BMSIT](https://bmsit.ac.in/dep-ece.php)
- **[Dr. Alex Noel Joseph Raj](https://www.linkedin.com/in/alex-noel-joseph-raj-25b35b13/)** — Senior Engineer, Cyber AI Hub, Momentum One Zero (formerly ECIT), Queen’s University Belfast, Northern Ireland, United Kingdom

[Project overview](README.md) · [Trial record](docs/TRIAL_RECORD.md)

## Before the demo

1. In Arduino IDE open [FlowMeter_ESP32.ino](esp32/FlowMeter_ESP32/FlowMeter_ESP32.ino). This checkout has a private `Secrets.h` with the existing Wi-Fi and Supabase settings. Change the Wi-Fi name and password there if needed. On another machine, copy [Secrets.example.h](esp32/FlowMeter_ESP32/Secrets.example.h) to `Secrets.h` and supply the registered device UUID and project anon JWT. Keep the header and compiled firmware private.
2. Select the actual ESP32 board and port. The build was checked with Arduino ESP32 core 3.3.12 and ESP32 Dev Module. Upload firmware 1.2.0 and open Serial Monitor at 115200 baud. Confirm GPIO 27 matches the signal connection. Confirm the model, flow arrow, power and signal voltage compatibility before connecting the sensor.
3. Install the Android debug APK or run the app from Android Studio. Leave automatic date and time enabled. The app uses the existing Supabase project, via SUPABASE_URL and SUPABASE_ANON_KEY in local.properties. The [diagnostics migration](supabase/migrations/20270101150000_flow_demo_diagnostics.sql) is already applied there. A different project needs the existing devices and sensor_readings base tables, matching registered device, access policies and Realtime publication.
4. Check that Serial Monitor shows successful HTTP responses. On Home, wait for **Start test** to become available. It requires consecutive fresh samples from the same boot with the valve closed. With no water moving, rising and falling counters should remain stable.

## Run a test

1. Prime the pipe and collect a small trial pour separately. Confirm that both edge counters increase. If they stay fixed, check the sensor before using the measured litre.
2. Close the valve. Keep the initial and final water level in the pipe consistent. Use a graduated container to verify that 1,000 mL actually exits. Water left in the assembly affects the comparison.
3. Send lowercase **r** in Serial Monitor to zero the local comparison, then tap **Start test** in Android. Neither action resets the ESP32 pulse count since startup.
4. Open the valve. Aim for a controlled 10–20 second pour if the rotor turns reliably. Close the valve after collecting the measured volume. Wait for the app to show a stable counter, then tap **Finish** and **Save CSV** before resetting. The timer includes the wait before and after flow.
5. Compare the app with the serial test count. The nominal factor is 450 rising edges per litre. Falling edges are diagnostics only. For 450 pulses the displayed result should be 1,000 mL. Repeat at several valve positions. Only adjust PULSES_PER_LITER after consistent nonzero trials, using total rising pulses divided by measured litres. Never use a zero-pulse run for calibration.

## If something goes wrong

| Observation | Next check |
|---|---|
| Water passed but neither counter moved | Check flow direction, rotor movement, sensor wiring, common ground, power and signal pin. A steady HIGH or LOW alone cannot prove sensor health. |
| Counts increase with the valve closed | Check for residual water movement and intermittent signal connections. |
| Serial counts move but the app waits | Check Wi-Fi, HTTPS response, project URL, registered device and app clock. The app needs internet. Use the serial test result locally if offline. |
| ESP32 restarts | Record the reset code, check power and repeat with a new baseline. |
| Android shows an interrupted test | Save a note of the serial result, then reset and repeat. Never combine two boots into one pour. |

The ESP32 samples every 100 ms. Network uploads use the newest cumulative snapshot after each acknowledgement, targeting about 300 ms during flow and 1 s when idle. Slower requests combine intervals. A failed request retries with a unique sample key. Power loss clears unsent counters. The database timestamp records arrival, while sample_ms is elapsed device time since boot. The app derives test volume directly from the counter difference. The ordinary analytics date range may include other pours.
