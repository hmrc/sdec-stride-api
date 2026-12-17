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

package uk.gov.hmrc.sdecstrideapi.controllerimport

import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.http.Status
import play.api.libs.json.{JsObject, Json}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures.*
import uk.gov.hmrc.sdecstrideapi.config.SecurityConfigAlgebra
import uk.gov.hmrc.sdecstrideapi.controller.{BaseSpecSupport, ThreadController}
import uk.gov.hmrc.sdecstrideapi.infrastructure.AuthenticatedActionBuilder
import uk.gov.hmrc.sdecstrideapi.model.*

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

  "POST /thread-access" must {
    "return 200 when a thread access request is received" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def getThreadDetails(threadReference: ThreadReference)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasThreadDetailsFound)
        }
      )
      val request =
        FakeRequest("POST", "/thread-access")
          .withJsonBody(Json.obj("threadReference" -> "KL897865432211"))

      val result = controller.requestAccess(request)

      status(result) mustBe Status.OK
    }
  }

  "GET /api/v1/thread/:threadReference" must {
    val happyPathController = new ThreadController(
      cc,
      authAction,
      new IPaaSServiceStub {
        override def getThreadDetails(threadReference: ThreadReference)(using
          hc: HeaderCarrier,
          ex: ExecutionContext
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          Future.successful(ThreadFixtures.ipaasThreadDetailsFound)
      }
    )
    val path    = s"/api/v1/thread/${ThreadFixtures.validReference}"
    val request = FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(())

    "return 200 with the thread details when IPaaS finds the thread" in {
      val result = happyPathController.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.OK
      contentAsJson(result) mustBe ThreadFixtures.threadDetails
    }

    "return 404 when IPaaS does not find the thread" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def getThreadDetails(threadReference: ThreadReference)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasNotFound)
        }
      )

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Thread not found"))
    }

    "return 400 when the thread reference is badly formatted" in {
      val result = happyPathController.getThread(ThreadFixtures.invalidReference)(request)

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid thread reference"))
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
      val controller = new ThreadController(
        cc,
        authActionNoSecurityBypass,
        new IPaaSServiceStub {
          override def getThreadDetails(threadReference: ThreadReference)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasThreadDetailsFound)
        }
      )

      val result = controller.getThread(ThreadFixtures.validReference)(FakeRequest("GET", path).withBody(()))

      status(result) mustBe Status.UNAUTHORIZED
    }

    "return 500 when IPaaS fails" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def getThreadDetails(threadReference: ThreadReference)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasServerError)
        }
      )

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return a 500 if the Future of the IpaasServiceAlgebra call fails" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def getThreadDetails(threadReference: ThreadReference)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.failed(new RuntimeException(errorMessage))
        }
      )

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse(errorMessage, Some(500)))
    }
  }

  "POST /api/v1/thread" must {
    val happyPathController = new ThreadController(
      cc,
      authAction,
      new IPaaSServiceStub {
        override def createThread(createThreadRequest: CreateThreadRequest)(using
          hc: HeaderCarrier,
          ex: ExecutionContext
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          Future.successful(ThreadFixtures.ipaasThreadDetailsFound)
      }
    )

    val path                         = s"/api/v1/thread"
    val validCreateThreadRequestJson = Json.toJson(CreateThreadRequest("PID1", "TEAM1"))
    val request                      =
      FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(validCreateThreadRequestJson)

    "return 200 with the thread details when IPaaS finds the thread" in {
      val result = happyPathController.createThread(request)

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

    "return 401 when no bearer token is sent" in {
      val securityConfigNoBypass = new SecurityConfigAlgebra() {
        override val bypassSecurityCheck: Boolean = false
      }

      val authActionNoSecurityBypass = new AuthenticatedActionBuilder(
        cc,
        jwtValidator,
        securityConfigNoBypass
      )
      val controller = new ThreadController(
        cc,
        authActionNoSecurityBypass,
        new IPaaSServiceStub {
          override def createThread(createThreadRequest: CreateThreadRequest)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasThreadDetailsFound)
        }
      )
      val result = controller.createThread(FakeRequest("GET", path).withBody(validCreateThreadRequestJson))

      status(result) mustBe Status.UNAUTHORIZED
    }

    "return 400 when missing pid field from json" in {
      val missingPidRequestJson = Json.obj("team" -> "TEAM1")

      val result = happyPathController.createThread(
        FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(missingPidRequestJson)
      )

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 when missing team field from json" in {
      val missingTeamJson = Json.obj("pid" -> "PID1")

      val result = happyPathController.createThread(
        FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(missingTeamJson)
      )

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 if pid is empty" in {
      val emtpyPidJson = Json.obj("pid" -> "", "team" -> "TEAM1")

      val result = happyPathController.createThread(
        FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(emtpyPidJson)
      )

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 if team is empty" in {
      val emptyTeamJson = Json.obj("pid" -> "", "team" -> "")

      val result = happyPathController.createThread(
        FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(emptyTeamJson)
      )

      status(result) mustBe Status.BAD_REQUEST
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

  }

  "PATCH /api/v1/thread/:threadReference" must {
    val happyPathController = new ThreadController(
      cc,
      authAction,
      new IPaaSServiceStub {
        override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
          hc: HeaderCarrier,
          ec: ExecutionContext
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          Future.successful(ThreadFixtures.ipaasThreadDetailsFound)
      }
    )

    val nowDate       = LocalDate.now().plus(10, ChronoUnit.DAYS)
    val validJsonBody = Json.toJson(
      ThreadUpdate(
        firstName = Some("John"),
        surname = Some("Tester"),
        None,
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
    val request = FakeRequest("PATCH", path).withHeaders("Authorization" -> "Bearer token").withBody(validJsonBody)

    "return 200 with the thread details when IPaaS finds the thread" in {
      val result = happyPathController.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.OK
      contentAsJson(result) mustBe ThreadFixtures.threadDetails
    }

    "return 404 when IPaaS does not find the thread" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
            hc: HeaderCarrier,
            ec: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasNotFound)
        }
      )

      val result = controller.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Thread not found"))
    }

    "return 400 when the thread reference is badly formatted" in {
      val result = happyPathController.updateThread(ThreadFixtures.invalidReference)(request)

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid thread reference"))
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
      val controller = new ThreadController(
        cc,
        authActionNoSecurityBypass,
        new IPaaSServiceStub {
          override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
            hc: HeaderCarrier,
            ec: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasThreadDetailsFound)
        }
      )

      val result = controller.updateThread(ThreadFixtures.validReference)(request.withHeaders())

      status(result) mustBe Status.UNAUTHORIZED
    }

    "return a 400 if date provided is in the past" in {
      val yesterdayDate  = LocalDate.now().minus(1, ChronoUnit.DAYS)
      val dateInPastJson = Json.toJson(
        ThreadUpdate(
          firstName = Some("John"),
          surname = Some("Tester"),
          None,
          None,
          None,
          None,
          None,
          requestedItems = Nil,
          message = "Test",
          requestedBy = RequestedBy(yesterdayDate.getDayOfMonth, yesterdayDate.getMonthValue, yesterdayDate.getYear)
        )
      )
      val request = FakeRequest("PATCH", path).withHeaders("Authorization" -> "Bearer token").withBody(dateInPastJson)

      val result = happyPathController.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid request body"))
    }

    "return a 400 if status field takes value other than RESOLVED or None" in {
      val dateInPastJson = Json
        .toJson(
          ThreadUpdate(
            firstName = Some("John"),
            surname = Some("Tester"),
            None,
            None,
            None,
            None,
            None,
            requestedItems = Nil,
            message = "Test",
            requestedBy = RequestedBy(nowDate.getDayOfMonth, nowDate.getMonthValue, nowDate.getYear)
          )
        )
        .as[JsObject] ++ Json.obj("status" -> "NOT_RESOLVED")
      val request = FakeRequest("PATCH", path).withHeaders("Authorization" -> "Bearer token").withBody(dateInPastJson)

      val result = happyPathController.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid request body"))
    }

    "return 500 when IPaaS fails" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
            hc: HeaderCarrier,
            ec: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasServerError)
        }
      )

      val result = controller.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return a 500 if the Future of the IpaasServiceAlgebra call fails" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
            hc: HeaderCarrier,
            ec: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.failed(new RuntimeException(errorMessage))
        }
      )

      val result = controller.updateThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
      contentAsJson(result) mustBe Json.obj("message" -> "unexpected error")
    }
  }

  "GET /api/v1/thread/pid/:pid/team/:team" must {
    val happyPathController = new ThreadController(
      cc,
      authAction,
      new IPaaSServiceStub {
        override def getAllThreadsForUser(pid: String, team: String)(using
          hc: HeaderCarrier,
          ex: ExecutionContext
        ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
          Future.successful(ThreadFixtures.ipaasSummariesFound)
      }
    )
    val path    = s"/api/v1/thread/pid/${ThreadFixtures.validPid}/team/${ThreadFixtures.validTeam}"
    val request = FakeRequest("GET", path).withHeaders("Authorization" -> "Bearer token").withBody(())

    "return 200 with the thread summaries" in {
      val result = happyPathController.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam)(request)
      status(result) mustBe Status.OK
      contentAsJson(result) mustBe ThreadFixtures.threadSummaries
    }

    "return 200 with an empty list when there are no threads" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def getAllThreadsForUser(pid: String, team: String)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasNoSummaries)
        }
      )
      val result = controller.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam)(request)
      status(result) mustBe Status.OK
      contentAsJson(result) mustBe Json.arr()
    }

    "return 404 when IPaaS cannot find the pid or team" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def getAllThreadsForUser(pid: String, team: String)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasNotFound)
        }
      )
      val result = controller.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam)(request)
      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Pid or team not found"))
    }

    "return 400 when IPaaS rejects the pid or team" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def getAllThreadsForUser(pid: String, team: String)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasBadRequest)
        }
      )
      val result = controller.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam)(request)
      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid pid or team"))
    }

    "return 400 without calling IPaaS when the team is invalid" in
      List("", " ", "{{team}}", "Child/Benefit", "../staff").foreach { badTeam =>
        val result = happyPathController.getAllThreadsForUser(ThreadFixtures.validPid, badTeam)(request)
        status(result) mustBe Status.BAD_REQUEST
        contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid team"))
      }

    "return 400 without calling IPaaS when the pid is invalid" in
      List("", " ", "{{pid}}", "AB/C").foreach { badPid =>
        val result = happyPathController.getAllThreadsForUser(badPid, ThreadFixtures.validTeam)(request)
        status(result) mustBe Status.BAD_REQUEST
        contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid pid"))
      }

    "return 500 when IPaaS fails" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def getAllThreadsForUser(pid: String, team: String)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasServerError)
        }
      )
      val result = controller.getAllThreadsForUser(ThreadFixtures.validPid, ThreadFixtures.validTeam)(request)
      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return a 500 if the Future of the IpaasServiceAlgebra call fails" in {
      val controller = new ThreadController(
        cc,
        authAction,
        new IPaaSServiceStub {
          override def getThreadDetails(threadReference: ThreadReference)(using
            hc: HeaderCarrier,
            ex: ExecutionContext
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.failed(new RuntimeException(errorMessage))
        }
      )

      val result = controller.getThread(ThreadFixtures.validReference)(request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse(errorMessage, Some(500)))
    }
  }
}
