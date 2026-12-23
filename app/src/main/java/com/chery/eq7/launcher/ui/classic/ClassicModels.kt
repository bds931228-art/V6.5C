package com.chery.eq7.launcher.ui.classic

enum class ClassicGaugeStyle { DIGITAL, NUMERIC }
enum class ClassicAppTheme { NIGHT, DAY }
enum class ClassicDriveMode { ECO, NORMAL, SPORT, ONE_PEDAL }
enum class ClassicLeftWidget { CLOCK, CHARGE, PEDAL, COMPASS }

enum class ClassicUiScale(
    val textScale: Float,
    val iconScale: Float,
    val padScale: Float,
    val barHeightScale: Float,
    val gaugeTextScale: Float
) {
    NORMAL(1.00f, 1.00f, 1.00f, 1.00f, 1.00f),
    LARGE(1.14f, 1.12f, 1.06f, 1.08f, 1.10f),
    XLARGE(1.28f, 1.24f, 1.12f, 1.16f, 1.18f),
    LARGEST(1.42f, 1.36f, 1.18f, 1.24f, 1.26f)
}
