<!--
SPDX-FileCopyrightText: 2026 klikli-dev

SPDX-License-Identifier: MIT
-->

# Procedural Apparatus Sounds

`generate_sounds.py` synthesizes the procedural sound effects for Theurgy's multiblock apparatus using only the Python standard library, and encodes them to Ogg Vorbis with FFmpeg. Files are written to `src/main/resources/assets/theurgy/sounds/apparatus/`.

## Usage

From the repository root:

```bash
python tools/sounds/generate_sounds.py                  # generate all apparatus sounds
python tools/sounds/generate_sounds.py heater boiler    # generate only specific events
```

Requires `ffmpeg` on `PATH`. After regenerating files, run `./gradlew runData` so `sounds.json` stays in sync.

## Design

- Synthesis at 44100 Hz, 16-bit mono, normalized to -3.0 dBFS.
- Working loops are exactly 3.0 s (`whole_cycles` frequencies + modulo-wrapped events) so OpenAL loops them sample-accurately without clicks.
- Encoding: `ffmpeg -c:a libvorbis -q:a 5 -ar 44100 -ac 1`.
