package com.example.testuiflow

import android.content.Context
import androidx.room.Room
import com.example.testuiflow.room.AppDatabase
import com.example.testuiflow.room.ProxyRepository
import com.example.testuiflow.room.RoomProxyRepository

object ServiceLocator {
    @Volatile private var appContext: Context? = null


    fun init(context: Context) { appContext = context.applicationContext }


    val db: AppDatabase by lazy {
        val ctx = appContext ?: error("ServiceLocator.init(context) must be called before use")
        Room.databaseBuilder(ctx, AppDatabase::class.java, "proxy.db")
            .fallbackToDestructiveMigration() // Demo 用；正式專案請加 Migration
            .build()
    }


    val repo: ProxyRepository by lazy { RoomProxyRepository(db.proxyDao()) }
}