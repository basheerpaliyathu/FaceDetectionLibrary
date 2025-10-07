# Android Face Detection & Liveliness Library

A comprehensive Android library for real-time face detection and liveliness checking using Google ML Kit. Perfect for identity verification, selfie capture, and biometric applications.

## Features

- 🎯 **Real-time face detection** with pose validation
- 👁️ **Blink-based liveliness detection** to prevent spoofing
- 📐 **Face positioning validation** (clipping, orientation, landmarks)
- 🎨 **Face contour visualization** with customizable overlay
- ⚡ **High performance** with optimized ML Kit integration
- 🔧 **Configurable thresholds** for different use cases
- 📱 **Easy integration** with simple API

## Installation

### Step 1: Add JitPack repository

Add JitPack to your project's `build.gradle` (Project level):

```gradle
allprojects {
    repositories {
        google()
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

### Step 2: Add dependency

Add the library to your app's `build.gradle`:

```gradle
dependencies {
    implementation 'com.github.basheerpaliyathu:FaceDetectionLibrary:1.0.0'
    
    // Required dependencies
    implementation 'androidx.camera:camera-core:1.4.2'
    implementation 'androidx.camera:camera-camera2:1.4.2'
    implementation 'androidx.camera:camera-lifecycle:1.4.2'
    implementation 'androidx.camera:camera-view:1.4.2'
    implementation 'com.google.mlkit:face-detection:16.1.5'
}
```

### Step 3: Add permissions

Add camera permission to your `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera" android:required="true" />
<uses-feature android:name="android.hardware.camera.front" android:required="false" />
```

## Quick Start

### 1. Initialize the library

```java
// Basic initialization
FaceDetectionLib.initialize();

// Or with custom configuration
FaceDetectionConfig config = new FaceDetectionConfig.Builder()
    .setLivenessRequired(true)
    .setDebugLogsEnabled(true)
    .setYawThreshold(15.0f)
    .setPitchThresholds(15.0f, -15.0f)
    .build();
FaceDetectionLib.initialize(config);
```

### 2. Set up your layout

```xml
<RelativeLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <!-- Camera Preview -->
    <androidx.camera.view.PreviewView
        android:id="@+id/camera_preview"
        android:layout_width="match_parent"
        android:layout_height="match_parent" />

    <!-- Optional: Face Guide -->
    <ImageView
        android:id="@+id/face_guide"
        android:layout_width="300dp"
        android:layout_height="300dp"
        android:layout_centerInParent="true" />

    <!-- Face Contour Overlay -->
    <com.facelib.ui.FaceContourOverlayView
        android:id="@+id/face_contour_overlay"
        android:layout_width="match_parent"
        android:layout_height="match_parent" />

    <!-- Status Text -->
    <TextView
        android:id="@+id/status_text"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_centerHorizontal="true"
        android:layout_marginTop="64dp" />

</RelativeLayout>
```

### 3. Implement face detection

```java
public class FaceDetectionActivity extends AppCompatActivity {
    
    private ImageAnalysis imageAnalysis;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // ... setup camera and UI
        
