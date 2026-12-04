/*
 * Copyright 2025 HM Revenue & Customs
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

import jakarta.inject.Singleton
import play.api.Logging
import play.api.libs.json.Json
import play.api.mvc.*
import uk.gov.hmrc.disareturnsstubs.controllers.action.AuthorizationFilter
import uk.gov.hmrc.disareturnsstubs.mappers.ErrorMapper._
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import javax.inject.Inject
import scala.concurrent.Future

@Singleton
class NpsHipController @Inject() (
  cc: ControllerComponents,
  authorizationFilter: AuthorizationFilter
) extends BackendController(cc)
    with Logging {

  def submitMonthlyReturn(zReference: String): Action[RawBuffer] =
    (Action(parse.raw) andThen authorizationFilter).async { _ =>
      zReference match {
        case "Z1400" => Future.successful(BadRequest(Json.toJson(badRequestError)))
        case "Z1503" => Future.successful(ServiceUnavailable(Json.toJson(serviceUnavailableError)))
        case _       =>
          logger.info(
            s"[NpsHipController][submitMonthlyReturn] Successfully submitted data for IM ref: [$zReference]"
          )
          Future.successful(NoContent)
      }
    }

  def declareMonthlyReturn(zReference: String): Action[AnyContent] = Action {
    zReference match {
      case "Z1500" => InternalServerError(Json.toJson(internalServerErr("Internal issue, try again later")))
      case _       =>
        logger.info(
          s"[NpsHipController][declareMonthlyReturn] Successfully submitted declaration for IM ref: [$zReference]"
        )
        NoContent
    }
  }
}
