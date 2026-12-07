package com.example.fridgewise.ui.components

import androidx.annotation.StringRes
import com.example.fridgewise.R
import com.example.fridgewise.data.model.FoodUnit

/** Vietnamese label resource for a [FoodUnit]. */
@StringRes
fun FoodUnit.labelRes(): Int = when (this) {
    FoodUnit.PIECE -> R.string.unit_piece
    FoodUnit.GRAM -> R.string.unit_gram
    FoodUnit.KILOGRAM -> R.string.unit_kilogram
    FoodUnit.MILLILITER -> R.string.unit_milliliter
    FoodUnit.LITER -> R.string.unit_liter
    FoodUnit.BOX -> R.string.unit_box
    FoodUnit.PACK -> R.string.unit_pack
    FoodUnit.BOTTLE -> R.string.unit_bottle
    FoodUnit.FRUIT -> R.string.unit_fruit
}
