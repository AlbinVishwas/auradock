#!/bin/zsh
# Rebuilds docs/store/assets/feature-graphic-1024x500.png from feature-graphic.html (headless Chrome), then drops the alpha channel.
# Needs Google Chrome and swift (both on the Mac); installs nothing.
set -e
here="${0:A:h}"
out="$here/../assets/feature-graphic-1024x500.png"
tmp="$(mktemp -d)"
"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --disable-gpu --hide-scrollbars \
  --allow-file-access-from-files --force-device-scale-factor=1 --window-size=1024,500 \
  --screenshot="$tmp/raw.png" "file://$here/feature-graphic.html" >/dev/null 2>&1
swift "$here/flatten.swift" "$tmp/raw.png" "$out"
rm -rf "$tmp"
sips -g pixelWidth -g pixelHeight -g hasAlpha "$out" | tail -3
