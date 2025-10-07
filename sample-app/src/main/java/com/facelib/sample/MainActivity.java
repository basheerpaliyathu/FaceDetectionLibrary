package com.facelib.sample;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.facelib.sample.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupButtons();
    }

    private void setupButtons() {
        binding.btnBasicDetection.setOnClickListener(v -> {
            Intent intent = new Intent(this, FaceDetectionActivity.class);
            intent.putExtra("liveliness_required", false);
            startActivity(intent);
        });

        binding.btnLivelinessDetection.setOnClickListener(v -> {
            Intent intent = new Intent(this, FaceDetectionActivity.class);
            intent.putExtra("liveliness_required", true);
            startActivity(intent);
        });
    }
}