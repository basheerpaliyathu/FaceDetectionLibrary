package com.facelib.utils;

import android.util.Log;

public class LogUtils {
    private static final String TAG = "FaceDetectionLib";
    private static boolean debugEnabled = false;
    
    public static void setDebugEnabled(boolean enabled) {
        debugEnabled = enabled;
    }
    
    public static void d(String tag, String message) {
        if (debugEnabled) {
            Log.d(TAG + "_" + tag, message);
        }
    }
    
    public static void e(String tag, String message) {
        Log.e(TAG + "_" + tag, message);
    }
    
    public static void e(String tag, String message, Throwable throwable) {
        Log.e(TAG + "_" + tag, message, throwable);
    }
}