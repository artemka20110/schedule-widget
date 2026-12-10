package com.jopkw.schedule

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(this, "Додай віджет «Розклад» на головний екран", Toast.LENGTH_LONG).show()
        ScheduleWidget.refresh(this)
        finish()
    }
}
