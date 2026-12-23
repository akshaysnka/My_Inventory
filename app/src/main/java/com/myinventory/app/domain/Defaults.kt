package com.myinventory.app.domain

import java.time.DayOfWeek

private fun at(location: Location, vararg names: String) = names.map { Item(name = it, location = location) }

val DEFAULT_ITEMS: List<Item> =
    at(
        Location.FRIDGE,
        "Broccoli", "Carrots", "Beans", "Tomatoes", "Capsicum", "Palak", "Coriander leaves",
        "Green chillies", "Ginger", "Curry leaves", "Lemons", "Dahi", "Milk", "Paneer",
    ) + at(
        Location.PANTRY,
        "Basmati rice", "Toor dal", "Moong dal", "Chana dal", "Urad dal", "Atta", "Rava", "Poha",
        "Onions", "Potatoes", "Garlic", "Tamarind", "Jaggery", "Sugar", "Salt", "Cooking oil", "Ghee",
    ) + at(
        Location.SPICE_RACK,
        "Turmeric", "Red chilli powder", "Coriander powder", "Cumin seeds", "Mustard seeds",
        "Garam masala", "Sambar powder", "Rasam powder", "Hing", "Methi seeds",
    ) + at(
        Location.FREEZER,
        "Frozen peas", "Frozen mixed vegetables", "Frozen corn",
    )

val DEFAULT_REMINDER = Reminder(
    label = "Review fridge & pantry",
    days = setOf(DayOfWeek.SUNDAY),
    hour = 10,
    minute = 0,
    enabled = true,
)
