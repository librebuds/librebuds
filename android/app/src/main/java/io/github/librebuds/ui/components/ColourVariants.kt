// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes

/** All pictures of one model in one colour: the battery view, the thumbnail and the case-opening clips. */
data class ColourArt(
    @param:DrawableRes val left: Int,
    @param:DrawableRes val right: Int,
    @param:DrawableRes val case: Int,
    @param:DrawableRes val thumbnail: Int,
    @param:RawRes val clipLight: Int,
    @param:RawRes val clipDark: Int,
)

/**
 * Pictures of the colours a model comes in, by profile id and colour variant (the `subModelId` the
 * earbuds report in their case beacon and device info). Only colours that differ from the model's
 * standard picture are listed. Everything else, an unknown or missing variant included, gets the
 * standard picture ([ProductArt], [io.github.librebuds.popup.PopupVideos]), which shows the white
 * version: variant 00 of FreeBuds 3 and 4, 01 (also sold as 02 and 06) of FreeBuds 5, and 01 of
 * FreeBuds 6 and Pro 2 to Pro 5.
 *
 * To add a colour, put its files next to the others (standard names plus `_<variant in lower-case hex>`)
 * and add its entry here.
 */
object ColourVariants {
    val table: Map<String, Map<Int, ColourArt>> = emptyMap()

    fun find(profileId: String?, variant: Int?, table: Map<String, Map<Int, ColourArt>> = this.table): ColourArt? =
        table[profileId]?.get(variant)
}
