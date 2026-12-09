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

import com.nimbusds.jwt.JWTClaimsSet
import play.api.mvc.ControllerComponents
import play.api.test.Helpers.stubControllerComponents
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.ThreadFixtures
import uk.gov.hmrc.sdecstrideapi.config.SecurityConfigAlgebra
import uk.gov.hmrc.sdecstrideapi.infrastructure.TokenValidator
import uk.gov.hmrc.sdecstrideapi.model.{FileMetaData, StaffAccessDetails, ThreadReference}
import uk.gov.hmrc.sdecstrideapi.service.IpaasServiceAlgebra

import java.util.Date
import scala.concurrent.Future
import scala.util.{Success, Try}

trait BaseSpecSupport {

  lazy val securityConfig: SecurityConfigAlgebra = new SecurityConfigAlgebra() {
    override val bypassSecurityCheck: Boolean = true
  }

  lazy val cc: ControllerComponents = stubControllerComponents()

  val jwtValidator: TokenValidator = new TokenValidator {
    private lazy val builder = new JWTClaimsSet.Builder()

    override def validate(token: String): Try[JWTClaimsSet] = {

      val claimsSet = builder
        .subject("joe")
        .expirationTime(new Date(1300819380 * 1000L))
        .claim("http://example.com/is_root", true)
        .build()

      Success(claimsSet)
    }

    override def getClaims: JWTClaimsSet =
      builder.build()

  }

  class IPaaSServiceStub() extends IpaasServiceAlgebra {

    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      Future.successful(ThreadFixtures.ipaasThreadDetailsFound)

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      Future.successful(ThreadFixtures.ipaasStaffAccessFound)

    override def createMetaData(thread: String, metaData: FileMetaData)(using
      hc: HeaderCarrier
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      Future.successful(ThreadFixtures.ipaasCreatedFileMetaData)
  }

}
