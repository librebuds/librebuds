// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import io.github.librebuds.R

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
    val table: Map<String, Map<Int, ColourArt>> = mapOf(
        "freebuds-5" to mapOf(
            0x00 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_5_00,
                right = R.drawable.battery_bud_right_freebuds_5_00,
                case = R.drawable.battery_case_freebuds_5_00,
                thumbnail = R.drawable.thumb_buds_freebuds_5_00,
                clipLight = R.raw.popup_freebuds_5_00_light,
                clipDark = R.raw.popup_freebuds_5_00_dark,
            ),
        ),
        "freebuds-6" to mapOf(
            0x02 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_6_02,
                right = R.drawable.battery_bud_right_freebuds_6_02,
                case = R.drawable.battery_case_freebuds_6_02,
                thumbnail = R.drawable.thumb_buds_freebuds_6_02,
                clipLight = R.raw.popup_freebuds_6_02_light,
                clipDark = R.raw.popup_freebuds_6_02_dark,
            ),
            0x07 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_6_07,
                right = R.drawable.battery_bud_right_freebuds_6_07,
                case = R.drawable.battery_case_freebuds_6_07,
                thumbnail = R.drawable.thumb_buds_freebuds_6_07,
                clipLight = R.raw.popup_freebuds_6_07_light,
                clipDark = R.raw.popup_freebuds_6_07_dark,
            ),
            0x17 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_6_17,
                right = R.drawable.battery_bud_right_freebuds_6_17,
                case = R.drawable.battery_case_freebuds_6_17,
                thumbnail = R.drawable.thumb_buds_freebuds_6_17,
                clipLight = R.raw.popup_freebuds_6_17_light,
                clipDark = R.raw.popup_freebuds_6_17_dark,
            ),
        ),
        "freebuds-pro-3" to mapOf(
            0x00 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_3_00,
                right = R.drawable.battery_bud_right_freebuds_pro_3_00,
                case = R.drawable.battery_case_freebuds_pro_3_00,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_3_00,
                clipLight = R.raw.popup_freebuds_pro_3_00_light,
                clipDark = R.raw.popup_freebuds_pro_3_00_dark,
            ),
        ),
        "freebuds-pro-5" to mapOf(
            0x07 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_5_07,
                right = R.drawable.battery_bud_right_freebuds_pro_5_07,
                case = R.drawable.battery_case_freebuds_pro_5_07,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_5_07,
                clipLight = R.raw.popup_freebuds_pro_5_07_light,
                clipDark = R.raw.popup_freebuds_pro_5_07_dark,
            ),
        ),
    )

    fun find(profileId: String?, variant: Int?, table: Map<String, Map<Int, ColourArt>> = this.table): ColourArt? =
        table[profileId]?.get(variant)
}
