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
import org.scalatest.Inside.inside
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.Writes
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.config.{AppConfigAlgebra, GovOneJwtConfig}
import uk.gov.hmrc.sdecstrideapi.model.{StaffAccessDetails, ThreadReference}

import java.net.URI
import java.util.concurrent.Executors
import scala.concurrent.{ExecutionContext, ExecutionContextExecutorService, Future}

class IpaasConnectorSpec extends AnyWordSpec with Matchers with ScalaFutures {

  private val mockAppConfig = new AppConfigAlgebra {
    override def appName: String = "app-name"

    override def iPaasGetThreadDetailsBaseUrl: String = "http://localhost:3000"

    override def iPaasPutStaffAccessBaseUrl: String = "http://localhost:8080"

    override def jwtConfig: GovOneJwtConfig =
      GovOneJwtConfig("abc", "def", URI.create("http://localhost:3000/jwks").toURL)
  }

  implicit val ec: ExecutionContextExecutorService =
    ExecutionContext.fromExecutorService(Executors.newSingleThreadExecutor())

  implicit val hc: HeaderCarrier = HeaderCarrier()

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

      val underTest = new IpaasConnector(ipaasClientAlgebra, appConfig = mockAppConfig)

      val threadReference = ThreadReference("KL897865432211")

      underTest.getThreadDetails(threadReference).futureValue mustBe Right(successResponse)
    }

    "return a 500 if a call to Ipaas to get thread details fails" in {
      val ipaasClientAlgebra = new IpaasClientAlgebra {
        override def post[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("unexpected call to post method")

        override def put[A: Tag](path: String, body: A)(using
          hc:     HeaderCarrier,
          writes: Writes[A]
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("unexpected call to put method")

        override def get(path: String)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.failed(new RuntimeException("bang bang!!"))
      }

      val underTest = new IpaasConnector(ipaasClientAlgebra, appConfig = mockAppConfig)

      val threadReference = ThreadReference("KL897865432211")

      inside(underTest.getThreadDetails(threadReference).futureValue) {
        case Left(upstreamErrorResponse) => fail(s"expected Right but got Left($upstreamErrorResponse)")
        case Right(httpResponse)         => httpResponse.status mustBe 500
      }
    }
  }

  "putStaffAccess" must {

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

      val underTest = new IpaasConnector(ipaasClientAlgebra, appConfig = mockAppConfig)

      val staffAccessPutRequest = StaffAccessDetails(
        pid = "12345678",
        fullName = "Test User",
        emailAddress = "test.user@example.com",
        defaultRole = "User",
        allRoles = "User,Admin"
      )

      underTest.putStaffAccess(staffAccessPutRequest).futureValue mustBe Right(successResponse)
    }

    "return a 500 if a call to Stride API to post validate access fails" in {
      val ipaasClientAlgebra = new IpaasClientAlgebra {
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

      val underTest = new IpaasConnector(ipaasClientAlgebra, appConfig = mockAppConfig)

      val strideValidationRequest = StaffAccessDetails(
        pid = "12345678",
        fullName = "Test User",
        emailAddress = "test.user@example.com",
        defaultRole = "User",
        allRoles = "User,Admin"
      )

      inside(underTest.putStaffAccess(strideValidationRequest).futureValue) {
        case Left(upstreamErrorResponse) => fail(s"expected Right but got Left($upstreamErrorResponse)")
        case Right(httpResponse)         => httpResponse.status mustBe 500
      }
    }
  }
}
