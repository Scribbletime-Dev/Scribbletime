# App icon generator

`make_icon.py` builds every icon file from the masks in this folder (cut from the maintainer's smiley drawing):

- adaptive launcher icon: `mipmap-*/ic_launcher_{background,foreground,monochrome}.png`
- notification icon: `drawable-*/ic_notification.png`
- store icon (512 px): `fastlane/metadata/android/en-US/images/icon.png`

Design: ink smiley with rays in mood colours (red, yellow, green) on a ruled diary page with a red margin line.

Run from the project root (needs Pillow):

```
python tools/icon/make_icon.py tools/icon app/src/main/res fastlane/metadata/android/en-US/images
```
