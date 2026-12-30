package com.tendondiario.app

/**
 * Un ejercicio puede ser de tres tipos:
 *  - Con tiempo: workSec > 0  (series × segundos, con descanso entre series)
 *  - Con repeticiones: reps > 0  (series × repeticiones, con descanso)
 *  - Con duración fija: minutes > 0 (calentamiento, por ejemplo)
 *
 * EJEMPLOS: reemplaza estas rutinas por las que te indique tu kinesiólogo o fisioterapeuta.
 */
data class Exercise(
    val name: String,
    val sets: Int = 1,
    val workSec: Int = 0,
    val restSec: Int = 0,
    val reps: Int = 0,
    val minutes: Int = 0,
    val repLabel: String = "repeticiones",
    val side: String = ""
) {
    val isTimed: Boolean get() = workSec > 0
    val isReps: Boolean get() = reps > 0

    /** Descanso real: si es por repeticiones y no se indicó, usa 45 s. */
    val effectiveRest: Int
        get() = if (restSec > 0) restSec else if (reps > 0) 45 else 0

    val info: String
        get() {
            val series = if (sets == 1) "serie" else "series"
            return when {
                workSec > 0 -> {
                    val rest = if (restSec > 0) " · descanso $restSec s" else ""
                    "$sets $series × $workSec s$rest"
                }
                reps > 0 -> {
                    val sideText = if (side.isNotEmpty()) " $side" else ""
                    "$sets $series × $reps $repLabel$sideText · descanso $effectiveRest s"
                }
                else -> "$minutes min"
            }
        }

    fun estimatedSeconds(): Int = when {
        workSec > 0 -> sets * workSec + (sets - 1) * restSec
        reps > 0 -> {
            val sides = if (side.isNotEmpty()) 2 else 1
            sets * reps * sides * 5 + (sets - 1) * effectiveRest
        }
        else -> minutes * 60
    }
}

data class Routine(
    val name: String,
    val subtitle: String,
    val emoji: String,
    val iconRes: Int,
    val exercises: List<Exercise>
) {
    fun totalSeconds(): Int {
        var total = 0
        for (ex in exercises) total += ex.estimatedSeconds()
        return total
    }
}

object Routines {
    val all = listOf(
        Routine(
            "Hombros", "Manguito rotador / Supraespinoso", "🤸", R.drawable.icono_hombros, listOf(
                Exercise("Movimientos pendulares del brazo", sets = 1, workSec = 60),
                Exercise("Rotación externa isométrica contra la pared", sets = 5, workSec = 30, restSec = 30),
                Exercise("Rotación externa con banda elástica", sets = 3, reps = 12),
                Exercise("Retracción de escápulas con banda", sets = 3, reps = 12),
                Exercise("Estiramiento cruzado de hombro", sets = 2, workSec = 30, restSec = 10)
            )
        ),
        Routine(
            "Bíceps", "Tendón distal / Cabeza larga", "💪", R.drawable.icono_biceps, listOf(
                Exercise("Calentamiento: movilidad suave de hombro y codo", minutes = 5),
                Exercise("Curl isométrico de bíceps (codo a 90°)", sets = 5, workSec = 30, restSec = 30),
                Exercise("Curl lento con peso ligero", sets = 3, reps = 12),
                Exercise("Curl martillo con peso ligero", sets = 3, reps = 12),
                Exercise("Estiramiento suave de bíceps contra la pared", sets = 2, workSec = 30, restSec = 10)
            )
        ),
        Routine(
            "Codos", "Epicóndilo medial/lateral", "🦴", R.drawable.icono_codos, listOf(
                Exercise("Extensión isométrica de muñeca", sets = 5, workSec = 30, restSec = 30),
                Exercise("Extensión de muñeca lenta con peso ligero", sets = 3, reps = 15),
                Exercise("Flexión de muñeca lenta con peso ligero", sets = 3, reps = 15),
                Exercise("Giro de antebrazo con peso ligero", sets = 3, reps = 12),
                Exercise("Estiramiento de antebrazo", sets = 2, workSec = 30, restSec = 10)
            )
        ),
        Routine(
            "Antebrazo", "Flexores / Extensores", "✋", R.drawable.icono_antebrazo, listOf(
                Exercise("Calentamiento: movilidad de muñecas y dedos", minutes = 3),
                Exercise("Apretón de pelota blanda (isométrico)", sets = 4, workSec = 20, restSec = 20),
                Exercise("Flexión de muñeca lenta con peso ligero", sets = 3, reps = 15),
                Exercise("Extensión de muñeca lenta con peso ligero", sets = 3, reps = 15),
                Exercise("Estiramiento de flexores y extensores", sets = 2, workSec = 30, restSec = 10)
            )
        ),
        Routine(
            "Rodillas", "Tendón rotuliano / Cuadricipital", "🦵", R.drawable.icono_rodillas, listOf(
                Exercise(
                    "Calentamiento: caminata rápida, subida/bajada suave de escalón o movilidad articular",
                    minutes = 5
                ),
                Exercise(
                    "Sentadilla isométrica en pared con carga (Weighted Wall Sit)",
                    sets = 4, workSec = 30, restSec = 45
                ),
                Exercise(
                    "Sentadilla lenta con talones elevados (Heel-Elevated Goblet Squat)",
                    sets = 3, reps = 10
                ),
                Exercise(
                    "Sentadilla búlgara o step-down excéntrico lento",
                    sets = 3, reps = 8, restSec = 60, side = "por pierna"
                ),
                Exercise(
                    "Cierre: liberación suave de cuádriceps + movilidad de tobillo",
                    sets = 2, workSec = 30, restSec = 10
                )
            )
        ),
        Routine(
            "Tobillos", "Tendón de Aquiles", "🦶", R.drawable.icono_tobillos, listOf(
                Exercise("Calentamiento: caminata suave", minutes = 5),
                Exercise("Elevación de talones isométrica (mantener arriba)", sets = 5, workSec = 30, restSec = 30),
                Exercise("Elevación de talones lenta con ambas piernas", sets = 3, reps = 15),
                Exercise("Descenso lento de talón en escalón", sets = 3, reps = 12),
                Exercise("Estiramiento de gemelo", sets = 2, workSec = 30, restSec = 10)
            )
        )
    )

    /** Zona recomendada por defecto. */
    val defaultMain: Int
        get() = all.indexOfFirst { it.name == "Rodillas" }.coerceAtLeast(0)
}
