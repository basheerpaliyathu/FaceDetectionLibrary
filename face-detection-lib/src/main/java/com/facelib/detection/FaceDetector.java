package com.facelib.detection;

import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;

import androidx.annotation.OptIn;
import androidx.camera.core.ImageProxy;
import androidx.camera.view.PreviewView;
import androidx.camera.view.TransformExperimental;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceContour;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.google.mlkit.vision.face.FaceLandmark;
import com.facelib.ui.FaceContourOverlayView;
import com.facelib.utils.LogUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FaceDetector {

    private static FaceDetector instance;

    public static FaceDetector getInstance() {
        if (instance == null) {
            instance = new FaceDetector();
        }
        return instance;
    }

    FaceDetectorOptions faceDetectorOptions = new FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .build();

    public boolean faceNotLookingStraight(Face face) {
        float headYaw = face.getHeadEulerAngleY();
        float headPitch = face.getHeadEulerAngleX();

        float YAW_THRESHOLD = 20.0f;          // degrees
        float PITCH_THRESHOLD_UP = 20.0f;     // degrees
        float PITCH_THRESHOLD_DOWN = -20.0f;  // degrees

        if (Math.abs(headYaw) > YAW_THRESHOLD) {
            return true;
        } else {
            return headPitch > PITCH_THRESHOLD_UP || headPitch < PITCH_THRESHOLD_DOWN;
        }
    }

    public boolean faceLandMarksAreNotPresent(Face face) {
        boolean isLeftEyeDetected    = face.getLandmark(FaceLandmark.LEFT_EYE) != null;
        boolean isRightEyeDetected   = face.getLandmark(FaceLandmark.RIGHT_EYE) != null;
        boolean isNoseBaseDetected   = face.getLandmark(FaceLandmark.NOSE_BASE) != null;
        boolean isMouthBottomDetected= face.getLandmark(FaceLandmark.MOUTH_BOTTOM) != null;
        boolean isLeftCheekDetected  = face.getLandmark(FaceLandmark.LEFT_CHEEK) != null;
        boolean isRightCheekDetected = face.getLandmark(FaceLandmark.RIGHT_CHEEK) != null;

        int detectedLandmarksCount = 0;
        if (isLeftEyeDetected)     detectedLandmarksCount++;
        if (isRightEyeDetected)    detectedLandmarksCount++;
        if (isNoseBaseDetected)    detectedLandmarksCount++;
        if (isMouthBottomDetected) detectedLandmarksCount++;
        if (isLeftCheekDetected)   detectedLandmarksCount++;
        if (isRightCheekDetected)  detectedLandmarksCount++;

        int totalExpectedLandmarks = 5;
        return detectedLandmarksCount < totalExpectedLandmarks;
    }

    public boolean faceClippedOff(
            Face face,
            InputImage image,
            PreviewView previewView,
            View guideViewOrNull,
            boolean isFrontCamera
    ) {

        int viewW = previewView.getWidth();
        int viewH = previewView.getHeight();

        boolean centerCrop = false;
        try {
            centerCrop = (previewView.getScaleType() == androidx.camera.view.PreviewView.ScaleType.FILL_CENTER)
                    || (previewView.getScaleType().toString().startsWith("FILL"));
        } catch (Throwable ignored) {
            centerCrop = true; // safe default for most camera previews
        }

        int rotationDeg = image.getRotationDegrees();

        // 1) Hard image-edge check in InputImage space
        if (clipFoundFromBoundingBoxAndGuide(face, image)) {
            return true;
        }

        // 2) Robust contour-based checks in InputImage space
        if (clipFoundFromContour(face, image.getWidth(), image.getHeight())){
            return true;
        }

        // Prefer guide rect if provided; else fall back to whole PreviewView area
        if (guideViewOrNull != null && guideViewOrNull.getWidth() > 0 && guideViewOrNull.getHeight() > 0) {
            RectF refRect = getViewRectInViewCoords(guideViewOrNull, previewView);

            boolean tooCloseToGuide = faceTooCloseToRefBounds(
                    face.getBoundingBox(),
                    image.getWidth(), image.getHeight(),
                    rotationDeg, isFrontCamera,
                    viewW, viewH, centerCrop,
                    refRect,
                    0.07f, // ← 10% left/right margin INSIDE the guide
                    0.05f, // 6% top/bottom margin inside the guide
                    20f    // ≥20 px floor
            );
            if (tooCloseToGuide) {
                LogUtils.d("liveliness", "clipped: too close to guide bounds (10% LR)");
                return true;
            }
        } else {
            boolean tooCloseToScreen = faceTooCloseToScreenEdges(
                    face.getBoundingBox(),
                    image.getWidth(), image.getHeight(),
                    rotationDeg, isFrontCamera,
                    viewW, viewH, centerCrop,
                    0.10f, // 10% left/right margin on screen
                    0.06f, // 6% top/bottom margin on screen
                    20f
            );
            if (tooCloseToScreen) {
                LogUtils.d("liveliness", "clipped: too close to screen edges (10% LR)");
                return true;
            }
        }

        return false;
    }

    private static RectF getViewRectInViewCoords(View childView, View targetView) {
        int[] childLoc = new int[2];
        int[] targetLoc = new int[2];
        childView.getLocationOnScreen(childLoc);
        targetView.getLocationOnScreen(targetLoc);
        float left = childLoc[0] - targetLoc[0];
        float top  = childLoc[1] - targetLoc[1];
        LogUtils.d("liveliness", "guide rect: " + left + ", " + top + ", " + childView.getWidth() + ", " + childView.getHeight());
        return new RectF(left, top, left + childView.getWidth(), top + childView.getHeight());
        // If your guide view sits inside the same parent as PreviewView, this is correct.
        // If it's inside a different overlay that translates/scales, apply that transform here.
    }

    private boolean clipFoundFromBoundingBoxAndGuide(Face face, InputImage image) {
        Rect b = face.getBoundingBox();
        int imageWidth = image.getWidth();
        int imageHeight = image.getHeight();

        boolean clippedOff = b.left < 0 || b.top < 0 || b.right > imageWidth || b.bottom > imageHeight;
        if (clippedOff) {
            LogUtils.d("liveliness", "face clipped off - bounding box");
        }
        return clippedOff;
    }

    private boolean clipFoundFromContour(Face face, int imgW, int imgH) {
        try {
            Rect fb = face.getBoundingBox();

            FaceContour cFace   = face.getContour(FaceContour.FACE);
            FaceContour cLEye   = face.getContour(FaceContour.LEFT_EYE);
            FaceContour cREye   = face.getContour(FaceContour.RIGHT_EYE);
            FaceContour cLEbrow = face.getContour(FaceContour.LEFT_EYEBROW_TOP);
            FaceContour cREbrow = face.getContour(FaceContour.RIGHT_EYEBROW_TOP);
            FaceContour cNose   = face.getContour(FaceContour.NOSE_BOTTOM);
            if (cFace == null || cLEye == null || cREye == null || cLEbrow == null || cREbrow == null || cNose == null) {
                LogUtils.d("liveliness", "contour missing");
                return true;
            }

            final float faceW = Math.max(1f, fb.width());
            final float faceH = Math.max(1f, fb.height());

            // Early pass: bbox comfortably inside the image? → not clipped
            final float imgSideSafe = imgW * 0.08f; // 8% width
            final float imgTopSafe  = imgH * 0.06f; // 6% height
            boolean comfortablyInsideImage =
                    fb.left   > imgSideSafe &&
                            fb.right  < (imgW - imgSideSafe) &&
                            fb.top    > imgTopSafe  &&
                            fb.bottom < (imgH - imgTopSafe);
            if (comfortablyInsideImage) return false;

            // Support signals
            boolean nearImgHoriz = (fb.left <= imgW * 0.06f) || (fb.right >= imgW * 0.94f);
            boolean nearImgVert  = (fb.top  <= imgH * 0.06f) || (fb.bottom >= imgH * 0.94f);

            float absYaw   = Math.abs(face.getHeadEulerAngleY());
            float absPitch = Math.abs(face.getHeadEulerAngleX());
            boolean nearFrontal = absYaw <= 15f && absPitch <= 20f;

            // Face-oval bounds (corroboration)
            float fMinX = Float.MAX_VALUE, fMaxX = -Float.MAX_VALUE, fMinY = Float.MAX_VALUE, fMaxY = -Float.MAX_VALUE;
            for (PointF p : cFace.getPoints()) {
                if (p.x < fMinX) fMinX = p.x;
                if (p.x > fMaxX) fMaxX = p.x;
                if (p.y < fMinY) fMinY = p.y;
                if (p.y > fMaxY) fMaxY = p.y;
            }
            final float faceSideTight = Math.max(3f, faceW * 0.03f);
            final float faceVertTight = Math.max(3f, faceH * 0.03f);
            boolean faceTouchLeft   = fMinX <= fb.left  + faceSideTight;
            boolean faceTouchRight  = fMaxX >= fb.right - faceSideTight;
            boolean faceTouchTop    = fMinY <= fb.top   + faceVertTight;
            boolean faceTouchBottom = fMaxY >= fb.bottom- faceVertTight;

            // Eyes+brows (robust medians + extremes)
            ArrayList<PointF> leAll = new ArrayList<>();
            ArrayList<PointF> reAll = new ArrayList<>();
            if (cLEye.getPoints()   != null) leAll.addAll(cLEye.getPoints());
            if (cLEbrow.getPoints() != null) leAll.addAll(cLEbrow.getPoints());
            if (cREye.getPoints()   != null) reAll.addAll(cREye.getPoints());
            if (cREbrow.getPoints() != null) reAll.addAll(cREbrow.getPoints());
            if (leAll.isEmpty() || reAll.isEmpty()) return true;

            float leftEyeMx  = medianX(leAll);
            float rightEyeMx = medianX(reAll);

            float leMinX = Float.MAX_VALUE, reMaxX = -Float.MAX_VALUE;
            for (PointF p : leAll) if (p.x < leMinX) leMinX = p.x;
            for (PointF p : reAll) if (p.x > reMaxX) reMaxX = p.x;

            // Inter-ocular distance (IOD)
            final float iod = Math.max(1f, rightEyeMx - leftEyeMx);

            // IOD-normalized eye clearance → decisive for partial eye/ear cuts
            float leftEyeClrNorm  = (leMinX - fb.left) / iod;
            float rightEyeClrNorm = (fb.right - reMaxX) / iod;
            final float eyeClrThresh = 0.20f; // tune 0.18–0.24

            boolean leftEyeLateralCut  = leftEyeClrNorm  <= eyeClrThresh;
            boolean rightEyeLateralCut = rightEyeClrNorm <= eyeClrThresh;

            boolean eyesClipped = nearFrontal && (
                    (leftEyeLateralCut  && (nearImgHoriz || faceTouchLeft)) ||
                            (rightEyeLateralCut && (nearImgHoriz || faceTouchRight))
            );
            if (eyesClipped) {
                LogUtils.d("liveliness", "clipped: eye cut via IOD-normalized clearance");
                return true;
            }

            // Vertical crop corroborated by image edge
            if (nearImgVert && (faceTouchTop || faceTouchBottom)) {
                LogUtils.d("liveliness", "clipped: top/bottom crop");
                return true;
            }

            // Final guard: face-oval outside a modest 5% inset
            float insetX = Math.max(3f, faceW * 0.05f);
            float insetY = Math.max(3f, faceH * 0.05f);
            float safeL = fb.left + insetX, safeR = fb.right - insetX, safeT = fb.top + insetY, safeB = fb.bottom - insetY;
            boolean outsideInset = (fMinX < safeL) || (fMaxX > safeR) || (fMinY < safeT) || (fMaxY > safeB);
            if (outsideInset) {
                LogUtils.d("liveliness", "clipped: face oval outside 5% inset");
                return true;
            }

        } catch (Exception e) {
            LogUtils.e("liveliness", "Error in contour analysis", e);
        }
        return false;
    }

    private static float medianX(List<PointF> pts) {
        if (pts == null || pts.isEmpty()) return Float.NaN;
        float[] xs = new float[pts.size()];
        for (int i = 0; i < pts.size(); i++) xs[i] = pts.get(i).x;
        Arrays.sort(xs);
        int m = xs.length / 2;
        return (xs.length % 2 == 1) ? xs[m] : (xs[m - 1] + xs[m]) * 0.5f;
    }

    // ── Screen-space mapping + 10% margin gate ──────────────────────────────────────────────

    public static Matrix buildImageToViewMatrix(
            int imageWidth, int imageHeight,
            int viewWidth, int viewHeight,
            int rotationDegrees,
            boolean isFrontCamera,
            boolean centerCrop
    ) {
        LogUtils.d("liveliness", "Matrix - Image: " + imageWidth + "x" + imageHeight +
                ", View: " + viewWidth + "x" + viewHeight + ", Rotation: " + rotationDegrees + "°");

        Matrix matrix = new Matrix();

        if (rotationDegrees == 90 || rotationDegrees == 270) {
            int tempImageWidth = imageWidth;
            imageWidth = imageHeight;
            imageHeight = tempImageWidth;
        }

        // Step 3: Get the bounds of the rotated image
        RectF rotatedBounds = new RectF(0, 0, imageWidth, imageHeight);
        matrix.mapRect(rotatedBounds);

        LogUtils.d("liveliness", "Rotated bounds: " + rotatedBounds);

        // Step 4: Scale to fit the view
        float scaleX = viewWidth / rotatedBounds.width();
        float scaleY = viewHeight / rotatedBounds.height();

        float scale = centerCrop ? Math.max(scaleX, scaleY) : Math.min(scaleX, scaleY);
        matrix.postScale(scale, scale);

        // Step 5: Center the scaled image in the view
        rotatedBounds.set(0, 0, imageWidth, imageHeight);
        matrix.mapRect(rotatedBounds);

        float offsetX = (viewWidth - rotatedBounds.width()) / 2f + rotatedBounds.left;
        float offsetY = (viewHeight - rotatedBounds.height()) / 2f - rotatedBounds.top;

        matrix.postTranslate(offsetX, offsetY);


        // Test transformation
        float[] imageCenter = {imageWidth / 2f, imageHeight / 2f};
        matrix.mapPoints(imageCenter);
        LogUtils.d("liveliness", "Image center maps to: (" + imageCenter[0] + "," + imageCenter[1] + ")");

        return matrix;
    }

    private static RectF mapRect(Rect r, Matrix m) {
        RectF rf = new RectF(r);
        m.mapRect(rf);
        return rf;
    }

    public static boolean faceTooCloseToRefBounds(
            Rect faceBoxImageSpace,
            int imageW, int imageH,
            int rotationDeg, boolean isFrontCamera,
            int previewW, int previewH,
            boolean centerCrop,
            RectF refRectInPreview,
            float minSidePct, float minTopPct, float minPx) {

        if (previewW <= 0 || previewH <= 0 || refRectInPreview == null) return false;

        // Map face box → PreviewView coords
        Matrix imageToView = buildImageToViewMatrix(
                imageW, imageH, previewW, previewH, rotationDeg, isFrontCamera, centerCrop);

        RectF faceInPreview = mapRect(faceBoxImageSpace, imageToView);

        // Required margins based on reference rect size (with px floor)
        float reqSide = Math.max(minPx, refRectInPreview.width()  * minSidePct);
        float reqTop  = Math.max(minPx, refRectInPreview.height() * minTopPct);

        // Margins OF THE FACE relative to ref rect
        float leftMargin   = faceInPreview.left   - refRectInPreview.left;
        float rightMargin  = refRectInPreview.right  - faceInPreview.right;
        float topMargin    = faceInPreview.top    - refRectInPreview.top;
        float bottomMargin = refRectInPreview.bottom - faceInPreview.bottom;

        LogUtils.d("liveliness", "faceInPreview: " + faceInPreview + ", refRectInPreview: " + refRectInPreview);
        LogUtils.d("liveliness", "rotation deg: " + rotationDeg);

        boolean tooCloseHoriz = (leftMargin < reqSide) || (rightMargin < reqSide);
        boolean tooCloseVert  = (topMargin < reqTop)   || (bottomMargin < reqTop);

        // Also treat any overflow outside the ref rect as clipped
        boolean outsideRef = !refRectInPreview.contains(faceInPreview);

        LogUtils.d("liveliness", "tooCloseHoriz: " + tooCloseHoriz + ", tooCloseVert: " + tooCloseVert + ", outsideRef: " + outsideRef);

        return outsideRef || tooCloseHoriz || tooCloseVert;
    }

    /**
     * Returns true if the mapped face box is too close to the screen edges.
     * Pass minSidePct = 0.10f to enforce 10% left/right margin.
     */
    public static boolean faceTooCloseToScreenEdges(
            Rect faceBoxImageSpace,
            int imageW, int imageH,
            int rotationDeg, boolean isFrontCamera,
            int previewW, int previewH,
            boolean centerCrop,
            float minSidePct, float minTopPct, float minPx
    ) {
        RectF full = new RectF(0, 0, previewW, previewH);
        return faceTooCloseToRefBounds(faceBoxImageSpace, imageW, imageH,
                rotationDeg, isFrontCamera, previewW, previewH, centerCrop,
                full, minSidePct, minTopPct, minPx);
    }

    public void runFaceValidationOnImage(InputImage imageToAnalyze, PreviewView previewView, View guideViewOrNull, FaceContourOverlayView faceContourOverlayView, ImageProxy imageProxy, FaceDetectionListener faceDetectionListener) {

        com.google.mlkit.vision.face.FaceDetector detector = FaceDetection.getClient(faceDetectorOptions);

        detector.process(imageToAnalyze)
                .addOnSuccessListener(faces -> {

                    if (faces.isEmpty()) {
                        faceDetectionListener.onFaceValidationFailed("No faces detected in captured image");
                        return;
                    }

                    if (faces.size() > 1){
                        faceDetectionListener.onFaceValidationFailed("Multiple faces detected in captured image");
                        return;
                    }

                    Face face = faces.get(0);

                    if (faceLandMarksAreNotPresent(face)){
                        faceDetectionListener.onFaceValidationFailed("Couldn't detect face details. Please try again");
                        return;
                    }

                    if (faceNotLookingStraight(face)){
                        faceDetectionListener.onFaceValidationFailed("Please face the camera directly");
                        return;
                    }

                    if (faceClippedOff(face, imageToAnalyze, previewView, guideViewOrNull, true)){
                        faceDetectionListener.onFaceValidationFailed("Please make sure your entire face is inside the frame.");
                        return;
                    }

                    faceDetectionListener.onFaceDetected(face);

                })
                .addOnFailureListener(e -> {
                    faceDetectionListener.onFaceValidationFailed("Direct capture analysis failed, "+ e.getMessage());
                })
                .addOnCompleteListener(task -> {
                    if (imageProxy != null){
                        imageProxy.close();
                    }
                });
    }

    @OptIn(markerClass = TransformExperimental.class)
    private void drawDetectedFaces(List<Face> faces,
                                   PreviewView previewView,
                                   FaceContourOverlayView faceContourOverlay,
                                   int imageW,
                                   int imageH,
                                   int rotationDeg,
                                   boolean isFrontCamera,
                                   boolean centerCrop) {
        if (previewView == null || faceContourOverlay == null) {
            return;
        }

        Matrix transformMatrix = buildImageToViewMatrix(
                imageW,
                imageH,
                previewView.getWidth(),
                previewView.getHeight(),
                rotationDeg,
                isFrontCamera,
                true
        );

        faceContourOverlay.updateFaces(faces, transformMatrix);
    }
}