package com.lydicrest.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class XlsxExportTest {
    @Test fun columnNamesCrossTheZBoundary() {
        assertEquals("A", excelColumn(1))
        assertEquals("Z", excelColumn(26))
        assertEquals("AA", excelColumn(27))
        assertEquals("AZ", excelColumn(52))
        assertEquals("BA", excelColumn(53))
    }

    @Test fun textIsEscapedForWorksheetXml() {
        assertEquals("A&amp;B &lt;C&gt; &quot;x&quot;", xmlEscape("A&B <C> \"x\""))
    }
}
