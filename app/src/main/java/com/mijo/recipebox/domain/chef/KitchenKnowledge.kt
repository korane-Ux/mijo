package com.mijo.recipebox.domain.chef

import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.domain.TextNormalizer
import java.util.Locale
import kotlin.math.roundToInt

/** Finds which known ingredients a sentence talks about (English + French aliases). */
object IngredientMatcher {

    /** alias (normalized) -> canonical ingredient name (normalized). */
    private val aliases = mapOf(
        "egg" to "eggs", "oeuf" to "eggs", "oeufs" to "eggs",
        "pain" to "bread", "toast" to "bread",
        "avocat" to "avocado", "avocats" to "avocado", "avocados" to "avocado",
        "lait" to "milk", "farine" to "flour", "sucre" to "sugar", "beurre" to "butter",
        "tomate" to "tomato", "tomates" to "tomato", "tomatoes" to "tomato",
        "riz" to "rice", "poulet" to "chicken breast", "chicken" to "chicken breast",
        "oignon" to "onion", "oignons" to "onion", "onions" to "onion",
        "ail" to "garlic", "citron" to "lemon", "lemons" to "lemon",
        "banane" to "banana", "bananes" to "banana", "bananas" to "banana",
        "fraise" to "strawberries", "fraises" to "strawberries", "strawberry" to "strawberries",
        "pates" to "spaghetti", "pasta" to "spaghetti",
        "chocolat" to "dark chocolate", "chocolate" to "dark chocolate",
        "miel" to "honey", "yaourt" to "greek yogurt", "yogurt" to "greek yogurt", "yoghurt" to "greek yogurt",
        "concombre" to "cucumber", "pois chiches" to "chickpeas", "chickpea" to "chickpeas",
        "plantains" to "plantain", "basilic" to "basil", "huile" to "olive oil", "oil" to "olive oil",
        "mozza" to "mozzarella", "avoine" to "oats", "flocons d avoine" to "oats", "oat" to "oats",
        "lait de coco" to "coconut milk", "coco" to "coconut milk", "sauce soja" to "soy sauce", "soja" to "soy sauce",
        "piment" to "chili flakes", "chili" to "chili flakes", "sel" to "salt", "poivre" to "black pepper",
        "pepper" to "black pepper", "pate a pizza" to "pizza dough", "curry" to "green curry paste"
    )

    fun find(text: String, ingredients: List<IngredientEntity>): List<IngredientEntity> {
        val normalized = TextNormalizer.words(text).joinToString(" ")
        val found = LinkedHashSet<IngredientEntity>()
        val byName = ingredients.associateBy { TextNormalizer.normalize(it.name) }
        for ((name, ingredient) in byName) {
            val singular = name.removeSuffix("es").takeIf { it.length > 2 && name.endsWith("es") }
                ?: name.removeSuffix("s").takeIf { it.length > 2 && name.endsWith("s") }
            if (TextNormalizer.containsPhrase(normalized, name) ||
                (singular != null && TextNormalizer.containsPhrase(normalized, singular))
            ) found += ingredient
        }
        for ((alias, canonical) in aliases) {
            val ingredient = byName[canonical] ?: continue
            if (TextNormalizer.containsPhrase(normalized, alias)) found += ingredient
        }
        return found.toList()
    }
}

/** Ingredient swaps every home cook needs one day. */
object Substitutions {

    data class Swap(val keys: List<String>, val en: String, val fr: String)

