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

package uk.gov.hmrc.sdecstrideapi.infrastructure

import com.nimbusds.jwt.JWTClaimsSet
import jakarta.inject.{Inject, Singleton}
import play.api.libs.json.{JsValue, Json}
import play.api.mvc.*
import uk.gov.hmrc.sdecstrideapi.config.SecurityConfigAlgebra
import uk.gov.hmrc.sdecstrideapi.model.SdecErrorResponse

import scala.concurrent.Future

@Singleton
class AuthenticatedActionBuilder @Inject() (
  cc:             ControllerComponents,
  jwtValidator:   TokenValidator,
  securityConfig: SecurityConfigAlgebra
) extends AbstractController(cc)
    with AuthenticatedActionBuilderAlgebra {

  override def asyncWithoutBody(
    block: AuthenticatedRequest[Unit] => Future[Result]
  ): Action[Unit] =
    authenticated(cc.parsers.empty)(block)

  override def async(
    block: AuthenticatedRequest[JsValue] => Future[Result]
  ): Action[JsValue] =
    authenticated(cc.parsers.tolerantJson)(block)

  private def authenticated[A](parser: BodyParser[A])(
    block: AuthenticatedRequest[A] => Future[Result]
  ): Action[A] =
    Action.async(parser) { request =>
      if securityConfig.bypassSecurityCheck then {
        block(new AuthenticatedRequest(jwtValidator.getClaims, request))
      } else {
        validateRequest(request) match {
          case Left(error)   => Future.successful(error)
          case Right(claims) => block(new AuthenticatedRequest(claims, request))
        }
      }
    }

  private def validateRequest(
    request: RequestHeader
  ): Either[Result, JWTClaimsSet] =
    for {
      token  <- extractToken(request)
      claims <- jwtValidator
                  .validate(token)
                  .toEither
                  .left
                  .map { _ =>
                    Unauthorized(
                      Json.toJson(SdecErrorResponse("Invalid bearer token"))
                    )
                  }
    } yield claims

  private def extractToken(
    requestHeader: RequestHeader
  ): Either[Result, String] =
    requestHeader.headers
      .get("Authorization")
      .map(_.stripPrefix("Bearer ").trim)
      .filter(_.nonEmpty)
      .toRight(
        Unauthorized(
          Json.obj(
            "message" -> "Bearer token not supplied"
          )
        )
      )
}
