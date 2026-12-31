package com.example.othello

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import org.w3c.dom.NodeList

class LocaleResourceContractTest {
    private val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()

    @Test
    fun supportedLocalesAreJapaneseAndEnglishAndAppCompatPersistsTheChoice() {
        val manifest = xml.parse(File("src/main/AndroidManifest.xml"))
        val app = manifest.getElementsByTagName("application").elements().single()
        assertEquals("@xml/locales_config", app.getAttribute("android:localeConfig"))
        val config = xml.parse(File("src/main/res/xml/locales_config.xml"))
        val locales = config.getElementsByTagName("locale").elements().map { it.getAttribute("android:name") }
        assertEquals(setOf("ja", "en"), locales.toSet())

        val service = app.getElementsByTagName("service").elements().single {
            it.getAttribute("android:name") == "androidx.appcompat.app.AppLocalesMetadataHolderService"
        }
        val storage = service.getElementsByTagName("meta-data").elements().single {
            it.getAttribute("android:name") == "autoStoreLocales"
        }
        assertEquals("true", storage.getAttribute("android:value"))
    }

    @Test
    fun translatedStringsMatchDefaultKeysAndFormatArguments() {
        val english = readStrings("values")
        val japanese = readStrings("values-ja")
        assertEquals("Language", english["language_setting"])
        assertEquals("言語", japanese["language_setting"])
        assertEquals(english.keys, japanese.keys)
        english.forEach { (id, value) ->
            assertEquals(formatArguments(value), formatArguments(japanese.getValue(id)), id)
        }
        readStrings("values-en").forEach { (id, value) ->
            assertEquals(english.getValue(id), value, id)
        }
    }

    private fun readStrings(directory: String): Map<String, String> = buildMap {
        File("src/main/res/$directory").listFiles().orEmpty().filter { it.extension == "xml" }.forEach { file ->
            val strings = xml.parse(file).getElementsByTagName("string").elements()
            for (string in strings) {
                if (string.getAttribute("translatable") == "false") continue
                val id = string.getAttribute("name")
                assertTrue(put(id, string.textContent) == null, "Duplicate string $id in $directory")
            }
        }
    }

    private fun NodeList.elements(): List<Element> = (0 until length).map { item(it) as Element }

    private fun formatArguments(value: String): List<String> =
        Regex("""%\d+\$[a-zA-Z]""").findAll(value).map { it.value }.sorted().toList()
}
