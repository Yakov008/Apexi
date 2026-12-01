package io.github.yakov008.apexi.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ScreeningTest {
    @Test fun strongerLimitWins() {
        assertEquals(ScreeningResult.ADULT_ONLY, screen(false,true,true,true,true))
        assertEquals(ScreeningResult.STOP, screen(true,true,true,false,true))
        assertEquals(ScreeningResult.STOP, screen(true,false,false,true,false))
        assertEquals(ScreeningResult.CONSULT, screen(true,false,true,false,true))
        assertEquals(ScreeningResult.CAUTION, screen(true,false,false,false,true))
        assertEquals(ScreeningResult.STANDARD, screen(true,false,false,false,false))
    }
}
