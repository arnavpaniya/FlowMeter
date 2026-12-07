#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <HTTPClient.h>

// ============================================================================
// Configuration Placeholders (replace before flashing; do NOT commit secrets)
// ============================================================================
const char* WIFI_SSID     = "YOUR_WIFI_SSID";
const char* WIFI_PASS     = "YOUR_WIFI_PASSWORD";
const char* SUPABASE_URL  = "https://YOUR_PROJECT_REF.supabase.co";
const char* SUPABASE_KEY  = "YOUR_SUPABASE_ANON_KEY";
const char* DEVICE_ID     = "c03a33df-589a-43bb-847e-d803f84c7100";

// ============================================================================
// Hardware & Firmware Constants
// ============================================================================
constexpr uint8_t  FLOW_SENSOR_PIN      = 27;       // YF-S201 signal pin
constexpr float    CALIBRATION_FACTOR   = 450.0f;   // Pulses per liter (YF-S201)
constexpr uint32_t SAMPLING_INTERVAL_MS = 2000UL;   // 2000 ms sampling window
constexpr char     FIRMWARE_VERSION[]   = "1.1.0";

// Optional ADC pin if measuring supply voltage via resistor divider
// constexpr uint8_t VOLTAGE_ADC_PIN    = 34;

// ============================================================================
// State
// ============================================================================
volatile uint32_t pulseCount = 0;
portMUX_TYPE pulseMux = portMUX_INITIALIZER_UNLOCKED;

unsigned long lastSampleMs = 0;
double totalVolumeLiters   = 0.0;

void IRAM_ATTR onFlowPulse() {
    portENTER_CRITICAL_ISR(&pulseMux);
    pulseCount++;
    portEXIT_CRITICAL_ISR(&pulseMux);
}

void connectWiFi() {
    if (WiFi.status() == WL_CONNECTED) return;

    Serial.print("Connecting to WiFi");
    WiFi.mode(WIFI_STA);
    WiFi.begin(WIFI_SSID, WIFI_PASS);

    unsigned long startMs = millis();
    while (WiFi.status() != WL_CONNECTED && (millis() - startMs) < 15000UL) {
        delay(250);
        Serial.print(".");
    }
    Serial.println();

    if (WiFi.status() == WL_CONNECTED) {
        Serial.print("WiFi connected. IP: ");
        Serial.println(WiFi.localIP());
    } else {
        Serial.println("WiFi connection timed out; will retry next cycle.");
    }
}

float readSupplyVoltage() {
    // Default regulated 3.3V rail. Replace with ADC voltage divider reading if wired:
    // int raw = analogRead(VOLTAGE_ADC_PIN);
    // return (raw / 4095.0f) * 3.3f * 2.0f;
    return 3.3f;
}

