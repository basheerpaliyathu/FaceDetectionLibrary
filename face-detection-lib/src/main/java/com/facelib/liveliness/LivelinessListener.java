package com.facelib.liveliness;

public interface LivelinessListener {
    void onLivenessDetected();
    void onLivenessFailed(String reason);
}