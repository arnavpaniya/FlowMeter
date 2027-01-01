# FlowMeter
# Smart Water Flow Meter 💧

An IoT-based Smart Water Flow Monitoring System designed to measure, monitor, analyze, and visualize water consumption and flow characteristics in real time.

The project combines water flow sensing, embedded hardware, wireless communication, cloud database infrastructure, and a web-based monitoring dashboard to provide meaningful insights into water usage.

---

## 1. Project Overview

The Smart Water Flow Meter is an IoT-based system that monitors the flow of water through a pipeline using a flow sensor.

The sensor generates signals corresponding to the movement of water. A microcontroller processes these signals and calculates parameters such as:

- Instantaneous flow rate
- Total water consumption
- Water volume
- Flow variations
- Flow trends over time

The collected information is transmitted to a cloud backend and displayed on a web application.

The objective is to build a low-cost, scalable, and data-driven water monitoring solution that can be used for both practical water management and research purposes.

### Project Objectives

1. Measure water flow accurately.
2. Monitor water consumption in real time.
3. Collect and store historical flow data.
4. Visualize water flow through an interactive dashboard.
5. Identify unusual flow patterns.
6. Provide useful insights into water usage.
7. Build a system that can eventually support leak detection and intelligent water management.

---

## 2. Problem Statement

Traditional water meters primarily provide cumulative consumption readings and often lack detailed real-time monitoring and analytical capabilities.

Some limitations include:

- Limited access to real-time flow information.
- Difficulty identifying unusual flow patterns.
- Limited historical data analysis.
- Lack of accessible digital monitoring interfaces.
- Difficulty monitoring low-flow conditions.
- Limited integration with modern IoT platforms.

Our proposed solution aims to overcome these limitations through continuous sensing, cloud-based data storage, and an interactive monitoring application.

---

## 3. Proposed Solution

The proposed system consists of three major components:

1. Hardware Layer
2. Cloud and Backend Layer
3. Frontend Application Layer

### System Architecture

Water Source
      |
      v
Water Flow Sensor
      |
      v
Microcontroller
      |
      | Wi-Fi / Internet
      v
Supabase Backend
      |
      v
Web Application
      |
      v
Real-Time Monitoring
and Data Analytics

### Working Principle

1. Water passes through the flow sensor.
2. The sensor generates electrical pulses based on water movement.
3. The microcontroller reads the pulse signals.
4. Pulse frequency is used to calculate instantaneous flow rate.
5. Total pulses are converted into cumulative water volume using sensor calibration.
6. The microcontroller transmits the readings to the backend.
7. The backend stores the readings in a database.
8. The frontend retrieves and displays the information.

---

## 4. Hardware Components

The hardware system is responsible for sensing water movement and transmitting the collected information.

### Main Components

| Component | Purpose |
|---|---|
| Water Flow Sensor | Measures water flow and generates pulses |
| ESP32 / Compatible Microcontroller | Reads sensor pulses and processes measurements |
| PVC Pipes | Connects the water supply and sensor |
| PVC Connectors | Provides pipeline connections |
| Water Reservoir / Bottle | Supplies water during the POC |
| Jumper Wires | Electrical connections |
| Power Supply | Powers the electronic components |
| Breadboard / PCB | Supports circuit connections |

**Note:** The exact sensor model, microcontroller model, pipe diameter, and electrical specifications must be confirmed from the actual hardware components.

### Proof of Concept (POC)

The initial prototype is designed to be minimal-cost.

Instead of using an electric motor or pump, an inverted water bottle/reservoir will be used as the water source.

Water will flow through PVC pipes and connectors into the flow sensor.

The setup will allow us to:

- Observe water movement.
- Generate sensor pulses.
- Test different flow conditions.
- Observe low-flow conditions.
- Validate flow-rate calculations.
- Compare sensor measurements with actual water volume.

The initial POC focuses on validating the measurement and monitoring system before developing a complete commercial installation.

---

## 5. Software Architecture

The project software consists of the embedded firmware, cloud backend, and frontend application.

### Technology Stack

| Layer | Technology | Purpose |
|---|---|---|
| Hardware | ESP32 / compatible MCU | Embedded processing |
| Firmware | C / C++ | Sensor reading and calculations |
| Communication | Wi-Fi | Internet connectivity |
| Backend | Supabase | Cloud infrastructure |
| Database | PostgreSQL | Data storage |
| Real-time | Supabase Realtime | Live data updates |
| Frontend | Existing web frontend | Monitoring interface |
| API | Supabase Client / REST | Frontend-backend communication |
| Version Control | Git and GitHub | Collaboration and code management |

### Why Supabase?

Supabase is selected as the backend platform because it provides:

- PostgreSQL relational database.
- Authentication.
- REST APIs.
- Real-time database subscriptions.
- Row Level Security.
- Cloud-hosted infrastructure.
- Easy integration with web applications.

It allows us to avoid building a complete custom backend during the initial development stage.

---

## 6. Frontend Application

The frontend is designed as a real-time water monitoring dashboard.

The application should present the information in a simple, visually clear, and meaningful way.

