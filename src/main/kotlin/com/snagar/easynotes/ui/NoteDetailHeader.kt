package com.snagar.easynotes.ui

import com.snagar.easynotes.model.Note
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import java.awt.Dimension
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.Timer

/**
 * The one-row header above an open note: "[7 / 7]  Edited Today, 10:53 AM  📌 ★"
 * on the left and the toolbars on the right.
 *
 * The toolbars always take priority over the text, so the two never overlap:
 *  - the navigation and "More" toolbars always keep their full width;
 *  - the middle [actionsToolbar] shrinks next, folding its trailing actions into
 *    a » overflow menu (it must use an auto-layout strategy);
 *  - the text drops whole pieces of information to fit what's left ("Edited",
 *    then pin/star, then the time, then the date, then a compact counter)
 *    instead of being cut mid-word.
 * Everything hidden stays available in the tooltip.
 */
internal class NoteDetailHeader(
    private val navToolbar: JComponent,
    private val actionsToolbar: JComponent,
    private val moreToolbar: JComponent,
) : JPanel(null) {

    private val counterLabel = object : JBLabel() {
        // Re-apply bold after Look-and-Feel changes reset the font.
        override fun updateUI() {
            super.updateUI()
            font = JBFont.label().asBold()
        }
    }
    private val metaLabel = JBLabel()

    private var index = 0
    private var total = 0
    private var note: Note? = null

    private val fullDateFormat = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault())

    // Keeps "Today"/"Yesterday" correct across midnight while visible.
    private val refreshTimer = Timer(REFRESH_MS) { revalidate(); repaint() }

    init {
        isOpaque = false
        counterLabel.border = JBUI.Borders.emptyLeft(2)
        add(counterLabel)
        add(metaLabel)
        add(navToolbar)
        add(actionsToolbar)
        add(moreToolbar)
    }

    fun update(index: Int, total: Int, note: Note?) {
        this.index = index
        this.total = total
        this.note = note
        val tooltip = tooltipText()
        counterLabel.toolTipText = tooltip
        metaLabel.toolTipText = tooltip
        revalidate()
        repaint()
    }

    override fun addNotify() {
        super.addNotify()
        refreshTimer.start()
    }

    override fun removeNotify() {
        refreshTimer.stop()
        super.removeNotify()
    }

    override fun getPreferredSize(): Dimension {
        if (isPreferredSizeSet) return super.getPreferredSize()
        val (counter, meta) = textVariants().first()
        val width = textWidth(counter, meta) + toolbarGap() + navToolbar.preferredSize.width +
            actionsToolbar.preferredSize.width + moreToolbar.preferredSize.width
        return withInsets(width)
    }

    override fun getMinimumSize(): Dimension {
        if (isMinimumSizeSet) return super.getMinimumSize()
        val (counter, meta) = textVariants().last()
        val width = textWidth(counter, meta) + toolbarGap() + navToolbar.preferredSize.width +
            minActionsWidth() + moreToolbar.preferredSize.width
        return withInsets(width)
    }

    override fun doLayout() {
        val ins = insets
        val left = ins.left
        val right = width - ins.right
        val top = ins.top
        val height = height - ins.top - ins.bottom

        val navWidth = navToolbar.preferredSize.width
        val moreWidth = moreToolbar.preferredSize.width
        val actionsPref = actionsToolbar.preferredSize.width
        val (minCounter, minMeta) = textVariants().last()
        val room = right - left - navWidth - moreWidth - toolbarGap() - textWidth(minCounter, minMeta)
        val actionsWidth = room.coerceIn(minActionsWidth(), maxOf(actionsPref, minActionsWidth()))

        var x = right - moreWidth
        place(moreToolbar, x, moreWidth, top, height)
        x -= actionsWidth
        place(actionsToolbar, x, actionsWidth, top, height)
        x -= navWidth
        place(navToolbar, x, navWidth, top, height)

        val textRight = x - toolbarGap()
        fitText(textRight - left)
        val counterWidth = minOf(counterLabel.preferredSize.width, maxOf(0, textRight - left))
        place(counterLabel, left, counterWidth, top, height)
        if (metaLabel.isVisible) {
            val metaX = left + counterWidth + textGap()
            place(metaLabel, metaX, maxOf(0, textRight - metaX), top, height)
        }
    }

    /** Shows the richest counter/meta pair that fits in [available] pixels. */
    private fun fitText(available: Int) {
        val variants = textVariants()
        val (counter, meta) = variants.firstOrNull { (c, m) -> textWidth(c, m) <= available } ?: variants.last()
        counterLabel.text = counter
        metaLabel.text = meta
        metaLabel.isVisible = meta.isNotEmpty()
    }

    /** Counter/meta pairs ordered from most to least detailed. */
    private fun textVariants(): List<Pair<String, String>> {
        val full = "[$index / $total]"
        val compact = "[$index/$total]"
        val current = note
        val metas = if (current == null) {
            listOf("No note")
        } else {
            val dateTime = RelativeTime.format(current.modifiedAt)
            val dateOnly = RelativeTime.formatDate(current.modifiedAt)
            val marks = listOfNotNull(
                PIN.takeIf { current.pinned },
                STAR.takeIf { current.favorite },
            ).joinToString(" ")
            // Keep the date and time as long as possible; drop the label and marks first.
            listOf(join("Edited $dateTime", marks), join(dateTime, marks), dateTime, dateOnly)
                .distinct()
        }
        return metas.map { full to it } + (full to "") + (compact to "")
    }

    private fun tooltipText(): String {
        val current = note ?: return "No note open"
        return buildList {
            add("Note $index of $total")
            add("Created ${fullDateFormat.format(Date(current.createdAt))}")
            add("Edited ${fullDateFormat.format(Date(current.modifiedAt))}")
            if (current.pinned) add("Pinned")
            if (current.favorite) add("Favorite")
        }.joinToString(" \u00B7 ")
    }

    private fun textWidth(counter: String, meta: String): Int {
        val counterInsets = counterLabel.insets
        var width = counterLabel.getFontMetrics(counterLabel.font).stringWidth(counter) +
            counterInsets.left + counterInsets.right
        if (meta.isNotEmpty()) {
            width += textGap() + metaLabel.getFontMetrics(metaLabel.font).stringWidth(meta)
        }
        return width
    }

    private fun minActionsWidth(): Int =
        minOf(actionsToolbar.minimumSize.width, actionsToolbar.preferredSize.width)

    private fun place(component: JComponent, x: Int, width: Int, top: Int, height: Int) {
        val h = minOf(component.preferredSize.height, height)
        component.setBounds(x, top + (height - h) / 2, width, h)
    }

    private fun withInsets(width: Int): Dimension {
        val ins = insets
        val height = maxOf(
            counterLabel.preferredSize.height,
            navToolbar.preferredSize.height,
            actionsToolbar.preferredSize.height,
            moreToolbar.preferredSize.height,
        )
        return Dimension(width + ins.left + ins.right, height + ins.top + ins.bottom)
    }

    private fun textGap() = JBUI.scale(8)

    private fun toolbarGap() = JBUI.scale(6)

    private companion object {
        const val REFRESH_MS = 60_000
        const val PIN = "\uD83D\uDCCC"
        const val STAR = "\u2605"

        fun join(text: String, marks: String) = if (marks.isEmpty()) text else "$text  $marks"
    }
}
