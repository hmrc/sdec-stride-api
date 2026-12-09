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
import play.api.Logging
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.config.IpaasConfigAlgebra
import uk.gov.hmrc.sdecstrideapi.model.{CreateThreadRequest, FileMetaData, StaffAccessDetails, ThreadReference, ThreadUpdate}

import scala.concurrent.{ExecutionContext, Future}

trait IpaasConnectorAlgebra {
  def createOrUpdateStaffAccess(
                                 staffAccessDetails: StaffAccessDetails
                               )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]]

  def getThreadDetails(
                        threadReference: ThreadReference
                      )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]]

  def createThread(
                    createThreadRequest: CreateThreadRequest
                  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]]

  def updateThread(
                    threadReference: ThreadReference,
                    threadUpdate:    ThreadUpdate
                  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]]

  def getAllThreadsForUser(pid: String, team: String)(using
                                                      hc: HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, HttpResponse]]

  def createFileMetaData(threadRef: String, metaData: FileMetaData)(using
                                                                    hc: HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, HttpResponse]]
}

@Singleton
class IpaasConnector @Inject() (ipaaSClient: IpaasClientAlgebra, config: IpaasConfigAlgebra)(using ExecutionContext)
  extends IpaasConnectorAlgebra
    with Logging {

  def getThreadDetails(
                        threadReference: ThreadReference
                      )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] = {
    val path = s"${config.ipaasBaseUrl}/api/v1/thread/${threadReference.value}"
    logger.info(s"GET threadReference: $path: $threadReference")
    ipaaSClient.get(s"$path")
  }

  override def createThread(
                             createThreadRequest: CreateThreadRequest
                           )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] = {

    val path = s"${config.ipaasBaseUrl}/api/v1/thread"
    logger.info(s"POST createThread: $path: $createThreadRequest")
    ipaaSClient.post(s"$path", createThreadRequest)
  }

  def createOrUpdateStaffAccess(
                                 staffAccessDetails: StaffAccessDetails
                               )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] = {
    val path = s"${config.ipaasBaseUrl}/api/v1/staff"
    logger.info(s"PUT staff: $path: $staffAccessDetails")
    ipaaSClient.put(s"$path", staffAccessDetails)
  }

  def getAllThreadsForUser(pid: String, team: String)(using
                                                      hc: HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, HttpResponse]] = {

    val path = s"${config.ipaasBaseUrl}/api/v1/thread/pid/$pid/team/$team"
    ipaaSClient.get(s"$path")
  }

  def updateThread(
                    threadReference: ThreadReference,
                    threadUpdate:    ThreadUpdate
                  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] = {

    val path = s"${config.ipaasBaseUrl}/api/v1/thread/${threadReference.value}"
    ipaaSClient.put(path, threadUpdate)
  }

  override def createFileMetaData(
                                   threadRef: String,
                                   metaData:  FileMetaData
                                 )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] = {
    val path = s"${config.ipaasBaseUrl}/api/v1/thread/$threadRef/file-meta-data"
    logger.info(s"POST file-metadata: $path: $metaData")
    ipaaSClient.post(path, metaData)
  }

}
