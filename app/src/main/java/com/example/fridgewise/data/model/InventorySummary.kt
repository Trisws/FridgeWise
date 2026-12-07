package com.example.fridgewise.data.model

/** Dashboard counters. [inStock] counts every item that is not expired. */
data class InventorySummary(
    val inStock: Int,
    val today: Int,
    val soon: Int,
    val expired: Int,
)
