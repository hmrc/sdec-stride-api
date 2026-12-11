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

package uk.gov.hmrc.sdecstrideapi.model

final case class WorkspaceQuery(pid: String, team: String)

object WorkspaceQuery {
  private val validFormat = "^[A-Za-z0-9_-]+$".r

  def from(pid: String, team: String): Either[String, WorkspaceQuery] =
    for {
      validPid  <- validate(pid, "Invalid pid")
      validTeam <- validate(team, "Invalid team")
    } yield WorkspaceQuery(validPid, validTeam)

  private def validate(value: String, error: String): Either[String, String] =
    Option(value).filter(validFormat.matches).toRight(error)
}
