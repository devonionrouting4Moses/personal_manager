package com.example.backend

import cats.effect.{IO, Resource}
import doobie._
import doobie.hikari.HikariTransactor
import doobie.implicits._
import doobie.util.ExecutionContexts

object Database {

  /** Singleton transactor instance - created once and reused */
  private var _transactor: Option[Resource[IO, HikariTransactor[IO]]] = None
  
  def transactor: Resource[IO, HikariTransactor[IO]] = {
    _transactor.getOrElse {
      val xa = for {
        ce <- ExecutionContexts.fixedThreadPool[IO](10) // 10 threads for DB ops
        xa <- HikariTransactor.newHikariTransactor[IO](
          Config.Database.driver,
          Config.Database.jdbcUrl,
          Config.Database.user,
          Config.Database.password,
          ce
        )
      } yield xa
      
      _transactor = Some(xa)
      xa
    }
  }

  /** Initialize database schema */
  def init(): IO[Unit] = {
    transactor.use { xa =>
      val createDocumentsTable =
        sql"""
          CREATE TABLE IF NOT EXISTS documents (
            id VARCHAR(36) PRIMARY KEY,
            title VARCHAR(255) NOT NULL,
            content TEXT NOT NULL,
            created_at DATETIME NOT NULL,
            updated_at DATETIME NOT NULL,
            tags JSON,
            INDEX idx_created_at (created_at)
          ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """.update.run

      val createEventsTable =
        sql"""
          CREATE TABLE IF NOT EXISTS events (
            id VARCHAR(36) PRIMARY KEY,
            title VARCHAR(255) NOT NULL,
            description TEXT NOT NULL,
            start_time DATETIME NOT NULL,
            end_time DATETIME NOT NULL,
            location VARCHAR(255),
            INDEX idx_start_time (start_time)
          ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """.update.run

      for {
        _ <- createDocumentsTable.transact(xa)
        _ <- createEventsTable.transact(xa)
        _ <- IO.println("Database tables initialized successfully")
      } yield ()
    }
  }
}