-- Existing readings retain NULL diagnostics. Pulse counters are per boot.
alter table public.sensor_readings
  add column if not exists boot_id text,
  add column if not exists sample_ms bigint,
  add column if not exists total_pulses bigint,
  add column if not exists falling_edges bigint,
  add column if not exists signal_high boolean,
  add column if not exists reset_reason integer;

create unique index if not exists sensor_readings_boot_sample
  on public.sensor_readings (device_id, boot_id, sample_ms);