bool postReadingToSupabase(
    float flowRateLpm,
    double totalVolumeL,
    uint32_t pulses,
    float pulseFreqHz,
    float intervalSec,
    int32_t rssiDbm,
    uint64_t uptimeSec,
    float supplyVoltageV
) {
    if (WiFi.status() != WL_CONNECTED) {
        return false;
    }

    WiFiClientSecure client;
    client.setInsecure(); // For production, pin the Supabase root CA certificate.

    HTTPClient http;
    String endpoint = String(SUPABASE_URL) + "/rest/v1/sensor_readings";
    if (!http.begin(client, endpoint)) {
        Serial.println("HTTPClient.begin() failed");
        return false;
    }

    http.addHeader("Content-Type", "application/json");
    http.addHeader("apikey", SUPABASE_KEY);
    http.addHeader("Authorization", String("Bearer ") + SUPABASE_KEY);
    http.addHeader("Prefer", "return=minimal");

    // Build JSON payload
    String payload = "{";
    payload += "\"device_id\":\"" + String(DEVICE_ID) + "\",";
    payload += "\"flow_rate\":" + String(flowRateLpm, 3) + ",";
    payload += "\"total_volume\":" + String(totalVolumeL, 4) + ",";
    payload += "\"pulse_count\":" + String(pulses) + ",";
    payload += "\"pulse_frequency\":" + String(pulseFreqHz, 2) + ",";
    payload += "\"sampling_interval\":" + String(intervalSec, 2) + ",";
    payload += "\"calibration_factor\":" + String(CALIBRATION_FACTOR, 1) + ",";

    // Phase 2: Device Health telemetry
    payload += "\"rssi\":" + String(rssiDbm) + ",";
    payload += "\"uptime_sec\":" + String((unsigned long)uptimeSec) + ",";
    payload += "\"firmware_version\":\"" + String(FIRMWARE_VERSION) + "\",";
    payload += "\"supply_voltage\":" + String(supplyVoltageV, 2);

    // Phase 3: Optional water quality & auxiliary sensor hooks (uncomment when sensors are attached)
    // payload += ",\"battery_level\":100";
    // payload += ",\"flow_direction\":\"" + String(flowRateLpm > 0.0f ? "FORWARD" : "NONE") + "\"";
    // payload += ",\"water_temp_c\":24.5";
    // payload += ",\"water_pressure_bar\":2.10";
    // payload += ",\"turbidity_ntu\":1.20";
    // payload += ",\"ph_level\":7.20";
    // payload += ",\"tds_ppm\":180.0";
    // payload += ",\"ec_us_cm\":360.0";

    payload += "}";

    int httpCode = http.POST(payload);
    if (httpCode > 0) {
        Serial.printf("Supabase POST -> HTTP %d\n", httpCode);
        if (httpCode < 200 || httpCode >= 300) {
            Serial.println(http.getString());
        }
    } else {
        Serial.printf("Supabase POST error: %s\n", http.errorToString(httpCode).c_str());
    }

    http.end();
    return (httpCode >= 200 && httpCode < 300);
}

void setup() {
    Serial.begin(115200);
    delay(200);
    Serial.println("\nFlowMeter ESP32 starting (YF-S201, GPIO 27)...");

    pinMode(FLOW_SENSOR_PIN, INPUT_PULLUP);
    attachInterrupt(digitalPinToInterrupt(FLOW_SENSOR_PIN), onFlowPulse, RISING);

    connectWiFi();
    lastSampleMs = millis();
}

void loop() {
    unsigned long nowMs = millis();
    unsigned long elapsedMs = nowMs - lastSampleMs;

    if (elapsedMs < SAMPLING_INTERVAL_MS) {
        delay(10);
        return;
    }

    // Atomically snapshot and reset pulse counter
    uint32_t pulses = 0;
    portENTER_CRITICAL(&pulseMux);
    pulses = pulseCount;
    pulseCount = 0;
    portEXIT_CRITICAL(&pulseMux);

    lastSampleMs = nowMs;

    float intervalSec = elapsedMs / 1000.0f;
    float pulseFreqHz = (intervalSec > 0.0f) ? (pulses / intervalSec) : 0.0f;
    float flowRateLpm = (intervalSec > 0.0f)
        ? ((pulses / CALIBRATION_FACTOR) / (intervalSec / 60.0f))
        : 0.0f;
    double intervalVolumeL = pulses / static_cast<double>(CALIBRATION_FACTOR);
    totalVolumeLiters += intervalVolumeL;

    connectWiFi();

    int32_t rssiDbm       = (WiFi.status() == WL_CONNECTED) ? WiFi.RSSI() : -127;
    uint64_t uptimeSec    = nowMs / 1000ULL;
    float supplyVoltageV  = readSupplyVoltage();

    Serial.printf(
        "Pulses=%lu | Freq=%.2f Hz | Flow=%.3f L/min | Total=%.4f L | RSSI=%ld dBm | Uptime=%lus\n",
        (unsigned long)pulses,
        pulseFreqHz,
        flowRateLpm,
        totalVolumeLiters,
        (long)rssiDbm,
        (unsigned long)uptimeSec
    );

    postReadingToSupabase(
        flowRateLpm,
        totalVolumeLiters,
        pulses,
        pulseFreqHz,
        intervalSec,
        rssiDbm,
        uptimeSec,
        supplyVoltageV
    );
}
