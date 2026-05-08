package com.pulse.app

import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.io.File

object DatabaseManager {
    fun init() {
        // This ensures the database file is created in the same directory as Pulse
        val dbFile = File("pulse.db")
        Database.connect("jdbc:sqlite:${dbFile.absolutePath}", driver = "org.sqlite.JDBC")

        transaction {
            SchemaUtils.create(Characters)
        }
    }
}