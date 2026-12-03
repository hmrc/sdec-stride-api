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

import play.api.libs.json.JsValue
import play.api.mvc.{Action, ControllerComponents}
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController
import uk.gov.hmrc.sdecstrideapi.infrastructure.AuthenticatedActionBuilder
import uk.gov.hmrc.sdecstrideapi.model.StaffAccessDetails
import uk.gov.hmrc.sdecstrideapi.service.StaffServiceAlgebra
import uk.gov.hmrc.sdecstrideapi.util.implicits.RequestSyntax.*
import uk.gov.hmrc.sdecstrideapi.util.implicits.ResponseSyntax.*

import javax.inject.{Inject, Singleton}
import scala.concurrent.Future

@Singleton()
class StaffController @Inject() (
  cc:                 ControllerComponents,
  authAction:         AuthenticatedActionBuilder,
  staffAccessService: StaffServiceAlgebra
) extends BackendController(cc) {

  def putStaffAccessDetails: Action[JsValue] =
    authAction.async { request =>
      given HeaderCarrier = hc(request)

      request.bodyAs[StaffAccessDetails] match {
        case Right(staffAccessRequest) =>
          staffAccessService
            .putStaffAccessDetails(staffAccessRequest)
            .withResponseHandling()
        case Left(errorMessage) =>
          Future.successful(BadRequest(s"Malformed file metadata body: $errorMessage"))
      }
    }
}
