package com.example.zooroompr9

import androidx.room.TypeConverter

enum class Species {
    LION, TIGER, BEAR, WOLF, ELEPHANT, OTHER
}

class Converters {
    @TypeConverter
    fun fromSpecies(species: Species): String = species.name

    @TypeConverter
    fun toSpecies(value: String): Species = try {
        Species.valueOf(value)
    } catch (e: Exception) {
        Species.OTHER
    }
}
