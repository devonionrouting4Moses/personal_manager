package com.example.shared

import io.circe._
import io.circe.generic.semiauto._
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// Custom encoders/decoders for LocalDateTime that work in Scala.js
object DateTimeCodecs {
  implicit val localDateTimeEncoder: Encoder[LocalDateTime] = 
    Encoder.encodeString.contramap[LocalDateTime](_.toString)
  
  implicit val localDateTimeDecoder: Decoder[LocalDateTime] = 
    Decoder.decodeString.emap { str =>
      try Right(LocalDateTime.parse(str))
      catch {
        case e: Exception => Left(s"Invalid date format: ${e.getMessage}")
      }
    }
}

import DateTimeCodecs._

// Shared domain models used by both frontend and backend

case class Document(
  id: String,
  title: String,
  content: String,
  createdAt: LocalDateTime,
  updatedAt: LocalDateTime,
  tags: List[String]
)

object Document {
  implicit val encoder: Encoder[Document] = deriveEncoder[Document]
  implicit val decoder: Decoder[Document] = deriveDecoder[Document]
}

case class CalendarEvent(
  id: String,
  title: String,
  description: String,
  startTime: LocalDateTime,
  endTime: LocalDateTime,
  location: Option[String]
)

object CalendarEvent {
  implicit val encoder: Encoder[CalendarEvent] = deriveEncoder[CalendarEvent]
  implicit val decoder: Decoder[CalendarEvent] = deriveDecoder[CalendarEvent]
}

// API Request/Response models
case class CreateDocumentRequest(
  title: String,
  content: String,
  tags: List[String]
)

object CreateDocumentRequest {
  implicit val encoder: Encoder[CreateDocumentRequest] = deriveEncoder[CreateDocumentRequest]
  implicit val decoder: Decoder[CreateDocumentRequest] = deriveDecoder[CreateDocumentRequest]
}

case class CreateEventRequest(
  title: String,
  description: String,
  startTime: LocalDateTime,
  endTime: LocalDateTime,
  location: Option[String]
)

object CreateEventRequest {
  implicit val encoder: Encoder[CreateEventRequest] = deriveEncoder[CreateEventRequest]
  implicit val decoder: Decoder[CreateEventRequest] = deriveDecoder[CreateEventRequest]
}

case class ApiResponse[T](
  success: Boolean,
  data: Option[T],
  error: Option[String]
)

object ApiResponse {
  implicit def encoder[T: Encoder]: Encoder[ApiResponse[T]] = deriveEncoder[ApiResponse[T]]
  implicit def decoder[T: Decoder]: Decoder[ApiResponse[T]] = deriveDecoder[ApiResponse[T]]
}