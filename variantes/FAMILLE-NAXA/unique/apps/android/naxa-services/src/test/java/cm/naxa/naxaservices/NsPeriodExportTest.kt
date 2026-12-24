package cm.naxa.naxaservices
import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.*
class NsPeriodExportTest {
 @Test fun preservesRangeUnitsAndMissingValues(){
  val day=LocalDate.parse("2026-12-01")
  val csv=nsBriefingCsv(day,day.plusDays(6),listOf("Rendez-vous" to 0L, "Montant" to null, "=test" to 9L))
  assertTrue(csv.contains("2026-12-01;2026-12-07;\"Rendez-vous\";0\r\n"))
  assertTrue(csv.contains("\"Montant\";\r\n"))
  assertTrue(csv.contains("\"'=test\";9"))
  assertFalse(csv.contains("null"))
 }

 private val end=LocalDate.parse("2026-12-02")
 private fun day(d:String,scope:String)=org.json.JSONObject("""{"day":"$d","scope":"$scope","coverage":"partial_confirmed_server_facts","generated_at":"2026-12-03T10:00:00Z","appointments":{"scheduled_count":3,"completed_count":1},"personal_clock_events":null,"finance":null}""")
 @Test fun personalCsvHasNoFinancialColumns(){
  val rows=listOf(day("2026-12-01","personal"),day("2026-12-02","personal"))
  assertEquals("date,appointments,completed,personal_clock_events\r\n2026-12-01,3,1,\r\n2026-12-02,3,1,\r\n",nsDailyPeriodCsv(rows,end))
  assertTrue(runCatching{nsDailyPeriodCsv(rows.reversed(),end)}.isFailure)
  assertTrue(runCatching{nsDailyPeriodCsv(rows.take(1)+day(end.toString(),"site"),end)}.isFailure)
 }
 @Test fun financialDataRequiresSiteAndPreservesMissingValues(){
  val row=day(end.toString(),"site")
  assertTrue(nsDailyPeriodCsv(listOf(row),end).endsWith("3,1,,,,\r\n"))
  row.put("finance",org.json.JSONObject("""{"revenue_xaf":5000,"confirmed_sales_count":2,"uncosted_sales_count":0}"""))
  assertTrue(nsDailyPeriodCsv(listOf(row),end).endsWith("3,1,,5000,2,0\r\n"))
  row.put("scope","personal")
  assertTrue(runCatching{nsDailyPeriodCsv(listOf(row),end)}.isFailure)
 }
}
