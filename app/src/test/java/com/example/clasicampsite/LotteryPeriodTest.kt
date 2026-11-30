/**
 * Purpose: Unit tests for a campsite lottery's registration period: the first day to join
 * (US 02.04.03) and the last day to join (US 02.05.01).
 * Outstanding issues: None known.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: "Add an in-app QR scanner and a lottery start date, and write
 *   tests for reviews, messaging and logs" (AI_Usage.md Claude #25)
 */
package com.example.clasicampsite

import com.example.clasicampsite.model.Campsite
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Tests Campsite.isLotteryOpen. */
class LotteryPeriodTest {

    /** first day of the test registration period */
    private val opens = LocalDate.of(2027, 4, 1)
    /** last day of the test registration period */
    private val closes = LocalDate.of(2027, 4, 30)

    /**
     * Makes a campsite with the given registration period.
     *
     * @param lotteryOpens the first day to join, or null for none
     * @param lotteryDeadline the last day to join, or null for none
     * @return the campsite
     */
    private fun campsite(lotteryOpens: LocalDate? = null, lotteryDeadline: LocalDate? = null) =
        Campsite(id = "period-test", lotteryOpens = lotteryOpens, lotteryDeadline = lotteryDeadline)

    /** US 02.04.03: a lottery with no dates set is always open */
    @Test
    fun noDatesMeansAlwaysOpen() {
        assertTrue(campsite().isLotteryOpen(LocalDate.of(2027, 1, 1)))
    }

    /** US 02.04.03: nobody can join before the first day to join */
    @Test
    fun closedBeforeTheFirstDay() {
        assertFalse(campsite(lotteryOpens = opens).isLotteryOpen(opens.minusDays(1)))
    }

    /** US 02.04.03: people can join on the first day to join */
    @Test
    fun openOnTheFirstDay() {
        assertTrue(campsite(lotteryOpens = opens).isLotteryOpen(opens))
    }

    /** US 02.04.03, US 02.05.01: people can join on the last day to join */
    @Test
    fun openOnTheLastDay() {
        assertTrue(campsite(lotteryOpens = opens, lotteryDeadline = closes).isLotteryOpen(closes))
    }

    /** US 02.05.01: nobody can join after the last day to join */
    @Test
    fun closedAfterTheLastDay() {
        assertFalse(campsite(lotteryOpens = opens, lotteryDeadline = closes).isLotteryOpen(closes.plusDays(1)))
    }

    /** US 02.04.03: a day inside the registration period is open */
    @Test
    fun openInsideThePeriod() {
        assertTrue(campsite(lotteryOpens = opens, lotteryDeadline = closes).isLotteryOpen(LocalDate.of(2027, 4, 15)))
    }

    /** US 02.05.01: the automatic draw is due the day after the last day to join */
    @Test
    fun drawIsDueAfterTheLastDay() {
        assertTrue(campsite(lotteryDeadline = closes).isDrawDue(closes.plusDays(1)))
        assertFalse(campsite(lotteryDeadline = closes).isDrawDue(closes))
    }

    /** US 02.05.01: a lottery with no last day, or one already drawn, is never drawn automatically */
    @Test
    fun drawIsNotDueWithoutDeadlineOrIfAlreadyDrawn() {
        assertFalse(campsite().isDrawDue(closes.plusDays(30)))
        val drawn = campsite(lotteryDeadline = closes).copy(lotteryResolved = true)
        assertFalse(drawn.isDrawDue(closes.plusDays(1)))
    }
}
