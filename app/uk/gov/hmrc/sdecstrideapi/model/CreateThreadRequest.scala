package uk.gov.hmrc.sdecstrideapi.model

import play.api.libs.json.{Json, OFormat}

case class CreateThreadRequest(pid: String, team: String)

object CreateThreadRequest {
  given OFormat[CreateThreadRequest] = Json.format[CreateThreadRequest]
}
