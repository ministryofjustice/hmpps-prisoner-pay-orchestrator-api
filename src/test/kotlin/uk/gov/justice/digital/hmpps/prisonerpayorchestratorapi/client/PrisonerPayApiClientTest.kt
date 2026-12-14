package uk.gov.justice.digital.hmpps.prisonerpayorchestratorapi.client

import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.mockito.Spy
import org.springframework.web.reactive.function.client.WebClient
import uk.gov.justice.digital.hmpps.prisonerpayorchestratorapi.helper.PENTONVILLE
import uk.gov.justice.digital.hmpps.prisonerpayorchestratorapi.helper.UUID1
import uk.gov.justice.digital.hmpps.prisonerpayorchestratorapi.helper.UUID2
import uk.gov.justice.digital.hmpps.prisonerpayorchestratorapi.helper.clock
import uk.gov.justice.digital.hmpps.prisonerpayorchestratorapi.helper.payRate
import uk.gov.justice.digital.hmpps.prisonerpayorchestratorapi.helper.payStatusPeriod
import uk.gov.justice.digital.hmpps.prisonerpayorchestratorapi.helper.today
import uk.gov.justice.digital.hmpps.prisonerpayorchestratorapi.integration.wiremock.PrisonerPayAPIMockServer
import java.time.LocalDate
import java.time.LocalDateTime

class PrisonerPayApiClientTest {
  @Spy
  private val server = PrisonerPayAPIMockServer().also { it.start() }
  private val client = PrisonerPayApiClient(WebClient.create("http://localhost:${server.port()}"))

  @AfterEach
  fun after() {
    server.stop()
  }

  @Test
  fun `should retrieve a pay status period`() = runTest {
    val latestStartDate = today()

    val payStatusPeriod = payStatusPeriod(
      prisonerNumber = "A1111AA",
      startDate = today().minusDays(12),
      endDate = today().plusDays(1),
      createdBy = "BLOGGSJ",
      createdDateTime = LocalDateTime.now(),
    )

    server.stubGetById(UUID1, payStatusPeriod)

    val result = client.getById(UUID1)

    assertThat(result).isEqualTo(payStatusPeriod)
  }

  @Test
  fun `should retrieve pay status periods`() = runTest {
    val latestStartDate = today()

    val payStatusPeriods = listOf(
      payStatusPeriod(
        prisonerNumber = "A1111AA",
        startDate = today().minusDays(12),
        endDate = today().plusDays(1),
        createdBy = "BLOGGSJ",
        createdDateTime = LocalDateTime.now(),
      ),
      payStatusPeriod(
        prisonerNumber = "B2222BB",
        startDate = today().minusDays(6),
        createdBy = "SMITHJ",
        createdDateTime = LocalDateTime.now().minusHours(2),
      ),
    )

    server.stubSearch(
      latestStartDate = latestStartDate,
      activeOnly = false,
      response = payStatusPeriods,
    )

    val result = client.search(PENTONVILLE, latestStartDate, false)

    assertThat(result).isEqualTo(payStatusPeriods)
  }

  @Test
  fun `should retrieve pay status periods filtered by type`() = runTest {
    val latestStartDate = today()

    val payStatusPeriods = listOf(
      payStatusPeriod(prisonerNumber = "A1111AA", type = PayStatusType.SHORT_TERM_SICK),
    )

    server.stubSearch(
      latestStartDate = latestStartDate,
      activeOnly = true,
      type = PayStatusType.SHORT_TERM_SICK,
      response = payStatusPeriods,
    )

    val result = client.search(PENTONVILLE, latestStartDate, true, PayStatusType.SHORT_TERM_SICK)

    assertThat(result).isEqualTo(payStatusPeriods)
  }

  @Test
  fun `should retrieve retired pay status periods`() = runTest {
    val latestStartDate = today()

    val payStatusPeriods = listOf(
      payStatusPeriod(prisonerNumber = "A1111AA", type = PayStatusType.RETIRED),
    )

    server.stubSearch(
      latestStartDate = latestStartDate,
      activeOnly = true,
      type = PayStatusType.RETIRED,
      response = payStatusPeriods,
    )

    val result = client.search(PENTONVILLE, latestStartDate, true, PayStatusType.RETIRED)

    assertThat(result).isEqualTo(payStatusPeriods)
  }

  @Test
  fun `should retrieve pay rates`() = runTest {
    val today: LocalDate = LocalDate.now(clock)
    val payRates = listOf(
      payRate(
        startDate = today.minusDays(10),
      ),
      payRate(
        id = UUID2,
        startDate = today.plusDays(10),
      ),
    )

    server.stubGetPrisonPayRates(PENTONVILLE, payRates)

    val result = client.getPayRates(PENTONVILLE)

    assertThat(result).isEqualTo(payRates)
  }
}
