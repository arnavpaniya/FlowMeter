#include <WiFi.h>
#include <esp_http_client.h>
#include <esp_crt_bundle.h>
#include <esp_timer.h>
#include "Secrets.h"

constexpr uint8_t FLOW_SENSOR_PIN = 27;
constexpr double PULSES_PER_LITER = 450.0;
constexpr uint32_t SAMPLE_MS = 100;
constexpr uint32_t ACTIVE_UPLOAD_MS = 250;
constexpr uint32_t IDLE_UPLOAD_MS = 1000;
static_assert(PULSES_PER_LITER > 0);

portMUX_TYPE pulseMux = portMUX_INITIALIZER_UNLOCKED;
volatile uint32_t rising = 0, falling = 0;
struct Snapshot {
    uint64_t ms;
    uint32_t pulses, falls;
    bool high;
};
QueueHandle_t latest;
char bootId[17];

void IRAM_ATTR onEdge() {
    portENTER_CRITICAL_ISR(&pulseMux);
    if (digitalRead(FLOW_SENSOR_PIN)) ++rising;
    else ++falling;
    portEXIT_CRITICAL_ISR(&pulseMux);
}

Snapshot capture() {
    portENTER_CRITICAL(&pulseMux);
    Snapshot sample = {uint64_t(esp_timer_get_time() / 1000), rising, falling,
                       digitalRead(FLOW_SENSOR_PIN) == HIGH};
    portEXIT_CRITICAL(&pulseMux);
    return sample;
}

// Only this task touches HTTPS. While blocked, newer cumulative snapshots
// replace older ones. A retry uses the same boot/sample key and payload.
void uploadTask(void*) {
    String endpoint = String(SUPABASE_URL) +
        "/rest/v1/sensor_readings?on_conflict=device_id,boot_id,sample_ms";
    esp_http_client_config_t config = {};
    config.url = endpoint.c_str();
    config.timeout_ms = 5000;
    config.crt_bundle_attach = esp_crt_bundle_attach;
    config.disable_auto_redirect = true;
    auto client = esp_http_client_init(&config);
    if (!client) {
        Serial.println("HTTPS init failed. Serial monitoring remains available.");
        vTaskDelete(nullptr);
        return;
    }
    esp_http_client_set_method(client, HTTP_METHOD_POST);
    esp_http_client_set_header(client, "Content-Type", "application/json");
    esp_http_client_set_header(client, "apikey", SUPABASE_KEY);
    String auth = String("Bearer ") + SUPABASE_KEY;
    esp_http_client_set_header(client, "Authorization", auth.c_str());
    esp_http_client_set_header(client, "Prefer", "resolution=ignore-duplicates,return=minimal");

    Snapshot sent = {}, pending = {};
    char body[768] = {};
    uint32_t retryMs = 1000;
    bool moving = false;
    for (;;) {
        if (WiFi.status() != WL_CONNECTED) {
            WiFi.reconnect();
            delay(5000);
            continue;
        }
        if (!body[0]) {
            xQueueReceive(latest, &pending, portMAX_DELAY);
            const uint32_t count = pending.pulses - sent.pulses;
            const uint64_t dt = pending.ms - sent.ms;
            if (dt < ((count || moving) ? ACTIVE_UPLOAD_MS : IDLE_UPLOAD_MS)) continue;
            const double hz = count * 1000.0 / dt;
            int n = snprintf(body, sizeof(body),
                R"({"device_id":"%s","boot_id":"%s","sample_ms":%llu,"total_pulses":%lu,)"
                R"("falling_edges":%lu,"signal_high":%s,"reset_reason":%d,"pulse_count":%lu,)"
                R"("flow_rate":%.6f,"total_volume":%.8f,"pulse_frequency":%.4f,)"
                R"("sampling_interval":%.3f,"calibration_factor":%.4f,"rssi":%d,)"
                R"("uptime_sec":%llu,"firmware_version":"1.2.0"})",
                DEVICE_ID, bootId, pending.ms, (unsigned long)pending.pulses,
                (unsigned long)pending.falls, pending.high ? "true" : "false",
                int(esp_reset_reason()), (unsigned long)count, hz * 60 / PULSES_PER_LITER,
                pending.pulses / PULSES_PER_LITER, hz, dt / 1000.0, PULSES_PER_LITER,
                WiFi.RSSI(), pending.ms / 1000);
            if (n <= 0 || n >= sizeof(body)) {
                body[0] = 0;
                Serial.println("Payload too large. Check device ID.");
                delay(5000);
                continue;
            }
        }
        esp_http_client_set_post_field(client, body, strlen(body));
        esp_err_t err = esp_http_client_perform(client);
        int code = err == ESP_OK ? esp_http_client_get_status_code(client) : 0;
        if (code >= 200 && code < 300) {
            moving = sent.pulses != pending.pulses;
            sent = pending;
            body[0] = 0;
            retryMs = 1000;
            Serial.printf("Supabase HTTP %d sample=%llu ms\n", code, sent.ms);
        } else {
            Serial.printf("Upload failed HTTP %d (%s), retry in %lu ms\n",
                          code, esp_err_to_name(err), (unsigned long)retryMs);
            esp_http_client_close(client);
            delay(retryMs);
            retryMs = min(retryMs * 2, uint32_t(15000));
        }
    }
}

void setup() {
    Serial.begin(115200);
    pinMode(FLOW_SENSOR_PIN, INPUT_PULLUP);
    attachInterrupt(digitalPinToInterrupt(FLOW_SENSOR_PIN), onEdge, CHANGE);
    WiFi.mode(WIFI_STA);
    WiFi.setAutoReconnect(true);
    WiFi.begin(WIFI_SSID, WIFI_PASS);
    snprintf(bootId, sizeof(bootId), "%08lx%08lx", (unsigned long)esp_random(), (unsigned long)esp_random());
    Serial.printf("FlowMeter 1.2.0 GPIO %d boot=%s reset=%d. Send r for a local 1 L baseline.\n",
                  FLOW_SENSOR_PIN, bootId, int(esp_reset_reason()));
    latest = xQueueCreate(1, sizeof(Snapshot));
    if (!latest || xTaskCreate(uploadTask, "upload", 12288, nullptr, 1, nullptr) != pdPASS)
        Serial.println("Cloud unavailable. Serial monitoring only.");
}

void loop() {
    static Snapshot prev = {};
    static uint32_t baseline = 0;
    static uint64_t lastPrint = 0;
    static TickType_t tick = xTaskGetTickCount();
    vTaskDelayUntil(&tick, pdMS_TO_TICKS(SAMPLE_MS));
    Snapshot current = capture();
    if (latest) xQueueOverwrite(latest, &current);
    if (Serial.available() && Serial.read() == 'r') {
        baseline = current.pulses;
        Serial.println("Local test zeroed. Open the valve.");
    }
    uint32_t count = current.pulses - prev.pulses;
    if (count || current.falls != prev.falls || current.ms - lastPrint >= 1000) {
        double dt = (current.ms - prev.ms) / 1000.0;
        Serial.printf("GPIO=%d rise=%lu fall=%lu test=%lu pulses (%.1f mL) flow=%.1f mL/s WiFi=%s\n",
            int(current.high), (unsigned long)current.pulses, (unsigned long)current.falls,
            (unsigned long)(current.pulses - baseline), (current.pulses - baseline) * 1000.0 / PULSES_PER_LITER,
            dt > 0 ? count * 1000.0 / PULSES_PER_LITER / dt : 0, WiFi.isConnected() ? "online" : "offline");
        lastPrint = current.ms;
    }
    prev = current;
}
