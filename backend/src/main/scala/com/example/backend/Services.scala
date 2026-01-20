package com.example.backend

import com.example.shared._
import cats.effect.IO
import cats.implicits._
import doobie._
import doobie.implicits._
import doobie.implicits.javatime._
import java.time.LocalDateTime

// ---------------------------------
// Document Service
// ---------------------------------
class DocumentService extends Repository[Document, CreateDocumentRequest] {
  
  override def create(req: CreateDocumentRequest): IO[Document] = {
    val id = generateId()
    val timestamp = now()
    val tagsJson = JsonHelper.tagsToJson(req.tags)
    val doc = Document(id, req.title, req.content, timestamp, timestamp, req.tags)
    
    val query: ConnectionIO[Document] =
      sql"""
        INSERT INTO documents (id, title, content, created_at, updated_at, tags)
        VALUES ($id, ${req.title}, ${req.content}, $timestamp, $timestamp, $tagsJson)
      """.update.run *> doc.pure[ConnectionIO]

    xa.use(query.transact(_))
  }

  override def get(id: String): IO[Option[Document]] = {
    val query: ConnectionIO[Option[Document]] =
      sql"""
        SELECT id, title, content, created_at, updated_at, tags
        FROM documents
        WHERE id = $id
      """
        .query[(String, String, String, LocalDateTime, LocalDateTime, String)]
        .option
        .map(_.map { case (id, title, content, createdAt, updatedAt, tagsJson) =>
          Document(id, title, content, createdAt, updatedAt, JsonHelper.jsonToTags(tagsJson))
        })

    xa.use(query.transact(_))
  }

  override def getAll(): IO[List[Document]] = {
    val query: ConnectionIO[List[Document]] =
      sql"""
        SELECT id, title, content, created_at, updated_at, tags
        FROM documents
        ORDER BY created_at DESC
      """
        .query[(String, String, String, LocalDateTime, LocalDateTime, String)]
        .to[List]
        .map(_.map { case (id, title, content, createdAt, updatedAt, tagsJson) =>
          Document(id, title, content, createdAt, updatedAt, JsonHelper.jsonToTags(tagsJson))
        })

    xa.use(query.transact(_))
  }

  override def delete(id: String): IO[Boolean] = {
    val query: ConnectionIO[Int] =
      sql"DELETE FROM documents WHERE id = $id".update.run

    xa.use(query.transact(_)).map(_ > 0)
  }

  def update(id: String, req: CreateDocumentRequest): IO[Option[Document]] = {
    val timestamp = now()
    val tagsJson = JsonHelper.tagsToJson(req.tags)
    
    val query: ConnectionIO[Option[Document]] =
      sql"""
        UPDATE documents
        SET title = ${req.title}, content = ${req.content}, 
            tags = $tagsJson, updated_at = $timestamp
        WHERE id = $id
      """.update.run.flatMap { rowsAffected =>
        if (rowsAffected > 0)
          sql"""
            SELECT id, title, content, created_at, updated_at, tags
            FROM documents WHERE id = $id
          """
            .query[(String, String, String, LocalDateTime, LocalDateTime, String)]
            .option
            .map(_.map { case (id, title, content, createdAt, updatedAt, tagsJson) =>
              Document(id, title, content, createdAt, updatedAt, JsonHelper.jsonToTags(tagsJson))
            })
        else
          doobie.free.connection.pure(None)
      }

    xa.use(query.transact(_))
  }
}

// ---------------------------------
// Calendar Service
// ---------------------------------
class CalendarService extends Repository[CalendarEvent, CreateEventRequest] {

  override def create(req: CreateEventRequest): IO[CalendarEvent] = {
    val id = generateId()
    val event = CalendarEvent(id, req.title, req.description, req.startTime, req.endTime, req.location)
    
    val query: ConnectionIO[CalendarEvent] =
      sql"""
        INSERT INTO events (id, title, description, start_time, end_time, location)
        VALUES ($id, ${req.title}, ${req.description}, ${req.startTime}, ${req.endTime}, ${req.location})
      """.update.run *> event.pure[ConnectionIO]

    xa.use(query.transact(_))
  }

  override def get(id: String): IO[Option[CalendarEvent]] = {
    val query: ConnectionIO[Option[CalendarEvent]] =
      sql"""
        SELECT id, title, description, start_time, end_time, location
        FROM events
        WHERE id = $id
      """
        .query[(String, String, String, LocalDateTime, LocalDateTime, Option[String])]
        .option
        .map(_.map(CalendarEvent.tupled))

    xa.use(query.transact(_))
  }

  override def getAll(): IO[List[CalendarEvent]] = {
    val query: ConnectionIO[List[CalendarEvent]] =
      sql"""
        SELECT id, title, description, start_time, end_time, location
        FROM events
        ORDER BY start_time ASC
      """
        .query[(String, String, String, LocalDateTime, LocalDateTime, Option[String])]
        .to[List]
        .map(_.map(CalendarEvent.tupled))

    xa.use(query.transact(_))
  }

  override def delete(id: String): IO[Boolean] = {
    val query: ConnectionIO[Int] =
      sql"DELETE FROM events WHERE id = $id".update.run

    xa.use(query.transact(_)).map(_ > 0)
  }

  def getUpcomingEvents(limit: Int = 10): IO[List[CalendarEvent]] = {
    val timestamp = now()
    
    val query: ConnectionIO[List[CalendarEvent]] =
      sql"""
        SELECT id, title, description, start_time, end_time, location
        FROM events
        WHERE start_time > $timestamp
        ORDER BY start_time ASC
        LIMIT $limit
      """
        .query[(String, String, String, LocalDateTime, LocalDateTime, Option[String])]
        .to[List]
        .map(_.map(CalendarEvent.tupled))

    xa.use(query.transact(_))
  }
}