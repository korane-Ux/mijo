package com.mijo.recipebox.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.mijo.recipebox.data.local.dao.IngredientDao
import com.mijo.recipebox.data.local.dao.RecipeDao
import com.mijo.recipebox.data.local.dao.ShoppingDao
import com.mijo.recipebox.data.local.entity.IngredientEntity
import com.mijo.recipebox.data.local.entity.RecipeEntity
import com.mijo.recipebox.data.local.entity.RecipeIngredientCrossRef
import com.mijo.recipebox.data.local.entity.ShoppingItemEntity

@Database(
    entities = [
        RecipeEntity::class,
        IngredientEntity::class,
        RecipeIngredientCrossRef::class,
        ShoppingItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class RecipeBoxDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun ingredientDao(): IngredientDao
    abstract fun shoppingDao(): ShoppingDao

    companion object {
        fun build(context: Context): RecipeBoxDatabase =
            Room.databaseBuilder(context.applicationContext, RecipeBoxDatabase::class.java, "recipebox.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
