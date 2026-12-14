package com.kreativekoala.elevatecareers

import org.junit.Assert.assertEquals
import org.junit.Test

class JobShareTextTest {
    private fun job(title: String = "Android Engineer", company: String = "Acme", url: String = "https://example.com/apply?id=1") =
        Job(id = "1", title = title, companyName = company, applyUrl = url)

    @Test fun includesTitleCompanyAndUrl() {
        assertEquals("Android Engineer at Acme\nhttps://example.com/apply?id=1", job().shareText())
    }

    @Test fun leavesOutBlankApplyUrl() {
        assertEquals("Android Engineer at Acme", job(url = "").shareText())
        assertEquals("Android Engineer at Acme", job(url = "   ").shareText())
    }

    @Test fun usesLocalizedTemplateWithReorderedArgs() {
        assertEquals("AcmeのAndroid Engineer\nhttps://x.io", job(url = " https://x.io ").shareText("%2\$sの%1\$s"))
    }

    @Test fun keepsPercentSignsInTitleLiteral() {
        assertEquals("100% remote dev at Acme", job(title = "100% remote dev", url = "").shareText())
    }
}
