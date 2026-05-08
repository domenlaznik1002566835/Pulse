package com.pulse.app

import org.jetbrains.exposed.dao.id.IntIdTable
import org.jetbrains.exposed.sql.Column

object Characters : IntIdTable() {
    val name: Column<String> = varchar("name", 50)
    val gameType: Column<String> = varchar("game_type", 20)
    val level: Column<Int> = integer("level").default(1)
    val hpCurrent: Column<Int> = integer("hp_current").default(10)
    val hpMax: Column<Int> = integer("hp_max").default(10)
}