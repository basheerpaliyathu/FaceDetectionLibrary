package com.facelib.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceContour;
import java.util.List;

public class FaceContourOverlayView extends View {

    private List<Face> faces;
    private Matrix transformMatrix;
    private final Paint contourPaint;
    private final float[] pointBuffer = new float[2]; // Buffer for transforming points

    public FaceContourOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        contourPaint = new Paint();
        contourPaint.setColor(Color.GREEN); // You can choose any color
        contourPaint.setStyle(Paint.Style.STROKE);
        contourPaint.setStrokeWidth(4.0f); // Adjust stroke width
        contourPaint.setAntiAlias(true);
    }

    /**
     * Call this method to update the faces to draw and the transformation matrix.
     * The matrix should transform image coordinates (from ML Kit) to View coordinates.
     */
    public void updateFaces(List<Face> faces, @Nullable Matrix matrix) {
        this.faces = faces;
        this.transformMatrix = matrix;
        invalidate(); // Request a redraw
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (faces == null || faces.isEmpty() || transformMatrix == null) {
            return;
        }

        for (Face face : faces) {
            // Draw all available contours for the face
            drawFaceContour(canvas, face.getContour(FaceContour.FACE));
            drawFaceContour(canvas, face.getContour(FaceContour.LEFT_EYE));
            drawFaceContour(canvas, face.getContour(FaceContour.RIGHT_EYE));
            drawFaceContour(canvas, face.getContour(FaceContour.LOWER_LIP_BOTTOM));
            drawFaceContour(canvas, face.getContour(FaceContour.LOWER_LIP_TOP));
            drawFaceContour(canvas, face.getContour(FaceContour.UPPER_LIP_BOTTOM));
            drawFaceContour(canvas, face.getContour(FaceContour.UPPER_LIP_TOP));
            drawFaceContour(canvas, face.getContour(FaceContour.NOSE_BRIDGE));
            drawFaceContour(canvas, face.getContour(FaceContour.NOSE_BOTTOM));
            drawFaceContour(canvas, face.getContour(FaceContour.LEFT_EYEBROW_TOP));
            drawFaceContour(canvas, face.getContour(FaceContour.LEFT_EYEBROW_BOTTOM));
            drawFaceContour(canvas, face.getContour(FaceContour.RIGHT_EYEBROW_TOP));
            drawFaceContour(canvas, face.getContour(FaceContour.RIGHT_EYEBROW_BOTTOM));
            // Add other contours as needed
        }
    }

    private void drawFaceContour(Canvas canvas, @Nullable FaceContour contour) {
        if (contour == null) {
            return;
        }
        List<PointF> points = contour.getPoints();
        if (points.isEmpty()) {
            return;
        }

        for (int i = 0; i < points.size(); i++) {
            PointF imagePoint = points.get(i);
            pointBuffer[0] = imagePoint.x;
            pointBuffer[1] = imagePoint.y;

            // Transform point from image coordinates to view coordinates
            transformMatrix.mapPoints(pointBuffer);

            float viewX = pointBuffer[0];
            float viewY = pointBuffer[1];

            // For drawing lines between points:
            if (i > 0) {
                PointF prevImagePoint = points.get(i - 1);
                pointBuffer[0] = prevImagePoint.x;
                pointBuffer[1] = prevImagePoint.y;
                transformMatrix.mapPoints(pointBuffer);
                canvas.drawLine(pointBuffer[0], pointBuffer[1], viewX, viewY, contourPaint);
            }
            // To draw individual points:
            // canvas.drawPoint(viewX, viewY, contourPaint);
        }
        // Optionally, close the contour for some shapes like FACE
        if (contour.getFaceContourType() == FaceContour.FACE && points.size() > 1) {
            PointF firstImagePoint = points.get(0);
            PointF lastImagePoint = points.get(points.size() -1);

            pointBuffer[0] = firstImagePoint.x;
            pointBuffer[1] = firstImagePoint.y;
            transformMatrix.mapPoints(pointBuffer);
            float firstViewX = pointBuffer[0];
            float firstViewY = pointBuffer[1];

            pointBuffer[0] = lastImagePoint.x;
            pointBuffer[1] = lastImagePoint.y;
            transformMatrix.mapPoints(pointBuffer);
            float lastViewX = pointBuffer[0];
            float lastViewY = pointBuffer[1];

            canvas.drawLine(lastViewX, lastViewY, firstViewX, firstViewY, contourPaint);
        }
    }
}