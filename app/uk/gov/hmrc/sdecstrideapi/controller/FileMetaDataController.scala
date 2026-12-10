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

import jakarta.inject.{Inject, Singleton}
import play.api.Logging
import play.api.libs.json.JsValue
import play.api.mvc.Action
import play.api.mvc.ControllerComponents
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController
import uk.gov.hmrc.sdecstrideapi.infrastructure.AuthenticatedActionBuilder
import uk.gov.hmrc.sdecstrideapi.model.FileMetaData
import uk.gov.hmrc.sdecstrideapi.service.IpaasServiceAlgebra
import uk.gov.hmrc.sdecstrideapi.util.implicits.RequestSyntax.*
import uk.gov.hmrc.sdecstrideapi.util.implicits.ResponseSyntax.*

import scala.concurrent.ExecutionContext
import scala.concurrent.Future

@Singleton
class FileMetaDataController @Inject() (
  cc:           ControllerComponents,
  authAction:   AuthenticatedActionBuilder,
  ipaasService: IpaasServiceAlgebra
)(using ExecutionContext)
    extends BackendController(cc)
    with Logging {

  def postFileMetaData(threadReference: String): Action[JsValue] =
    authAction.async { request =>
      given HeaderCarrier = hc(request)

      request.bodyAs[FileMetaData] match {
        case Right(metaData) =>
          logger.info(s"POSTing file metadata for $threadReference with $metaData")
          ipaasService.createMetaData(threadReference, metaData).withResponseHandling()
        case Left(e) =>
          logger.warn(s"Failed to decode file meta-data: ${e.mkString(",")}")
          Future.successful(BadRequest(s"Malformed file metadata body: $e"))
      }
    }
}