    private val swaps = listOf(
        Swap(listOf("butter", "beurre"),
            "No butter? In cakes, use 80 ml of neutral oil for every 100 g of butter. On toast or in pasta, olive oil or mashed avocado work great.",
            "Pas de beurre ? Dans un gâteau, mets 80 ml d'huile neutre pour 100 g de beurre. Sur une tartine ou des pâtes, l'huile d'olive ou l'avocat écrasé marchent très bien."),
        Swap(listOf("egg", "eggs", "oeuf", "oeufs"),
            "To replace 1 egg in baking: 1 tbsp ground flaxseed + 3 tbsp water (rest 5 min), or half a mashed banana, or 60 g of yogurt.",
            "Pour remplacer 1 œuf en pâtisserie : 1 c. à soupe de graines de lin moulues + 3 c. à soupe d'eau (5 min de repos), ou une demi-banane écrasée, ou 60 g de yaourt."),
        Swap(listOf("milk", "lait"),
            "Use the same amount of oat, soy or almond milk. In a savory sauce, stock works too.",
            "Utilise la même quantité de lait d'avoine, de soja ou d'amande. Dans une sauce salée, un bouillon fonctionne aussi."),
        Swap(listOf("cream", "creme"),
            "Greek yogurt or crème fraîche (add it off the heat), or blend 1 part cashews with 2 parts water.",
            "Du yaourt grec ou de la crème fraîche (hors du feu), ou mixe 1 volume de noix de cajou avec 2 volumes d'eau."),
        Swap(listOf("sugar", "sucre"),
            "Use ¾ of the amount in honey or maple syrup, and reduce the other liquids a little.",
            "Mets ¾ de la quantité en miel ou sirop d'érable, et réduis un peu les autres liquides."),
        Swap(listOf("flour", "farine"),
            "To thicken a sauce, use half the amount of cornstarch. For gluten-free baking, a GF flour blend works 1:1.",
            "Pour épaissir une sauce, mets moitié moins de fécule de maïs. Pour une pâtisserie sans gluten, un mélange de farines sans gluten se remplace 1 pour 1."),
        Swap(listOf("buttermilk", "babeurre", "lait ribot"),
            "Mix 240 ml of milk with 1 tbsp of lemon juice or vinegar and wait 5 minutes.",
            "Mélange 240 ml de lait avec 1 c. à soupe de jus de citron ou de vinaigre, et attends 5 minutes."),
        Swap(listOf("parmesan", "parmigiano"),
            "Pecorino or grana padano. For a vegan version: nutritional yeast with a pinch of salt.",
            "Du pecorino ou du grana padano. En version vegan : de la levure nutritionnelle avec une pincée de sel."),
        Swap(listOf("lemon", "citron"),
            "Lime works 1:1. In a pinch, a splash of white wine vinegar.",
            "Le citron vert se remplace 1 pour 1. En dépannage, un trait de vinaigre de vin blanc."),
        Swap(listOf("garlic", "ail"),
            "1 clove of garlic = ⅛ tsp of garlic powder.",
            "1 gousse d'ail = ⅛ de c. à café d'ail en poudre."),
        Swap(listOf("onion", "oignon"),
            "Shallots (milder), leeks, or 1 tsp of onion powder per onion.",
            "Des échalotes (plus douces), du poireau, ou 1 c. à café d'oignon en poudre par oignon."),
        Swap(listOf("chicken", "poulet"),
            "Firm tofu, chickpeas or turkey. Tofu needs only half the cooking time.",
            "Du tofu ferme, des pois chiches ou de la dinde. Le tofu cuit deux fois plus vite."),
        Swap(listOf("rice", "riz"),
            "Quinoa, couscous or bulgur. Check the package for the cooking time.",
            "Du quinoa, de la semoule ou du boulgour. Vérifie le temps de cuisson sur le paquet."),
        Swap(listOf("soy sauce", "sauce soja", "soja"),
            "Tamari (gluten-free) or coconut aminos.",
            "Du tamari (sans gluten) ou des aminos de coco."),
        Swap(listOf("honey", "miel"),
            "Maple syrup or agave syrup, same amount.",
            "Du sirop d'érable ou d'agave, même quantité."),
        Swap(listOf("basil", "basilic"),
            "Fresh parsley with a little mint. Dried basil: use only ⅓ of the amount.",
            "Du persil frais avec un peu de menthe. Basilic séché : seulement ⅓ de la quantité."),
        Swap(listOf("mozzarella", "mozza"),
            "Burrata, provolone or a mild cheddar.",
            "De la burrata, du provolone ou un cheddar doux.")
    )

    fun find(text: String): Swap? = swaps.firstOrNull { swap ->
        swap.keys.any { TextNormalizer.containsPhrase(text, it) }
    }
}

/** Kitchen conversions: temperatures, volumes, weights. */
object Conversions {

    private enum class Kind { VOLUME, MASS }
    private data class UnitDef(val id: String, val kind: Kind, val factor: Double, val en: String, val fr: String)

    // factor = value in ml (volume) or g (mass)
    private val units = listOf(
        UnitDef("cup", Kind.VOLUME, 240.0, "cup", "tasse") to listOf("cups", "cup", "tasses", "tasse"),
        UnitDef("tbsp", Kind.VOLUME, 15.0, "tbsp", "c. à soupe") to listOf("tablespoons", "tablespoon", "tbsp", "cuilleres a soupe", "cuillere a soupe", "cas"),
        UnitDef("tsp", Kind.VOLUME, 5.0, "tsp", "c. à café") to listOf("teaspoons", "teaspoon", "tsp", "cuilleres a cafe", "cuillere a cafe", "cac"),
        UnitDef("floz", Kind.VOLUME, 29.57, "fl oz", "fl oz") to listOf("fl oz", "fluid ounces", "fluid ounce"),
        UnitDef("l", Kind.VOLUME, 1000.0, "l", "l") to listOf("liters", "liter", "litres", "litre", "l"),
        UnitDef("ml", Kind.VOLUME, 1.0, "ml", "ml") to listOf("milliliters", "milliliter", "millilitres", "millilitre", "ml"),
        UnitDef("oz", Kind.MASS, 28.35, "oz", "oz") to listOf("ounces", "ounce", "onces", "once", "oz"),
        UnitDef("lb", Kind.MASS, 453.6, "lb", "lb") to listOf("pounds", "pound", "lbs", "lb", "livres", "livre"),
        UnitDef("kg", Kind.MASS, 1000.0, "kg", "kg") to listOf("kilograms", "kilogram", "kilogrammes", "kilogramme", "kilos", "kilo", "kg"),
        UnitDef("g", Kind.MASS, 1.0, "g", "g") to listOf("grams", "gram", "grammes", "gramme", "g")
    )

