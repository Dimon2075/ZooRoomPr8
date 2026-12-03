package com.example.zooroompr9

import android.util.Log
import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.system.measureTimeMillis

class Console(private val db: AppDatabase) {
    private val tag = "ROOM_LAB"

    fun observeFlow(scope: CoroutineScope): Job {
        return scope.launch {
            db.animalDao().observeByEnclosure(1).collect { list ->
                Log.i(tag, "[FLOW Вольер #1] Обновление списка (${list.size} шт.): ${list.map { it.name }}")
            }
        }
    }

    suspend fun run(script: List<String>) {
        for (line in script) {
            Log.d(tag, "> $line")
            try {
                execute(line)
            } catch (e: Exception) {
                Log.e(tag, "Ошибка выполнения '$line': ${e.message}")
            }
        }
    }

    private suspend fun execute(line: String) {
        val parts = line.trim().split("\\s+".toRegex())
        if (parts.isEmpty() || parts[0].isBlank()) return

        when (parts[0]) {
            "add_enc" -> {
                require(parts.size == 3) { "Формат: add_enc <title> <area>" }
                val title = parts[1].also { require(it.isNotBlank()) { "Название не может быть пустым" } }
                val area = parts[2].toDoubleOrNull() ?: throw IllegalArgumentException("Некорректная площадь")
                val id = db.enclosureDao().insert(Enclosure(title = title, area = area))
                Log.d(tag, "Добавлен вольер ID=$id ($title, $area кв.м)")
            }

            "add" -> {
                require(parts.size == 5) { "Формат: add <enclosureId> <species> <name> <age>" }
                val encId = parts[1].toIntOrNull() ?: throw IllegalArgumentException("Некорректный ID вольера")
                val species = Species.valueOf(parts[2].uppercase())
                val name = parts[3].also { require(it != "\"\"" && it.isNotBlank()) { "Имя животного не может быть пустым" } }
                val age = parts[4].toIntOrNull() ?: throw IllegalArgumentException("Некорректный возраст")
                require(age >= 0) { "Возраст не может быть отрицательным" }

                val id = db.animalDao().insert(
                    Animal(enclosureId = encId, species = species, name = name, age = age)
                )
                Log.d(tag, "Добавлено животное ID=$id: $name ($species, $age лет)")
            }

            "addmany" -> {
                require(parts.size == 2) { "Формат: addmany encId:species:name:age;..." }
                val items = parts[1].split(";").map { entry ->
                    val fields = entry.split(":")
                    require(fields.size == 4) { "Неверный формат элемента: $entry" }
                    Animal(
                        enclosureId = fields[0].toInt(),
                        species = Species.valueOf(fields[1].uppercase()),
                        name = fields[2].also { require(it.isNotBlank()) { "Пустое имя в пакете" } },
                        age = fields[3].toInt()
                    )
                }
                db.withTransaction {
                    db.animalDao().insertAll(items)
                }
                Log.d(tag, "В транзакции добавлено записей: ${items.size}")
            }

            "update" -> {
                require(parts.size == 4) { "Формат: update <id> <newName> <newAge>" }
                val id = parts[1].toIntOrNull() ?: throw IllegalArgumentException("Некорректный ID")
                val existing = db.animalDao().getById(id)
                    ?: throw NoSuchElementException("Животное с ID=$id не найдено")
                val newName = parts[2].also { require(it != "\"\"" && it.isNotBlank()) { "Имя не может быть пустым" } }
                val newAge = parts[3].toIntOrNull() ?: throw IllegalArgumentException("Некорректный возраст")

                db.animalDao().update(existing.copy(name = newName, age = newAge))
                Log.d(tag, "Обновлено животное ID=$id -> $newName ($newAge лет)")
            }

            "delete" -> {
                require(parts.size == 2) { "Формат: delete <id>" }
                val id = parts[1].toIntOrNull() ?: throw IllegalArgumentException("Некорректный ID")
                val existing = db.animalDao().getById(id)
                    ?: throw NoSuchElementException("Животное с ID=$id не найдено")

                db.animalDao().delete(existing)
                Log.d(tag, "Удалено животное ID=$id (${existing.name})")
            }

            "list" -> {
                val formatted = db.animalDao().getAll()
                    .filter { it.age >= 0 }
                    .sortedBy { it.age }
                    .map { "#${it.id} ${it.name} [${it.species}] — ${it.age} л. (Вольер #${it.enclosureId})" }

                if (formatted.isEmpty()) {
                    Log.d(tag, "Список животных пуст")
                } else {
                    formatted.forEach { Log.d(tag, it) }
                }
            }

            "find" -> {
                require(parts.size == 2) { "Формат: find <minAge>" }
                val minAge = parts[1].toIntOrNull() ?: throw IllegalArgumentException("Некорректный возраст")
                val result = db.animalDao().findOlderThan(minAge)
                Log.d(tag, "Найдено старше $minAge лет: ${result.size}")
                result.forEach { Log.d(tag, " -> ${it.name} (${it.species}), возраст: ${it.age}") }
            }

            "stat" -> {
                val stats = db.animalDao().getAverageAgeByEnclosure()
                Log.d(tag, "Средний возраст по вольерам:")
                stats.forEach {
                    Log.d(tag, " -> ${it.enclosureTitle}: ${"%.2f".format(it.avgAge)} лет")
                }
            }

            "join" -> {
                val joined = db.animalDao().getAnimalsWithEnclosure()
                Log.d(tag, "Животные и их вольеры (JOIN):")
                joined.forEach {
                    Log.d(tag, " -> ${it.animalName} (${it.species}, ${it.age} л.) живёт в '${it.enclosureTitle}'")
                }
            }

            "benchmark" -> {
                runBenchmark()
            }

            else -> Log.w(tag, "Неизвестная команда: ${parts[0]}")
        }
    }

    private suspend fun runBenchmark() {
        val encId = db.enclosureDao().getAll().firstOrNull()?.id
            ?: db.enclosureDao().insert(Enclosure(title = "Тестовый", area = 500.0)).toInt()

        val bulkAnimals = (1..1200).map { i ->
            Animal(
                enclosureId = encId,
                species = Species.entries[i % Species.entries.size],
                name = "Питомец_$i",
                age = i % 25
            )
        }
        db.withTransaction {
            db.animalDao().insertAll(bulkAnimals)
        }

        var kotlinCount = 0
        val timeKotlin = measureTimeMillis {
            kotlinCount = db.animalDao().getAll().filter { it.age > 15 }.size
        }

        var sqlCount = 0
        val timeSql = measureTimeMillis {
            sqlCount = db.animalDao().findOlderThan(15).size
        }

        Log.i(tag, "=== БЕНЧМАРК (1200+ записей, age > 15) ===")
        Log.i(tag, "Способ 1 (getAll + Kotlin filter): $timeKotlin мс (найдено: $kotlinCount)")
        Log.i(tag, "Способ 2 (SQL @Query): $timeSql мс (найдено: $sqlCount)")
    }
}
