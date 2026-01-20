package com.example.backend

import com.twitter.finagle.{Http, Service}
import com.twitter.finagle.http.{Request, Response, Status, Method}
import com.twitter.util.{Await, Future}
import com.twitter.server.TwitterServer
import io.circe.syntax._
import io.circe.parser._
import com.example.shared._
import cats.effect.IO
import cats.effect.unsafe.implicits.global

object Server extends TwitterServer {
  private val documentService = new DocumentService()
  private val calendarService = new CalendarService()

  private val service = new Service[Request, Response] {
    def apply(req: Request): Future[Response] = {
      val response = Response(req.version, Status.Ok)
      
      // CORS headers
      response.headerMap.add("Access-Control-Allow-Origin", "*")
      response.headerMap.add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
      response.headerMap.add("Access-Control-Allow-Headers", "Content-Type")
      
      if (req.method == Method.Options) {
        return Future.value(response)
      }

      try {
        handleRequest(req, response)
        response.headerMap.add("Content-Type", "application/json")
        Future.value(response)
      } catch {
        case e: Exception =>
          e.printStackTrace()
          response.status = Status.InternalServerError
          response.contentString = ApiResponse[String](
            success = false, 
            data = None, 
            error = Some(s"Internal server error: ${e.getMessage}")
          ).asJson.noSpaces
          Future.value(response)
      }
    }
  }

  private def handleRequest(req: Request, response: Response): Unit = {
    (req.method, req.path) match {
      // Document endpoints
      case (Method.Get, "/api/documents") =>
        handleGetAllDocuments(response)
        
      case (Method.Get, path) if path.startsWith("/api/documents/") =>
        val id = path.stripPrefix("/api/documents/")
        handleGetDocument(id, response)
        
      case (Method.Post, "/api/documents") =>
        handleCreateDocument(req, response)

      case (Method.Put, path) if path.startsWith("/api/documents/") =>
        val id = path.stripPrefix("/api/documents/")
        handleUpdateDocument(id, req, response)

      case (Method.Delete, path) if path.startsWith("/api/documents/") =>
        val id = path.stripPrefix("/api/documents/")
        handleDeleteDocument(id, response)

      // Calendar endpoints
      case (Method.Get, "/api/events") =>
        handleGetAllEvents(response)

      case (Method.Get, "/api/events/upcoming") =>
        handleGetUpcomingEvents(response)
        
      case (Method.Get, path) if path.startsWith("/api/events/") =>
        val id = path.stripPrefix("/api/events/")
        handleGetEvent(id, response)
        
      case (Method.Post, "/api/events") =>
        handleCreateEvent(req, response)

      case (Method.Delete, path) if path.startsWith("/api/events/") =>
        val id = path.stripPrefix("/api/events/")
        handleDeleteEvent(id, response)
        
      case _ =>
        response.status = Status.NotFound
        response.contentString = ApiResponse[String](
          success = false, 
          data = None, 
          error = Some("Endpoint not found")
        ).asJson.noSpaces
    }
  }

  // Document handlers
  private def handleGetAllDocuments(response: Response): Unit = {
    val docs = documentService.getAll().unsafeRunSync()
    response.contentString = ApiResponse(success = true, data = Some(docs), error = None).asJson.noSpaces
  }

  private def handleGetDocument(id: String, response: Response): Unit = {
    documentService.get(id).unsafeRunSync() match {
      case Some(doc) =>
        response.contentString = ApiResponse(success = true, data = Some(doc), error = None).asJson.noSpaces
      case None =>
        response.status = Status.NotFound
        response.contentString = ApiResponse[Document](
          success = false, 
          data = None, 
          error = Some("Document not found")
        ).asJson.noSpaces
    }
  }

  private def handleCreateDocument(req: Request, response: Response): Unit = {
    decode[CreateDocumentRequest](req.contentString) match {
      case Right(createReq) =>
        val doc = documentService.create(createReq).unsafeRunSync()
        response.status = Status.Created
        response.contentString = ApiResponse(success = true, data = Some(doc), error = None).asJson.noSpaces
      case Left(err) =>
        response.status = Status.BadRequest
        response.contentString = ApiResponse[Document](
          success = false, 
          data = None, 
          error = Some(s"Invalid request: ${err.getMessage}")
        ).asJson.noSpaces
    }
  }

