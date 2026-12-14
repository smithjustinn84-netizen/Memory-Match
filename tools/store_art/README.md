# README screenshots and store art

`screenshots/*.png`, `screenshots/hero.jpg` and `store/*` are all built from iOS simulator
captures by `compose_art.py`. The hero and store graphics put the real screens on the app's
felt with the bundled Fraunces and Inter, so they never show card backs or features the game
doesn't have. Refresh them whenever the look changes.

```bash
python3 tools/store_art/compose_art.py --raw /tmp/captures                 # write into the repo
python3 tools/store_art/compose_art.py --raw /tmp/captures --out /tmp/art  # preview first
python3 tools/store_art/compose_art.py --raw /tmp/captures --only readme   # README shots only
```

Requirements: Pillow (`python3 -m venv /tmp/venv && /tmp/venv/bin/pip install pillow`).

## Captures

Build the debug app for the simulator (`./mm.py build ios`), launch it on one iPhone, run
`tools/store_art/capture.sh <udid> /tmp/captures --prepare`, then save each screen with
`capture.sh <udid> /tmp/captures <name>`:

| name | what to show |
|---|---|
| `start` | the lobby, Casual Player and Time Attack selected |
| `game` | a fresh 4x4 board after the peek, all backs down |
| `match` | two pairs cleared, one card face up, a dealer line and the 2x combo |
| `heat` | Heat Mode mid-run: ember felt and a high combo |
| `results` | the Game Complete receipt after a Heat run, ideally with a new high score |
| `settings` | the top of Settings with the card back and symbol pickers |
| `high-scores` | Time Attack, Casual Player, with at least three scores listed |
| `shop` | the top of the Shop |

For the lobby, use the simulator release build (`./mm.py build ios --release`) to keep the debug menu out of the image.
Use the Classic Oxblood back (Settings) so the shots show the default look. For `match`,
`heat` and `results`, turn on memory peek, capture the board during the countdown to learn
the layout, then flip pairs quickly: three matches in a row start Heat Mode. The dealer line
lasts only a few seconds, so capture right after the flip and check the text is complete.
`capture.sh <udid> /tmp/captures --clear` restores the status bar afterwards.

## Outputs

| file | size | notes |
|---|---|---|
| `screenshots/<name>.png` | 540 wide | README grid; height follows the device |
| `screenshots/hero.jpg` | 1600x900 | README banner |
| `store/play_feature_graphic.png` | 1024x500 | Google Play feature graphic, no alpha |
| `store/promo_heat_mode.jpg` | 1600x900 | Heat Mode promo |

After a refresh, update the README alt texts to describe the new shots.
