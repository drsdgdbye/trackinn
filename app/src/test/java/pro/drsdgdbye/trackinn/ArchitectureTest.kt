package pro.drsdgdbye.trackinn

import java.io.File
import java.lang.reflect.Modifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchitectureTest {
    private val sources = File("src/main/java/pro/drsdgdbye/trackinn")

    @Test
    fun layersRespectDependencies() {
        assertTrue(sources.isDirectory)
        // shortcut: проверяем явные ссылки; при выделении Gradle-модулей зависимости проверит компилятор.
        for (file in sources.walkTopDown().filter { it.extension == "kt" }) {
            val layer = file.relativeTo(sources).invariantSeparatorsPath.substringBefore('/')
            val forbidden = when (layer) {
                "domain" -> """androidx?|com\.google\.gson|pro\.drsdgdbye\.trackinn\.(ui|di|data)"""
                "data" -> """pro\.drsdgdbye\.trackinn\.(ui|di)"""
                "di" -> continue
                else -> """androidx\.(room|datastore)|pro\.drsdgdbye\.trackinn\.(data|domain\.\w+\.repository)"""
            }
            val reference = Regex("""\b($forbidden)\.""")
            assertFalse(file.path, reference.containsMatchIn(file.readText()))
        }
    }

    @Test
    fun useCasesExposeOnlyInvoke() {
        val classes = sources.resolve("domain").walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            val source = file.readText()
            val pkg = source.lineSequence().first { it.startsWith("package ") }.removePrefix("package ")
            Regex("""\bclass (\w+UseCase)\b""").findAll(source).map { "$pkg.${it.groupValues[1]}" }
        }.toList()
        assertTrue(classes.isNotEmpty())
        for (name in classes) {
            val public = Class.forName(name).declaredMethods.filter { Modifier.isPublic(it.modifiers) && !it.isSynthetic }
            assertEquals(name, listOf("invoke"), public.map { it.name.substringBefore('-') })
        }
    }
}