    private val number = Regex("(\\d+(?:[.,]\\d+)?)")
    private val temperature = Regex("(-?\\d+(?:[.,]\\d+)?)\\s*°?\\s*(fahrenheit|celsius|f|c)\\b")

    /** Returns an answer if the sentence asks for a conversion, null otherwise. */
    fun answer(text: String, french: Boolean): String? {
        val t = TextNormalizer.normalize(text)
        temperatureAnswer(t, french)?.let { return it }
        return measureAnswer(t, french)
    }

    private fun temperatureAnswer(t: String, french: Boolean): String? {
        val match = temperature.find(t) ?: return null
        val unit = match.groupValues[2]
        val explicit = t.contains("°") || unit.length > 1 ||
            TextNormalizer.containsAny(t, listOf("degree", "degrees", "degre", "degres", "oven", "four"))
        // A bare "c" is too ambiguous ("2 c of flour"), a bare "f" is fine ("350f")
        if (unit == "c" && !explicit) return null
        val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        return if (unit.startsWith("f")) {
            val c = ((value - 32) * 5 / 9).roundToInt()
            if (french) "${fmt(value)} °F ≈ $c °C. Ton four est prêt ?" else "${fmt(value)} °F ≈ $c °C. Oven ready?"
        } else {
            val f = (value * 9 / 5 + 32).roundToInt()
            if (french) "${fmt(value)} °C ≈ $f °F." else "${fmt(value)} °C ≈ $f °F."
        }
    }

    private data class Found(val def: UnitDef, val position: Int)

    private fun findUnits(t: String): List<Found> {
        val padded = " $t "
        val found = mutableListOf<Found>()
        val taken = BooleanArray(padded.length)
        for ((def, words) in units) {
            for (word in words.sortedByDescending { it.length }) {
                var index = padded.indexOf(" $word ")
                while (index >= 0) {
                    val start = index + 1
                    if ((start until start + word.length).none { taken[it] }) {
                        (start until start + word.length).forEach { taken[it] = true }
                        found += Found(def, start)
                    }
                    index = padded.indexOf(" $word ", index + 1)
                }
            }
        }
        // a number directly followed by a unit: "200g"
        Regex("(\\d+(?:[.,]\\d+)?)(g|kg|ml|l|oz|lb)\\b").findAll(padded).forEach { m ->
            val def = units.first { it.second.contains(m.groupValues[2]) }.first
            val start = m.range.first + m.groupValues[1].length
            if (!taken[start]) found += Found(def, start)
        }
        return found.sortedBy { it.position }.distinctBy { it.def.id to it.position }
    }

    private fun measureAnswer(t: String, french: Boolean): String? {
        val asksConversion = TextNormalizer.containsAny(
            t, listOf("convert", "conversion", "how many", "how much", "in", "to", "en", "combien", "converti", "convertis", "convertir", "equals", "egal")
        )
        if (!asksConversion) return null
        val found = findUnits(t).distinctBy { it.def.id }
        if (found.size < 2) return null

        val numberMatch = number.find(t)
        val quantity: Double
        val source: UnitDef
        val target: UnitDef
        if (numberMatch != null) {
            quantity = numberMatch.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
            val numberEnd = numberMatch.range.last
            source = (found.firstOrNull { it.position > numberEnd } ?: found.first()).def
            target = found.first { it.def.id != source.id }.def
        } else {
            // "how many grams in a cup" -> 1 cup in grams
            quantity = 1.0
            source = found.last().def
            target = found.first().def
        }
        if (source.kind != target.kind) {
            return if (french) {
                "Ça dépend de l'ingrédient ! 1 tasse ≈ 120 g de farine, 200 g de sucre, 227 g de beurre ou 185 g de riz."
            } else {
                "It depends on the ingredient! 1 cup ≈ 120 g of flour, 200 g of sugar, 227 g of butter or 185 g of rice."
            }
        }
        val result = quantity * source.factor / target.factor
        val sourceLabel = if (french) source.fr else source.en
        val targetLabel = if (french) target.fr else target.en
        return "${fmt(quantity)} $sourceLabel ≈ ${fmt(result)} $targetLabel"
    }

    private fun fmt(value: Double): String =
        if (value == Math.floor(value) && value < 1e6) value.toLong().toString()
        else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}
