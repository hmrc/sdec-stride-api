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

package uk.gov.hmrc.sdecstrideapi

import com.google.inject.AbstractModule
import uk.gov.hmrc.sdecstrideapi.config.*
import uk.gov.hmrc.sdecstrideapi.connector.{IpaasClient, IpaasClientAlgebra, IpaasConnector, IpaasConnectorAlgebra}
import uk.gov.hmrc.sdecstrideapi.infrastructure.{AuthenticatedActionBuilder, AuthenticatedActionBuilderAlgebra, JwtValidator, TokenValidator}
import uk.gov.hmrc.sdecstrideapi.service.{IpaasService, IpaasServiceAlgebra}

import java.time.Clock

class Module extends AbstractModule {

  override def configure(): Unit = {
    bind(classOf[AppConfigAlgebra]).to(classOf[AppConfig]).asEagerSingleton()
    bind(classOf[Clock]).toInstance(Clock.systemDefaultZone)
    bind(classOf[JwtConfigAlgebra]).to(classOf[GovOneJwtConfig])
    bind(classOf[SecurityConfigAlgebra]).to(classOf[SecurityConfig])
    bind(classOf[TokenValidator]).to(classOf[JwtValidator])
    bind(classOf[AuthenticatedActionBuilderAlgebra]).to(classOf[AuthenticatedActionBuilder])
    bind(classOf[IpaasConfigAlgebra]).to(classOf[IpaasConfig])
    bind(classOf[IpaasServiceAlgebra]).to(classOf[IpaasService])
    bind(classOf[IpaasConnectorAlgebra]).to(classOf[IpaasConnector])
    bind(classOf[IpaasClientAlgebra]).to(classOf[IpaasClient])
  }

}
