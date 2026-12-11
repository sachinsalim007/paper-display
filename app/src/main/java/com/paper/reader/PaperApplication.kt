package com.paper.reader

import android.app.Application
import com.paper.reader.data.BookRepository
import com.paper.reader.data.CalendarRepository
import com.paper.reader.data.ClockRepository
import com.paper.reader.data.MessagesRepository
import com.paper.reader.data.PaperPreferences
import com.paper.reader.data.WeatherRepository

class PaperApplication : Application() {
    lateinit var preferences: PaperPreferences
        private set

    lateinit var bookRepository: BookRepository
        private set

    lateinit var weatherRepository: WeatherRepository
        private set

    lateinit var calendarRepository: CalendarRepository
        private set

    lateinit var messagesRepository: MessagesRepository
        private set

    lateinit var clockRepository: ClockRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = PaperPreferences(this)
        bookRepository = BookRepository(this)
        weatherRepository = WeatherRepository(this)
        calendarRepository = CalendarRepository(this)
        messagesRepository = MessagesRepository(this)
        clockRepository = ClockRepository(this)
    }
}
