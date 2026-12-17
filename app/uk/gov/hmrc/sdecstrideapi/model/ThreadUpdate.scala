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

package uk.gov.hmrc.sdecstrideapi.model

import play.api.libs.json.*

import java.time.LocalDate
import scala.util.Try

final case class RequestedBy(day: Int, month: Int, year: Int)

object RequestedBy {
  private val reads: Reads[RequestedBy] =
    Json
      .reads[RequestedBy]
      .filter(JsonValidationError("error.invalid.date"))(r => Try(LocalDate.of(r.year, r.month, r.day)).isSuccess)
      .filter(JsonValidationError("error.date.in.past"))(r =>
        Try(LocalDate.of(r.year, r.month, r.day)).map(date => !date.isBefore(LocalDate.now())).getOrElse(false)
      )

  given format: OFormat[RequestedBy] = OFormat(reads, Json.writes[RequestedBy])
}

enum ThreadStatus {
  case RESOLVED
}

object ThreadStatus {
  given Format[ThreadStatus] = Format(
    Reads {
      case JsString(str) =>
        Try(ThreadStatus.valueOf(str))
          .map(JsSuccess(_))
          .getOrElse(JsError(s"Invalid thread status: $str, can only update thread to status RESOLVED"))
      case _ => JsError(s"Invalid thread status. Expected status RESOLVED or no status")
    },
    Writes(status => JsString(status.toString))
  )
}

final case class ThreadUpdate(
  firstName:      Option[String],
  surname:        Option[String],
  email:          Option[String],
  mobile:         Option[String],
  nino:           Option[String],
  caseReference:  Option[String],
  status:         Option[ThreadStatus],
  requestedItems: List[String],
  message:        String,
  requestedBy:    RequestedBy
)

object ThreadUpdate {
  private val reads: Reads[ThreadUpdate] =
    Json
      .reads[ThreadUpdate]
      .filter(JsonValidationError("error.message.empty"))(_.message.trim.nonEmpty)

  given format: OFormat[ThreadUpdate] = OFormat(reads, Json.writes[ThreadUpdate])
}
