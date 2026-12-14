package com.fitness.tv

import com.google.gson.JsonParser
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class TutorialTest {
    @Test fun instagramUrls() {
        assertEquals("https://www.instagram.com/reel/Ab_1-2/",
            instagramLink("https://instagram.com/reel/Ab_1-2/?igsh=abc"))
        assertNull(instagramLink("https://www.instagram.com.example.com/p/foo/"))
        assertNull(instagramLink("https://instagram.com/p/../"))
        assertNull(instagramLink(""))
    }

    @Test fun catalogHasOfflineStepsAndMatchingClipSlots() {
        fun entries(file: String, key: String) = JsonParser.parseString(
            File("src/main/assets/$file.json").readText()
        ).asJsonObject[key].asJsonArray.map { it.asJsonObject }
        val exercises = entries("catalog","exercises")
        val names = exercises.map { it["name"].asString }.toSet()
        exercises.forEach {
            val steps = it["steps"].asJsonArray
            assertTrue(steps.size() >= 2 && steps.all { step -> step.asString.isNotBlank() })
            assertTrue(it["exerciseDbId"].asString.matches(Regex("[A-Za-z0-9]*")))
        }
        val clips = entries("instagram_tutorials","videos")
        assertEquals(names, clips.map { it["exercise"].asString }.toSet())
        clips.forEach {
            val url = it["url"].asString
            if (url.isNotBlank()) assertNotNull(instagramLink(url))
        }
    }
}
