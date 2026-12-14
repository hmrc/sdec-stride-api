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

import org.scalatest.EitherValues
import org.scalatest.concurrent.Futures.whenReady
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.concurrent.ScalaFutures.convertScalaFuture
import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.http.Status
import uk.gov.hmrc.http.{HeaderCarrier, HttpResponse, UpstreamErrorResponse}
import uk.gov.hmrc.sdecstrideapi.connector.IpaasConnectorAlgebra
import uk.gov.hmrc.sdecstrideapi.model.StaffAccessRole.SDEC_VCSO_FileExchange_User
import uk.gov.hmrc.sdecstrideapi.model.{CreateThreadRequest, FileMetaData, RequestedBy, StaffAccessDetails, ThreadReference, ThreadUpdate}

import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.{ExecutionContext, Future}

class IpaasServiceSpec extends AnyWordSpec with Matchers with ScalaFutures with EitherValues {

  given HeaderCarrier = HeaderCarrier()

  private val ipaasResponse = HttpResponse(200)

  private val ipaasConnector = new IpaasConnectorAlgebra {
    override def getThreadDetails(threadReference: ThreadReference)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(Right(ipaasResponse))

    override def updateThread(threadReference: ThreadReference, threadUpdate: ThreadUpdate)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(Right(ipaasResponse))

    override def createThread(createThreadRequest: CreateThreadRequest)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

    override def getAllThreadsForUser(pid: String, team: String)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(Right(ipaasResponse))

    override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
      fail("Unexpected call to createOrUpdateStaffAccess method")

    override def createFileMetaData(threadRef: String, metaData: FileMetaData)(using
      hc: HeaderCarrier,
      ex: ExecutionContext
    ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createFileMetaData method")
  }

  val underTest = new IpaasService(ipaasConnector)

  "getThreadDetails" must {
    "facilitate a call to Ipaas to get thread details" in {

      val threadReference = ThreadReference("THREAD123456AA")

      underTest.getThreadDetails(threadReference).futureValue mustBe Right(ipaasResponse)
    }
  }

  "getAllThreadsForUser" must {
    "facilitate a call to Ipaas to get thread summaries" in {
      underTest.getAllThreadsForUser("ABC123", "Child_Benefit").futureValue mustBe Right(ipaasResponse)
    }
  }

  "createThread" must {
    val ipaasConnector = new IpaasConnectorAlgebra {
      override def getThreadDetails(threadReference: ThreadReference)(using
        hc: HeaderCarrier,
        ex: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

      override def createThread(createThreadRequest: CreateThreadRequest)(using
        hc: HeaderCarrier,
        ex: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] = Future.successful(Right(ipaasResponse))

      override def updateThread(
        threadReference: ThreadReference,
        threadUpdate:    ThreadUpdate
      )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        fail("Unexpected call to updateThread method")

      override def getAllThreadsForUser(pid: String, team: String)(using
        hc: HeaderCarrier,
        ex: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        fail("Unexpected call to getAllThreadsForUser method")

      override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
        hc: HeaderCarrier,
        ex: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        fail("Unexpected call to createOrUpdateStaffAccess method")

      override def createFileMetaData(threadRef: String, metaData: FileMetaData)(using
        hc: HeaderCarrier,
        ex: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] = ???
    }

    val underTest = new IpaasService(ipaasConnector)

    "facilitate a call to Ipaas to create a new thread" in {

      val createThreadRequest = CreateThreadRequest("pid1", "team1")

      underTest.createThread(createThreadRequest).futureValue mustBe Right(ipaasResponse)
    }
  }

  "updateThread" must {
    "facilitate a call to Ipaas to update the thread" in {
      val threadReference = ThreadReference("THREAD123456AA")
      val update = ThreadUpdate(None, None, None, None, None, None, List("Item A"), "Hello", RequestedBy(15, 3, 2025))

      underTest.updateThread(threadReference, update).futureValue mustBe Right(ipaasResponse)
    }
  }

  "updateStaffAccessDetails" must {

    val ipaasConnector = new IpaasConnectorAlgebra {
      override def getThreadDetails(threadReference: ThreadReference)(using
        hc: HeaderCarrier,
        ec: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

      override def createThread(createThreadRequest: CreateThreadRequest)(using
        hc: HeaderCarrier,
        ec: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

      override def updateThread(
        threadReference: ThreadReference,
        threadUpdate:    ThreadUpdate
      )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        fail("Unexpected call to updateThread method")

      override def getAllThreadsForUser(pid: String, team: String)(using
        hc: HeaderCarrier,
        ec: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        fail("Unexpected call to getAllThreadsForUser method")

      override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
        hc: HeaderCarrier,
        ec: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        Future.successful(Right(ipaasResponse))

      override def createFileMetaData(threadRef: String, metaData: FileMetaData)(using
        hc: HeaderCarrier,
        ec: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] = ???
    }

    val underTest = new IpaasService(ipaasConnector)

    "facilitate a call to Ipaas to update staff access details" in {

      val staffAccessDetails = StaffAccessDetails(
        pid = "12345678",
        fullName = "Test User",
        emailAddress = "test.user@example.com",
        defaultRole = SDEC_VCSO_FileExchange_User,
        allRoles = List(SDEC_VCSO_FileExchange_User)
      )

      underTest.createOrUpdateStaffAccess(staffAccessDetails).futureValue mustBe Right(ipaasResponse)
    }
  }

  "createMetaData" must {
    val ipaasConnector = new IpaasConnectorAlgebra {
      override def createOrUpdateStaffAccess(staffAccessDetails: StaffAccessDetails)(using
        hc: HeaderCarrier,
        ec: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createOrUpdateStaffAccess method")

      override def createThread(createThreadRequest: CreateThreadRequest)(using
        hc: HeaderCarrier,
        ec: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to createThread method")

      override def updateThread(
                                 threadReference: ThreadReference,
                                 threadUpdate: ThreadUpdate
                               )(using hc: HeaderCarrier, ec: ExecutionContext): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        fail("Unexpected call to updateThread method")

      override def getThreadDetails(threadReference: ThreadReference)(using
        hc: HeaderCarrier,
        ec: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getThreadDetails method")

      override def createFileMetaData(threadRef: String, metaData: FileMetaData)(using
        hc: HeaderCarrier,
        ec: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] =
        val created = HttpResponse(201)
        Future.successful(Right(created))

      override def getAllThreadsForUser(pid: String, team: String)(using
        hc: HeaderCarrier,
        ec: ExecutionContext
      ): Future[Either[UpstreamErrorResponse, HttpResponse]] = fail("Unexpected call to getAllThreadsForUser method")
    }

    val sut = new IpaasService(ipaasConnector)
    "return created when details are correct" in {
      val metaData = FileMetaData(
        filename = "file.txt",
        filesize = 123456,
        filetype = "text/txt",
        objectKey = "/uploads/file.txt",
        etag = "12345",
        s3Bucket = "bucket"
      )

      val result = sut.createMetaData("threadid", metaData)

      whenReady(result) { r =>
        r.isRight mustBe true
        r.value.status mustBe Status.CREATED
      }
    }
  }

}
