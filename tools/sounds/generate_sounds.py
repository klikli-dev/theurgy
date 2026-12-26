# SPDX-FileCopyrightText: 2026 klikli-dev
#
# SPDX-License-Identifier: MIT

"""
Synthesizes procedural sound effects for Theurgy's multiblock apparatus and encodes them to Ogg Vorbis.

Stdlib-only DSP at 44100 Hz, 16-bit mono, encoded via FFmpeg (libvorbis).
Every event is deterministic: noise is seeded per event and variant.

Usage (from repository root):
    python tools/sounds/generate_sounds.py
    python tools/sounds/generate_sounds.py heater_work boiler_work
"""

import argparse
import math
import random
import shutil
import struct
import subprocess
import tempfile
import wave
from pathlib import Path

SAMPLE_RATE = 44100
TARGET_PEAK_DBFS = -3.0
VARIANT_COUNT = 2
LOOP_SECONDS = 3.0
TWO_PI = 2.0 * math.pi

REPO_ROOT = Path(__file__).resolve().parents[2]
SOUNDS_DIR = REPO_ROOT / "src" / "main" / "resources" / "assets" / "theurgy" / "sounds" / "apparatus"


def seeded(event: str, variant: int) -> random.Random:
    return random.Random(f"{event}:{variant}")


def time_axis(count: int) -> list[float]:
    return [n / SAMPLE_RATE for n in range(count)]


def whole_cycles(frequency_hz: float, loop_seconds: float = LOOP_SECONDS) -> float:
    return round(frequency_hz * loop_seconds) / loop_seconds


def bandpass(samples: list[float], center_hz: float, q: float) -> list[float]:
    w0 = TWO_PI * center_hz / SAMPLE_RATE
    alpha = math.sin(w0) / (2.0 * q)
    a0 = 1.0 + alpha
    b0 = alpha / a0
    b2 = -alpha / a0
    a1 = -2.0 * math.cos(w0) / a0
    a2 = (1.0 - alpha) / a0
    x1 = x2 = y1 = y2 = 0.0
    out = []
    for x in samples:
        y = b0 * x + b2 * x2 - a1 * y1 - a2 * y2
        x2, x1 = x1, x
        y2, y1 = y1, y
        out.append(y)
    return out


def lowpass(samples: list[float], cutoff_hz: float) -> list[float]:
    rc = 1.0 / (TWO_PI * cutoff_hz)
    dt = 1.0 / SAMPLE_RATE
    alpha = dt / (rc + dt)
    y = 0.0
    out = []
    for x in samples:
        y = y + alpha * (x - y)
        out.append(y)
    return out


def normalize_to_peak(samples: list[float], peak_dbfs: float = TARGET_PEAK_DBFS) -> list[float]:
    peak = max((abs(s) for s in samples), default=0.0)
    if peak == 0.0:
        return samples
    gain = (10.0 ** (peak_dbfs / 20.0)) / peak
    return [s * gain for s in samples]


def seamless_noise_bed(rng: random.Random, count: int, cutoff_hz: float) -> list[float]:
    """Low-passed noise wrapped across the loop boundary for click-free looping."""
    raw = [rng.uniform(-1.0, 1.0) for _ in range(count)]
    # Wrap-around pass so the filter state at the end matches the start
    extended = raw[-2000:] + raw
    filtered = lowpass(extended, cutoff_hz)
    return filtered[2000:]


def seamless_band_noise(rng: random.Random, count: int, center_hz: float, q: float) -> list[float]:
    raw = [rng.uniform(-1.0, 1.0) for _ in range(count)]
    extended = raw[-2000:] + raw
    filtered = bandpass(extended, center_hz, q)
    return filtered[2000:]


