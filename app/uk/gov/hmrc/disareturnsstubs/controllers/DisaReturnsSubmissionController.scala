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

package uk.gov.hmrc.disareturnsstubs.controllers

import jakarta.inject.{Inject, Singleton}
import play.api.libs.json.Json
import play.api.mvc.*
import uk.gov.hmrc.disareturnsstubs.controllers.action.AuthorizationFilter
import uk.gov.hmrc.disareturnsstubs.models.ZReferenceValidator
import uk.gov.hmrc.disareturnsstubs.services.ReportingStatusService
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import java.util.UUID
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class DisaReturnsSubmissionController @Inject() (
  cc: ControllerComponents,
  reportingStatusService: ReportingStatusService,
  authorizationFilter: AuthorizationFilter,
  zReferenceValidator: ZReferenceValidator
)(implicit ec: ExecutionContext)
    extends BackendController(cc) {

  def createMonthlyReturn(
    zReference: String,
    taxYear: String,
    month: String
  ): Action[AnyContent] = Action {
    Created(Json.obj("submissionId" -> UUID.randomUUID().toString))
  }

  def storeMonthlyReturnSubmission(
    zReference: String,
    taxYear: String,
    month: String,
    submissionId: String
  ): Action[AnyContent] = Action(Ok)

  def declareMonthlyReturn(
    zReference: String,
    taxYear: String,
    month: String
  ): Action[AnyContent] = Action(Ok)

  def getMonthlyReturnReportingStatus(zReference: String): Action[AnyContent] =
    (Action andThen authorizationFilter).async { _ =>
      zReferenceValidator.normalise(zReference) match {
        case Some(normalisedZReference) =>
          reportingStatusService.get(normalisedZReference).map(reportingStatus => Ok(Json.toJson(reportingStatus)))
        case None                       => Future.successful(BadRequest(Json.obj("error" -> "Invalid zReference")))
      }
    }
}
