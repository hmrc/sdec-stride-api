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

package uk.gov.hmrc.sdecstrideapi.controller
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.http.Status
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures.errorMessage
import uk.gov.hmrc.sdecstrideapi.infrastructure.AuthenticatedActionBuilder
import uk.gov.hmrc.sdecstrideapi.model.{CreateThreadRequest, FileMetaData, SdecErrorResponse, StaffAccessDetails, ThreadReference}
import uk.gov.hmrc.sdecstrideapi.service.IpaasServiceAlgebra

import scala.concurrent.Future

class ThreadControllerSpec extends AnyWordSpec with Matchers with BaseSpecSupport {

  private lazy val jwtValidator = new TokenValidatorStub(true)

  private lazy val authAction =
    new AuthenticatedActionBuilder(
      cc,
      jwtValidator,
      securityConfig
    )

  private val ipaasServiceGetDetailsFound: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasThreadDetailsFound)

    override def createThread(createThreadRequest: CreateThreadRequest)(using
                                                                        hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(Right(ipaasResponse))

    def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = ???
  }

  private val ipaasServiceNotFound: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasNotFound)

    def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = ???
  }

  private val ipaasServiceFailing: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasServerError)

    override def createThread(createThreadRequest: CreateThreadRequest)(using
                                                                        hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasServerError)

    def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
                                                                        hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = ???
  }

  private val ipaasServiceReturningFailedFuture: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.failed(new RuntimeException(errorMessage))

    override def createThread(createThreadRequest: CreateThreadRequest)(using
                                                                        hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

    def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createMetaData method")
  }

  private val controller = new ThreadController(cc, authAction, ipaasServiceFound)

  "POST /thread-access" must {
    "return 200 when a thread access request is received" in {
      val request =
        FakeRequest("POST", "/thread-access")
          .withJsonBody(Json.obj("threadReference" -> "KL897865432211"))

      val controller = new ThreadController(cc, authAction, ipaasServiceGetDetailsFound)

      val result = controller.requestAccess(request)

      status(result) mustBe Status.OK
    }
  }

  "GET /api/v1/thread/:threadReference" must {
    val path    = s"/api/v1/thread/${ThreadFixtures.validReference}"
    val request = FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(())

    "return 200 with the thread details when IPaaS finds the thread" in {

      val controller = new ThreadController(cc, authAction, ipaasServiceGetDetailsFound)

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.OK
      contentAsJson(result) mustBe ThreadFixtures.threadDetails
    }

    "return 404 when IPaaS does not find the thread" in {

      val ipaasServiceNotFound: IpaasServiceAlgebra = new IpaasServiceAlgebra {
        override def getThreadDetails(threadReference: ThreadReference)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasNotFound)

        override def createThread(createThreadRequest: CreateThreadRequest)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

        def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          fail("Unexpected call to createOrUpdateStaffAccess method")

      }

      val controller = new ThreadController(cc, authAction, ipaasServiceNotFound)

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Thread not found"))
    }

    "return 400 when the thread reference is badly formatted" in {

      val controller = new ThreadController(cc, authAction, ipaasServiceGetDetailsFound)

      val result = controller.getThread(ThreadFixtures.invalidReference)(request)

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid thread reference"))
    }

    "return 500 when IPaaS fails" in {
      val ipaasServiceFailing: IpaasServiceAlgebra = new IpaasServiceAlgebra {
        override def getThreadDetails(threadReference: ThreadReference)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasServerError)

        override def createThread(createThreadRequest: CreateThreadRequest)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

        def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          fail("Unexpected call to createOrUpdateStaffAccess method")
      }

      val controller = new ThreadController(cc, authAction, ipaasServiceFailing)

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return 401 when no bearer token is sent" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceGetDetailsFound)

      val result = controller.getThread(ThreadFixtures.validReference)(FakeRequest("GET", path).withBody(()))

      status(result) mustBe Status.UNAUTHORIZED
    }
  }

  "POST /api/v1/thread" must {
    val path          = s"/api/v1/thread"
    val validJsonBody = Json.toJson(CreateThreadRequest("PID1", "TEAM1"))
    val request       = FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(validJsonBody)

    "return 200 with the thread details when IPaaS finds the thread" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceCreateThreadSuccess)
      val result     = controller.createThread(request)

      status(result) mustBe Status.OK
      contentAsJson(result) mustBe ThreadFixtures.threadDetails
    }

    "return 404 when IPaaS does not find the thread" in {
      val ipaasServiceNotFound: IpaasServiceAlgebra = new IpaasServiceAlgebra {
        override def getThreadDetails(threadReference: ThreadReference)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

        override def createThread(createThreadRequest: CreateThreadRequest)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasNotFound)

        def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          fail("Unexpected call to createOrUpdateStaffAccess method")

      }

      val controller = new ThreadController(cc, authAction, ipaasServiceNotFound)

      val result = controller.createThread(request)

      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Thread not found"))
    }

    "return 500 when IPaaS fails" in {
      val ipaasServiceFailing: IpaasServiceAlgebra = new IpaasServiceAlgebra {
        override def getThreadDetails(threadReference: ThreadReference)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

        override def createThread(createThreadRequest: CreateThreadRequest)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasServerError)

        def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
          hc: HeaderCarrier
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          fail("Unexpected call to createOrUpdateStaffAccess method")
      }

      val controller = new ThreadController(cc, authAction, ipaasServiceFailing)

      val result = controller.createThread(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return a 500 if the Future of the IpaasServiceAlgebra call fails" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceReturningFailedFuture)

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse(errorMessage, Some(500)))
    }

    "return 401 when no bearer token is sent" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceCreateThreadSuccess)
      val result     = controller.createThread(FakeRequest("GET", path).withBody(validJsonBody))

      status(result) mustBe Status.UNAUTHORIZED
    }

  }

}
