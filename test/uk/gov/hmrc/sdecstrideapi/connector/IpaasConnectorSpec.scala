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

package uk.gov.hmrc.sdecstrideapi.connector

import izumi.reflect.Tag
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.Writes
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures
import uk.gov.hmrc.sdecstrideapi.config.IpaasConfigAlgebra
import uk.gov.hmrc.sdecstrideapi.model.StaffAccessRole.SDEC_VCSO_FileExchange_User
import uk.gov.hmrc.sdecstrideapi.model.{CreateThreadRequest, StaffAccessDetails, ThreadReference}

import java.util.concurrent.Executors
import scala.concurrent.{ExecutionContext, ExecutionContextExecutorService, Future}

class IpaasConnectorSpec extends AnyWordSpec with Matchers with ScalaFutures {

  private val mockAppConfig = new IpaasConfigAlgebra {
    override def ipaasBaseUrl = "http://localhost:3000"
  }

  given ExecutionContextExecutorService =
    ExecutionContext.fromExecutorService(Executors.newSingleThreadExecutor())

  given HeaderCarrier = HeaderCarrier()

  private val successResponse = HttpResponse(204)

  val baseIpaasClientAlgebra: IpaasClientAlgebra = new IpaasClientAlgebra {
    override def post[A: Tag](path: String, body: A)(using
      hc:     HeaderCarrier,
      writes: Writes[A]
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("unexpected call to put method")

    override def put[A: Tag](path: String, body: A)(using
      hc:     HeaderCarrier,
      writes: Writes[A]
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.failed(new RuntimeException("bang bang!!"))

    override def get(path: String)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("unexpected call to get method")
  }

  "getThreadDetails" must {

    "facilitate a call to Ipaas to get thread details" in {
      val ipaasClientAlgebra = new IpaasClientAlgebra {
        override def post[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to post method")

        override def put[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to put method")

        override def get(path: String)(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          Future.successful(Right(successResponse))
      }

      val underTest = new IpaasConnector(ipaasClientAlgebra, config = mockAppConfig)

      val threadReference = ThreadReference("KL897865432211")

      underTest.getThreadDetails(threadReference).futureValue mustBe Right(successResponse)
    }
  }

  "createThread" must {

    "facilitate a call to Ipaas to create thread details" in {
      val ipaasClientAlgebra = new IpaasClientAlgebra {
        override def post[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(Right(successResponse))

        override def put[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to post method")

        override def get(path: String)(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          fail("Unexpected call to put method")
      }

      val underTest = new IpaasConnector(ipaasClientAlgebra, config = mockAppConfig)

      val createThreadRequest = CreateThreadRequest("PID1", "TEAM1")

      underTest.createThread(createThreadRequest).futureValue mustBe Right(successResponse)
    }
  }

  "createOrUpdateStaffAccess" must {

    "facilitate a call to IPaas to add/update Staff Access details" in {
      val ipaasClientAlgebra = new IpaasClientAlgebra {
        override def post[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to post method")

        override def put[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(Right(successResponse))

        override def get(path: String)(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          fail("Unexpected call to get method")
      }

      val underTest = new IpaasConnector(ipaasClientAlgebra, config = mockAppConfig)

      val staffAccessPutRequest = StaffAccessDetails(
        pid = "12345678",
        fullName = "Test User",
        emailAddress = "test.user@example.com",
        defaultRole = SDEC_VCSO_FileExchange_User,
        allRoles = List(SDEC_VCSO_FileExchange_User)
      )

      underTest.createOrUpdateStaffAccess(staffAccessPutRequest).futureValue mustBe Right(successResponse)
    }
  }

  "getAllThreadsForUser" must {

    "facilitate a call to IPaaS to get thread details" in {
      val ipaasClientAlgebra = new IpaasClientAlgebra {
        override def post[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to post method")

        override def put[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to put method")

        override def get(path: String)(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          Future.successful(Right(successResponse))
      }

      val underTest = new IpaasConnector(ipaasClientAlgebra, config = mockAppConfig)
      underTest.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam).futureValue mustBe Right(
        successResponse
      )
    }
  }

  "createFileMetaData" must {

    "facilitate a call to IPaaS to post file metadata" in {
      val ipaasClientAlgebra = new IpaasClientAlgebra {
        override def post[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(Right(successResponse))

        override def put[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to put method")

        override def get(path: String)(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          fail("Unexpected call to get method")
      }

      val underTest = new IpaasConnector(ipaasClientAlgebra, config = mockAppConfig)
      underTest
        .createFileMetaData(ThreadFixtures.validReference, ThreadFixtures.validFileMetaData)
        .futureValue mustBe Right(
        successResponse
      )
    }
  }

}