The design direction is inspired by modern smartwatch and fitness monitoring applications.

### Main Dashboard Features

#### 1. Live Flow Monitoring

Displays the current water flow rate.

Example:
- Current Flow: 2.5 L/min
- Flow Status: Active
- Measurement: Live

#### 2. Total Water Consumption

Displays the total volume of water measured during the selected monitoring period.

Example:
- Total Consumption: 12.5 Litres
- Today's Consumption: 12.5 Litres

#### 3. Flow Visualization

Graphical representation of water flow over time.

The application should support:

- Live flow visualization.
- Historical flow charts.
- Flow variation analysis.
- Minimum and maximum flow.
- Average flow rate.

#### 4. Historical Data

Users should be able to examine previously collected measurements.

Possible time ranges:

- Last 1 hour
- Last 6 hours
- Last 24 hours
- Last 7 days
- Custom date range

#### 5. Device Monitoring

Displays hardware connection and operational status.

Possible indicators:

- Device Online
- Device Offline
- Sensor Active
- No Flow Detected
- Data Transmission Error

#### 6. Research and Analytics

The application should retain detailed measurements to support future research and analysis.

Potential metrics:

- Average flow rate.
- Maximum flow rate.
- Minimum flow rate.
- Total volume.
- Flow variability.
- Flow duration.
- Flow interruption frequency.
- Measurement timestamps.

---

## 7. Hardware Data Requirements

The hardware should provide the following information to the backend.

| Parameter | Description | Unit |
|---|---|---|
| Device ID | Unique hardware identifier | String |
| Timestamp | Time of measurement | UTC |
| Flow Rate | Instantaneous water flow | L/min |
| Total Volume | Cumulative measured water | Litres |
| Pulse Count | Sensor pulse count | Pulses |
| Flow Status | Whether water is flowing | Boolean |
| Signal Frequency | Pulse frequency | Hz |
| Sensor Status | Sensor operational status | Status |
| Device Status | Device connectivity | Status |
| Temperature | Optional environmental measurement | °C |

Additional diagnostic parameters may include:

- Firmware version.
- Wi-Fi signal strength.
- Supply voltage.
- Last successful transmission.
- Sensor calibration coefficient.

**Important:** These are proposed data requirements. The final payload should be adjusted according to the actual sensor and microcontroller capabilities.

### Example JSON Payload

{
  "device_id": "WFM_001",
  "timestamp": "2027-01-01T12:30:00Z",
  "flow_rate": 2.5,
  "total_volume": 12.5,
  "pulse_count": 1250,
  "flow_status": true,
  "signal_frequency": 25.0,
  "sensor_status": "active"
}

---

## 8. Flow Rate Calculation

For a pulse-based flow sensor, the flow rate can be calculated using the sensor's calibration factor.

A commonly used relationship is:

Flow Rate (L/min) = Frequency (Hz) / K

Where:

- Frequency = Number of pulses per second.
- K = Sensor-specific calibration factor in pulses per litre per second conversion.

More precisely, if the sensor produces K pulses per litre:

Volume (L) = Total Pulses / K

Flow Rate (L/min) = (Pulse Frequency × 60) / K

The value of K must be obtained from the sensor datasheet and verified experimentally.

### Calibration

Calibration should be performed by:

1. Passing a known volume of water through the sensor.
2. Recording the total pulse count.
3. Calculating pulses per litre.
4. Repeating the experiment at different flow rates.
5. Comparing measured volume against actual volume.
6. Adjusting the calibration coefficient if required.

---

## 9. Database Design

Supabase PostgreSQL will be used to store sensor readings and device information.

### Proposed Tables

#### A. devices

Stores information about registered hardware devices.

| Column | Type | Description |
|---|---|---|
| id | UUID | Primary key |
| device_id | TEXT | Unique device identifier |
| device_name | TEXT | Device name |
| location | TEXT | Installation location |
| status | TEXT | Device status |
| created_at | TIMESTAMPTZ | Registration time |

#### B. flow_readings

Stores sensor measurements.

| Column | Type | Description |
|---|---|---|
| id | BIGINT | Primary key |
| device_id | TEXT | Hardware identifier |
| recorded_at | TIMESTAMPTZ | Measurement timestamp |
| flow_rate | DOUBLE PRECISION | Flow in L/min |
| total_volume | DOUBLE PRECISION | Volume in litres |
| pulse_count | BIGINT | Sensor pulse count |
| flow_status | BOOLEAN | Flow state |
| signal_frequency | DOUBLE PRECISION | Frequency in Hz |
| sensor_status | TEXT | Sensor state |

### Database Considerations

- Store timestamps in UTC.
- Use appropriate indexes on device ID and timestamps.
- Prevent duplicate device registrations.
- Apply Row Level Security.
- Keep historical measurements.
- Consider time-series partitioning as data volume increases.

---

## 10. Data Communication Flow

The data transmission process will follow this sequence:

