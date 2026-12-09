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

package uk.gov.hmrc.sdecstrideapi

import play.api.libs.json.{JsArray, JsObject, JsValue, Json}
import uk.gov.hmrc.http.{HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.model.{FileMetaData, ThreadReference}

object ThreadFixtures {

  val validReference:   String          = "THREAD1000AA11"
  val invalidReference: String          = "bad-ref"
  val validPid:         String          = "ABC123"
  val validTeam:        String          = "Child_Benefit"
  val threadReference:  ThreadReference = ThreadReference(validReference)

  val threadDetails: JsObject = Json.obj("threadReference" -> validReference)
  val staffAccess:   JsObject = Json.obj("staffAccess" -> "accessible")

  val errorMessage               = "The future failed"
  val unprocessableEntityMessage = "some specific error"

  val threadSummaries: JsArray = Json.arr(
    Json.obj(
      "reference"     -> "KL897865432211",
      "caseReference" -> "CASE-1234",
      "contactName"   -> "Jane Smith",
      "status"        -> "Active",
      "lastReplyDate" -> "2026-10-20",
      "deadline"      -> "2026-10-30",
      "contactStatus" -> "Overdue reply"
    )
  )

  val validFileMetaData: FileMetaData = FileMetaData(
    filename = "driving_licence",
    filesize = 1024,
    filetype = ".pdf",
    objectKey = "object001",
    etag = "etag001",
    s3Bucket = "bucket001"
  )

  val validFileMetaDataJson: JsValue = Json.toJson(validFileMetaData)

  val validUpdate: JsObject = Json.obj(
    "firstName"      -> "Alice",
    "surname"        -> "Johnson",
    "email"          -> "alice.johnson@example.com",
    "requestedItems" -> Json.arr("Item A", "Item B"),
    "message"        -> "Please provide the requested documents.",
    "requestedBy"    -> Json.obj("day" -> 15, "month" -> 3, "year" -> 2025)
  )

  val ipaasThreadDetailsFound: Either[UpstreamErrorResponse, HttpResponse] = Right(
    HttpResponse(200, threadDetails.toString)
  )

  val ipaasStaffAccessFound: Either[UpstreamErrorResponse, HttpResponse] = Right(
    HttpResponse(200, threadDetails.toString)
  )
  val ipaasNotFound:       Either[UpstreamErrorResponse, HttpResponse] = Left(UpstreamErrorResponse("not found", 404))
  val ipaasServerError:    Either[UpstreamErrorResponse, HttpResponse] = Left(UpstreamErrorResponse("boom", 500))
  val ipaasSummariesFound: Either[UpstreamErrorResponse, HttpResponse] = Right(
    HttpResponse(200, threadSummaries.toString)
  )
  val ipaasNoSummaries: Either[UpstreamErrorResponse, HttpResponse] = Right(HttpResponse(200, "[]"))
  val ipaasBadRequest:  Either[UpstreamErrorResponse, HttpResponse] = Left(UpstreamErrorResponse("bad request", 400))
  val ipaasUnprocessableEntity: Either[UpstreamErrorResponse, HttpResponse] = Left(
    UpstreamErrorResponse(unprocessableEntityMessage, 422)
  )

  val ipaasCreatedFileMetaData: Either[UpstreamErrorResponse, HttpResponse] =
    Right(HttpResponse(201, ""))

}
