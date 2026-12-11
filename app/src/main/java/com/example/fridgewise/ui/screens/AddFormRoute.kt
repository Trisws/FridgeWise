package com.example.fridgewise.ui.screens

import com.example.fridgewise.assistant.ParsedItem
import java.net.URLEncoder

/**
 * Builds the add-form route pre-filled from an assistant [ParsedItem]. Values are percent-encoded (UTF-8, spaces as
 * %20, literal '+' as %2B) so Navigation's query decoding returns them unchanged.
 */
internal fun prefilledAddFormRoute(
    base: String,
    item: ParsedItem,
    nameKey: String,
    qtyKey: String,
    unitKey: String,
    expiryKey: String,
    storageKey: String,
): String = buildString {
    append("$base?$nameKey=${encodeQueryValue(item.name)}")
    append("&$qtyKey=${item.quantity}")
    append("&$unitKey=${item.unit.name}")
    item.expiry?.let { append("&$expiryKey=$it") }
    append("&$storageKey=${item.storage.name}")
}

internal fun encodeQueryValue(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
