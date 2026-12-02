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

package uk.gov.hmrc.sdecstrideapi.service

import org.scalatest.concurrent.ScalaFutures
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.connector.IpaasConnectorAlgebra
import uk.gov.hmrc.sdecstrideapi.model.{StaffAccessDetails, ThreadReference}

import scala.concurrent.Future

class StaffAccessServiceSpec extends AnyWordSpec with Matchers with ScalaFutures {

  given HeaderCarrier = HeaderCarrier()

  private val strideResponse = HttpResponse(200)

  private val strideConnector = new IpaasConnectorAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to getThreadDetails method")

    override def putStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(Right(strideResponse))

  }

  val underTest = new StaffAccessService(strideConnector)

  "putStaffAccessDetails" must {
    "facilitate a call to IPaas to add/update the Staff Access details" in {

      val strideValidationRequest = StaffAccessDetails(
        pid = "12345678",
        fullName = "Test User",
        emailAddress = "test.user@example.com",
        defaultRole = "User",
        allRoles = "User,Admin"
      )

      underTest.putStaffAccessDetails(strideValidationRequest).futureValue mustBe Right(strideResponse)
    }
  }
}