        // Set up image analysis for live detection
        imageAnalysis.setAnalyzer(cameraExecutor, this::analyzeLiveImage);
    }
    
    private void analyzeLiveImage(@NonNull ImageProxy imageProxy) {
        InputImage image = InputImage.fromMediaImage(
            imageProxy.getImage(),
            imageProxy.getImageInfo().getRotationDegrees()
        );

        FaceDetectionLib.detectLiveFace(
            image,
            cameraPreview,       // PreviewView
            faceGuide,           // Optional guide view
            faceContourOverlay,  // Optional contour overlay
            imageProxy,          // For cleanup
            new FaceDetectionLib.FaceDetectionCallback() {
                @Override
                public void onFaceDetected(Face face, boolean isLive) {
                    runOnUiThread(() -> {
                        if (isLive) {
                            statusText.setText("Ready to capture!");
                            captureButton.setEnabled(true);
                        } else {
                            statusText.setText("Please blink to verify liveliness");
                        }
                    });
                }

                @Override
                public void onValidationFailed(String reason) {
                    runOnUiThread(() -> {
                        statusText.setText(reason);
                        captureButton.setEnabled(false);
                    });
                }

                @Override
                public void onCapturedImageValidated(Face face, boolean isValid) {
                    // Handle captured image validation
                }
            }
        );
    }
}
```

## API Reference

### FaceDetectionLib

Main entry point for the library.

#### Methods

| Method | Description |
|--------|-------------|
| `initialize()` | Initialize with default configuration |
| `initialize(FaceDetectionConfig)` | Initialize with custom configuration |
| `detectLiveFace(...)` | Analyze live camera feed |
| `validateCapturedImage(...)` | Validate a captured image |
| `resetLiveliness()` | Reset liveliness detection state |
| `getConfig()` | Get current configuration |

#### FaceDetectionCallback

```java
public interface FaceDetectionCallback {
    void onFaceDetected(Face face, boolean isLive);
    void onCapturedImageValidated(Face face, boolean isValid);
    void onValidationFailed(String reason);
}
```

### FaceDetectionConfig

Configuration builder for customizing detection behavior.

#### Configuration Options

| Option | Default | Description |
|--------|---------|-------------|
| `yawThreshold` | 20.0f | Maximum head rotation left/right (degrees) |
| `pitchThresholdUp` | 20.0f | Maximum head tilt up (degrees) |
| `pitchThresholdDown` | -20.0f | Maximum head tilt down (degrees) |
| `minRequiredLandmarks` | 5 | Minimum facial landmarks required |
| `screenMarginSide` | 0.10f | Screen edge margin (10%) |
| `screenMarginTop` | 0.06f | Screen top/bottom margin (6%) |
| `eyeClearanceThreshold` | 0.20f | Eye clipping detection threshold |
| `livenessRequired` | false | Enable blink-based liveliness |
| `blinkHoldDurationMs` | 5000 | How long blink validation lasts |
| `debugLogsEnabled` | false | Enable debug logging |

#### Example Configuration

```java
FaceDetectionConfig config = new FaceDetectionConfig.Builder()
    .setYawThreshold(15.0f)                    // Stricter head rotation
    .setPitchThresholds(15.0f, -15.0f)        // Stricter head tilt
    .setMinRequiredLandmarks(6)               // More landmarks required
    .setScreenMargins(0.15f, 0.08f)           // Larger margins
    .setLivenessRequired(true)                // Enable liveliness
    .setBlinkHoldDuration(3000)               // 3 second blink hold
    .setDebugLogsEnabled(BuildConfig.DEBUG)   // Debug in dev builds
    .build();
```

## Advanced Usage

### Custom Face Guide

Create custom face positioning guides:

```xml
<!-- Oval guide -->
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="oval">
    <stroke android:width="3dp" 
            android:color="#FFFFFF"
            android:dashWidth="10dp" 
            android:dashGap="5dp" />
</shape>

<!-- Rectangular guide -->
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <stroke android:width="2dp" android:color="#00FF00" />
    <corners android:radius="20dp" />
</shape>
```

### Custom Face Contour Overlay

Customize the face contour visualization:

```java
FaceContourOverlayView overlay = findViewById(R.id.face_contour_overlay);

// Create custom paint
Paint customPaint = new Paint();
customPaint.setColor(Color.BLUE);
customPaint.setStrokeWidth(2.0f);
customPaint.setStyle(Paint.Style.STROKE);

