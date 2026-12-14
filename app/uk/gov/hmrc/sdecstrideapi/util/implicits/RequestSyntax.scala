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

package uk.gov.hmrc.sdecstrideapi.util.implicits

import play.api.libs.json.{JsError, JsSuccess, JsValue, Reads}
import play.api.mvc.Request
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.sdecstrideapi.util.RequestAwareLogger

object RequestSyntax {
  val logger = new RequestAwareLogger(this.getClass)

  extension (request: Request[JsValue]) {
    def bodyAs[B](using hc: HeaderCarrier, reads: Reads[B]): Either[List[String], B] =
      request.body.validate[B] match {
        case JsSuccess(b, _) =>
          Right(b)
        case JsError(errors) =>
          val errorMessages = errors.map { (path, validationErrors) =>
            s"${path.toString} Errors: ${validationErrors.mkString(",")}"
          }.toList
          logger.error(errorMessages.mkString(","))
          Left(List("Malformed Request"))
      }
  }
}
