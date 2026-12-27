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
        "freebuds-3" to mapOf(
            0x01 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_3_01,
                right = R.drawable.battery_bud_right_freebuds_3_01,
                case = R.drawable.battery_case_freebuds_3_01,
                thumbnail = R.drawable.thumb_buds_freebuds_3_01,
                clipLight = R.raw.popup_freebuds_3_01_light,
                clipDark = R.raw.popup_freebuds_3_01_dark,
            ),
            0x02 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_3_02,
                right = R.drawable.battery_bud_right_freebuds_3_02,
                case = R.drawable.battery_case_freebuds_3_02,
                thumbnail = R.drawable.thumb_buds_freebuds_3_02,
                clipLight = R.raw.popup_freebuds_3_02_light,
                clipDark = R.raw.popup_freebuds_3_02_dark,
            ),
        ),
        "freebuds-4" to mapOf(
            0x01 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_4_01,
                right = R.drawable.battery_bud_right_freebuds_4_01,
                case = R.drawable.battery_case_freebuds_4_01,
                thumbnail = R.drawable.thumb_buds_freebuds_4_01,
                clipLight = R.raw.popup_freebuds_4_01_light,
                clipDark = R.raw.popup_freebuds_4_01_dark,
            ),
            0x02 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_4_02,
                right = R.drawable.battery_bud_right_freebuds_4_02,
                case = R.drawable.battery_case_freebuds_4_02,
                thumbnail = R.drawable.thumb_buds_freebuds_4_02,
                clipLight = R.raw.popup_freebuds_4_02_light,
                clipDark = R.raw.popup_freebuds_4_02_dark,
            ),
        ),
        "freebuds-5" to mapOf(
            0x00 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_5_00,
                right = R.drawable.battery_bud_right_freebuds_5_00,
                case = R.drawable.battery_case_freebuds_5_00,
                thumbnail = R.drawable.thumb_buds_freebuds_5_00,
                clipLight = R.raw.popup_freebuds_5_00_light,
                clipDark = R.raw.popup_freebuds_5_00_dark,
            ),
            0x09 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_5_09,
                right = R.drawable.battery_bud_right_freebuds_5_09,
                case = R.drawable.battery_case_freebuds_5_09,
                thumbnail = R.drawable.thumb_buds_freebuds_5_09,
                clipLight = R.raw.popup_freebuds_5_09_light,
                clipDark = R.raw.popup_freebuds_5_09_dark,
            ),
            0x10 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_5_10,
                right = R.drawable.battery_bud_right_freebuds_5_10,
                case = R.drawable.battery_case_freebuds_5_10,
                thumbnail = R.drawable.thumb_buds_freebuds_5_10,
                clipLight = R.raw.popup_freebuds_5_10_light,
                clipDark = R.raw.popup_freebuds_5_10_dark,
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
        "freebuds-pro-2" to mapOf(
            0x0E to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_2_0e,
                right = R.drawable.battery_bud_right_freebuds_pro_2_0e,
                case = R.drawable.battery_case_freebuds_pro_2_0e,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_2_0e,
                clipLight = R.raw.popup_freebuds_pro_2_0e_light,
                clipDark = R.raw.popup_freebuds_pro_2_0e_dark,
            ),
            0x10 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_2_10,
                right = R.drawable.battery_bud_right_freebuds_pro_2_10,
                case = R.drawable.battery_case_freebuds_pro_2_10,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_2_10,
                clipLight = R.raw.popup_freebuds_pro_2_10_light,
                clipDark = R.raw.popup_freebuds_pro_2_10_dark,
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
            0x04 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_3_04,
                right = R.drawable.battery_bud_right_freebuds_pro_3_04,
                case = R.drawable.battery_case_freebuds_pro_3_04,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_3_04,
                clipLight = R.raw.popup_freebuds_pro_3_04_light,
                clipDark = R.raw.popup_freebuds_pro_3_04_dark,
            ),
            0x05 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_3_05,
                right = R.drawable.battery_bud_right_freebuds_pro_3_05,
                case = R.drawable.battery_case_freebuds_pro_3_05,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_3_05,
                clipLight = R.raw.popup_freebuds_pro_3_05_light,
                clipDark = R.raw.popup_freebuds_pro_3_05_dark,
            ),
            0x14 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_3_14,
                right = R.drawable.battery_bud_right_freebuds_pro_3_14,
                case = R.drawable.battery_case_freebuds_pro_3_14,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_3_14,
                clipLight = R.raw.popup_freebuds_pro_3_14_light,
                clipDark = R.raw.popup_freebuds_pro_3_14_dark,
            ),
        ),
        "freebuds-pro-4" to mapOf(
            0x04 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_4_04,
                right = R.drawable.battery_bud_right_freebuds_pro_4_04,
                case = R.drawable.battery_case_freebuds_pro_4_04,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_4_04,
                clipLight = R.raw.popup_freebuds_pro_4_04_light,
                clipDark = R.raw.popup_freebuds_pro_4_04_dark,
            ),
            0x14 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_4_14,
                right = R.drawable.battery_bud_right_freebuds_pro_4_14,
                case = R.drawable.battery_case_freebuds_pro_4_14,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_4_14,
                clipLight = R.raw.popup_freebuds_pro_4_14_light,
                clipDark = R.raw.popup_freebuds_pro_4_14_dark,
            ),
            0x16 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_4_16,
                right = R.drawable.battery_bud_right_freebuds_pro_4_16,
                case = R.drawable.battery_case_freebuds_pro_4_16,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_4_16,
                clipLight = R.raw.popup_freebuds_pro_4_16_light,
                clipDark = R.raw.popup_freebuds_pro_4_16_dark,
            ),
            0x18 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_4_18,
                right = R.drawable.battery_bud_right_freebuds_pro_4_18,
                case = R.drawable.battery_case_freebuds_pro_4_18,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_4_18,
                clipLight = R.raw.popup_freebuds_pro_4_18_light,
                clipDark = R.raw.popup_freebuds_pro_4_18_dark,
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
            0x0E to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_5_0e,
                right = R.drawable.battery_bud_right_freebuds_pro_5_0e,
                case = R.drawable.battery_case_freebuds_pro_5_0e,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_5_0e,
                clipLight = R.raw.popup_freebuds_pro_5_0e_light,
                clipDark = R.raw.popup_freebuds_pro_5_0e_dark,
            ),
            0x14 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_5_14,
                right = R.drawable.battery_bud_right_freebuds_pro_5_14,
                case = R.drawable.battery_case_freebuds_pro_5_14,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_5_14,
                clipLight = R.raw.popup_freebuds_pro_5_14_light,
                clipDark = R.raw.popup_freebuds_pro_5_14_dark,
            ),
            0x17 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_5_17,
                right = R.drawable.battery_bud_right_freebuds_pro_5_17,
                case = R.drawable.battery_case_freebuds_pro_5_17,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_5_17,
                clipLight = R.raw.popup_freebuds_pro_5_17_light,
                clipDark = R.raw.popup_freebuds_pro_5_17_dark,
            ),
            0x18 to ColourArt(
                left = R.drawable.battery_bud_left_freebuds_pro_5_18,
                right = R.drawable.battery_bud_right_freebuds_pro_5_18,
                case = R.drawable.battery_case_freebuds_pro_5_18,
                thumbnail = R.drawable.thumb_buds_freebuds_pro_5_18,
                clipLight = R.raw.popup_freebuds_pro_5_18_light,
                clipDark = R.raw.popup_freebuds_pro_5_18_dark,
            ),
        ),
    )

    fun find(profileId: String?, variant: Int?, table: Map<String, Map<Int, ColourArt>> = this.table): ColourArt? =
        table[profileId]?.get(variant)
}
