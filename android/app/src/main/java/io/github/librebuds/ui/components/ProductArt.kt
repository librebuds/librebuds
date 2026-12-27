// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.ui.components

import androidx.annotation.DrawableRes
import io.github.librebuds.R
import io.github.librebuds.ui.model.BatteryPart

/**
 * Product renders. Most profiles get art picked by their `art` shape: stem buds for "stem", round
 * buds for anything else (including "generic" and unknown shapes). A few profiles instead get their
 * own render, keyed by profile id in [MODEL_OVERRIDES]; the shape is then ignored for that profile.
 * [bud], [part], [thumbnail] and [case] all fall back to the shape-based render when [profileId] is
 * null or has no entry in [MODEL_OVERRIDES]. The `variant` they take is the pair's colour: a colour with
 * its own pictures in [ColourVariants] comes before the model's standard render.
 *
 * The battery view art (left bud, right bud, case) shares one canvas and one bottom baseline, so the
 * three columns line up whatever the model. Each product is fitted to the canvas on its own, so the
 * buds are not drawn at their true size relative to the case.
 */
object ProductArt {
    private data class ModelArt(
        @param:DrawableRes val left: Int,
        @param:DrawableRes val right: Int,
        @param:DrawableRes val thumbnail: Int,
        @param:DrawableRes val case: Int,
    )

    /** Profile id to its own renders, for the profiles that get a model-specific product shot. */
    private val MODEL_OVERRIDES: Map<String, ModelArt> = mapOf(
        "freebuds-3" to ModelArt(
            left = R.drawable.battery_bud_left_freebuds_3,
            right = R.drawable.battery_bud_right_freebuds_3,
            thumbnail = R.drawable.thumb_buds_freebuds_3,
            case = R.drawable.battery_case_freebuds_3,
        ),
        "freebuds-4" to ModelArt(
            left = R.drawable.battery_bud_left_freebuds_4,
            right = R.drawable.battery_bud_right_freebuds_4,
            thumbnail = R.drawable.thumb_buds_freebuds_4,
            case = R.drawable.battery_case_freebuds_4,
        ),
        "freebuds-5" to ModelArt(
            left = R.drawable.battery_bud_left_freebuds_5,
            right = R.drawable.battery_bud_right_freebuds_5,
            thumbnail = R.drawable.thumb_buds_freebuds_5,
            case = R.drawable.battery_case_freebuds_5,
        ),
        "freebuds-6" to ModelArt(
            left = R.drawable.battery_bud_left_freebuds_6,
            right = R.drawable.battery_bud_right_freebuds_6,
            thumbnail = R.drawable.thumb_buds_freebuds_6,
            case = R.drawable.battery_case_freebuds_6,
        ),
        "freebuds-pro-5" to ModelArt(
            left = R.drawable.battery_bud_left_freebuds_pro_5,
            right = R.drawable.battery_bud_right_freebuds_pro_5,
            thumbnail = R.drawable.thumb_buds_freebuds_pro_5,
            case = R.drawable.battery_case_freebuds_pro_5,
        ),
        "freebuds-pro-2" to ModelArt(
            left = R.drawable.battery_bud_left_freebuds_pro_2,
            right = R.drawable.battery_bud_right_freebuds_pro_2,
            thumbnail = R.drawable.thumb_buds_freebuds_pro_2,
            case = R.drawable.battery_case_freebuds_pro_2,
        ),
        "freebuds-pro-3" to ModelArt(
            left = R.drawable.battery_bud_left_freebuds_pro_3,
            right = R.drawable.battery_bud_right_freebuds_pro_3,
            thumbnail = R.drawable.thumb_buds_freebuds_pro_3,
            case = R.drawable.battery_case_freebuds_pro_3,
        ),
        "freebuds-pro-4" to ModelArt(
            left = R.drawable.battery_bud_left_freebuds_pro_4,
            right = R.drawable.battery_bud_right_freebuds_pro_4,
            thumbnail = R.drawable.thumb_buds_freebuds_pro_4,
            case = R.drawable.battery_case_freebuds_pro_4,
        ),
    )

    /** The pair's own colour when there are pictures of it, else the model's standard picture; null for models without either. */
    private fun modelArt(profileId: String?, variant: Int?): ModelArt? =
        ColourVariants.find(profileId, variant)?.let { ModelArt(it.left, it.right, it.thumbnail, it.case) } ?: MODEL_OVERRIDES[profileId]

    /** One earbud above its battery ring, the same canvas and baseline as [case]. */
    @DrawableRes
    fun bud(left: Boolean, shape: String, profileId: String? = null, variant: Int? = null): Int {
        val model = modelArt(profileId, variant)
        if (model != null) return if (left) model.left else model.right
        return when {
            shape == "stem" && left -> R.drawable.battery_bud_left_stem
            shape == "stem" -> R.drawable.battery_bud_right_stem
            left -> R.drawable.battery_bud_left_round
            else -> R.drawable.battery_bud_right_round
        }
    }

    /** The picture for one slot of the battery view. */
    @DrawableRes
    fun part(part: BatteryPart, shape: String, profileId: String? = null, variant: Int? = null): Int = when (part) {
        BatteryPart.LEFT -> bud(true, shape, profileId, variant)
        BatteryPart.RIGHT -> bud(false, shape, profileId, variant)
        BatteryPart.CASE -> case(profileId, variant)
    }

    /** Small earbuds for a pair switcher row, cropped tight for a tile. */
    @DrawableRes
    fun thumbnail(shape: String, profileId: String? = null, variant: Int? = null): Int =
        modelArt(profileId, variant)?.thumbnail
            ?: if (shape == "stem") R.drawable.thumb_buds_stem else R.drawable.thumb_buds_round

    /** The case, the same canvas and baseline as [bud]. Shapeless: only [profileId] can override it. */
    @DrawableRes
    fun case(profileId: String? = null, variant: Int? = null): Int =
        modelArt(profileId, variant)?.case ?: R.drawable.battery_case
}
