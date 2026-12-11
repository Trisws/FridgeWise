package com.example.fridgewise.assistant

/** Closed set of things the assistant helps with. Anything else is [OUT_OF_SCOPE] and gets a fixed refusal. */
enum class AssistantIntent { RECIPE, INVENTORY_QUERY, ADD_ITEM, STORAGE_TIP, APP_HELP, OUT_OF_SCOPE }
