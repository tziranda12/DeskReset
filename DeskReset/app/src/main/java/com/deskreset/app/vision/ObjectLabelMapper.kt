package com.deskreset.app.vision

import java.text.Normalizer

object ObjectLabelMapper {

    // Etiquetas genéricas de fondo que ML Kit suele confundir al apuntar a una mesa o pared
    private val ignoredLabels = setOf(
        "pattern", "material", "tints and shades", "darkness", "space",
        "font", "rectangle", "circle", "line", "wood", "flooring",
        "wall", "monochrome", "black-and-white", "shadow", "skin",
        "eyelash", "hair", "finger", "thumb", "hand", "nail", "textile"
    )

    // Traducción Inglés (ML Kit) -> Español (App)
    private val enToEs = mapOf(
        "cup" to "Taza",
        "mug" to "Taza",
        "coffee cup" to "Taza",
        "teacup" to "Taza",
        "bottle" to "Botella",
        "water bottle" to "Botella",
        "plastic bottle" to "Botella",
        "pen" to "Pluma",
        "pencil" to "Lápiz",
        "ballpoint pen" to "Pluma",
        "marker" to "Plumón",
        "book" to "Libro",
        "notebook" to "Cuaderno",
        "paper" to "Hoja de papel",
        "chair" to "Silla",
        "office chair" to "Silla",
        "table" to "Mesa",
        "desk" to "Escritorio",
        "keyboard" to "Teclado",
        "computer keyboard" to "Teclado",
        "mouse" to "Ratón",
        "computer mouse" to "Ratón",
        "laptop" to "Laptop",
        "computer" to "Computadora",
        "monitor" to "Monitor",
        "mobile phone" to "Celular",
        "smartphone" to "Celular",
        "headphones" to "Audífonos",
        "glasses" to "Lentes",
        "sunglasses" to "Lentes",
        "backpack" to "Mochila",
        "bag" to "Bolsa",
        "handbag" to "Bolsa",
        "plant" to "Planta",
        "houseplant" to "Planta",
        "flower" to "Flor",
        "flowerpot" to "Maceta",
        "cutlery" to "Cubiertos",
        "spoon" to "Cuchara",
        "fork" to "Tenedor",
        "knife" to "Cuchillo",
        "bowl" to "Tazón",
        "plate" to "Plato",
        "shoe" to "Zapato",
        "sneakers" to "Tenis",
        "clock" to "Reloj",
        "watch" to "Reloj",
        "lamp" to "Lámpara",
        "pillow" to "Almohada",
        "cushion" to "Cojín",
        "towel" to "Toalla",
        "toothbrush" to "Cepillo de dientes",
        "remote control" to "Control remoto",
        "key" to "Llave",
        "door" to "Puerta",
        "window" to "Ventana",
        "jacket" to "Chamarra",
        "shirt" to "Camisa",
        "hat" to "Gorra",
        "cap" to "Gorra",
        "fruit" to "Fruta",
        "apple" to "Manzana",
        "banana" to "Plátano",
        "toy" to "Juguete",
        "guitar" to "Guitarra",
        "bicycle" to "Bicicleta"
    )

    /**
     * Convierte la etiqueta de ML Kit al español si supera el umbral de confianza
     * y no pertenece a ruido de fondo.
     */
    fun toSpanishOrNull(
        englishLabel: String,
        confidence: Float,
        minConfidence: Float = 0.72f
    ): String? {
        if (confidence < minConfidence) return null
        val key = englishLabel.trim().lowercase()
        if (key in ignoredLabels) return null
        return enToEs[key]
    }

    /**
     * Verifica si el objeto detectado coincide con el objetivo guardado por el usuario
     * en español (ignorando mayúsculas, espacios y acentos).
     */
    fun matchesTarget(detectedLabel: String, userTargetSpanish: String): Boolean {
        val targetNorm = normalize(userTargetSpanish)
        if (targetNorm.isBlank()) return false

        val detectedNorm = normalize(detectedLabel)
        if (detectedNorm == targetNorm) return true

        val mapped = enToEs[detectedLabel.trim().lowercase()]
        return mapped != null && normalize(mapped) == targetNorm
    }

    private fun normalize(text: String): String {
        return Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
    }
}