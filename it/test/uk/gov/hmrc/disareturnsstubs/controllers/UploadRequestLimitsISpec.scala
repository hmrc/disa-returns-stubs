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

import com.github.tomakehurst.wiremock.client.WireMock.*
import org.scalatest.matchers.should.Matchers.{should, shouldBe}
import org.apache.pekko.stream.Materializer
import org.apache.pekko.stream.scaladsl.{FileIO, Source}
import org.apache.pekko.util.ByteString
import play.api.Application
import play.api.http.Status.{REQUEST_ENTITY_TOO_LARGE, NO_CONTENT, SEE_OTHER}
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.Files.SingletonTemporaryFileCreator
import play.api.libs.ws.WSBodyWritables.*
import play.api.mvc.MultipartFormData
import uk.gov.hmrc.disareturnsstubs.BaseISpec

class UploadRequestLimitsISpec extends BaseISpec {

  override def fakeApplication(): Application =
    GuiceApplicationBuilder()
      .configure(
        "microservice.services.upscan-stub.host" -> wireMockHost,
        "microservice.services.upscan-stub.port" -> wireMockPort,
        "microservice.services.upscan-stub.protocol" -> "http",
        "http-verbs.retries.intervals" -> Seq("1ms"),
        // Keep the real transport and API limits; lower only the UI parser's
        // configurable limit so both acceptance and rejection are cheap to test.
        "play.server.max-content-length" -> "1GB",
        "upscan.upload.max-request-size" -> "12MB"
      )
      .build()

  private implicit lazy val materializer: Materializer = inject[Materializer]
  private val uploadPath = "/upscan/upload"
  private val apiPath = "/disa/Z1234/obligations/monthly"
  private val redirect = "http://localhost/upload-complete"
  private val chunk = ByteString(Array.fill[Byte](64 * 1024)('a'.toByte))

  private def chunks(megabytes: Int): Source[ByteString, ?] = Source.repeat(chunk).take(megabytes.toLong * 16)

  private def upload(megabytes: Int): Int = {
    val temporary = SingletonTemporaryFileCreator.create("request-limit", ".csv")
    try {
      chunks(megabytes).runWith(FileIO.toPath(temporary.path)).futureValue.count shouldBe (megabytes.toLong * 1024 * 1024)
      val file = MultipartFormData.FilePart("file", "monthly-return.csv", Some("text/csv"), FileIO.fromPath(temporary.path))
      wsClient.url(serviceUrl(uploadPath)).withFollowRedirects(false)
        .post(Source.single(file)).futureValue.status
    } finally temporary.delete()
  }

  "The route-specific request limits" should {
    "continue to accept an API request below 10 MB" in {
      wsClient.url(serviceUrl(apiPath))
        .addHttpHeaders("Authorization" -> "Bearer test-token", "Content-Type" -> "application/octet-stream")
        .post(ByteString(Array.fill[Byte](9 * 1024 * 1024)('a'.toByte)))
        .futureValue.status shouldBe NO_CONTENT
    }

    "reject an API request above 10 MB with a content length" in {
      wsClient.url(serviceUrl(apiPath))
        .addHttpHeaders("Authorization" -> "Bearer test-token", "Content-Type" -> "application/octet-stream")
        .post(ByteString(Array.fill[Byte](11 * 1024 * 1024)('a'.toByte)))
        .futureValue.status shouldBe REQUEST_ENTITY_TOO_LARGE
    }

    "reject a chunked API request above 10 MB" in {
      wsClient.url(serviceUrl(apiPath))
        .addHttpHeaders("Authorization" -> "Bearer test-token", "Content-Type" -> "application/octet-stream")
        .post(chunks(11)).futureValue.status shouldBe REQUEST_ENTITY_TOO_LARGE
    }

    "allow a UI multipart upload above the API limit" in {
      stubFor(post(urlEqualTo(uploadPath)).willReturn(aResponse().withStatus(SEE_OTHER).withHeader("Location", redirect)))
      upload(11) shouldBe SEE_OTHER
      verify(1, postRequestedFor(urlEqualTo(uploadPath)))
      wireMockServer.findAll(postRequestedFor(urlEqualTo(uploadPath))).get(0).getBody.length should be > (11 * 1024 * 1024)
    }

    "reject UI uploads above their own configured limit before forwarding" in {
      upload(13) shouldBe REQUEST_ENTITY_TOO_LARGE
      verify(0, postRequestedFor(urlEqualTo(uploadPath)))
    }
  }
}
