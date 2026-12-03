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
import org.scalatest.BeforeAndAfterAll
import org.scalatest.matchers.must.Matchers.mustBe
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.http.Status
import play.api.libs.json.JsObject
import play.api.libs.json.Json
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import play.api.test.Helpers.stubControllerComponents
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures
import uk.gov.hmrc.sdecstrideapi.infrastructure.{AuthenticatedActionBuilder, TokenValidator}
import uk.gov.hmrc.sdecstrideapi.model.{StaffAccessDetails, ThreadReference}
import uk.gov.hmrc.sdecstrideapi.service.IpaasServiceAlgebra

import java.util.Date
import scala.concurrent.Future
import scala.util.{Success, Try}

class StaffControllerSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite with BeforeAndAfterAll {
  private lazy val cc = stubControllerComponents()

  private val jwtValidator = new TokenValidator {
    override def validate(token: String): Try[JWTClaimsSet] = {

      val claimsSet = new JWTClaimsSet.Builder()
        .subject("joe")
        .expirationTime(new Date(1300819380 * 1000L))
        .claim("http://example.com/is_root", true)
        .build()

      Success(claimsSet)
    }
  }

  private lazy val authAction =
    new AuthenticatedActionBuilder(
      cc,
      jwtValidator
    )

  given system: ActorSystem = ActorSystem("test-system")

  given Materializer = Materializer(system)

  val successReturningIpaasService: IpaasServiceAlgebra =
    new IpaasServiceAlgebra {
      override def getThreadDetails(threadReference: ThreadReference)(using
        hc: HeaderCarrier
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        fail("Unexpected call to getThreadDetails method")

      override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
        hc: HeaderCarrier
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        Future.successful(ThreadFixtures.ipaasStaffAccessFound)
    }

  private val controller = new StaffController(cc, authAction, successReturningIpaasService)

  val validStaffAccessDetailsJson: JsObject = Json.obj(
    "pid"          -> "123456",
    "fullName"     -> "Jane Doe",
    "emailAddress" -> "jane.doe@example.com",
    "defaultRole"  -> "SDEC_VCSO_FileExchange_User",
    "allRoles"     -> Json.arr("SDEC_VCSO_FileExchange_User", "SDEC_ChildBenefits_FileExchange_User")
  )

  val basePutRequest: FakeRequest[AnyContentAsEmpty.type] = FakeRequest("PUT", "/staff")
    .withHeaders("Content-Type" -> "application/json", "Authorization" -> "Bearer token")

  "PUT /staff" must {
    "return 200 when a thread access request is received" in {
      val request =
        basePutRequest
          .withJsonBody(validStaffAccessDetailsJson)

      val result = call(controller.createOrUpdateStaffAccess, request)

      status(result) mustBe Status.OK
    }

    "return 400 when a given json is missing pid field" in {
      val request =
        basePutRequest
          .withJsonBody(
            Json.obj(
              "fullName"     -> "Jane Doe",
              "emailAddress" -> "jane.doe@example.com",
              "defaultRole"  -> "USER",
              "allRoles"     -> "USER, ADMIN"
            )
          )

      val result = call(controller.createOrUpdateStaffAccess, request)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 when a given json is missing fullName field" in {
      val request =
        basePutRequest
          .withJsonBody(
            Json.obj(
              "pid"          -> "123456",
              "emailAddress" -> "jane.doe@example.com",
              "defaultRole"  -> "USER",
              "allRoles"     -> "USER, ADMIN"
            )
          )

      val result = call(controller.createOrUpdateStaffAccess, request)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 when a given json is missing emailAddress field" in {
      val request =
        basePutRequest
          .withJsonBody(
            Json.obj(
              "pid"         -> "123456",
              "fullName"    -> "Jane Doe",
              "defaultRole" -> "USER",
              "allRoles"    -> "USER, ADMIN"
            )
          )

      val result = call(controller.createOrUpdateStaffAccess, request)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 when a given json is missing defaultRole field" in {
      val request =
        basePutRequest
          .withJsonBody(
            Json.obj(
              "pid"          -> "123456",
              "fullName"     -> "Jane Doe",
              "emailAddress" -> "jane.doe@example.com",
              "allRoles"     -> "USER, ADMIN"
            )
          )

      val result = call(controller.createOrUpdateStaffAccess, request)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 when a given json is missing allRoles field" in {
      val request =
        basePutRequest
          .withJsonBody(
            Json.obj(
              "pid"          -> "123456",
              "fullName"     -> "Jane Doe",
              "emailAddress" -> "jane.doe@example.com",
              "defaultRole"  -> "USER"
            )
          )

      val result = call(controller.createOrUpdateStaffAccess, request)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return the same error status code that ipaas gives it" in {
      val serverErrorIpaasService: IpaasServiceAlgebra =
        new IpaasServiceAlgebra {
          override def getThreadDetails(threadReference: ThreadReference)(using
            hc: HeaderCarrier
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            fail("Unexpected call to getThreadDetails method")

          override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
            hc: HeaderCarrier
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasServerError)
        }

      val serverErrorController = new StaffController(cc, authAction, serverErrorIpaasService)

      val notFoundIpaasService: IpaasServiceAlgebra =
        new IpaasServiceAlgebra {
          override def getThreadDetails(threadReference: ThreadReference)(using
            hc: HeaderCarrier
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            fail("Unexpected call to getThreadDetails method")

          override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
            hc: HeaderCarrier
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasNotFound)
        }

      val notFoundErrorController = new StaffController(cc, authAction, notFoundIpaasService)

      val request =
        basePutRequest
          .withJsonBody(validStaffAccessDetailsJson)

      val serverErrorResult            = call(serverErrorController.createOrUpdateStaffAccess, request)
      val unprocessedEntityErrorResult = call(notFoundErrorController.createOrUpdateStaffAccess, request)

      status(serverErrorResult) mustBe Status.INTERNAL_SERVER_ERROR
      status(unprocessedEntityErrorResult) mustBe Status.NOT_FOUND
    }
  }
}
