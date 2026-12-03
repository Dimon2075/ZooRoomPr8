package com.example.zooroompr9

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "enclosures")
data class Enclosure(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val area: Double
)

@Entity(
    tableName = "animals",
    foreignKeys = [
        ForeignKey(
            entity = Enclosure::class,
            parentColumns = ["id"],
            childColumns = ["enclosureId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["enclosureId"])]
)
data class Animal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val enclosureId: Int,
    val species: Species,
    val name: String,
    val age: Int
)

data class AnimalWithEnclosure(
    val animalName: String,
    val species: Species,
    val age: Int,
    val enclosureTitle: String
)

data class EnclosureAvgAge(
    val enclosureTitle: String,
    val avgAge: Double
)
