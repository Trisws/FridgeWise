package com.example.fridgewise.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.fridgewise.R
import com.example.fridgewise.data.model.FoodUnit
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Display format for dates across the app: dd/MM/yyyy. */
private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private val quantityFormat: NumberFormat =
    NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).apply { maximumFractionDigits = 2 }

private val priceFormat: NumberFormat =
    NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).apply { maximumFractionDigits = 0 }

fun formatDate(date: LocalDate): String = date.format(dateFormatter)

/** 1.0 -> "1", 0.5 -> "0,5" (Vietnamese decimal separator). */
fun formatQuantity(quantity: Double): String = synchronized(quantityFormat) { quantityFormat.format(quantity) }

/** 32000 -> "32.000" (vi-VN grouping, no currency). */
fun formatPrice(priceVnd: Long): String = synchronized(priceFormat) { priceFormat.format(priceVnd) }

/** Quantity plus unit label, e.g. "1 chai", "0,5 kg". */
@Composable
fun quantityText(quantity: Double, unit: FoodUnit): String =
    stringResource(R.string.quantity_with_unit, formatQuantity(quantity), stringResource(unit.labelRes()))

/** Price with currency, e.g. "32.000 ₫". */
@Composable
fun priceText(price: Long): String = stringResource(R.string.price_vnd, formatPrice(price))