1. Sensor generates pulses.
2. Microcontroller counts pulses.
3. Firmware calculates flow rate and volume.
4. Firmware prepares a JSON payload.
5. Payload is transmitted over Wi-Fi.
6. Backend receives the measurement.
7. Supabase stores the reading.
8. Frontend receives updated information.
9. Dashboard updates the relevant metrics and charts.

### Example Data Flow

ESP32
  |
  | Sensor Data
  v
Flow Calculation
  |
  | JSON Payload
  v
Supabase API
  |
  v
PostgreSQL Database
  |
  | Realtime / Query
  v
Frontend Dashboard

---

## 11. Low-Flow Monitoring

An important objective of the project is to understand how the system behaves under different water-flow conditions.

The application should distinguish between:

- No Flow: No pulses detected.
- Low Flow: Flow below a configured threshold.
- Normal Flow: Flow within the expected range.
- High Flow: Flow above the configured range.

Thresholds should be determined experimentally based on the sensor's measurement range.

The system must also distinguish between actual zero flow, a disconnected sensor, and a hardware communication failure.

---

## 12. Security and Reliability

The system should implement the following safeguards:

- Unique device identification.
- Secure network communication using HTTPS.
- Secure management of backend credentials.
- No exposure of Supabase service-role keys in frontend code.
- Database Row Level Security.
- Input validation.
- Timestamp validation.
- Handling of missing sensor readings.
- Handling of intermittent Wi-Fi connectivity.
- Local buffering of readings when network connectivity is unavailable, where supported.

---

## 13. Development Roadmap

### Phase 1: Frontend Development
- Build the monitoring dashboard.
- Design flow visualization.
- Create historical data views.
- Develop device status indicators.
- Prepare frontend components for real hardware data.

### Phase 2: Hardware Development
- Assemble the flow sensor circuit.
- Connect the sensor to the microcontroller.
- Implement pulse counting.
- Calculate flow rate and volume.
- Test the inverted bottle POC.
- Validate sensor readings.

### Phase 3: Backend Integration
- Configure Supabase.
- Create database tables.
- Connect the microcontroller to Wi-Fi.
- Implement data transmission.
- Store sensor measurements.
- Test data retrieval.

### Phase 4: Frontend-Hardware Integration
- Connect frontend to Supabase.
- Replace mock data with actual sensor readings.
- Implement real-time updates.
- Display device connectivity.
- Test historical readings.

### Phase 5: Testing and Calibration
- Test different flow rates.
- Validate cumulative volume.
- Test low-flow conditions.
- Identify measurement errors.
- Improve calibration.
- Evaluate data reliability.

### Phase 6: Advanced Features
- Flow anomaly detection.
- Leak detection.
- Consumption analytics.
- Predictive monitoring.
- Multiple-device support.
- AI-assisted insights.

---

## 14. Future Scope

The project can be extended into a more comprehensive smart water monitoring platform.

Potential future developments include:

1. **Leak Detection:** Detect unexpected water flow and unusual consumption patterns.
2. **AI-Based Analytics:** Identify abnormal flow behaviour using historical sensor readings.
3. **Multiple Device Monitoring:** Monitor multiple water pipelines from one dashboard.
4. **Water Consumption Forecasting:** Estimate future water consumption.
5. **Mobile Application:** Provide monitoring through mobile devices.
6. **Alerts and Notifications:** Notify users when unusual flow conditions occur.
7. **Research Data Export:** Export measurements in CSV and other analytical formats.
8. **Advanced Flow Analysis:** Study variations, interruptions, and patterns in water movement.

---

## 15. Current Project Status

| Component | Status |
|---|---|
| Project Concept | Defined |
| Frontend Development | Mostly Completed |
| Dashboard UI | Developed |
| Flow Sensor | Acquired |
| POC Hardware Assembly | In Progress |
| Microcontroller Firmware | Pending Integration |
| Supabase Configuration | Selected |
| Database Integration | Pending |
| Live Sensor Integration | Pending |
| Calibration and Validation | Pending |

*Update this section as development progresses.*

---

## 16. Repository Structure

A suggested repository structure:

smart-water-flow-meter/
│
├── frontend/
│   ├── src/
│   ├── public/
│   └── README.md
│
├── firmware/
│   ├── src/
│   ├── include/
│   └── README.md
│
├── database/
│   ├── schema.sql
│   └── README.md
│
├── hardware/
│   ├── circuit/
│   ├── datasheets/
│   ├── images/
│   └── README.md
│
├── docs/
│   ├── architecture.md
│   └── testing.md
│
├── .gitignore
└── README.md

---

## 17. Conclusion

The Smart Water Flow Meter project aims to combine traditional water-flow measurement with modern IoT technology.

By integrating embedded sensing, cloud infrastructure, and a real-time monitoring dashboard, the system aims to provide detailed insights into water flow and consumption.

The initial low-cost proof of concept will validate the sensing and data transmission process. Once validated, the platform can be expanded into a scalable smart water monitoring solution suitable for research, experimentation, and eventually commercial applications.

---

## Project Vision

**Measure Water. Understand Flow. Monitor Smarter.**

A connected platform that transforms raw water-flow measurements into meaningful and actionable information.
    
