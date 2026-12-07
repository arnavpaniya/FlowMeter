-- Safe schema upgrade for Phase 2 (Device Health) and Phase 3 (Water Parameters & Flow Direction)
-- Run in Supabase SQL Editor. Idempotent via IF NOT EXISTS.

alter table public.sensor_readings
    add column if not exists rssi integer,
    add column if not exists supply_voltage double precision,
    add column if not exists battery_level integer,
    add column if not exists uptime_sec bigint,
    add column if not exists firmware_version text,
    add column if not exists water_temp_c double precision,
    add column if not exists water_pressure_bar double precision,
    add column if not exists turbidity_ntu double precision,
    add column if not exists ph_level double precision,
    add column if not exists tds_ppm double precision,
    add column if not exists ec_us_cm double precision,
    add column if not exists flow_direction text;
