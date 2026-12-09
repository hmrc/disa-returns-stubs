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

import play.api.http.HeaderNames.{AUTHORIZATION, CONTENT_TYPE}
import play.api.http.MimeTypes.JSON
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.disareturnsstubs.BaseISpec

import java.time.Instant
import java.util.UUID

class DisaReturnsSubmissionControllerISpec extends BaseISpec {

  "POST /disa-returns-submission/monthly/:zReference/:taxYear/:month" should {
    "return 201 Created with a random submission ID without parsing the request body or headers" in {
      val request = FakeRequest(
        POST,
        s"/disa-returns-submission/monthly/$validZReference/2026-27/AUG"
      ).withHeaders(
        CONTENT_TYPE  -> JSON,
        AUTHORIZATION -> "not parsed"
      ).withBody("not valid JSON")

      val firstResult  = route(app, request).get
      val secondResult = route(app, request).get

      status(firstResult) mustBe CREATED
      status(secondResult) mustBe CREATED

      val firstSubmissionId  = UUID.fromString((contentAsJson(firstResult) \ "submissionId").as[String])
      val secondSubmissionId = UUID.fromString((contentAsJson(secondResult) \ "submissionId").as[String])

      firstSubmissionId must not be secondSubmissionId
    }
  }

  "PUT /disa-returns-submission/monthly/:zReference/:taxYear/:month/submissions/:submissionId" should {
    "return 200 OK without parsing the request body or headers" in {
      val request = FakeRequest(
        PUT,
        s"/disa-returns-submission/monthly/$validZReference/2026-27/AUG/submissions/submission-id"
      ).withHeaders(CONTENT_TYPE -> "invalid/content-type")
        .withBody("body that must not be parsed")

      val result = route(app, request).get

      status(result) mustBe OK
    }
  }

  "POST /disa-returns-submission/monthly/:zReference/:taxYear/:month/declarations" should {
    "return 200 OK without parsing the request body or headers" in {
      val request = FakeRequest(
        POST,
        s"/disa-returns-submission/monthly/$validZReference/2026-27/AUG/declarations"
      ).withHeaders(
        CONTENT_TYPE  -> JSON,
        AUTHORIZATION -> "not parsed"
      ).withBody("not valid JSON")

      val result = route(app, request).get

      status(result) mustBe OK
    }
  }

  "GET /disa-returns-submission/monthly/:zReference/reporting-status" should {
    val path = s"/disa-returns-submission/monthly/$validZReference/reporting-status"

    "return 200 OK with the full reporting status" in {
      val result = route(app, FakeRequest(GET, path).withHeaders(AUTHORIZATION -> "internal-auth-token")).get

      status(result) mustBe OK
      val json = contentAsJson(result)
      (json \ "reportingWindowOpen").as[Boolean] mustBe a[Boolean]
      (json \ "reportingWindowStart").as[Instant] mustBe an[Instant]
      (json \ "reportingWindowEnd").as[Instant] mustBe an[Instant]
      (json \ "resolvedAt").as[Instant] mustBe an[Instant]
      (json \ "taxYear").as[String] must fullyMatch regex """\d{4}-\d{2}"""
      (json \ "month").as[Int]      must (be >= 1 and be <= 12)
      (json \ "obligationClosed").as[Boolean] mustBe false
      (json \ "monthlyReturnDeclared").as[Boolean] mustBe false
    }

    "return 400 Bad Request for an invalid Z-reference" in {
      val request = FakeRequest(GET, "/disa-returns-submission/monthly/Z123456789/reporting-status")
        .withHeaders(AUTHORIZATION -> "internal-auth-token")

      status(route(app, request).get) mustBe BAD_REQUEST
    }

    "return 403 Forbidden without an Authorization header" in {
      status(route(app, FakeRequest(GET, path)).get) mustBe FORBIDDEN
    }
  }
}
