package com.facelib.liveliness;

import android.graphics.PointF;

import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceContour;
import com.facelib.utils.LogUtils;

import java.util.List;

public class BlinkDetector {
    // Prob thresholds (use hysteresis to avoid jitter)
    private static final float EYE_CLOSED_THRESH = 0.30f; // <= closed
    private static final float EYE_OPEN_THRESH   = 0.55f; // >= open

    // Fallback EAR thresholds (if classification not available or NaN)
    private static final float EAR_CLOSED = 0.20f;  // 0.18–0.25 typical
    private static final float EAR_OPEN   = 0.28f;  // must recover above this

    // Smoothing across frames
    private static final int MIN_CLOSED_FRAMES = 2; // ~60–120ms at 30fps
    private static final int MAX_RECOVERY_FRAMES = 10;

    private int closedFrames = 0;
    private int sinceClosed  = 0;
    private int blinkCount   = 0;
    private boolean currentlyClosed = false;

    public int getBlinkCount() { return blinkCount; }
    public void reset() { closedFrames = sinceClosed = blinkCount = 0; currentlyClosed = false; }

    /** Call per frame; returns true if a blink was recognized on this frame. */
    public boolean update(Face face) {
        if (face == null){
            LogUtils.d("liveliness", "face is null");
            return false;
        }

        // 1) Try classification first
        Float lProb = face.getLeftEyeOpenProbability();
        Float rProb = face.getRightEyeOpenProbability();
        boolean haveProbs = lProb != null && !lProb.isNaN() && rProb != null && !rProb.isNaN();

        boolean closedNow;
        if (haveProbs) {
            float both = (lProb + rProb) * 0.5f;
            // hysteresis
            if (!currentlyClosed) {
                closedNow = both <= EYE_CLOSED_THRESH;
            } else {
                closedNow = both <= EYE_OPEN_THRESH; // stay closed until it clearly opens
            }
        } else {
            // 2) Fallback: EAR from contours (works if CONTOUR_MODE_ALL)
            List<PointF> lEye = face.getContour(FaceContour.LEFT_EYE)  != null ? face.getContour(FaceContour.LEFT_EYE).getPoints()  : null;
            List<PointF> rEye = face.getContour(FaceContour.RIGHT_EYE) != null ? face.getContour(FaceContour.RIGHT_EYE).getPoints() : null;
            float ear = avgEAR(lEye, rEye);
            if (Float.isNaN(ear)){
                LogUtils.d("liveliness", "ear is null");
                return false; // nothing to do this frame
            }
            if (!currentlyClosed) {
                closedNow = ear <= EAR_CLOSED;
            } else {
                closedNow = ear <= EAR_OPEN;
            }
        }

        // 3) State machine with smoothing
        if (closedNow) {
            closedFrames++;
            sinceClosed = 0;
            if (!currentlyClosed && closedFrames >= MIN_CLOSED_FRAMES) {
                currentlyClosed = true; // mark as closed
            }
            LogUtils.d("liveliness", "closed Now");
            return false;
        } else {
            // eye is open on this frame
            if (currentlyClosed) {
                sinceClosed++;
                // blink recognized when we see reopening within max window
                if (sinceClosed <= MAX_RECOVERY_FRAMES) {
                    blinkCount++;
                    currentlyClosed = false;
                    closedFrames = 0;
                    sinceClosed = 0;
                    LogUtils.d("liveliness", "blink recognized");
                    return true; // blink fired
                } else {
                    // timeout; drop the event
                    currentlyClosed = false;
                    closedFrames = 0;
                    sinceClosed = 0;
                }
            }
            closedFrames = 0;
            return false;
        }
    }

    // ---------- EAR helper (fallback) ----------
    private static float avgEAR(List<PointF> left, List<PointF> right) {
        float el = ear(left);
        float er = ear(right);
        if (Float.isNaN(el) && Float.isNaN(er)) return Float.NaN;
        if (Float.isNaN(el)) return er;
        if (Float.isNaN(er)) return el;
        return (el + er) * 0.5f;
    }
    private static float ear(List<PointF> eyePts) {
        if (eyePts == null || eyePts.size() < 6) return Float.NaN;
        PointF leftMost = eyePts.get(0), rightMost = eyePts.get(0), topMost = eyePts.get(0), botMost = eyePts.get(0);
        for (PointF p : eyePts) {
            if (p.x < leftMost.x)  leftMost  = p;
            if (p.x > rightMost.x) rightMost = p;
            if (p.y < topMost.y)   topMost   = p;
            if (p.y > botMost.y)   botMost   = p;
        }
        float w = dist(leftMost, rightMost);
        float h = dist(topMost, botMost);
        return (w <= 1f) ? Float.NaN : (h / w);
    }
    private static float dist(PointF a, PointF b) {
        return (float)Math.hypot(a.x - b.x, a.y - b.y);
    }
}