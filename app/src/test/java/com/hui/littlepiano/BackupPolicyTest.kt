package com.hui.littlepiano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class BackupPolicyTest {
    private fun parse(path: String) = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(File("src/main/res/xml/$path")).documentElement
    private fun includes(node: Element): Set<Pair<String, String>> {
        val entries = node.getElementsByTagName("include")
        return (0 until entries.length).map {
            val item = entries.item(it) as Element
            item.getAttribute("domain") to item.getAttribute("path")
        }.toSet()
    }

    @Test fun cloudAndDeviceBackupOnlyIncludeWorksAndSettings() {
        val expected = setOf("file" to "pieces/", "sharedpref" to "practice.xml", "sharedpref" to "studio.xml")
        assertEquals(expected, includes(parse("backup_rules.xml")))
        val rules = parse("data_extraction_rules.xml")
        for (name in listOf("cloud-backup", "device-transfer")) {
            val blocks = rules.getElementsByTagName(name)
            assertEquals(1, blocks.length)
            assertEquals(expected, includes(blocks.item(0) as Element))
        }
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("@xml/backup_rules"))
        assertTrue(manifest.contains("@xml/data_extraction_rules"))
        assertTrue(manifest.contains("android:allowBackup=\"true\""))
    }
}
