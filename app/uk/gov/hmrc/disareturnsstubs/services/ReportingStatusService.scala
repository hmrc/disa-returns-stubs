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

package uk.gov.hmrc.disareturnsstubs.services

import uk.gov.hmrc.disareturnsstubs.models.{ReportingPeriod, ReportingStatus}
import uk.gov.hmrc.disareturnsstubs.repositories.ObligationStatusRepository

import java.time.{Clock, Instant}
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class ReportingStatusService @Inject() (
  reportingWindowService: ReportingWindowService,
  obligationStatusRepository: ObligationStatusRepository,
  clock: Clock
)(implicit ec: ExecutionContext) {

  def get(zReference: String): Future[ReportingStatus] = {
    val now    = Instant.now(clock)
    val period = ReportingPeriod.previousMonthOf(now)

    for {
      window           <- reportingWindowService.window(zReference, now)
      obligationClosed <- obligationStatusRepository.getObligationStatus(zReference).map(_.getOrElse(false))
    } yield ReportingStatus(
      reportingWindowOpen = window.isOpen,
      reportingWindowStart = window.start,
      reportingWindowEnd = window.end,
      resolvedAt = now,
      taxYear = period.taxYear,
      month = period.month,
      obligationClosed = obligationClosed,
      monthlyReturnDeclared = false
    )
  }
}
