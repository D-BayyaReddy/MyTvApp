package com.fitness.tv.trainer

import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Availability(val label: String, val icon: String, val tint: Long) {
    AVAILABLE("Available", "✓", 0xff74e9a4), IN_SESSION("In session", "▶", 0xffffab69),
    ON_BREAK("On break", "Ⅱ", 0xff88baff), BUSY("Busy", "◆", 0xffcc9aff),
    AWAY("Away", "↗", 0xffffda72), ABSENT("Absent", "×", 0xffff9292),
    OFF_DUTY("Off duty", "○", 0xffb8c2cf), ON_LEAVE("On leave", "◇", 0xffb8c2cf),
    UNKNOWN("Status unconfirmed", "?", 0xffb8c2cf)
}
enum class SessionState { SCHEDULED, IN_PROGRESS, PAUSED, COMPLETED, CANCELLED, NO_SHOW }
data class Slot(val start: String, val end: String, val state: SessionState, val label: String,
                val actual: String?, val estimate: String?, val finished: String?) {
    val active get() = state == SessionState.IN_PROGRESS || state == SessionState.PAUSED
}
data class Trainer(val id: String, val name: String, val designation: String, val speciality: String,
                   val photo: String?, val zone: String?, val certifications: String?, val shifts: List<String>,
                   val present: Boolean, val status: Availability, val updated: String, val expected: String?,
                   val message: String?, val sessions: List<Slot>) {
    val current get() = sessions.firstOrNull { it.active }
}
data class OverlayConfig(val interval: Int = 60, val duration: Int = 10, val cooldown: Int = 120,
                         val screens: List<String> = listOf("Home","Video","Exercise","Live Gym"),
                         val statuses: List<String> = Availability.entries.map { it.name },
                         val position: String = "left", val broadcast: String? = null, val sequence: String? = null)
data class Board(val timezone: String, val updated: String, val trainers: List<Trainer>, val demo: Boolean,
                 val overlays: OverlayConfig = OverlayConfig(), val preferences: Map<String,Boolean> = emptyMap()) {
    private val zone get() = ZoneId.of(timezone)
    fun time(value: String?) = value?.let { DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT).withZone(zone).format(Instant.parse(it)) } ?: "—"
    fun date(value: String) = Instant.parse(value).atZone(zone).toLocalDate()
    fun today(t: Trainer) = t.sessions.filter { date(it.start) == date(updated) }
    fun completed(t: Trainer) = t.sessions.count { it.finished?.let(::date) == date(updated) }
    fun remaining(t: Trainer) = today(t).count { it.state == SessionState.SCHEDULED }
}

fun sampleBoard(now: Instant = Instant.now()): Board {
    val timezone = "Asia/Kolkata"
    val nine = now.atZone(ZoneId.of(timezone)).withHour(9).withMinute(0).toInstant()
    val trainers = listOf("Arjun", "Priya", "Rahul").mapIndexed { i, name ->
        val status = listOf(Availability.IN_SESSION, Availability.ON_BREAK, Availability.AVAILABLE)[i]
        val start = now.minusSeconds(600).toString()
        val end = now.plusSeconds(2100).toString()
        Trainer("sample-$i", name, "Personal trainer", listOf("Strength", "Mobility", "Conditioning")[i],
            null, listOf("Strength floor", "Studio", "Cardio floor")[i], null, listOf("09:00 – 18:00"),
            true, status, now.toString(), if (i == 1) now.plusSeconds(900).toString() else null, null,
            if (i == 0) listOf(Slot(start,end,SessionState.IN_PROGRESS,"Personal Training Session",start,end,null))
            else listOf(Slot(nine.plusSeconds(28800).toString(),nine.plusSeconds(31500).toString(),
                SessionState.SCHEDULED,"Personal Training Session",null,null,null)))
    }
    return Board(timezone, now.toString(), trainers, true)
}

// Least-recently shown trainers get a turn before a recently seen trainer repeats.
class OverlayRotation {
    private val seen = mutableMapOf<String, Long>()
    private val changes = linkedSetOf<String>()
    private var previous = emptyMap<String, Availability>()
    private var sequence: String? = null
    private var last = Long.MIN_VALUE
    private var priorityTurn = true
    fun observe(board: Board) {
        for (trainer in board.trainers) {
            if (previous[trainer.id]?.let { it != trainer.status } == true) changes.add(trainer.id)
        }
        previous = board.trainers.associate { it.id to it.status }
        changes.retainAll(previous.keys)
        if (sequence != board.overlays.sequence) {
            board.overlays.broadcast?.let(changes::add)
            sequence = board.overlays.sequence
        }
    }
    fun next(board: Board, screen: String, now: Long): Trainer? {
        val config = board.overlays
        if (screen !in config.screens || (last != Long.MIN_VALUE && now - last < config.interval.coerceAtLeast(15))) return null
        val candidates = board.trainers.filter { it.status.name in config.statuses &&
            (seen[it.id]?.let { time -> now - time >= config.cooldown } ?: true) }
        val oldest = candidates.minOfOrNull { seen[it.id] ?: Long.MIN_VALUE } ?: return null
        val eligible = candidates.filter { (seen[it.id] ?: Long.MIN_VALUE) == oldest }
        val priority = if(priorityTurn) changes.firstNotNullOfOrNull { id -> candidates.find { it.id==id } } else null
        val chosen = priority ?: eligible.random()
        priorityTurn = priority == null
        seen[chosen.id] = now
        changes.remove(chosen.id)
        last = now
        return chosen
    }
}

