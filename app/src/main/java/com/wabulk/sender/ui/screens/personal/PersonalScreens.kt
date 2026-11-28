package com.wabulk.sender.ui.screens.personal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wabulk.sender.data.local.db.ContactEntity
import com.wabulk.sender.data.locale.PersonalTexts
import com.wabulk.sender.data.locale.personalTexts
import com.wabulk.sender.data.repository.ContactRepository
import com.wabulk.sender.domain.personal.CampaignDefaults
import com.wabulk.sender.domain.personal.Relationship
import com.wabulk.sender.domain.personal.ReviewEntry
import com.wabulk.sender.domain.personal.needsContext
import com.wabulk.sender.domain.personal.renderBubbles
import com.wabulk.sender.domain.personal.withChanges
import com.wabulk.sender.engine.queue.model.QueueItem
import com.wabulk.sender.theme.AppleTheme
import com.wabulk.sender.theme.GroupCard
import com.wabulk.sender.theme.PrimaryCapsuleButton
import com.wabulk.sender.theme.SegmentedControl
import com.wabulk.sender.theme.TintPill
import com.wabulk.sender.theme.appleBackground
import com.wabulk.sender.theme.springClickable

/** The recipients of one campaign while the user reviews them; Compose state so edits redraw. */
class ReviewSession(entries: List<ReviewEntry>, val defaults: CampaignDefaults) {
    var entries by mutableStateOf(entries)
        private set

    fun toggleSkip(index: Int) {
        entries = entries.toMutableList().also { it[index] = it[index].copy(skipped = !it[index].skipped) }
    }

    fun applyEdit(index: Int, context: String, template: List<String>, edited: Boolean) {
        entries = entries.toMutableList().also { it[index] = it[index].withChanges(context, template, edited, defaults) }
    }

    /** Exactly the items shown, minus the skipped ones. */
    fun itemsToSend(): List<QueueItem> = entries.filterNot { it.skipped }.map { it.item }
}

