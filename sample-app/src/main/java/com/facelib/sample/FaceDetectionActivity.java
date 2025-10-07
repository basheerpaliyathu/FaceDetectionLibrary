package com.facelib.sample;

import android.Manifest;
import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.karumi.dexter.Dexter;
import com.karumi.dexter.PermissionToken;
import com.karumi.dexter.listener.PermissionDeniedResponse;
import com.karumi.dexter.listener.PermissionGrantedResponse;
import com.karumi.dexter.listener.PermissionRequest;
import com.karumi.dexter.listener.single.PermissionListener;

import com.facelib.FaceDetectionLib;
import com.facelib.config.FaceDetectionConfig;
import com.facelib.sample.databinding.ActivityFaceDetectionBinding;

import java.io.File;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FaceDetectionActivity extends AppCompatActivity {

    private ActivityFaceDetectionBinding binding;
    private ExecutorService cameraExecutor;
    private ProcessCameraProvider cameraProvider;
    private ImageCapture imageCapture;
    private ImageAnalysis imageAnalysis;
    private boolean livenessRequired = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityFaceDetectionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        livenessRequired = getIntent().getBooleanExtra("liveliness_required", false);
        
        // Initialize Face Detection Library
        FaceDetectionConfig config = new FaceDetectionConfig.Builder()
                .setLivenessRequired(livenessRequired)
                .setDebugLogsEnabled(true)
                .build();
        FaceDetectionLib.initialize(config);

        cameraExecutor = Executors.newSingleThreadExecutor();
        
        setupUI();
        requestCameraPermission();
    }

    private void setupUI() {
        updateDateTime();
        binding.captureButton.setOnClickListener(v -> captureImage());
        
        // Show/hide face guide based on preference
        binding.faceGuide.setVisibility(View.VISIBLE);
    }

    private void updateDateTime() {
        binding.dateText.setText(new SimpleDateFormat("dd MMM yyyy").format(new Date()));
        binding.timeText.setText(DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date()));
    }

    private void requestCameraPermission() {
        Dexter.withContext(this)
                .withPermission(Manifest.permission.CAMERA)
                .withListener(new PermissionListener() {
                    @Override
                    public void onPermissionGranted(PermissionGrantedResponse response) {
                        startCamera();
                    }

                    @Override
                    public void onPermissionDenied(PermissionDeniedResponse response) {
                        Toast.makeText(FaceDetectionActivity.this, 
                            getString(R.string.camera_permission_required), 
                            Toast.LENGTH_LONG).show();
                        finish();
                    }

                    @Override
                    public void onPermissionRationaleShouldBeShown(PermissionRequest permission, PermissionToken token) {
                        token.continuePermissionRequest();
                    }
                }).check();
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases();
            } catch (Exception e) {
                Log.e("FaceDetection", "Camera initialization failed", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCameraUseCases() {
        if (cameraProvider == null) return;

        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                .build();

        // Preview use case
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(binding.cameraPreview.getSurfaceProvider());

        // Image capture use case
        imageCapture = new ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .build();

        // Image analysis use case
        imageAnalysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();
        
        imageAnalysis.setAnalyzer(cameraExecutor, this::analyzeLiveImage);

        try {
            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture, imageAnalysis);
        } catch (Exception e) {
            Log.e("FaceDetection", "Camera binding failed", e);
        }
    }

    @SuppressLint("UnsafeOptInUsageError")
    private void analyzeLiveImage(@NonNull ImageProxy imageProxy) {
        if (imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }

        InputImage image = InputImage.fromMediaImage(
                imageProxy.getImage(),
                imageProxy.getImageInfo().getRotationDegrees()
        );

        FaceDetectionLib.detectLiveFace(
                image,
                binding.cameraPreview,
                binding.faceGuide,
                binding.faceContourOverlay,
                imageProxy,
                new FaceDetectionLib.FaceDetectionCallback() {
                    @Override
                    public void onFaceDetected(Face face, boolean isLive) {
                        runOnUiThread(() -> {
                            if (isLive) {
                                updateStatus("Ready to Capture");
                                enableCapture();
                            } else {
                                updateStatus("Face detected - checking liveliness...");
                                disableCapture();
                            }
                        });
                    }

                    @Override
                    public void onCapturedImageValidated(Face face, boolean isValid) {
                        // Not used in live analysis
                    }

                    @Override
                    public void onValidationFailed(String reason) {
                        runOnUiThread(() -> {
                            updateStatus(reason);
                            disableCapture();
                        });
                    }
                }
        );
    }

    private void captureImage() {
        if (imageCapture == null) {
            return;
        }

        File outputFile = new File(getCacheDir(), "captured_image_" + System.currentTimeMillis() + ".jpg");
        ImageCapture.OutputFileOptions outputOptions = new ImageCapture.OutputFileOptions.Builder(outputFile).build();

        imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(this), 
            new ImageCapture.OnImageSavedCallback() {
                @Override
                public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                    runOnUiThread(() -> {
                        updateStatus("Image captured successfully!");
                        Toast.makeText(FaceDetectionActivity.this, "Image saved: " + outputFile.getAbsolutePath(), Toast.LENGTH_LONG).show();
                        // You can add your custom logic here to handle the captured image
                    });
                }

                @Override
                public void onError(@NonNull ImageCaptureException exception) {
                    runOnUiThread(() -> {
                        updateStatus("Error capturing image");
                        Log.e("FaceDetection", "Image capture failed", exception);
                    });
                }
            });
    }

    private void updateStatus(String message) {
        binding.statusText.setText(message);
    }

    private void enableCapture() {
        binding.captureButton.setEnabled(true);
        binding.captureButton.setVisibility(View.VISIBLE);
    }

    private void disableCapture() {
        binding.captureButton.setEnabled(false);
        binding.captureButton.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
        FaceDetectionLib.resetLiveliness();
    }
}