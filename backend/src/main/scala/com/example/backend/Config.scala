package com.example.backend

import scala.io.Source
import scala.util.{Try, Using}

object Config {
  private val envFile = ".env"
  
  // Properly close file resource using Using
  private val envMap: Map[String, String] = Using(Source.fromFile(envFile)) { source =>
    source.getLines()
      .filter(line => line.nonEmpty && line.contains("=") && !line.trim.startsWith("#"))
      .map { line =>
        val Array(key, value) = line.split("=", 2)
        key.trim -> value.trim
      }
      .toMap
  }.getOrElse {
    println(s"Warning: Could not read $envFile, using defaults")
    Map.empty
  }

  // Database configuration
  object Database {
    val host: String = envMap.getOrElse("DB_HOST", "localhost")
    val port: Int = envMap.get("DB_PORT").flatMap(_.toIntOption).getOrElse(3306)
    val name: String = envMap.getOrElse("DB_NAME", "personal_manager")
    val user: String = envMap.getOrElse("DB_USER", "root")
    val password: String = envMap.getOrElse("DB_PASS", "")
    
    val jdbcUrl: String = 
      s"jdbc:mysql://$host:$port/$name?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
    
    val driver: String = "com.mysql.cj.jdbc.Driver"
  }
  
  // Server configuration
  object Server {
    val port: Int = envMap.get("SERVER_PORT").flatMap(_.toIntOption).getOrElse(8080)
    val host: String = envMap.getOrElse("SERVER_HOST", "0.0.0.0")
  }
}