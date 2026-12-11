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
import uk.gov.hmrc.sdecstrideapi.infrastructure.AuthenticatedActionBuilder

import scala.concurrent.ExecutionContext.Implicits.global

class FileMetaDataControllerSpec extends AnyWordSpec with Matchers with BaseSpecSupport {
  lazy val iPaaSService = new IPaaSServiceStub()
  lazy val jwtValidator = new TokenValidatorStub(true)
  lazy val authAction   =
    new AuthenticatedActionBuilder(
      cc,
      jwtValidator,
      securityConfig
    )

  lazy val threadId = "THREAD001"
  lazy val url: String = s"/api/v1/thread/$threadId/file-meta-data"

  val controller = new FileMetaDataController(cc, authAction, iPaaSService)

  "POST file meta-data" must {
    "return CREATED when a valid POST request is received" in {
      val metadata = Json.obj(
        "filename"  -> "file.txt",
        "filesize"  -> 1234456,
        "filetype"  -> "text/txt",
        "objectKey" -> "/uploads/{thread-ref}/file.txt",
        "etag"      -> "4f8894d7eae7cc9c686872c5da5b3e98",
        "s3Bucket"  -> "bucket123"
      )

      val postRequest = FakeRequest("POST", url)
        .withHeaders("Content-Type" -> "application/json")
        .withJsonBody(metadata)

      val result = call(controller.postFileMetaData(threadId), postRequest)

      status(result) mustBe Status.CREATED
    }
    "return BAD REQUEST when an invalid POST request is received" in {
      val metadata = Json.obj(
        "filename"  -> "file.txt",
        "filesize"  -> 1234456,
        "filetype"  -> "text/txt",
        "objectKey" -> "/uploads/{thread-ref}/file.txt"
      )

      val postRequest = FakeRequest("POST", url)
        .withHeaders("Content-Type" -> "application/json")
        .withJsonBody(metadata)

      val result = call(controller.postFileMetaData(threadId), postRequest)

      status(result) mustBe Status.BAD_REQUEST
    }
  }
}
