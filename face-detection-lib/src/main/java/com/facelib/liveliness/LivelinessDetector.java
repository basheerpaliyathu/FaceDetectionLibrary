package com.facelib.liveliness;

import com.google.mlkit.vision.face.Face;

public class LivelinessDetector {

    private static LivelinessDetector instance;

    private BlinkDetector blinkDetector = new BlinkDetector();
    private static final long BLINK_HOLD_MS = 5_000; // 5 seconds
    private volatile boolean blinkHeld = false;
    private volatile long blinkHeldUntilMs = 0L;

    public static LivelinessDetector getInstance(){
        if (instance == null){
            instance = new LivelinessDetector();
        }
        return instance;
    }

    public void detectLiveness(Face face, LivelinessListener livelinessListener) {

        if (!hasValidBlink()) {
            boolean blinkedNow = blinkDetector.update(face);
            if (!blinkedNow) {
                livelinessListener.onLivenessFailed("Please Blink eye to Enable Capture");
                return;
            }

            markBlinkDetected(); // First time we see a blink -> arm the hold
        }

        livelinessListener.onLivenessDetected();
    }

    private boolean hasValidBlink() {
        return blinkHeld && android.os.SystemClock.elapsedRealtime() < blinkHeldUntilMs;
    }

    private void markBlinkDetected() {
        blinkHeld = true;
        blinkHeldUntilMs = android.os.SystemClock.elapsedRealtime() + BLINK_HOLD_MS;
    }

    public void resetBlinkHold() {
        blinkHeld = false;
        blinkHeldUntilMs = 0L;
    }
}