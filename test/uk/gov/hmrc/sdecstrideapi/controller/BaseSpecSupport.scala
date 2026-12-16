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

import com.nimbusds.jwt.JWTClaimsSet
import org.apache.pekko.actor.ActorSystem
import org.apache.pekko.stream.Materializer
import org.scalatest.Assertions
import play.api.mvc.ControllerComponents
import play.api.test.Helpers.stubControllerComponents
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures
import uk.gov.hmrc.sdecstrideapi.config.SecurityConfigAlgebra
import uk.gov.hmrc.sdecstrideapi.connector.IpaasConnectorAlgebra
import uk.gov.hmrc.sdecstrideapi.infrastructure.TokenValidator
import uk.gov.hmrc.sdecstrideapi.model.{CreateThreadRequest, FileMetaData, StaffAccessDetails, ThreadReference, ThreadUpdate}
import uk.gov.hmrc.sdecstrideapi.service.IpaasServiceAlgebra

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success, Try}

trait BaseSpecSupport {
  given system: ActorSystem = ActorSystem("test-system")

  given Materializer = Materializer(system)

  lazy val securityConfig: SecurityConfigAlgebra = new SecurityConfigAlgebra() {
    override val bypassSecurityCheck: Boolean = true
  }

  lazy val cc: ControllerComponents = stubControllerComponents()

  class TokenValidatorStub(byPassAuth: Boolean) extends TokenValidator {
    private lazy val builder = new JWTClaimsSet.Builder()

    private val testClaims = builder
      .subject("test-user")
      .build()

    override def validate(token: String): Try[JWTClaimsSet] =
      if byPassAuth then {
        if token == "valid-token" then Success(testClaims)
        else Failure(new RuntimeException("Invalid token"))
      } else {
        val claimsSet = builder
          .subject("joe")
          .expirationTime(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)))
          .claim("http://example.com/is_root", true)
          .build()
        Success(claimsSet)
      }

    override def getClaims: JWTClaimsSet =
      builder.build()

  }

  class IPaaSServiceStub() extends IpaasServiceAlgebra with Assertions {

    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to getThreadDetails method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to getAllThreadsForUser method")

    override def createThread(createThreadRequest: CreateThreadRequest)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to createThread method")

    override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
      hc: HeaderCarrier,
      ec: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to updateThread method")

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to createMetaData method")
  }

  class IPaaSConnectorStub() extends IpaasConnectorAlgebra with Assertions {

    override def getThreadDetails(threadReference: ThreadReference)(using
                                                                    hc: HeaderCarrier,
                                                                    ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to getThreadDetails method")

    override def getAllThreadsForUser(pid: String, team: String)(using
                                                                 hc: HeaderCarrier,
                                                                 ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to getAllThreadsForUser method")

    override def createThread(createThreadRequest: CreateThreadRequest)(using
                                                                        hc: HeaderCarrier,
                                                                        ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to createThread method")

    override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
                                                                                            hc: HeaderCarrier,
                                                                                            ec: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to updateThread method")

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
                                                                                   hc: HeaderCarrier,
                                                                                   ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createFileMetaData(threadRef: String, metaData: FileMetaData)(using
                                                                               hc: HeaderCarrier,
                                                                               ec: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to createFileMetaData method")
  }

}
