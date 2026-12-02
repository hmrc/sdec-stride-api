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
import play.api.libs.json.JsObject
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import play.api.test.Helpers.stubControllerComponents
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures
import uk.gov.hmrc.sdecstrideapi.model.StaffAccessDetails
import uk.gov.hmrc.sdecstrideapi.service.StaffAccessServiceAlgebra

import scala.concurrent.Future

class StaffControllerSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite with BeforeAndAfterAll {

  given system: ActorSystem = ActorSystem("test-system")

  given Materializer = Materializer(system)

  private lazy val cc = stubControllerComponents()

  val successStaffAccessService: StaffAccessServiceAlgebra =
    new StaffAccessServiceAlgebra {
      override def putStaffAccessDetails(staffAccessDetails: StaffAccessDetails)(using
        hc: HeaderCarrier
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        Future.successful(ThreadFixtures.ipaasStaffAccessFound)
    }

  private val controller = new StaffController(cc, successStaffAccessService)

  val validStaffAccessDetailsJson: JsObject = Json.obj(
    "pid"          -> "123456",
    "fullName"     -> "Jane Doe",
    "emailAddress" -> "jane.doe@example.com",
    "defaultRole"  -> "USER",
    "allRoles"     -> "USER, ADMIN"
  )

  "PUT /staff" must {
    "return 200 when a thread access request is received" in {
      val request =
        FakeRequest("PUT", "/staff")
          .withHeaders("Content-Type" -> "application/json")
          .withJsonBody(validStaffAccessDetailsJson)

      val result = call(controller.putStaffAccessDetails, request)

      status(result) mustBe Status.OK
    }

    "return 400 when a given json is missing pid field" in {
      val request =
        FakeRequest("PUT", "/staff")
          .withHeaders("Content-Type" -> "application/json")
          .withJsonBody(
            Json.obj(
              "fullName"     -> "Jane Doe",
              "emailAddress" -> "jane.doe@example.com",
              "defaultRole"  -> "USER",
              "allRoles"     -> "USER, ADMIN"
            )
          )

      val result = call(controller.putStaffAccessDetails, request)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 when a given json is missing fullName field" in {
      val request =
        FakeRequest("PUT", "/staff")
          .withHeaders("Content-Type" -> "application/json")
          .withJsonBody(
            Json.obj(
              "pid"          -> "123456",
              "emailAddress" -> "jane.doe@example.com",
              "defaultRole"  -> "USER",
              "allRoles"     -> "USER, ADMIN"
            )
          )

      val result = call(controller.putStaffAccessDetails, request)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 when a given json is missing emailAddress field" in {
      val request =
        FakeRequest("PUT", "/staff")
          .withHeaders("Content-Type" -> "application/json")
          .withJsonBody(
            Json.obj(
              "pid"         -> "123456",
              "fullName"    -> "Jane Doe",
              "defaultRole" -> "USER",
              "allRoles"    -> "USER, ADMIN"
            )
          )

      val result = call(controller.putStaffAccessDetails, request)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 when a given json is missing defaultRole field" in {
      val request =
        FakeRequest("PUT", "/staff")
          .withHeaders("Content-Type" -> "application/json")
          .withJsonBody(
            Json.obj(
              "pid"          -> "123456",
              "fullName"     -> "Jane Doe",
              "emailAddress" -> "jane.doe@example.com",
              "allRoles"     -> "USER, ADMIN"
            )
          )

      val result = call(controller.putStaffAccessDetails, request)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 400 when a given json is missing allRoles field" in {
      val request =
        FakeRequest("PUT", "/staff")
          .withHeaders("Content-Type" -> "application/json")
          .withJsonBody(
            Json.obj(
              "pid"          -> "123456",
              "fullName"     -> "Jane Doe",
              "emailAddress" -> "jane.doe@example.com",
              "defaultRole"  -> "USER"
            )
          )

      val result = call(controller.putStaffAccessDetails, request)

      status(result) mustBe Status.BAD_REQUEST
    }

    "return 500 if call to Ipaas returns a failure " in {
      val failingStaffAccessService: StaffAccessServiceAlgebra =
        new StaffAccessServiceAlgebra {
          override def putStaffAccessDetails(staffAccessDetails: StaffAccessDetails)(using
                                                                                     hc: HeaderCarrier
          ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
            Future.successful(ThreadFixtures.ipaasServerError)
        }

      val controller = new StaffController(cc, failingStaffAccessService)

      val request =
        FakeRequest("PUT", "/staff")
          .withHeaders("Content-Type" -> "application/json")
          .withJsonBody(validStaffAccessDetailsJson)

      val result = call(controller.putStaffAccessDetails, request)

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }
  }
}
