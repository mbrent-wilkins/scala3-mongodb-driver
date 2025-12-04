package com.example.mongo.bson.test

import scala.util.Try

import com.example.mongo.bson.*
import com.example.mongo.bson.{Document, MutableDocument}
import com.example.mongo.bson.BsonBaseCodecs.given
import com.example.mongo.bson.BsonSyntax.*
import org.bson.*
import org.bson.Document as JDocument
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers.*

// ============================================================================
//  SAMPLE TYPES
// ============================================================================

enum Status:
  case Pending, Active, Disabled

object Status:
  given BsonCodecTC[Status] = BsonCodecTC.enumByName

final case class Address(
  street: String,
  zip: String
) derives BsonCodecTC

sealed trait Shape derives BsonCodecTC

object Shape:
  final case class Circle(r: Double)          extends Shape derives BsonCodecTC
  final case class Rect(w: Double, h: Double) extends Shape derives BsonCodecTC

final case class User(
  name: String,
  age: Int,
  status: Status,
  address: Option[Address],
  tags: List[String],
  shape: Shape
) derives BsonCodecTC

// ============================================================================
//  TEST SUITE
// ============================================================================

class BsonSpec extends AnyFunSuite:

  // ========================================================================
  //  Helper for round-trip encode/decode
  // ========================================================================

  def roundTrip[A](value: A)(using enc: BsonEncoder[A], dec: BsonDecoder[A]): A =
    val bson    = enc.encode(value)
    val decoded = dec.decode(bson)
    decoded

  // ========================================================================
  //  ENCODE/DECODE PRIMITIVES & COLLECTIONS
  // ========================================================================

  test("encode/decode primitives") {
    roundTrip(123) shouldBe 123
    roundTrip(42L) shouldBe 42L
    roundTrip(3.14) shouldBe 3.14 +- 0.000001
    roundTrip("hello") shouldBe "hello"
    roundTrip(true) shouldBe true
  }

  test("encode/decode lists") {
    roundTrip(List(1, 2, 3)) shouldBe List(1, 2, 3)
    roundTrip(List("a", "b")) shouldBe List("a", "b")
  }

  test("encode/decode options") {
    roundTrip(Option(123)) shouldBe Some(123)
    roundTrip(None: Option[Int]) shouldBe None
  }

  // ========================================================================
  //  ENCODE/DECODE ENUM / PRODUCT / SUM TYPES
  // ========================================================================

  test("encode/decode enum (Status)") {
    roundTrip(Status.Pending) shouldBe Status.Pending
    roundTrip(Status.Active) shouldBe Status.Active
  }

  test("encode/decode nested case classes") {
    val addr = Address("Main", "90210")
    roundTrip(addr) shouldBe addr
  }

  test("encode/decode sealed trait ADT (Shape)") {
    val c: Shape = Shape.Circle(2.5)
    roundTrip(c) shouldBe Shape.Circle(2.5)

    val r: Shape = Shape.Rect(3, 4)
    roundTrip(r) shouldBe Shape.Rect(3, 4)
  }

  test("encode/decode full User case class") {
    val user = User(
      name = "Alice",
      age = 42,
      status = Status.Active,
      address = Some(Address("Elm", "12345")),
      tags = List("admin", "test"),
      shape = Shape.Circle(5.0)
    )

    roundTrip(user) shouldBe user
  }

  // ========================================================================
  //  TEST DOCUMENT (IMMUTABLE)
// ========================================================================

  test("Document basic construction with :=") {
    val doc = Document(
      "a" := 1,
      "b" := true,
      "c" := "hello"
    )

    doc("a") shouldBe BsonInt32(1)
    doc("b") shouldBe BsonBoolean(true)
    doc("c") shouldBe BsonString("hello")

    doc.contains("a") shouldBe true
  }

  test("Document update/remove") {
    val doc = Document("x" := 10, "y" := 20)

    val d2 = doc.updated("x", BsonInt32(99))
    d2("x") shouldBe BsonInt32(99)

    val d3 = d2.remove("y")
    d3.contains("y") shouldBe false
  }

  test("Document collection API: foreach, map, filter") {
    val doc = Document(
      "a" := 1,
      "b" := 2,
      "c" := 3
    )

    // foreach
    var sum = 0
    doc.foreach { case (_, v) =>
      sum += v.asInstanceOf[BsonInt32].getValue
    }
    sum shouldBe 6

    // map
    val doubled = doc.map { case (k, v) =>
      (k, v.asInstanceOf[BsonInt32].getValue * 2)
    }
    doubled shouldBe List(("a", 2), ("b", 4), ("c", 6))

    // filter
    val evens = doc.filter { case (_, v) =>
      v.asInstanceOf[BsonInt32].getValue % 2 == 0
    }
    evens.contains("b") shouldBe true
    evens.contains("a") shouldBe false
  }

  // ========================================================================
  //  TEST MUTABLE DOCUMENT
  // ========================================================================

  test("MutableDocument mutation") {
    val m = MutableDocument.empty

    m += ("a" -> BsonInt32(10))
    m += ("b" -> BsonString("yes"))

    m("a") shouldBe BsonInt32(10)
    m("b") shouldBe BsonString("yes")

    m("a") = BsonInt32(99)
    m("a") shouldBe BsonInt32(99)

    m -= "b"
    m.contains("b") shouldBe false
  }

  test("MutableDocument collection behavior") {
    val m = MutableDocument(
      "x" -> BsonInt32(1),
      "y" -> BsonInt32(2),
      "z" -> BsonInt32(3)
    )

    val seq = m.map { case (k, v) =>
      (k, v.asInstanceOf[BsonInt32].getValue * 10)
    }

    seq should contain allOf (
      ("x", 10),
      ("y", 20),
      ("z", 30)
    )
  }

  // ========================================================================
  //  ROUND-TRIP WITH DOCUMENT
  // ========================================================================

  test("encode/decode Document via BsonEncoder/BsonDecoder") {
    val doc = Document(
      "a" := 1,
      "b" := "ok",
      "c" := List(1, 2, 3)
    )

    val bson    = summon[BsonEncoder[Document]].encode(doc)
    val decoded = summon[BsonDecoder[Document]].decode(bson)

    decoded("a") shouldBe BsonInt32(1)
    decoded("b") shouldBe BsonString("ok")
    decoded("c").asArray().getValues.size() shouldBe 3
  }
