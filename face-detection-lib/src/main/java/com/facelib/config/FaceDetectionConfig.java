package com.facelib.config;

public class FaceDetectionConfig {
    
    // Face pose thresholds
    public float yawThreshold = 20.0f;         // degrees
    public float pitchThresholdUp = 20.0f;     // degrees  
    public float pitchThresholdDown = -20.0f;  // degrees
    
    // Landmark detection requirements
    public int minRequiredLandmarks = 5;
    
    // Clipping detection margins
    public float screenMarginSide = 0.10f;     // 10% left/right margin
    public float screenMarginTop = 0.06f;      // 6% top/bottom margin
    public float guideMarginSide = 0.07f;      // 7% left/right margin inside guide
    public float guideMarginTop = 0.05f;       // 5% top/bottom margin inside guide
    public float minMarginPixels = 20f;        // minimum margin in pixels
    
    // Eye clearance threshold for clipping detection
    public float eyeClearanceThreshold = 0.20f; // IOD-normalized threshold
    
    // Liveliness settings
    public boolean livenessRequired = false;
    public long blinkHoldDurationMs = 5000;    // 5 seconds
    
    // Debug settings
    public boolean debugLogsEnabled = false;
    
    public static class Builder {
        private FaceDetectionConfig config = new FaceDetectionConfig();
        
        public Builder setYawThreshold(float yawThreshold) {
            config.yawThreshold = yawThreshold;
            return this;
        }
        
        public Builder setPitchThresholds(float up, float down) {
            config.pitchThresholdUp = up;
            config.pitchThresholdDown = down;
            return this;
        }
        
        public Builder setMinRequiredLandmarks(int minLandmarks) {
            config.minRequiredLandmarks = minLandmarks;
            return this;
        }
        
        public Builder setScreenMargins(float side, float top) {
            config.screenMarginSide = side;
            config.screenMarginTop = top;
            return this;
        }
        
        public Builder setGuideMargins(float side, float top) {
            config.guideMarginSide = side;
            config.guideMarginTop = top;
            return this;
        }
        
        public Builder setMinMarginPixels(float pixels) {
            config.minMarginPixels = pixels;
            return this;
        }
        
        public Builder setEyeClearanceThreshold(float threshold) {
            config.eyeClearanceThreshold = threshold;
            return this;
        }
        
        public Builder setLivenessRequired(boolean required) {
            config.livenessRequired = required;
            return this;
        }
        
        public Builder setBlinkHoldDuration(long durationMs) {
            config.blinkHoldDurationMs = durationMs;
            return this;
        }
        
        public Builder setDebugLogsEnabled(boolean enabled) {
            config.debugLogsEnabled = enabled;
            return this;
        }
        
        public FaceDetectionConfig build() {
            return config;
        }
    }
}