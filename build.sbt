lazy val sharedSettings = Seq(
  scalaVersion := "2.13.14",
  organization := "com.example"
)

lazy val shared = crossProject(JSPlatform, JVMPlatform)
  .crossType(CrossType.Pure)
  .in(file("shared"))
  .settings(sharedSettings)
  .settings(
    name := "personal-manager-shared",
    libraryDependencies ++= Seq(
      "io.circe" %%% "circe-core" % "0.14.7",
      "io.circe" %%% "circe-generic" % "0.14.7",
      "io.circe" %%% "circe-parser" % "0.14.7",
      "io.github.cquiroz" %%% "scala-java-time" % "2.6.0"
    )
  )

lazy val sharedJVM = shared.jvm
lazy val sharedJS = shared.js

lazy val backend = project
  .in(file("backend"))
  .settings(sharedSettings)
  .settings(
    name := "personal-manager-backend",
    libraryDependencies ++= Seq(
      "com.twitter" %% "finagle-http" % "22.12.0",
      "com.twitter" %% "twitter-server" % "22.12.0",
      "io.circe" %% "circe-core" % "0.14.7",
      "io.circe" %% "circe-generic" % "0.14.7",
      "io.circe" %% "circe-parser" % "0.14.7",
      "ch.qos.logback" % "logback-classic" % "1.5.0",
      "org.tpolecat" %% "doobie-core" % "1.0.0-RC5",
      "org.tpolecat" %% "doobie-hikari" % "1.0.0-RC5",
      "com.mysql" % "mysql-connector-j" % "8.3.0",
      "org.typelevel" %% "cats-effect" % "3.5.4"
    )
  )
  .dependsOn(sharedJVM)

lazy val frontend = project
  .in(file("frontend"))
  .enablePlugins(ScalaJSPlugin)
  .settings(sharedSettings)
  .settings(
    name := "personal-manager-frontend",
    scalaJSUseMainModuleInitializer := true,
    libraryDependencies ++= Seq(
      "org.scala-js" %%% "scalajs-dom" % "2.8.0",
      "io.circe" %%% "circe-core" % "0.14.7",
      "io.circe" %%% "circe-generic" % "0.14.7",
      "io.circe" %%% "circe-parser" % "0.14.7"
    )
  )
  .dependsOn(sharedJS)

lazy val root = project
  .in(file("."))
  .aggregate(backend, frontend, sharedJVM, sharedJS)