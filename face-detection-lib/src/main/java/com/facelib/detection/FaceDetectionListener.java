package com.facelib.detection;

import com.google.mlkit.vision.face.Face;

public interface FaceDetectionListener {
    void onFaceDetected(Face face);
    void onFaceValidationFailed(String reason);
}