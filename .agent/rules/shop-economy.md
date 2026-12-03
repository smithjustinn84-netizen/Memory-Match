---
trigger: model_decision
description: Used when adding or repricing a shop item (card back, card face, feature) or changing payouts
---

# Shop Economy

Shop items are defined in `shared/core/src/commonMain/composeResources/files/shop_items.json` (types `THEME`, `CARD_SKIN`, `FEATURE`). Card backs need a matching `CardBackTheme` and card faces a `CardSymbolTheme` in `domain/models/CardTheme.kt`.

## Price tiers

| Tier | Examples | Price |
| :--- | :--- | :--- |
| Free | Classic back and face | 0 |
| Standard | Colour variants, Minimal face | 400 |
| Premium | Pattern backs, Traditional/Court/Poker faces, Four Color Deck | 800 |
| Special | Elegant face, Heat Shield | 1200-1500 |
| Luxury | Filigree, Ember, Botanical, Celestial backs; Third Eye | 2000 |

New items should fit an existing tier. A simple colour variant is Standard.

## Payout baseline
- Casual pays roughly 90-100 chips a game for an average player, so Standard costs about four games and Luxury about twenty.
- Current payouts come from `ScoringConfig` (`pointsPerChip`, `payoutMultipliers`, `dailyChallengeChips`). The simulated numbers are in [docs/balance/current.md](../../docs/balance/current.md); regenerate them after changing `ScoringConfig` or `ScoringCalculator` (command in [docs/balance/README.md](../../docs/balance/README.md)).
- New gameplay features are out of scope; only cosmetic items and balance changes.
