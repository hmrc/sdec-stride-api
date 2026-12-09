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

import jakarta.inject.{Inject, Singleton}
import play.api.libs.json.{JsValue, Json}
import play.api.mvc.{Action, AnyContent, ControllerComponents}
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController
import uk.gov.hmrc.sdecstrideapi.infrastructure.AuthenticatedActionBuilder
import uk.gov.hmrc.sdecstrideapi.model.CreateThreadRequest
import uk.gov.hmrc.sdecstrideapi.model.{SdecErrorResponse, ThreadReference, WorkspaceQuery}
import uk.gov.hmrc.sdecstrideapi.service.IpaasServiceAlgebra
import uk.gov.hmrc.sdecstrideapi.util.implicits.RequestSyntax.*
import uk.gov.hmrc.sdecstrideapi.util.implicits.ResponseSyntax.withResponseHandling

import scala.concurrent.{ExecutionContext, Future}

@Singleton
class ThreadController @Inject() (
  cc:           ControllerComponents,
  authAction:   AuthenticatedActionBuilder,
  ipaasService: IpaasServiceAlgebra
)(using ExecutionContext)
    extends BackendController(cc) {

  def requestAccess: Action[AnyContent] = Action(Ok)

  def getThread(threadReference: String): Action[Unit] =
    authAction.asyncWithoutBody { request =>
      given HeaderCarrier = hc(request)

      ThreadReference.from(threadReference) match {
        case Left(error) =>
          Future.successful(BadRequest(Json.toJson(SdecErrorResponse(error))))
        case Right(validReference) =>
          ipaasService.getThreadDetails(validReference).withResponseHandling()
      }
    }

  def createThread: Action[JsValue] =
    authAction.async { request =>
      given HeaderCarrier = hc(request)

      request.bodyAs[CreateThreadRequest] match {
        case Left(_) =>
          Future.successful(BadRequest(Json.toJson(SdecErrorResponse("Incompatible payload sent"))))
        case Right(createThreadRequest) =>
          ipaasService.createThread(createThreadRequest).withResponseHandling()
      }
    }

  def updateThread(threadReference: String): Action[JsValue] =
    authAction.async { request =>
      given HeaderCarrier = hc(request)

      ThreadReference.from(threadReference) match {
        case Left(error) =>
          Future.successful(BadRequest(Json.toJson(SdecErrorResponse(error))))
        case Right(validReference) =>
          request.bodyAs[ThreadUpdate] match {
            case Left(_) =>
              Future.successful(BadRequest(Json.toJson(SdecErrorResponse("Invalid request body"))))
            case Right(threadUpdate) =>
              ipaasService
                .updateThread(validReference, threadUpdate)
                .map(toUpdateResult(_))
                .recover { e =>
                  logger.error(s"Unexpected error updating thread: ${e.getClass.getSimpleName}")
                  InternalServerError(Json.toJson(SdecErrorResponse("unexpected error")))
                }
          }
      }

    }

  def getAllThreadsForUser(pid: String, team: String): Action[Unit] =
    authAction.asyncWithoutBody { request =>
      given HeaderCarrier = hc(request)

      WorkspaceQuery.from(pid, team) match {
        case Left(error) =>
          Future.successful(BadRequest(Json.toJson(SdecErrorResponse(error))))
        case Right(query) =>
          ipaasService.getAllThreadsForUser(query.pid, query.team).flatMap {
            case Left(upstreamError) if upstreamError.statusCode == NOT_FOUND =>
              Future.successful(NotFound(Json.toJson(SdecErrorResponse("Pid or team not found"))))
            case Left(upstreamError) if upstreamError.statusCode == BAD_REQUEST =>
              Future.successful(BadRequest(Json.toJson(SdecErrorResponse("Invalid pid or team"))))
            case response =>
              Future.successful(response).withResponseHandling()
          }
      }
    }

  private def toUpdateResult(response: Either[UpstreamErrorResponse, HttpResponse])(using HeaderCarrier): Result =
    response match {
      case Right(httpResponse) =>
        if httpResponse.body.isEmpty then Ok else Ok(httpResponse.json)
      case Left(upstream) if upstream.statusCode == NOT_FOUND =>
        NotFound(Json.toJson(SdecErrorResponse("Thread not found")))
      case Left(upstream) if upstream.statusCode == BAD_REQUEST =>
        BadRequest(Json.toJson(SdecErrorResponse("Invalid request")))
      case Left(upstream) =>
        logger.error(s"IPaaS thread update failed with status ${upstream.statusCode}")
        InternalServerError(Json.toJson(SdecErrorResponse("Unable to update thread", Some(upstream.statusCode))))
    }
}
