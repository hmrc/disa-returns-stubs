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

package controller

import org.mockito.ArgumentMatchers.eq as eqTo
import org.mockito.Mockito.*
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.disareturnsstubs.controllers.DisaReturnsSubmissionController
import uk.gov.hmrc.disareturnsstubs.models.{RegexZReferenceValidator, ReportingStatus}
import uk.gov.hmrc.disareturnsstubs.services.ReportingStatusService
import utils.BaseUnitSpec

import java.time.Instant
import scala.concurrent.Future

class DisaReturnsSubmissionControllerSpec extends BaseUnitSpec {

  private trait Setup {
    val statusService: ReportingStatusService = mock[ReportingStatusService]
    val controller                            =
      new DisaReturnsSubmissionController(
        stubControllerComponents(),
        statusService,
        stubAuthFilter,
        new RegexZReferenceValidator
      )
  }

  "getMonthlyReturnReportingStatus" should {
    val reportingStatus = ReportingStatus(
      reportingWindowOpen = true,
      reportingWindowStart = Instant.parse("2026-08-06T00:00:00Z"),
      reportingWindowEnd = Instant.parse("2026-08-19T23:59:59Z"),
      resolvedAt = Instant.parse("2026-08-10T12:00:00Z"),
      taxYear = "2026-27",
      month = 7,
      obligationClosed = false,
      monthlyReturnDeclared = false
    )

    "return the reporting status for the normalized Z-reference" in new Setup {
      when(statusService.get(eqTo("Z123456"))).thenReturn(Future.successful(reportingStatus))

      val result = controller.getMonthlyReturnReportingStatus(" z123456 ")(FakeRequest())

      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.obj(
        "reportingWindowOpen"   -> true,
        "reportingWindowStart"  -> "2026-08-06T00:00:00Z",
        "reportingWindowEnd"    -> "2026-08-19T23:59:59Z",
        "resolvedAt"            -> "2026-08-10T12:00:00Z",
        "taxYear"               -> "2026-27",
        "month"                 -> 7,
        "obligationClosed"      -> false,
        "monthlyReturnDeclared" -> false
      )
      verify(statusService).get("Z123456")
    }

    "return BadRequest for an invalid Z-reference" in new Setup {
      Seq("Z12345", "Z1234567", "Z12345678").foreach { reference =>
        val result = controller.getMonthlyReturnReportingStatus(reference)(FakeRequest())
        status(result)                               shouldBe BAD_REQUEST
        (contentAsJson(result) \ "error").as[String] shouldBe "Invalid zReference"
      }
      verify(statusService, never()).get(org.mockito.ArgumentMatchers.any())
    }
  }
}
