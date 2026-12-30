package com.example.data

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.ui.theme.CategoryBillsColor
import com.example.ui.theme.CategoryCarColor
import com.example.ui.theme.CategoryFoodColor
import com.example.ui.theme.CategoryOtherColor
import com.example.ui.theme.CategoryShoppingColor

enum class ExpenseCategory(
    val key: String,
    @StringRes val labelRes: Int,
    val color: Color,
    val icon: ImageVector
) {
    FOOD(
        key = "FOOD",
        labelRes = R.string.category_food,
        color = CategoryFoodColor,
        icon = Icons.Rounded.Restaurant
    ),
    CAR(
        key = "CAR",
        labelRes = R.string.category_car,
        color = CategoryCarColor,
        icon = Icons.Rounded.DirectionsCar
    ),
    BILLS(
        key = "BILLS",
        labelRes = R.string.category_bills,
        color = CategoryBillsColor,
        icon = Icons.Rounded.ReceiptLong
    ),
    SHOPPING(
        key = "SHOPPING",
        labelRes = R.string.category_shopping,
        color = CategoryShoppingColor,
        icon = Icons.Rounded.ShoppingBag
    ),
    OTHER(
        key = "OTHER",
        labelRes = R.string.category_other,
        color = CategoryOtherColor,
        icon = Icons.Rounded.Category
    );

    companion object {
        fun fromKey(key: String): ExpenseCategory =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OTHER
    }
}
