package com.fitness.tv

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

data class DisplayWindow(val days:Set<DayOfWeek>,val start:LocalTime,val end:LocalTime){
    fun includes(now:LocalDateTime):Boolean{
        val time=now.toLocalTime()
        if(start==end) return now.dayOfWeek in days
        if(start<end) return now.dayOfWeek in days && time>=start && time<end
        return (time>=start && now.dayOfWeek in days) ||
                (time<end && now.minusDays(1).dayOfWeek in days)
    }
    companion object{
        fun read(owner:Owner):DisplayWindow{
            val days=owner.get("days","1,2,3,4,5,6,7").split(",").mapNotNull{it.toIntOrNull()}.map(DayOfWeek::of).toSet()
            return DisplayWindow(days,LocalTime.parse(owner.get("from","06:00")),LocalTime.parse(owner.get("to","22:00")))
        }
    }
}
