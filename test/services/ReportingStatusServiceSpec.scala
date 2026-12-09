/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package services

import org.mockito.Mockito.when
import uk.gov.hmrc.disareturnsstubs.models.{ReportingPeriod, ReportingStatus, ReportingWindow}
import uk.gov.hmrc.disareturnsstubs.repositories.ObligationStatusRepository
import uk.gov.hmrc.disareturnsstubs.services.{ReportingStatusService, ReportingWindowService}
import utils.BaseUnitSpec

import java.time.{Clock, Instant, ZoneOffset}
import scala.concurrent.Future

class ReportingStatusServiceSpec extends BaseUnitSpec {

  private val now         = Instant.parse("2026-08-10T12:00:00Z")
  private val windowStart = Instant.parse("2026-08-06T00:00:00Z")
  private val windowEnd   = Instant.parse("2026-08-19T23:59:59Z")

  private trait Setup {
    val windowService: ReportingWindowService            = mock[ReportingWindowService]
    val obligationRepository: ObligationStatusRepository = mock[ObligationStatusRepository]
    val service                                          =
      new ReportingStatusService(windowService, obligationRepository, Clock.fixed(now, ZoneOffset.UTC))

    when(windowService.window("Z1234", now))
      .thenReturn(Future.successful(ReportingWindow(windowStart, windowEnd, isOpen = true)))
  }

  "get" should {
    "combine the reporting window, previous-month reporting period and obligation status" in new Setup {
      when(obligationRepository.getObligationStatus("Z1234")).thenReturn(Future.successful(Some(true)))

      service.get("Z1234").futureValue shouldBe ReportingStatus(
        reportingWindowOpen = true,
        reportingWindowStart = windowStart,
        reportingWindowEnd = windowEnd,
        resolvedAt = now,
        taxYear = "2026-27",
        month = 7,
        obligationClosed = true,
        monthlyReturnDeclared = false
      )
    }

    "treat a Z-reference with no stored obligation status as having an open obligation" in new Setup {
      when(obligationRepository.getObligationStatus("Z1234")).thenReturn(Future.successful(None))

      service.get("Z1234").futureValue.obligationClosed shouldBe false
    }
  }

  "ReportingPeriod.previousMonthOf" should {
    "use the previous month in the same tax year" in {
      ReportingPeriod.previousMonthOf(Instant.parse("2026-08-10T00:00:00Z")) shouldBe ReportingPeriod("2026-27", 7)
    }

    "use the previous tax year for a reporting period from January to March" in {
      ReportingPeriod.previousMonthOf(Instant.parse("2026-04-10T00:00:00Z")) shouldBe ReportingPeriod("2025-26", 3)
    }

    "cross the calendar year in January" in {
      ReportingPeriod.previousMonthOf(Instant.parse("2027-01-10T00:00:00Z")) shouldBe ReportingPeriod("2026-27", 12)
    }
  }
}
