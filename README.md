# ProCam X — Manual Camera

Android Camera2 manual camera app with an AMOLED dark interface.

## V1 features
- Live rear-camera preview
- Auto and manual exposure controls
- ISO and shutter-speed controls using device-reported ranges
- Manual focus distance when supported
- Auto, Daylight and Cloudy white balance
- Flash toggle
- JPEG capture saved to DCIM/ProCamX

## HDR and Night scene modes
The app now exposes **HDR** and **Night** shooting modes only when the active camera reports those Camera2 scene modes through `CONTROL_AVAILABLE_SCENE_MODES`. When available, the app requests the camera vendor's built-in scene processing for both preview and still capture. If the camera does not expose a mode, the app reports that it is unavailable instead of pretending to apply it.

These are OEM/device scene modes, not Google's proprietary Pixel HDR+ or Night Sight algorithms. This release does not implement computational multi-frame fusion, RAW/DNG, histogram, zebra, focus peaking, or video recording.

## Build APK
Open Actions → Android Debug APK → latest successful run → download the **ProCam-X-debug** artifact.

## Hardware compatibility
Manual ISO/shutter require Camera2 MANUAL_SENSOR support. Manual focus requires a focus-capable lens. HDR/Night availability varies by camera and manufacturer. Test on a physical Android device.
