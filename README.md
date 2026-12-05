# ProCam X — Manual Camera

Android Camera2 manual camera app with an AMOLED dark interface.

## Included in V1
- Live rear-camera preview
- Auto / manual exposure mode
- ISO control using the device-reported sensitivity range
- Shutter-speed control using the device-reported exposure-time range
- Manual focus distance when supported by the lens
- Auto, Daylight and Cloudy white balance
- Flash toggle
- JPEG photo capture saved to DCIM/ProCamX
- Landscape pro-control panel

## Build APK
Open the Actions tab, select **Android Debug APK**, then download the **ProCam-X-debug** artifact from a successful run.

## Hardware compatibility
True manual ISO and shutter require Camera2 MANUAL_SENSOR support. Manual focus requires a focus-capable lens. Controls are clamped to reported hardware ranges.

## Planned next features
RAW/DNG, histogram, zebra exposure warnings, focus peaking, video recording, lens switching, exposure compensation dial, and a gallery.

This is an initial V1 implementation. Build and test on a physical Android device before relying on it for photography.
