package com.mijo.recipebox.data.local

import com.mijo.recipebox.data.local.entity.Aisle
import com.mijo.recipebox.data.local.entity.MeasureUnit
import com.mijo.recipebox.data.local.entity.MeasureUnit.CAN
import com.mijo.recipebox.data.local.entity.MeasureUnit.CLOVE
import com.mijo.recipebox.data.local.entity.MeasureUnit.GRAM
import com.mijo.recipebox.data.local.entity.MeasureUnit.LEAF
import com.mijo.recipebox.data.local.entity.MeasureUnit.MILLILITER
import com.mijo.recipebox.data.local.entity.MeasureUnit.PIECE
import com.mijo.recipebox.data.local.entity.MeasureUnit.PINCH
import com.mijo.recipebox.data.local.entity.MeasureUnit.SLICE
import com.mijo.recipebox.data.local.entity.MeasureUnit.TABLESPOON
import com.mijo.recipebox.data.local.entity.MeasureUnit.TEASPOON
import com.mijo.recipebox.data.local.entity.RecipeCategory
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.repository.IngredientDraft
import com.mijo.recipebox.data.repository.RecipeRepository

/**
 * First-launch content so the app never opens empty.
 * International on purpose: we are an international team.
 */
object SeedData {

    private class Pantry(val aisle: Aisle, val emoji: String, val inPantry: Boolean)

    // name -> (aisle, emoji, already at home?)
    private val catalog = mapOf(
        "Eggs" to Pantry(Aisle.DAIRY, "🥚", true),
        "Bread" to Pantry(Aisle.BAKERY, "🍞", true),
        "Avocado" to Pantry(Aisle.PRODUCE, "🥑", false),
        "Lemon" to Pantry(Aisle.PRODUCE, "🍋", true),
        "Chili flakes" to Pantry(Aisle.SPICES, "🌶️", true),
        "Salt" to Pantry(Aisle.SPICES, "🧂", true),
        "Black pepper" to Pantry(Aisle.SPICES, "🧂", true),
        "Olive oil" to Pantry(Aisle.PANTRY, "🫒", true),
        "Spaghetti" to Pantry(Aisle.PANTRY, "🍝", true),
        "Garlic" to Pantry(Aisle.PRODUCE, "🧄", true),
        "Parmesan" to Pantry(Aisle.DAIRY, "🧀", false),
        "Butter" to Pantry(Aisle.DAIRY, "🧈", true),
        "Flour" to Pantry(Aisle.PANTRY, "🌾", true),
        "Milk" to Pantry(Aisle.DAIRY, "🥛", true),
        "Sugar" to Pantry(Aisle.PANTRY, "🍬", true),
        "Banana" to Pantry(Aisle.PRODUCE, "🍌", false),
        "Oats" to Pantry(Aisle.PANTRY, "🥣", false),
        "Honey" to Pantry(Aisle.PANTRY, "🍯", false),
        "Tomato" to Pantry(Aisle.PRODUCE, "🍅", false),
        "Mozzarella" to Pantry(Aisle.DAIRY, "🧀", false),
        "Basil" to Pantry(Aisle.PRODUCE, "🌿", false),
        "Pizza dough" to Pantry(Aisle.BAKERY, "🫓", false),
        "Chicken breast" to Pantry(Aisle.MEAT_FISH, "🍗", false),
        "Rice" to Pantry(Aisle.PANTRY, "🍚", true),
        "Onion" to Pantry(Aisle.PRODUCE, "🧅", true),
        "Coconut milk" to Pantry(Aisle.PANTRY, "🥥", false),
        "Green curry paste" to Pantry(Aisle.SPICES, "🍛", false),
        "Plantain" to Pantry(Aisle.PRODUCE, "🍌", false),
        "Cucumber" to Pantry(Aisle.PRODUCE, "🥒", false),
        "Feta" to Pantry(Aisle.DAIRY, "🧀", false),
        "Dark chocolate" to Pantry(Aisle.PANTRY, "🍫", false),
        "Chickpeas" to Pantry(Aisle.PANTRY, "🫘", false),
        "Strawberries" to Pantry(Aisle.PRODUCE, "🍓", false),
        "Greek yogurt" to Pantry(Aisle.DAIRY, "🥛", false),
        "Soy sauce" to Pantry(Aisle.PANTRY, "🥫", true)
    )

