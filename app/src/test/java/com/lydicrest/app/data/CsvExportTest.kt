package com.lydicrest.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvExportTest {
    @Test fun commasQuotesAndNewlinesStayInsideCells() {
        assertEquals("\"a,b\",\"He said \"\"go\"\"\",\"one\ntwo\",\"\"", csvLine(listOf("a,b", "He said \"go\"", "one\ntwo", null)))
    }
}
