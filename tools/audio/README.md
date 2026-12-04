# Audio assets

The sound effects and music in `shared/core/src/commonMain/composeResources/files/*.m4a` were
generated with [fal.ai](https://fal.ai): the effects in `a3899d84` (2026-12-02), the music and the
Heat stingers in `45552aa8` and `9484861f` (2026-12-03).

## `generate_sfx.py` (superseded)

`generate_sfx.py` (numpy, fixed seeds) synthesised the previous set of effects
([ADR 0001](../../docs/adr/0001-synthesised-sound-effects.md)). It no longer describes the shipped
audio: running it without `--out` **overwrites the fal.ai files**. Use `--out` to audition only.

```bash
python3 tools/audio/generate_sfx.py --out /tmp/sfx   # audition: WAVs, m4a and audition.wav
python3 tools/audio/generate_sfx.py                  # overwrites the shipped effects
python3 tools/audio/generate_sfx.py --only match     # one sound
python3 tools/audio/generate_sfx.py --music          # also trim and level music.m4a
```

Requirements: numpy; `afconvert` (macOS) or `ffmpeg` for AAC; `ffmpeg` for `--music`.

## Mix (script targets)

The script normalised each effect by its loudest 50 ms (short-term RMS), and a limiter held peaks at
-1 dBFS. The script prints each effect's length, RMS against its target, and peak.

| group | sounds | target |
|---|---|---|
| frequent | flip, deal, click, plink | -21 to -19 dB |
| feedback | match, mismatch | -17 to -16 dB |
| stingers | nuts, win, lose, highscore | -15 to -14 dB |
| music | music | -22 LUFS integrated |

At runtime the match sound climbs in pitch with the combo, and flips and deals vary slightly in
pitch (`sharedUI/.../services/AudioPitch.kt`). Music fades in and out through `MusicFader`.
