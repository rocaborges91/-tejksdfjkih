package com.tendondiario.app

/**
 * workSec = 0 significa ejercicio por repeticiones (sin temporizador).
 * EJEMPLOS: reemplaza estas rutinas por las que te indique tu kinesiólogo o fisioterapeuta.
 */
data class Exercise(
    val name: String,
    val info: String,
    val sets: Int = 1,
    val workSec: Int = 0,
    val restSec: Int = 0
)

data class Routine(
    val name: String,
    val subtitle: String,
    val emoji: String,
    val iconRes: Int,
    val exercises: List<Exercise>
)

object Routines {
    val all = listOf(
        Routine(
            "Hombros", "Manguito rotador / Supraespinoso", "🤸", R.drawable.icono_hombros, listOf(
                Exercise("Movimientos pendulares del brazo", "1 × 60 s", 1, 60, 0),
                Exercise("Rotación externa isométrica contra la pared", "5 × 30 s", 5, 30, 30),
                Exercise("Rotación externa con banda elástica", "3 × 12 repeticiones"),
                Exercise("Retracción de escápulas con banda", "3 × 12 repeticiones"),
                Exercise("Estiramiento cruzado de hombro", "2 × 30 s", 2, 30, 10)
            )
        ),
        Routine(
            "Bíceps", "Tendón distal / Cabeza larga", "💪", R.drawable.icono_biceps, listOf(
                Exercise("Calentamiento: movilidad suave de hombro y codo", "5 min"),
                Exercise("Curl isométrico de bíceps (codo a 90°)", "5 × 30 s", 5, 30, 30),
                Exercise("Curl lento con peso ligero", "3 × 12 repeticiones"),
                Exercise("Curl martillo con peso ligero", "3 × 12 repeticiones"),
                Exercise("Estiramiento suave de bíceps contra la pared", "2 × 30 s", 2, 30, 10)
            )
        ),
        Routine(
            "Codos", "Epicóndilo medial/lateral", "🦴", R.drawable.icono_codos, listOf(
                Exercise("Extensión isométrica de muñeca", "5 × 30 s", 5, 30, 30),
                Exercise("Extensión de muñeca lenta con peso ligero", "3 × 15 repeticiones"),
                Exercise("Flexión de muñeca lenta con peso ligero", "3 × 15 repeticiones"),
                Exercise("Giro de antebrazo con peso ligero", "3 × 12 repeticiones"),
                Exercise("Estiramiento de antebrazo", "2 × 30 s", 2, 30, 10)
            )
        ),
        Routine(
            "Antebrazo", "Flexores / Extensores", "✋", R.drawable.icono_antebrazo, listOf(
                Exercise("Calentamiento: movilidad de muñecas y dedos", "3 min"),
                Exercise("Apretón de pelota blanda (isométrico)", "4 × 20 s", 4, 20, 20),
                Exercise("Flexión de muñeca lenta con peso ligero", "3 × 15 repeticiones"),
                Exercise("Extensión de muñeca lenta con peso ligero", "3 × 15 repeticiones"),
                Exercise("Estiramiento de flexores y extensores", "2 × 30 s", 2, 30, 10)
            )
        ),
        Routine(
            "Rodillas", "Tendón rotuliano / Cuadricipital", "🦵", R.drawable.icono_rodillas, listOf(
                Exercise(
                    "Calentamiento: caminata rápida, subida/bajada suave de escalón o movilidad articular",
                    "5 min"
                ),
                Exercise(
                    "Sentadilla isométrica en pared con carga (Weighted Wall Sit)",
                    "4 × 30 s", 4, 30, 45
                ),
                Exercise(
                    "Sentadilla lenta con talones elevados (Heel-Elevated Goblet Squat)",
                    "3 × 10 repeticiones lentas"
                ),
                Exercise(
                    "Sentadilla búlgara o step-down excéntrico lento",
                    "3 × 8 por pierna"
                ),
                Exercise(
                    "Cierre: liberación suave de cuádriceps + movilidad de tobillo",
                    "2 × 30 s", 2, 30, 10
                )
            )
        ),
        Routine(
            "Tobillos", "Tendón de Aquiles", "🦶", R.drawable.icono_tobillos, listOf(
                Exercise("Calentamiento: caminata suave", "5 min"),
                Exercise("Elevación de talones isométrica (mantener arriba)", "5 × 30 s", 5, 30, 30),
                Exercise("Elevación de talones lenta con ambas piernas", "3 × 15 repeticiones"),
                Exercise("Descenso lento de talón en escalón", "3 × 12 repeticiones"),
                Exercise("Estiramiento de gemelo", "2 × 30 s", 2, 30, 10)
            )
        )
    )

    /** Zona recomendada por defecto. */
    val defaultMain: Int
        get() = all.indexOfFirst { it.name == "Rodillas" }.coerceAtLeast(0)
}