// ---------------------------------------------------------------------------------------------
// "Isi konteks": step through the selected contacts and give each a relationship and a context
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FillContextScreen(
    contacts: List<ContactEntity>,
    onSaveRelationship: (Long, String) -> Unit,
    onSaveContext: (Long, String) -> Unit,
    onDone: () -> Unit
) {
    val pt = personalTexts()
    val c = AppleTheme.colors
    var onlyEmpty by remember { mutableStateOf(false) }
    // Fixed list of ids per filter, so saving a context does not shift the contact under the user's thumb
    val ids = remember(onlyEmpty, contacts.isEmpty()) {
        contacts.filter { !onlyEmpty || it.context.isBlank() }.map { it.id }
    }
    var index by remember(ids) { mutableIntStateOf(0) }
    val current = ids.getOrNull(index)?.let { id -> contacts.find { it.id == id } }

    FullScreen(title = pt.fillTitle, doneText = pt.done, onDone = onDone) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pt.progress((index + 1).coerceAtMost(ids.size), ids.size),
                    color = c.secondaryLabel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                TintPill(
                    text = pt.onlyEmpty,
                    background = if (onlyEmpty) c.blueTint else c.fill,
                    content = if (onlyEmpty) c.blueOnTint else c.label,
                    icon = if (onlyEmpty) Icons.Default.Check else null,
                    selected = onlyEmpty,
                    onClick = { onlyEmpty = !onlyEmpty }
                )
            }
        }
        item {
            if (current == null) {
                GroupCard(padding = 20.dp, spacing = 16.dp) {
                    // Empty list: say why; past the last contact only "Selesai" is left
                    if (ids.isEmpty()) Text(text = if (onlyEmpty) pt.allFilled else pt.nothingHere, color = c.label, fontSize = 16.sp)
                    PrimaryCapsuleButton(text = pt.done, onClick = onDone)
                }
            } else {
                // Keyed by contact so the field starts from that contact's saved context
                var text by remember(current.id) { mutableStateOf(current.context) }
                GroupCard(padding = 16.dp, spacing = 14.dp) {
                    PersonHeader(current, pt)
                    Text(text = pt.relationship, color = c.secondaryLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    RelationshipChips(selected = current.relationship, pt = pt) { code ->
                        onSaveRelationship(current.id, if (code == current.relationship) Relationship.NONE else code)
                    }
                    Text(text = pt.contextLabel, color = c.secondaryLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    PersonalField(value = text, onValueChange = { text = it }, placeholder = pt.contextHint, minHeight = 110)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        TintPill(text = pt.skip, background = c.fill, content = c.label, onClick = { index++ })
                        PrimaryCapsuleButton(
                            text = pt.saveNext,
                            onClick = {
                                onSaveContext(current.id, text)
                                index++
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// "Tinjau per orang": every recipient's final message before dispatch
// ---------------------------------------------------------------------------------------------

@Composable
fun ReviewScreen(
    session: ReviewSession,
    onEdit: (Int) -> Unit,
    onSend: () -> Unit,
    onClose: () -> Unit
) {
    val pt = personalTexts()
    val c = AppleTheme.colors
    val entries = session.entries
    var filter by remember { mutableIntStateOf(0) }
    val active = entries.filterNot { it.skipped }
    val toCheck = active.count { it.needsCheck }
    val shown = entries.withIndex().filter { (_, e) ->
        when (filter) {
            1 -> !e.skipped && e.needsCheck
            2 -> e.skipped
            else -> true
        }
    }

    FullScreen(
        title = pt.reviewTitle,
        doneText = pt.close,
        onDone = onClose,
        bottom = {
            Text(text = pt.delaysStay, color = c.secondaryLabel, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
            PrimaryCapsuleButton(text = pt.sendTo(active.size), enabled = active.isNotEmpty(), onClick = onSend)
        }
    ) {
        item {
            Text(
                text = pt.reviewSummary(active.size - toCheck, toCheck),
                color = if (toCheck > 0) c.orangeOnTint else c.greenOnTint,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            SegmentedControl(
                options = listOf(pt.filterAll, pt.filterCheck, pt.filterSkipped),
                selectedIndex = filter,
                onSelect = { filter = it }
            )
        }
        if (shown.isEmpty()) {
            item { Text(text = pt.nothingHere, color = c.secondaryLabel, fontSize = 15.sp, modifier = Modifier.padding(8.dp)) }
        }
        itemsIndexed(shown, key = { _, e -> e.value.contact.id }) { _, (i, entry) ->
            ReviewCard(entry = entry, defaults = session.defaults, pt = pt, onToggleSkip = { session.toggleSkip(i) }, onEdit = { onEdit(i) })
        }
    }
}

@Composable
private fun ReviewCard(
    entry: ReviewEntry,
    defaults: CampaignDefaults,
    pt: PersonalTexts,
    onToggleSkip: () -> Unit,
    onEdit: () -> Unit
) {
    val c = AppleTheme.colors
    val warn = entry.needsCheck && !entry.skipped
    val name = entry.item.recipientName.ifBlank { entry.contact.phoneNumber }
    GroupCard(
        modifier = Modifier
            .alpha(if (entry.skipped) 0.5f else 1f)
            .then(if (warn) Modifier.border(1.5.dp, c.orange, RoundedCornerShape(20.dp)) else Modifier),
        padding = 14.dp,
        spacing = 10.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = name, color = c.label, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
            if (entry.contact.relationship.isNotBlank()) {
                Tag(pt.relationshipLabel(entry.contact.relationship), c.blueTint, c.blueOnTint)
            }
            if (entry.edited) Tag(pt.edited, c.purpleTint, c.purpleOnTint)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onToggleSkip) {
                Icon(
                    imageVector = if (entry.skipped) Icons.AutoMirrored.Filled.Undo else Icons.Default.Close,
                    contentDescription = if (entry.skipped) pt.unskipPerson(name) else pt.skipPerson(name),
                    tint = c.secondaryLabel
                )
            }
        }
        MessagePreview(previewTexts(entry.contact, entry.template, defaults, pt.emptyContext), pt.emptyContext)
        if (!entry.skipped) {
            Text(
                text = pt.editPerson,
                color = c.blue,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .springClickable(onClick = onEdit)
                    .padding(vertical = 10.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Edit one person for this campaign
// ---------------------------------------------------------------------------------------------

@Composable
fun EditPersonScreen(
    entry: ReviewEntry,
    defaults: CampaignDefaults,
    onCancel: () -> Unit,
    onSave: (context: String, saveToContact: Boolean, template: List<String>, edited: Boolean) -> Unit
) {
    val pt = personalTexts()
    val c = AppleTheme.colors
    var context by remember { mutableStateOf(entry.contact.context) }
    var saveToContact by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf(entry.edited) }
    val own = remember { entry.template.toMutableStateList() }
    // Not hand-edited: the message follows the template, so a new context shows up in it at once
    val rendered = renderBubbles(entry.contact.copy(context = context.trim()), entry.original, defaults)
    val shown: List<String> = if (edited) own else rendered
    val template: List<String> = if (edited) own.toList() else entry.original
    val name = entry.item.recipientName.ifBlank { entry.contact.phoneNumber }

    FullScreen(
        title = pt.editTitle(name),
        doneText = pt.cancel,
        onDone = onCancel,
        bottom = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                TintPill(text = pt.cancel, background = c.fill, content = c.label, onClick = onCancel)
                PrimaryCapsuleButton(
                    text = pt.save,
                    onClick = { onSave(context, saveToContact, template, edited) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) {
        item {
            GroupCard(padding = 16.dp, spacing = 10.dp) {
                Text(text = pt.contextLabel, color = c.secondaryLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                PersonalField(value = context, onValueChange = { context = it }, placeholder = pt.contextHint, minHeight = 90)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .springClickable { saveToContact = !saveToContact },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = saveToContact,
                        onCheckedChange = { saveToContact = it },
                        colors = CheckboxDefaults.colors(checkedColor = c.blue, uncheckedColor = c.tertiaryLabel)
                    )
                    Text(text = pt.saveToContact, color = c.label, fontSize = 15.sp)
                }
            }
        }
        item {
            GroupCard(padding = 16.dp, spacing = 10.dp) {
                Text(text = pt.messageLabel, color = c.secondaryLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                shown.forEachIndexed { i, text ->
                    Text(text = pt.bubble(i + 1), color = c.blueOnTint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    PersonalField(
                        value = text,
                        onValueChange = { value ->
                            if (!edited) {
                                own.clear()
                                own.addAll(rendered)
                                edited = true
                            }
                            own[i] = value
                        },
                        placeholder = "",
                        minHeight = 70
                    )
                }
                if (edited) {
                    TintPill(text = pt.resetToTemplate, background = c.blueTint, content = c.blueOnTint, onClick = { edited = false })
                }
            }
        }
        item {
            GroupCard(padding = 16.dp, spacing = 10.dp) {
                Text(text = pt.preview, color = c.secondaryLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                MessagePreview(previewTexts(entry.contact.copy(context = context.trim()), template, defaults, pt.emptyContext), pt.emptyContext)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------------------------

/**
 * What the card shows: the rendered message, with [marker] where {Konteks} would come out empty.
 * Spintax is already locked in [template], so apart from the marker this is the text that is sent.
 */
private fun previewTexts(contact: ContactEntity, template: List<String>, defaults: CampaignDefaults, marker: String): List<String> =
    if (needsContext(template, contact.context)) renderBubbles(contact.copy(context = marker), template, defaults)
    else renderBubbles(contact, template, defaults)

@Composable
private fun MessagePreview(texts: List<String>, marker: String) {
    val c = AppleTheme.colors
    val markStyle = SpanStyle(color = c.orangeOnTint, background = c.orangeTint, fontWeight = FontWeight.SemiBold)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        texts.filter { it.isNotBlank() }.forEach { text ->
            Text(
                text = highlight(text, marker, markStyle),
                color = c.label,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.chatBubble)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

private fun highlight(text: String, marker: String, style: SpanStyle): AnnotatedString = buildAnnotatedString {
    var start = 0
    while (marker.isNotEmpty()) {
        val i = text.indexOf(marker, start)
        if (i < 0) break
        append(text.substring(start, i))
        withStyle(style) { append(marker) }
        start = i + marker.length
    }
    append(text.substring(start))
}

@Composable
private fun PersonHeader(contact: ContactEntity, pt: PersonalTexts) {
    val c = AppleTheme.colors
    val nick = contact.customNickname.ifBlank { ContactRepository.extractSmartNickname(contact.rawName) }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = contact.rawName, color = c.label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(text = contact.phoneNumber, color = c.secondaryLabel, fontSize = 14.sp)
        Text(text = pt.calledAs(nick), color = c.blueOnTint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelationshipChips(selected: String, pt: PersonalTexts, onTap: (String) -> Unit) {
    val c = AppleTheme.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Relationship.CODES.forEach { code ->
            val on = code == selected
            TintPill(
                text = pt.relationshipLabel(code),
                background = if (on) c.blueTint else c.fill,
                content = if (on) c.blueOnTint else c.label,
                icon = if (on) Icons.Default.Check else null,
                selected = on,
                onClick = { onTap(code) }
            )
        }
    }
}

@Composable
private fun Tag(text: String, background: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color) {
    Text(
        text = text,
        color = content,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun PersonalField(value: String, onValueChange: (String) -> Unit, placeholder: String, minHeight: Int) {
    val c = AppleTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = TextStyle(color = c.label, fontSize = 16.sp, lineHeight = 22.sp),
        cursorBrush = SolidColor(c.blue),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.fill)
                    .padding(12.dp)
            ) {
                if (value.isEmpty()) Text(text = placeholder, color = c.tertiaryLabel, fontSize = 16.sp)
                inner()
            }
        }
    )
}

/** Full-screen page over the tabs: title, a close/done action, a scrolling list and an optional bottom bar. */
@Composable
private fun FullScreen(
    title: String,
    doneText: String,
    onDone: () -> Unit,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    val c = AppleTheme.colors
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .appleBackground(c)
                .safeDrawingPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, color = c.label, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                HeaderAction(doneText, onDone)
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
            if (bottom != null) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = bottom
                )
            }
        }
    }
}

@Composable
private fun RowScope.HeaderAction(text: String, onClick: () -> Unit) {
    val c = AppleTheme.colors
    Text(
        text = text,
        color = c.blue,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .springClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    )
}
