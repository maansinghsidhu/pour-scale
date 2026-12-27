package com.northfield.pourscale.ui.components

import androidx.annotation.StringRes
import com.northfield.pourscale.R

enum class ScalerStage(
    val stepNumber: Int,
    val shortTitle: String,
    @StringRes val titleRes: Int,
    val tag: String,
) {
    PROFILE(1, "Profile", R.string.stage_profile_title, "stage_tab_profile"),
    MATRIX(2, "Matrix", R.string.stage_matrix_title, "stage_tab_matrix"),
    QUOTE(3, "Quote", R.string.stage_quote_title, "stage_tab_quote"),
}