    private fun line(name: String, quantity: Double, unit: MeasureUnit): IngredientDraft {
        val info = catalog.getValue(name)
        return IngredientDraft(name, quantity, unit, info.aisle, info.emoji, info.inPantry)
    }

    private class Seed(val recipe: RecipeEntity, val lines: List<IngredientDraft>)

    private val seeds: List<Seed>
        get() {
            var clock = System.currentTimeMillis()
            fun r(
                title: String, emoji: String, category: RecipeCategory, minutes: Int, servings: Int,
                kcal: Int, tint: Int, description: String, steps: List<String>,
                favorite: Boolean = false, image: String? = null
            ) = RecipeEntity(
                title = title, emoji = emoji, category = category, durationMinutes = minutes,
                servings = servings, caloriesPerServing = kcal, tint = tint, description = description,
                steps = steps, isFavorite = favorite, imageName = image, createdAt = clock--
            )
            return listOf(
                Seed(
                    r(
                        "Avocado Toast", "🥑", RecipeCategory.BREAKFAST, 20, 1, 431, 1,
                        "Crispy toast topped with creamy avocado and a soft egg with a golden runny yolk. Fresh, simple, satisfying.",
                        listOf(
                            "Toast the bread until golden and crisp.",
                            "Mash the avocado with lemon juice, salt and pepper.",
                            "Bring water to a gentle simmer and poach the egg for 3 minutes.",
                            "Spread the avocado on the toast.",
                            "Place the egg on top and sprinkle with chili flakes."
                        ),
                        favorite = true, image = "dish_avocado_toast"
                    ),
                    listOf(
                        line("Bread", 2.0, SLICE), line("Avocado", 1.0, PIECE), line("Eggs", 1.0, PIECE),
                        line("Lemon", 0.5, PIECE), line("Salt", 1.0, PINCH), line("Black pepper", 1.0, PINCH),
                        line("Chili flakes", 1.0, PINCH)
                    )
                ),
                Seed(
                    r(
                        "Spaghetti Aglio e Olio", "🍝", RecipeCategory.MAIN, 15, 2, 520, 2,
                        "The midnight pasta of Italian students: garlic, olive oil, chili. Ready before you finish your playlist.",
                        listOf(
                            "Cook the spaghetti in salted boiling water for 9 minutes.",
                            "Meanwhile, gently fry the sliced garlic in olive oil for 2 minutes, without browning it.",
                            "Turn off the heat and add the chili flakes.",
                            "Toss the drained pasta in the pan with a splash of pasta water.",
                            "Serve with grated parmesan."
                        ),
                        image = "dish_spaghetti"
                    ),
                    listOf(
                        line("Spaghetti", 200.0, GRAM), line("Garlic", 4.0, CLOVE), line("Olive oil", 4.0, TABLESPOON),
                        line("Chili flakes", 1.0, TEASPOON), line("Parmesan", 30.0, GRAM), line("Salt", 1.0, PINCH)
                    )
                ),
                Seed(
                    r(
                        "Margherita Pizza", "🍕", RecipeCategory.MAIN, 30, 2, 780, 0,
                        "Melted mozzarella, rich tomato and fresh basil on a golden crispy crust. Simple, warm, perfect.",
                        listOf(
                            "Preheat the oven to 250°C for 15 minutes.",
                            "Stretch the dough on a floured baking tray.",
                            "Spread the crushed tomatoes and season with salt.",
                            "Add torn mozzarella and a drizzle of olive oil.",
                            "Bake for 10 minutes until bubbly and golden.",
                            "Finish with fresh basil leaves."
                        ),
                        image = "dish_pizza"
                    ),
                    listOf(
                        line("Pizza dough", 1.0, PIECE), line("Tomato", 3.0, PIECE), line("Mozzarella", 125.0, GRAM),
                        line("Basil", 6.0, LEAF), line("Olive oil", 1.0, TABLESPOON), line("Salt", 1.0, PINCH)
                    )
                ),
                Seed(
                    r(
                        "Fluffy Pancakes", "🥞", RecipeCategory.BREAKFAST, 25, 4, 310, 2,
                        "Thick, soft American-style pancakes. Stack them high and drown them in honey.",
                        listOf(
                            "Whisk the flour and sugar in a large bowl.",
                            "Add the eggs and milk and whisk until smooth.",
                            "Melt a little butter in a pan over medium heat.",
                            "Pour a small ladle of batter and cook for 2 minutes, until bubbles appear.",
                            "Flip and cook for 1 more minute.",
                            "Serve warm with honey."
                        ),
                        favorite = true, image = "dish_pancakes"
                    ),
                    listOf(
                        line("Flour", 200.0, GRAM), line("Milk", 300.0, MILLILITER), line("Eggs", 2.0, PIECE),
                        line("Sugar", 2.0, TABLESPOON), line("Butter", 30.0, GRAM), line("Honey", 2.0, TABLESPOON)
                    )
                ),
                Seed(
                    r(
                        "Banana Oat Smoothie", "🍌", RecipeCategory.DRINK, 5, 1, 280, 4,
                        "Breakfast in a glass for the mornings when you are already late.",
                        listOf(
                            "Put the banana, oats, milk and honey in a blender.",
                            "Blend for 1 minute until creamy.",
                            "Pour into a tall glass and enjoy right away."
                        )
                    ),
                    listOf(
                        line("Banana", 1.0, PIECE), line("Oats", 30.0, GRAM), line("Milk", 250.0, MILLILITER),
                        line("Honey", 1.0, TABLESPOON)
                    )
                ),
                Seed(
                    r(
                        "Thai Green Curry", "🍛", RecipeCategory.MAIN, 35, 4, 610, 1,
                        "Fragrant, creamy and a little spicy. The perfect dinner to share with friends.",
                        listOf(
                            "Rinse the rice and cook it for 12 minutes.",
                            "Slice the onion and the chicken into thin strips.",
                            "Fry the curry paste in a pot for 1 minute until fragrant.",
                            "Add the chicken and onion and cook for 5 minutes.",
                            "Pour in the coconut milk and simmer for 10 minutes.",
                            "Add the basil and serve with the rice."
                        ),
                        image = "dish_green_curry"
                    ),
                    listOf(
                        line("Chicken breast", 500.0, GRAM), line("Coconut milk", 1.0, CAN),
                        line("Green curry paste", 3.0, TABLESPOON), line("Onion", 1.0, PIECE),
                        line("Rice", 300.0, GRAM), line("Basil", 8.0, LEAF)
                    )
                ),
                Seed(
                    r(
                        "Golden Fried Plantains", "🍌", RecipeCategory.SNACK, 15, 2, 350, 2,
                        "Sweet, caramelized plantains: a favorite snack from Cameroon to the Caribbean.",
                        listOf(
                            "Peel the ripe plantains and cut them diagonally into thick slices.",
                            "Heat the oil in a large pan over medium heat.",
                            "Fry the slices for 3 minutes on each side until golden.",
                            "Drain on paper towel and sprinkle with a pinch of salt."
                        ),
                        image = "dish_plantains"
                    ),
                    listOf(
                        line("Plantain", 2.0, PIECE), line("Olive oil", 6.0, TABLESPOON), line("Salt", 1.0, PINCH)
                    )
                ),
                Seed(
                    r(
                        "Greek Salad", "🥗", RecipeCategory.SALAD, 10, 2, 290, 4,
                        "Juicy tomatoes, crunchy cucumber and salty feta. Summer on a plate, any day of the year.",
                        listOf(
                            "Cut the tomatoes and cucumber into chunks.",
                            "Slice the onion very thinly.",
                            "Combine everything in a bowl and add the feta on top.",
                            "Drizzle with olive oil and season with salt and pepper."
                        ),
                        image = "dish_greek_salad"
                    ),
                    listOf(
                        line("Tomato", 2.0, PIECE), line("Cucumber", 1.0, PIECE), line("Feta", 100.0, GRAM),
                        line("Onion", 0.5, PIECE), line("Olive oil", 2.0, TABLESPOON), line("Salt", 1.0, PINCH),
                        line("Black pepper", 1.0, PINCH)
                    )
                ),
                Seed(
                    r(
                        "Chocolate Mug Cake", "🍫", RecipeCategory.DESSERT, 5, 1, 450, 3,
                        "A warm chocolate cake in 5 minutes, made in a mug. Dangerous knowledge.",
                        listOf(
                            "Melt the butter and chocolate in a large mug in the microwave for 30 seconds.",
                            "Stir in the sugar, then the egg.",
                            "Add the flour and milk and mix until smooth.",
                            "Microwave for 1 minute and 20 seconds.",
                            "Let it rest for 1 minute before eating."
                        ),
                        image = "dish_mug_cake"
                    ),
                    listOf(
                        line("Dark chocolate", 30.0, GRAM), line("Butter", 2.0, TABLESPOON), line("Sugar", 3.0, TABLESPOON),
                        line("Eggs", 1.0, PIECE), line("Flour", 4.0, TABLESPOON), line("Milk", 3.0, TABLESPOON)
                    )
                ),
                Seed(
                    r(
                        "Lemony Hummus", "🫘", RecipeCategory.SNACK, 10, 4, 190, 2,
                        "Silky chickpea dip with lots of lemon. Bring bread, carrots, anything.",
                        listOf(
                            "Drain and rinse the chickpeas, keeping a little of the liquid.",
                            "Blend the chickpeas with lemon juice, garlic and salt for 2 minutes.",
                            "Add the olive oil and a splash of the liquid until creamy.",
                            "Serve with a drizzle of oil on top."
                        )
                    ),
                    listOf(
                        line("Chickpeas", 1.0, CAN), line("Lemon", 1.0, PIECE), line("Garlic", 1.0, CLOVE),
                        line("Olive oil", 3.0, TABLESPOON), line("Salt", 1.0, PINCH)
                    )
                ),
                Seed(
                    r(
                        "Strawberry Yogurt Bowl", "🍓", RecipeCategory.BREAKFAST, 5, 1, 260, 5,
                        "Creamy yogurt, fresh strawberries and crunchy oats. Pretty enough for a photo.",
                        listOf(
                            "Spoon the yogurt into a bowl.",
                            "Slice the strawberries and arrange them on top.",
                            "Sprinkle with oats and drizzle with honey."
                        )
                    ),
                    listOf(
                        line("Greek yogurt", 200.0, GRAM), line("Strawberries", 100.0, GRAM), line("Oats", 20.0, GRAM),
                        line("Honey", 1.0, TABLESPOON)
                    )
                ),
                Seed(
                    r(
                        "Egg Fried Rice", "🍳", RecipeCategory.MAIN, 20, 2, 480, 3,
                        "The best way to save yesterday's rice. Smoky, salty, ready in a flash.",
                        listOf(
                            "Heat the oil in a wok or a large pan over high heat.",
                            "Fry the chopped onion and garlic for 2 minutes.",
                            "Push them aside, scramble the eggs in the pan for 1 minute.",
                            "Add the cooked rice and the soy sauce and stir-fry for 4 minutes.",
                            "Taste, add pepper and serve hot."
                        )
                    ),
                    listOf(
                        line("Rice", 250.0, GRAM), line("Eggs", 2.0, PIECE), line("Soy sauce", 2.0, TABLESPOON),
                        line("Onion", 1.0, PIECE), line("Garlic", 2.0, CLOVE), line("Olive oil", 2.0, TABLESPOON),
                        line("Black pepper", 1.0, PINCH)
                    )
                )
            )
        }

    suspend fun insertInto(repository: RecipeRepository) {
        seeds.forEach { repository.saveRecipe(it.recipe, it.lines) }
    }
}
