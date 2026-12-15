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
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures.*
import uk.gov.hmrc.sdecstrideapi.config.SecurityConfigAlgebra
import uk.gov.hmrc.sdecstrideapi.infrastructure.AuthenticatedActionBuilder
import uk.gov.hmrc.sdecstrideapi.model.*
import uk.gov.hmrc.sdecstrideapi.service.IpaasServiceAlgebra

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.{ExecutionContext, Future}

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
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasThreadDetailsFound)

    override def createThread(createThreadRequest: CreateThreadRequest)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasThreadDetailsFound)

    override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasThreadDetailsFound)

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasSummariesFound)

    def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = ???
  }

  private val ipaasServiceCreateThreadSuccess: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

    override def createThread(createThreadRequest: CreateThreadRequest)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasThreadDetailsFound)

    override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasThreadDetailsFound)

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getAllThreadsForUser method")

    def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createMetaData method")
  }

  private val ipaasServiceNotFound: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasNotFound)

    override def createThread(createThreadRequest: CreateThreadRequest)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasNotFound)

    override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasNotFound)

    def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createMetaData method")
  }

  private val ipaasServiceFailing: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasServerError)

    override def createThread(createThreadRequest: CreateThreadRequest)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasServerError)

    override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasServerError)

    def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = ???
  }

  private val ipaasServiceReturningFailedFuture: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.failed(new RuntimeException(errorMessage))

    override def createThread(createThreadRequest: CreateThreadRequest)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

    override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.failed(new RuntimeException(errorMessage))

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getAllThreadsForUser method")

    def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createMetaData method")
  }

  private val ipaasServiceEmpty: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasNoSummaries)

    override def createThread(createThreadRequest: CreateThreadRequest)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

    override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to updateThread method")

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      Future.successful(ThreadFixtures.ipaasCreatedFileMetaData)
  }

  private val ipaasServiceBadRequest: IpaasServiceAlgebra = new IpaasServiceAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(ThreadFixtures.ipaasBadRequest)

    override def createThread(createThreadRequest: CreateThreadRequest)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

    override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to updateThread method")

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createMetaData method")
  }

  private val controller = new ThreadController(cc, authAction, ipaasServiceGetDetailsFound)

  "POST /thread-access" must {
    "return 200 when a thread access request is received" in {
      val request =
        FakeRequest("POST", "/thread-access")
          .withJsonBody(Json.obj("threadReference" -> "KL897865432211"))

      val result = controller.requestAccess(request)

      status(result) mustBe Status.OK
    }
  }

  "GET /api/v1/thread/:threadReference" must {
    val path    = s"/api/v1/thread/${ThreadFixtures.validReference}"
    val request = FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(())

    "return 200 with the thread details when IPaaS finds the thread" in {
      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.OK
      contentAsJson(result) mustBe ThreadFixtures.threadDetails
    }

    "return 404 when IPaaS does not find the thread" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceNotFound)

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Thread not found"))
    }

    "return 400 when the thread reference is badly formatted" in {
      val result = controller.getThread(ThreadFixtures.invalidReference)(request)

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid thread reference"))
    }

    "return 500 when IPaaS fails" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceFailing)

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return 401 when no bearer token is sent" in {
      val securityConfigNoBypass = new SecurityConfigAlgebra() {
        override val bypassSecurityCheck: Boolean = false
      }

      val authActionNoSecurityBypass = new AuthenticatedActionBuilder(
        cc,
        jwtValidator,
        securityConfigNoBypass
      )
      val controller = new ThreadController(cc, authActionNoSecurityBypass, ipaasServiceGetDetailsFound)

      val result = controller.getThread(ThreadFixtures.validReference)(FakeRequest("GET", path).withBody(()))

      status(result) mustBe Status.UNAUTHORIZED
    }

    "return a 500 if the Future of the IpaasServiceAlgebra call fails" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceReturningFailedFuture)

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse(errorMessage, Some(500)))
    }
  }

  "POST /api/v1/thread" must {
    val path                         = s"/api/v1/thread"
    val validCreateThreadRequestJson = Json.toJson(CreateThreadRequest("PID1", "TEAM1"))
    val request                      =
      FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(validCreateThreadRequestJson)

    "return 200 with the thread details when IPaaS finds the thread" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceCreateThreadSuccess)
      val result     = controller.createThread(request)

      status(result) mustBe Status.OK
      contentAsJson(result) mustBe ThreadFixtures.threadDetails
    }

    "return 404 when IPaaS does not find the thread" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def createThread(createThreadRequest: CreateThreadRequest)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasNotFound)
        }
      )

      val result = controller.createThread(request)

      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Thread not found"))
    }

    "return 500 when IPaaS fails" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def createThread(createThreadRequest: CreateThreadRequest)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasServerError)
        }
      )

      val result = controller.createThread(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return a 500 if the Future of the IpaasServiceAlgebra call fails" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def createThread(createThreadRequest: CreateThreadRequest)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.failed(new RuntimeException(errorMessage))
        }
      )

      val result = controller.createThread(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse(errorMessage, Some(500)))
    }

    "return 401 when no bearer token is sent" in {
      val securityConfigNoBypass = new SecurityConfigAlgebra() {
        override val bypassSecurityCheck: Boolean = false
      }

      val authActionNoSecurityBypass = new AuthenticatedActionBuilder(
        cc,
        jwtValidator,
        securityConfigNoBypass
      )
      val controller = new ThreadController(cc, authActionNoSecurityBypass, ipaasServiceCreateThreadSuccess)
      val result     = controller.createThread(FakeRequest("GET", path).withBody(validCreateThreadRequestJson))

      status(result) mustBe Status.UNAUTHORIZED
    }

    "return 400 when missing pid field from json" in {
      val missingPidRequestJson = Json.obj("team" -> "TEAM1")

      val result = controller.createThread(
        FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(missingPidRequestJson)
      )

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 when missing team field from json" in {
      val missingTeamJson = Json.obj("pid" -> "PID1")

      val result = controller.createThread(
        FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(missingTeamJson)
      )

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 if pid is empty" in {
      val emtpyPidJson = Json.obj("pid" -> "", "team" -> "TEAM1")

      val result = controller.createThread(
        FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(emtpyPidJson)
      )

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 if team is empty" in {
      val emptyTeamJson = Json.obj("pid" -> "", "team" -> "")

      val result = controller.createThread(
        FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(emptyTeamJson)
      )

      status(result) mustBe Status.BAD_REQUEST
    }

  }

  "PUT /api/v1/thread/:threadReference" must {
    val nowDate       = LocalDate.now().plus(10, ChronoUnit.DAYS)
    val validJsonBody = Json.toJson(
      ThreadUpdate(
        firstName = Some("John"),
        surname = Some("Tester"),
        None,
        None,
        None,
        None,
        requestedItems = Nil,
        message = "Test",
        requestedBy = RequestedBy(nowDate.getDayOfMonth, nowDate.getMonthValue, nowDate.getYear)
      )
    )
    val path    = s"/api/v1/thread/${ThreadFixtures.validReference}"
    val request = FakeRequest("PUT", path).withHeaders("Authorization" -> "Bearer token").withBody(validJsonBody)

    "return 200 with the thread details when IPaaS finds the thread" in {
      val result = controller.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.OK
      contentAsJson(result) mustBe ThreadFixtures.threadDetails
    }

    "return 404 when IPaaS does not find the thread" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceNotFound)

      val result = controller.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Thread not found"))
    }

    "return 400 when the thread reference is badly formatted" in {
      val result = controller.updateThread(ThreadFixtures.invalidReference)(request)

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid thread reference"))
    }

    "return 500 when IPaaS fails" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceFailing)

      val result = controller.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return 401 when no bearer token is sent" in {
      val securityConfigNoBypass = new SecurityConfigAlgebra() {
        override val bypassSecurityCheck: Boolean = false
      }

      val authActionNoSecurityBypass = new AuthenticatedActionBuilder(
        cc,
        jwtValidator,
        securityConfigNoBypass
      )
      val controller = new ThreadController(cc, authActionNoSecurityBypass, ipaasServiceGetDetailsFound)

      val result = controller.updateThread(ThreadFixtures.validReference)(request.withHeaders())

      status(result) mustBe Status.UNAUTHORIZED
    }

    "return a 500 if the Future of the IpaasServiceAlgebra call fails" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceReturningFailedFuture)

      val result = controller.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
      contentAsJson(result) mustBe Json.obj("message" -> "unexpected error")
    }

    "return a 400 if date provided is in the past" in {
      val nowDate        = LocalDate.now().minus(1, ChronoUnit.DAYS)
      val dateInPastJson = Json.toJson(
        ThreadUpdate(
          firstName = Some("John"),
          surname = Some("Tester"),
          None,
          None,
          None,
          None,
          requestedItems = Nil,
          message = "Test",
          requestedBy = RequestedBy(nowDate.getDayOfMonth, nowDate.getMonthValue, nowDate.getYear)
        )
      )
      val controller = new ThreadController(cc, authAction, ipaasServiceReturningFailedFuture)
      val request    = FakeRequest("PUT", path).withHeaders("Authorization" -> "Bearer token").withBody(dateInPastJson)

      val result = controller.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid request body"))
    }
  }

  "GET /api/v1/thread/pid/:pid/team/:team" must {
    val path    = s"/api/v1/thread/pid/${ThreadFixtures.validPid}/team/${ThreadFixtures.validTeam}"
    val request = FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(())

    "return 200 with the thread summaries" in {
      val result = controller.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam)(request)
      status(result) mustBe Status.OK
      contentAsJson(result) mustBe ThreadFixtures.threadSummaries
    }

    "return 200 with an empty list when there are no threads" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceEmpty)
      val result     = controller.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam)(request)
      status(result) mustBe Status.OK
      contentAsJson(result) mustBe Json.arr()
    }

    "return 404 when IPaaS cannot find the pid or team" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceNotFound)
      val result     = controller.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam)(request)
      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Pid or team not found"))
    }

    "return 400 when IPaaS rejects the pid or team" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceBadRequest)
      val result     = controller.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam)(request)
      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid pid or team"))
    }

    "return 400 without calling IPaaS when the team is invalid" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceReturningFailedFuture)

      List("", " ", "{{team}}", "Child/Benefit", "../staff").foreach { badTeam =>
        val result = controller.getAllThreadsForUser(ThreadFixtures.validPid, badTeam)(request)
        status(result) mustBe Status.BAD_REQUEST
        contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid team"))
      }
    }

    "return 400 without calling IPaaS when the pid is invalid" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceReturningFailedFuture)

      List("", " ", "{{pid}}", "AB/C").foreach { badPid =>
        val result = controller.getAllThreadsForUser(badPid, ThreadFixtures.validTeam)(request)
        status(result) mustBe Status.BAD_REQUEST
        contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid pid"))
      }
    }

    "return 500 when IPaaS fails" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceFailing)
      val result     = controller.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam)(request)
      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return a 500 if the Future of the IpaasServiceAlgebra call fails" in {
      val controller = new ThreadController(cc, authAction, ipaasServiceReturningFailedFuture)

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse(errorMessage, Some(500)))
    }
  }

}
