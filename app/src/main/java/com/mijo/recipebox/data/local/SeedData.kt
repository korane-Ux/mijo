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
 * Photos: TheMealDB (free for educational use) and Unsplash (Unsplash License),
 * loaded from the web at runtime.
 */
object SeedData {

    /** Bump when the sample content changes (2 = photos and 10 new recipes). */
    const val VERSION = 2

    private const val PHOTOS = "https://www.themealdb.com/images/media/meals/"

    /** Free Unsplash photo (Unsplash License), resized and served as JPEG by their CDN. */
    private fun unsplash(id: String) = "https://images.unsplash.com/photo-$id?w=800&q=80&fm=jpg&fit=crop"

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
        "Soy sauce" to Pantry(Aisle.PANTRY, "🥫", true),
        "Crushed tomatoes" to Pantry(Aisle.PANTRY, "🥫", false),
        "Bell pepper" to Pantry(Aisle.PRODUCE, "🫑", false),
        "Cumin" to Pantry(Aisle.SPICES, "🧂", true),
        "Paprika" to Pantry(Aisle.SPICES, "🌶️", true),
        "Cinnamon" to Pantry(Aisle.SPICES, "🧂", true),
        "Eggplant" to Pantry(Aisle.PRODUCE, "🍆", false),
        "Zucchini" to Pantry(Aisle.PRODUCE, "🥒", false),
        "Carrot" to Pantry(Aisle.PRODUCE, "🥕", true),
        "Potatoes" to Pantry(Aisle.PRODUCE, "🥔", false),
        "Green beans" to Pantry(Aisle.PRODUCE, "🥬", false),
        "Parsley" to Pantry(Aisle.PRODUCE, "🌿", false),
        "Ginger" to Pantry(Aisle.PRODUCE, "🌱", false),
        "Peanuts" to Pantry(Aisle.PANTRY, "🥜", false),
        "Corn starch" to Pantry(Aisle.PANTRY, "🌽", true),
        "Vegetable oil" to Pantry(Aisle.PANTRY, "🛢️", true),
        "Lasagne sheets" to Pantry(Aisle.PANTRY, "🍝", false),
        "Olives" to Pantry(Aisle.PANTRY, "🫒", false),
        "Couscous" to Pantry(Aisle.PANTRY, "🥣", false),
        "Ground beef" to Pantry(Aisle.MEAT_FISH, "🥩", false),
        "Chicken thighs" to Pantry(Aisle.MEAT_FISH, "🍗", false),
        "Tuna" to Pantry(Aisle.MEAT_FISH, "🐟", false)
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
                favorite: Boolean = false, image: String? = null, photo: String? = null
            ) = RecipeEntity(
                title = title, emoji = emoji, category = category, durationMinutes = minutes,
                servings = servings, caloriesPerServing = kcal, tint = tint, description = description,
                steps = steps, isFavorite = favorite, imageName = image,
                imageUrl = photo?.let { if (it.startsWith("http")) it else PHOTOS + it }, createdAt = clock--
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
                        favorite = true, image = "dish_avocado_toast",
                        photo = unsplash("1772717737730-85eff61606c8")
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
                        image = "dish_spaghetti",
                        photo = unsplash("1622973536968-3ead9e780960")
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
                        image = "dish_pizza", photo = "x0lk931587671540.jpg"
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
                        favorite = true, image = "dish_pancakes", photo = "rwuyqx1511383174.jpg"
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
                        ),
                        photo = unsplash("1772476379214-51ae0dc2a9e5")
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
                        image = "dish_green_curry", photo = "sstssx1487349585.jpg"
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
                        image = "dish_plantains",
                        photo = unsplash("1788530757669-417558f26bef")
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
                        image = "dish_greek_salad",
                        photo = unsplash("1778449532114-430396ada55b")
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
                        image = "dish_mug_cake",
                        photo = "twspvx1511784937.jpg"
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
                        ),
                        photo = "gpon5u1763801180.jpg"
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
                        ),
                        photo = unsplash("1673646961362-659b4680b9ee")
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
                        ),
                        photo = unsplash("1603133872878-684f208fb84b")
                    ),
                    listOf(
                        line("Rice", 250.0, GRAM), line("Eggs", 2.0, PIECE), line("Soy sauce", 2.0, TABLESPOON),
                        line("Onion", 1.0, PIECE), line("Garlic", 2.0, CLOVE), line("Olive oil", 2.0, TABLESPOON),
                        line("Black pepper", 1.0, PINCH)
                    )
                ),
                // ---- 10 recipes with photos (TheMealDB) -------------------------------------
                Seed(
                    r(
                        "Shakshuka", "🍳", RecipeCategory.BREAKFAST, 25, 2, 320, 0,
                        "Eggs gently poached in a spicy tomato and pepper sauce. Bring bread to mop it all up.",
                        listOf(
                            "Slice the onion and the pepper, then soften them in olive oil for 6 minutes.",
                            "Add the garlic, cumin and paprika and stir for 1 minute.",
                            "Pour in the crushed tomatoes and simmer for 10 minutes.",
                            "Make 4 hollows in the sauce and crack an egg into each.",
                            "Cover and cook for 6 minutes, until the whites are set.",
                            "Crumble the feta on top and serve straight from the pan."
                        ),
                        photo = "g373701551450225.jpg"
                    ),
                    listOf(
                        line("Eggs", 4.0, PIECE), line("Crushed tomatoes", 1.0, CAN), line("Bell pepper", 1.0, PIECE),
                        line("Onion", 1.0, PIECE), line("Garlic", 2.0, CLOVE), line("Cumin", 1.0, TEASPOON),
                        line("Paprika", 1.0, TEASPOON), line("Olive oil", 2.0, TABLESPOON), line("Feta", 50.0, GRAM),
                        line("Salt", 1.0, PINCH)
                    )
                ),
                Seed(
                    r(
                        "Ratatouille", "🍆", RecipeCategory.MAIN, 50, 4, 210, 1,
                        "A sunny stew of summer vegetables from Provence. Even better the next day.",
                        listOf(
                            "Cut all the vegetables into bite-size cubes.",
                            "Brown the eggplant in half the olive oil for 8 minutes, then set it aside.",
                            "Soften the onion, peppers and zucchini in the rest of the oil for 10 minutes.",
                            "Add the tomatoes, the garlic and the eggplant back to the pan.",
                            "Simmer gently for 25 minutes, stirring from time to time.",
                            "Season, tear the basil on top and serve warm or cold."
                        ),
                        photo = "wrpwuu1511786491.jpg"
                    ),
                    listOf(
                        line("Eggplant", 1.0, PIECE), line("Zucchini", 2.0, PIECE), line("Bell pepper", 2.0, PIECE),
                        line("Tomato", 4.0, PIECE), line("Onion", 1.0, PIECE), line("Garlic", 3.0, CLOVE),
                        line("Olive oil", 4.0, TABLESPOON), line("Basil", 6.0, LEAF), line("Salt", 1.0, PINCH),
                        line("Black pepper", 1.0, PINCH)
                    )
                ),
                Seed(
                    r(
                        "Kung Pao Chicken", "🥜", RecipeCategory.MAIN, 25, 2, 540, 2,
                        "Crispy chicken, crunchy peanuts and a sticky, spicy-sweet sauce from Sichuan.",
                        listOf(
                            "Cook the rice for 12 minutes.",
                            "Cut the chicken into cubes and toss it with 1 tbsp of soy sauce and the corn starch.",
                            "Stir-fry the chicken in hot oil for 5 minutes, until golden.",
                            "Add the garlic, ginger and chili and cook for 1 minute.",
                            "Pour in the rest of the soy sauce mixed with the sugar and let it thicken for 2 minutes.",
                            "Add the peanuts and serve over the rice."
                        ),
                        photo = "1525872624.jpg"
                    ),
                    listOf(
                        line("Chicken breast", 400.0, GRAM), line("Peanuts", 50.0, GRAM), line("Soy sauce", 3.0, TABLESPOON),
                        line("Corn starch", 1.0, TABLESPOON), line("Sugar", 1.0, TEASPOON), line("Garlic", 2.0, CLOVE),
                        line("Ginger", 10.0, GRAM), line("Chili flakes", 1.0, TEASPOON), line("Rice", 200.0, GRAM),
                        line("Vegetable oil", 2.0, TABLESPOON)
                    )
                ),
                Seed(
                    r(
                        "Chicken Karaage", "🍗", RecipeCategory.SNACK, 30, 3, 480, 2,
                        "Japanese fried chicken: juicy inside, shatteringly crisp outside.",
                        listOf(
                            "Cut the chicken into large bite-size pieces.",
                            "Marinate it with the soy sauce, grated ginger and garlic for 15 minutes.",
                            "Coat each piece in corn starch.",
                            "Fry in hot oil for 5 minutes, in small batches.",
                            "Drain on paper towel and serve with lemon wedges."
                        ),
                        photo = "tyywsw1505930373.jpg"
                    ),
                    listOf(
                        line("Chicken thighs", 500.0, GRAM), line("Soy sauce", 3.0, TABLESPOON), line("Ginger", 10.0, GRAM),
                        line("Garlic", 2.0, CLOVE), line("Corn starch", 6.0, TABLESPOON), line("Vegetable oil", 500.0, MILLILITER),
                        line("Lemon", 1.0, PIECE)
                    )
                ),
                Seed(
                    r(
                        "Moussaka", "🍆", RecipeCategory.MAIN, 90, 6, 620, 3,
                        "Layers of eggplant, spiced beef and a golden béchamel. A Greek Sunday classic.",
                        listOf(
                            "Slice the eggplants, brush them with oil and roast them at 200°C for 20 minutes.",
                            "Brown the beef with the onion and garlic for 8 minutes.",
                            "Add the tomatoes and the cinnamon and simmer for 15 minutes.",
                            "Melt the butter, stir in the flour, then whisk in the milk until thick to make the béchamel.",
                            "Layer eggplant, meat sauce and eggplant again, then pour the béchamel on top and add the parmesan.",
                            "Bake at 180°C for 40 minutes and let it rest before cutting."
                        ),
                        photo = "ctg8jd1585563097.jpg"
                    ),
                    listOf(
                        line("Eggplant", 3.0, PIECE), line("Ground beef", 500.0, GRAM), line("Onion", 1.0, PIECE),
                        line("Garlic", 2.0, CLOVE), line("Crushed tomatoes", 1.0, CAN), line("Cinnamon", 1.0, TEASPOON),
                        line("Milk", 500.0, MILLILITER), line("Butter", 50.0, GRAM), line("Flour", 50.0, GRAM),
                        line("Parmesan", 50.0, GRAM), line("Olive oil", 4.0, TABLESPOON)
                    )
                ),
                Seed(
                    r(
                        "Lasagne", "🍝", RecipeCategory.MAIN, 75, 6, 650, 0,
                        "The comforting Italian bake: rich meat sauce, creamy béchamel and melted cheese.",
                        listOf(
                            "Brown the beef with the onion and garlic for 8 minutes.",
                            "Add the tomatoes and the basil and simmer for 20 minutes.",
                            "Make a béchamel: melt the butter, add the flour, then whisk in the milk for 5 minutes.",
                            "In a baking dish, alternate meat sauce, lasagne sheets and béchamel, three times.",
                            "Finish with the mozzarella and the parmesan.",
                            "Bake at 180°C for 35 minutes."
                        ),
                        photo = "wtsvxx1511296896.jpg"
                    ),
                    listOf(
                        line("Lasagne sheets", 250.0, GRAM), line("Ground beef", 500.0, GRAM), line("Crushed tomatoes", 2.0, CAN),
                        line("Onion", 1.0, PIECE), line("Garlic", 2.0, CLOVE), line("Milk", 600.0, MILLILITER),
                        line("Butter", 50.0, GRAM), line("Flour", 50.0, GRAM), line("Mozzarella", 125.0, GRAM),
                        line("Parmesan", 50.0, GRAM), line("Basil", 6.0, LEAF)
                    )
                ),
                Seed(
                    r(
                        "Chocolate Gateau", "🎂", RecipeCategory.DESSERT, 45, 8, 410, 5,
                        "A dense, melting French chocolate cake. Five ingredients, zero stress.",
                        listOf(
                            "Preheat the oven to 180°C.",
                            "Melt the chocolate and the butter together over low heat.",
                            "Whisk the eggs with the sugar until pale, about 3 minutes.",
                            "Fold in the chocolate, then the flour.",
                            "Pour into a buttered tin and bake for 25 minutes.",
                            "Let it cool for 15 minutes before taking it out of the tin."
                        ),
                        favorite = true, photo = "tqtywx1468317395.jpg"
                    ),
                    listOf(
                        line("Dark chocolate", 200.0, GRAM), line("Butter", 150.0, GRAM), line("Sugar", 150.0, GRAM),
                        line("Eggs", 4.0, PIECE), line("Flour", 50.0, GRAM)
                    )
                ),
                Seed(
                    r(
                        "Tuna Niçoise", "🥗", RecipeCategory.SALAD, 25, 2, 450, 4,
                        "The salad of Nice: tuna, eggs, green beans, potatoes and olives.",
                        listOf(
                            "Boil the potatoes for 15 minutes, adding the green beans for the last 4 minutes.",
                            "Boil the eggs for 8 minutes, then cool them in cold water.",
                            "Cut the potatoes, tomatoes and eggs into quarters.",
                            "Arrange everything on a plate with the tuna and the olives.",
                            "Dress with olive oil, lemon juice and a pinch of salt."
                        ),
                        photo = "yypwwq1511304979.jpg"
                    ),
                    listOf(
                        line("Tuna", 1.0, CAN), line("Eggs", 2.0, PIECE), line("Green beans", 150.0, GRAM),
                        line("Potatoes", 300.0, GRAM), line("Tomato", 2.0, PIECE), line("Olives", 50.0, GRAM),
                        line("Olive oil", 3.0, TABLESPOON), line("Lemon", 0.5, PIECE), line("Salt", 1.0, PINCH)
                    )
                ),
                Seed(
                    r(
                        "Falafel", "🧆", RecipeCategory.SNACK, 40, 4, 330, 1,
                        "Crispy, herby chickpea balls from the Middle East. Perfect in a wrap with hummus.",
                        listOf(
                            "Drain the chickpeas and dry them well.",
                            "Blend them with the onion, garlic, parsley, cumin and salt into a coarse paste.",
                            "Stir in the flour and shape into small balls.",
                            "Chill for 15 minutes so they hold together.",
                            "Fry for 4 minutes until deep golden, then drain."
                        ),
                        photo = "u5e9qq1763795441.jpg"
                    ),
                    listOf(
                        line("Chickpeas", 1.0, CAN), line("Onion", 1.0, PIECE), line("Garlic", 2.0, CLOVE),
                        line("Parsley", 20.0, GRAM), line("Cumin", 1.0, TEASPOON), line("Flour", 2.0, TABLESPOON),
                        line("Vegetable oil", 300.0, MILLILITER), line("Salt", 1.0, PINCH)
                    )
                ),
                Seed(
                    r(
                        "Chicken Couscous", "🥘", RecipeCategory.MAIN, 50, 4, 560, 2,
                        "A fragrant Moroccan one-pot with tender chicken, vegetables and fluffy couscous.",
                        listOf(
                            "Brown the chicken in olive oil for 8 minutes.",
                            "Add the onion, carrots, cumin and cinnamon and stir for 2 minutes.",
                            "Cover with water and simmer for 25 minutes.",
                            "Add the zucchini and the chickpeas for the last 10 minutes.",
                            "Pour boiling water over the couscous, cover and let it swell for 5 minutes.",
                            "Fluff the couscous with a fork and serve with the chicken and its broth."
                        ),
                        photo = "qxytrx1511304021.jpg"
                    ),
                    listOf(
                        line("Chicken thighs", 600.0, GRAM), line("Couscous", 300.0, GRAM), line("Carrot", 2.0, PIECE),
                        line("Zucchini", 1.0, PIECE), line("Chickpeas", 1.0, CAN), line("Onion", 1.0, PIECE),
                        line("Cumin", 1.0, TEASPOON), line("Cinnamon", 1.0, TEASPOON), line("Olive oil", 2.0, TABLESPOON),
                        line("Salt", 1.0, PINCH)
                    )
                )
            )
        }

    suspend fun insertInto(repository: RecipeRepository) {
        seeds.forEach { repository.saveRecipe(it.recipe, it.lines) }
    }
}
