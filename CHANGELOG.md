# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2024-10-05

### Added
- Initial release of Face Detection & Liveliness Library
- Real-time face detection with Google ML Kit integration
- Blink-based liveliness detection to prevent spoofing
- Comprehensive face validation including:
  - Face pose validation (yaw, pitch angles)
  - Facial landmark detection and validation
  - Face clipping/boundary detection with IOD-normalized thresholds
  - Face contour visualization overlay
- Configurable detection parameters via `FaceDetectionConfig`
- Support for both live camera feed and captured image validation
- Thread-safe singleton pattern implementation
- Sample application demonstrating all features
- Comprehensive documentation and API reference

### Core Components
- `FaceDetectionLib` - Main API entry point
- `FaceDetector` - Core face validation logic
- `LivelinessDetector` - Blink-based liveliness checking
- `BlinkDetector` - Eye state analysis with EAR fallback
- `FaceContourOverlayView` - Customizable face contour visualization
- `FaceDetectionConfig` - Flexible configuration system

### Features
- **Face Detection**: Multi-frame face detection with pose validation
- **Liveliness Check**: Blink detection with configurable hold duration
- **Clipping Detection**: Advanced boundary checking with guide view support
- **Real-time Analysis**: Optimized for live camera feed processing
- **Debug Support**: Comprehensive logging with configurable verbosity

### Dependencies
- androidx.camera:* (1.4.2)
- com.google.mlkit:face-detection (16.1.5)
- androidx.core:core (1.13.1)

### Requirements
- Min SDK 24 (Android 7.0)
- Target SDK 34
- Camera permission required
- Front-facing camera recommended for optimal results