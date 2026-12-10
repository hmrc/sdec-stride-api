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

import com.github.tomakehurst.wiremock.client.WireMock
import com.github.tomakehurst.wiremock.client.WireMock.{aResponse, getRequestedFor, urlEqualTo, urlMatching}
import com.nimbusds.jwt.JWTClaimsSet
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.Application
import play.api.http.Status
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.Json
import play.api.mvc.Result
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.sdecstrideapi.infrastructure.TokenValidator
import uk.gov.hmrc.sdecstrideapi.model.SdecErrorResponse
import uk.gov.hmrc.sdecstrideapi.testUtil.WireMockHelper

import java.util.Date
import scala.concurrent.Future
import scala.util.{Success, Try}

class ThreadControllerItSpec extends AnyWordSpec with Matchers with WireMockHelper {

  private val jwtValidator = new TokenValidator {
    private val claimsSet: JWTClaimsSet = new JWTClaimsSet.Builder()
      .subject("joe")
      .expirationTime(new Date(1300819380 * 1000L))
      .claim("http://example.com/is_root", true)
      .build()

    override def validate(token: String): Try[JWTClaimsSet] = Success(claimsSet)

    override def getClaims: JWTClaimsSet = claimsSet
  }

  lazy val app: Application =
    GuiceApplicationBuilder()
      .overrides(
        play.api.inject.bind[TokenValidator].to(jwtValidator)
      )
      .configure(
        "microservice.services.ipaas.port" -> server.port,
        "microservice.services.auth.port"  -> server.port,
        "govOne.jwt.issuer"                -> s"http://localhost:${server.port}/",
        "govOne.jwt.jwksUrl"               -> s"http://localhost:${server.port}/.well-known/jwks.json"
      )
      .build()

  "GET /thread/:threadReference" must {
    "return 200 with the thread details when IPaaS finds the thread" in {
      val threadReference = "THREAD12345678"
      val threadDetails   = Json.obj("threadReference" -> threadReference)

      // ipaas stub
      server.stubFor(
        WireMock
          .get(urlEqualTo(s"/sdec-ipaas-stub/api/v1/thread/$threadReference"))
          .willReturn(
            aResponse()
              .withStatus(OK)
              .withHeader("Content-Type", "application/json")
              .withBody(threadDetails.toString)
          )
      )

      val request =
        FakeRequest("GET", s"/sdec-stride-api/api/v1/thread/$threadReference")
          .withHeaders("Authorization" -> "Bearer token")

      val result: Future[Result] = route(app, request).get

      status(result) mustBe Status.OK
      contentAsJson(result) mustBe threadDetails

      server.verify(
        getRequestedFor(urlEqualTo(s"/sdec-ipaas-stub/api/v1/thread/$threadReference"))
      )
    }

    "return 404 when IPaaS does not find the thread" in {
      val threadReference = "THREAD654321ZZ"

      server.stubFor(
        WireMock
          .get(urlEqualTo(s"/sdec-ipaas-stub/api/v1/thread/$threadReference"))
          .willReturn(aResponse().withStatus(NOT_FOUND))
      )

      val request =
        FakeRequest("GET", s"/sdec-stride-api/api/v1/thread/$threadReference")
          .withHeaders("Authorization" -> "Bearer token")

      val result: Future[Result] = route(app, request).get

      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Thread not found"))
    }

    "return 400 without calling IPaaS when the thread reference is badly formatted" in {
      val threadReference = "bad-ref"

      val request =
        FakeRequest("GET", s"/sdec-stride-api/api/v1/thread/$threadReference")
          .withHeaders("Authorization" -> "Bearer token")

      val result: Future[Result] = route(app, request).get

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid thread reference"))

      server.verify(
        0,
        getRequestedFor(urlEqualTo(s"/sdec-ipaas-stub/api/v1/thread/$threadReference"))
      )
    }

    "return 500 when IPaaS fails" in {
      val threadReference = "ERROR000000500"

      server.stubFor(
        WireMock
          .get(urlEqualTo(s"/sdec-ipaas-stub/api/v1/thread/$threadReference"))
          .willReturn(aResponse().withStatus(INTERNAL_SERVER_ERROR))
      )

      val request =
        FakeRequest("GET", s"/sdec-stride-api/api/v1/thread/$threadReference")
          .withHeaders("Authorization" -> "Bearer token")

      val result: Future[Result] = route(app, request).get

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return 401 if no bearer token is sent" in {
      val request = FakeRequest("GET", "/sdec-stride-api/api/v1/thread/THREAD1000AA11")

      val result: Future[Result] = route(app, request).get

      status(result) mustBe Status.UNAUTHORIZED
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Bearer token not supplied"))
    }
  }