// Note: Custom paint setup would require extending FaceContourOverlayView
```

### Captured Image Validation

Validate images after capture:

```java
// After capturing an image
ImageCapture.takePicture(outputOptions, executor, new ImageCapture.OnImageSavedCallback() {
    @Override
    public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
        try {
            InputImage image = InputImage.fromFilePath(context, output.getSavedUri());
            
            FaceDetectionLib.validateCapturedImage(
                image,
                cameraPreview,
                faceGuide,
                null, // No overlay needed for captured images
                new FaceDetectionLib.FaceDetectionCallback() {
                    @Override
                    public void onCapturedImageValidated(Face face, boolean isValid) {
                        if (isValid) {
                            // Image is valid, proceed with upload/processing
                        } else {
                            // Image failed validation, retry capture
                        }
                    }
                    
                    // ... other callback methods
                }
            );
        } catch (IOException e) {
            // Handle error
        }
    }
});
```

## Error Handling

Common validation failure reasons:

| Message | Cause | Solution |
|---------|-------|----------|
| "No faces detected" | No face in frame | Guide user to position face in frame |
| "Multiple faces detected" | Multiple people | Ensure only one person in frame |
| "Couldn't detect face details" | Poor lighting/quality | Improve lighting conditions |
| "Please face the camera directly" | Head pose off | Guide user to look straight |
| "Please make sure your entire face is inside the frame" | Face clipped | Adjust camera distance/position |
| "Please blink to enable capture" | Liveliness check | User needs to blink |

## Performance Tips

1. **Camera Resolution**: Use appropriate resolution for your use case
```java
imageAnalysis = new ImageAnalysis.Builder()
    .setTargetResolution(new Size(640, 480))  // Lower resolution for better performance
    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
    .build();
```

2. **Frame Processing**: Skip frames if processing is slow
```java
private long lastProcessTime = 0;
private static final long PROCESS_INTERVAL_MS = 100; // Process every 100ms

private void analyzeLiveImage(@NonNull ImageProxy imageProxy) {
    long currentTime = System.currentTimeMillis();
    if (currentTime - lastProcessTime < PROCESS_INTERVAL_MS) {
        imageProxy.close();
        return;
    }
    lastProcessTime = currentTime;
    
    // ... process image
}
```

3. **Memory Management**: Always close ImageProxy
```java
// FaceDetectionLib automatically closes ImageProxy when provided
FaceDetectionLib.detectLiveFace(image, preview, guide, overlay, imageProxy, callback);
```

## Troubleshooting

### Common Issues

**Issue**: Face detection not working
- Check camera permissions
- Ensure proper lighting
- Verify camera is front-facing
- Check ML Kit dependencies

**Issue**: Liveliness detection too sensitive
- Adjust blink thresholds in configuration
- Increase `blinkHoldDurationMs`
- Check for proper eye detection

**Issue**: Face clipping detection false positives
- Adjust margin thresholds
- Check guide view positioning
- Verify camera preview aspect ratio

### Debug Mode

Enable debug logging to troubleshoot:

```java
FaceDetectionConfig config = new FaceDetectionConfig.Builder()
    .setDebugLogsEnabled(true)
    .build();
FaceDetectionLib.initialize(config);

// Check logs with tag "FaceDetectionLib_*"
```

## Sample Project

Check out the complete sample app in the `sample-app` module for a working implementation.

To run the sample:
1. Clone this repository
2. Open in Android Studio
3. Run the `sample-app` module
4. Grant camera permissions
5. Try both basic and liveliness detection modes

## Requirements

- **Min SDK**: 24 (Android 7.0)
- **Target SDK**: 34
- **Compile SDK**: 35
- **Java**: 8+

## Dependencies

- androidx.camera:* (1.4.2+)
- com.google.mlkit:face-detection (16.1.5+)
- androidx.core:core (1.13.1+)

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

### Development Setup

1. Fork the repository
2. Clone your fork
3. Create a feature branch
4. Make your changes
5. Add tests if applicable
6. Submit a pull request

## License

```
MIT License

Copyright (c) 2024 Your Name

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## Support

For questions and support:
- 📧 Open an issue on GitHub
- 📖 Check the sample app for examples
- 💬 Review the troubleshooting section

---

Made with ❤️ for the Android community