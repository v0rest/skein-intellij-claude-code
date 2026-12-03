package io.github.v0rest.skein.ui

import com.intellij.openapi.util.text.StringUtil
import io.github.v0rest.skein.threads.ContextUse
import io.github.v0rest.skein.threads.RenameGate
import io.github.v0rest.skein.threads.SkeinThread
import io.github.v0rest.skein.threads.ThreadState

/** Text decisions of thread rows and History rows that need no Swing. */
object RowText {
    /** A thread that waits for the user, or finished a turn the user has not looked at, is shown in bold. */
    fun bold(state: ThreadState): Boolean = state is ThreadState.NeedsYou || state is ThreadState.YourTurn

    /**
     * One thing on each line: the name when the row cuts it ([cutName]), the state words with when claude last answered
     * and the state's hint, if it has one ([StatusText.tooltipHint]), what holds back a rename waiting for Claude Code
     * ([renameWait], [RowText.renameWait]), the model and the context in use ([context]), then a worktree's [lines]
     * ([WorktreeBadge.tooltip]). No preview and no path: the row shows what fits of the one and names
     * the folder or the worktree of the other. Always HTML with every line escaped: names come from Claude Code, git and
     * the user, and a tooltip that starts with `<html>` is read as HTML, remote images included, so none of them can
     * ever be markup. A worktree line that wrapped gives the tooltip a width ([WorktreeBadge.html]), [widthPx] or the
     * scaled default.
     */
    fun tooltip(
        thread: SkeinThread,
        cutName: String? = null,
        context: ContextUse? = null,
        now: Long = 0,
        lines: List<String> = emptyList(),
        widthPx: Int? = null,
        renameWait: RenameGate.Hold? = null,
    ): String {
        val state = listOfNotNull(StatusText.tooltipLine(thread.state), context?.let { answered(it, now) }).joinToString(" · ")
        val hint = StatusText.tooltipHint(thread.state)?.let { WorktreeBadge.wrap(it, indent = 0) }.orEmpty()
        return WorktreeBadge.html(listOfNotNull(cutName, state) + hint + listOfNotNull(renameWait?.let(::renameWait), context?.tooltipBase) + lines, widthPx)
    }

    /** What holds back a rename waiting for Claude Code, and so what lets it go, in a line that fits the tooltip unwrapped. */
    fun renameWait(hold: RenameGate.Hold): String = when (hold) {
        RenameGate.Hold.NOT_RUNNING -> "Rename in Claude Code waits until the tab runs this session"
        RenameGate.Hold.VIM_MODE -> "Rename in Claude Code waits while vim mode is on"
        RenameGate.Hold.INPUT -> "Rename in Claude Code waits for your next message in the tab"
        RenameGate.Hold.BUSY -> "Rename in Claude Code waits until claude is idle"
        RenameGate.Hold.LAST_LOOK -> "Rename in Claude Code waits for the checks before typing"
    }

    /**
     * A row tooltip: [parts] joined by " - ", then each of [lines] on a line of its own, as HTML with every part and
     * line escaped, so none of them can ever be markup.
     */
    fun escapedTooltip(parts: List<String>, lines: List<String> = emptyList()): String =
        "<html>" + StringUtil.escapeXmlEntities(parts.joinToString(" - ")) + lines.joinToString("") { "<br>" + StringUtil.escapeXmlEntities(it) }

    /** The row's second line: the [worktree] mark when there is one, then the [preview], or the state words without one. */
    fun secondLine(state: ThreadState, worktree: String?, preview: String?): String =
        listOfNotNull(worktree, preview ?: StatusText.line(state)).joinToString(" · ")

    /** When claude last answered, as "2 min ago" or "just now"; null when the transcript did not say. */
    fun answered(use: ContextUse, now: Long): String? =
        use.at?.let { StatusText.age(it, now).let { age -> if (age == "now") "just now" else "$age ago" } }
}