  "GET /thread/pid/:pid/team/:team" must {
    val pid      = "ABC123"
    val team     = "Child_Benefit"
    val ipaasUrl = s"/sdec-ipaas-stub/api/v1/thread/pid/$pid/team/$team"
    val request  = FakeRequest("GET", s"/sdec-stride-api/api/v1/thread/pid/$pid/team/$team").withHeaders(
      "Authorization" -> "Bearer token"
    )

    "return 200 with the thread summaries" in {
      val summaries = Json.arr(
        Json.obj(
          "reference"     -> "ABCD12345678",
          "contactName"   -> "Jane Smith",
          "status"        -> "Active",
          "contactStatus" -> "Overdue reply"
        )
      )
      server.stubFor(
        WireMock
          .get(urlEqualTo(ipaasUrl))
          .willReturn(
            aResponse().withStatus(OK).withHeader("Content-Type", "application/json").withBody(summaries.toString)
          )
      )

      val result = route(app, request).get

      status(result) mustBe Status.OK
      contentAsJson(result) mustBe summaries
      server.verify(getRequestedFor(urlEqualTo(ipaasUrl)))
    }

    "return 200 with an empty list when IPaaS has no threads" in {
      server.stubFor(
        WireMock
          .get(urlEqualTo(ipaasUrl))
          .willReturn(
            aResponse().withStatus(OK).withHeader("Content-Type", "application/json").withBody("[]")
          )
      )

      val result = route(app, request).get

      status(result) mustBe Status.OK
      contentAsJson(result) mustBe Json.arr()
    }

    "return 400 when IPaaS rejects the pid or team" in {
      server.stubFor(WireMock.get(urlEqualTo(ipaasUrl)).willReturn(aResponse().withStatus(BAD_REQUEST)))

      val result = route(app, request).get

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid pid or team"))
    }

    "return 400 without calling IPaaS when the team is an unresolved variable" in {
      val request = FakeRequest("GET", s"/sdec-stride-api/api/v1/thread/pid/$pid/team/%7B%7Bteam%7D%7D")
        .withHeaders("Authorization" -> "Bearer token")

      val result = route(app, request).get

      status(result) mustBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Invalid team"))
      server.verify(0, getRequestedFor(urlMatching("/sdec-ipaas-stub/.*")))
    }

    "return 400 without calling IPaaS when the team is blank" in {
      val request = FakeRequest("GET", s"/sdec-stride-api/api/v1/thread/pid/$pid/team/%20")
        .withHeaders("Authorization" -> "Bearer token")

      val result = route(app, request).get

      status(result) mustBe Status.BAD_REQUEST
      server.verify(0, getRequestedFor(urlMatching("/sdec-ipaas-stub/.*")))
    }

    "return 404 when IPaaS cannot find the pid or team" in {
      server.stubFor(WireMock.get(urlEqualTo(ipaasUrl)).willReturn(aResponse().withStatus(NOT_FOUND)))

      val result = route(app, request).get

      status(result) mustBe Status.NOT_FOUND
      contentAsJson(result) mustBe Json.toJson(SdecErrorResponse("Pid or team not found"))
    }

    "return 500 when IPaaS fails" in {
      server.stubFor(WireMock.get(urlEqualTo(ipaasUrl)).willReturn(aResponse().withStatus(INTERNAL_SERVER_ERROR)))

      val result = route(app, request).get

      status(result) mustBe Status.INTERNAL_SERVER_ERROR
    }

    "return 401 if no bearer token is sent" in {
      val result = route(app, FakeRequest("GET", s"/sdec-stride-api/api/v1/thread/pid/$pid/team/$team")).get

      status(result) mustBe Status.UNAUTHORIZED
    }
  }

}
