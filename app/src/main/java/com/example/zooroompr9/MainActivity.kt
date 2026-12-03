package com.example.zooroompr9

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = AppDatabase.getInstance(this)
        val console = Console(db)

        val flowJob = console.observeFlow(lifecycleScope)

        val testScript = listOf(
            "add_enc Саванна 450.5",
            "add_enc Тайга 600.0",
            "add 1 LION Симба 5",
            "add 1 ELEPHANT Дамбо 12",
            "add 2 BEAR Балу 8",
            "addmany 1:LION:Нала:4;2:WOLF:Акела:6;2:TIGER:Шерхан:9",
            "list",
            "find 6",
            "stat",
            "join",
            "update 1 Муфаса 10",
            "delete 3",
            "list",
            "add 999 WOLF Призрак 3",
            "add 1 BEAR \"\" 4",
            "update 888 Тест 5",
            "delete 888",
            "benchmark"
        )

        lifecycleScope.launch(Dispatchers.IO) {
            delay(3000)
            console.run(testScript)
            delay(1000)
            flowJob.cancel()
        }

        setContent {
            Text(text = "Room Lab (Вариант 9) запущена. Смотрите Logcat (тег ROOM_LAB).")
        }
    }
}
