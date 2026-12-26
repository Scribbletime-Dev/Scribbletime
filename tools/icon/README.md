# App icon generator

`scribbletime-logo.png` is the logo, drawn by the maintainer: a smiley with mood-coloured rays on a ruled diary page. `make_icon.py` builds every icon file from it:

- adaptive launcher icon: `mipmap-*/ic_launcher_{background,foreground,monochrome}.png`. The script rebuilds the page with extra margin, lifts the drawing off it, and shrinks the drawing to 90% so it stays inside Android's safe zone.
- notification icon: `drawable-*/ic_notification.png` (the drawing only, white)
- store icon (512 px): `fastlane/metadata/android/en-US/images/icon.png` (the logo as drawn)

Run from the project root (needs Pillow). It also writes `icon-check.png` (git-ignored): the original next to the rebuilt icon.

```
python tools/icon/make_icon.py tools/icon/scribbletime-logo.png app/src/main/res fastlane/metadata/android/en-US/images
```

If the page in the logo changes, update the measured values at the top of the script (paper, line and margin colours and positions).
