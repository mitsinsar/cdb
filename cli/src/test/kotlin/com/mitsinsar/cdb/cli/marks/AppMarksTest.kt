package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppMarksTest {
    private val app = samplePortFile(pid = 4812, name = "SampleAppKt")
    private var loads = 0

    private fun marksLoading(stored: StoredMarks): AppMarks = AppMarks(app, { stored.also { loads++ } }, CLI_FLAG_NAMES)

    @Test
    fun `resolves a number to its marked element`() {
        val marks = marksLoading(StoredMarks.Found(sampleMarkSet()))

        val resolution = marks.resolve(TargetDraft.Numbered(1))

        val element = sampleMarkSet().marks.first().element
        assertEquals(TargetResolution.Resolved(TapTarget.ByMark(1, element)), resolution)
    }

    @Test
    fun `passes a given target through without loading`() {
        val target = TapTarget.ByText("Save", TextMatch.EXACT, index = null)

        val resolution = marksLoading(StoredMarks.None).resolve(TargetDraft.Given(target))

        assertEquals(TargetResolution.Resolved(target), resolution)
        assertEquals(0, loads)
    }

    @Test
    fun `refuses when the app has no numbers`() {
        val resolution = marksLoading(StoredMarks.None).resolve(TargetDraft.Numbered(1))

        val expected =
            "There are no numbered elements for SampleAppKt (pid 4812) yet. " +
                "Take a numbered screenshot first: cdb screenshot --marks"
        assertEquals(TargetResolution.Refused(CommandFailure(ExitCode.BAD_USAGE, expected)), resolution)
    }

    @Test
    fun `refuses a number that is not in the set`() {
        val resolution = marksLoading(StoredMarks.Found(sampleMarkSet())).resolve(TargetDraft.Numbered(99))

        val expected =
            "There is no element 99 in the last numbered screenshot of SampleAppKt (pid 4812); it has 1 to 2."
        assertEquals(TargetResolution.Refused(CommandFailure(ExitCode.BAD_USAGE, expected)), resolution)
    }

    @Test
    fun `refuses when the numbers cannot be read`() {
        val unreadable = StoredMarks.Unreadable("/home/marks/4812.json", "it is not valid JSON")

        val resolution = marksLoading(unreadable).resolve(TargetDraft.Numbered(1))

        val expected =
            "Could not read the numbered elements of SampleAppKt (pid 4812) from /home/marks/4812.json: " +
                "it is not valid JSON. Take a new numbered screenshot."
        assertEquals(TargetResolution.Refused(CommandFailure(ExitCode.BAD_USAGE, expected)), resolution)
    }

    @Test
    fun `loads the numbers once`() {
        val marks = marksLoading(StoredMarks.Found(sampleMarkSet()))

        marks.resolve(TargetDraft.Numbered(1))
        marks.resolve(TargetDraft.Numbered(2))

        assertEquals(1, loads)
    }
}
