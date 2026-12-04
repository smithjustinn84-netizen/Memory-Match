# Audio assets

The sound effects and music in `shared/core/src/commonMain/composeResources/files/*.m4a` were
generated with [fal.ai](https://fal.ai): the effects in `a3899d84` (2026-12-02), the music and the
Heat stingers in `45552aa8` and `9484861f` (2026-12-03).

At runtime the match sound climbs in pitch with the combo, and flips and deals vary slightly in
pitch (`sharedUI/.../services/AudioPitch.kt`). Music fades in and out through `MusicFader`.

The earlier synthesised set came from `generate_sfx.py`
([ADR 0001](../../docs/adr/0001-synthesised-sound-effects.md)). The script was removed once
nothing shipped used it; it is still in history at `b74d2415`.
