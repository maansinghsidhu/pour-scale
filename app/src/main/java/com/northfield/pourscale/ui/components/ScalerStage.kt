package com.northfield.pourscale.ui.components

enum class ScalerStage(
    val stepNumber: Int,
    val shortTitle: String,
    val tag: String,
) {
    PROFILE(1, "Profile", "stage_tab_profile"),
    MATRIX(2, "Matrix", "stage_tab_matrix"),
    QUOTE(3, "Quote", "stage_tab_quote"),
}
