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

import play.api.http.HeaderNames.AUTHORIZATION
import play.api.libs.json.{JsValue, Json}
import play.api.test.Helpers.*
import play.api.test.*
import uk.gov.hmrc.disareturnsstubs.BaseISpec

class NpsHipControllerISpec extends BaseISpec {

  val submitMonthlyReturnEndpoint      = s"/disa/$validZReference/obligations/monthly"
  val declareMonthlyReturnEndpoint     = s"/disa/$validZReference/obligations/monthly/declarations"
  val declareMonthlyReturnErrorEndpoint = "/disa/Z1500/obligations/monthly/declarations"

  val validPayload: JsValue = Json.parse(
    """[
      |  {
      |    "accountNumber": "12345678",
      |    "nino": "AB123456C",
      |    "firstName": "John",
      |    "middleName": "Michael",
      |    "lastName": "Smith",
      |    "dateOfBirth": "1980-01-01",
      |    "isaType": "LIFETIME_CASH",
      |    "reportingATransfer": true,
      |    "dateOfLastSubscription": "2025-05-01",
      |    "totalCurrentYearSubscriptionsToDate": 5000,
      |    "marketValueOfAccount": 10000,
      |    "dateOfFirstSubscription": "2025-04-06",
      |    "lisaQualifyingAddition": 1000,
      |    "lisaBonusClaim": 1000
      |  },
      |  {
      |    "accountNumber": "12345678",
      |    "nino": "AB123456C",
      |    "firstName": "John",
      |    "middleName": "Michael",
      |    "lastName": "Smith",
      |    "dateOfBirth": "1980-01-01",
      |    "isaType": "LIFETIME_CASH",
      |    "reportingATransfer": true,
      |    "dateOfLastSubscription": "2025-05-01",
      |    "totalCurrentYearSubscriptionsToDate": 5000,
      |    "marketValueOfAccount": 10000,
      |    "accountNumberOfTransferringAccount": "87654321",
      |    "amountTransferred": 5000,
      |    "dateOfFirstSubscription": "2025-04-06",
      |    "lisaQualifyingAddition": 1000,
      |    "lisaBonusClaim": 1000
      |  }
      |]""".stripMargin)

  "POST /disa/:zReference/obligations/monthly" should {

    "return 204 NoContent for any non-error ISA ref" in {
      val request = FakeRequest(POST, submitMonthlyReturnEndpoint)
        .withHeaders(AUTHORIZATION -> "Bearer token")
        .withJsonBody(validPayload)

      val result = route(app, request).get
      status(result) mustBe NO_CONTENT
    }

    "return 400 BadRequest for isaRef Z1400" in {
      val request = FakeRequest(POST, MonthlySubmit400Url)
        .withHeaders(AUTHORIZATION -> "Bearer token")
        .withJsonBody(validPayload)

      val result = route(app, request).get
      status(result) mustBe BAD_REQUEST
      (contentAsJson(result) \ "code").asOpt[String] mustBe Some("BAD_REQUEST")
    }

    "return 503 ServiceUnavailable for isaRef Z1503" in {
      val request = FakeRequest(POST, MonthlySubmit500Url)
        .withHeaders(AUTHORIZATION -> "Bearer token")
        .withJsonBody(validPayload)

      val result = route(app, request).get
      status(result) mustBe SERVICE_UNAVAILABLE
      (contentAsJson(result) \ "code").asOpt[String] mustBe Some("SERVICE_UNAVAILABLE")
    }

    "return 403 Forbidden when Authorization header is missing" in {
      val request = FakeRequest(POST, submitMonthlyReturnEndpoint)
        .withJsonBody(validPayload)

      val result = route(app, request).get
      status(result) mustBe FORBIDDEN
      (contentAsJson(result) \ "message").asOpt[String] mustBe Some("Missing required bearer token")
    }

    "return 413 Payload Too Large when request exceeds 10MB" in {
      val oversizedBody = "a" * (10 * 1024 * 1024 + 1)

      val request =
        FakeRequest(POST, submitMonthlyReturnEndpoint)
          .withHeaders(AUTHORIZATION -> "Bearer token")
          .withBody(oversizedBody)

      val result = route(app, request).get

      status(result) mustBe REQUEST_ENTITY_TOO_LARGE
    }
  }

  "POST /disa/:zReference/obligations/monthly/declarations" should {

    "return 204 NoContent for any non-error ISA ref" in {
      val request = FakeRequest(POST, declareMonthlyReturnEndpoint)
      val result = route(app, request).get
      status(result) mustBe NO_CONTENT
    }

    "return 500 InternalServerError for ISA ref Z1500" in {
      val request = FakeRequest(POST, declareMonthlyReturnErrorEndpoint)

      val result = route(app, request).get
      status(result) mustBe INTERNAL_SERVER_ERROR
      (contentAsJson(result) \ "code").asOpt[String] mustBe Some("INTERNAL_SERVER_ERROR")
      (contentAsJson(result) \ "message").asOpt[String] mustBe Some("Internal issue, try again later")
    }
  }
}
