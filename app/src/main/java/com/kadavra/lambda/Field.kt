package com.kadavra.lambda

import kotlin.math.*
import kotlin.random.Random

enum class MathematicalFamily {
    FRACTAL,
    SPIRAL,
    GRID,
    INTERFERENCE,
    CHAOTIC,
    HYBRID
}

/**
 * A complete description of one point in the shared mathematical field.
 *
 * Visual and audio renderers can interpret the same sample differently
 * without creating unrelated mathematical structures.
 */
data class FieldPoint(
    val value: Double,
    val phase: Double,
    val density: Double,
    val flowX: Double = 0.0,
    val flowY: Double = 0.0,
    val energy: Double = 0.0,
    val coherence: Double = 0.0,
    val normalizedTime: Double = 0.0
)

/**
 * A spatial snapshot of the composition field.
 *
 * Samples are stored row by row, from top-left to bottom-right.
 */
data class FieldFrame(
    val columns: Int,
    val rows: Int,
    val timeSeconds: Double,
    val samples: List<FieldPoint>
) {
    operator fun get(column: Int, row: Int): FieldPoint {
        require(column in 0 until columns)
        require(row in 0 until rows)

        return samples[row * columns + column]
    }
}

data class CompositionParameters(
    val scale: Double,
    val rotation: Double,
    val complexity: Double,
    val frequency: Double,
    val symmetry: Int
)

