val scala3Version = "3.7.4"
val mongodbVersion = "5.6.0"
val scalaTestVersion = "3.2.19"

Global / onChangedBuildSource := ReloadOnSourceChanges
autoCompilerPlugins := true

ThisBuild / Test / parallelExecution := false
ThisBuild / fork := true
ThisBuild / Test / fork := true

ThisBuild / scalaVersion := scala3Version
ThisBuild / scalacOptions ++= Seq(
  "-encoding",
  "UTF-8",
  "-deprecation",
  "-feature",
  "-Xcheck-macros",
  "-Ycheck:all", // also for checking macros
  "-Ycheck-mods",
  "-Ydebug-type-error",
  "-Xprint-types", // Without this flag, we will not see error messages for exceptions during given-macro expansion!
  "-Yshow-print-errors",
  "-language:experimental.macros",
  "-language:implicitConversions",
  "-language:higherKinds",
  // "-language:namedTypeArguments",
  "-language:dynamics",
  "-Xkind-projector:underscores",
  "-unchecked",
  // "-Xprint:typer",
  "-explain"
)
lazy val root = project
  .in(file("."))
  .settings(
    name := "chatgpt",
    libraryDependencies ++= Seq(
      "org.mongodb" % "bson" % mongodbVersion,
      "org.mongodb.scala" %% "mongo-scala-driver" % "5.6.1",
      "org.scalatest" %% "scalatest" % scalaTestVersion % "test"
    )
  )
