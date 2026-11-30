package com.cong.smartalarm.feature.contribution

import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions

/** Chỉ tìm khung mặt (không mắt, không nụ cười) cho màn tự quay: nhẹ hơn FaceMissionAnalyzer. */
class FaceBoxAnalyzer(private val onFrame: (FaceFrame) -> Unit) : ImageAnalysis.Analyzer {

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .build()
    )

    @ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image ?: run { imageProxy.close(); return }
        val rotation = imageProxy.imageInfo.rotationDegrees
        val rotated = rotation == 90 || rotation == 270
        val width = if (rotated) imageProxy.height else imageProxy.width
        val height = if (rotated) imageProxy.width else imageProxy.height
        detector.process(InputImage.fromMediaImage(mediaImage, rotation))
            .addOnSuccessListener { faces -> onFrame(FaceFrame(faces.size, faces.firstOrNull()?.boundingBox, width, height, rotation)) }
            .addOnFailureListener { onFrame(FaceFrame(0, null, width, height, rotation)) }
            .addOnCompleteListener { imageProxy.close() }
    }
}