data class MathematicalComposition(
    val seed: Long,
    val durationSeconds: Int,
    val family: MathematicalFamily,
    val parameters: CompositionParameters
) {

    /**
     * 1.10.1: the field's value alone at one coordinate (−1..1), allocation-free — what [evaluate] derives the rest from
     * (a modulation source reads it on the audio thread).
     */
    fun valueAt(
        x: Double,
        y: Double,
        timeSeconds: Double
    ): Double {

        val nx = x * parameters.scale
        val ny = y * parameters.scale

        val angle = parameters.rotation

        val rx = nx * cos(angle) - ny * sin(angle)
        val ry = nx * sin(angle) + ny * cos(angle)

        val safeDuration = durationSeconds.coerceAtLeast(1)
        val normalizedTime =
            (timeSeconds / safeDuration).coerceIn(0.0, 1.0)

        return when (family) {

            MathematicalFamily.SPIRAL -> {
                val radius = hypot(rx, ry)
                val theta = atan2(ry, rx)

                sin(
                    theta * parameters.symmetry +
                    radius * parameters.frequency * 8.0 -
                    normalizedTime * parameters.complexity * 12.0
                )
            }

            MathematicalFamily.GRID -> {
                val gx = sin(rx * parameters.frequency * 8.0)
                val gy = sin(ry * parameters.frequency * 8.0)

                gx * gy
            }

            MathematicalFamily.INTERFERENCE -> {
                val a = sin(
                    rx * parameters.frequency * 6.0 +
                    normalizedTime * 10.0
                )

                val b = cos(
                    ry * parameters.frequency * 7.0 -
                    normalizedTime * 8.0
                )

                (a + b) * 0.5
            }

            MathematicalFamily.CHAOTIC -> {
                val a = sin(
                    ry * parameters.complexity * 9.0 +
                    normalizedTime * 5.0
                )

                val b = cos(
                    rx * parameters.frequency * 11.0 -
                    a * 3.0
                )

                sin(a * b * 5.0)
            }

            MathematicalFamily.FRACTAL -> {
                fractalValue(rx, ry, normalizedTime)
            }

            MathematicalFamily.HYBRID -> {
                val spiral = sin(
                    atan2(ry, rx) * parameters.symmetry +
                    hypot(rx, ry) * 12.0 -
                    normalizedTime * 8.0
                )

                val grid = sin(rx * 9.0) *
                    cos(ry * 9.0)

                val interference = sin(
                    (rx + ry) * 13.0 + normalizedTime * 6.0
                )

                spiral * 0.4 +
                    grid * 0.3 +
                    interference * 0.3
            }
        }.coerceIn(-1.0, 1.0)
    }

    /**
     * Evaluates the shared field at one spatial and temporal coordinate (its value from [valueAt]).
     *
     * Coordinates normally range from -1.0 to 1.0.
     * Time is expressed in seconds.
     */
    fun evaluate(
        x: Double,
        y: Double,
        timeSeconds: Double
    ): FieldPoint {

        val nx = x * parameters.scale
        val ny = y * parameters.scale

        val angle = parameters.rotation

        val rx = nx * cos(angle) - ny * sin(angle)
        val ry = nx * sin(angle) + ny * cos(angle)

        val safeDuration = durationSeconds.coerceAtLeast(1)
        val normalizedTime =
            (timeSeconds / safeDuration).coerceIn(0.0, 1.0)

        val normalized = valueAt(x, y, timeSeconds)

        val phase = atan2(
            sin(normalized * PI),
            cos(normalized * PI)
        )

        val density = abs(
            sin(normalized * parameters.complexity * PI)
        )

        // Directional information derived from the same field sample.
        val spatialAngle = atan2(ry, rx)
        val flowAngle = phase + spatialAngle

        val flowX = cos(flowAngle)
        val flowY = sin(flowAngle)

        // Shared descriptors for visual intensity and sound dynamics.
        val energy = sqrt(
            normalized * normalized * 0.65 +
            density * density * 0.35
        ).coerceIn(0.0, 1.0)

        val coherence = (
            (1.0 - abs(normalized)) * 0.5 +
            (1.0 - density) * 0.5
        ).coerceIn(0.0, 1.0)

        return FieldPoint(
            value = normalized,
            phase = phase,
            density = density,
            flowX = flowX,
            flowY = flowY,
            energy = energy,
            coherence = coherence,
            normalizedTime = normalizedTime
        )
    }

    /**
     * Generates a complete spatial snapshot of the same field.
     *
     * The resulting frame can be consumed by visual or audio systems.
     */
    fun sampleGrid(
        columns: Int,
        rows: Int,
        timeSeconds: Double
    ): FieldFrame {

        require(columns in 2..2048) {
            "Columns must be between 2 and 2048."
        }

        require(rows in 2..2048) {
            "Rows must be between 2 and 2048."
        }

        require(columns.toLong() * rows.toLong() <= 1_000_000L) {
            "Field frame exceeds the maximum sample count."
        }

        val samples = ArrayList<FieldPoint>(columns * rows)

        for (row in 0 until rows) {
            val y = 1.0 - 2.0 * row / (rows - 1).toDouble()

            for (column in 0 until columns) {
                val x = -1.0 +
                    2.0 * column / (columns - 1).toDouble()

                samples.add(
                    evaluate(x, y, timeSeconds)
                )
            }
        }

        return FieldFrame(
            columns = columns,
            rows = rows,
            timeSeconds = timeSeconds,
            samples = samples
        )
    }

    private fun fractalValue(
        x: Double,
        y: Double,
        time: Double
    ): Double {

        val cx = x * 0.72 - 0.35 +
            sin(time * 2.0) * 0.035

        val cy = y * 0.72 +
            cos(time * 1.7) * 0.035

        var zx = 0.0
        var zy = 0.0
        var iteration = 0

        val maxIterations =
            (24 + parameters.complexity * 24).toInt()

        while (
            zx * zx + zy * zy < 256.0 &&
            iteration < maxIterations
        ) {
            val nextX = zx * zx - zy * zy + cx
            val nextY = 2.0 * zx * zy + cy

            zx = nextX
            zy = nextY

            iteration++
        }

        return if (iteration >= maxIterations) {
            -1.0
        } else {
            (iteration.toDouble() / maxIterations) * 2.0 - 1.0
        }
    }

    companion object {

        fun generate(
            seed: Long = Random.nextLong()
        ): MathematicalComposition {

            val random = Random(seed)

            val family = MathematicalFamily.values()[
                random.nextInt(MathematicalFamily.values().size)
            ]

            val parameters = CompositionParameters(
                scale = random.nextDouble(0.7, 2.8),
                rotation = random.nextDouble(0.0, PI * 2.0),
                complexity = random.nextDouble(0.5, 2.5),
                frequency = random.nextDouble(0.5, 3.5),
                symmetry = random.nextInt(2, 13)
            )

            return MathematicalComposition(
                seed = seed,
                durationSeconds = random.nextInt(30, 181),
                family = family,
                parameters = parameters
            )
        }
    }
}
