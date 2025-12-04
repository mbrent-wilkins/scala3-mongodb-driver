package com.example.mongo.bson

import java.time.Instant
import java.util.UUID

import scala.jdk.CollectionConverters.*
import scala.reflect.ClassTag

import org.bson.*
import org.bson.BsonInvalidOperationException
import org.bson.types.ObjectId

object BsonBaseCodecs:

  // -------- identity for BsonValue --------

  given BsonEncoder[BsonValue] with
    def encode(v: BsonValue): BsonValue = v

  given BsonDecoder[BsonValue] with
    def decode(v: BsonValue): BsonValue = v

  // -------- primitives --------

  given BsonEncoder[String] with
    def encode(s: String): BsonValue = new BsonString(s)

  given BsonDecoder[String] with
    def decode(v: BsonValue): String = v match
      case s: BsonString => s.getValue
      case other         => throw new BsonInvalidOperationException(s"Expected BsonString, got $other")

  given BsonEncoder[Boolean] with
    def encode(b: Boolean): BsonValue = new BsonBoolean(b)

  given BsonDecoder[Boolean] with
    def decode(v: BsonValue): Boolean = v match
      case b: BsonBoolean => b.getValue
      case other          => throw new BsonInvalidOperationException(s"Expected BsonBoolean, got $other")

  given BsonEncoder[Int] with
    def encode(i: Int): BsonValue = new BsonInt32(i)

  given BsonDecoder[Int] with
    def decode(v: BsonValue): Int = v match
      case i: BsonInt32 => i.getValue
      case i: BsonInt64 => i.getValue.toInt
      case other        => throw new BsonInvalidOperationException(s"Expected BsonInt32/Int64, got $other")

  given BsonEncoder[Long] with
    def encode(l: Long): BsonValue = new BsonInt64(l)

  given BsonDecoder[Long] with
    def decode(v: BsonValue): Long = v match
      case i: BsonInt32 => i.getValue.toLong
      case i: BsonInt64 => i.getValue
      case other        => throw new BsonInvalidOperationException(s"Expected BsonInt32/Int64, got $other")

  given BsonEncoder[Double] with
    def encode(d: Double): BsonValue = new BsonDouble(d)

  given BsonDecoder[Double] with
    def decode(v: BsonValue): Double = v match
      case d: BsonDouble => d.getValue
      case i: BsonInt32  => i.getValue.toDouble
      case i: BsonInt64  => i.getValue.toDouble
      case other         => throw new BsonInvalidOperationException(s"Expected number, got $other")

  given BsonEncoder[UUID] with
    def encode(u: UUID): BsonValue =
      new BsonString(u.toString)

  given BsonDecoder[UUID] with
    def decode(v: BsonValue): UUID = v match
      case s: BsonString => UUID.fromString(s.getValue)
      case other         => throw new BsonInvalidOperationException(s"Expected UUID string, got $other")

  given BsonEncoder[Instant] with
    def encode(i: Instant): BsonValue =
      new BsonDateTime(i.toEpochMilli)

  given BsonDecoder[Instant] with
    def decode(v: BsonValue): Instant = v match
      case d: BsonDateTime => Instant.ofEpochMilli(d.getValue)
      case other           => throw new BsonInvalidOperationException(s"Expected BsonDateTime, got $other")

  given BsonEncoder[ObjectId] with
    def encode(id: ObjectId): BsonValue = new BsonObjectId(id)

  given BsonDecoder[ObjectId] with
    def decode(v: BsonValue): ObjectId = v match
      case o: BsonObjectId => o.getValue
      case other           => throw new BsonInvalidOperationException(s"Expected BsonObjectId, got $other")

  // -------- Option --------

  given [A](using enc: BsonEncoder[A]): BsonEncoder[Option[A]] with
    def encode(opt: Option[A]): BsonValue =
      opt match
        case Some(a) => enc.encode(a)
        case None    => BsonNull.VALUE

  given [A](using dec: BsonDecoder[A]): BsonDecoder[Option[A]] with
    def decode(v: BsonValue): Option[A] =
      v match
        case _: BsonNull => None
        case other       => Some(dec.decode(other))

  // -------- collections --------

  given [A](using enc: BsonEncoder[A]): BsonEncoder[List[A]] with
    def encode(xs: List[A]): BsonValue =
      val arr = new BsonArray()
      xs.foreach(a => arr.add(enc.encode(a)))
      arr

  given [A](using dec: BsonDecoder[A]): BsonDecoder[List[A]] with
    def decode(v: BsonValue): List[A] =
      v.asArray().getValues.asScala.toList.map(dec.decode)

  given [A](using enc: BsonEncoder[A]): BsonEncoder[Seq[A]] with
    def encode(xs: Seq[A]): BsonValue =
      summon[BsonEncoder[List[A]]].encode(xs.toList)

  given [A](using dec: BsonDecoder[A]): BsonDecoder[Seq[A]] with
    def decode(v: BsonValue): Seq[A] =
      summon[BsonDecoder[List[A]]].decode(v)

  given [A](using enc: BsonEncoder[A]): BsonEncoder[Vector[A]] with
    def encode(xs: Vector[A]): BsonValue =
      summon[BsonEncoder[List[A]]].encode(xs.toList)

  given [A](using dec: BsonDecoder[A]): BsonDecoder[Vector[A]] with
    def decode(v: BsonValue): Vector[A] =
      summon[BsonDecoder[List[A]]].decode(v).toVector

  given [A](using dec: BsonDecoder[A], ct: ClassTag[A]): BsonDecoder[Array[A]] with
    def decode(v: BsonValue): Array[A] =
      summon[BsonDecoder[List[A]]].decode(v).toArray

  // -------- Map[String, A] --------

  given [A](using enc: BsonEncoder[A]): BsonEncoder[Map[String, A]] with
    def encode(m: Map[String, A]): BsonValue =
      val doc = new BsonDocument()
      m.foreach { case (k, a) => doc.put(k, enc.encode(a)) }
      doc

  given [A](using dec: BsonDecoder[A]): BsonDecoder[Map[String, A]] with
    def decode(v: BsonValue): Map[String, A] =
      val doc = v.asDocument()
      doc
        .keySet()
        .asScala
        .iterator
        .map { k =>
          k -> dec.decode(doc.get(k))
        }
        .toMap
