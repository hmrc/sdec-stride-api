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

import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.config.AppConfigAlgebra
import uk.gov.hmrc.sdecstrideapi.model.{CreateThreadRequest, ThreadReference}
import uk.gov.hmrc.sdecstrideapi.util.RequestAwareLogger

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

trait IpaasConnectorAlgebra {
  def getThreadDetails(
    threadReference: ThreadReference
  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]]

  def postCreateThread(
                        createThreadRequest: CreateThreadRequest
                      )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]]
}
class IpaasConnector @Inject() (ipaaSClient: IpaasClientAlgebra, appConfig: AppConfigAlgebra)(using
  ec: ExecutionContext
) extends IpaasConnectorAlgebra {

  private val logger = new RequestAwareLogger(this.getClass)

  def getThreadDetails(
    threadReference: ThreadReference
  )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] = {

    val path = s"${appConfig.iPaasGetThreadDetailsBaseUrl}/api/v1/thread/${threadReference.value}"
    ipaaSClient.get(s"$path").recover { e =>
      logger.error(e.getMessage)
      Right(HttpResponse(500))
    }
  }

  def postCreateThread(
                        createThreadRequest: CreateThreadRequest
                      )(using hc: HeaderCarrier): Future[Either[UpstreamErrorResponse, HttpResponse]] = {

    val path = s"${appConfig.iPaasGetThreadDetailsBaseUrl}/api/v1/thread"
    ipaaSClient.post(s"$path", createThreadRequest).recover { e =>
      logger.error(e.getMessage)
      Right(HttpResponse(500))
    }
  }
}
