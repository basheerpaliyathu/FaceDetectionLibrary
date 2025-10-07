package com.facelib;

import android.view.View;

import androidx.camera.core.ImageProxy;
import androidx.camera.view.PreviewView;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.facelib.config.FaceDetectionConfig;
import com.facelib.detection.FaceDetector;
import com.facelib.detection.FaceDetectionListener;
import com.facelib.liveliness.LivelinessDetector;
import com.facelib.liveliness.LivelinessListener;
import com.facelib.ui.FaceContourOverlayView;
import com.facelib.utils.LogUtils;

/**
 * Main entry point for the Face Detection Library
 * 
 * Features:
 * - Real-time face detection with pose validation
 * - Face landmark detection and validation
 * - Face clipping/boundary detection
 * - Blink-based liveliness detection
 * - Face contour visualization
 * 
 * Usage:
 * 1. Initialize with configuration: FaceDetectionLib.initialize(config)
 * 2. For live detection: detectLiveFace(image, previewView, guideView, overlayView, callback)
 * 3. For captured image: validateCapturedImage(image, previewView, guideView, overlayView, callback)
 */
public class FaceDetectionLib {
    
    private static FaceDetectionConfig config;
    private static FaceDetector faceDetector;
    private static LivelinessDetector livenessDetector;
    
    /**
     * Initialize the library with configuration
     * Call this once before using any other methods
     */
    public static void initialize(FaceDetectionConfig configuration) {
        config = configuration;
        LogUtils.setDebugEnabled(config.debugLogsEnabled);
        faceDetector = FaceDetector.getInstance();
        livenessDetector = LivelinessDetector.getInstance();
    }
    
    /**
     * Initialize with default configuration
     */
    public static void initialize() {
        initialize(new FaceDetectionConfig.Builder().build());
    }
    
    /**
     * Detect face in live camera feed with optional liveliness check
     * 
     * @param image Input image from camera
     * @param previewView Camera preview view
     * @param guideView Optional guide view for face positioning (can be null)
     * @param overlayView Optional overlay view for face contours (can be null)
     * @param imageProxy Image proxy for cleanup (can be null)
     * @param callback Callback for detection results
     */
    public static void detectLiveFace(
            InputImage image,
            PreviewView previewView,
            View guideView,
            FaceContourOverlayView overlayView,
            ImageProxy imageProxy,
            FaceDetectionCallback callback
    ) {
        ensureInitialized();
        
        faceDetector.runFaceValidationOnImage(image, previewView, guideView, overlayView, imageProxy, 
            new FaceDetectionListener() {
                @Override
                public void onFaceDetected(Face face) {
                    if (!config.livenessRequired) {
                        callback.onFaceDetected(face, true);
                        return;
                    }
                    
                    // Run liveliness detection
                    livenessDetector.detectLiveness(face, new LivelinessListener() {
                        @Override
                        public void onLivenessDetected() {
                            callback.onFaceDetected(face, true);
                        }
                        
                        @Override
                        public void onLivenessFailed(String reason) {
                            callback.onFaceDetected(face, false);
                            callback.onValidationFailed(reason);
                        }
                    });
                }
                
                @Override
                public void onFaceValidationFailed(String reason) {
                    callback.onValidationFailed(reason);
                }
            });
    }
    
    /**
     * Validate a captured image for face detection
     * 
     * @param image Captured image to validate
     * @param previewView Camera preview view
     * @param guideView Optional guide view for face positioning (can be null)
     * @param overlayView Optional overlay view for face contours (can be null)
     * @param callback Callback for validation results
     */
    public static void validateCapturedImage(
            InputImage image,
            PreviewView previewView,
            View guideView,
            FaceContourOverlayView overlayView,
            FaceDetectionCallback callback
    ) {
        ensureInitialized();
        
        faceDetector.runFaceValidationOnImage(image, previewView, guideView, overlayView, null,
            new FaceDetectionListener() {
                @Override
                public void onFaceDetected(Face face) {
                    callback.onCapturedImageValidated(face, true);
                }
                
                @Override
                public void onFaceValidationFailed(String reason) {
                    callback.onCapturedImageValidated(null, false);
                    callback.onValidationFailed(reason);
                }
            });
    }
    
    /**
     * Reset liveliness detection state
     * Call this when restarting camera or when validation fails
     */
    public static void resetLiveliness() {
        ensureInitialized();
        livenessDetector.resetBlinkHold();
    }
    
    /**
     * Get current configuration
     */
    public static FaceDetectionConfig getConfig() {
        return config;
    }
    
    /**
     * Update configuration at runtime
     */
    public static void updateConfig(FaceDetectionConfig newConfig) {
        config = newConfig;
        LogUtils.setDebugEnabled(config.debugLogsEnabled);
    }
    
    private static void ensureInitialized() {
        if (config == null) {
            throw new IllegalStateException("FaceDetectionLib not initialized. Call initialize() first.");
        }
    }
    
    /**
     * Callback interface for face detection results
     */
    public interface FaceDetectionCallback {
        /**
         * Called when face is detected in live feed
         * @param face Detected face
         * @param isLive Whether liveliness check passed (if enabled)
         */
        void onFaceDetected(Face face, boolean isLive);
        
        /**
         * Called when captured image is validated
         * @param face Detected face (null if validation failed)
         * @param isValid Whether validation passed
         */
        void onCapturedImageValidated(Face face, boolean isValid);
        
        /**
         * Called when validation fails
         * @param reason Reason for failure
         */
        void onValidationFailed(String reason);
    }
}