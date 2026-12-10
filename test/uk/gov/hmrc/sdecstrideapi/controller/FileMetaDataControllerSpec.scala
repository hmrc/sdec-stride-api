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

import org.apache.pekko.actor.ActorSystem
import org.apache.pekko.stream.Materializer
import org.scalatest.BeforeAndAfterAll
import org.scalatest.matchers.must.Matchers.mustBe
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.http.Status
import play.api.libs.json.{JsObject, Json}
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures.errorMessage
import uk.gov.hmrc.sdecstrideapi.infrastructure.AuthenticatedActionBuilder
import uk.gov.hmrc.sdecstrideapi.model.{FileMetaData, SdecErrorResponse, StaffAccessDetails, ThreadReference}
import uk.gov.hmrc.sdecstrideapi.service.IpaasServiceAlgebra

import scala.concurrent.{ExecutionContext, Future}

class FileMetaDataControllerSpec extends AnyWordSpec with Matchers with BaseSpecSupport {

  private lazy val jwtValidator = new TokenValidatorStub(true)

  private lazy val authAction =
    new AuthenticatedActionBuilder(
      cc,
      jwtValidator,
      securityConfig
    )

  val ipaasServiceFound: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getAllThreadForUser method")

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasCreatedFileMetaData)
  }

  val ipaasServiceNotFound: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getAllThreadsForUser method")

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasNotFound)
  }

  val ipaasServiceFailing: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getAllThreadsForUser method")

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasServerError)
  }

  val ipaasServiceEmpty: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getAllThreadsForUser method")

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasCreatedFileMetaData)
  }

  val ipaasServiceBadRequest: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getAllThreadsForUser method")

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasBadRequest)
  }

  val ipaasServiceReturningFailedFuture: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getAllThreadsForUser method")

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.failed(new RuntimeException(errorMessage))
  }

  private given ExecutionContext = cc.executionContext
  private val controller         = new FileMetaDataController(cc, authAction, ipaasServiceFound)

  "POST /thread/:threadReference/file-meta-data" must {
    val path    = s"/thread/${ThreadFixtures.validReference}/file-meta-data"
    val request = FakeRequest("POST", path)
      .withHeaders("Authorization" -> "Bearer token")
      .withBody(Json.toJson(ThreadFixtures.validFileMetaData))

    "return 201" in {
      val controller = new FileMetaDataController(cc, authAction, ipaasServiceFound)
      val result     = controller.postFileMetaData(ThreadFixtures.validReference)(request)
      status(result) mustBe Status.CREATED
    }

    "return 400 when no FileMetaData given" in {
      val badRequest = FakeRequest("POST", path)
        .withHeaders("Authorization" -> "Bearer token")
        .withBody(Json.obj())

      val controller = new FileMetaDataController(cc, authAction, ipaasServiceFound)
      val result     = controller.postFileMetaData(ThreadFixtures.validReference)(badRequest)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 500 when IPaaS fails" in {
      val controller = new FileMetaDataController(cc, authAction, ipaasServiceFailing)
      val result     = controller.postFileMetaData(ThreadFixtures.validReference)(request)
      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return a 500 if the Future of the IpaasServiceAlgebra call fails" in {
      val controller = new FileMetaDataController(cc, authAction, ipaasServiceReturningFailedFuture)
      val result     = controller.postFileMetaData(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse(errorMessage, Some(500)))
    }

  }

}