  private def handleUpdateDocument(id: String, req: Request, response: Response): Unit = {
    decode[CreateDocumentRequest](req.contentString) match {
      case Right(updateReq) =>
        documentService.update(id, updateReq).unsafeRunSync() match {
          case Some(doc) =>
            response.contentString = ApiResponse(success = true, data = Some(doc), error = None).asJson.noSpaces
          case None =>
            response.status = Status.NotFound
            response.contentString = ApiResponse[Document](
              success = false, 
              data = None, 
              error = Some("Document not found")
            ).asJson.noSpaces
        }
      case Left(err) =>
        response.status = Status.BadRequest
        response.contentString = ApiResponse[Document](
          success = false, 
          data = None, 
          error = Some(s"Invalid request: ${err.getMessage}")
        ).asJson.noSpaces
    }
  }

  private def handleDeleteDocument(id: String, response: Response): Unit = {
    if (documentService.delete(id).unsafeRunSync()) {
      response.contentString = ApiResponse(success = true, data = Some("Deleted"), error = None).asJson.noSpaces
    } else {
      response.status = Status.NotFound
      response.contentString = ApiResponse[String](
        success = false, 
        data = None, 
        error = Some("Document not found")
      ).asJson.noSpaces
    }
  }

  // Event handlers
  private def handleGetAllEvents(response: Response): Unit = {
    val events = calendarService.getAll().unsafeRunSync()
    response.contentString = ApiResponse(success = true, data = Some(events), error = None).asJson.noSpaces
  }

  private def handleGetUpcomingEvents(response: Response): Unit = {
    val events = calendarService.getUpcomingEvents().unsafeRunSync()
    response.contentString = ApiResponse(success = true, data = Some(events), error = None).asJson.noSpaces
  }

  private def handleGetEvent(id: String, response: Response): Unit = {
    calendarService.get(id).unsafeRunSync() match {
      case Some(event) =>
        response.contentString = ApiResponse(success = true, data = Some(event), error = None).asJson.noSpaces
      case None =>
        response.status = Status.NotFound
        response.contentString = ApiResponse[CalendarEvent](
          success = false, 
          data = None, 
          error = Some("Event not found")
        ).asJson.noSpaces
    }
  }

  private def handleCreateEvent(req: Request, response: Response): Unit = {
    decode[CreateEventRequest](req.contentString) match {
      case Right(createReq) =>
        val event = calendarService.create(createReq).unsafeRunSync()
        response.status = Status.Created
        response.contentString = ApiResponse(success = true, data = Some(event), error = None).asJson.noSpaces
      case Left(err) =>
        response.status = Status.BadRequest
        response.contentString = ApiResponse[CalendarEvent](
          success = false, 
          data = None, 
          error = Some(s"Invalid request: ${err.getMessage}")
        ).asJson.noSpaces
    }
  }

  private def handleDeleteEvent(id: String, response: Response): Unit = {
    if (calendarService.delete(id).unsafeRunSync()) {
      response.contentString = ApiResponse(success = true, data = Some("Deleted"), error = None).asJson.noSpaces
    } else {
      response.status = Status.NotFound
      response.contentString = ApiResponse[String](
        success = false, 
        data = None, 
        error = Some("Event not found")
      ).asJson.noSpaces
    }
  }

  def main(): Unit = {
    println("Initializing database...")
    Database.init().unsafeRunSync()
    
    val server = Http.server
      .withLabel("personal-manager")
      .serve(s":${Config.Server.port}", service)
      
    println(s"Server started on http://${Config.Server.host}:${Config.Server.port}")
    
    try {
      Await.ready(server)
    } catch {
      case _: InterruptedException =>
        println("Server shutting down gracefully...")
    }
  }
}