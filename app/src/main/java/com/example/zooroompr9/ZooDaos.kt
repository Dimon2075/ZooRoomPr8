package com.example.zooroompr9

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EnclosureDao : BaseDao<Enclosure> {
    @Query("SELECT * FROM enclosures")
    suspend fun getAll(): List<Enclosure>

    @Query("SELECT * FROM enclosures WHERE id = :id")
    suspend fun getById(id: Int): Enclosure?
}

@Dao
interface AnimalDao : BaseDao<Animal> {
    @Query("SELECT * FROM animals")
    suspend fun getAll(): List<Animal>

    @Query("SELECT * FROM animals WHERE id = :id")
    suspend fun getById(id: Int): Animal?

    @Query("SELECT * FROM animals WHERE enclosureId = :enclosureId")
    fun observeByEnclosure(enclosureId: Int): Flow<List<Animal>>

    @Query("SELECT * FROM animals WHERE age > :minAge ORDER BY age DESC")
    suspend fun findOlderThan(minAge: Int): List<Animal>

    @Query("""
        SELECT e.title AS enclosureTitle, AVG(a.age) AS avgAge 
        FROM enclosures e 
        JOIN animals a ON e.id = a.enclosureId 
        GROUP BY e.id
    """)
    suspend fun getAverageAgeByEnclosure(): List<EnclosureAvgAge>

    @Query("""
        SELECT a.name AS animalName, a.species AS species, a.age AS age, e.title AS enclosureTitle 
        FROM animals a 
        INNER JOIN enclosures e ON a.enclosureId = e.id
    """)
    suspend fun getAnimalsWithEnclosure(): List<AnimalWithEnclosure>
}
