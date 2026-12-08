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

package uk.gov.hmrc.sdecstrideapi.connector

import jakarta.inject.{Inject, Singleton}
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.config.IpaasConfigAlgebra
import uk.gov.hmrc.sdecstrideapi.model.{StaffAccessDetails, ThreadReference}

import scala.concurrent.Future

trait IpaasConnectorAlgebra {
  def createOrUpdateStaffAccess(
    staffAccessDetails: StaffAccessDetails
  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]]

  def getThreadDetails(
    threadReference: ThreadReference
  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]]

  def getAllThreadsForUser(pid: String, team: String)(using
    hc: HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, HttpResponse]]
}

@Singleton
class IpaasConnector @Inject() (ipaaSClient: IpaasClientAlgebra, config: IpaasConfigAlgebra)
    extends IpaasConnectorAlgebra {

  def getThreadDetails(
    threadReference: ThreadReference
  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] = {

    val path = s"${config.ipaasBaseUrl}/api/v1/thread/${threadReference.value}"
    ipaaSClient.get(s"$path")
  }

  def createOrUpdateStaffAccess(
    staffAccessDetails: StaffAccessDetails
  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] = {

    val path = s"${config.ipaasBaseUrl}/api/v1/staff"
    ipaaSClient.put(s"$path", staffAccessDetails)
  }

  def getAllThreadsForUser(pid: String, team: String)(using
    hc: HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, HttpResponse]] = {

    val path = s"${appConfig.iPaasGetThreadDetailsBaseUrl}/api/v1/thread/pid/$pid/team/$team"
    ipaaSClient.get(s"$path").recover { e =>
      logger.error(e.getMessage)
      Right(HttpResponse(500))
    }
  }
}
