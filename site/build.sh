#!/usr/bin/env bash
# Assembles the GitHub Pages site into site/_site.
# Screenshots, store art and fonts are copied from where the app keeps them,
# so the site never holds a second copy in version control.
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
out="$root/site/_site"
fonts="$root/sharedUI/src/commonMain/composeResources/font"
licenses="$root/sharedUI/src/commonMain/composeResources/files/licenses"

rm -rf "$out"
mkdir -p "$out/img" "$out/fonts"

cp "$root/site/index.html" "$root/site/style.css" "$out/"
cp "$root/screenshots/"*.png "$root/screenshots/hero.jpg" "$out/img/"
cp "$root/store/promo_heat_mode.jpg" "$out/img/"
cp "$root/androidApp/src/main/ic_launcher-playstore.png" "$out/img/icon.png"

for f in fraunces_bold fraunces_semibold inter_regular inter_medium inter_semibold jetbrains_mono_medium; do
  cp "$fonts/$f.ttf" "$out/fonts/"
done
cp "$licenses/"*-OFL.txt "$out/fonts/"

touch "$out/.nojekyll"
echo "Site assembled in $out"
