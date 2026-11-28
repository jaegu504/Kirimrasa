package com.wabulk.sender

import com.wabulk.sender.data.io.BackupContact
import com.wabulk.sender.data.io.BackupManager
import com.wabulk.sender.data.io.CsvContactParser
import com.wabulk.sender.data.io.CsvParseResult
import com.wabulk.sender.data.local.db.ContactEntity
import com.wabulk.sender.data.repository.AiRewriteRepository
import com.wabulk.sender.domain.model.ComposerState
import com.wabulk.sender.domain.model.MessageBubble
import com.wabulk.sender.domain.personal.CampaignDefaults
import com.wabulk.sender.domain.personal.Relationship
import com.wabulk.sender.domain.personal.buildReviewEntry
import com.wabulk.sender.domain.personal.templateFor
import com.wabulk.sender.domain.personal.withChanges
import com.wabulk.sender.domain.spintax.SpintaxParser
import com.wabulk.sender.engine.queue.DispatchQueueManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalMessageTest {

    private fun contact(rel: String = "", ctx: String = "", id: Long = 1) =
        ContactEntity(id = id, rawName = "Budi Santoso", phoneNumber = "6281$id", customNickname = "Mas Budi", relationship = rel, context = ctx)

    private fun bubbles(vararg texts: String) = texts.mapIndexed { i, t -> MessageBubble(order = i, text = t) }

    @Test
    fun `Konteks is filled from the contact and empty when missing`() {
        val filled = DispatchQueueManager.buildQueueItem(contact(ctx = "teman kuliah"), bubbles("Halo {Nickname}, {Konteks}!"))
        assertEquals(listOf("Halo Mas Budi, teman kuliah!"), filled.bubbleTexts)
        val empty = DispatchQueueManager.buildQueueItem(contact(), bubbles("Halo {Nickname}, {Konteks}!"))
        assertEquals(listOf("Halo Mas Budi, !"), empty.bubbleTexts)
        assertEquals("x y", SpintaxParser.interpolateVariables("x {Konteks}", "A", mapOf(SpintaxParser.KONTEKS to "y")))
    }

    @Test
    fun `template follows the relationship and falls back to Umum`() {
        val general = bubbles("Umum")
        val tabs = mapOf(
            Relationship.OLD_FRIEND to bubbles("Lama"),
            Relationship.NETWORK to bubbles("  "),
            Relationship.PROSPECT to emptyList()
        )
        assertEquals("Lama", templateFor(Relationship.OLD_FRIEND, tabs, general).single().text)
        assertEquals("Umum", templateFor(Relationship.NETWORK, tabs, general).single().text)
        assertEquals("Umum", templateFor(Relationship.PROSPECT, tabs, general).single().text)
        assertEquals("Umum", templateFor(Relationship.NONE, tabs, general).single().text)
    }

    @Test
    fun `composer tabs keep their own bubbles`() {
        val state = ComposerState(bubbles = bubbles("Umum"))
            .switchTab(Relationship.PROSPECT)
            .let { it.updateBubbleText(it.bubbles[0].id, "Pelanggan") }
            .switchTab(Relationship.NONE)
        assertEquals("Umum", state.bubbles.single().text)
        assertEquals("Pelanggan", state.relationTabs.getValue(Relationship.PROSPECT).single().text)
        assertTrue(state.relationTabs.getValue(Relationship.OLD_FRIEND).isEmpty())
    }

    @Test
    fun `needs check only when the template uses Konteks and the context is blank`() {
        val base = DispatchQueueManager.buildQueueItem(contact(), emptyList())
        val defaults = CampaignDefaults()
        val withKonteks = bubbles("{Halo|Hai} {Nickname}, {Konteks}")
        val missing = buildReviewEntry(contact(ctx = " "), base, emptyMap(), withKonteks, defaults)
        assertTrue(missing.needsCheck)
        assertFalse(missing.item.bubbleTexts.single().contains("{"))
        assertFalse(buildReviewEntry(contact(ctx = "rekan kerja"), base, emptyMap(), withKonteks, defaults).needsCheck)
        assertFalse(buildReviewEntry(contact(), base, emptyMap(), bubbles("Halo {Nickname}"), defaults).needsCheck)

        // Filling the context in review re-renders from the locked template and clears the check
        val fixed = missing.withChanges("teman SMA", missing.template, edited = false, defaults = defaults)
        assertFalse(fixed.needsCheck)
        assertTrue(fixed.item.bubbleTexts.single().endsWith("Mas Budi, teman SMA"))
        assertEquals(missing.item.bubbleTexts.single().substringBefore(" "), fixed.item.bubbleTexts.single().substringBefore(" "))
    }

    @Test
    fun `old backup without the new fields still decodes`() {
        val old = """{"app":"kirimrasa","format":1,"contacts":[{"name":"Budi","phone":"0812","nickname":"Bud"}]}"""
        val c = BackupManager.decode(old)!!.contacts.single()
        assertEquals("", c.relationship)
        assertEquals("", c.context)
    }

    @Test
    fun `merge lets a filled backup value win and a blank one keep the phone's`() {
        val existing = contact(rel = Relationship.NETWORK, ctx = "dari HP")
        val filled = BackupManager.merge(existing, BackupContact("Budi", existing.phoneNumber, relationship = Relationship.PROSPECT, context = "dari backup"))
        assertEquals(Relationship.PROSPECT, filled.relationship)
        assertEquals("dari backup", filled.context)
        val blank = BackupManager.merge(existing, BackupContact("Budi", existing.phoneNumber))
        assertEquals(Relationship.NETWORK, blank.relationship)
        assertEquals("dari HP", blank.context)
        val fresh = BackupManager.merge(null, BackupContact("Rina", "0813", relationship = Relationship.OLD_FRIEND, context = "tetangga"))
        assertEquals(Relationship.OLD_FRIEND, fresh.relationship)
        assertEquals("tetangga", fresh.context)
        assertEquals(existing.context, BackupManager.toBackup(existing).context)
    }

    @Test
    fun `CSV round trip keeps Hubungan and Konteks`() {
        val contacts = listOf(
            contact(rel = Relationship.OLD_FRIEND, ctx = "teman kuliah, \"anak teknik\"", id = 1).copy(tagsJson = "[\"VIP\",\"Kantor\"]"),
            contact(rel = Relationship.NONE, ctx = "", id = 2)
        )
        val csv = CsvContactParser.toCsv(contacts)
        val parsed = (CsvContactParser.parseCsv(csv) as CsvParseResult.Success).contacts
        assertEquals(Relationship.OLD_FRIEND, parsed[0].relationship)
        assertEquals("teman kuliah, \"anak teknik\"", parsed[0].context)
        assertEquals(listOf("VIP", "Kantor"), parsed[0].tags)
        assertEquals("", parsed[1].relationship)
        assertEquals(Relationship.OLD_FRIEND, parsed[0].toContactEntity().relationship)
    }

    @Test
    fun `CSV import accepts codes and Turkish labels`() {
        val csv = "Isim,Telefon,İlişki,Bağlam\nAyşe,0532111,Potansiyel müşteri,fuarda tanıştık\nAli,0532222,NETWORK,\nCan,0532333,bilinmeyen,"
        val parsed = (CsvContactParser.parseCsv(csv) as CsvParseResult.Success).contacts
        assertEquals(listOf(Relationship.PROSPECT, Relationship.NETWORK, Relationship.NONE), parsed.map { it.relationship })
        assertEquals("fuarda tanıştık", parsed[0].context)
        assertEquals(Relationship.NETWORK, Relationship.parse("relasi"))
    }

    @Test
    fun `AI output that keeps Konteks is valid`() {
        assertTrue(AiRewriteRepository.isValidOutput("Halo {Nickname}, {Konteks}", listOf("Hai {Nickname}! {Konteks}")))
    }
}
