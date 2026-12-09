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

package uk.gov.hmrc.sdecstrideapi.service

import jakarta.inject.Inject
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.connector.IpaasConnectorAlgebra
import uk.gov.hmrc.sdecstrideapi.model.{StaffAccessDetails, ThreadReference, ThreadUpdate}

import scala.concurrent.Future

trait IpaasServiceAlgebra {
  def getThreadDetails(threadReference: ThreadReference)(using
    hc: HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, HttpResponse]]

  def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
    hc: HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, HttpResponse]]

  def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
    hc: HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, HttpResponse]]
}

class IpaasService @Inject (ipaasConnector: IpaasConnectorAlgebra) extends IpaasServiceAlgebra {
  def getThreadDetails(
    threadReference: ThreadReference
  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
    ipaasConnector.getThreadDetails(threadReference)

  def updateThread(
    threadReference: ThreadReference,
    threadUpdate:    ThreadUpdate
  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
    ipaasConnector.updateThread(threadReference, threadUpdate)

  def createOrUpdateStaffAccess(
    staffAccessDetails: StaffAccessDetails
  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] =
    ipaasConnector.createOrUpdateStaffAccess(staffAccessDetails)
}
