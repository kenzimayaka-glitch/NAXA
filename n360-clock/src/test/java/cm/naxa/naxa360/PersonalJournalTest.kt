package cm.naxa.naxa360

import org.junit.Assert.*
import org.junit.Test

class PersonalJournalTest{
    private val day=calendarDay("2026-12-25")
    private fun measure(target:Long,actual:Long?)=PersonalValues("Dossiers","unités",target,actual)
    @Test fun missingIsDifferentFromZeroAndAnExactGoal(){
        assertNull(measure(8,null).indicators())
        val zero=checkNotNull(measure(8,0).indicators())
        assertEquals("0 %",zero.percent(false))
        assertEquals(8L,zero.remaining)
        assertFalse(zero.attained)
        val above=checkNotNull(measure(8,9).indicators())
        assertTrue(above.attained)
        assertEquals("112,5 %",above.percent(false))
        assertEquals(1L,above.excess)
        assertEquals("100%",measure(8,8).indicators()?.percent(true))
    }
    @Test fun roundingCannotPublishAFalseZeroOrAnUnreachedGoal(){
        assertEquals("< 0.01%",measure(999999999999L,1).indicators()?.percent(true))
        assertEquals("< 100 %",measure(100000,99999).indicators()?.percent(false))
        assertEquals("> 100 %",measure(100000,100001).indicators()?.percent(false))
        assertEquals("99999999999900%",measure(1,999999999999L).indicators()?.percent(true))
        assertEquals("66,67 %",measure(3,2).indicators()?.percent(false))
    }
    @Test fun datedRevisionNeedsReasonAndADistinctValue(){
        val initial=PersonalEdit("Appels","unités","4","")
        val prior=initial.values(day,day,null)
        assertTrue(runCatching{initial.copy(actual="3").values(day,day,prior)}.isFailure)
        val edit=initial.copy(actual="3",target="6",reason="Recomptage")
        assertEquals(3L,edit.values(day,day,prior).actual)
        assertTrue(runCatching{edit.values(day.plusDays(1),day,prior)}.isFailure)
        assertTrue(runCatching{initial.copy(reason="Même saisie").values(day,day,prior)}.isFailure)
        assertTrue(runCatching{calendarDay("2026-02-29")}.isFailure)
        for(bad in listOf("","-5","0","01","1,5","1000000000000")){
            assertTrue(runCatching{initial.copy(target=bad).values(day,day,null)}.isFailure)
        }
    }
}
