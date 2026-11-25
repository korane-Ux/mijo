package com.mijo.recipebox.domain

import com.mijo.recipebox.data.local.entity.Aisle

/**
 * When the user types a brand-new ingredient, Mijo guesses its aisle and emoji
 * so the shopping list stays sorted without extra questions (less friction).
 */
object IngredientGuesser {

    data class Guess(val aisle: Aisle, val emoji: String)

    private val rules: List<Triple<List<String>, Aisle, String>> = listOf(
        Triple(listOf("black pepper", "poivre"), Aisle.SPICES, "🧂"),
        Triple(listOf("coconut milk", "lait de coco"), Aisle.PANTRY, "🥥"),
        Triple(listOf("ice cream", "frozen", "surgele", "glace"), Aisle.FROZEN, "🧊"),
        Triple(listOf("egg", "oeuf"), Aisle.DAIRY, "🥚"),
        Triple(listOf("milk", "lait"), Aisle.DAIRY, "🥛"),
        Triple(listOf("yogurt", "yaourt", "yoghurt"), Aisle.DAIRY, "🥛"),
        Triple(listOf("butter", "beurre"), Aisle.DAIRY, "🧈"),
        Triple(listOf("cheese", "fromage", "parmesan", "mozzarella", "feta", "cheddar"), Aisle.DAIRY, "🧀"),
        Triple(listOf("cream", "creme"), Aisle.DAIRY, "🥛"),
        Triple(listOf("bread", "pain", "baguette", "dough", "pate a pizza", "tortilla"), Aisle.BAKERY, "🍞"),
        Triple(listOf("chicken", "poulet"), Aisle.MEAT_FISH, "🍗"),
        Triple(listOf("beef", "boeuf", "steak", "pork", "porc", "bacon", "ham", "jambon"), Aisle.MEAT_FISH, "🥩"),
        Triple(listOf("fish", "poisson", "salmon", "saumon", "tuna", "thon", "shrimp", "crevette"), Aisle.MEAT_FISH, "🐟"),
        Triple(listOf("tomato", "tomate"), Aisle.PRODUCE, "🍅"),
        Triple(listOf("avocado", "avocat"), Aisle.PRODUCE, "🥑"),
        Triple(listOf("banana", "banane", "plantain"), Aisle.PRODUCE, "🍌"),
        Triple(listOf("lemon", "citron", "lime"), Aisle.PRODUCE, "🍋"),
        Triple(listOf("apple", "pomme"), Aisle.PRODUCE, "🍎"),
        Triple(listOf("strawberr", "fraise"), Aisle.PRODUCE, "🍓"),
        Triple(listOf("onion", "oignon", "shallot", "echalote"), Aisle.PRODUCE, "🧅"),
        Triple(listOf("garlic", "ail"), Aisle.PRODUCE, "🧄"),
        Triple(listOf("carrot", "carotte"), Aisle.PRODUCE, "🥕"),
        Triple(listOf("potato", "pomme de terre"), Aisle.PRODUCE, "🥔"),
        Triple(listOf("cucumber", "concombre"), Aisle.PRODUCE, "🥒"),
        Triple(listOf("pepper", "poivron"), Aisle.PRODUCE, "🫑"),
        Triple(listOf("basil", "basilic", "parsley", "persil", "mint", "menthe", "coriander", "coriandre", "herb"), Aisle.PRODUCE, "🌿"),
        Triple(listOf("mushroom", "champignon"), Aisle.PRODUCE, "🍄"),
        Triple(listOf("spinach", "epinard", "salad", "salade", "lettuce"), Aisle.PRODUCE, "🥬"),
        Triple(listOf("salt", "sel"), Aisle.SPICES, "🧂"),
        Triple(listOf("chili", "piment", "paprika", "cumin", "curry", "spice", "epice", "cinnamon", "cannelle"), Aisle.SPICES, "🌶️"),
        Triple(listOf("rice", "riz"), Aisle.PANTRY, "🍚"),
        Triple(listOf("pasta", "pates", "spaghetti", "penne", "noodle", "nouille"), Aisle.PANTRY, "🍝"),
        Triple(listOf("flour", "farine"), Aisle.PANTRY, "🌾"),
        Triple(listOf("sugar", "sucre"), Aisle.PANTRY, "🍬"),
        Triple(listOf("oil", "huile"), Aisle.PANTRY, "🫒"),
        Triple(listOf("honey", "miel"), Aisle.PANTRY, "🍯"),
        Triple(listOf("chocolate", "chocolat", "cocoa", "cacao"), Aisle.PANTRY, "🍫"),
        Triple(listOf("bean", "haricot", "chickpea", "pois chiche", "lentil", "lentille"), Aisle.PANTRY, "🫘"),
        Triple(listOf("coconut", "coco"), Aisle.PANTRY, "🥥"),
        Triple(listOf("oat", "avoine", "cereal"), Aisle.PANTRY, "🥣"),
        Triple(listOf("sauce", "soy", "soja", "vinegar", "vinaigre", "mustard", "moutarde"), Aisle.PANTRY, "🥫"),
        Triple(listOf("juice", "jus", "water", "soda", "coffee", "cafe", "tea"), Aisle.DRINKS, "🧃")
    )

    fun guess(name: String): Guess {
        val text = TextNormalizer.normalize(name)
        for ((keys, aisle, emoji) in rules) {
            if (keys.any { text.contains(it) }) return Guess(aisle, emoji)
        }
        return Guess(Aisle.OTHER, "🛒")
    }
}
