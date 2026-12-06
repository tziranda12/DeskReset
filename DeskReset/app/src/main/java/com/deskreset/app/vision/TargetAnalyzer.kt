package com.deskreset.app.vision

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions

/**
 * Analiza cada fotograma de CameraX con ML Kit.
 * Filtra ruido de fondo y devuelve únicamente etiquetas de objetos válidos en español.
 */
class TargetAnalyzer(
    private val onResult: (List<String>) -> Unit
) : ImageAnalysis.Analyzer {

    private val labeler by lazy {
        ImageLabeling.getClient(
            ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.72f)
                .build()
        )
    }

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(proxy: ImageProxy) {
        val media = proxy.image
        if (media == null) {
            proxy.close()
            return
        }

        val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)

        labeler.process(image)
            .addOnSuccessListener { labels ->
                val detectedSpanish = labels
                    .mapNotNull { label ->
                        ObjectLabelMapper.toSpanishOrNull(
                            englishLabel = label.text,
                            confidence = label.confidence,
                            minConfidence = 0.72f
                        )
                    }
                    .distinct()
                onResult(detectedSpanish)
            }
            .addOnCompleteListener {
                proxy.close()
            }
    }

    fun close() {
        runCatching { labeler.close() }
    }
}