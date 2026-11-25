package com.mijo.recipebox.data.local.entity

enum class RecipeCategory(val label: String, val emoji: String) {
    BREAKFAST("Breakfast", "🥞"),
    MAIN("Mains", "🍲"),
    SALAD("Salads", "🥗"),
    SNACK("Snacks", "🥨"),
    DESSERT("Desserts", "🍰"),
    DRINK("Drinks", "🥤")
}

/** Supermarket aisle: used to sort the shopping list the way you walk in the store. */
enum class Aisle(val label: String, val emoji: String) {
    PRODUCE("Fruits & veg", "🥬"),
    BAKERY("Bakery", "🥖"),
    DAIRY("Dairy & eggs", "🥛"),
    MEAT_FISH("Meat & fish", "🍗"),
    PANTRY("Pantry staples", "🥫"),
    SPICES("Herbs & spices", "🧂"),
    FROZEN("Frozen", "🧊"),
    DRINKS("Drinks", "🧃"),
    OTHER("Other", "🛒")
}

enum class MeasureUnit(val short: String, val plural: String = short) {
    GRAM("g"),
    KILOGRAM("kg"),
    MILLILITER("ml"),
    LITER("l"),
    TEASPOON("tsp"),
    TABLESPOON("tbsp"),
    CUP("cup", "cups"),
    PIECE("pc", "pcs"),
    SLICE("slice", "slices"),
    CLOVE("clove", "cloves"),
    LEAF("leaf", "leaves"),
    PINCH("pinch", "pinches"),
    CAN("can", "cans")
}
