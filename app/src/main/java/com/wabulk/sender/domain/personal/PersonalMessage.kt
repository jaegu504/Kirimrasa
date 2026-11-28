package com.wabulk.sender.domain.personal

import com.wabulk.sender.data.local.db.ContactEntity
import com.wabulk.sender.data.locale.IndonesianPersonalTexts
import com.wabulk.sender.data.locale.TurkishPersonalTexts
import com.wabulk.sender.domain.model.MessageBubble
import com.wabulk.sender.domain.spintax.SpintaxParser
import com.wabulk.sender.engine.queue.DispatchQueueManager
import com.wabulk.sender.engine.queue.model.QueueItem

/** Stable codes stored in ContactEntity.relationship; '' means none. */
object Relationship {
    const val NONE = ""
    const val OLD_FRIEND = "OLD_FRIEND"
    const val NETWORK = "NETWORK"
    const val PROSPECT = "PROSPECT"
    val CODES = listOf(OLD_FRIEND, NETWORK, PROSPECT)

    /** A CSV cell to a code: accepts the codes and the Indonesian and Turkish labels; anything else is none. */
    fun parse(raw: String): String {
        val v = raw.trim()
        if (v.isEmpty()) return NONE
        return CODES.firstOrNull { code ->
            listOf(IndonesianPersonalTexts, TurkishPersonalTexts)
                .flatMap { listOf(it.relationshipLabel(code), it.tabLabel(code)) }
                .plus(code)
                .any { it.equals(v, ignoreCase = true) }
        } ?: NONE
    }
}

/** The bubbles a contact gets: its relationship's tab when that tab has text, otherwise Umum. */
fun templateFor(
    relationship: String,
    tabs: Map<String, List<MessageBubble>>,
    general: List<MessageBubble>
): List<MessageBubble> =
    tabs[relationship]?.filter { it.text.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: general

/** The message asks for {Konteks} but this contact has none, so it would go out with a hole in it. */
fun needsContext(templateTexts: List<String>, context: String): Boolean =
    context.isBlank() && templateTexts.any { it.contains("{${SpintaxParser.KONTEKS}}") }

/**
 * One recipient on the review screen. [template] is the spintax-resolved text with variables still in
 * (or the user's own text when [edited]); [item] is rendered from it and is exactly what dispatch sends.
 */
data class ReviewEntry(
    val contact: ContactEntity,
    val template: List<String>,
    val item: QueueItem,
    val edited: Boolean = false,
    val skipped: Boolean = false,
    // The locked template from the composer, for "Kembalikan ke template"
    val original: List<String> = template
) {
    val needsCheck: Boolean get() = needsContext(template, contact.context)
}

/** Variables for the campaign that do not come from the contact. */
data class CampaignDefaults(val company: String = "", val custom1: String = "")

/** Renders [template] for [contact] into the locked bubble texts (spintax is already resolved). */
fun renderBubbles(contact: ContactEntity, template: List<String>, defaults: CampaignDefaults): List<String> =
    DispatchQueueManager.buildQueueItem(
        contact = contact,
        bubbles = template.mapIndexed { i, text -> MessageBubble(order = i, text = text) },
        defaultCompany = defaults.company,
        defaultCustom1 = defaults.custom1
    ).bubbleTexts

/**
 * Builds the review entry for one contact: picks the template by relationship, resolves spintax once
 * (so the preview is what gets sent) and renders the queue item. [base] carries node, media and fallback.
 */
fun buildReviewEntry(
    contact: ContactEntity,
    base: QueueItem,
    tabs: Map<String, List<MessageBubble>>,
    general: List<MessageBubble>,
    defaults: CampaignDefaults
): ReviewEntry {
    val locked = templateFor(contact.relationship, tabs, general).map { SpintaxParser.spin(it.text) }
    return ReviewEntry(contact, locked, base.copy(bubbleTexts = renderBubbles(contact, locked, defaults)))
}

/** Same entry after the user changed the contact's context or the message; re-renders from [template]. */
fun ReviewEntry.withChanges(
    newContext: String,
    newTemplate: List<String>,
    edited: Boolean,
    defaults: CampaignDefaults
): ReviewEntry {
    val updated = contact.copy(context = newContext.trim())
    return copy(
        contact = updated,
        template = newTemplate,
        edited = edited,
        item = item.copy(bubbleTexts = renderBubbles(updated, newTemplate, defaults))
    )
}
