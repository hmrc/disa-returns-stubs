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

import uk.gov.hmrc.disareturnsstubs.config.AppConfig
import uk.gov.hmrc.disareturnsstubs.models.ReportingWindow
import uk.gov.hmrc.disareturnsstubs.repositories.ReportingWindowOverrideRepository

import java.time.{Instant, LocalDate, ZoneOffset}
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class ReportingWindowService @Inject() (
  repository: ReportingWindowOverrideRepository,
  appConfig: AppConfig
)(implicit ec: ExecutionContext) {

  def window(zReference: String, now: Instant): Future[ReportingWindow] =
    repository.getActive(zReference).map {
      case Some(overrideWindow) =>
        ReportingWindow(
          start = overrideWindow.startDate,
          end = overrideWindow.endDate,
          isOpen = !now.isBefore(overrideWindow.startDate) && !now.isAfter(overrideWindow.endDate)
        )
      case None                 => defaultWindow(now)
    }

  private def defaultWindow(now: Instant): ReportingWindow = {
    val date       = LocalDate.ofInstant(now, ZoneOffset.UTC)
    val dayOfMonth = date.getDayOfMonth
    val startDay   = math.min(appConfig.declarationPeriodStart, date.lengthOfMonth)
    val endDay     = math.min(appConfig.declarationPeriodEnd, date.lengthOfMonth)

    ReportingWindow(
      start = date.withDayOfMonth(startDay).atStartOfDay(ZoneOffset.UTC).toInstant,
      end = date.withDayOfMonth(endDay).atTime(23, 59, 59).atZone(ZoneOffset.UTC).toInstant,
      isOpen = dayOfMonth >= appConfig.declarationPeriodStart && dayOfMonth <= appConfig.declarationPeriodEnd
    )
  }
}