def to_ogg(samples: list[float], output: Path) -> None:
    ffmpeg = shutil.which("ffmpeg")
    if ffmpeg is None:
        raise SystemExit("ffmpeg was not found on PATH. Install FFmpeg and rerun this script.")

    clipped = [max(-1.0, min(1.0, s)) for s in samples]
    frames = struct.pack("<%dh" % len(clipped), *[round(s * 32767) for s in clipped])

    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as temp_dir:
        wav_path = Path(temp_dir) / (output.stem + ".wav")
        with wave.open(str(wav_path), "wb") as wav:
            wav.setnchannels(1)
            wav.setsampwidth(2)
            wav.setframerate(SAMPLE_RATE)
            wav.writeframes(frames)
        subprocess.run(
            [ffmpeg, "-y", "-loglevel", "error", "-i", str(wav_path),
             "-c:a", "libvorbis", "-q:a", "5", "-ar", "44100", "-ac", "1", str(output)],
            check=True,
        )
    print(f"wrote {output} ({len(samples) / SAMPLE_RATE:.3f} s)")


def heater_work(variant: int) -> list[float]:
    rng = seeded("heater_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    roar = seamless_noise_bed(rng, count, 180.0 + variant * 20.0)
    hiss = seamless_band_noise(rng, count, 1200.0, 1.5)
    crackles = [
        (rng.uniform(0.0, LOOP_SECONDS), rng.uniform(0.25, 0.55), rng.uniform(1800.0, 3600.0))
        for _ in range(18)
    ]
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        sway = 0.8 + 0.2 * math.sin(TWO_PI * whole_cycles(0.67) * t)
        c_sum = 0.0
        for start, amp, freq in crackles:
            dt = (t - start) % LOOP_SECONDS
            if dt < 0.03:
                env = math.exp(-dt * 180.0)
                c_sum += amp * env * math.sin(TWO_PI * freq * dt)
        out[n] = 0.7 * roar[n] * sway + 0.15 * hiss[n] + c_sum
    return normalize_to_peak(out)


def mercurial_heater_work(variant: int) -> list[float]:
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    root = whole_cycles(110.0 if variant == 1 else 116.54)
    fifth = whole_cycles(root * 1.5)
    octave = whole_cycles(root * 2.0)
    shimmer = whole_cycles(root * 6.0)
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        pulse = 0.85 + 0.15 * math.sin(TWO_PI * whole_cycles(1.0) * t)
        out[n] = (
            0.5 * math.sin(TWO_PI * root * t)
            + 0.25 * math.sin(TWO_PI * fifth * t + 0.5)
            + 0.15 * math.sin(TWO_PI * octave * t + 1.1)
            + 0.08 * math.sin(TWO_PI * shimmer * t) * (0.5 + 0.5 * math.sin(TWO_PI * whole_cycles(2.0) * t))
        ) * pulse
    return normalize_to_peak(out)


def calcination_kiln_work(variant: int) -> list[float]:
    rng = seeded("calcination_kiln_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    draft = seamless_band_noise(rng, count, 260.0 + variant * 25.0, 1.8)
    rumble = seamless_noise_bed(rng, count, 110.0)
    f0 = whole_cycles(55.0 if variant == 1 else 58.27)
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        breath = 0.78 + 0.22 * math.sin(TWO_PI * whole_cycles(0.5) * t)
        drone = 0.22 * math.sin(TWO_PI * f0 * t) + 0.10 * math.sin(TWO_PI * (f0 * 2.0) * t + 0.6)
        out[n] = (0.65 * rumble[n] + 0.45 * draft[n]) * breath + drone
    return normalize_to_peak(out)


def crystallizer_work(variant: int) -> list[float]:
    rng = seeded("crystallizer_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    trickle = seamless_band_noise(rng, count, 2400.0, 2.2)
    drips = [
        (rng.uniform(0.0, LOOP_SECONDS), rng.uniform(0.25, 0.5), rng.uniform(950.0, 1550.0))
        for _ in range(10)
    ]
    chime_f = whole_cycles(880.0 if variant == 1 else 987.77)
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        d_sum = 0.0
        for start, amp, freq in drips:
            dt = (t - start) % LOOP_SECONDS
            if dt < 0.14:
                f = freq + 600.0 * (1.0 - math.exp(-dt * 35.0))
                env = (1.0 - math.exp(-dt * 1200.0)) * math.exp(-dt * 28.0)
                d_sum += amp * env * math.sin(TWO_PI * f * dt)
        shimmer = 0.08 * math.sin(TWO_PI * chime_f * t) * (0.5 + 0.5 * math.sin(TWO_PI * whole_cycles(1.33) * t))
        out[n] = 0.15 * trickle[n] + d_sum + shimmer
    return normalize_to_peak(out)


def collector_deposit(variant: int) -> list[float]:
    rng = seeded("collector_deposit", variant)
    duration = 0.35
    count = round(SAMPLE_RATE * duration)
    t_axis = time_axis(count)
    f1 = 740.0 if variant == 1 else 790.0
    f2 = f1 * 2.41
    click_noise = bandpass([rng.uniform(-1.0, 1.0) for _ in range(count)], 2200.0, 2.0)
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        env_clink = (1.0 - math.exp(-t * 2000.0)) * math.exp(-t * 22.0)
        env_snap = math.exp(-t * 95.0)
        bell = 0.65 * math.sin(TWO_PI * f1 * t) + 0.35 * math.sin(TWO_PI * f2 * t)
        out[n] = env_clink * bell + 0.35 * env_snap * click_noise[n]
    return normalize_to_peak(out)


def boiler_work(variant: int) -> list[float]:
    rng = seeded("boiler_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    steam = seamless_band_noise(rng, count, 3200.0, 1.2)
    simmer = seamless_noise_bed(rng, count, 220.0)
    bubbles = [
        (rng.uniform(0.0, LOOP_SECONDS), rng.uniform(0.12, 0.25), rng.uniform(220.0, 420.0))
        for _ in range(20)
    ]
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        b_sum = 0.0
        for start, amp, f_start in bubbles:
            dt = (t - start) % LOOP_SECONDS
            if dt < 0.12:
                f = f_start + 380.0 * (1.0 - math.exp(-dt * 28.0))
                env = (1.0 - math.exp(-dt * 1200.0)) * math.exp(-dt * 35.0)
                b_sum += amp * env * math.sin(TWO_PI * f * dt)
        pulse = 0.8 + 0.2 * math.sin(TWO_PI * whole_cycles(1.0) * t)
        out[n] = (0.38 * steam[n] + 0.45 * simmer[n]) * pulse + b_sum
    return normalize_to_peak(out)


def steam_engine_work(variant: int) -> list[float]:
    rng = seeded("steam_engine_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    puff_noise = seamless_band_noise(rng, count, 1400.0 + variant * 120.0, 1.4)
    clack_noise = seamless_band_noise(rng, count, 650.0, 2.5)
    cycle = 0.75  # 4 strokes per 3.0 s loop
    f_thump = whole_cycles(92.0 if variant == 1 else 98.0)
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        dt = t % cycle
        puff_env = math.exp(-dt * 14.0) * (1.0 - math.exp(-dt * 300.0))
        stroke_env = math.exp(-dt * 32.0)
        thump = stroke_env * math.sin(TWO_PI * f_thump * dt)
        out[n] = 0.55 * puff_env * puff_noise[n] + 0.45 * thump + 0.25 * stroke_env * clack_noise[n]
    return normalize_to_peak(out)


def mercurial_engine_work(variant: int) -> list[float]:
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    root = whole_cycles(146.83 if variant == 1 else 155.56)
    harm2 = whole_cycles(root * 2.0)
    harm3 = whole_cycles(root * 3.0)
    spin_hz = whole_cycles(4.0)
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        whir = 0.75 + 0.25 * math.sin(TWO_PI * spin_hz * t)
        out[n] = (
            0.55 * math.sin(TWO_PI * root * t)
            + 0.28 * math.sin(TWO_PI * harm2 * t + 0.4)
            + 0.14 * math.sin(TWO_PI * harm3 * t + 0.9)
        ) * whir
    return normalize_to_peak(out)


def bellows_work(variant: int) -> list[float]:
    rng = seeded("bellows_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    air = seamless_band_noise(rng, count, 750.0 + variant * 60.0, 1.1)
    creak_f = whole_cycles(140.0 if variant == 1 else 152.0)
    cycle = 1.5  # 2 strokes per 3.0 s loop
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        dt = t % cycle
        whoosh_env = math.sin(math.pi * min(1.0, dt / 0.85)) ** 1.5 if dt < 0.85 else 0.0
        creak_env = math.exp(-dt * 12.0) * 0.12
        out[n] = 0.85 * whoosh_env * air[n] + creak_env * math.sin(TWO_PI * creak_f * dt)
    return normalize_to_peak(out)


def grinder_work(variant: int) -> list[float]:
    rng = seeded("grinder_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    grit = seamless_band_noise(rng, count, 950.0 + variant * 80.0, 1.6)
    rumble = seamless_noise_bed(rng, count, 190.0)
    cycle = 1.0  # 3 revolutions per 3.0 s loop
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        dt = t % cycle
        grind_mod = 0.55 + 0.45 * math.sin(TWO_PI * dt / cycle)
        crunch_env = math.exp(-((dt - 0.25) ** 2) / 0.015) + math.exp(-((dt - 0.72) ** 2) / 0.015)
        out[n] = (0.55 * grit[n] * (0.4 + 0.6 * crunch_env) + 0.45 * rumble[n]) * grind_mod
    return normalize_to_peak(out)


def pump_work(variant: int) -> list[float]:
    rng = seeded("pump_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    water = seamless_band_noise(rng, count, 620.0, 1.5)
    cycle = 1.5  # 2 pump strokes per 3.0 s loop
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        dt = t % cycle
        glug = 0.0
        if dt < 0.28:
            f = 160.0 + 260.0 * (dt / 0.28)
            env = (1.0 - math.exp(-dt * 80.0)) * math.exp(-dt * 10.0)
            glug = 0.65 * env * math.sin(TWO_PI * f * dt)
        stroke = 0.4 * water[n] * (0.4 + 0.6 * math.sin(math.pi * min(1.0, dt / 1.1))) if dt < 1.1 else 0.12 * water[n]
        out[n] = glug + stroke
    return normalize_to_peak(out)


def distillation_chamber_work(variant: int) -> list[float]:
    rng = seeded("distillation_chamber_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    vapor = seamless_band_noise(rng, count, 780.0 + variant * 55.0, 1.4)
    simmer = seamless_noise_bed(rng, count, 150.0)
    drone_f = whole_cycles(110.0 + variant * 6.0)
    out = [0.0] * count
    # Gentle simmering bubbles wrapped seamlessly across the 3.0 s loop
    bubbles = [
        (0.18 + variant * 0.05, 520.0, 0.09),
        (0.74 + variant * 0.04, 640.0, 0.08),
        (1.32 + variant * 0.06, 580.0, 0.09),
        (1.96 + variant * 0.03, 700.0, 0.07),
        (2.48 + variant * 0.05, 550.0, 0.08),
    ]
    for n, t in enumerate(t_axis):
        bubble_sum = 0.0
        for bt, bf, bw in bubbles:
            dt = (t - bt) % LOOP_SECONDS
            if dt < bw:
                env = math.sin(math.pi * (dt / bw))
                f = bf + 190.0 * (dt / bw)
                bubble_sum += 0.35 * env * math.sin(TWO_PI * f * dt)
        out[n] = 0.45 * vapor[n] + 0.35 * simmer[n] + 0.25 * math.sin(TWO_PI * drone_f * t) + bubble_sum
    return normalize_to_peak(out)


def centrifuge_work(variant: int) -> list[float]:
    rng = seeded("centrifuge_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    whir = seamless_band_noise(rng, count, 480.0 + variant * 40.0, 1.8)
    hum_f = whole_cycles(96.0 + variant * 4.0)
    overtone_f = whole_cycles(192.0 + variant * 8.0)
    cycle = 0.5  # 6 revolutions per 3.0 s loop
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        dt = t % cycle
        bearing = 0.80 + 0.20 * math.sin(TWO_PI * dt / cycle)
        hum = 0.50 * math.sin(TWO_PI * hum_f * t) + 0.22 * math.sin(TWO_PI * overtone_f * t)
        out[n] = (0.55 * whir[n] + 0.45 * hum) * bearing
    return normalize_to_peak(out)


def maceration_vessel_work(variant: int) -> list[float]:
    # The seed keeps the original event name so the generated waveform stays byte-identical after the rename.
    rng = seeded("digestion_vessel_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    simmer = seamless_noise_bed(rng, count, 175.0 + variant * 15.0)
    steep = seamless_band_noise(rng, count, 520.0 + variant * 35.0, 1.5)
    drone_f = whole_cycles(88.0 + variant * 5.0)
    cycle = 1.0  # 3 gentle agitator revolutions per 3.0 s loop
    bubbles = [
        (0.14 + variant * 0.04, 340.0, 0.11),
        (0.62 + variant * 0.05, 410.0, 0.10),
        (1.18 + variant * 0.04, 360.0, 0.12),
        (1.75 + variant * 0.03, 450.0, 0.09),
        (2.26 + variant * 0.05, 380.0, 0.11),
        (2.74 + variant * 0.03, 430.0, 0.10),
    ]
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        dt = t % cycle
        stir = 0.80 + 0.20 * math.sin(TWO_PI * dt / cycle)
        b_sum = 0.0
        for bt, bf, bw in bubbles:
            bdt = (t - bt) % LOOP_SECONDS
            if bdt < bw:
                env = math.sin(math.pi * (bdt / bw))
                f = bf + 160.0 * (bdt / bw)
                b_sum += 0.36 * env * math.sin(TWO_PI * f * bdt)
        out[n] = (0.45 * simmer[n] + 0.35 * steep[n] + 0.20 * math.sin(TWO_PI * drone_f * t)) * stir + b_sum
    return normalize_to_peak(out)


def pelican_work(variant: int) -> list[float]:
    rng = seeded("pelican_work", variant)
    count = round(SAMPLE_RATE * LOOP_SECONDS)
    t_axis = time_axis(count)
    circ = seamless_noise_bed(rng, count, 210.0 + variant * 18.0)
    glass_air = seamless_band_noise(rng, count, 860.0 + variant * 45.0, 1.8)
    hum_f = whole_cycles(130.81 if variant == 1 else 138.59)
    droplets = [
        (0.22 + variant * 0.04, 620.0, 0.08),
        (0.68 + variant * 0.05, 740.0, 0.07),
        (1.14 + variant * 0.03, 680.0, 0.08),
        (1.66 + variant * 0.04, 790.0, 0.07),
        (2.18 + variant * 0.05, 650.0, 0.09),
        (2.64 + variant * 0.03, 720.0, 0.08),
    ]
    out = [0.0] * count
    for n, t in enumerate(t_axis):
        swirl = 0.78 + 0.22 * math.sin(TWO_PI * whole_cycles(0.67) * t)
        d_sum = 0.0
        for dt0, df, dw in droplets:
            ddt = (t - dt0) % LOOP_SECONDS
            if ddt < dw:
                env = math.sin(math.pi * (ddt / dw))
                f = df + 240.0 * (ddt / dw)
                d_sum += 0.34 * env * math.sin(TWO_PI * f * ddt)
        hum = 0.22 * math.sin(TWO_PI * hum_f * t) + 0.09 * math.sin(TWO_PI * (hum_f * 2.0) * t)
        out[n] = (0.42 * circ[n] + 0.30 * glass_air[n] + hum) * swirl + d_sum
    return normalize_to_peak(out)


EVENTS = {
    "heater_work": heater_work,
    "mercurial_heater_work": mercurial_heater_work,
    "calcination_kiln_work": calcination_kiln_work,
    "crystallizer_work": crystallizer_work,
    "collector_deposit": collector_deposit,
    "boiler_work": boiler_work,
    "steam_engine_work": steam_engine_work,
    "mercurial_engine_work": mercurial_engine_work,
    "bellows_work": bellows_work,
    "grinder_work": grinder_work,
    "pump_work": pump_work,
    "distillation_chamber_work": distillation_chamber_work,
    "centrifuge_work": centrifuge_work,
    "maceration_vessel_work": maceration_vessel_work,
    "pelican_work": pelican_work,
}


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate procedural apparatus sounds for Theurgy.")
    parser.add_argument("events", nargs="*", help="Event names to generate (default: all)")
    args = parser.parse_args()

    selected = args.events if args.events else list(EVENTS.keys())
    for name in selected:
        if name not in EVENTS:
            raise SystemExit(f"Unknown event '{name}'. Available: {', '.join(EVENTS)}")
        fn = EVENTS[name]
        for variant in range(1, VARIANT_COUNT + 1):
            samples = fn(variant)
            to_ogg(samples, SOUNDS_DIR / f"{name}{variant}.ogg")


if __name__ == "__main__":
    main()
