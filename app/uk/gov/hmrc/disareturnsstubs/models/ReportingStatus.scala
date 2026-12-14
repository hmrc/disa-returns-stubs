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

package uk.gov.hmrc.disareturnsstubs.models

import play.api.libs.json.{Json, OWrites}

import java.time.{Instant, LocalDate, YearMonth, ZoneOffset}

final case class ReportingWindow(start: Instant, end: Instant, isOpen: Boolean)

final case class ReportingPeriod(taxYear: String, month: Int)

object ReportingPeriod {

  def previousMonthOf(instant: Instant): ReportingPeriod = {
    val period    = YearMonth.from(LocalDate.ofInstant(instant, ZoneOffset.UTC)).minusMonths(1)
    val startYear = if (period.getMonthValue >= 4) period.getYear else period.getYear - 1
    ReportingPeriod(f"$startYear%04d-${(startYear + 1) % 100}%02d", period.getMonthValue)
  }
}

final case class ReportingStatus(
  reportingWindowOpen: Boolean,
  reportingWindowStart: Instant,
  reportingWindowEnd: Instant,
  resolvedAt: Instant,
  taxYear: String,
  month: Int,
  obligationClosed: Boolean,
  monthlyReturnDeclared: Boolean
)

object ReportingStatus {
  implicit val writes: OWrites[ReportingStatus] = Json.writes[ReportingStatus]
}
