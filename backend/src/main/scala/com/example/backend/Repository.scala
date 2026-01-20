package com.example.backend

import cats.effect.{IO, Resource}
import doobie._
import doobie.hikari.HikariTransactor
import doobie.implicits._
import io.circe.syntax._
import io.circe.parser.decode

import java.time.LocalDateTime
import java.util.UUID

/** Generic repository operations to avoid code duplication */
trait Repository[Entity, CreateRequest] {
  protected val xa: Resource[IO, HikariTransactor[IO]] = Database.transactor
  
  def create(request: CreateRequest): IO[Entity]
  def get(id: String): IO[Option[Entity]]
  def getAll(): IO[List[Entity]]
  def delete(id: String): IO[Boolean]
  
  protected def generateId(): String = UUID.randomUUID().toString
  protected def now(): LocalDateTime = LocalDateTime.now()
}

/** Helper for JSON serialization in database */
object JsonHelper {
  def tagsToJson(tags: List[String]): String = tags.asJson.noSpaces
  
  def jsonToTags(json: String): List[String] = 
    decode[List[String]](json).getOrElse(Nil)
}