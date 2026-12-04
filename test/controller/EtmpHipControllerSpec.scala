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

package controller

import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito._
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers._
import uk.gov.hmrc.disareturnsstubs.controllers.EtmpHipController
import uk.gov.hmrc.disareturnsstubs.models.EtmpObligations
import uk.gov.hmrc.disareturnsstubs.repositories.ObligationStatusRepository
import utils.BaseUnitSpec

import scala.concurrent.Future

class EtmpHipControllerSpec extends BaseUnitSpec {

  private val mockObligationRepo = mock[ObligationStatusRepository]
  private val controller         = new EtmpHipController(stubControllerComponents(), mockObligationRepo)

  "checkMonthlyReturnsObligationStatus" should {
    "return 200 with obligationAlreadyMet = true if repo returns Some(true)" in {
      when(mockObligationRepo.getObligationStatus(any()))
        .thenReturn(Future.successful(Some(true)))

      val result = controller.checkMonthlyReturnsObligationStatus(validZReference)(FakeRequest())
      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.toJson(EtmpObligations(obligationAlreadyMet = true))
    }

    "return 200 with obligationAlreadyMet = false if repo returns Some(false)" in {
      when(mockObligationRepo.getObligationStatus(any()))
        .thenReturn(Future.successful(Some(false)))

      val result = controller.checkMonthlyReturnsObligationStatus(validZReference)(FakeRequest())
      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.toJson(EtmpObligations(obligationAlreadyMet = false))
    }

    "return 200 with obligationAlreadyMet = false when no existing data is found and new data is created" in {
      when(mockObligationRepo.getObligationStatus(any()))
        .thenReturn(Future.successful(None))
      when(mockObligationRepo.openObligationStatus(any()))
        .thenReturn(Future.unit)

      val result = controller.checkMonthlyReturnsObligationStatus(validZReference)(FakeRequest())
      status(result)        shouldBe OK
      contentAsJson(result) shouldBe Json.toJson(EtmpObligations(obligationAlreadyMet = false))
    }
  }
}
