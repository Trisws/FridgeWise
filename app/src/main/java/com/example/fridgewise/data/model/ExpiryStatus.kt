package com.example.fridgewise.data.model

/**
 * Expiry status of a food item relative to today.
 * Rules (see docs/01-requirements.md §1): EXPIRED < 0 days, TODAY = 0, SOON 1..3, FRESH > 3.
 */
enum class ExpiryStatus { FRESH, SOON, TODAY, EXPIRED }
