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

import play.api.http.HeaderNames.CONTENT_TYPE
import play.api.http.MimeTypes.JSON
import play.api.libs.json.Json
import play.api.test.Helpers.*
import play.api.test.*
import uk.gov.hmrc.disareturnsstubs.BaseISpec

class EtmpSetupControllerISpec extends BaseISpec {

  "setMonthlyReturnReportingWindowState" should {
    "return 204 NoContent when valid boolean is provided" in {
      val request = FakeRequest(POST, "/etmp/reporting-window-state")
        .withHeaders(CONTENT_TYPE -> JSON)
        .withJsonBody(Json.obj("reportingWindowOpen" -> true))

      val result = route(app, request).get

      status(result) mustBe NO_CONTENT
    }

    "return 400 BadRequest when request body is missing or invalid" in {
      val invalidRequest = FakeRequest(POST, "/etmp/reporting-window-state")
        .withHeaders(CONTENT_TYPE -> JSON)
        .withJsonBody(Json.obj("invalidField" -> "oops"))

      val result = route(app, invalidRequest).get

      status(result) mustBe BAD_REQUEST
      (contentAsJson(result) \ "error").as[String] must include("reportingWindowOpen")
    }
  }

}
