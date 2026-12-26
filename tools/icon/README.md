# App icon generator

`scribbletime-logo-transparent.png` is the logo, drawn by the maintainer: a smiley with mood-coloured rays, on a transparent background. `make_icon.py` builds every icon file from it:

- adaptive launcher icon: `mipmap-*/ic_launcher_{background,foreground,monochrome}.png`. The script draws the ruled diary page as the background layer and fits the drawing inside Android's safe zone.
- notification icon: `drawable-*/ic_notification.png` (the drawing only, white)
- top bar mark: `drawable-nodpi/logo_mark.png` (shown left of the title in the main tabs top bar)
- store icon (512 px): `fastlane/metadata/android/en-US/images/icon.png`

`scribbletime-logo.png` is the earlier version of the logo, drawn on the page; the page measurements in the script come from it.

Run from the project root (needs Pillow). It also writes `icon-check.png` (git-ignored).

```
python tools/icon/make_icon.py tools/icon/scribbletime-logo-transparent.png app/src/main/res fastlane/metadata/android/en-US/images
```
